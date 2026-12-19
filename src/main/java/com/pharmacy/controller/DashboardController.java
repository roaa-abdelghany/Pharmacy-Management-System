package com.pharmacy.controller;

import com.pharmacy.service.ReportService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;

public class DashboardController {
    @FXML
    private Label salesTodayLabel, paymentsTodayLabel, medicineCountLabel, lowStockLabel, expiredLabel, nearExpiryLabel, messageLabel;
    @FXML
    private TableView<ReportService.MedicineAlert> alertsTable;
    @FXML
    private TableColumn<ReportService.MedicineAlert, Number> medicineIdColumn, quantityColumn, minimumColumn;
    @FXML
    private TableColumn<ReportService.MedicineAlert, String> medicineNameColumn, expiryColumn, alertStatusColumn;
    private final ReportService reportService = new ReportService();

    @FXML
    public void initialize() {
        medicineIdColumn.setCellValueFactory(v -> new javafx.beans.property.ReadOnlyIntegerWrapper(v.getValue().medicineId()));
        medicineNameColumn.setCellValueFactory(v -> new javafx.beans.property.ReadOnlyStringWrapper(v.getValue().name()));
        quantityColumn.setCellValueFactory(v -> new javafx.beans.property.ReadOnlyIntegerWrapper(v.getValue().quantity()));
        minimumColumn.setCellValueFactory(v -> new javafx.beans.property.ReadOnlyIntegerWrapper(v.getValue().minimumStock()));
        expiryColumn.setCellValueFactory(v -> new javafx.beans.property.ReadOnlyStringWrapper(v.getValue().expiryDate().format(DateTimeFormatter.ISO_DATE)));
        alertStatusColumn.setCellValueFactory(v -> new javafx.beans.property.ReadOnlyStringWrapper(v.getValue().status()));
        refreshDashboard();
    }

    @FXML
    public void refreshDashboard() {
        try {
            ReportService.DashboardSummary s = reportService.getDashboardSummary();
            salesTodayLabel.setText(money(s.salesToday()));
            paymentsTodayLabel.setText(money(s.paymentsToday()));
            medicineCountLabel.setText(Integer.toString(s.activeMedicines()));
            lowStockLabel.setText(Integer.toString(s.lowStockCount()));
            expiredLabel.setText(Integer.toString(s.expiredCount()));
            nearExpiryLabel.setText(Integer.toString(s.nearExpiryCount()));
            alertsTable.setItems(FXCollections.observableArrayList(reportService.getStockAndExpiryAlerts()));
            messageLabel.setText("Dashboard updated.");
        } catch (SQLException ex) {
            messageLabel.setText("Could not load dashboard: " + ex.getMessage());
        }
    }

    private String money(java.math.BigDecimal value) {
        return (value == null ? "0.00" : value.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()) + " EGP";
    }
}
