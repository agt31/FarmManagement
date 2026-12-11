package com.farm.ui;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.net.URL;

public final class InputValidation {
    private static final String CSS_PATH = "/com/farm/ui/application.css";
    private static final Color MODAL_BG = Color.web("#1b1d1f");

    private InputValidation() {
    }

    public static double parseNonNegativeDouble(String value, String fieldName) {
        double parsed = parseFiniteDouble(value, fieldName);
        if (parsed < 0) {
            throw new IllegalArgumentException(fieldName + " cannot be negative.");
        }
        return parsed;
    }

    public static double parsePositiveDouble(String value, String fieldName) {
        double parsed = parseFiniteDouble(value, fieldName);
        if (parsed <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than zero.");
        }
        return parsed;
    }

    public static int parsePositiveInteger(String value, String fieldName) {
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed <= 0) {
                throw new IllegalArgumentException(fieldName + " must be greater than zero.");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.", e);
        }
    }

    public static void showError(Window owner, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        configureDialog(alert, owner);
        alert.setTitle("Invalid Input");
        alert.setHeaderText("Please correct the entered values.");
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Configures a modal Stage with explicit Scene dimensions, dark background fill (no white borders),
     * a fit-to-width/height ScrollPane so content is never clipped, and proper macOS window ownership.
     */
    public static void configureModal(Stage modal, Window owner, String title, Parent root, double width, double height) {
        if (owner != null && owner.isShowing()) {
            modal.initOwner(owner);
        }
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle(title);
        modal.setResizable(true);

        if (root instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
            region.setMaxHeight(Double.MAX_VALUE);
        }

        ScrollPane scrollWrapper = new ScrollPane(root);
        scrollWrapper.setFitToWidth(true);
        scrollWrapper.setFitToHeight(true);
        scrollWrapper.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollWrapper.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollWrapper.getStyleClass().add("modal-scroll");

        Scene scene = new Scene(scrollWrapper, width, height, MODAL_BG);
        URL css = InputValidation.class.getResource(CSS_PATH);
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        modal.setScene(scene);
        modal.setMinWidth(Math.min(width, 420));
        modal.setMinHeight(Math.min(height, 320));
        modal.centerOnScreen();
    }

    public static void configureDialog(Dialog<?> dialog, Window owner) {
        if (owner != null && owner.isShowing()) {
            dialog.initOwner(owner);
        }
        URL css = InputValidation.class.getResource(CSS_PATH);
        if (css != null && dialog.getDialogPane() != null) {
            String cssUrl = css.toExternalForm();
            if (!dialog.getDialogPane().getStylesheets().contains(cssUrl)) {
                dialog.getDialogPane().getStylesheets().add(cssUrl);
            }
            if (!dialog.getDialogPane().getStyleClass().contains("dark-dialog")) {
                dialog.getDialogPane().getStyleClass().add("dark-dialog");
            }
        }
    }

    public static Label createCollapsibleErrorLabel() {
        Label label = new Label();
        label.setWrapText(true);
        label.setStyle("-fx-text-fill: #f87171; -fx-font-size: 12px;");
        label.setVisible(false);
        label.managedProperty().bind(label.visibleProperty());
        return label;
    }

    public static void showInlineError(Label label, String message) {
        if (message == null || message.isBlank()) {
            label.setText("");
            label.setVisible(false);
        } else {
            label.setText(message);
            label.setVisible(true);
        }
    }

    private static double parseFiniteDouble(String value, String fieldName) {
        try {
            double parsed = Double.parseDouble(value.trim());
            if (!Double.isFinite(parsed)) {
                throw new IllegalArgumentException(fieldName + " must be a finite number.");
            }
            return parsed;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a number.", e);
        }
    }
}
