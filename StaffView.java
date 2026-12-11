package com.farm.ui;

import com.farm.model.Role;
import com.farm.model.User;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.regex.Pattern;

public class StaffView extends VBox {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final int MIN_PASSWORD_LENGTH = 4;

    private final AppContext ctx;
    private final ObservableList<User> masterUsers = FXCollections.observableArrayList();
    private TableView<User> table;

    public StaffView(AppContext ctx) {
        if (ctx.getCurrentUser() == null || ctx.getCurrentUser().getRole() != Role.ADMIN) {
            throw new SecurityException("Staff management is restricted to administrators.");
        }
        this.ctx = ctx;
        setSpacing(18);
        masterUsers.setAll(ctx.getFarmData().getUsers());
        buildUI();
    }

    private void buildUI() {
        Label accessTag = new Label("ADMIN ACCESS ONLY");
        accessTag.getStyleClass().add("admin-warning");

        Label title = new Label("STAFF & ADMIN MANAGEMENT");
        title.getStyleClass().add("page-title");

        Label subtitle = new Label("Manage team members, accounts, and roles (Admin Access)");
        subtitle.getStyleClass().add("page-subtitle");

        Button topAssignBtn = new Button("+ Assign Duties");
        topAssignBtn.getStyleClass().add("btn-primary");
        topAssignBtn.setOnAction(e -> openAssignDutiesModal());

        VBox headerBox = new VBox(4, accessTag, title, subtitle);

        HBox body = new HBox(20);
        VBox.setVgrow(body, Priority.ALWAYS);

        VBox leftPanel = buildTablePanel();
        HBox.setHgrow(leftPanel, Priority.ALWAYS);

        VBox rightForm = buildCreateAccountPanel();
        ScrollPane rightScroll = new ScrollPane(rightForm);
        rightScroll.setFitToWidth(true);
        rightScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        rightScroll.getStyleClass().add("scroll-pane");
        rightScroll.setPrefWidth(330);
        rightScroll.setMinWidth(300);

        body.getChildren().addAll(leftPanel, rightScroll);
        getChildren().addAll(headerBox, topAssignBtn, body);
    }

    private VBox buildTablePanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("card");

