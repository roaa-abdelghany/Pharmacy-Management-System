package com.pharmacy.controller;

import com.pharmacy.enums.PurchaseStatus;
import com.pharmacy.model.Purchase;
import com.pharmacy.model.PurchaseItem;
import com.pharmacy.service.PurchaseService;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

public class PurchaseController {

    @FXML
    private TextField medicineIdField;

    @FXML
    private TextField quantityField;

    @FXML
    private TextField unitCostField;

    @FXML
    private Label totalAmountLabel;

    @FXML
    private TableView<PurchaseItem> itemsTable;

    @FXML
    private TableColumn<PurchaseItem, Number> medicineIdColumn;

    @FXML
    private TableColumn<PurchaseItem, Number> quantityColumn;

    @FXML
    private TableColumn<PurchaseItem, BigDecimal> unitCostColumn;

    @FXML
    private TableColumn<PurchaseItem, BigDecimal> subtotalColumn;

    @FXML
    private TableView<Purchase> purchasesTable;

    @FXML
    private TableColumn<Purchase, Number> purchaseIdColumn;

    @FXML
    private TableColumn<Purchase, String> purchaseDateColumn;

    @FXML
    private TableColumn<Purchase, BigDecimal> purchaseTotalColumn;

    @FXML
    private TableColumn<Purchase, String> statusColumn;

    @FXML
    private TableView<PurchaseItem> purchaseDetailsTable;

    @FXML
    private TableColumn<PurchaseItem, Number> detailsMedicineIdColumn;

    @FXML
    private TableColumn<PurchaseItem, Number> detailsQuantityColumn;

    @FXML
    private TableColumn<PurchaseItem, BigDecimal> detailsUnitCostColumn;

    @FXML
    private TableColumn<PurchaseItem, BigDecimal> detailsSubtotalColumn;

    @FXML
    private Button receiveButton;

    @FXML
    private Button cancelButton;

    private final PurchaseService purchaseService = new PurchaseService();

    private final ObservableList<PurchaseItem> currentItems =
            FXCollections.observableArrayList();

    private final ObservableList<Purchase> purchases =
            FXCollections.observableArrayList();

