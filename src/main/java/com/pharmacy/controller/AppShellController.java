package com.pharmacy.controller;

import com.pharmacy.service.AccessControl;
import com.pharmacy.service.DatabaseBackupService;
import com.pharmacy.util.SessionManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.stage.FileChooser;

import java.io.File;

import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.io.IOException;

public class AppShellController {
    @FXML
    private BorderPane contentPane;
    @FXML
    private Label signedInLabel;
    @FXML
    private Button salesButton, medicinesButton, inventoryButton, purchasesButton;
    @FXML
    private Button paymentsButton, reportsButton, usersButton, backupButton, restoreButton;

    @FXML
    public void initialize() {
        SessionManager.getCurrentUser().ifPresent(user -> signedInLabel.setText(
                "Signed in: " + user.getName() + " (" + roleName(user.getRoleId()) + ")"));
        salesButton.setVisible(AccessControl.has("PROCESS_SALES"));
        salesButton.setManaged(salesButton.isVisible());
        paymentsButton.setVisible(AccessControl.has("PROCESS_PAYMENTS"));
        paymentsButton.setManaged(paymentsButton.isVisible());
        medicinesButton.setVisible(AccessControl.has("MANAGE_MEDICINES"));
        medicinesButton.setManaged(medicinesButton.isVisible());
        inventoryButton.setVisible(AccessControl.has("MANAGE_INVENTORY"));
        inventoryButton.setManaged(inventoryButton.isVisible());
        purchasesButton.setVisible(AccessControl.has("MANAGE_PURCHASES"));
        purchasesButton.setManaged(purchasesButton.isVisible());
        reportsButton.setVisible(AccessControl.has("VIEW_REPORTS"));
        reportsButton.setManaged(reportsButton.isVisible());
        usersButton.setVisible(AccessControl.has("MANAGE_USERS"));
        usersButton.setManaged(usersButton.isVisible());
        backupButton.setVisible(AccessControl.has("MANAGE_USERS"));
        backupButton.setManaged(backupButton.isVisible());
        restoreButton.setVisible(AccessControl.has("MANAGE_USERS"));
        restoreButton.setManaged(restoreButton.isVisible());
        showDashboard();
    }

    private String roleName(int roleId) {
        return switch (roleId) {
            case 1 -> "ADMIN";
            case 2 -> "PHARMACIST";
            case 3 -> "CASHIER";
            default -> "USER";
        };
    }

    @FXML
    private void showDashboard() {
        load("/fxml/dashboard.fxml", "Dashboard", null);
    }

    @FXML
    private void showSales() {
        load("/fxml/sales.fxml", "Sales", "PROCESS_SALES");
    }

    @FXML
    private void showMedicines() {
        load("/fxml/medicines.fxml", "Medicines", "MANAGE_MEDICINES");
    }

    @FXML
    private void showInventory() {
        load("/fxml/inventory.fxml", "Inventory", "MANAGE_INVENTORY");
    }

    @FXML
    private void showPurchases() {
        load("/fxml/purchases.fxml", "Purchases", "MANAGE_PURCHASES");
    }

    @FXML
    private void showPayments() {
        load("/fxml/payments.fxml", "Payments", "PROCESS_PAYMENTS");
    }

    @FXML
    private void showReports() {
        load("/fxml/reports.fxml", "Reports", "VIEW_REPORTS");
    }

    @FXML
    private void showUsers() {
        load("/fxml/users.fxml", "Users", "MANAGE_USERS");
    }


    @FXML
    private void handleBackup() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save pharmacy database backup");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQLite database", "*.db"));
        chooser.setInitialFileName("pharmacy-backup-" + java.time.LocalDate.now() + ".db");
        File file = chooser.showSaveDialog(contentPane.getScene().getWindow());
        if (file == null) return;
        try {
            new DatabaseBackupService().createBackup(file.toPath());
            new Alert(Alert.AlertType.INFORMATION, "Database backup created and verified at:\n" + file).showAndWait();
        } catch (Exception e) {
            showError("Backup failed.", e);
        }
    }

    @FXML
    private void handleRestore() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Restoring replaces the current pharmacy database. Create a backup first. Continue?",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText("Restore database backup");
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select a verified pharmacy backup");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQLite database", "*.db"));
        File file = chooser.showOpenDialog(contentPane.getScene().getWindow());
        if (file == null) return;
        try {
            new DatabaseBackupService().restoreBackup(file.toPath());
            new Alert(Alert.AlertType.INFORMATION, "Database restored. Please log out and sign in again.").showAndWait();
        } catch (Exception e) {
            showError("Restore failed.", e);
        }
    }

    @FXML
    private void handleLogout() {
        SessionManager.logout();
        try {
            Parent login = FXMLLoader.load(getClass().getResource("/fxml/login.fxml"));
            Stage stage = (Stage) contentPane.getScene().getWindow();
            stage.setTitle("Pharmacy Management System - Login");
            stage.setScene(new Scene(login));
            stage.centerOnScreen();
        } catch (IOException e) {
            showError("Could not return to the login screen.", e);
        }
    }

    private void load(String resource, String title, String permission) {
        try {
            if (permission != null) AccessControl.require(permission);
            Parent view = FXMLLoader.load(getClass().getResource(resource));
            contentPane.setCenter(view);
        } catch (IOException | RuntimeException e) {
            showError("Could not open " + title + ".", e);
        }
    }

    private void showError(String heading, Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Access / Navigation Error");
        alert.setHeaderText(heading);
        alert.setContentText(e.getMessage());
        alert.showAndWait();
    }
}
