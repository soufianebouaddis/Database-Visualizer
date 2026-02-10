package os.org.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import os.org.Service.DatabaseService;

import java.util.List;
import java.util.Map;

@Route("sql-query")
public class SqlQueryView extends VerticalLayout implements BeforeEnterObserver {

    private final DatabaseService databaseService;
    private TextArea queryTextArea;
    private VerticalLayout resultsLayout;
    private Paragraph executionInfo;

    public SqlQueryView(DatabaseService databaseService) {
        this.databaseService = databaseService;

        setSizeFull();
        setPadding(false);
        setSpacing(false);

        createHeader();
        createQueryEditor();
        createResultsArea();
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!databaseService.isConnected()) {
            event.forwardTo(ConnectionView.class);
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

        H2 title = new H2("SQL Query Executor");
        title.getStyle().set("margin", "0").set("color", "white");

        Button backBtn = new Button("Back to Explorer", VaadinIcon.ARROW_LEFT.create());
        backBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        backBtn.addClickListener(e -> getUI().ifPresent(ui -> ui.navigate(ExplorerView.class)));

        Button disconnectBtn = new Button("Disconnect", VaadinIcon.SIGN_OUT.create());
        disconnectBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        disconnectBtn.addClickListener(e -> {
            databaseService.disconnect();
            getUI().ifPresent(ui -> ui.navigate(ConnectionView.class));
        });

        header.add(title);
        header.setFlexGrow(1, title);
        header.add(backBtn, disconnectBtn);
        header.setAlignItems(Alignment.CENTER);

        add(header);
    }

    private void createQueryEditor() {
        VerticalLayout editorLayout = new VerticalLayout();
        editorLayout.setPadding(true);
        editorLayout.setSpacing(true);
        editorLayout.getStyle().set("background-color", "#f5f5f5");

        H3 editorTitle = new H3("SQL Query Editor");
        editorTitle.getStyle().set("color", "#1976d2").set("margin-top", "0");

        queryTextArea = new TextArea();
        queryTextArea.setWidthFull();
        queryTextArea.setHeight("200px");
        queryTextArea.setPlaceholder("Enter your SQL query here...\n\nExample:\nSELECT * FROM users WHERE id < 10;");
        queryTextArea.getStyle()
                .set("font-family", "monospace")
                .set("font-size", "14px");

        HorizontalLayout buttonLayout = new HorizontalLayout();
        buttonLayout.setSpacing(true);

        Button executeBtn = new Button("Execute Query", VaadinIcon.PLAY.create());
        executeBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        //executeBtn.addClickListener(e -> executeQuery());

        Button clearBtn = new Button("Clear", VaadinIcon.TRASH.create());
        clearBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        clearBtn.addClickListener(e -> {
            queryTextArea.clear();
            resultsLayout.removeAll();
            executionInfo.setText("");
        });

        Button sampleBtn = new Button("Load Sample Query", VaadinIcon.LIGHTBULB.create());
        sampleBtn.addClickListener(e -> {
            queryTextArea.setValue("SELECT * FROM information_schema.tables WHERE table_schema = DATABASE() LIMIT 10;");
        });

        buttonLayout.add(executeBtn, clearBtn, sampleBtn);

        executionInfo = new Paragraph();
        executionInfo.getStyle()
                .set("color", "#666")
                .set("font-size", "12px")
                .set("font-style", "italic");

        editorLayout.add(editorTitle, queryTextArea, buttonLayout, executionInfo);
        add(editorLayout);
    }

    private void createResultsArea() {
        resultsLayout = new VerticalLayout();
        resultsLayout.setPadding(true);
        resultsLayout.setSpacing(true);
        resultsLayout.setSizeFull();

        H3 resultsTitle = new H3("Query Results");
        resultsTitle.getStyle().set("color", "#1976d2");
        resultsLayout.add(resultsTitle);

        add(resultsLayout);
        setFlexGrow(1, resultsLayout);
    }

