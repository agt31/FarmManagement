package com.farm.ui;

import com.farm.model.User;
import com.farm.persistence.JsonDataStore;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class LoginView extends StackPane {
    private final AppContext ctx;
    private final JsonDataStore localStore;

    public LoginView(AppContext ctx) {
        this(ctx, null);
    }

    public LoginView(AppContext ctx, JsonDataStore localStore) {
        this.ctx = ctx;
        this.localStore = localStore;
        buildUI();
    }

    private void buildUI() {
        getChildren().clear();
        setStyle("-fx-background-color: #121314;");

        VBox card = new VBox(14);
        card.getStyleClass().add("card");
        card.setMaxWidth(410);
        card.setMaxHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        card.setPadding(new Insets(32));
        card.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("FARM MANAGEMENT");
        title.getStyleClass().add("page-title");
        title.setMaxWidth(Double.MAX_VALUE);
        title.setAlignment(Pos.CENTER);

        Label subtitle = new Label("LIVESTOCK & FARM OPERATIONS");
        subtitle.getStyleClass().add("brand-subtitle");
        subtitle.setMaxWidth(Double.MAX_VALUE);
        subtitle.setAlignment(Pos.CENTER);

        Label modeBadge = new Label(ctx.getStorageLabel());
        modeBadge.getStyleClass().addAll("badge", ctx.isCloudEnabled() ? "badge-green" : "badge-gray");
        VBox badgeWrap = new VBox(modeBadge);
        badgeWrap.setAlignment(Pos.CENTER);

        Label userLabel = new Label("USERNAME");
        userLabel.getStyleClass().add("field-label");
        TextField usernameField = new TextField();
        usernameField.setPromptText("example: gokmen");

        Label passLabel = new Label("PASSWORD");
        passLabel.getStyleClass().add("field-label");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("••••••••");

        Label errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 12px;");
        errorLabel.setVisible(false);

        Button loginBtn = new Button("LOG IN");
        loginBtn.getStyleClass().add("btn-primary");
        loginBtn.setMaxWidth(Double.MAX_VALUE);

        Button forgotBtn = new Button("Forgot your password? Click here to reset.");
        forgotBtn.getStyleClass().add("link-button");
        forgotBtn.setMaxWidth(Double.MAX_VALUE);
        forgotBtn.setOnAction(e -> ctx.navigateToResetPassword());

        Button settingsBtn = new Button("Cloud & Email Settings");
        settingsBtn.getStyleClass().add("link-button");
        settingsBtn.setMaxWidth(Double.MAX_VALUE);
        settingsBtn.setOnAction(e -> {
            if (localStore != null) {
                new CloudSettingsModal(ctx, localStore, this::buildUI).showAndWait();
            }
        });

        Runnable handleLogin = () -> {
            String u = usernameField.getText();
            String p = passwordField.getText();
            User authenticated = ctx.getFarmData().authenticate(u, p);
            if (authenticated != null) {
                errorLabel.setVisible(false);
                ctx.setCurrentUser(authenticated);
                ctx.recordAudit("Login", "Session", authenticated.getUserId(), "");
                ctx.save();
                ctx.navigateToMainApp();
            } else {
                errorLabel.setText("Invalid username or password.");
                errorLabel.setVisible(true);
            }
        };

        loginBtn.setOnAction(e -> handleLogin.run());
        usernameField.setOnAction(e -> passwordField.requestFocus());
        passwordField.setOnAction(e -> handleLogin.run());

        card.getChildren().addAll(
                title, subtitle, badgeWrap,
                new VBox(6, userLabel, usernameField),
                new VBox(6, passLabel, passwordField),
                errorLabel,
                loginBtn,
                forgotBtn,
                settingsBtn
        );

        getChildren().add(card);
        StackPane.setAlignment(card, Pos.CENTER);
    }
}
