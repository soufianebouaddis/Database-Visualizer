package os.org.Service;

import com.vaadin.flow.spring.annotation.VaadinSessionScope;
import org.springframework.stereotype.Service;

import java.sql.*;
import java.util.*;
import java.util.concurrent.*;


@Service
@VaadinSessionScope
public class DatabaseService {
    private Connection connection;
    private DatabaseMetaData metaData;
    private static final int THREAD_POOL_SIZE = 20;
    private Map<String, TableRelationshipSummary> cachedSummary = null;
    private List<RelationshipDetail> cachedDetails = null;
    // Store current connection
    private String connectionUrl = "";
    private String connectionUsername = "";
    static {
        // Register JDBC drivers - try-catch each individually
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            System.out.println("MySQL driver loaded successfully");
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL driver not found: " + e.getMessage());
        }

        try {
            Class.forName("org.postgresql.Driver");
            System.out.println("PostgreSQL driver loaded successfully");
        } catch (ClassNotFoundException e) {
            System.err.println("PostgreSQL driver not found: " + e.getMessage());
        }

        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
            System.out.println("SQL Server driver loaded successfully");
        } catch (ClassNotFoundException e) {
            System.err.println("SQL Server driver not found: " + e.getMessage());
        }

        try {
            Class.forName("org.h2.Driver");
            System.out.println("H2 driver loaded successfully");
        } catch (ClassNotFoundException e) {
            System.err.println("H2 driver not found: " + e.getMessage());
        }
        try {
            Class.forName("oracle.jdbc.OracleDriver");
            System.out.println("Oracle driver loaded successfully");
        } catch (ClassNotFoundException e) {
            System.err.println("Oracle driver not found: " + e.getMessage());
        }
    }

    public boolean testConnection(String url, String username, String password) throws SQLException {
        Connection testConn = null;
        try {
            testConn = DriverManager.getConnection(url, username, password);
            return testConn != null && !testConn.isClosed();
        } finally {
            if (testConn != null && !testConn.isClosed()) {
                testConn.close();
            }
        }
    }

    public boolean connect(String url, String username, String password) throws SQLException {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
            connection = DriverManager.getConnection(url, username, password);
            metaData = connection.getMetaData();
            // Clear cache on new connection
            cachedSummary = null;
            cachedDetails = null;
            this.connectionUrl=url;
            this.connectionUsername=username;
            return true;
        } catch (SQLException e) {
            throw e;
        }
    }
    public String getConnectionUrl() {
        return connectionUrl;
    }

    public String getConnectionUsername() {
        return connectionUsername;
    }

    public boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public List<String> getTables() throws SQLException {
        List<String> tables = new ArrayList<>();
        ResultSet rs = metaData.getTables(null, null, "%", new String[]{"TABLE"});
        while (rs.next()) {
            tables.add(rs.getString("TABLE_NAME"));
        }
        return tables;
    }

    public List<ColumnInfo> getTableColumns(String tableName) throws SQLException {
        List<ColumnInfo> columns = new ArrayList<>();
        ResultSet rs = metaData.getColumns(null, null, tableName, null);

        // Get primary keys
        Set<String> primaryKeys = new HashSet<>();
        ResultSet pkRs = metaData.getPrimaryKeys(null, null, tableName);
        while (pkRs.next()) {
            primaryKeys.add(pkRs.getString("COLUMN_NAME"));
        }

        while (rs.next()) {
            String columnName = rs.getString("COLUMN_NAME");
            String dataType = rs.getString("TYPE_NAME");
            int size = rs.getInt("COLUMN_SIZE");
            boolean nullable = rs.getInt("NULLABLE") == DatabaseMetaData.columnNullable;
            boolean isPk = primaryKeys.contains(columnName);

            columns.add(new ColumnInfo(columnName, dataType, size, nullable, isPk));
        }
        return columns;
    }

    public List<ForeignKeyInfo> getForeignKeys(String tableName) throws SQLException {
        List<ForeignKeyInfo> foreignKeys = new ArrayList<>();
        ResultSet rs = metaData.getImportedKeys(null, null, tableName);

        while (rs.next()) {
            String fkColumn = rs.getString("FKCOLUMN_NAME");
            String pkTable = rs.getString("PKTABLE_NAME");
            String pkColumn = rs.getString("PKCOLUMN_NAME");

            foreignKeys.add(new ForeignKeyInfo(fkColumn, pkTable, pkColumn));
        }
        return foreignKeys;
    }

    public Map<String, List<String>> getTableRelationships() throws SQLException {
        Map<String, List<String>> relationships = new HashMap<>();
        List<String> tables = getTables();

        for (String table : tables) {
            relationships.put(table, new ArrayList<>());
        }

        // Use parallel processing for faster metadata retrieval
        tables.parallelStream().forEach(table -> {
            try {
                ResultSet rs = metaData.getImportedKeys(null, null, table);
                List<String> relatedTables = new ArrayList<>();

                while (rs.next()) {
                    String pkTable = rs.getString("PKTABLE_NAME");
                    if (!relatedTables.contains(pkTable)) {
                        relatedTables.add(pkTable);
                    }
                }
                synchronized (relationships) {
                    relationships.put(table, relatedTables);
                }
            } catch (SQLException e) {
                System.err.println("Error getting relationships for table: " + table);
            }
        });

        return relationships;
    }

    public List<RelationshipDetail> getDetailedRelationships() throws SQLException {
        // Return cached if available
        if (cachedDetails != null) {
            System.out.println("Returning cached detailed relationships: " + cachedDetails.size());
            return cachedDetails;
        }

        List<String> tables = getTables();
        List<RelationshipDetail> relationships = Collections.synchronizedList(new ArrayList<>());

        // Use ExecutorService for efficient parallel processing
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
        List<Future<?>> futures = new ArrayList<>();

        System.out.println("Starting parallel relationship loading for " + tables.size() + " tables...");
        long startTime = System.currentTimeMillis();

        for (String table : tables) {
            Future<?> future = executor.submit(() -> {
                try {
                    // Create separate connection for each thread to avoid conflicts
                    DatabaseMetaData threadMetaData = connection.getMetaData();
                    ResultSet rs = threadMetaData.getImportedKeys(null, null, table);

                    while (rs.next()) {
                        String fkTable = rs.getString("FKTABLE_NAME");
                        String fkColumn = rs.getString("FKCOLUMN_NAME");
                        String pkTable = rs.getString("PKTABLE_NAME");
                        String pkColumn = rs.getString("PKCOLUMN_NAME");

                        relationships.add(new RelationshipDetail(fkTable, fkColumn, pkTable, pkColumn));
                    }
                    rs.close();
                } catch (SQLException e) {
                    System.err.println("Error loading relationships for table: " + table + " - " + e.getMessage());
                }
            });
            futures.add(future);
        }

        // Wait for all tasks to complete with timeout
        try {
            for (Future<?> future : futures) {
                future.get(30, TimeUnit.SECONDS); // 30 second timeout per table
            }
        } catch (InterruptedException | ExecutionException | TimeoutException e) {
            System.err.println("Error waiting for relationship loading: " + e.getMessage());
        } finally {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
            }
        }

        long endTime = System.currentTimeMillis();
        System.out.println("Loaded " + relationships.size() + " relationships in " + (endTime - startTime) + "ms");

        // Cache the results
        cachedDetails = relationships;
        return relationships;
    }

    public Map<String, TableRelationshipSummary> getRelationshipSummary() throws SQLException {
        // Return cached if available
        if (cachedSummary != null) {
            System.out.println("Returning cached relationship summary: " + cachedSummary.size() + " tables");
            return cachedSummary;
        }

        List<RelationshipDetail> details = getDetailedRelationships();
        Map<String, TableRelationshipSummary> summary = new HashMap<>();

        // Group relationships by table
        for (RelationshipDetail detail : details) {
            // Add to "from" table (table with FK)
            summary.computeIfAbsent(detail.getFromTable(), k -> new TableRelationshipSummary(k))
                    .addOutgoingRelationship(detail.getToTable());

            // Add to "to" table (table with PK being referenced)
            summary.computeIfAbsent(detail.getToTable(), k -> new TableRelationshipSummary(k))
                    .addIncomingRelationship(detail.getFromTable());
        }

        // Cache the results
        cachedSummary = summary;
        return summary;
    }

    public void disconnect() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            // Log error
        }
    }

    public static class ColumnInfo {
        private final String name;
        private final String type;
        private final int size;
        private final boolean nullable;
        private final boolean primaryKey;

        public ColumnInfo(String name, String type, int size, boolean nullable, boolean primaryKey) {
            this.name = name;
            this.type = type;
            this.size = size;
            this.nullable = nullable;
            this.primaryKey = primaryKey;
        }

        public String getName() { return name; }
        public String getType() { return type; }
        public int getSize() { return size; }
        public boolean isNullable() { return nullable; }
        public boolean isPrimaryKey() { return primaryKey; }
    }

    public static class ForeignKeyInfo {
        private final String columnName;
        private final String referencedTable;
        private final String referencedColumn;

        public ForeignKeyInfo(String columnName, String referencedTable, String referencedColumn) {
            this.columnName = columnName;
            this.referencedTable = referencedTable;
            this.referencedColumn = referencedColumn;
        }

        public String getColumnName() { return columnName; }
        public String getReferencedTable() { return referencedTable; }
        public String getReferencedColumn() { return referencedColumn; }
    }

    public static class RelationshipDetail {
        private final String fromTable;
        private final String fromColumn;
        private final String toTable;
        private final String toColumn;

        public RelationshipDetail(String fromTable, String fromColumn, String toTable, String toColumn) {
            this.fromTable = fromTable;
            this.fromColumn = fromColumn;
            this.toTable = toTable;
            this.toColumn = toColumn;
        }

        public String getFromTable() { return fromTable; }
        public String getFromColumn() { return fromColumn; }
        public String getToTable() { return toTable; }
        public String getToColumn() { return toColumn; }
    }

    public static class TableRelationshipSummary {
        private final String tableName;
        private final Set<String> referencesTo = new HashSet<>(); // Tables this table references (FK -> PK)
        private final Set<String> referencedBy = new HashSet<>(); // Tables that reference this table

        public TableRelationshipSummary(String tableName) {
            this.tableName = tableName;
        }

        public void addOutgoingRelationship(String targetTable) {
            referencesTo.add(targetTable);
        }

        public void addIncomingRelationship(String sourceTable) {
            referencedBy.add(sourceTable);
        }

        public String getTableName() { return tableName; }
        public Set<String> getReferencesTo() { return referencesTo; }
        public Set<String> getReferencedBy() { return referencedBy; }
        public int getTotalRelationships() { return referencesTo.size() + referencedBy.size(); }
    }
}