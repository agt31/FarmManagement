package com.farm;

import com.farm.model.FarmData;
import com.farm.persistence.DataStore;
import com.farm.persistence.JsonDataStore;
import com.farm.ui.*;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;
import java.time.LocalDateTime;

public class MainApp extends Application {
    private Stage primaryStage;
    private AppContext ctx;
    private Timeline automationTimer;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;

        DataStore store = new JsonDataStore("farm_data.json");
        FarmData farmData = store.load();
        store.save(farmData);

        this.ctx = new AppContext(farmData, store);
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
            ctx.save();
        });

        showLogin();
        stage.show();
    }

    private void startBackgroundAutomation() {
        automationTimer = new Timeline(new KeyFrame(Duration.seconds(60), e -> {
            ctx.getFarmData().getEngine().generateDutyTasks(LocalDateTime.now());
            ctx.save();
        }));
        automationTimer.setCycleCount(Timeline.INDEFINITE);
        automationTimer.play();
    }

    private void showLogin() {
        setRoot(new LoginView(ctx));
    }

    private void showResetPassword() {
        setRoot(new ResetPasswordView(ctx));
    }

    private void showMainShell() {
        setRoot(new MainShell(ctx));
    }

    private void setRoot(Parent root) {
        if (primaryStage.getScene() == null) {
            Scene scene = new Scene(root, 1240, 760);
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
