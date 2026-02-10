/*
package os.org.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.splitlayout.SplitLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.textfield.TextField;
import os.org.Service.DatabaseService;

@Route("explorer")
public class ExplorerView extends VerticalLayout implements BeforeEnterObserver {

    private final DatabaseService databaseService;
    private VerticalLayout tableListLayout;
    private VerticalLayout detailsLayout;
    private VerticalLayout tableRelationshipLayout;
    private VerticalLayout relationshipLayout;
    private List<Button> tableButtons = new ArrayList<>();
    private TextField searchField;
    private Select<String> viewModeSelect;
    private String currentViewMode = "Compact View";
    private String currentSelectedTable = null;

    // Connection info for display
    private String connectionHost = "";
    private String connectionPort = "";
    private String connectionDbName = "";
    private String connectionUsername = "";

    public ExplorerView(DatabaseService databaseService) {
        this.databaseService = databaseService;

        setSizeFull();
        setPadding(false);
        setSpacing(false);

        // Enable polling for automatic UI updates from background threads
        UI.getCurrent().setPollInterval(500); // Poll every 500ms

        createHeader();
        createMainContent();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!databaseService.isConnected()) {
            event.forwardTo(ConnectionView.class);
        } else {
            // Extract connection info from metadata
            extractConnectionInfo();
        }
    }

    private void extractConnectionInfo() {
        try {
            String url = databaseService.getConnectionUrl();
            connectionUsername = databaseService.getConnectionUsername();

            // Parse JDBC URL to extract host, port, and database name
            if (url.startsWith("jdbc:mysql://")) {
                parseUrl(url, "jdbc:mysql://", "/");
            } else if (url.startsWith("jdbc:postgresql://")) {
                parseUrl(url, "jdbc:postgresql://", "/");
            } else if (url.startsWith("jdbc:sqlserver://")) {
                parseSqlServerUrl(url);
            } else if (url.startsWith("jdbc:oracle:thin:@")) {
                parseOracleUrl(url);
            } else if (url.startsWith("jdbc:h2:")) {
                connectionHost = "H2 Database";
                connectionPort = "N/A";
                connectionDbName = url.substring(url.lastIndexOf("/") + 1);
            }
        } catch (Exception e) {
            System.err.println("Error extracting connection info: " + e.getMessage());
        }
    }

    private void parseUrl(String url, String prefix, String separator) {
        String remaining = url.substring(prefix.length());
        String[] parts = remaining.split(separator);

        if (parts.length > 0) {
            String hostPort = parts[0];
            if (hostPort.contains(":")) {
                String[] hp = hostPort.split(":");
                connectionHost = hp[0];
                connectionPort = hp[1];
            } else {
                connectionHost = hostPort;
                connectionPort = "default";
            }
        }

        if (parts.length > 1) {
            // Remove query parameters if any
            String dbPart = parts[1];
            if (dbPart.contains("?")) {
                connectionDbName = dbPart.substring(0, dbPart.indexOf("?"));
            } else {
                connectionDbName = dbPart;
            }
        }
    }

    private void parseSqlServerUrl(String url) {
        // jdbc:sqlserver://host:port;databaseName=db
        String remaining = url.substring("jdbc:sqlserver://".length());

        if (remaining.contains(";")) {
            String[] parts = remaining.split(";");
            String hostPort = parts[0];

            if (hostPort.contains(":")) {
                String[] hp = hostPort.split(":");
                connectionHost = hp[0];
                connectionPort = hp[1];
            } else {
                connectionHost = hostPort;
                connectionPort = "1433";
            }

            // Extract database name
            for (String part : parts) {
                if (part.startsWith("databaseName=")) {
                    connectionDbName = part.substring("databaseName=".length());
                    break;
                }
            }
        }
    }

    private void parseOracleUrl(String url) {
        // jdbc:oracle:thin:@host:port:SID or jdbc:oracle:thin:@host:port/serviceName
        String remaining = url.substring("jdbc:oracle:thin:@".length());

        // Check if using service name format (/) or SID format (:)
        if (remaining.contains("/")) {
            // Service name format: host:port/serviceName
            String[] parts = remaining.split("/");
            if (parts.length > 0) {
                String hostPort = parts[0];
                if (hostPort.contains(":")) {
                    String[] hp = hostPort.split(":");
                    connectionHost = hp[0];
                    connectionPort = hp[1];
                } else {
                    connectionHost = hostPort;
                    connectionPort = "1521";
                }
            }
            if (parts.length > 1) {
                connectionDbName = parts[1];
            }
        } else {
            // SID format: host:port:SID
            String[] parts = remaining.split(":");
            if (parts.length >= 3) {
                connectionHost = parts[0];
                connectionPort = parts[1];
                connectionDbName = parts[2];
            } else if (parts.length == 2) {
                connectionHost = parts[0];
                connectionPort = parts[1];
                connectionDbName = "unknown";
            } else if (parts.length == 1) {
                connectionHost = parts[0];
                connectionPort = "1521";
                connectionDbName = "unknown";
            }
        }
    }

    private void createHeader() {
        HorizontalLayout header = new HorizontalLayout();
        header.setWidthFull();
        header.setPadding(true);
        header.setSpacing(true);
        header.getStyle()
                .set("background-color", "#1976d2")
                .set("color", "white");

        H2 title = new H2("Database Structure Explorer");
        title.getStyle().set("margin", "0").set("color", "white");

        // User info button
        Button userInfoBtn = new Button(VaadinIcon.USER.create());
        userInfoBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        userInfoBtn.getStyle()
                .set("border-radius", "50%")
                .set("width", "40px")
                .set("height", "40px");
        userInfoBtn.setTooltipText("View connection information");

        userInfoBtn.addClickListener(e -> showConnectionInfo());

        Button disconnectBtn = new Button("Disconnect", VaadinIcon.SIGN_OUT.create());
        disconnectBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        disconnectBtn.addClickListener(e -> {
            databaseService.disconnect();
            getUI().ifPresent(ui -> ui.navigate(ConnectionView.class));
        });

        header.add(title);
        header.setFlexGrow(1, title);
        header.add(userInfoBtn, disconnectBtn);
        header.setAlignItems(Alignment.CENTER);

        add(header);
    }

    private void showConnectionInfo() {
        // Create dialog-like notification with connection details
        VerticalLayout infoLayout = new VerticalLayout();
        infoLayout.setSpacing(false);
        infoLayout.setPadding(false);
        infoLayout.getStyle()
                .set("background-color", "white")
                .set("border-radius", "8px")
                .set("padding", "20px")
                .set("box-shadow", "0 4px 12px rgba(0,0,0,0.15)")
                .set("min-width", "350px");

        H3 infoTitle = new H3("📊 Connection Information");
        infoTitle.getStyle()
                .set("margin-top", "0")
                .set("color", "#1976d2")
                .set("border-bottom", "2px solid #e0e0e0")
                .set("padding-bottom", "10px");

        infoLayout.add(infoTitle);

        // Host
        HorizontalLayout hostLayout = createInfoRow("🖥️ Host:", connectionHost);
        infoLayout.add(hostLayout);

        // Port
        HorizontalLayout portLayout = createInfoRow("🔌 Port:", connectionPort);
        infoLayout.add(portLayout);

        // Database Name
        HorizontalLayout dbLayout = createInfoRow("💾 Database:", connectionDbName);
        infoLayout.add(dbLayout);

        // Username
        HorizontalLayout userLayout = createInfoRow("👤 Username:", connectionUsername);
        infoLayout.add(userLayout);

        // Close button
        Button closeBtn = new Button("Close");
        closeBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        closeBtn.setWidth("100%");
        closeBtn.getStyle().set("margin-top", "15px");

        Notification notification = new Notification();
        notification.setPosition(Notification.Position.TOP_CENTER);
        notification.setDuration(0); // Stay open until closed

        closeBtn.addClickListener(e -> notification.close());

        infoLayout.add(closeBtn);
        notification.add(infoLayout);
        notification.open();
    }

    private HorizontalLayout createInfoRow(String label, String value) {
        HorizontalLayout row = new HorizontalLayout();
        row.setWidthFull();
        row.setSpacing(true);
        row.setAlignItems(Alignment.CENTER);
        row.getStyle()
                .set("padding", "8px 0")
                .set("border-bottom", "1px solid #f0f0f0");

        Span labelSpan = new Span(label);
        labelSpan.getStyle()
                .set("font-weight", "bold")
                .set("color", "#666")
                .set("min-width", "120px");

        Span valueSpan = new Span(value);
        valueSpan.getStyle()
                .set("color", "#333")
                .set("font-family", "monospace")
                .set("background-color", "#f5f5f5")
                .set("padding", "4px 8px")
                .set("border-radius", "4px")
                .set("flex", "1");

        row.add(labelSpan, valueSpan);
        return row;
    }

    private void createMainContent() {
        SplitLayout splitLayout = new SplitLayout();
        splitLayout.setSizeFull();
        splitLayout.setSplitterPosition(25);

        // Left side - Table list
        tableListLayout = new VerticalLayout();
        tableListLayout.setPadding(true);
        tableListLayout.setSpacing(true);
        tableListLayout.getStyle().set("background-color", "#f5f5f5");

        H3 tablesTitle = new H3("Tables");
        tablesTitle.getStyle().set("margin-top", "0");

        searchField = new TextField();
        searchField.setPlaceholder("Search tables...");
        searchField.setWidth("100%");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.addValueChangeListener(e -> filterTables(e.getValue()));

        tableListLayout.add(tablesTitle, searchField);

        // Right side - Details with tabs
        VerticalLayout rightSide = new VerticalLayout();
        rightSide.setSizeFull();
        rightSide.setPadding(false);
        rightSide.setSpacing(false);

        Tab structureTab = new Tab("Table Structure");
        Tab relationshipsTab = new Tab("Relationships");
        Tab allRelationshipsTab = new Tab("All Database Relationships");
        Tabs tabs = new Tabs(structureTab, relationshipsTab, allRelationshipsTab);
        tabs.setWidthFull();

        detailsLayout = new VerticalLayout();
        detailsLayout.setPadding(true);
        detailsLayout.setSpacing(true);

        tableRelationshipLayout = new VerticalLayout();
        tableRelationshipLayout.setPadding(true);
        tableRelationshipLayout.setSpacing(true);
        tableRelationshipLayout.setVisible(false);

        relationshipLayout = new VerticalLayout();
        relationshipLayout.setPadding(true);
        relationshipLayout.setSpacing(true);
        relationshipLayout.setVisible(false);

        tabs.addSelectedChangeListener(e -> {
            if (e.getSelectedTab() == structureTab) {
                detailsLayout.setVisible(true);
                tableRelationshipLayout.setVisible(false);
                relationshipLayout.setVisible(false);
            } else if (e.getSelectedTab() == relationshipsTab) {
                detailsLayout.setVisible(false);
                tableRelationshipLayout.setVisible(true);
                relationshipLayout.setVisible(false);
                if (currentSelectedTable != null) {
                    loadTableRelationships(currentSelectedTable);
                }
            } else {
                detailsLayout.setVisible(false);
                tableRelationshipLayout.setVisible(false);
                relationshipLayout.setVisible(true);
                // Only load if not already loaded
                if (relationshipLayout.getComponentCount() == 0) {
                    loadAllRelationships();
                }
            }
        });

        rightSide.add(tabs, detailsLayout, tableRelationshipLayout, relationshipLayout);
        rightSide.setFlexGrow(1, detailsLayout, tableRelationshipLayout, relationshipLayout);

        splitLayout.addToPrimary(tableListLayout);
        splitLayout.addToSecondary(rightSide);

        add(splitLayout);
        setFlexGrow(1, splitLayout);

        loadTables();
    }

    private void loadTables() {
        try {
            List<String> tables = databaseService.getTables();

            for (String tableName : tables) {
                Button tableButton = new Button(tableName, VaadinIcon.TABLE.create());
                tableButton.setWidthFull();
                tableButton.getStyle()
                        .set("justify-content", "flex-start")
                        .set("text-align", "left");

                tableButton.addClickListener(e -> loadTableDetails(tableName));
                tableButtons.add(tableButton);
                tableListLayout.add(tableButton);
            }

        } catch (Exception e) {
            Div errorDiv = new Div(new Text("Error loading tables: " + e.getMessage()));
            errorDiv.getStyle().set("color", "red");
            tableListLayout.add(errorDiv);
        }
    }

    private void filterTables(String searchTerm) {
        String filter = searchTerm == null ? "" : searchTerm.toLowerCase();

        for (Button button : tableButtons) {
            String tableName = button.getText().toLowerCase();
            button.setVisible(tableName.contains(filter));
        }
    }

    private void loadTableDetails(String tableName) {
        detailsLayout.removeAll();
        currentSelectedTable = tableName;

        H3 tableTitle = new H3("Table: " + tableName);
        tableTitle.getStyle().set("color", "#1976d2");
        detailsLayout.add(tableTitle);

        try {
            List<DatabaseService.ColumnInfo> columns = databaseService.getTableColumns(tableName);
            List<DatabaseService.ForeignKeyInfo> foreignKeys = databaseService.getForeignKeys(tableName);

            // Column grid
            Grid<DatabaseService.ColumnInfo> grid = new Grid<>(DatabaseService.ColumnInfo.class, false);
            grid.setWidthFull();
            grid.setHeight("300px");

            grid.addComponentColumn(col -> {
                Span span = new Span(col.getName());
                if (col.isPrimaryKey()) {
                    span.getElement().getThemeList().add("badge primary");
                    span.getStyle()
                            .set("background-color", "#ffd700")
                            .set("padding", "2px 6px")
                            .set("border-radius", "3px")
                            .set("font-weight", "bold");
                }
                return span;
            }).setHeader("Column Name").setAutoWidth(true);

            grid.addColumn(DatabaseService.ColumnInfo::getType)
                    .setHeader("Type").setAutoWidth(true);

            grid.addColumn(col -> col.getSize() > 0 ? String.valueOf(col.getSize()) : "-")
                    .setHeader("Size").setAutoWidth(true);

            grid.addColumn(col -> col.isNullable() ? "YES" : "NO")
                    .setHeader("Nullable").setAutoWidth(true);

            grid.addComponentColumn(col -> {
                if (col.isPrimaryKey()) {
                    Span keySpan = new Span("🔑 PRIMARY KEY");
                    keySpan.getStyle().set("color", "#d4af37").set("font-weight", "bold");
                    return keySpan;
                }
                return new Span("");
            }).setHeader("Key").setAutoWidth(true);

            grid.setItems(columns);

            detailsLayout.add(grid);

            // Foreign keys section
            if (!foreignKeys.isEmpty()) {
                H4 fkTitle = new H4("Foreign Keys");
                fkTitle.getStyle().set("color", "#666");
                detailsLayout.add(fkTitle);

                for (DatabaseService.ForeignKeyInfo fk : foreignKeys) {
                    Div fkDiv = new Div();
                    fkDiv.getStyle()
                            .set("padding", "10px")
                            .set("background-color", "#e3f2fd")
                            .set("border-left", "4px solid #2196f3")
                            .set("margin-bottom", "10px");

                    Span fkText = new Span(
                            fk.getColumnName() + " → " +
                                    fk.getReferencedTable() + "." +
                                    fk.getReferencedColumn()
                    );
                    fkText.getStyle().set("font-family", "monospace");

                    fkDiv.add(fkText);
                    detailsLayout.add(fkDiv);
                }
            }

        } catch (Exception e) {
            Div errorDiv = new Div(new Text("Error: " + e.getMessage()));
            errorDiv.getStyle().set("color", "red");
            detailsLayout.add(errorDiv);
        }
    }

    private void loadTableRelationships(String tableName) {
        tableRelationshipLayout.removeAll();

        H3 title = new H3("Relationships for: " + tableName);
        title.getStyle().set("color", "#1976d2");
        tableRelationshipLayout.add(title);

        try {
            List<DatabaseService.ForeignKeyInfo> foreignKeys = databaseService.getForeignKeys(tableName);
            Map<String, DatabaseService.TableRelationshipSummary> allSummary = databaseService.getRelationshipSummary();
            DatabaseService.TableRelationshipSummary tableSummary = allSummary.get(tableName);

            if (foreignKeys.isEmpty() && (tableSummary == null || tableSummary.getReferencedBy().isEmpty())) {
                Paragraph noRel = new Paragraph("This table has no foreign key relationships.");
                noRel.getStyle().set("color", "#666");
                tableRelationshipLayout.add(noRel);
                return;
            }

            // Outgoing relationships (FK in this table)
            if (!foreignKeys.isEmpty()) {
                H4 outgoingTitle = new H4("📤 This table references:");
                outgoingTitle.getStyle().set("color", "#2e7d32").set("margin-top", "20px");
                tableRelationshipLayout.add(outgoingTitle);

                for (DatabaseService.ForeignKeyInfo fk : foreignKeys) {
                    HorizontalLayout relationshipRow = new HorizontalLayout();
                    relationshipRow.setWidthFull();
                    relationshipRow.setAlignItems(Alignment.CENTER);
                    relationshipRow.setSpacing(true);
                    relationshipRow.getStyle()
                            .set("padding", "15px")
                            .set("margin", "8px 0")
                            .set("background-color", "white")
                            .set("border-radius", "10px")
                            .set("border", "2px solid #4caf50")
                            .set("box-shadow", "0 2px 4px rgba(0,0,0,0.08)");

                    // From (this table)
                    VerticalLayout fromBox = createCompactTableBox(
                            tableName,
                            fk.getColumnName(),
                            "#e8f5e9",
                            "#4caf50",
                            "FK"
                    );

                    // Arrow
                    Span arrow = new Span("━━━━━━━━━━━━━━▶");
                    arrow.getStyle()
                            .set("color", "#4caf50")
                            .set("font-size", "20px")
                            .set("font-weight", "bold")
                            .set("padding", "0 15px");

                    // To (referenced table)
                    VerticalLayout toBox = createCompactTableBox(
                            fk.getReferencedTable(),
                            fk.getReferencedColumn(),
                            "#fff3e0",
                            "#f57c00",
                            "PK"
                    );

                    relationshipRow.add(fromBox, arrow, toBox);
                    tableRelationshipLayout.add(relationshipRow);
                }
            }

            // Incoming relationships (other tables reference this one)
            if (tableSummary != null && !tableSummary.getReferencedBy().isEmpty()) {
                H4 incomingTitle = new H4("📥 Referenced by these tables:");
                incomingTitle.getStyle().set("color", "#e65100").set("margin-top", "20px");
                tableRelationshipLayout.add(incomingTitle);

                for (String refTable : tableSummary.getReferencedBy()) {
                    try {
                        List<DatabaseService.ForeignKeyInfo> refKeys = databaseService.getForeignKeys(refTable);

                        for (DatabaseService.ForeignKeyInfo fk : refKeys) {
                            if (fk.getReferencedTable().equals(tableName)) {
                                HorizontalLayout relationshipRow = new HorizontalLayout();
                                relationshipRow.setWidthFull();
                                relationshipRow.setAlignItems(Alignment.CENTER);
                                relationshipRow.setSpacing(true);
                                relationshipRow.getStyle()
                                        .set("padding", "15px")
                                        .set("margin", "8px 0")
                                        .set("background-color", "white")
                                        .set("border-radius", "10px")
                                        .set("border", "2px solid #ff9800")
                                        .set("box-shadow", "0 2px 4px rgba(0,0,0,0.08)");

                                // From (referencing table)
                                VerticalLayout fromBox = createCompactTableBox(
                                        refTable,
                                        fk.getColumnName(),
                                        "#e3f2fd",
                                        "#1976d2",
                                        "FK"
                                );

                                // Arrow
                                Span arrow = new Span("━━━━━━━━━━━━━━▶");
                                arrow.getStyle()
                                        .set("color", "#ff9800")
                                        .set("font-size", "20px")
                                        .set("font-weight", "bold")
                                        .set("padding", "0 15px");

                                // To (this table)
                                VerticalLayout toBox = createCompactTableBox(
                                        tableName,
                                        fk.getReferencedColumn(),
                                        "#fff3e0",
                                        "#f57c00",
                                        "PK"
                                );

                                relationshipRow.add(fromBox, arrow, toBox);
                                tableRelationshipLayout.add(relationshipRow);
                            }
                        }
                    } catch (Exception e) {
                        System.err.println("Error loading relationships for table: " + refTable);
                    }
                }
            }

        } catch (Exception e) {
            Div errorDiv = new Div(new Text("Error: " + e.getMessage()));
            errorDiv.getStyle().set("color", "red");
            tableRelationshipLayout.add(errorDiv);
        }
    }

    private void loadAllRelationships() {
        relationshipLayout.removeAll();

        HorizontalLayout headerLayout = new HorizontalLayout();
        headerLayout.setWidthFull();
        headerLayout.setAlignItems(Alignment.CENTER);

        H3 title = new H3("Database Relationships Diagram");
        title.getStyle().set("color", "#1976d2").set("margin", "0");

        viewModeSelect = new Select<>();
        viewModeSelect.setItems("Compact View", "Detailed View");
        viewModeSelect.setValue(currentViewMode);
        viewModeSelect.setWidth("200px");

        headerLayout.add(title);
        headerLayout.setFlexGrow(1, title);
        headerLayout.add(viewModeSelect);

        relationshipLayout.add(headerLayout);

        Div progressDiv = new Div();
        progressDiv.getStyle()
                .set("padding", "20px")
                .set("background-color", "#e3f2fd")
                .set("border-radius", "8px")
                .set("margin", "10px 0")
                .set("text-align", "center");

        // Animated loading spinner
        Div spinner = new Div();
        spinner.getStyle()
                .set("border", "4px solid #f3f3f3")
                .set("border-top", "4px solid #1976d2")
                .set("border-radius", "50%")
                .set("width", "40px")
                .set("height", "40px")
                .set("animation", "spin 1s linear infinite")
                .set("margin", "0 auto 10px auto");

        // Add CSS animation
        getElement().executeJs(
                "const style = document.createElement('style');" +
                        "style.textContent = '@keyframes spin { 0% { transform: rotate(0deg); } 100% { transform: rotate(360deg); } }';" +
                        "document.head.appendChild(style);"
        );

        Paragraph loading = new Paragraph("⏳ Loading relationships in parallel...");
        loading.getStyle().set("color", "#1976d2").set("margin", "0").set("font-weight", "bold");

        Paragraph progressText = new Paragraph("Processing tables - please wait...");
        progressText.getStyle().set("color", "#666").set("font-size", "12px").set("margin", "5px 0 0 0");

        progressDiv.add(spinner, loading, progressText);
        relationshipLayout.add(progressDiv);

        // Load asynchronously with thread pool
        new Thread(() -> {
            try {
                long startTime = System.currentTimeMillis();

                if ("Compact View".equals(currentViewMode)) {
                    System.out.println("Loading COMPACT view...");
                    Map<String, DatabaseService.TableRelationshipSummary> summary = databaseService.getRelationshipSummary();

                    // Use getUI() and access() for thread-safe UI updates
                    UI ui = getUI().orElse(null);
                    if (ui != null) {
                        ui.access(() -> {
                            try {
                                relationshipLayout.remove(progressDiv);
                                long duration = System.currentTimeMillis() - startTime;

                                Paragraph stats = new Paragraph(
                                        String.format("✓ Loaded relationships for %d tables in %.2f seconds",
                                                summary.size(), duration / 1000.0)
                                );
                                stats.getStyle()
                                        .set("color", "#4caf50")
                                        .set("font-weight", "bold")
                                        .set("padding", "10px")
                                        .set("background-color", "#e8f5e9")
                                        .set("border-radius", "6px");
                                relationshipLayout.add(stats);

                                renderCompactView(summary);
                                System.out.println("Compact view rendered successfully");
                            } catch (Exception ex) {
                                System.err.println("Error rendering compact view: " + ex.getMessage());
                                ex.printStackTrace();
                            }
                        });
                    }
                } else {
                    System.out.println("Loading DETAILED view...");
                    List<DatabaseService.RelationshipDetail> relationships = databaseService.getDetailedRelationships();

                    UI ui = getUI().orElse(null);
                    if (ui != null) {
                        ui.access(() -> {
                            try {
                                relationshipLayout.remove(progressDiv);
                                long duration = System.currentTimeMillis() - startTime;

                                Paragraph stats = new Paragraph(
                                        String.format("✓ Loaded %d relationships in %.2f seconds",
                                                relationships.size(), duration / 1000.0)
                                );
                                stats.getStyle()
                                        .set("color", "#4caf50")
                                        .set("font-weight", "bold")
                                        .set("padding", "10px")
                                        .set("background-color", "#e8f5e9")
                                        .set("border-radius", "6px");
                                relationshipLayout.add(stats);

                                renderDetailedView(relationships);
                                System.out.println("Detailed view rendered successfully");
                            } catch (Exception ex) {
                                System.err.println("Error rendering detailed view: " + ex.getMessage());
                                ex.printStackTrace();
                            }
                        });
                    }
                }

            } catch (Exception e) {
                System.err.println("Error loading relationships: " + e.getMessage());
                e.printStackTrace();
                UI ui = getUI().orElse(null);
                if (ui != null) {
                    ui.access(() -> {
                        relationshipLayout.remove(progressDiv);
                        Div errorDiv = new Div(new Text("❌ Error: " + e.getMessage()));
                        errorDiv.getStyle()
                                .set("color", "#d32f2f")
                                .set("padding", "15px")
                                .set("background-color", "#ffebee")
                                .set("border-radius", "6px")
                                .set("border-left", "4px solid #d32f2f");
                        relationshipLayout.add(errorDiv);
                    });
                }
            }
        }).start();

        viewModeSelect.addValueChangeListener(e -> {
            currentViewMode = e.getValue();
            loadAllRelationships();
        });
    }

    private void renderCompactView(Map<String, DatabaseService.TableRelationshipSummary> summary) {
        if (summary.isEmpty()) {
            Paragraph noRel = new Paragraph("No foreign key relationships found in this database.");
            noRel.getStyle().set("color", "#666");
            relationshipLayout.add(noRel);
            return;
        }

        // Group tables by relationship count for better organization
        List<DatabaseService.TableRelationshipSummary> sortedTables = summary.values().stream()
                .sorted((a, b) -> Integer.compare(b.getTotalRelationships(), a.getTotalRelationships()))
                .collect(Collectors.toList());

        VerticalLayout compactLayout = new VerticalLayout();
        compactLayout.setSpacing(true);
        compactLayout.setPadding(false);

        for (DatabaseService.TableRelationshipSummary tableSummary : sortedTables) {
            if (tableSummary.getTotalRelationships() == 0) continue;

            Div tableCard = new Div();
            tableCard.getStyle()
                    .set("background-color", "white")
                    .set("border", "2px solid #e0e0e0")
                    .set("border-radius", "12px")
                    .set("padding", "20px")
                    .set("margin-bottom", "15px")
                    .set("box-shadow", "0 2px 8px rgba(0,0,0,0.1)");

            // Table header with icon and name
            HorizontalLayout tableHeader = new HorizontalLayout();
            tableHeader.setAlignItems(Alignment.CENTER);
            tableHeader.setWidthFull();

            Span tableIcon = new Span("📊");
            tableIcon.getStyle().set("font-size", "24px");

            H4 tableName = new H4(tableSummary.getTableName());
            tableName.getStyle()
                    .set("margin", "0")
                    .set("color", "#1976d2")
                    .set("font-size", "18px");

            Span relationCount = new Span(tableSummary.getTotalRelationships() + " relationships");
            relationCount.getStyle()
                    .set("background-color", "#e3f2fd")
                    .set("color", "#1976d2")
                    .set("padding", "4px 12px")
                    .set("border-radius", "12px")
                    .set("font-size", "12px")
                    .set("font-weight", "bold");

            tableHeader.add(tableIcon, tableName);
            tableHeader.setFlexGrow(1, tableName);
            tableHeader.add(relationCount);

            tableCard.add(tableHeader);

            // Outgoing relationships (this table references others)
            if (!tableSummary.getReferencesTo().isEmpty()) {
                HorizontalLayout outgoingSection = new HorizontalLayout();
                outgoingSection.setWidthFull();
                outgoingSection.setAlignItems(Alignment.CENTER);
                outgoingSection.getStyle()
                        .set("padding", "12px")
                        .set("margin-top", "10px")
                        .set("background-color", "#e8f5e9")
                        .set("border-radius", "8px")
                        .set("border-left", "4px solid #4caf50");

                Span outgoingLabel = new Span("References →");
                outgoingLabel.getStyle()
                        .set("font-weight", "bold")
                        .set("color", "#2e7d32")
                        .set("min-width", "120px");

                Div targetTables = new Div();
                targetTables.getStyle().set("display", "flex").set("flex-wrap", "wrap").set("gap", "8px");

                for (String target : tableSummary.getReferencesTo()) {
                    Span badge = new Span(target);
                    badge.getStyle()
                            .set("background-color", "#4caf50")
                            .set("color", "white")
                            .set("padding", "6px 12px")
                            .set("border-radius", "16px")
                            .set("font-size", "13px")
                            .set("font-weight", "500")
                            .set("white-space", "nowrap");
                    targetTables.add(badge);
                }

                outgoingSection.add(outgoingLabel, targetTables);
                outgoingSection.setFlexGrow(1, targetTables);
                tableCard.add(outgoingSection);
            }

            // Incoming relationships (other tables reference this one)
            if (!tableSummary.getReferencedBy().isEmpty()) {
                HorizontalLayout incomingSection = new HorizontalLayout();
                incomingSection.setWidthFull();
                incomingSection.setAlignItems(Alignment.CENTER);
                incomingSection.getStyle()
                        .set("padding", "12px")
                        .set("margin-top", "10px")
                        .set("background-color", "#fff3e0")
                        .set("border-radius", "8px")
                        .set("border-left", "4px solid #ff9800");

                Span incomingLabel = new Span("← Referenced by");
                incomingLabel.getStyle()
                        .set("font-weight", "bold")
                        .set("color", "#e65100")
                        .set("min-width", "120px");

                Div sourceTables = new Div();
                sourceTables.getStyle().set("display", "flex").set("flex-wrap", "wrap").set("gap", "8px");

                for (String source : tableSummary.getReferencedBy()) {
                    Span badge = new Span(source);
                    badge.getStyle()
                            .set("background-color", "#ff9800")
                            .set("color", "white")
                            .set("padding", "6px 12px")
                            .set("border-radius", "16px")
                            .set("font-size", "13px")
                            .set("font-weight", "500")
                            .set("white-space", "nowrap");
                    sourceTables.add(badge);
                }

                incomingSection.add(incomingLabel, sourceTables);
                incomingSection.setFlexGrow(1, sourceTables);
                tableCard.add(incomingSection);
            }

            compactLayout.add(tableCard);
        }

        relationshipLayout.add(compactLayout);
    }

    private void renderDetailedView(List<DatabaseService.RelationshipDetail> relationships) {
        if (relationships.isEmpty()) {
            Paragraph noRel = new Paragraph("No foreign key relationships found in this database.");
            noRel.getStyle().set("color", "#666");
            relationshipLayout.add(noRel);
            return;
        }

        VerticalLayout diagram = new VerticalLayout();
        diagram.setSpacing(true);
        diagram.setPadding(false);
        diagram.setWidthFull();

        for (DatabaseService.RelationshipDetail rel : relationships) {
            HorizontalLayout relationshipRow = new HorizontalLayout();
            relationshipRow.setWidthFull();
            relationshipRow.setAlignItems(Alignment.CENTER);
            relationshipRow.setSpacing(true);
            relationshipRow.getStyle()
                    .set("padding", "15px")
                    .set("margin", "8px 0")
                    .set("background-color", "white")
                    .set("border-radius", "10px")
                    .set("border", "2px solid #e0e0e0")
                    .set("box-shadow", "0 2px 4px rgba(0,0,0,0.08)");

            // From table (FK side)
            VerticalLayout fromBox = createCompactTableBox(
                    rel.getFromTable(),
                    rel.getFromColumn(),
                    "#e3f2fd",
                    "#1976d2",
                    "FK"
            );

            // Arrow with better styling
            Div arrowContainer = new Div();
            arrowContainer.getStyle()
                    .set("display", "flex")
                    .set("align-items", "center")
                    .set("flex-direction", "column")
                    .set("padding", "0 15px")
                    .set("flex-shrink", "0");

            Span arrowLine = new Span("━━━━━━━━━━━━━━━━━━━━━━━━▶");
            arrowLine.getStyle()
                    .set("color", "#4caf50")
                    .set("font-size", "20px")
                    .set("font-weight", "bold")
                    .set("white-space", "nowrap");

            Span relationLabel = new Span("references");
            relationLabel.getStyle()
                    .set("font-size", "11px")
                    .set("color", "#666")
                    .set("margin-top", "-8px");

            arrowContainer.add(arrowLine, relationLabel);

            // To table (PK side)
            VerticalLayout toBox = createCompactTableBox(
                    rel.getToTable(),
                    rel.getToColumn(),
                    "#fff3e0",
                    "#f57c00",
                    "PK"
            );

            relationshipRow.add(fromBox, arrowContainer, toBox);
            relationshipRow.setFlexGrow(0, fromBox, arrowContainer, toBox);

            diagram.add(relationshipRow);
        }

        relationshipLayout.add(diagram);
    }

    private VerticalLayout createCompactTableBox(String tableName, String columnName,
                                                 String bgColor, String accentColor, String keyType) {
        VerticalLayout box = new VerticalLayout();
        box.setSpacing(false);
        box.setPadding(true);
        box.getStyle()
                .set("background-color", bgColor)
                .set("border", "2px solid " + accentColor)
                .set("border-radius", "10px")
                .set("min-width", "220px")
                .set("box-shadow", "0 2px 6px rgba(0,0,0,0.1)");

        // Table name
        Span tableNameSpan = new Span("📋 " + tableName);
        tableNameSpan.getStyle()
                .set("font-weight", "bold")
                .set("font-size", "15px")
                .set("color", accentColor)
                .set("display", "block")
                .set("margin-bottom", "8px");

        // Column with key badge
        HorizontalLayout columnRow = new HorizontalLayout();
        columnRow.setAlignItems(Alignment.CENTER);
        columnRow.setSpacing(true);

        Span keyBadge = new Span(keyType);
        keyBadge.getStyle()
                .set("background-color", keyType.equals("PK") ? "#ffd700" : "#ff6b6b")
                .set("color", "white")
                .set("padding", "3px 8px")
                .set("border-radius", "4px")
                .set("font-size", "10px")
                .set("font-weight", "bold");

        Span columnSpan = new Span(columnName);
        columnSpan.getStyle()
                .set("font-family", "monospace")
                .set("font-size", "13px")
                .set("color", "#424242");

        columnRow.add(keyBadge, columnSpan);

        box.add(tableNameSpan, columnRow);
        return box;
    }
}*/


