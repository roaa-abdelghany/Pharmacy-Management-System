package com.pharmacy.controller;

import com.pharmacy.enums.ReportType;
import com.pharmacy.model.User;
import com.pharmacy.service.ReportService;
import com.pharmacy.util.SessionManager;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

public class ReportsController {
    @FXML
    private ComboBox<ReportType> reportTypeCombo;
    @FXML
    private DatePicker startDatePicker, endDatePicker;
    @FXML
    private TableView<List<String>> reportTable;
    @FXML
    private Label summaryLabel, messageLabel;
    private final ReportService reportService = new ReportService();
    private List<String> headers = List.of();

    @FXML
    public void initialize() {
        reportTypeCombo.getItems().setAll(ReportType.values());
        reportTypeCombo.setValue(ReportType.SALES);
        LocalDate today = LocalDate.now();
        startDatePicker.setValue(today.withDayOfMonth(1));
        endDatePicker.setValue(today);
    }

    @FXML
    private void handleGenerateReport() {
        try {
            ReportType type = reportTypeCombo.getValue();
            LocalDate start = startDatePicker.getValue(), end = endDatePicker.getValue();
            if (type == null) throw new IllegalArgumentException("Choose a report type.");
            if (type != ReportType.INVENTORY && (start == null || end == null || end.isBefore(start)))
                throw new IllegalArgumentException("Choose a valid date range.");
            switch (type) {
                case SALES -> showSales(start, end);
                case PAYMENT -> showPayments(start, end);
                case INVENTORY -> showInventory();
            }
            SessionManager.getCurrentUser().map(User::getUserId).ifPresent(userId -> {
                try {
                    reportService.saveReportHistory(type, type == ReportType.INVENTORY ? null : start, type == ReportType.INVENTORY ? null : end, userId);
                } catch (Exception e) {
                    messageLabel.setText("Report displayed, but history could not be saved: " + e.getMessage());
                }
            });
        } catch (Exception ex) {
            messageLabel.setText("Could not generate report: " + ex.getMessage());
        }
    }

    private void showSales(LocalDate start, LocalDate end) throws Exception {
        var rows = reportService.getSalesReport(start, end);
        headers = List.of("Sale ID", "Date", "Total (EGP)", "Status", "Cashier");
        setRows(rows.stream().map(r -> List.of("" + r.saleId(), r.saleDate(), r.total().toPlainString(), r.status(), r.cashier())).toList());
        summaryLabel.setText("Sales records: " + rows.size() + " | Completed sales total: " + rows.stream().filter(r -> "COMPLETED".equals(r.status())).map(ReportService.SalesReportRow::total).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add).toPlainString() + " EGP");
    }

    private void showPayments(LocalDate start, LocalDate end) throws Exception {
        var rows = reportService.getPaymentReport(start, end);
        headers = List.of("Payment ID", "Sale ID", "Date", "Amount (EGP)", "Method", "Status", "Reference");
        setRows(rows.stream().map(r -> List.of("" + r.paymentId(), "" + r.saleId(), r.paymentDate(), r.amount().toPlainString(), r.method(), r.status(), r.reference() == null ? "" : r.reference())).toList());
        summaryLabel.setText("Payment records: " + rows.size() + " | Successful total: " + rows.stream().filter(r -> "SUCCESSFUL".equals(r.status())).map(ReportService.PaymentReportRow::amount).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add).toPlainString() + " EGP");
    }

    private void showInventory() throws Exception {
        var rows = reportService.getInventoryReport();
        headers = List.of("Medicine ID", "Name", "Barcode", "Quantity", "Minimum", "Expiry", "Status");
        setRows(rows.stream().map(r -> List.of("" + r.medicineId(), r.name(), r.barcode(), "" + r.quantity(), "" + r.minimumStock(), r.expiryDate().toString(), r.status())).toList());
        summaryLabel.setText("Active medicine records: " + rows.size());
    }

    private void setRows(List<List<String>> rows) {
        reportTable.getColumns().clear();
        for (int i = 0; i < headers.size(); i++) {
            final int index = i;
            TableColumn<List<String>, String> col = new TableColumn<>(headers.get(i));
            col.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().size() > index ? data.getValue().get(index) : ""));
            col.setPrefWidth(135);
            reportTable.getColumns().add(col);
        }
        reportTable.setItems(FXCollections.observableArrayList(rows));
        messageLabel.setText("Report generated successfully.");
    }

    @FXML
    private void handleExportCsv() {
        if (reportTable.getItems().isEmpty()) {
            messageLabel.setText("Generate a report before exporting.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export report as CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        chooser.setInitialFileName("pharmacy-report.csv");

        File file = chooser.showSaveDialog(reportTable.getScene().getWindow());
        if (file == null) return;
        try (PrintWriter out = new PrintWriter(file, StandardCharsets.UTF_8)) {
            out.println(headers.stream().map(this::csv).reduce((a, b) -> a + "," + b).orElse(""));
            for (var row : reportTable.getItems())
                out.println(row.stream().map(this::csv).reduce((a, b) -> a + "," + b).orElse(""));
            messageLabel.setText("CSV exported to " + file.getName());
        } catch (Exception ex) {
            messageLabel.setText("Export failed: " + ex.getMessage());
        }
    }

    private String csv(String value) {
        String v = value == null ? "" : value;
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }
}
