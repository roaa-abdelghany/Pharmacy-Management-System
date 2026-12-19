package com.pharmacy.controller;

import com.pharmacy.model.Medicine;
import com.pharmacy.model.User;
import com.pharmacy.service.InventoryService;
import com.pharmacy.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;
import java.util.Optional;

public class InventoryController {
    @FXML
    private TableView<Medicine> inventoryTable;
    @FXML
    private TableColumn<Medicine, Integer> idColumn, quantityColumn, minColumn;
    @FXML
    private TableColumn<Medicine, String> nameColumn, barcodeColumn, expiryColumn;
    @FXML
    private TableColumn<Medicine, BigDecimal> priceColumn;
    @FXML
    private Label summaryLabel, statusLabel;
    @FXML
    private TextField searchField;
    @FXML
    private Spinner<Integer> expiryDaysSpinner;
    private final InventoryService service = new InventoryService();

    @FXML
    public void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("medicineId"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        barcodeColumn.setCellValueFactory(new PropertyValueFactory<>("barcode"));
        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        minColumn.setCellValueFactory(new PropertyValueFactory<>("minimumStockLevel"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        expiryColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getExpiryDate().toString()));
        expiryDaysSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 365, 30));
        refresh();
    }

    @FXML
    private void handleRefresh() {
        refresh();
    }

    @FXML
    private void handleSearch() {
        try {
            String q = searchField.getText() == null ? "" : searchField.getText().trim();
            inventoryTable.setItems(FXCollections.observableArrayList(service.getAllStock().stream().filter(m -> m.getName().toLowerCase().contains(q.toLowerCase()) || m.getBarcode().contains(q)).toList()));
        } catch (Exception e) {
            error(e);
        }
    }

    @FXML
    private void handleLowStock() {
        try {
            inventoryTable.setItems(FXCollections.observableArrayList(service.getLowStockMedicines()));
            statusLabel.setText("Showing low-stock medicines.");
        } catch (Exception e) {
            error(e);
        }
    }

    @FXML
    private void handleExpired() {
        try {
            inventoryTable.setItems(FXCollections.observableArrayList(service.getExpiredMedicines()));
            statusLabel.setText("Showing expired medicines.");
        } catch (Exception e) {
            error(e);
        }
    }

    @FXML
    private void handleExpiring() {
        try {
            inventoryTable.setItems(FXCollections.observableArrayList(service.getSoonToExpireMedicines(expiryDaysSpinner.getValue())));
            statusLabel.setText("Showing medicines expiring within " + expiryDaysSpinner.getValue() + " days.");
        } catch (Exception e) {
            error(e);
        }
    }

    @FXML
    private void handleAdjust() {
        Medicine m = inventoryTable.getSelectionModel().getSelectedItem();
        if (m == null) {
            statusLabel.setText("Select a medicine first.");
            return;
        }
        Optional<User> current = SessionManager.getCurrentUser();
        if (current.isEmpty()) {
            error(new IllegalStateException("Please log in before recording a stock adjustment."));
            return;
        }
        TextInputDialog qty = new TextInputDialog("1");
        qty.setTitle("Stock adjustment");
        qty.setHeaderText("Adjust stock for " + m.getName());
        qty.setContentText("Signed quantity change (e.g. 5 or -2):");
        Optional<String> value = qty.showAndWait();
        if (value.isEmpty()) return;
        TextInputDialog reason = new TextInputDialog();
        reason.setTitle("Adjustment reason");
        reason.setHeaderText("Audit reason");
        reason.setContentText("Reason:");
        Optional<String> why = reason.showAndWait();
        if (why.isEmpty()) return;
        try {
            int delta = Integer.parseInt(value.get().trim());
            service.adjustStock(m.getMedicineId(), delta, why.get(), current.get().getUserId());
            refresh();
            statusLabel.setText("Stock adjustment saved.");
        } catch (Exception e) {
            error(e);
        }
    }

    private void refresh() {
        try {
            var all = service.getAllStock();
            inventoryTable.setItems(FXCollections.observableArrayList(all));
            int low = service.getLowStockMedicines().size(), expired = service.getExpiredMedicines().size(), soon = service.getSoonToExpireMedicines(30).size();
            summaryLabel.setText("Medicines: " + all.size() + "    Low stock: " + low + "    Expired: " + expired + "    Expiring in 30 days: " + soon);
        } catch (Exception e) {
            error(e);
        }
    }

    private void error(Exception e) {
        statusLabel.setText(e.getMessage());
        new Alert(Alert.AlertType.ERROR, e.getMessage(), ButtonType.OK).showAndWait();
    }
}
