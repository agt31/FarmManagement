package com.farm.ui;

import com.farm.model.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.util.Comparator;
import java.util.List;

public class InventoryView extends VBox {
    private final AppContext ctx;
    private final ObservableList<InventoryItem> masterList = FXCollections.observableArrayList();
    private TableView<InventoryItem> table;
    private SortedList<InventoryItem> sorted;
    private Label footerCountLabel;

    public InventoryView(AppContext ctx) {
        this.ctx = ctx;
        setSpacing(16);
        masterList.setAll(ctx.getFarmData().getInventory());
        buildUI();
    }

    private void buildUI() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("INVENTORY & STOCK MANAGEMENT");
        title.getStyleClass().add("page-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button adjustBtn = new Button("+ Inventory Adjustment");
        adjustBtn.getStyleClass().add("btn-secondary");
        adjustBtn.setOnAction(e -> openAdjustmentModal(table.getSelectionModel().getSelectedItem()));

        Button addBtn = new Button("+ Add Item");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> openAddItemModal());

        header.getChildren().addAll(title, spacer, adjustBtn, addBtn);

        HBox controls = new HBox(12);
        controls.setAlignment(Pos.CENTER_LEFT);

        TextField searchField = new TextField();
        searchField.setPromptText("Search item name...");
        searchField.setPrefWidth(250);

        ComboBox<String> catFilter = new ComboBox<>(FXCollections.observableArrayList(
                "All (Feeds, Meds, Fuel)", "Feed", "Medication", "Fuel"));
        catFilter.setValue("All (Feeds, Meds, Fuel)");

        ComboBox<String> sortBox = new ComboBox<>(FXCollections.observableArrayList(
                "Quantity (High to Low)", "Quantity (Low to High)", "Name (A-Z)"));
        sortBox.setValue("Quantity (High to Low)");

        controls.getChildren().addAll(searchField, new Label("Category:"), catFilter, new Label("Sort by:"), sortBox);

