package com.farm;

import com.farm.model.FarmData;
import com.farm.persistence.CloudSyncedDataStore;
import com.farm.persistence.DataStore;
import com.farm.persistence.FirebaseDataStore;
import com.farm.persistence.JsonDataStore;
import com.farm.ui.*;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

public class MainApp extends Application {
    private Stage primaryStage;
    private AppContext ctx;
    private JsonDataStore localStore;
    private Timeline automationTimer;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;

        Path dataPath = resolveDataPath();
        this.localStore = new JsonDataStore(dataPath.toString());
        FirebaseDataStore firebaseStore = new FirebaseDataStore();

        DataStore activeStore;
        boolean cloudEnabled = false;
        String storageLabel = "Storage: Local JSON";
        FarmData farmData;

        if (firebaseStore.isConfigured()) {
            CloudSyncedDataStore syncedStore = new CloudSyncedDataStore(firebaseStore, localStore);
            try {
                farmData = syncedStore.load();
                activeStore = syncedStore;
                cloudEnabled = true;
                storageLabel = "Cloud: Firebase Online";
            } catch (IOException cloudError) {
                if (!confirmOfflineFallback(stage, cloudError.getMessage())) {
                    Platform.exit();
                    return;
                }
                farmData = loadLocalWithRecovery(stage, localStore);
                if (farmData == null) return;
                activeStore = localStore;
                storageLabel = "Storage: Offline Cache";
            }
        } else {
            farmData = loadLocalWithRecovery(stage, localStore);
            if (farmData == null) return;
            activeStore = localStore;
        }

        boolean initializedDefaults = farmData.initializeDefaultAccountPasswords();
        if (initializedDefaults || !localStore.exists()) {
            try {
                activeStore.save(farmData);
            } catch (IOException e) {
                showStartupError(stage, e.getMessage());
                return;
            }
        }

        this.ctx = new AppContext(farmData, activeStore, cloudEnabled, storageLabel);
        this.ctx.setPrimaryWindow(stage);
        this.ctx.setNavigationHandlers(
                this::showMainShell,
                this::showLogin,
                this::showResetPassword,
                this::showLogin
        );

        startBackgroundAutomation();

        stage.setTitle("Farm Management Application");
        stage.setMinWidth(1080);
        stage.setMinHeight(680);
        stage.setOnCloseRequest(e -> {
            if (automationTimer != null) automationTimer.stop();
            ctx.flushAndShutdown();
        });

        showLogin();
        stage.show();
    }

    private FarmData loadLocalWithRecovery(Stage stage, JsonDataStore store) {
        try {
            return store.load();
        } catch (IOException e) {
            if (!store.hasBackup() || !confirmBackupRestore(stage, e.getMessage())) {
                showStartupError(stage, e.getMessage());
                return null;
            }
            try {
                store.restoreBackup();
                return store.load();
            } catch (IOException restoreError) {
                showStartupError(stage, restoreError.getMessage());
                return null;
            }
        }
    }

    private boolean confirmOfflineFallback(Stage stage, String cloudError) {
        ButtonType offlineButton = new ButtonType("Use Local Offline Mode");
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Could not connect to Firebase cloud database:\n" + cloudError
                        + "\n\nWould you like to open the local offline JSON cache instead?",
                offlineButton, ButtonType.CANCEL);
        alert.initOwner(stage);
        alert.setTitle("Cloud Connection Unavailable");
        alert.setHeaderText("Firebase Realtime Database could not be reached.");
        return alert.showAndWait().filter(offlineButton::equals).isPresent();
    }

    private boolean confirmBackupRestore(Stage stage, String loadError) {
        ButtonType restoreButton = new ButtonType("Restore Backup");
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "The primary farm data could not be opened:\n" + loadError
                        + "\n\nA backup is available. Restoring it will preserve the damaged file separately.",
                restoreButton, ButtonType.CANCEL);
        alert.initOwner(stage);
        alert.setTitle("Recover Farm Data");
        alert.setHeaderText("Farm data needs recovery.");
        return alert.showAndWait().filter(restoreButton::equals).isPresent();
    }

    private void showStartupError(Stage stage, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(stage);
        alert.setTitle("Farm Data Error");
        alert.setHeaderText("The application could not safely open or save its data.");
        alert.setContentText(message);
        alert.showAndWait();
        Platform.exit();
    }

    private Path resolveDataPath() {
        String configuredPath = System.getProperty("farm.data.path");
        if (configuredPath != null && !configuredPath.isBlank()) {
            return Path.of(configuredPath).toAbsolutePath().normalize();
        }

        Path dataDirectory = Path.of(System.getProperty("user.home"), ".farm-management-app");
        Path dataFile = dataDirectory.resolve("farm_data.json");
        if (Files.exists(dataFile)) {
            return dataFile;
        }

        Path workingDirectory = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        Path legacyFile = workingDirectory.resolve("farm_data.json");
        if (Files.notExists(legacyFile) && workingDirectory.getParent() != null) {
            Path parentLegacyFile = workingDirectory.getParent().resolve("farm_data.json");
            if (Files.exists(parentLegacyFile)) {
                legacyFile = parentLegacyFile;
            }
        }
        if (Files.exists(legacyFile)) {
            return legacyFile;
        }
        return dataFile;
    }

    private void startBackgroundAutomation() {
        automationTimer = new Timeline(new KeyFrame(Duration.seconds(60), e -> {
            // Only run automation when logged in, and only trigger async save if new tasks were actually produced
            if (ctx.getCurrentUser() == null) return;
            int beforeTasks = ctx.getFarmData().getTasks().size();
            LocalDateTime now = LocalDateTime.now();
            ctx.getFarmData().getEngine().generateDutyTasks(now);
            ctx.getFarmData().getEngine().generateTreatmentTasks(now);
            if (ctx.getFarmData().getTasks().size() > beforeTasks) {
                ctx.save();
            }
        }));
        automationTimer.setCycleCount(Timeline.INDEFINITE);
        automationTimer.play();
    }

    private void showLogin() {
        ctx.setOnSyncStatusChanged(null);
        setRoot(new LoginView(ctx, localStore));
    }

    private void showResetPassword() {
        ctx.setOnSyncStatusChanged(null);
        setRoot(new ResetPasswordView(ctx));
    }

    private void showMainShell() {
        setRoot(new MainShell(ctx, localStore));
    }

    private void setRoot(Parent root) {
        if (primaryStage.getScene() == null) {
            Scene scene = new Scene(root, 1240, 760, Color.web("#121314"));
            URL css = getClass().getResource("/com/farm/ui/application.css");
            if (css != null) {
                scene.getStylesheets().add(css.toExternalForm());
            } else {
                System.err.println("Warning: application.css not found in classpath (/com/farm/ui/application.css)");
            }
            primaryStage.setScene(scene);
        } else {
            primaryStage.getScene().setRoot(root);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
