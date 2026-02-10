package os.org.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.radiobutton.RadioGroupVariant;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import os.org.Service.DatabaseService;


@Route("")
public class ConnectionView extends VerticalLayout {

    private final DatabaseService databaseService;
    private boolean isAdvancedMode = false;

    // Simple mode fields
    private Select<String> databaseTypeSelect;
    private TextField hostField;
    private IntegerField portField;
    private TextField databaseNameField;
    private TextField usernameFieldSimple;
    private PasswordField passwordFieldSimple;

    // Advanced mode fields
    private TextField urlFieldAdvanced;
    private TextField usernameFieldAdvanced;
    private PasswordField passwordFieldAdvanced;

    private VerticalLayout simpleFormLayout;
    private VerticalLayout advancedFormLayout;

    public ConnectionView(DatabaseService databaseService) {
        this.databaseService = databaseService;

        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        setSizeFull();

        VerticalLayout mainContainer = new VerticalLayout();
        mainContainer.setWidth("700px");
        mainContainer.setPadding(true);
        mainContainer.setSpacing(true);
        mainContainer.getStyle()
                .set("background-color", "white")
                .set("border-radius", "12px")
                .set("box-shadow", "0 4px 20px rgba(0,0,0,0.15)");

        // Header
        H1 title = new H1("Database Explorer");
        title.getStyle().set("color", "#1976d2").set("margin-bottom", "5px");

        Paragraph description = new Paragraph("Connect to your database to visualize its structure");
        description.getStyle().set("color", "#666").set("margin-top", "0");

        // Mode Toggle
        RadioButtonGroup<String> modeToggle = new RadioButtonGroup<>();
        modeToggle.setLabel("Connection Mode");
        modeToggle.setItems("Simple Mode", "Advanced Mode");
        modeToggle.setValue("Simple Mode");
        modeToggle.addThemeVariants(RadioGroupVariant.LUMO_HELPER_ABOVE_FIELD);

        Span modeHelp = new Span("💡 Simple Mode: For users not familiar with JDBC URLs");
        modeHelp.getStyle()
                .set("font-size", "12px")
                .set("color", "#1976d2")
                .set("display", "block")
                .set("margin-top", "5px")
                .set("font-style", "italic");

        // Simple Form
        simpleFormLayout = createSimpleForm();
        simpleFormLayout.setVisible(true);

        // Advanced Form
        advancedFormLayout = createAdvancedForm();
        advancedFormLayout.setVisible(false);

        // Mode toggle listener
        modeToggle.addValueChangeListener(e -> {
            isAdvancedMode = "Advanced Mode".equals(e.getValue());
            simpleFormLayout.setVisible(!isAdvancedMode);
            advancedFormLayout.setVisible(isAdvancedMode);

            if (isAdvancedMode) {
                modeHelp.setText("⚙️ Advanced Mode: For IT professionals using custom JDBC URLs");
            } else {
                modeHelp.setText("💡 Simple Mode: For users not familiar with JDBC URLs");
            }
        });

        // Buttons
        HorizontalLayout buttonLayout = createButtonLayout();

        mainContainer.add(title, description, modeToggle, modeHelp, simpleFormLayout, advancedFormLayout, buttonLayout);

        add(mainContainer);

        getStyle().set("background", "linear-gradient(135deg, #667eea 0%, #764ba2 100%)");
    }

    private VerticalLayout createSimpleForm() {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        layout.setSpacing(true);

        // Database Type Selector
        databaseTypeSelect = new Select<>();
        databaseTypeSelect.setLabel("Database Type");
        databaseTypeSelect.setItems("MySQL", "PostgreSQL", "SQL Server","ORACLE", "H2 (Testing)");
        databaseTypeSelect.setValue("MySQL");
        databaseTypeSelect.setWidth("100%");
        databaseTypeSelect.setHelperText("Select your database system");

        // Host Field
        hostField = new TextField("Server Address (Host)");
        hostField.setWidth("100%");
        hostField.setPlaceholder("localhost or 192.168.1.100");
        hostField.setValue("localhost");
        hostField.setHelperText("The server where your database is running");

        // Port Field
        portField = new IntegerField("Port");
        portField.setWidth("100%");
        portField.setValue(3306);
        portField.setHelperText("Default port for the selected database");
        portField.setMin(1);
        portField.setMax(65535);

        // Database Name Field
        databaseNameField = new TextField("Database Name");
        databaseNameField.setWidth("100%");
        databaseNameField.setPlaceholder("myDatabase");
        databaseNameField.setHelperText("The name of your database");

        // Username Field
        usernameFieldSimple = new TextField("Username");
        usernameFieldSimple.setWidth("100%");
        usernameFieldSimple.setPlaceholder("root");
        usernameFieldSimple.setValue("root");

        // Password Field
        passwordFieldSimple = new PasswordField("Password");
        passwordFieldSimple.setWidth("100%");
        passwordFieldSimple.setPlaceholder("Enter password");

        // Update port when database type changes
        /*databaseTypeSelect.addValueChangeListener(e -> {
            switch (e.getValue()) {
                case "MySQL":
                    portField.setValue(3306);
                    break;
                case "PostgreSQL":
                    portField.setValue(5432);
                    break;
                case "SQL Server":
                    portField.setValue(1433);
                    break;
                case "ORACLE":
                    portField.setValue(1521);
                    break;
                case "H2 (Testing)":
                    portField.setValue(9092);
                    hostField.setValue("mem");
                    hostField.setHelperText("H2 uses in-memory database (mem) or file path");
                    break;
            }
        });*/

        layout.add(databaseTypeSelect, hostField, portField, databaseNameField,
                usernameFieldSimple, passwordFieldSimple);

        return layout;
    }

