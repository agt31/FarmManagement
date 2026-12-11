package com.farm.ui;

import com.farm.model.FarmData;
import com.farm.persistence.*;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class CloudSettingsModal extends Stage {
    private final AppContext ctx;
    private final JsonDataStore localStore;
    private final Runnable onSettingsSaved;

    public CloudSettingsModal(AppContext ctx, JsonDataStore localStore, Runnable onSettingsSaved) {
        this.ctx = ctx;
        this.localStore = localStore;
        this.onSettingsSaved = onSettingsSaved;
        buildUI();
    }

    private void buildUI() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1b1d1f;");

        Label title = new Label("CLOUD & EMAIL SETTINGS");
        title.getStyleClass().add("page-title");

        Label subtitle = new Label("Connect Firebase Realtime Database (Gson Online Sync) and your Password Reset Email Service.");
        subtitle.getStyleClass().add("page-subtitle");
        subtitle.setWrapText(true);

        TextField firebaseUrlField = new TextField(ConnectionConfig.getFirebaseUrl());
        firebaseUrlField.setPromptText("https://your-project-default-rtdb.europe-west1.firebasedatabase.app");

        TextField emailUrlField = new TextField(ConnectionConfig.getEmailServiceUrl());
        emailUrlField.setPromptText("https://your-email-service.onrender.com or http://localhost:10000");

        Label statusLabel = new Label("Saved to: " + ConnectionConfig.userConfigPath());
        statusLabel.setStyle("-fx-background-color: #202427; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #9ca3af;");
        statusLabel.setMaxWidth(Double.MAX_VALUE);
        statusLabel.setWrapText(true);

        Button testEmailBtn = new Button("Test Email Server");
        testEmailBtn.getStyleClass().add("btn-secondary");

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> close());

        Button saveBtn = new Button("Save & Connect");
        saveBtn.getStyleClass().add("btn-primary");

        testEmailBtn.setOnAction(e -> {
            String url = emailUrlField.getText().trim();
            if (url.isEmpty()) {
                setInfo(statusLabel, "Enter an Email Service URL first.", true);
                return;
            }
            if (!EmailService.isValidServiceUrl(url)) {
                setInfo(statusLabel, "Email Service URL must use https:// (or http://localhost).", true);
                return;
            }
            testEmailBtn.setDisable(true);
            saveBtn.setDisable(true);
            setNeutral(statusLabel, "Testing email service connection...");

            Task<String> healthTask = new Task<>() {
                @Override
                protected String call() throws Exception {
                    ConnectionConfig.saveUserSettings(firebaseUrlField.getText(), url);
                    return new EmailService().checkHealth();
                }
            };
            healthTask.setOnSucceeded(ev -> {
                testEmailBtn.setDisable(false);
                saveBtn.setDisable(false);
                setInfo(statusLabel, "Email service reachable! Health response: " + healthTask.getValue(), false);
            });
            healthTask.setOnFailed(ev -> {
                testEmailBtn.setDisable(false);
                saveBtn.setDisable(false);
                Throwable ex = healthTask.getException();
                setInfo(statusLabel, "Email service test failed: " + (ex == null ? "Unknown error" : ex.getMessage()), true);
            });
            Thread worker = new Thread(healthTask, "email-health-check");
            worker.setDaemon(true);
            worker.start();
        });

        saveBtn.setOnAction(e -> {
            String fbUrl = firebaseUrlField.getText().trim();
            String emUrl = emailUrlField.getText().trim();

            if (!fbUrl.isEmpty() && !new FirebaseDataStore(fbUrl).isConfigured()) {
                setInfo(statusLabel, "Firebase URL must use https:// (or http://localhost).", true);
                return;
            }
            if (!emUrl.isEmpty() && !EmailService.isValidServiceUrl(emUrl)) {
                setInfo(statusLabel, "Email Service URL must use https:// (or http://localhost).", true);
                return;
            }

            testEmailBtn.setDisable(true);
            saveBtn.setDisable(true);
            setNeutral(statusLabel, fbUrl.isEmpty() ? "Switching to Local JSON..." : "Connecting to Firebase...");

            record ConnectionResult(DataStore store, FarmData data, boolean cloud, String label) {}

            Task<ConnectionResult> connectTask = new Task<>() {
                @Override
                protected ConnectionResult call() throws Exception {
                    ConnectionConfig.saveUserSettings(fbUrl, emUrl);
                    if (!fbUrl.isEmpty()) {
                        FirebaseDataStore fbStore = new FirebaseDataStore(fbUrl);
                        CloudSyncedDataStore synced = new CloudSyncedDataStore(fbStore, localStore);
                        FarmData cloudData = synced.load();
                        cloudData.initializeDefaultAccountPasswords();
                        synced.save(cloudData);
                        return new ConnectionResult(synced, cloudData, true, "Cloud: Firebase Online");
                    } else {
                        FarmData localData = localStore.load();
                        localData.initializeDefaultAccountPasswords();
                        localStore.save(localData);
                        return new ConnectionResult(localStore, localData, false, "Storage: Local JSON");
                    }
                }
            };

            connectTask.setOnSucceeded(ev -> {
                ConnectionResult res = connectTask.getValue();
                ctx.switchStore(res.store(), res.data(), res.cloud(), res.label());
                if (onSettingsSaved != null) {
                    onSettingsSaved.run();
                }
                close();
            });
            connectTask.setOnFailed(ev -> {
                testEmailBtn.setDisable(false);
                saveBtn.setDisable(false);
                Throwable ex = connectTask.getException();
                setInfo(statusLabel, "Connection failed: " + (ex == null ? "Unknown error" : ex.getMessage()), true);
            });
            Thread worker = new Thread(connectTask, "cloud-connect");
            worker.setDaemon(true);
            worker.start();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox footer = new HBox(10, testEmailBtn, spacer, cancelBtn, saveBtn);
        footer.setAlignment(Pos.CENTER_LEFT);

        root.getChildren().addAll(
                title,
                subtitle,
                field("FIREBASE REALTIME DATABASE URL (ONLINE JSON)", firebaseUrlField),
                field("PASSWORD RESET EMAIL SERVICE URL", emailUrlField),
                statusLabel,
                footer
        );

        InputValidation.configureModal(this, ctx.getPrimaryWindow(), "Cloud & Email Service Settings", root, 580, 430);
    }

    private void setNeutral(Label label, String text) {
        label.setText(text);
        label.setStyle("-fx-background-color: #202427; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #fbbf24;");
    }

    private void setInfo(Label label, String text, boolean error) {
        label.setText(text);
        label.setStyle(error
                ? "-fx-background-color: #2b1818; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #f87171;"
                : "-fx-background-color: #16261d; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #4ade80;");
    }

    private VBox field(String labelText, Control c) {
        Label l = new Label(labelText);
        l.getStyleClass().add("field-label");
        return new VBox(4, l, c);
    }
}
