package com.farm.ui;

import com.farm.model.Role;
import com.farm.model.User;
import com.farm.persistence.JsonDataStore;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainShell extends BorderPane {
    private final AppContext ctx;
    private final JsonDataStore localStore;
    private final Map<String, Button> navButtons = new HashMap<>();
    private final StackPane contentArea = new StackPane();
    private Label storageBadge;
    private String currentScreenName = "Dashboard";

    public MainShell(AppContext ctx) {
        this(ctx, null);
    }

    public MainShell(AppContext ctx, JsonDataStore localStore) {
        this.ctx = ctx;
        this.localStore = localStore;
        setLeft(buildSidebar());
        contentArea.setPadding(new Insets(24));
        setCenter(contentArea);

        ctx.setOnSyncStatusChanged(this::updateStorageBadge);
        showScreen("Dashboard");
    }

    private void updateStorageBadge(String status) {
        if (storageBadge == null) return;
        storageBadge.setText(status);
        storageBadge.getStyleClass().removeAll("badge-green", "badge-orange", "badge-red", "badge-gray");
        if (status.contains("Online")) {
            storageBadge.getStyleClass().add("badge-green");
        } else if (status.contains("Syncing") || status.contains("Reloading")) {
            storageBadge.getStyleClass().add("badge-orange");
        } else if (status.contains("Error") || status.contains("Offline")) {
            storageBadge.getStyleClass().add("badge-red");
        } else {
            storageBadge.getStyleClass().add("badge-gray");
        }
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(8);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(235);

        Label brand = new Label("FARM\nMANAGEMENT");
        brand.getStyleClass().add("brand-title");
        brand.setPadding(new Insets(0, 0, 16, 6));

        VBox navContainer = new VBox(6);
        User currentUser = ctx.getCurrentUser();
        List<String> allowedScreens = currentUser.getAllowedScreens();

        navButtons.clear();
        for (String screenName : allowedScreens) {
            String buttonLabel = screenName.equals("Dashboard") ? "Dashboard (Today)" : screenName;
            Button btn = new Button(buttonLabel);
            btn.getStyleClass().add("nav-button");
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setOnAction(e -> showScreen(screenName));
            navButtons.put(screenName, btn);
            navContainer.getChildren().add(btn);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        storageBadge = new Label(ctx.getStorageLabel());
        storageBadge.getStyleClass().add("badge");
        updateStorageBadge(ctx.getStorageLabel());

        Button syncBtn = new Button(ctx.isCloudEnabled() ? "Sync Cloud Data" : "Reload Data");
        syncBtn.getStyleClass().add("btn-secondary");
        syncBtn.setMaxWidth(Double.MAX_VALUE);
        syncBtn.setOnAction(e -> {
            syncBtn.setDisable(true);
            ctx.reloadFromStoreAsync(
                    () -> showScreen(currentScreenName),
                    () -> syncBtn.setDisable(false)
            );
        });

        VBox footer = new VBox(8, storageBadge, syncBtn);

        if (currentUser.getRole() == Role.ADMIN && localStore != null) {
            Button settingsBtn = new Button("Cloud & Email Settings");
            settingsBtn.getStyleClass().add("btn-secondary");
            settingsBtn.setMaxWidth(Double.MAX_VALUE);
            settingsBtn.setOnAction(e -> new CloudSettingsModal(ctx, localStore, () -> {
                setLeft(buildSidebar());
                showScreen(currentScreenName);
            }).showAndWait());
            footer.getChildren().add(settingsBtn);
        }

        Label userLabel = new Label(currentUser.getFullName() + " (" + currentUser.getRole().getDisplayName() + ")");
        userLabel.setStyle("-fx-text-fill: #e5e7eb; -fx-font-size: 13px; -fx-font-weight: bold;");
        userLabel.setPadding(new Insets(4, 0, 2, 4));

        Button logoutBtn = new Button("Log Out");
        logoutBtn.getStyleClass().add("btn-secondary");
        logoutBtn.setMaxWidth(Double.MAX_VALUE);
        logoutBtn.setOnAction(e -> ctx.logout());

        footer.getChildren().addAll(userLabel, logoutBtn);
        footer.setAlignment(Pos.BOTTOM_LEFT);

        sidebar.getChildren().addAll(brand, navContainer, spacer, footer);
        return sidebar;
    }

    public void showScreen(String screenName) {
        User currentUser = ctx.getCurrentUser();
        if (currentUser == null || !currentUser.getAllowedScreens().contains(screenName)) {
            return;
        }
        this.currentScreenName = screenName;
        navButtons.forEach((name, btn) -> {
            btn.getStyleClass().remove("nav-button-active");
            if (name.equals(screenName)) {
                btn.getStyleClass().add("nav-button-active");
            }
        });

        Node view = switch (screenName) {
            case "Dashboard" -> new DashboardView(ctx);
            case "Livestock" -> new LivestockView(ctx);
            case "Inventory" -> new InventoryView(ctx);
            case "Rations" -> new RationsView(ctx);
            case "Veterinary" -> new VeterinaryView(ctx);
            case "Yield Analytics" -> new FinanceView(ctx);
            case "Staff & Admin" -> new StaffView(ctx);
            case "Audit Log" -> new AuditView(ctx);
            case "Production" -> new ProductionView(ctx);
            default -> new DashboardView(ctx);
        };

        contentArea.getChildren().setAll(view);
    }
}
