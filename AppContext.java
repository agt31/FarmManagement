package com.farm.ui;

import com.farm.model.AuditEvent;
import com.farm.model.FarmData;
import com.farm.model.User;
import com.farm.persistence.DataStore;
import com.farm.persistence.FarmGsonFactory;
import com.google.gson.Gson;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.stage.Window;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.concurrent.*;
import java.util.function.Consumer;

public class AppContext {
    private FarmData farmData;
    private DataStore dataStore;
    private boolean cloudEnabled;
    private String storageLabel;
    private User currentUser;
    private Window primaryWindow;

    private final Gson snapshotGson = FarmGsonFactory.create();
    private final ExecutorService saveExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "farm-data-saver");
        t.setDaemon(true);
        return t;
    });

    private Consumer<String> onSyncStatusChanged;
    private Runnable onLoginSuccess;
    private Runnable onLogout;
    private Runnable onShowResetPassword;
    private Runnable onBackToLogin;

    public AppContext(FarmData farmData, DataStore dataStore) {
        this(farmData, dataStore, false, "Storage: Local JSON");
    }

    public AppContext(FarmData farmData, DataStore dataStore, boolean cloudEnabled, String storageLabel) {
        this.farmData = farmData;
        this.dataStore = dataStore;
        this.cloudEnabled = cloudEnabled;
        this.storageLabel = storageLabel == null ? "Storage: Local JSON" : storageLabel;
    }

    public void setPrimaryWindow(Window primaryWindow) {
        this.primaryWindow = primaryWindow;
    }

    public Window getPrimaryWindow() {
        return primaryWindow;
    }

    public void setOnSyncStatusChanged(Consumer<String> listener) {
        this.onSyncStatusChanged = listener;
    }

    private void notifySyncStatus(String status) {
        Consumer<String> listener = this.onSyncStatusChanged;
        if (listener == null) return;
        if (Platform.isFxApplicationThread()) {
            listener.accept(status);
        } else {
            Platform.runLater(() -> listener.accept(status));
        }
    }

    public FarmData getFarmData() {
        return farmData;
    }

    public DataStore getDataStore() {
        return dataStore;
    }

    public boolean isCloudEnabled() {
        return cloudEnabled;
    }

    public String getStorageLabel() {
        return storageLabel;
    }

    public void switchStore(DataStore newStore, FarmData newData, boolean cloudEnabled, String storageLabel) {
        this.dataStore = newStore;
        this.farmData = newData;
        this.cloudEnabled = cloudEnabled;
        this.storageLabel = storageLabel;
        rebindCurrentUser(newData);
        notifySyncStatus(this.storageLabel);
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    /**
     * Snapshots FarmData to JSON immediately on the JavaFX thread (thread-safe, <1ms),
     * then writes to local disk and Firebase asynchronously on a single ordered background thread
     * so the UI NEVER freezes during network I/O.
     */
    public boolean save() {
        final String jsonSnapshot;
        final DataStore targetStore = this.dataStore;
        final boolean isCloud = this.cloudEnabled;
        final String defaultLabel = this.storageLabel;
        try {
            jsonSnapshot = snapshotGson.toJson(farmData);
        } catch (Exception e) {
            showAsyncError("Save Failed", "Farm data could not be serialized.", e.getMessage());
            return false;
        }

        if (isCloud) {
            notifySyncStatus("Cloud: Syncing...");
        }

        saveExecutor.submit(() -> {
            try {
                targetStore.saveRawJson(jsonSnapshot);
                if (isCloud) {
                    notifySyncStatus(defaultLabel);
                }
            } catch (IOException e) {
                System.err.println("Background save failed: " + e.getMessage());
                if (isCloud) {
                    notifySyncStatus("Cloud: Offline (Saved Locally)");
                } else {
                    showAsyncError("Save Failed", "Farm data could not be saved.", e.getMessage());
                }
            }
        });
        return true;
    }

    /**
     * Flushes any in-flight background saves cleanly when the application is closing.
     */
    public void flushAndShutdown() {
        try {
            String finalSnapshot = snapshotGson.toJson(farmData);
            DataStore targetStore = this.dataStore;
            Future<?> finalWrite = saveExecutor.submit(() -> {
                try {
                    targetStore.saveRawJson(finalSnapshot);
                } catch (IOException e) {
                    System.err.println("Final save on exit failed: " + e.getMessage());
                }
            });
            try {
                finalWrite.get(4, TimeUnit.SECONDS);
            } catch (Exception ignored) {
            }
        } catch (Exception ignored) {
        } finally {
            saveExecutor.shutdown();
        }
    }

    /**
     * Asynchronous reload so clicking "Sync Cloud Data" never freezes the UI.
     */
    public void reloadFromStoreAsync(Runnable onSuccess, Runnable onFinally) {
        final DataStore targetStore = this.dataStore;
        final String defaultLabel = this.storageLabel;
        notifySyncStatus(cloudEnabled ? "Cloud: Syncing..." : "Reloading...");

        Task<FarmData> loadTask = new Task<>() {
            @Override
            protected FarmData call() throws Exception {
                // Wait briefly for any queued save to finish before reading back
                Future<?> barrier = saveExecutor.submit(() -> {});
                barrier.get(5, TimeUnit.SECONDS);
                return targetStore.load();
            }
        };

        loadTask.setOnSucceeded(e -> {
            FarmData latest = loadTask.getValue();
            this.farmData = latest;
            rebindCurrentUser(latest);
            notifySyncStatus(defaultLabel);
            if (onSuccess != null) onSuccess.run();
            if (onFinally != null) onFinally.run();
        });

        loadTask.setOnFailed(e -> {
            Throwable err = loadTask.getException();
            notifySyncStatus(cloudEnabled ? "Cloud: Sync Error" : defaultLabel);
            showAsyncError("Sync Failed", "Latest farm data could not be loaded.",
                    err == null ? "Unknown error" : err.getMessage());
            if (onFinally != null) onFinally.run();
        });

        Thread worker = new Thread(loadTask, "farm-data-sync");
        worker.setDaemon(true);
        worker.start();
    }

    public boolean reloadFromStore() {
        try {
            FarmData latest = dataStore.load();
            this.farmData = latest;
            rebindCurrentUser(latest);
            return true;
        } catch (IOException e) {
            showAsyncError("Sync Failed", "Latest farm data could not be loaded.", e.getMessage());
            return false;
        }
    }

    private void rebindCurrentUser(FarmData latest) {
        if (this.currentUser == null || latest == null) return;
        String previousId = this.currentUser.getUserId();
        String previousUsername = this.currentUser.getUsername();
        User refreshed = latest.getUsers().stream()
                .filter(u -> u.getUserId().equals(previousId))
                .findFirst()
                .orElseGet(() -> latest.findUserByUsername(previousUsername));
        if (refreshed != null) {
            this.currentUser = refreshed;
        }
    }

    private void showAsyncError(String title, String header, String content) {
        Runnable show = () -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            InputValidation.configureDialog(alert, primaryWindow);
            alert.setTitle(title);
            alert.setHeaderText(header);
            alert.setContentText(content);
            alert.show(); // non-blocking show() avoids macOS modal deadlocks & Timeline IllegalStateException
        };
        if (Platform.isFxApplicationThread()) {
            Platform.runLater(show);
        } else {
            Platform.runLater(show);
        }
    }

    public void recordAudit(String action, String entityType, String entityId, String details) {
        User actor = currentUser;
        farmData.getAuditEvents().add(new AuditEvent(
                LocalDateTime.now(),
                actor == null ? "system" : actor.getUserId(),
                actor == null ? "System" : actor.getFullName(),
                action,
                entityType,
                entityId,
                details
        ));
    }

    public void setNavigationHandlers(Runnable onLoginSuccess, Runnable onLogout,
                                      Runnable onShowResetPassword, Runnable onBackToLogin) {
        this.onLoginSuccess = onLoginSuccess;
        this.onLogout = onLogout;
        this.onShowResetPassword = onShowResetPassword;
        this.onBackToLogin = onBackToLogin;
    }

    public void navigateToMainApp() {
        if (onLoginSuccess != null) onLoginSuccess.run();
    }

    public void logout() {
        recordAudit("Logout", "Session", currentUser == null ? "" : currentUser.getUserId(), "");
        save();
        this.currentUser = null;
        if (onLogout != null) onLogout.run();
    }

    public void navigateToResetPassword() {
        if (onShowResetPassword != null) onShowResetPassword.run();
    }

    public void navigateToLogin() {
        if (onBackToLogin != null) onBackToLogin.run();
    }
}