        table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<InventoryItem, String> nameCol = new TableColumn<>("Item Name");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));

        TableColumn<InventoryItem, String> catCol = new TableColumn<>("Category");
        catCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategory().toString()));

        TableColumn<InventoryItem, String> stockCol = new TableColumn<>("In Stock");
        stockCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFormattedStock()));

        TableColumn<InventoryItem, String> threshCol = new TableColumn<>("Threshold");
        threshCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFormattedThreshold()));

        TableColumn<InventoryItem, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().toString()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(status);
                badge.getStyleClass().add("badge");
                switch (status) {
                    case "Normal" -> badge.getStyleClass().add("badge-green");
                    case "Low Stock" -> badge.getStyleClass().add("badge-orange");
                    default -> badge.getStyleClass().add("badge-red");
                }
                setGraphic(badge);
            }
        });

        table.getColumns().addAll(nameCol, catCol, stockCol, threshCol, statusCol);

        FilteredList<InventoryItem> filtered = new FilteredList<>(masterList, p -> true);
        sorted = new SortedList<>(filtered);

        Runnable updateFooterCount = () -> {
            if (footerCountLabel != null) {
                footerCountLabel.setText("Showing " + sorted.size() + " of " + masterList.size() + " items");
            }
        };

        Runnable applyFilters = () -> {
            String q = searchField.getText() == null ? "" : searchField.getText().toLowerCase().trim();
            String cat = catFilter.getValue();
            filtered.setPredicate(item -> {
                boolean mName = q.isEmpty() || item.getItemName().toLowerCase().contains(q);
                boolean mCat = cat == null || cat.startsWith("All") || item.getCategory().toString().equals(cat);
                return mName && mCat;
            });

            String sortMode = sortBox.getValue();
            if ("Quantity (Low to High)".equals(sortMode)) {
                sorted.setComparator(Comparator.comparingDouble(InventoryItem::getInStock));
            } else if ("Name (A-Z)".equals(sortMode)) {
                sorted.setComparator(Comparator.comparing(InventoryItem::getItemName, String.CASE_INSENSITIVE_ORDER));
            } else {
                sorted.setComparator(Comparator.comparingDouble(InventoryItem::getInStock).reversed());
            }
            updateFooterCount.run();
        };

        searchField.textProperty().addListener((o, ov, nv) -> applyFilters.run());
        catFilter.valueProperty().addListener((o, ov, nv) -> applyFilters.run());
        sortBox.valueProperty().addListener((o, ov, nv) -> applyFilters.run());
        sorted.addListener((ListChangeListener<InventoryItem>) c -> updateFooterCount.run());

        table.setItems(sorted);

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_LEFT);
        footerCountLabel = new Label("Showing " + masterList.size() + " of " + masterList.size() + " items");
        footerCountLabel.getStyleClass().add("page-subtitle");

        Region fSpacer = new Region();
        HBox.setHgrow(fSpacer, Priority.ALWAYS);

        Button reorderBtn = new Button("Reorder Draft");
        reorderBtn.getStyleClass().add("btn-primary");
        reorderBtn.setOnAction(e -> {
            List<InventoryItem> lowItems = ctx.getFarmData().getLowStockItems();
            int created = 0;
            for (InventoryItem item : lowItems) {
                if (ctx.getFarmData().getEngine().createAutoOrderTask(item) != null) {
                    created++;
                }
            }
            if (created > 0) {
                ctx.save();
            }
            javafx.scene.control.Alert info = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
            InputValidation.configureDialog(info, getScene() == null ? ctx.getPrimaryWindow() : getScene().getWindow());
            info.setTitle("Reorder Draft");
            info.setHeaderText("Purchase Order Draft Summary");
            info.setContentText(lowItems.isEmpty()
                    ? "All inventory items are currently above threshold."
                    : created + " new Auto-Order approval task(s) added to Admin Dashboard (" + lowItems.size() + " low-stock item(s) found).");
            info.showAndWait();
        });

        footer.getChildren().addAll(footerCountLabel, fSpacer, reorderBtn);
        applyFilters.run();
        getChildren().addAll(header, controls, table, footer);
    }

    private void openAdjustmentModal(InventoryItem preselected) {
        if (ctx.getFarmData().getInventory().isEmpty()) {
            InputValidation.showError(getScene() == null ? ctx.getPrimaryWindow() : getScene().getWindow(),
                    "Add at least one inventory item before adjusting stock.");
            return;
        }

        Stage modal = new Stage();
        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1b1d1f;");

        Label title = new Label("INVENTORY ADJUSTMENT");
        title.getStyleClass().add("page-title");

        ComboBox<InventoryItem> itemBox = new ComboBox<>(FXCollections.observableArrayList(ctx.getFarmData().getInventory()));
        itemBox.setMaxWidth(Double.MAX_VALUE);
        if (preselected != null) itemBox.setValue(preselected);
        else itemBox.setValue(ctx.getFarmData().getInventory().get(0));

        ToggleGroup modeGroup = new ToggleGroup();
        RadioButton restockRb = new RadioButton("Restock (+)");
        restockRb.setToggleGroup(modeGroup);
        RadioButton deductRb = new RadioButton("Deduct Usage (-)");
        deductRb.setToggleGroup(modeGroup);
        deductRb.setSelected(true);
        HBox modeRow = new HBox(16, restockRb, deductRb);

        TextField qtyField = new TextField("100");
        Label errorLabel = InputValidation.createCollapsibleErrorLabel();

        Label previewLabel = new Label("Preview: -");
        previewLabel.setStyle("-fx-background-color: #23272a; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #4ade80;");
        previewLabel.setMaxWidth(Double.MAX_VALUE);

        Runnable updatePreview = () -> {
            InventoryItem sel = itemBox.getValue();
            if (sel == null) return;
            try {
                double q = InputValidation.parseNonNegativeDouble(qtyField.getText(), "Quantity");
                if (deductRb.isSelected() && q > sel.getInStock()) {
                    previewLabel.setText(String.format("Insufficient stock (available: %,.0f %s)",
                            sel.getInStock(), sel.getUnit().getSymbol()));
                    previewLabel.setStyle("-fx-background-color: #2b1818; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #f87171;");
                    return;
                }
                double next = restockRb.isSelected() ? sel.getInStock() + q : Math.max(0, sel.getInStock() - q);
                if (!Double.isFinite(next)) throw new IllegalArgumentException("The resulting stock is out of range.");
                String nextStatus = next <= sel.getThreshold() * 0.5 ? "Critical"
                        : (next <= sel.getThreshold() ? "Low Stock" : "Normal");
                previewLabel.setText(String.format("New Balance: %,.0f %s  |  Status: %s",
                        next, sel.getUnit().getSymbol(), nextStatus));
                previewLabel.setStyle("-fx-background-color: #23272a; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #4ade80;");
            } catch (IllegalArgumentException ex) {
                previewLabel.setText(ex.getMessage());
                previewLabel.setStyle("-fx-background-color: #2b1818; -fx-padding: 10; -fx-background-radius: 6; -fx-text-fill: #f87171;");
            }
        };

        itemBox.valueProperty().addListener((o, ov, nv) -> updatePreview.run());
        qtyField.textProperty().addListener((o, ov, nv) -> updatePreview.run());
        modeGroup.selectedToggleProperty().addListener((o, ov, nv) -> updatePreview.run());
        updatePreview.run();

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> modal.close());

        Button saveBtn = new Button("Save Adjustment");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            InventoryItem sel = itemBox.getValue();
            if (sel == null) return;
            try {
                double q = InputValidation.parsePositiveDouble(qtyField.getText(), "Quantity");
                if (deductRb.isSelected() && q > sel.getInStock()) {
                    throw new IllegalArgumentException("Cannot deduct more than available stock (" + sel.getFormattedStock() + ").");
                }
                ctx.getFarmData().adjustInventory(sel, q, restockRb.isSelected());
                ctx.recordAudit(restockRb.isSelected() ? "Restocked" : "Deducted",
                        "Inventory", sel.getItemName(), "Quantity: " + q + " " + sel.getUnit().getSymbol());
                ctx.save();
                masterList.setAll(ctx.getFarmData().getInventory());
                table.refresh();
                modal.close();
            } catch (IllegalArgumentException ex) {
                InputValidation.showInlineError(errorLabel, ex.getMessage());
            }
        });

        footer.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title, field("Select Item", itemBox), modeRow,
                field("Quantity", qtyField), previewLabel, errorLabel, footer);

        InputValidation.configureModal(modal,
                getScene() == null ? ctx.getPrimaryWindow() : getScene().getWindow(),
                "Inventory Adjustment", root, 480, 450);
        modal.showAndWait();
    }

    private void openAddItemModal() {
        Stage modal = new Stage();
        VBox root = new VBox(12);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1b1d1f;");

        Label title = new Label("ADD NEW INVENTORY ITEM");
        title.getStyleClass().add("page-title");

        TextField nameField = new TextField();
        nameField.setPromptText("e.g., Barley Silage");

        ComboBox<ItemCategory> catBox = new ComboBox<>(FXCollections.observableArrayList(ItemCategory.values()));
        catBox.setValue(ItemCategory.FEED);
        catBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<UnitType> unitBox = new ComboBox<>(FXCollections.observableArrayList(UnitType.values()));
        unitBox.setValue(UnitType.KG);
        unitBox.setMaxWidth(Double.MAX_VALUE);

        // Automatically pick standard unit when category changes (medications must be ml for veterinary treatments)
        catBox.valueProperty().addListener((obs, oldCat, newCat) -> {
            if (newCat == ItemCategory.MEDICATION) {
                unitBox.setValue(UnitType.ML);
            } else if (newCat == ItemCategory.FUEL) {
                unitBox.setValue(UnitType.L);
            } else if (newCat == ItemCategory.FEED) {
                unitBox.setValue(UnitType.KG);
            }
        });

        TextField initQtyField = new TextField("1000");
        TextField threshField = new TextField("250");
        Label errorLabel = InputValidation.createCollapsibleErrorLabel();

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> modal.close());

        Button saveBtn = new Button("Save Item");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            try {
                String cleanName = nameField.getText() == null ? "" : nameField.getText().trim();
                if (cleanName.isEmpty()) {
                    throw new IllegalArgumentException("Item name is required.");
                }
                boolean duplicateName = ctx.getFarmData().getInventory().stream()
                        .anyMatch(existing -> existing.getItemName().equalsIgnoreCase(cleanName));
                if (duplicateName) {
                    throw new IllegalArgumentException("An inventory item with this name already exists.");
                }
                if (catBox.getValue() == ItemCategory.MEDICATION && unitBox.getValue() != UnitType.ML) {
                    throw new IllegalArgumentException("Medication items must use milliliters (ml) for veterinary dosing.");
                }
                InventoryItem item = new InventoryItem(
                        cleanName,
                        catBox.getValue(),
                        unitBox.getValue(),
                        InputValidation.parseNonNegativeDouble(initQtyField.getText(), "Initial quantity"),
                        InputValidation.parseNonNegativeDouble(threshField.getText(), "Threshold")
                );
                ctx.getFarmData().getInventory().add(item);
                ctx.getFarmData().getEngine().onStockChanged(item);
                ctx.recordAudit("Created", "Inventory", item.getItemName(), "Initial stock: " + item.getFormattedStock());
                ctx.save();
                masterList.setAll(ctx.getFarmData().getInventory());
                table.refresh();
                modal.close();
            } catch (IllegalArgumentException ex) {
                InputValidation.showInlineError(errorLabel, ex.getMessage());
            }
        });

        footer.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title,
                field("Item Name", nameField),
                field("Category", catBox),
                field("Unit of Measure", unitBox),
                field("Initial Quantity", initQtyField),
                field("Low-Stock Threshold", threshField),
                errorLabel,
                footer);

        InputValidation.configureModal(modal,
                getScene() == null ? ctx.getPrimaryWindow() : getScene().getWindow(),
                "Add New Inventory Item", root, 480, 560);
        modal.showAndWait();
    }

    private VBox field(String labelText, Control c) {
        Label l = new Label(labelText);
        l.getStyleClass().add("field-label");
        return new VBox(4, l, c);
    }
}