    @FXML
    public void initialize() {

        setupItemsTable();
        setupPurchasesTable();
        setupPurchaseDetailsTable();

        itemsTable.setItems(currentItems);
        purchasesTable.setItems(purchases);

        updateTotal();
        loadPurchases();

        receiveButton.setDisable(true);
        cancelButton.setDisable(true);

        purchasesTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    showSelectedPurchase(newValue);
                });
    }

    private void setupItemsTable() {

        medicineIdColumn.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(
                        data.getValue().getMedicineId()));

        quantityColumn.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(
                        data.getValue().getQuantity()));

        unitCostColumn.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(
                        data.getValue().getUnitCost()));

        subtotalColumn.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(
                        data.getValue().getSubtotal()));
    }

    private void setupPurchasesTable() {

        purchaseIdColumn.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(
                        data.getValue().getPurchaseId()));

        purchaseDateColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getPurchaseDate()
                                .format(DateTimeFormatter.ofPattern(
                                        "yyyy-MM-dd HH:mm"))));

        purchaseTotalColumn.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(
                        data.getValue().getTotalAmount()));

        statusColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getStatus().toString()));
    }

    private void setupPurchaseDetailsTable() {

        detailsMedicineIdColumn.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(
                        data.getValue().getMedicineId()));

        detailsQuantityColumn.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(
                        data.getValue().getQuantity()));

        detailsUnitCostColumn.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(
                        data.getValue().getUnitCost()));

        detailsSubtotalColumn.setCellValueFactory(
                data -> new ReadOnlyObjectWrapper<>(
                        data.getValue().getSubtotal()));
    }

    @FXML
    private void addItem() {

        try {

            int medicineId = Integer.parseInt(
                    medicineIdField.getText().trim());

            int quantity = Integer.parseInt(
                    quantityField.getText().trim());

            BigDecimal unitCost = new BigDecimal(
                    unitCostField.getText().trim());

            if (medicineId <= 0 || quantity <= 0) {
                showAlert(Alert.AlertType.WARNING,
                        "Invalid Input",
                        "Medicine ID and quantity must be greater than zero.");
                return;
            }

            if (unitCost.compareTo(BigDecimal.ZERO) < 0) {
                showAlert(Alert.AlertType.WARNING,
                        "Invalid Input",
                        "Unit cost cannot be negative.");
                return;
            }

            BigDecimal subtotal = unitCost.multiply(
                    BigDecimal.valueOf(quantity));

            PurchaseItem item = new PurchaseItem(
                    0,
                    0,
                    medicineId,
                    quantity,
                    unitCost,
                    subtotal
            );

            currentItems.add(item);

            updateTotal();
            clearItemFields();

        } catch (NumberFormatException e) {

            showAlert(Alert.AlertType.ERROR,
                    "Invalid Input",
                    "Please enter valid numbers for all fields.");
        }
    }

    @FXML
    private void removeItem() {

        PurchaseItem selectedItem =
                itemsTable.getSelectionModel().getSelectedItem();

        if (selectedItem == null) {
            showAlert(Alert.AlertType.WARNING,
                    "No Selection",
                    "Please select an item to remove.");
            return;
        }

        currentItems.remove(selectedItem);
        updateTotal();
    }

    private void updateTotal() {

        BigDecimal total = BigDecimal.ZERO;

        for (PurchaseItem item : currentItems) {
            total = total.add(item.getSubtotal());
        }

        totalAmountLabel.setText(total.toPlainString());
    }

    @FXML
    private void savePurchase() {

        if (currentItems.isEmpty()) {
            showAlert(Alert.AlertType.WARNING,
                    "Empty Purchase",
                    "Please add at least one medicine.");
            return;
        }

        try {

            int purchaseId =
                    purchaseService.createPurchase(currentItems);

            showAlert(Alert.AlertType.INFORMATION,
                    "Success",
                    "Purchase #" + purchaseId + " saved successfully.");

            currentItems.clear();
            updateTotal();
            clearItemFields();
            loadPurchases();

        } catch (Exception e) {

            showAlert(Alert.AlertType.ERROR,
                    "Purchase Error",
                    e.getMessage());
        }
    }

    @FXML
    private void receivePurchase() {

        Purchase selectedPurchase =
                purchasesTable.getSelectionModel().getSelectedItem();

        if (selectedPurchase == null) {
            showAlert(Alert.AlertType.WARNING,
                    "No Selection",
                    "Please select a purchase first.");
            return;
        }

        try {

            purchaseService.receivePurchase(
                    selectedPurchase.getPurchaseId());

            showAlert(Alert.AlertType.INFORMATION,
                    "Success",
                    "Purchase received successfully.");

            loadPurchases();

        } catch (Exception e) {

            showAlert(Alert.AlertType.ERROR,
                    "Receive Error",
                    e.getMessage());
        }
    }

    @FXML
    private void cancelPurchase() {

        Purchase selectedPurchase =
                purchasesTable.getSelectionModel().getSelectedItem();

        if (selectedPurchase == null) {
            showAlert(Alert.AlertType.WARNING,
                    "No Selection",
                    "Please select a purchase first.");
            return;
        }

        try {

            purchaseService.cancelPurchase(
                    selectedPurchase.getPurchaseId());

            showAlert(Alert.AlertType.INFORMATION,
                    "Success",
                    "Purchase cancelled successfully.");

            loadPurchases();

        } catch (Exception e) {

            showAlert(Alert.AlertType.ERROR,
                    "Cancel Error",
                    e.getMessage());
        }
    }

    private void loadPurchases() {

        try {

            purchases.setAll(
                    purchaseService.getAllPurchases());

            purchaseDetailsTable.getItems().clear();

            receiveButton.setDisable(true);
            cancelButton.setDisable(true);

        } catch (Exception e) {

            showAlert(Alert.AlertType.ERROR,
                    "Loading Error",
                    "Could not load purchase history: " + e.getMessage());
        }
    }

    private void showSelectedPurchase(Purchase purchase) {

        if (purchase == null) {

            purchaseDetailsTable.getItems().clear();
            receiveButton.setDisable(true);
            cancelButton.setDisable(true);
            return;
        }

        try {

            purchaseDetailsTable.setItems(
                    FXCollections.observableArrayList(
                            purchaseService.getPurchaseItems(
                                    purchase.getPurchaseId())));

            boolean isPending =
                    purchase.getStatus() == PurchaseStatus.PENDING;

            receiveButton.setDisable(!isPending);
            cancelButton.setDisable(!isPending);

        } catch (Exception e) {

            showAlert(Alert.AlertType.ERROR,
                    "Details Error",
                    "Could not load purchase details: " + e.getMessage());
        }
    }

    private void clearItemFields() {

        medicineIdField.clear();
        quantityField.clear();
        unitCostField.clear();
        medicineIdField.requestFocus();
    }

    private void showAlert(Alert.AlertType type,
                           String title,
                           String message) {

        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
