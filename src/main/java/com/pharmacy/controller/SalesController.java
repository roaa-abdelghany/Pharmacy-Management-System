package com.pharmacy.controller;

import com.pharmacy.model.Medicine;
import com.pharmacy.model.Receipt;
import com.pharmacy.model.Sale;
import com.pharmacy.model.SaleItem;
import com.pharmacy.model.User;
import com.pharmacy.service.SalesService;
import com.pharmacy.util.SessionManager;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SalesController {

    @FXML private TextField searchField;
    @FXML private TextField quantityField;

    @FXML private TableView<Medicine> medicineTable;
    @FXML private TableColumn<Medicine, Integer> medicineIdColumn;
    @FXML private TableColumn<Medicine, String> medicineNameColumn;
    @FXML private TableColumn<Medicine, String> barcodeColumn;
    @FXML private TableColumn<Medicine, BigDecimal> medicinePriceColumn;
    @FXML private TableColumn<Medicine, Integer> stockColumn;

    @FXML private TableView<CartRow> cartTable;
    @FXML private TableColumn<CartRow, String> cartMedicineColumn;
    @FXML private TableColumn<CartRow, Integer> cartQuantityColumn;
    @FXML private TableColumn<CartRow, BigDecimal> cartPriceColumn;
    @FXML private TableColumn<CartRow, BigDecimal> cartSubtotalColumn;

    @FXML private TableView<Sale> historyTable;
    @FXML private TableColumn<Sale, Integer> saleIdColumn;
    @FXML private TableColumn<Sale, String> saleDateColumn;
    @FXML private TableColumn<Sale, BigDecimal> saleTotalColumn;
    @FXML private TableColumn<Sale, String> saleStatusColumn;

    @FXML private Label totalLabel;
    @FXML private Label messageLabel;

    private final SalesService salesService = new SalesService();
    private final List<CartRow> cart = new ArrayList<>();

    @FXML
    public void initialize() {

        medicineIdColumn.setCellValueFactory(
                new PropertyValueFactory<>("medicineId"));
        medicineNameColumn.setCellValueFactory(
                new PropertyValueFactory<>("name"));
        barcodeColumn.setCellValueFactory(
                new PropertyValueFactory<>("barcode"));
        medicinePriceColumn.setCellValueFactory(
                new PropertyValueFactory<>("price"));
        stockColumn.setCellValueFactory(
                new PropertyValueFactory<>("quantity"));

        cartMedicineColumn.setCellValueFactory(
                new PropertyValueFactory<>("medicineName"));
        cartQuantityColumn.setCellValueFactory(
                new PropertyValueFactory<>("quantity"));
        cartPriceColumn.setCellValueFactory(
                new PropertyValueFactory<>("unitPrice"));
        cartSubtotalColumn.setCellValueFactory(
                new PropertyValueFactory<>("subtotal"));

        saleIdColumn.setCellValueFactory(
                new PropertyValueFactory<>("saleId"));

        saleDateColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().getSaleDate().toString().replace('T', ' ')));

        saleTotalColumn.setCellValueFactory(
                new PropertyValueFactory<>("totalAmount"));

        saleStatusColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().getStatus().name()));

        quantityField.setText("1");
        updateCart();
        loadMedicines();
        loadSalesHistory();
    }
    @FXML
    private void handleSearch() {
        try {
            List<Medicine> results =
                    salesService.searchMedicines(searchField.getText());

            medicineTable.setItems(
                    FXCollections.observableArrayList(results));

            messageLabel.setText(results.size() + " medicine(s) found.");

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }
    @FXML
    private void handleShowAll() {
        searchField.clear();
        loadMedicines();
    }

    private void loadMedicines() {
        try {
            medicineTable.setItems(
                    FXCollections.observableArrayList(
                            salesService.searchMedicines("")));
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }
    @FXML
    private void handleAddToCart() {

        Medicine selected =
                medicineTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            messageLabel.setText(
                    "Select a medicine from the table first.");
            return;
        }

        try {
            int quantity =
                    Integer.parseInt(quantityField.getText().trim());

            if (quantity <= 0) {
                throw new IllegalArgumentException(
                        "Quantity must be at least 1.");
            }

            CartRow existing =
                    findCartRow(selected.getMedicineId());

            int totalQuantity = quantity
                    + (existing == null ? 0 : existing.getQuantity());

            if (totalQuantity > selected.getQuantity()) {
                throw new IllegalArgumentException(
                        "Only " + selected.getQuantity()
                                + " unit(s) are available.");
            }

            if (existing == null) {
                cart.add(new CartRow(
                        selected.getMedicineId(),
                        selected.getName(),
                        quantity,
                        selected.getPrice()));
            } else {
                existing.setQuantity(totalQuantity);
            }

            updateCart();

            messageLabel.setText(
                    selected.getName() + " added to the cart.");

        } catch (NumberFormatException e) {
            messageLabel.setText(
                    "Enter a whole number for quantity.");

        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    private CartRow findCartRow(int medicineId) {
        for (CartRow row : cart) {
            if (row.getMedicineId() == medicineId) {
                return row;
            }
        }
        return null;
    }

    @FXML
    private void handleRemoveItem() {

        CartRow selected =
                cartTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            messageLabel.setText(
                    "Select a cart item to remove.");
            return;
        }

        cart.remove(selected);
        updateCart();

        messageLabel.setText("Item removed.");
    }

    @FXML
    private void handleClearCart() {
        cart.clear();
        updateCart();
        messageLabel.setText("Cart cleared.");
    }
    private void updateCart() {

        cartTable.setItems(
                FXCollections.observableArrayList(cart));

        BigDecimal total = BigDecimal.ZERO;

        for (CartRow row : cart) {
            total = total.add(row.getSubtotal());
        }

        totalLabel.setText("Total: " + total.toPlainString());
    }

    @FXML
    private void handleSaveDraft() {

        Optional<User> user =
                SessionManager.getCurrentUser();

        if (user.isEmpty()) {
            showError(
                    "No logged-in user was found. Log in before creating a sale.");
            return;
        }

        if (cart.isEmpty()) {
            showError(
                    "Add at least one medicine before saving the sale.");
            return;
        }

        try {
            List<SaleItem> saleItems = new ArrayList<>();

            for (CartRow row : cart) {
                saleItems.add(new SaleItem(
                        0,
                        0,
                        row.getMedicineId(),
                        row.getQuantity(),
                        row.getUnitPrice(),
                        row.getSubtotal()));
            }

            int saleId = salesService.createDraftSale(
                    saleItems,
                    user.get().getUserId());

            cart.clear();
            updateCart();
            loadSalesHistory();

            messageLabel.setText(
                    "Draft sale #" + saleId
                            + " saved. No stock has been deducted.");

            showInformation(
                    "Draft sale saved",
                    "Sale number: " + saleId
                            + "\nThe sale is saved as DRAFT. "
                            + "Stock will be deducted only after successful payment.");

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void handleCancelDraft() {

        Sale selected =
                historyTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            messageLabel.setText(
                    "Select a sale from the history table.");
            return;
        }

        try {
            salesService.cancelDraftSale(selected.getSaleId());

            loadSalesHistory();

            messageLabel.setText("Draft sale cancelled.");

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }
    @FXML
    private void handleRefreshHistory() {
        loadSalesHistory();
    }

    @FXML
    private void handleViewReceipt() {

        Sale selected =
                historyTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            messageLabel.setText("Select a sale first.");
            return;
        }

        try {
            Optional<Receipt> receipt =
                    salesService.getReceiptForSale(
                            selected.getSaleId());

            if (receipt.isEmpty()) {
                showInformation(
                        "Receipt not available",
                        "A receipt is created only after successful payment.");
                return;
            }

            Receipt value = receipt.get();

            showInformation(
                    "Receipt " + value.getReceiptNumber(),
                    "Sale: " + value.getSaleId()
                            + "\nDate: " + value.getIssueDate()
                            + "\nTotal: " + value.getTotalAmount());

        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void loadSalesHistory() {
        try {
            historyTable.setItems(
                    FXCollections.observableArrayList(
                            salesService.getSalesHistory()));
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }
    private void showError(String message) {

        String safeMessage = message == null
                ? "The operation could not be completed."
                : message;

        messageLabel.setText(safeMessage);

        new Alert(
                Alert.AlertType.ERROR,
                safeMessage).showAndWait();
    }

    private void showInformation(String title, String message) {

        Alert alert =
                new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    public static class CartRow {

        private final int medicineId;
        private final String medicineName;
        private int quantity;
        private final BigDecimal unitPrice;

        public CartRow(
                int medicineId,
                String medicineName,
                int quantity,
                BigDecimal unitPrice) {

            this.medicineId = medicineId;
            this.medicineName = medicineName;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
        }

        public int getMedicineId() {
            return medicineId;
        }

        public String getMedicineName() {
            return medicineName;
        }

        public int getQuantity() {
            return quantity;
        }

        public void setQuantity(int quantity) {
            this.quantity = quantity;
        }

        public BigDecimal getUnitPrice() {
            return unitPrice;
        }

        public BigDecimal getSubtotal() {
            return unitPrice.multiply(
                    BigDecimal.valueOf(quantity));
        }
    }
}