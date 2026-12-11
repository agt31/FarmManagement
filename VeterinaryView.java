package com.farm.ui;

import com.farm.model.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class VeterinaryView extends VBox {
    private final AppContext ctx;
    private final ObservableList<Treatment> visibleTreatments = FXCollections.observableArrayList();
    private final ObservableList<TreatmentPlan> visiblePlans = FXCollections.observableArrayList();
    private final Map<String, CheckBox> conditionFilters = new LinkedHashMap<>();
    private final Map<String, Label> conditionCountBadges = new LinkedHashMap<>();
    private TableView<Treatment> casesTable;
    private VBox conditionsListBox;
    private int selectedDays = 30; // <= 0 means View All

    public VeterinaryView(AppContext ctx) {
        this.ctx = ctx;
        setSpacing(16);
        buildUI();
        refreshTable();
    }

    private void buildUI() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("VETERINARY & HEALTH MANAGEMENT");
        title.getStyleClass().add("page-title");
        Label sub = new Label("Active Cases, Quarantine & Protocols");
        sub.getStyleClass().add("page-subtitle");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button logBtn = new Button("+ Log Treatment");
        logBtn.getStyleClass().add("btn-secondary");
        logBtn.setOnAction(e -> openLogTreatmentModal());

        Button protoBtn = new Button("+ Add Protocol");
        protoBtn.getStyleClass().add("btn-primary");
        protoBtn.setOnAction(e -> openAddProtocolModal());

        Button startPlanBtn = new Button("+ Start Protocol");
        startPlanBtn.getStyleClass().add("btn-primary");
        startPlanBtn.setOnAction(e -> openStartProtocolModal());

        header.getChildren().addAll(new VBox(4, title, sub), sp, logBtn, protoBtn, startPlanBtn);

        HBox periodRow = new HBox(10);
        int[] periods = {30, 90, 180, 365, -1};
        String[] labels = {"30 Days", "90 Days", "6 Months", "1 Year", "View All"};
        List<Button> pButtons = new ArrayList<>();

        for (int i = 0; i < periods.length; i++) {
            int days = periods[i];
            Button b = new Button(labels[i]);
            b.getStyleClass().add(days == selectedDays ? "btn-primary" : "btn-secondary");
            b.setOnAction(e -> {
                selectedDays = days;
                for (Button other : pButtons) {
                    other.getStyleClass().removeAll("btn-primary", "btn-secondary");
                    other.getStyleClass().add(other == b ? "btn-primary" : "btn-secondary");
                }
                refreshTable();
            });
            pButtons.add(b);
            periodRow.getChildren().add(b);
        }

        HBox body = new HBox(18);
        VBox.setVgrow(body, Priority.ALWAYS);

        VBox leftPanel = new VBox(12);
        leftPanel.getStyleClass().add("card");
        HBox.setHgrow(leftPanel, Priority.ALWAYS);

        Label tableTitle = new Label("HEALTH CASES & ACTIVE QUARANTINE");
        tableTitle.getStyleClass().add("section-title");

        casesTable = new TableView<>(visibleTreatments);
        casesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(casesTable, Priority.ALWAYS);

        TableColumn<Treatment, String> tagCol = new TableColumn<>("Tag ID");
        tagCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getAnimal() != null ? d.getValue().getAnimal().getTagId() : "-"));

        TableColumn<Treatment, String> statusCol = new TableColumn<>("Animal Status");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getHealthStatus().toString()));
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
                if ("Critical".equals(status)) badge.getStyleClass().add("badge-red");
                else if ("Healthy".equals(status)) badge.getStyleClass().add("badge-green");
                else badge.getStyleClass().add("badge-orange");
                setGraphic(badge);
            }
        });

        TableColumn<Treatment, String> diagCol = new TableColumn<>("Diagnosis");
        diagCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDiagnosis()));

        TableColumn<Treatment, String> quarCol = new TableColumn<>("Quarantine");
        quarCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().isQuarantined() ? "Quarantined" : "Normal Space"));
        quarCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String q, boolean empty) {
                super.updateItem(q, empty);
                if (empty || q == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(q);
                badge.getStyleClass().addAll("badge", "Quarantined".equals(q) ? "badge-green" : "badge-gray");
                setGraphic(badge);
            }
        });

        TableColumn<Treatment, String> medCol = new TableColumn<>("Assigned Meds");
        medCol.setCellValueFactory(d -> {
            Treatment t = d.getValue();
            if (t.getAssignedMed() != null) {
                return new SimpleStringProperty(t.getAssignedMed().getItemName() + String.format(" (%.0f ml)", t.getDosageMl()));
            }
            return new SimpleStringProperty(t.isExecuted() ? "-" : "Pending Treatment");
        });

        casesTable.getColumns().addAll(tagCol, statusCol, diagCol, quarCol, medCol);

        Label planTitle = new Label("ACTIVE TREATMENT PLANS");
        planTitle.getStyleClass().add("section-title");
        TableView<TreatmentPlan> planTable = new TableView<>(visiblePlans);
        planTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        planTable.setPrefHeight(170);

        DateTimeFormatter planFmt = DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.ENGLISH);
        TableColumn<TreatmentPlan, String> planAnimalCol = new TableColumn<>("Animal");
        planAnimalCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getAnimal() != null ? d.getValue().getAnimal().getTagId() : "-"));
        TableColumn<TreatmentPlan, String> planNameCol = new TableColumn<>("Protocol");
        planNameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProtocol() != null ? d.getValue().getProtocol().getProtocolName() : "-"));
        TableColumn<TreatmentPlan, String> planProgressCol = new TableColumn<>("Progress");
        planProgressCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCompletedDoses() + " / " + d.getValue().getTotalDoses() + " doses"));
        TableColumn<TreatmentPlan, String> planDueCol = new TableColumn<>("Next Dose");
        planDueCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getNextDueAt() != null ? d.getValue().getNextDueAt().format(planFmt) : "-"));
        planTable.getColumns().addAll(planAnimalCol, planNameCol, planProgressCol, planDueCol);
        leftPanel.getChildren().addAll(tableTitle, casesTable, planTitle, planTable);

        VBox rightPanel = buildHealthConditionsPanel();
        rightPanel.setPrefWidth(290);
        rightPanel.setMinWidth(270);

        body.getChildren().addAll(leftPanel, rightPanel);
        getChildren().addAll(header, periodRow, body);
    }

    private VBox buildHealthConditionsPanel() {
        VBox panel = new VBox(12);
        panel.getStyleClass().add("card");

        HBox topRow = new HBox(8);
        topRow.setAlignment(Pos.CENTER_LEFT);
        Label condTitle = new Label("HEALTH CONDITIONS");
        condTitle.getStyleClass().add("section-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button allBtn = new Button("All");
        allBtn.getStyleClass().add("btn-secondary");
        allBtn.setStyle("-fx-padding: 4 10 4 10; -fx-font-size: 11px;");
        allBtn.setOnAction(e -> {
            conditionFilters.values().forEach(cb -> cb.setSelected(true));
            refreshTable();
        });

        Button clearBtn = new Button("Clear");
        clearBtn.getStyleClass().add("btn-secondary");
        clearBtn.setStyle("-fx-padding: 4 10 4 10; -fx-font-size: 11px;");
        clearBtn.setOnAction(e -> {
            conditionFilters.values().forEach(cb -> cb.setSelected(false));
            refreshTable();
        });
        topRow.getChildren().addAll(condTitle, spacer, allBtn, clearBtn);

        Label condSub = new Label("TRACKED CONDITIONS & CASE COUNTS");
        condSub.getStyleClass().add("field-label");

        conditionsListBox = new VBox(8);
        ScrollPane scroll = new ScrollPane(conditionsListBox);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("scroll-pane");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        rebuildConditionsList();

        // Add Condition section (TA recommendation)
        Label addLabel = new Label("ADD NEW CONDITION");
        addLabel.getStyleClass().add("field-label");

        TextField newConditionField = new TextField();
        newConditionField.setPromptText("e.g., Mastitis");
        HBox.setHgrow(newConditionField, Priority.ALWAYS);

        Button addCondBtn = new Button("+ Add");
        addCondBtn.getStyleClass().add("btn-primary");
        addCondBtn.setStyle("-fx-padding: 8 14 8 14;");

        Label condFeedback = new Label();
        condFeedback.setWrapText(true);
        condFeedback.setStyle("-fx-font-size: 11px;");

        Runnable handleAddCondition = () -> {
            try {
                String name = newConditionField.getText() == null ? "" : newConditionField.getText().trim();
                ctx.getFarmData().addCondition(name);
                ctx.recordAudit("Added", "Health condition", name, "Added to tracked veterinary conditions");
                if (!ctx.save()) return;
                newConditionField.clear();
                condFeedback.setText("Added \"" + name + "\".");
                condFeedback.setStyle("-fx-text-fill: #4ade80; -fx-font-size: 11px;");
                rebuildConditionsList();
                refreshTable();
            } catch (IllegalArgumentException ex) {
                condFeedback.setText(ex.getMessage());
                condFeedback.setStyle("-fx-text-fill: #f87171; -fx-font-size: 11px;");
            }
        };

        addCondBtn.setOnAction(e -> handleAddCondition.run());
        newConditionField.setOnAction(e -> handleAddCondition.run());

        HBox addRow = new HBox(8, newConditionField, addCondBtn);
        addRow.setAlignment(Pos.CENTER_LEFT);

        VBox addBox = new VBox(6, addLabel, addRow, condFeedback);
        addBox.setPadding(new Insets(8, 0, 0, 0));

        panel.getChildren().addAll(topRow, condSub, scroll, addBox);
        return panel;
    }

    private void rebuildConditionsList() {
        Map<String, Boolean> previousStates = new HashMap<>();
        conditionFilters.forEach((name, cb) -> previousStates.put(name.toLowerCase(Locale.ENGLISH), cb.isSelected()));

        conditionFilters.clear();
        conditionCountBadges.clear();
        conditionsListBox.getChildren().clear();

        for (String condition : ctx.getFarmData().getHealthConditions()) {
            CheckBox cb = new CheckBox(condition);
            cb.setSelected(previousStates.getOrDefault(condition.toLowerCase(Locale.ENGLISH), true));
            cb.setOnAction(e -> refreshTable());

            Region rowSpacer = new Region();
            HBox.setHgrow(rowSpacer, Priority.ALWAYS);

            Label countBadge = new Label("0");
            countBadge.getStyleClass().addAll("badge", "badge-gray");

            HBox row = new HBox(8, cb, rowSpacer, countBadge);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("condition-row");

            conditionFilters.put(condition, cb);
            conditionCountBadges.put(condition, countBadge);
            conditionsListBox.getChildren().add(row);
        }
    }

    private void refreshTable() {
        LocalDate cutoff = selectedDays > 0 ? LocalDate.now().minusDays(selectedDays) : null;
        List<Treatment> inPeriod = ctx.getFarmData().getHealthCases(cutoff);

        // Update per-condition case count badges in the right panel
        Map<String, Long> counts = inPeriod.stream()
                .collect(Collectors.groupingBy(
                        t -> t.getDiagnosis().toLowerCase(Locale.ENGLISH),
                        Collectors.counting()));

        conditionCountBadges.forEach((condition, badge) -> {
            long count = counts.getOrDefault(condition.toLowerCase(Locale.ENGLISH), 0L);
            badge.setText(String.valueOf(count));
            badge.getStyleClass().removeAll("badge-gray", "badge-orange");
            badge.getStyleClass().add(count > 0 ? "badge-orange" : "badge-gray");
        });

        List<Treatment> filtered = inPeriod.stream()
                .filter(t -> isConditionSelected(t.getDiagnosis()))
                .collect(Collectors.toList());

        visibleTreatments.setAll(filtered);
        visiblePlans.setAll(ctx.getFarmData().getTreatmentPlans().stream()
                .filter(TreatmentPlan::isActive)
                .toList());
    }

    private boolean isConditionSelected(String diagnosis) {
        if (diagnosis == null) return true;
        for (Map.Entry<String, CheckBox> entry : conditionFilters.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(diagnosis)) {
                return entry.getValue().isSelected();
            }
        }
        return true;
    }

    private void openStartProtocolModal() {
        Stage modal = new Stage();

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1b1d1f;");

        ComboBox<Animal> animalBox = new ComboBox<>(FXCollections.observableArrayList(ctx.getFarmData().getAnimals()));
        if (!ctx.getFarmData().getAnimals().isEmpty()) animalBox.setValue(ctx.getFarmData().getAnimals().get(0));
        animalBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<Protocol> protocolBox = new ComboBox<>(FXCollections.observableArrayList(ctx.getFarmData().getProtocols()));
        if (!ctx.getFarmData().getProtocols().isEmpty()) protocolBox.setValue(ctx.getFarmData().getProtocols().get(0));
        protocolBox.setMaxWidth(Double.MAX_VALUE);

        Label feedback = new Label();
        feedback.setWrapText(true);
        feedback.setStyle("-fx-text-fill: #ef4444;");

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> modal.close());
        Button startBtn = new Button("Start Course");
        startBtn.getStyleClass().add("btn-primary");
        startBtn.setOnAction(e -> {
            User assignee = ctx.getCurrentUser().getRole() == Role.VETERINARIAN
                    ? ctx.getCurrentUser()
                    : ctx.getFarmData().getUsers().stream()
                            .filter(user -> user.getRole() == Role.VETERINARIAN)
                            .findFirst()
                            .orElse(ctx.getFarmData().getFirstAdmin());
            try {
                if (animalBox.getValue() == null || protocolBox.getValue() == null || assignee == null) {
                    throw new IllegalArgumentException("Select an animal and protocol, and ensure an assignee exists.");
                }
                ctx.getFarmData().startTreatmentPlan(
                        animalBox.getValue(), protocolBox.getValue(), assignee, LocalDateTime.now());
                ctx.recordAudit("Started", "Treatment plan", animalBox.getValue().getTagId(),
                        protocolBox.getValue().getProtocolName());
                if (!ctx.save()) return;
                refreshTable();
                modal.close();
            } catch (IllegalArgumentException ex) {
                feedback.setText(ex.getMessage());
            }
        });

        HBox buttons = new HBox(10, cancelBtn, startBtn);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        root.getChildren().addAll(
                new Label("A dose task will be created immediately; later doses follow the saved frequency."),
                field("Animal", animalBox),
                field("Protocol", protocolBox),
                feedback,
                buttons
        );
        InputValidation.configureModal(modal,
                getScene() == null ? ctx.getPrimaryWindow() : getScene().getWindow(),
                "Start Treatment Protocol", root, 490, 360);
        modal.showAndWait();
    }

    private void openAddProtocolModal() {
        Stage modal = new Stage();

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1b1d1f;");

        Label title = new Label("ADD TREATMENT PROTOCOL");
        title.getStyleClass().add("page-title");

        TextField nameField = new TextField();
        nameField.setPromptText("e.g., Standard Respiratory Care");

        List<String> conditions = ctx.getFarmData().getHealthConditions();
        ComboBox<String> diagBox = new ComboBox<>(FXCollections.observableArrayList(conditions));
        if (!conditions.isEmpty()) diagBox.setValue(conditions.get(0));
        diagBox.setMaxWidth(Double.MAX_VALUE);

        List<InventoryItem> meds = ctx.getFarmData().getInventory().stream()
                .filter(i -> i.getCategory() == ItemCategory.MEDICATION).toList();
        ComboBox<InventoryItem> medBox = new ComboBox<>(FXCollections.observableArrayList(meds));
        if (!meds.isEmpty()) medBox.setValue(meds.get(0));
        medBox.setMaxWidth(Double.MAX_VALUE);

        TextField dosageField = new TextField("25");
        TextField freqField = new TextField("12");
        TextField durField = new TextField("5");
        Label errorLabel = new Label();
        errorLabel.setWrapText(true);
        errorLabel.setStyle("-fx-text-fill: #ef4444;");
        CheckBox autoQuarCb = new CheckBox("Automatically mark animal as \"Quarantined\"");
        autoQuarCb.setSelected(true);

        HBox schedRow = new HBox(12, field("Repeat every (Hours)", freqField), field("Duration (Days)", durField));

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> modal.close());

        Button saveBtn = new Button("Save Protocol");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            try {
                if (nameField.getText().trim().isEmpty()) {
                    throw new IllegalArgumentException("Protocol name is required.");
                }
                boolean duplicateName = ctx.getFarmData().getProtocols().stream()
                        .anyMatch(existing -> existing.getProtocolName().equalsIgnoreCase(nameField.getText().trim()));
                if (duplicateName) {
                    throw new IllegalArgumentException("A treatment protocol with this name already exists.");
                }
                Protocol p = new Protocol(
                        nameField.getText().trim(),
                        diagBox.getValue(),
                        medBox.getValue(),
                        InputValidation.parsePositiveDouble(dosageField.getText(), "Dosage"),
                        InputValidation.parsePositiveInteger(freqField.getText(), "Frequency"),
                        InputValidation.parsePositiveInteger(durField.getText(), "Duration"),
                        autoQuarCb.isSelected()
                );
                ctx.getFarmData().getProtocols().add(p);
                ctx.recordAudit("Created", "Treatment protocol", p.getProtocolName(),
                        "Diagnosis: " + p.getTargetDiagnosis());
                if (!ctx.save()) return;
                modal.close();
            } catch (IllegalArgumentException ex) {
                errorLabel.setText(ex.getMessage());
            }
        });

        footer.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title,
                field("Protocol Name", nameField),
                field("Target Diagnosis", diagBox),
                field("Default Medication", medBox),
                field("Dosage per Application (ml)", dosageField),
                schedRow,
                autoQuarCb,
                errorLabel,
                footer);

        InputValidation.configureModal(modal,
                getScene() == null ? ctx.getPrimaryWindow() : getScene().getWindow(),
                "Add Treatment Protocol", root, 500, 590);
        modal.showAndWait();
    }

    private void openLogTreatmentModal() {
        Stage modal = new Stage();

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1b1d1f;");

        Label title = new Label("LOG TREATMENT");
        title.getStyleClass().add("page-title");

        Treatment selectedCase = casesTable != null ? casesTable.getSelectionModel().getSelectedItem() : null;

        ComboBox<Animal> animalBox = new ComboBox<>(FXCollections.observableArrayList(ctx.getFarmData().getAnimals()));
        if (selectedCase != null && selectedCase.getAnimal() != null) {
            animalBox.setValue(selectedCase.getAnimal());
        } else if (!ctx.getFarmData().getAnimals().isEmpty()) {
            animalBox.setValue(ctx.getFarmData().getAnimals().get(0));
        }
        animalBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<HealthStatus> statusBox = new ComboBox<>(FXCollections.observableArrayList(HealthStatus.values()));
        statusBox.setValue(HealthStatus.ILLNESS);
        statusBox.setMaxWidth(Double.MAX_VALUE);

        List<String> conditions = ctx.getFarmData().getHealthConditions();
        ComboBox<String> diagBox = new ComboBox<>(FXCollections.observableArrayList(conditions));
        if (selectedCase != null && selectedCase.getDiagnosis() != null
                && !DiagnosisType.NO_ISSUE.toString().equalsIgnoreCase(selectedCase.getDiagnosis())) {
            diagBox.setValue(selectedCase.getDiagnosis());
        } else if (!conditions.isEmpty()) {
            diagBox.setValue(conditions.get(0));
        }
        diagBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<Protocol> protoBox = new ComboBox<>(FXCollections.observableArrayList(ctx.getFarmData().getProtocols()));
        protoBox.setPromptText("Optional: Apply Saved Protocol");
        protoBox.setMaxWidth(Double.MAX_VALUE);

        List<InventoryItem> meds = ctx.getFarmData().getInventory().stream()
                .filter(i -> i.getCategory() == ItemCategory.MEDICATION).toList();
        ComboBox<InventoryItem> medBox = new ComboBox<>(FXCollections.observableArrayList(meds));
        if (!meds.isEmpty()) medBox.setValue(meds.get(0));
        medBox.setMaxWidth(Double.MAX_VALUE);

        TextField dosageField = new TextField("25");
        Label errorLabel = new Label();
        errorLabel.setWrapText(true);
        errorLabel.setStyle("-fx-text-fill: #ef4444;");

        ToggleGroup quarGroup = new ToggleGroup();
        RadioButton quarRb = new RadioButton("Quarantined");
        quarRb.setToggleGroup(quarGroup);
        RadioButton normRb = new RadioButton("Normal Space");
        normRb.setToggleGroup(quarGroup);
        normRb.setSelected(true);
        HBox quarRow = new HBox(16, quarRb, normRb);

        protoBox.valueProperty().addListener((o, ov, p) -> {
            if (p != null) {
                if (p.getDefaultMed() != null) medBox.setValue(p.getDefaultMed());
                dosageField.setText(String.valueOf(p.getDosageMl()));
                diagBox.setValue(p.getTargetDiagnosis());
                if (p.isAutoQuarantine()) quarRb.setSelected(true);
            }
        });

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");
        cancelBtn.setOnAction(e -> modal.close());

        Button saveBtn = new Button("Save Treatment");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            Animal animal = animalBox.getValue();
            if (animal == null) {
                errorLabel.setText("Select an animal.");
                return;
            }
            if (diagBox.getValue() == null || diagBox.getValue().isBlank()) {
                errorLabel.setText("Select a health condition.");
                return;
            }
            try {
                InventoryItem selectedMedication = medBox.getValue();
                double dosage = selectedMedication == null
                        ? InputValidation.parseNonNegativeDouble(dosageField.getText(), "Dosage")
                        : InputValidation.parsePositiveDouble(dosageField.getText(), "Dosage");
                Treatment t = new Treatment(
                        animal,
                        diagBox.getValue(),
                        statusBox.getValue(),
                        selectedMedication,
                        dosage,
                        quarRb.isSelected(),
                        LocalDate.now()
                );
                if (protoBox.getValue() != null) {
                    t.applyProtocol(protoBox.getValue());
                }
                ctx.getFarmData().logTreatment(t);
                ctx.recordAudit("Treatment logged", "Animal", animal.getTagId(),
                        "Diagnosis: " + t.getDiagnosis() + ", dosage: " + t.getDosageMl() + " ml");
                if (!ctx.save()) return;
                refreshTable();
                modal.close();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                errorLabel.setText(ex.getMessage());
            }
        });

        footer.getChildren().addAll(cancelBtn, saveBtn);
        root.getChildren().addAll(title,
                field("Animal", animalBox),
                field("Animal Status", statusBox),
                field("Diagnosis (Health Condition)", diagBox),
                field("Apply Saved Protocol (Optional)", protoBox),
                field("Assigned Medication", medBox),
                field("Dosage Amount (ml)", dosageField),
                errorLabel,
                quarRow,
                footer);

        InputValidation.configureModal(modal,
                getScene() == null ? ctx.getPrimaryWindow() : getScene().getWindow(),
                "Log Treatment", root, 500, 670);
        modal.showAndWait();
    }

    private VBox field(String labelText, Control c) {
        Label l = new Label(labelText);
        l.getStyleClass().add("field-label");
        return new VBox(4, l, c);
    }
}