        HBox toolbar = new HBox(12);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        Label tableTitle = new Label("TEAM MEMBERS");
        tableTitle.getStyleClass().add("section-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        TextField searchField = new TextField();
        searchField.setPromptText("Search name, username, or role...");
        searchField.setPrefWidth(240);

        toolbar.getChildren().addAll(tableTitle, spacer, searchField);

        table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<User, String> idCol = new TableColumn<>("User ID");
        idCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUserId()));
        idCol.setMaxWidth(90);

        TableColumn<User, String> nameCol = new TableColumn<>("Full Name");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFullName()));

        TableColumn<User, String> userCol = new TableColumn<>("Username");
        userCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUsername()));

        TableColumn<User, String> emailCol = new TableColumn<>("Recovery Email");
        emailCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEmailAddress() == null || d.getValue().getEmailAddress().isBlank()
                        ? "Not set" : d.getValue().getEmailAddress()));

        TableColumn<User, String> roleCol = new TableColumn<>("Role / Tag");
        roleCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRole().getDisplayName()));
        roleCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String roleText, boolean empty) {
                super.updateItem(roleText, empty);
                if (empty || roleText == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(roleText);
                badge.getStyleClass().add("badge");
                switch (roleText) {
                    case "Admin" -> badge.getStyleClass().add("badge-red");
                    case "Veterinarian" -> badge.getStyleClass().add("badge-purple");
                    case "Coop Worker" -> badge.getStyleClass().add("badge-orange");
                    default -> badge.getStyleClass().add("badge-blue");
                }
                setGraphic(badge);
            }
        });

        TableColumn<User, String> actionCol = new TableColumn<>("Action");
        actionCol.setMinWidth(165);
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button delBtn = new Button("Delete");
            private final Button emailBtn = new Button("Set Email");
            private final HBox actions = new HBox(6, emailBtn, delBtn);
            {
                delBtn.getStyleClass().add("btn-danger");
                delBtn.setOnAction(e -> {
                    if (getIndex() < 0 || getIndex() >= getTableView().getItems().size()) return;
                    User u = getTableView().getItems().get(getIndex());
                    if (ctx.getFarmData().deleteUser(u)) {
                        ctx.recordAudit("Deleted", "User", u.getUserId(), u.getUsername());
                        ctx.save();
                        masterUsers.setAll(ctx.getFarmData().getUsers());
                    }
                });
                emailBtn.getStyleClass().add("btn-secondary");
                emailBtn.setOnAction(e -> {
                    if (getIndex() >= 0 && getIndex() < getTableView().getItems().size()) {
                        updateEmail(getTableView().getItems().get(getIndex()));
                    }
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    User u = getTableView().getItems().get(getIndex());
                    boolean hasEmail = u.getEmailAddress() != null && !u.getEmailAddress().isBlank();
                    emailBtn.setText(hasEmail ? "Edit Email" : "Set Email");
                    delBtn.setVisible(u.getRole() != Role.ADMIN);
                    delBtn.setManaged(u.getRole() != Role.ADMIN);
                    setGraphic(actions);
                }
            }
        });

        table.getColumns().addAll(idCol, nameCol, userCol, emailCol, roleCol, actionCol);

        FilteredList<User> filtered = new FilteredList<>(masterUsers, p -> true);
        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            String q = (newVal == null) ? "" : newVal.toLowerCase().trim();
            filtered.setPredicate(u -> q.isEmpty()
                    || u.getFullName().toLowerCase().contains(q)
                    || u.getUsername().toLowerCase().contains(q)
                    || u.getRole().getDisplayName().toLowerCase().contains(q));
        });
        table.setItems(filtered);

        panel.getChildren().addAll(toolbar, table);
        return panel;
    }

    private VBox buildCreateAccountPanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("card");

        Label formTitle = new Label("CREATE NEW ACCOUNT");
        formTitle.getStyleClass().add("section-title");

        TextField fullNameField = new TextField();
        fullNameField.setPromptText("Full Name");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");

        TextField emailField = new TextField();
        emailField.setPromptText("Recovery email (optional)");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password (min " + MIN_PASSWORD_LENGTH + " characters)");

        ComboBox<Role> roleBox = new ComboBox<>(FXCollections.observableArrayList(Role.values()));
        roleBox.setValue(Role.CATTLE_HANDLER);
        roleBox.setMaxWidth(Double.MAX_VALUE);

        Label feedback = new Label();
        feedback.setWrapText(true);
        feedback.setMaxWidth(Double.MAX_VALUE);
        feedback.setVisible(false);
        feedback.managedProperty().bind(feedback.visibleProperty());

        Button createBtn = new Button("+ Create Account");
        createBtn.getStyleClass().add("btn-primary");
        createBtn.setMaxWidth(Double.MAX_VALUE);

        Runnable handleCreate = () -> {
            String fullName = fullNameField.getText() == null ? "" : fullNameField.getText().trim();
            String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
            String emailAddress = emailField.getText() == null ? "" : emailField.getText().trim();
            String password = passwordField.getText() == null ? "" : passwordField.getText();
            Role role = roleBox.getValue();

            if (fullName.isEmpty()) {
                showFeedback(feedback, "Full Name is required.", true);
                return;
            }
            if (username.isEmpty() || username.contains(" ")) {
                showFeedback(feedback, "Enter a valid username (no spaces).", true);
                return;
            }
            if (password.length() < MIN_PASSWORD_LENGTH) {
                showFeedback(feedback, "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.", true);
                return;
            }
            if (!emailAddress.isEmpty() && !isValidEmail(emailAddress)) {
                showFeedback(feedback, "Enter a valid email address (e.g., user@example.com) or leave it blank.", true);
                return;
            }
            if (ctx.getFarmData().findUserByUsername(username) != null) {
                showFeedback(feedback, "Username \"" + username + "\" already exists.", true);
                return;
            }
            if (!emailAddress.isEmpty() && ctx.getFarmData().findUserByEmail(emailAddress) != null) {
                showFeedback(feedback, "This email address is already assigned to another account.", true);
                return;
            }

            String normalizedEmail = emailAddress.isEmpty() ? null : emailAddress;
            ctx.getFarmData().createUser(fullName, username, normalizedEmail, password, role);
            ctx.recordAudit("Created", "User", username, "Role: " + role.getDisplayName());
            if (!ctx.save()) return;
            masterUsers.setAll(ctx.getFarmData().getUsers());
            table.refresh();

            fullNameField.clear();
            usernameField.clear();
            emailField.clear();
            passwordField.clear();
            showFeedback(feedback, "Account \"" + username + "\" created successfully!", false);
        };

        createBtn.setOnAction(e -> handleCreate.run());
        passwordField.setOnAction(e -> handleCreate.run());

        panel.getChildren().addAll(
                formTitle,
                new VBox(4, label("Full Name"), fullNameField),
                new VBox(4, label("Username"), usernameField),
                new VBox(4, label("Recovery Email (Optional)"), emailField),
                new VBox(4, label("Password"), passwordField),
                new VBox(4, label("Assigned Role / Tag"), roleBox),
                feedback,
                createBtn
        );
        return panel;
    }

    private void showFeedback(Label label, String text, boolean error) {
        label.setText(text);
        label.setStyle(error
                ? "-fx-background-color: #2b1818; -fx-padding: 8 10 8 10; -fx-background-radius: 6; -fx-text-fill: #f87171; -fx-font-size: 12px;"
                : "-fx-background-color: #16261d; -fx-padding: 8 10 8 10; -fx-background-radius: 6; -fx-text-fill: #4ade80; -fx-font-size: 12px;");
        label.setVisible(true);
    }

    private Label label(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }

    private void updateEmail(User user) {
        TextInputDialog dialog = new TextInputDialog(user.getEmailAddress() == null ? "" : user.getEmailAddress());
        InputValidation.configureDialog(dialog, getScene() == null ? ctx.getPrimaryWindow() : getScene().getWindow());
        dialog.setTitle("Recovery Email");
        dialog.setHeaderText("Set the verified recovery address for " + user.getUsername());
        dialog.setContentText("Email address:");
        dialog.showAndWait().ifPresent(value -> {
            String emailAddress = value.trim();
            User existing = ctx.getFarmData().findUserByEmail(emailAddress);
            if (!isValidEmail(emailAddress)
                    || (existing != null && !existing.getUserId().equals(user.getUserId()))) {
                InputValidation.showError(getScene() == null ? ctx.getPrimaryWindow() : getScene().getWindow(),
                        "Enter a valid email that is not assigned to another account.");
                return;
            }
            String oldEmail = user.getEmailAddress();
            user.setEmailAddress(emailAddress);
            ctx.recordAudit("Updated recovery email", "User", user.getUserId(), "Recovery address changed.");
            if (ctx.save()) {
                masterUsers.setAll(ctx.getFarmData().getUsers());
                table.refresh();
            } else {
                user.setEmailAddress(oldEmail);
                ctx.getFarmData().getAuditEvents().remove(ctx.getFarmData().getAuditEvents().size() - 1);
            }
        });
    }

    private boolean isValidEmail(String emailAddress) {
        return EMAIL_PATTERN.matcher(emailAddress).matches();
    }

    private void openAssignDutiesModal() {
        AssignDutiesModal modal = new AssignDutiesModal(ctx);
        modal.showAndWait();
    }
}
