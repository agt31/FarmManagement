package com.farm.ui;

import com.farm.model.User;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.Random;

public class ResetPasswordView extends StackPane {
    private final AppContext ctx;
    private String generatedCode;
    private User targetUser;

    public ResetPasswordView(AppContext ctx) {
        this.ctx = ctx;
        buildUI();
    }

    private void buildUI() {
        setStyle("-fx-background-color: #121314;");

        VBox card = new VBox(14);
        card.getStyleClass().add("card");
        card.setMaxWidth(440);
        card.setMaxHeight(440);
        card.setPadding(new Insets(30));

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("RESET PASSWORD");
        title.getStyleClass().add("page-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label badge = new Label("Recovery");
        badge.getStyleClass().addAll("badge", "badge-orange");
        header.getChildren().addAll(title, spacer, badge);

        Label subtitle = new Label("Enter your registered username to receive reset instructions.");
        subtitle.getStyleClass().add("page-subtitle");
        subtitle.setWrapText(true);

        Label userLabel = new Label("USERNAME / REGISTERED EMAIL");
        userLabel.getStyleClass().add("field-label");
        TextField userField = new TextField();
        userField.setPromptText("e.g., gokmen");

        Label infoLabel = new Label("A verification code will be generated for your account.");
        infoLabel.setStyle("-fx-background-color: #202427; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #9ca3af;");
        infoLabel.setMaxWidth(Double.MAX_VALUE);
        infoLabel.setWrapText(true);

        VBox verifyBox = new VBox(10);
        TextField codeField = new TextField();
        codeField.setPromptText("Enter 6-digit verification code");
        PasswordField newPassField = new PasswordField();
        newPassField.setPromptText("Enter new password");
        Button confirmResetBtn = new Button("Update Password");
        confirmResetBtn.getStyleClass().add("btn-primary");
        confirmResetBtn.setMaxWidth(Double.MAX_VALUE);
        verifyBox.getChildren().addAll(codeField, newPassField, confirmResetBtn);
        verifyBox.setVisible(false);
        verifyBox.setManaged(false);

        HBox buttons = new HBox(12);
        Button backBtn = new Button("Back to Login");
        backBtn.getStyleClass().add("btn-secondary");
        backBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(backBtn, Priority.ALWAYS);

        Button sendBtn = new Button("Send Code");
        sendBtn.getStyleClass().add("btn-primary");
        sendBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(sendBtn, Priority.ALWAYS);
        buttons.getChildren().addAll(backBtn, sendBtn);

        backBtn.setOnAction(e -> ctx.navigateToLogin());

        sendBtn.setOnAction(e -> {
            targetUser = ctx.getFarmData().findUserByUsername(userField.getText());
            if (targetUser == null) {
                infoLabel.setText("No account found with username: " + userField.getText());
                infoLabel.setStyle("-fx-background-color: #2b1818; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #f87171;");
                return;
            }
            generatedCode = String.format("%06d", new Random().nextInt(1_000_000));
            infoLabel.setText("Verification code sent! (Demo code: " + generatedCode + ")");
            infoLabel.setStyle("-fx-background-color: #16261d; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #4ade80;");
            verifyBox.setVisible(true);
            verifyBox.setManaged(true);
        });

        confirmResetBtn.setOnAction(e -> {
            if (targetUser == null || generatedCode == null) return;
            if (!generatedCode.equals(codeField.getText().trim())) {
                infoLabel.setText("Incorrect verification code.");
                infoLabel.setStyle("-fx-background-color: #2b1818; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #f87171;");
                return;
            }
            if (newPassField.getText().length() < 4) {
                infoLabel.setText("Password must be at least 4 characters.");
                return;
            }
            targetUser.setPassword(newPassField.getText());
            ctx.save();
            ctx.navigateToLogin();
        });

        card.getChildren().addAll(header, subtitle, new VBox(6, userLabel, userField), infoLabel, verifyBox, buttons);
        getChildren().add(card);
        StackPane.setAlignment(card, Pos.CENTER);
    }
}