    private VerticalLayout createAdvancedForm() {
        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        layout.setSpacing(true);

        urlFieldAdvanced = new TextField("JDBC URL");
        urlFieldAdvanced.setWidth("100%");
        urlFieldAdvanced.setPlaceholder("jdbc:mysql://localhost:3306/mydb");
        urlFieldAdvanced.setValue("jdbc:mysql://localhost:3306/test");
        urlFieldAdvanced.setHelperText("Examples: jdbc:mysql://localhost:3306/db | jdbc:postgresql://localhost:5432/db | jdbc:sqlserver://localhost:1433;databaseName=db");

        usernameFieldAdvanced = new TextField("Username");
        usernameFieldAdvanced.setWidth("100%");
        usernameFieldAdvanced.setPlaceholder("root");
        usernameFieldAdvanced.setValue("root");

        passwordFieldAdvanced = new PasswordField("Password");
        passwordFieldAdvanced.setWidth("100%");
        passwordFieldAdvanced.setPlaceholder("Enter password");

        layout.add(urlFieldAdvanced, usernameFieldAdvanced, passwordFieldAdvanced);

        return layout;
    }

    private HorizontalLayout createButtonLayout() {
        HorizontalLayout buttonLayout = new HorizontalLayout();
        buttonLayout.setWidthFull();
        buttonLayout.setSpacing(true);

        Button testButton = new Button("Test Connection");
        testButton.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        testButton.setWidth("50%");
        testButton.addClickListener(event -> testConnection(testButton));

        Button connectButton = new Button("Connect");
        connectButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        connectButton.setWidth("40%");
        connectButton.addClickListener(event -> connect(connectButton));

        buttonLayout.add(testButton, connectButton);

        return buttonLayout;
    }

    private String buildJdbcUrl() {
        if (isAdvancedMode) {
            return urlFieldAdvanced.getValue();
        }

        // Build JDBC URL from simple form
        String dbType = databaseTypeSelect.getValue();
        String host = hostField.getValue();
        int port = portField.getValue();
        String dbName = databaseNameField.getValue();

        switch (dbType) {
            case "MySQL":
                return String.format("jdbc:mysql://%s:%d/%s", host, port, dbName);
            case "PostgreSQL":
                return String.format("jdbc:postgresql://%s:%d/%s", host, port, dbName);
            case "SQL Server":
                return String.format("jdbc:sqlserver://%s:%d;databaseName=%s;encrypt=true;trustServerCertificate=true",
                        host, port, dbName);
            case "H2 (Testing)":
                if ("mem".equals(host)) {
                    return String.format("jdbc:h2:mem:%s", dbName);
                } else {
                    return String.format("jdbc:h2:tcp://%s:%d/%s", host, port, dbName);
                }
            default:
                return "";
        }
    }

    private String getUsername() {
        return isAdvancedMode ? usernameFieldAdvanced.getValue() : usernameFieldSimple.getValue();
    }

    private String getPassword() {
        return isAdvancedMode ? passwordFieldAdvanced.getValue() : passwordFieldSimple.getValue();
    }

    private boolean validateFields() {
        if (isAdvancedMode) {
            if (urlFieldAdvanced.getValue().isEmpty() || usernameFieldAdvanced.getValue().isEmpty()) {
                Notification.show("Please fill in all required fields")
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return false;
            }
        } else {
            if (hostField.getValue().isEmpty() || databaseNameField.getValue().isEmpty() ||
                    usernameFieldSimple.getValue().isEmpty()) {
                Notification.show("Please fill in all required fields")
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return false;
            }
        }
        return true;
    }

    private void testConnection(Button testButton) {
        if (!validateFields()) return;

        String url = buildJdbcUrl();
        String username = getUsername();
        String password = getPassword();

        try {
            testButton.setEnabled(false);
            testButton.setText("Testing...");

            boolean success = databaseService.testConnection(url, username, password);

            if (success) {
                Notification notification = new Notification(
                        "✓ Connection test successful!",
                        3000
                );
                notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                notification.open();
            } else {
                Notification.show("Connection test failed")
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }

        } catch (Exception e) {
            Notification notification = new Notification(
                    "Test failed: " + e.getMessage(),
                    5000
            );
            notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
            notification.open();
        } finally {
            testButton.setEnabled(true);
            testButton.setText("Test Connection");
        }
    }

    private void connect(Button connectButton) {
        if (!validateFields()) return;

        String url = buildJdbcUrl();
        String username = getUsername();
        String password = getPassword();

        try {
            connectButton.setEnabled(false);
            connectButton.setText("Connecting...");

            databaseService.connect(url, username, password);

            Notification.show("Connected successfully!")
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);

            getUI().ifPresent(ui -> ui.navigate(ExplorerView.class));

        } catch (Exception e) {
            connectButton.setEnabled(true);
            connectButton.setText("Connect");

            Notification notification = new Notification(
                    "Connection failed: " + e.getMessage(),
                    5000
            );
            notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
            notification.open();
        }
    }
}