package os.org.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.splitlayout.SplitLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.vaadin.flow.component.Text;
import com.vaadin.flow.component.textfield.TextField;
import os.org.Service.DatabaseService;

@Route("explorer")
public class ExplorerView extends VerticalLayout implements BeforeEnterObserver {

    private final DatabaseService databaseService;
    private VerticalLayout tableListLayout;
    private VerticalLayout detailsLayout;
    private VerticalLayout tableRelationshipLayout;
    private VerticalLayout relationshipLayout;
    private List<Button> tableButtons = new ArrayList<>();
    private TextField searchField;
    private Select<String> viewModeSelect;
    private String currentViewMode = "Compact View";
    private String currentSelectedTable = null;

    // Connection info for display
    private String connectionHost = "";
    private String connectionPort = "";
    private String connectionDbName = "";
    private String connectionUsername = "";

    public ExplorerView(DatabaseService databaseService) {
        this.databaseService = databaseService;

        setSizeFull();
        setPadding(false);
        setSpacing(false);

        // Enable polling for automatic UI updates from background threads
        UI.getCurrent().setPollInterval(500); // Poll every 500ms

        createHeader();
        createMainContent();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!databaseService.isConnected()) {
            event.forwardTo(ConnectionView.class);
        } else {
            // Extract connection info from metadata
            extractConnectionInfo();
        }
    }

    private void extractConnectionInfo() {
        try {
            String url = databaseService.getConnectionUrl();
            connectionUsername = databaseService.getConnectionUsername();

            // Parse JDBC URL to extract host, port, and database name
            if (url.startsWith("jdbc:mysql://")) {
                parseUrl(url, "jdbc:mysql://", "/");
            } else if (url.startsWith("jdbc:postgresql://")) {
                parseUrl(url, "jdbc:postgresql://", "/");
            } else if (url.startsWith("jdbc:sqlserver://")) {
                parseSqlServerUrl(url);
            } else if (url.startsWith("jdbc:oracle:thin:@")) {
                parseOracleUrl(url);
            } else if (url.startsWith("jdbc:h2:")) {
                connectionHost = "H2 Database";
                connectionPort = "N/A";
                connectionDbName = url.substring(url.lastIndexOf("/") + 1);
            }
        } catch (Exception e) {
            System.err.println("Error extracting connection info: " + e.getMessage());
        }
    }

    private void parseUrl(String url, String prefix, String separator) {
        String remaining = url.substring(prefix.length());
        String[] parts = remaining.split(separator);

        if (parts.length > 0) {
            String hostPort = parts[0];
            if (hostPort.contains(":")) {
                String[] hp = hostPort.split(":");
                connectionHost = hp[0];
                connectionPort = hp[1];
            } else {
                connectionHost = hostPort;
                connectionPort = "default";
            }
        }

        if (parts.length > 1) {
            // Remove query parameters if any
            String dbPart = parts[1];
            if (dbPart.contains("?")) {
                connectionDbName = dbPart.substring(0, dbPart.indexOf("?"));
            } else {
                connectionDbName = dbPart;
            }
        }
    }

    private void parseSqlServerUrl(String url) {
        // jdbc:sqlserver://host:port;databaseName=db
        String remaining = url.substring("jdbc:sqlserver://".length());

        if (remaining.contains(";")) {
            String[] parts = remaining.split(";");
            String hostPort = parts[0];

            if (hostPort.contains(":")) {
                String[] hp = hostPort.split(":");
                connectionHost = hp[0];
                connectionPort = hp[1];
            } else {
                connectionHost = hostPort;
                connectionPort = "1433";
            }

            // Extract database name
            for (String part : parts) {
                if (part.startsWith("databaseName=")) {
                    connectionDbName = part.substring("databaseName=".length());
                    break;
                }
            }
        }
    }

    private void parseOracleUrl(String url) {
        // jdbc:oracle:thin:@host:port:SID or jdbc:oracle:thin:@host:port/serviceName
        String remaining = url.substring("jdbc:oracle:thin:@".length());

        // Check if using service name format (/) or SID format (:)
        if (remaining.contains("/")) {
            // Service name format: host:port/serviceName
            String[] parts = remaining.split("/");
            if (parts.length > 0) {
                String hostPort = parts[0];
                if (hostPort.contains(":")) {
                    String[] hp = hostPort.split(":");
                    connectionHost = hp[0];
                    connectionPort = hp[1];
                } else {
                    connectionHost = hostPort;
                    connectionPort = "1521";
                }
            }
            if (parts.length > 1) {
                connectionDbName = parts[1];
            }
        } else {
            // SID format: host:port:SID
            String[] parts = remaining.split(":");
            if (parts.length >= 3) {
                connectionHost = parts[0];
                connectionPort = parts[1];
                connectionDbName = parts[2];
            } else if (parts.length == 2) {
                connectionHost = parts[0];
                connectionPort = parts[1];
                connectionDbName = "unknown";
            } else if (parts.length == 1) {
                connectionHost = parts[0];
                connectionPort = "1521";
                connectionDbName = "unknown";
            }
        }
    }

    private void createHeader() {
        HorizontalLayout header = new HorizontalLayout();
        header.setWidthFull();
        header.setPadding(true);
        header.setSpacing(true);
        header.getStyle()
                .set("background-color", "#1976d2")
                .set("color", "white");

        H2 title = new H2("Database Structure Explorer");
        title.getStyle().set("margin", "0").set("color", "white");

        // SQL Query button
        Button sqlQueryBtn = new Button("SQL Query", VaadinIcon.CODE.create());
        sqlQueryBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        sqlQueryBtn.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate("sql-query")));

        // User info button
        Button userInfoBtn = new Button(VaadinIcon.USER.create());
        userInfoBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        userInfoBtn.getStyle()
                .set("border-radius", "50%")
                .set("width", "40px")
                .set("height", "40px");
        userInfoBtn.setTooltipText("View connection information");

        userInfoBtn.addClickListener(e -> showConnectionInfo());

        Button disconnectBtn = new Button("Disconnect", VaadinIcon.SIGN_OUT.create());
        disconnectBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        disconnectBtn.addClickListener(e -> {
            databaseService.disconnect();
            getUI().ifPresent(ui -> ui.navigate(ConnectionView.class));
        });

        header.add(title);
        header.setFlexGrow(1, title);
        header.add(userInfoBtn, disconnectBtn);
        header.setAlignItems(Alignment.CENTER);

        add(header);
    }

    private void showConnectionInfo() {
        // Create dialog-like notification with connection details
        VerticalLayout infoLayout = new VerticalLayout();
        infoLayout.setSpacing(false);
        infoLayout.setPadding(false);
        infoLayout.getStyle()
                .set("background-color", "white")
                .set("border-radius", "8px")
                .set("padding", "20px")
                .set("box-shadow", "0 4px 12px rgba(0,0,0,0.15)")
                .set("min-width", "350px");

        H3 infoTitle = new H3("📊 Connection Information");
        infoTitle.getStyle()
                .set("margin-top", "0")
                .set("color", "#1976d2")
                .set("border-bottom", "2px solid #e0e0e0")
                .set("padding-bottom", "10px");

        infoLayout.add(infoTitle);

        // Host
        HorizontalLayout hostLayout = createInfoRow("🖥️ Host:", connectionHost);
        infoLayout.add(hostLayout);

        // Port
        HorizontalLayout portLayout = createInfoRow("🔌 Port:", connectionPort);
        infoLayout.add(portLayout);

        // Database Name
        HorizontalLayout dbLayout = createInfoRow("💾 Database:", connectionDbName);
        infoLayout.add(dbLayout);

        // Username
        HorizontalLayout userLayout = createInfoRow("👤 Username:", connectionUsername);
        infoLayout.add(userLayout);

        // Close button
        Button closeBtn = new Button("Close");
        closeBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        closeBtn.setWidth("100%");
        closeBtn.getStyle().set("margin-top", "15px");

        Notification notification = new Notification();
        notification.setPosition(Notification.Position.TOP_CENTER);
        notification.setDuration(0); // Stay open until closed

        closeBtn.addClickListener(e -> notification.close());

        infoLayout.add(closeBtn);
        notification.add(infoLayout);
        notification.open();
    }

    private HorizontalLayout createInfoRow(String label, String value) {
        HorizontalLayout row = new HorizontalLayout();
        row.setWidthFull();
        row.setSpacing(true);
        row.setAlignItems(Alignment.CENTER);
        row.getStyle()
                .set("padding", "8px 0")
                .set("border-bottom", "1px solid #f0f0f0");

        Span labelSpan = new Span(label);
        labelSpan.getStyle()
                .set("font-weight", "bold")
                .set("color", "#666")
                .set("min-width", "120px");

        Span valueSpan = new Span(value);
        valueSpan.getStyle()
                .set("color", "#333")
                .set("font-family", "monospace")
                .set("background-color", "#f5f5f5")
                .set("padding", "4px 8px")
                .set("border-radius", "4px")
                .set("flex", "1");

        row.add(labelSpan, valueSpan);
        return row;
    }

    private void createMainContent() {
        SplitLayout splitLayout = new SplitLayout();
        splitLayout.setSizeFull();
        splitLayout.setSplitterPosition(25);

        // Left side - Table list
        tableListLayout = new VerticalLayout();
        tableListLayout.setPadding(true);
        tableListLayout.setSpacing(true);
        tableListLayout.getStyle().set("background-color", "#f5f5f5");

        H3 tablesTitle = new H3("Tables");
        tablesTitle.getStyle().set("margin-top", "0");

        searchField = new TextField();
        searchField.setPlaceholder("Search tables...");
        searchField.setWidth("100%");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.addValueChangeListener(e -> filterTables(e.getValue()));

        tableListLayout.add(tablesTitle, searchField);

        // Right side - Details with tabs
        VerticalLayout rightSide = new VerticalLayout();
        rightSide.setSizeFull();
        rightSide.setPadding(false);
        rightSide.setSpacing(false);

        Tab structureTab = new Tab("Table Structure");
        Tab relationshipsTab = new Tab("Relationships");
        Tab allRelationshipsTab = new Tab("All Database Relationships");
        Tabs tabs = new Tabs(structureTab, relationshipsTab, allRelationshipsTab);
        tabs.setWidthFull();

        detailsLayout = new VerticalLayout();
        detailsLayout.setPadding(true);
        detailsLayout.setSpacing(true);

        tableRelationshipLayout = new VerticalLayout();
        tableRelationshipLayout.setPadding(true);
        tableRelationshipLayout.setSpacing(true);
        tableRelationshipLayout.setVisible(false);

        relationshipLayout = new VerticalLayout();
        relationshipLayout.setPadding(true);
        relationshipLayout.setSpacing(true);
        relationshipLayout.setVisible(false);

        tabs.addSelectedChangeListener(e -> {
            if (e.getSelectedTab() == structureTab) {
                detailsLayout.setVisible(true);
                tableRelationshipLayout.setVisible(false);
                relationshipLayout.setVisible(false);
            } else if (e.getSelectedTab() == relationshipsTab) {
                detailsLayout.setVisible(false);
                tableRelationshipLayout.setVisible(true);
                relationshipLayout.setVisible(false);
                if (currentSelectedTable != null) {
                    loadTableRelationships(currentSelectedTable);
                }
            } else {
                detailsLayout.setVisible(false);
                tableRelationshipLayout.setVisible(false);
                relationshipLayout.setVisible(true);
                // Only load if not already loaded
                if (relationshipLayout.getComponentCount() == 0) {
                    loadAllRelationships();
                }
            }
        });

        rightSide.add(tabs, detailsLayout, tableRelationshipLayout, relationshipLayout);
        rightSide.setFlexGrow(1, detailsLayout, tableRelationshipLayout, relationshipLayout);

        splitLayout.addToPrimary(tableListLayout);
        splitLayout.addToSecondary(rightSide);

        add(splitLayout);
        setFlexGrow(1, splitLayout);

        loadTables();
    }

    private void loadTables() {
        try {
            List<String> tables = databaseService.getTables();

            for (String tableName : tables) {
                Button tableButton = new Button(tableName, VaadinIcon.TABLE.create());
                tableButton.setWidthFull();
                tableButton.getStyle()
                        .set("justify-content", "flex-start")
                        .set("text-align", "left");

                tableButton.addClickListener(e -> loadTableDetails(tableName));
                tableButtons.add(tableButton);
                tableListLayout.add(tableButton);
            }

        } catch (Exception e) {
            Div errorDiv = new Div(new Text("Error loading tables: " + e.getMessage()));
            errorDiv.getStyle().set("color", "red");
            tableListLayout.add(errorDiv);
        }
    }

    private void filterTables(String searchTerm) {
        String filter = searchTerm == null ? "" : searchTerm.toLowerCase();

        for (Button button : tableButtons) {
            String tableName = button.getText().toLowerCase();
            button.setVisible(tableName.contains(filter));
        }
    }

    private void loadTableDetails(String tableName) {
        detailsLayout.removeAll();
        currentSelectedTable = tableName;

        H3 tableTitle = new H3("Table: " + tableName);
        tableTitle.getStyle().set("color", "#1976d2");
        detailsLayout.add(tableTitle);

        try {
            List<DatabaseService.ColumnInfo> columns = databaseService.getTableColumns(tableName);
            List<DatabaseService.ForeignKeyInfo> foreignKeys = databaseService.getForeignKeys(tableName);

            // Column grid
            Grid<DatabaseService.ColumnInfo> grid = new Grid<>(DatabaseService.ColumnInfo.class, false);
            grid.setWidthFull();
            grid.setHeight("300px");

            grid.addComponentColumn(col -> {
                Span span = new Span(col.getName());
                if (col.isPrimaryKey()) {
                    span.getElement().getThemeList().add("badge primary");
                    span.getStyle()
                            .set("background-color", "#ffd700")
                            .set("padding", "2px 6px")
                            .set("border-radius", "3px")
                            .set("font-weight", "bold");
                }
                return span;
            }).setHeader("Column Name").setAutoWidth(true);

            grid.addColumn(DatabaseService.ColumnInfo::getType)
                    .setHeader("Type").setAutoWidth(true);

            grid.addColumn(col -> col.getSize() > 0 ? String.valueOf(col.getSize()) : "-")
                    .setHeader("Size").setAutoWidth(true);

            grid.addColumn(col -> col.isNullable() ? "YES" : "NO")
                    .setHeader("Nullable").setAutoWidth(true);

            grid.addComponentColumn(col -> {
                if (col.isPrimaryKey()) {
                    Span keySpan = new Span("🔑 PRIMARY KEY");
                    keySpan.getStyle().set("color", "#d4af37").set("font-weight", "bold");
                    return keySpan;
                }
                return new Span("");
            }).setHeader("Key").setAutoWidth(true);

            grid.setItems(columns);

            detailsLayout.add(grid);

            // Foreign keys section
            if (!foreignKeys.isEmpty()) {
                H4 fkTitle = new H4("Foreign Keys");
                fkTitle.getStyle().set("color", "#666");
                detailsLayout.add(fkTitle);

                for (DatabaseService.ForeignKeyInfo fk : foreignKeys) {
                    Div fkDiv = new Div();
                    fkDiv.getStyle()
                            .set("padding", "10px")
                            .set("background-color", "#e3f2fd")
                            .set("border-left", "4px solid #2196f3")
                            .set("margin-bottom", "10px");

                    Span fkText = new Span(
                            fk.getColumnName() + " → " +
                                    fk.getReferencedTable() + "." +
                                    fk.getReferencedColumn()
                    );
                    fkText.getStyle().set("font-family", "monospace");

                    fkDiv.add(fkText);
                    detailsLayout.add(fkDiv);
                }
            }

        } catch (Exception e) {
            Div errorDiv = new Div(new Text("Error: " + e.getMessage()));
            errorDiv.getStyle().set("color", "red");
            detailsLayout.add(errorDiv);
        }
    }

    private void loadTableRelationships(String tableName) {
        tableRelationshipLayout.removeAll();

        H3 title = new H3("Relationships for: " + tableName);
        title.getStyle().set("color", "#1976d2");
        tableRelationshipLayout.add(title);

        try {
            List<DatabaseService.ForeignKeyInfo> foreignKeys = databaseService.getForeignKeys(tableName);
            Map<String, DatabaseService.TableRelationshipSummary> allSummary = databaseService.getRelationshipSummary();
            DatabaseService.TableRelationshipSummary tableSummary = allSummary.get(tableName);

            if (foreignKeys.isEmpty() && (tableSummary == null || tableSummary.getReferencedBy().isEmpty())) {
                Paragraph noRel = new Paragraph("This table has no foreign key relationships.");
                noRel.getStyle().set("color", "#666");
                tableRelationshipLayout.add(noRel);
                return;
            }

            // Outgoing relationships (FK in this table)
            if (!foreignKeys.isEmpty()) {
                H4 outgoingTitle = new H4("📤 This table references:");
                outgoingTitle.getStyle().set("color", "#2e7d32").set("margin-top", "20px");
                tableRelationshipLayout.add(outgoingTitle);

                for (DatabaseService.ForeignKeyInfo fk : foreignKeys) {
                    HorizontalLayout relationshipRow = new HorizontalLayout();
                    relationshipRow.setWidthFull();
                    relationshipRow.setAlignItems(Alignment.CENTER);
                    relationshipRow.setSpacing(true);
                    relationshipRow.getStyle()
                            .set("padding", "15px")
                            .set("margin", "8px 0")
                            .set("background-color", "white")
                            .set("border-radius", "10px")
                            .set("border", "2px solid #4caf50")
                            .set("box-shadow", "0 2px 4px rgba(0,0,0,0.08)");

                    // From (this table)
                    VerticalLayout fromBox = createCompactTableBox(
                            tableName,
                            fk.getColumnName(),
                            "#e8f5e9",
                            "#4caf50",
                            "FK"
                    );

                    // Arrow
                    Span arrow = new Span("━━━━━━━━━━━━━━▶");
                    arrow.getStyle()
                            .set("color", "#4caf50")
                            .set("font-size", "20px")
                            .set("font-weight", "bold")
                            .set("padding", "0 15px");

                    // To (referenced table)
                    VerticalLayout toBox = createCompactTableBox(
                            fk.getReferencedTable(),
                            fk.getReferencedColumn(),
                            "#fff3e0",
                            "#f57c00",
                            "PK"
                    );

                    relationshipRow.add(fromBox, arrow, toBox);
                    tableRelationshipLayout.add(relationshipRow);
                }
            }

            // Incoming relationships (other tables reference this one)
            if (tableSummary != null && !tableSummary.getReferencedBy().isEmpty()) {
                H4 incomingTitle = new H4("📥 Referenced by these tables:");
                incomingTitle.getStyle().set("color", "#e65100").set("margin-top", "20px");
                tableRelationshipLayout.add(incomingTitle);

                for (String refTable : tableSummary.getReferencedBy()) {
                    try {
                        List<DatabaseService.ForeignKeyInfo> refKeys = databaseService.getForeignKeys(refTable);

                        for (DatabaseService.ForeignKeyInfo fk : refKeys) {
                            if (fk.getReferencedTable().equals(tableName)) {
                                HorizontalLayout relationshipRow = new HorizontalLayout();
                                relationshipRow.setWidthFull();
                                relationshipRow.setAlignItems(Alignment.CENTER);
                                relationshipRow.setSpacing(true);
                                relationshipRow.getStyle()
                                        .set("padding", "15px")
                                        .set("margin", "8px 0")
                                        .set("background-color", "white")
                                        .set("border-radius", "10px")
                                        .set("border", "2px solid #ff9800")
                                        .set("box-shadow", "0 2px 4px rgba(0,0,0,0.08)");

                                // From (referencing table)
                                VerticalLayout fromBox = createCompactTableBox(
                                        refTable,
                                        fk.getColumnName(),
                                        "#e3f2fd",
                                        "#1976d2",
                                        "FK"
                                );

                                // Arrow
                                Span arrow = new Span("━━━━━━━━━━━━━━▶");
                                arrow.getStyle()
                                        .set("color", "#ff9800")
                                        .set("font-size", "20px")
                                        .set("font-weight", "bold")
                                        .set("padding", "0 15px");

                                // To (this table)
                                VerticalLayout toBox = createCompactTableBox(
                                        tableName,
                                        fk.getReferencedColumn(),
                                        "#fff3e0",
                                        "#f57c00",
                                        "PK"
                                );

                                relationshipRow.add(fromBox, arrow, toBox);
                                tableRelationshipLayout.add(relationshipRow);
                            }
                        }
                    } catch (Exception e) {
                        System.err.println("Error loading relationships for table: " + refTable);
                    }
                }
            }

        } catch (Exception e) {
            Div errorDiv = new Div(new Text("Error: " + e.getMessage()));
            errorDiv.getStyle().set("color", "red");
            tableRelationshipLayout.add(errorDiv);
        }
    }

    private void loadAllRelationships() {
        relationshipLayout.removeAll();

        HorizontalLayout headerLayout = new HorizontalLayout();
        headerLayout.setWidthFull();
        headerLayout.setAlignItems(Alignment.CENTER);

        H3 title = new H3("Database Relationships Diagram");
        title.getStyle().set("color", "#1976d2").set("margin", "0");

        viewModeSelect = new Select<>();
        viewModeSelect.setItems("Compact View", "Detailed View");
        viewModeSelect.setValue(currentViewMode);
        viewModeSelect.setWidth("200px");

        headerLayout.add(title);
        headerLayout.setFlexGrow(1, title);
        headerLayout.add(viewModeSelect);

        relationshipLayout.add(headerLayout);

        Div progressDiv = new Div();
        progressDiv.getStyle()
                .set("padding", "20px")
                .set("background-color", "#e3f2fd")
                .set("border-radius", "8px")
                .set("margin", "10px 0")
                .set("text-align", "center");

        // Animated loading spinner
        Div spinner = new Div();
        spinner.getStyle()
                .set("border", "4px solid #f3f3f3")
                .set("border-top", "4px solid #1976d2")
                .set("border-radius", "50%")
                .set("width", "40px")
                .set("height", "40px")
                .set("animation", "spin 1s linear infinite")
                .set("margin", "0 auto 10px auto");

        // Add CSS animation
        getElement().executeJs(
                "const style = document.createElement('style');" +
                        "style.textContent = '@keyframes spin { 0% { transform: rotate(0deg); } 100% { transform: rotate(360deg); } }';" +
                        "document.head.appendChild(style);"
        );

        Paragraph loading = new Paragraph("⏳ Loading relationships in parallel...");
        loading.getStyle().set("color", "#1976d2").set("margin", "0").set("font-weight", "bold");

        Paragraph progressText = new Paragraph("Processing 670 tables - please wait...");
        progressText.getStyle().set("color", "#666").set("font-size", "12px").set("margin", "5px 0 0 0");

        progressDiv.add(spinner, loading, progressText);
        relationshipLayout.add(progressDiv);

        // Load asynchronously with thread pool
        new Thread(() -> {
            try {
                long startTime = System.currentTimeMillis();

                if ("Compact View".equals(currentViewMode)) {
                    System.out.println("Loading COMPACT view...");
                    Map<String, DatabaseService.TableRelationshipSummary> summary = databaseService.getRelationshipSummary();

                    // Use getUI() and access() for thread-safe UI updates
                    UI ui = getUI().orElse(null);
                    if (ui != null) {
                        ui.access(() -> {
                            try {
                                relationshipLayout.remove(progressDiv);
                                long duration = System.currentTimeMillis() - startTime;

                                Paragraph stats = new Paragraph(
                                        String.format("✓ Loaded relationships for %d tables in %.2f seconds",
                                                summary.size(), duration / 1000.0)
                                );
                                stats.getStyle()
                                        .set("color", "#4caf50")
                                        .set("font-weight", "bold")
                                        .set("padding", "10px")
                                        .set("background-color", "#e8f5e9")
                                        .set("border-radius", "6px");
                                relationshipLayout.add(stats);

                                renderCompactView(summary);
                                System.out.println("Compact view rendered successfully");
                            } catch (Exception ex) {
                                System.err.println("Error rendering compact view: " + ex.getMessage());
                                ex.printStackTrace();
                            }
                        });
                    }
                } else {
                    System.out.println("Loading DETAILED view...");
                    List<DatabaseService.RelationshipDetail> relationships = databaseService.getDetailedRelationships();

                    UI ui = getUI().orElse(null);
                    if (ui != null) {
                        ui.access(() -> {
                            try {
                                relationshipLayout.remove(progressDiv);
                                long duration = System.currentTimeMillis() - startTime;

                                Paragraph stats = new Paragraph(
                                        String.format("✓ Loaded %d relationships in %.2f seconds",
                                                relationships.size(), duration / 1000.0)
                                );
                                stats.getStyle()
                                        .set("color", "#4caf50")
                                        .set("font-weight", "bold")
                                        .set("padding", "10px")
                                        .set("background-color", "#e8f5e9")
                                        .set("border-radius", "6px");
                                relationshipLayout.add(stats);

                                renderDetailedView(relationships);
                                System.out.println("Detailed view rendered successfully");
                            } catch (Exception ex) {
                                System.err.println("Error rendering detailed view: " + ex.getMessage());
                                ex.printStackTrace();
                            }
                        });
                    }
                }

            } catch (Exception e) {
                System.err.println("Error loading relationships: " + e.getMessage());
                e.printStackTrace();
                UI ui = getUI().orElse(null);
                if (ui != null) {
                    ui.access(() -> {
                        relationshipLayout.remove(progressDiv);
                        Div errorDiv = new Div(new Text("❌ Error: " + e.getMessage()));
                        errorDiv.getStyle()
                                .set("color", "#d32f2f")
                                .set("padding", "15px")
                                .set("background-color", "#ffebee")
                                .set("border-radius", "6px")
                                .set("border-left", "4px solid #d32f2f");
                        relationshipLayout.add(errorDiv);
                    });
                }
            }
        }).start();

        viewModeSelect.addValueChangeListener(e -> {
            currentViewMode = e.getValue();
            loadAllRelationships();
        });
    }

    private void renderCompactView(Map<String, DatabaseService.TableRelationshipSummary> summary) {
        if (summary.isEmpty()) {
            Paragraph noRel = new Paragraph("No foreign key relationships found in this database.");
            noRel.getStyle().set("color", "#666");
            relationshipLayout.add(noRel);
            return;
        }

        // Group tables by relationship count for better organization
        List<DatabaseService.TableRelationshipSummary> sortedTables = summary.values().stream()
                .sorted((a, b) -> Integer.compare(b.getTotalRelationships(), a.getTotalRelationships()))
                .collect(Collectors.toList());

        VerticalLayout compactLayout = new VerticalLayout();
        compactLayout.setSpacing(true);
        compactLayout.setPadding(false);

        for (DatabaseService.TableRelationshipSummary tableSummary : sortedTables) {
            if (tableSummary.getTotalRelationships() == 0) continue;

            Div tableCard = new Div();
            tableCard.getStyle()
                    .set("background-color", "white")
                    .set("border", "2px solid #e0e0e0")
                    .set("border-radius", "12px")
                    .set("padding", "20px")
                    .set("margin-bottom", "15px")
                    .set("box-shadow", "0 2px 8px rgba(0,0,0,0.1)");

            // Table header with icon and name
            HorizontalLayout tableHeader = new HorizontalLayout();
            tableHeader.setAlignItems(Alignment.CENTER);
            tableHeader.setWidthFull();

            Span tableIcon = new Span("📊");
            tableIcon.getStyle().set("font-size", "24px");

            H4 tableName = new H4(tableSummary.getTableName());
            tableName.getStyle()
                    .set("margin", "0")
                    .set("color", "#1976d2")
                    .set("font-size", "18px");

            Span relationCount = new Span(tableSummary.getTotalRelationships() + " relationships");
            relationCount.getStyle()
                    .set("background-color", "#e3f2fd")
                    .set("color", "#1976d2")
                    .set("padding", "4px 12px")
                    .set("border-radius", "12px")
                    .set("font-size", "12px")
                    .set("font-weight", "bold");

            tableHeader.add(tableIcon, tableName);
            tableHeader.setFlexGrow(1, tableName);
            tableHeader.add(relationCount);

            tableCard.add(tableHeader);

            // Outgoing relationships (this table references others)
            if (!tableSummary.getReferencesTo().isEmpty()) {
                HorizontalLayout outgoingSection = new HorizontalLayout();
                outgoingSection.setWidthFull();
                outgoingSection.setAlignItems(Alignment.CENTER);
                outgoingSection.getStyle()
                        .set("padding", "12px")
                        .set("margin-top", "10px")
                        .set("background-color", "#e8f5e9")
                        .set("border-radius", "8px")
                        .set("border-left", "4px solid #4caf50");

                Span outgoingLabel = new Span("References →");
                outgoingLabel.getStyle()
                        .set("font-weight", "bold")
                        .set("color", "#2e7d32")
                        .set("min-width", "120px");

                Div targetTables = new Div();
                targetTables.getStyle().set("display", "flex").set("flex-wrap", "wrap").set("gap", "8px");

                for (String target : tableSummary.getReferencesTo()) {
                    Span badge = new Span(target);
                    badge.getStyle()
                            .set("background-color", "#4caf50")
                            .set("color", "white")
                            .set("padding", "6px 12px")
                            .set("border-radius", "16px")
                            .set("font-size", "13px")
                            .set("font-weight", "500")
                            .set("white-space", "nowrap");
                    targetTables.add(badge);
                }

                outgoingSection.add(outgoingLabel, targetTables);
                outgoingSection.setFlexGrow(1, targetTables);
                tableCard.add(outgoingSection);
            }

            // Incoming relationships (other tables reference this one)
            if (!tableSummary.getReferencedBy().isEmpty()) {
                HorizontalLayout incomingSection = new HorizontalLayout();
                incomingSection.setWidthFull();
                incomingSection.setAlignItems(Alignment.CENTER);
                incomingSection.getStyle()
                        .set("padding", "12px")
                        .set("margin-top", "10px")
                        .set("background-color", "#fff3e0")
                        .set("border-radius", "8px")
                        .set("border-left", "4px solid #ff9800");

                Span incomingLabel = new Span("← Referenced by");
                incomingLabel.getStyle()
                        .set("font-weight", "bold")
                        .set("color", "#e65100")
                        .set("min-width", "120px");

                Div sourceTables = new Div();
                sourceTables.getStyle().set("display", "flex").set("flex-wrap", "wrap").set("gap", "8px");

                for (String source : tableSummary.getReferencedBy()) {
                    Span badge = new Span(source);
                    badge.getStyle()
                            .set("background-color", "#ff9800")
                            .set("color", "white")
                            .set("padding", "6px 12px")
                            .set("border-radius", "16px")
                            .set("font-size", "13px")
                            .set("font-weight", "500")
                            .set("white-space", "nowrap");
                    sourceTables.add(badge);
                }

                incomingSection.add(incomingLabel, sourceTables);
                incomingSection.setFlexGrow(1, sourceTables);
                tableCard.add(incomingSection);
            }

            compactLayout.add(tableCard);
        }

        relationshipLayout.add(compactLayout);
    }

    private void renderDetailedView(List<DatabaseService.RelationshipDetail> relationships) {
        if (relationships.isEmpty()) {
            Paragraph noRel = new Paragraph("No foreign key relationships found in this database.");
            noRel.getStyle().set("color", "#666");
            relationshipLayout.add(noRel);
            return;
        }

        VerticalLayout diagram = new VerticalLayout();
        diagram.setSpacing(true);
        diagram.setPadding(false);
        diagram.setWidthFull();

        for (DatabaseService.RelationshipDetail rel : relationships) {
            HorizontalLayout relationshipRow = new HorizontalLayout();
            relationshipRow.setWidthFull();
            relationshipRow.setAlignItems(Alignment.CENTER);
            relationshipRow.setSpacing(true);
            relationshipRow.getStyle()
                    .set("padding", "15px")
                    .set("margin", "8px 0")
                    .set("background-color", "white")
                    .set("border-radius", "10px")
                    .set("border", "2px solid #e0e0e0")
                    .set("box-shadow", "0 2px 4px rgba(0,0,0,0.08)");

            // From table (FK side)
            VerticalLayout fromBox = createCompactTableBox(
                    rel.getFromTable(),
                    rel.getFromColumn(),
                    "#e3f2fd",
                    "#1976d2",
                    "FK"
            );

            // Arrow with better styling
            Div arrowContainer = new Div();
            arrowContainer.getStyle()
                    .set("display", "flex")
                    .set("align-items", "center")
                    .set("flex-direction", "column")
                    .set("padding", "0 15px")
                    .set("flex-shrink", "0");

            Span arrowLine = new Span("━━━━━━━━━━━━━━━━━━━━━━━━▶");
            arrowLine.getStyle()
                    .set("color", "#4caf50")
                    .set("font-size", "20px")
                    .set("font-weight", "bold")
                    .set("white-space", "nowrap");

            Span relationLabel = new Span("references");
            relationLabel.getStyle()
                    .set("font-size", "11px")
                    .set("color", "#666")
                    .set("margin-top", "-8px");

            arrowContainer.add(arrowLine, relationLabel);

            // To table (PK side)
            VerticalLayout toBox = createCompactTableBox(
                    rel.getToTable(),
                    rel.getToColumn(),
                    "#fff3e0",
                    "#f57c00",
                    "PK"
            );

            relationshipRow.add(fromBox, arrowContainer, toBox);
            relationshipRow.setFlexGrow(0, fromBox, arrowContainer, toBox);

            diagram.add(relationshipRow);
        }

        relationshipLayout.add(diagram);
    }

    private VerticalLayout createCompactTableBox(String tableName, String columnName,
                                                 String bgColor, String accentColor, String keyType) {
        VerticalLayout box = new VerticalLayout();
        box.setSpacing(false);
        box.setPadding(true);
        box.getStyle()
                .set("background-color", bgColor)
                .set("border", "2px solid " + accentColor)
                .set("border-radius", "10px")
                .set("min-width", "220px")
                .set("box-shadow", "0 2px 6px rgba(0,0,0,0.1)");

        // Table name
        Span tableNameSpan = new Span("📋 " + tableName);
        tableNameSpan.getStyle()
                .set("font-weight", "bold")
                .set("font-size", "15px")
                .set("color", accentColor)
                .set("display", "block")
                .set("margin-bottom", "8px");

        // Column with key badge
        HorizontalLayout columnRow = new HorizontalLayout();
        columnRow.setAlignItems(Alignment.CENTER);
        columnRow.setSpacing(true);

        Span keyBadge = new Span(keyType);
        keyBadge.getStyle()
                .set("background-color", keyType.equals("PK") ? "#ffd700" : "#ff6b6b")
                .set("color", "white")
                .set("padding", "3px 8px")
                .set("border-radius", "4px")
                .set("font-size", "10px")
                .set("font-weight", "bold");

        Span columnSpan = new Span(columnName);
        columnSpan.getStyle()
                .set("font-family", "monospace")
                .set("font-size", "13px")
                .set("color", "#424242");

        columnRow.add(keyBadge, columnSpan);

        box.add(tableNameSpan, columnRow);
        return box;
    }
}