    /*private void executeQuery() {
        String query = queryTextArea.getValue().trim();

        if (query.isEmpty()) {
            Notification.show("Please enter a SQL query")
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }

        resultsLayout.removeAll();

        // Add loading indicator
        Div loadingDiv = new Div();
        loadingDiv.getStyle()
                .set("padding", "20px")
                .set("text-align", "center")
                .set("background-color", "#e3f2fd")
                .set("border-radius", "8px");

        Paragraph loadingText = new Paragraph("⏳ Executing query...");
        loadingText.getStyle()
                .set("color", "#1976d2")
                .set("font-weight", "bold")
                .set("margin", "0");

        loadingDiv.add(loadingText);
        resultsLayout.add(loadingDiv);

        // Execute query in background thread
        new Thread(() -> {
            try {
                long startTime = System.currentTimeMillis();
                DatabaseService.QueryResult result = databaseService.executeQuery(query);
                long duration = System.currentTimeMillis() - startTime;

                getUI().ifPresent(ui -> ui.access(() -> {
                    resultsLayout.remove(loadingDiv);

                    if (result.isSuccess()) {
                        displayResults(result, duration);
                    } else {
                        displayError(result.getErrorMessage());
                    }
                }));

            } catch (Exception e) {
                getUI().ifPresent(ui -> ui.access(() -> {
                    resultsLayout.remove(loadingDiv);
                    displayError(e.getMessage());
                }));
            }
        }).start();
    }*/

    /*private void displayResults(DatabaseService.QueryResult result, long duration) {
        // Success message
        Div successDiv = new Div();
        successDiv.getStyle()
                .set("padding", "15px")
                .set("background-color", "#e8f5e9")
                .set("border-left", "4px solid #4caf50")
                .set("border-radius", "6px")
                .set("margin-bottom", "20px");

        Paragraph successMsg = new Paragraph(
                String.format("✓ Query executed successfully in %d ms", duration)
        );
        successMsg.getStyle()
                .set("color", "#2e7d32")
                .set("font-weight", "bold")
                .set("margin", "0");

        Paragraph rowCount = new Paragraph(
                String.format("Rows returned: %d", result.getRows().size())
        );
        rowCount.getStyle()
                .set("color", "#666")
                .set("font-size", "12px")
                .set("margin", "5px 0 0 0");

        successDiv.add(successMsg, rowCount);
        resultsLayout.add(successDiv);

        // Display data in grid
       if (!result.getRows().isEmpty()) {
            Grid<Map<String, Object>> grid = new Grid<>();
            grid.setWidthFull();
            grid.setHeight("500px");

            // Add columns dynamically based on result columns
            List<String> columns = result.getColumns();
            for (String columnName : columns) {
                grid.addColumn(row -> {
                    Object value = row.get(columnName);
                    return value != null ? value.toString() : "NULL";
                }).setHeader(columnName).setAutoWidth(true).setResizable(true);
            }

            grid.setItems(result.getRows());
            resultsLayout.add(grid);

            executionInfo.setText(String.format("Showing %d rows with %d columns",
                    result.getRows().size(), columns.size()));
        } else {
            Paragraph noData = new Paragraph("Query executed successfully but returned no data.");
            noData.getStyle().set("color", "#666").set("font-style", "italic");
            resultsLayout.add(noData);
            executionInfo.setText("Query executed successfully (0 rows affected)");
        }
    }*/

    private void displayError(String errorMessage) {
        Div errorDiv = new Div();
        errorDiv.getStyle()
                .set("padding", "15px")
                .set("background-color", "#ffebee")
                .set("border-left", "4px solid #d32f2f")
                .set("border-radius", "6px");

        H4 errorTitle = new H4("❌ Query Error");
        errorTitle.getStyle()
                .set("color", "#d32f2f")
                .set("margin-top", "0");

        Paragraph errorText = new Paragraph(errorMessage);
        errorText.getStyle()
                .set("color", "#666")
                .set("font-family", "monospace")
                .set("white-space", "pre-wrap")
                .set("background-color", "#fff")
                .set("padding", "10px")
                .set("border-radius", "4px");

        errorDiv.add(errorTitle, errorText);
        resultsLayout.add(errorDiv);

        executionInfo.setText("Query failed - see error details above");

        Notification.show("Query execution failed")
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
