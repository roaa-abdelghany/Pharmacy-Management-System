package com.pharmacy.controller;

import com.pharmacy.model.Category;
import com.pharmacy.model.Medicine;
import com.pharmacy.service.MedicineService;
import com.pharmacy.service.InventoryService;
import com.pharmacy.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.LocalDate;

public class MedicineController {
    @FXML
    private TableView<Medicine> medicineTable;
    @FXML
    private TableColumn<Medicine, Integer> idColumn, quantityColumn, minimumColumn;
    @FXML
    private TableColumn<Medicine, String> nameColumn, barcodeColumn, expiryColumn, statusColumn;
    @FXML
    private TableColumn<Medicine, BigDecimal> priceColumn;
    @FXML
    private TextField nameField, barcodeField, descriptionField, priceField, quantityField, minimumField, searchField;
    @FXML
    private DatePicker expiryPicker;
    @FXML
    private ComboBox<Category> categoryBox;
    @FXML
    private Label statusLabel;
    @FXML
    private Button activationButton;
    private final MedicineService service = new MedicineService();
    private final InventoryService inventoryService = new InventoryService();
    private Medicine selected;

    @FXML
    public void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("medicineId"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        barcodeColumn.setCellValueFactory(new PropertyValueFactory<>("barcode"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        expiryColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getExpiryDate().toString()));
        statusColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().isActive() ? "Active" : "Inactive"));
        minimumColumn.setCellValueFactory(new PropertyValueFactory<>("minimumStockLevel"));
        categoryBox.setConverter(new StringConverter<>() {
            public String toString(Category c) {
                return c == null ? "" : c.getCategoryName();
            }

            public Category fromString(String s) {
                return null;
            }
        });
        medicineTable.getSelectionModel().selectedItemProperty().addListener((o, a, m) -> {
            populate(m);
        });
        refresh();
    }

    @FXML
    private void handleAdd() {
        try {
            Medicine m = readForm();
            m.setQuantity(Integer.parseInt(quantityField.getText().trim()));
            service.addMedicine(m);
            clearForm();
            refresh();
            message("Medicine added successfully.");
        } catch (Exception e) {
            error(e);
        }
    }

    @FXML
    private void handleUpdate() {
        if (selected == null) {
            message("Select a medicine first.");
            return;
        }
        try {
            Medicine m = readForm();
            m.setMedicineId(selected.getMedicineId());
            int requestedQuantity = Integer.parseInt(quantityField.getText().trim());
            if (requestedQuantity < 0) throw new IllegalArgumentException("Quantity cannot be negative.");
            m.setQuantity(selected.getQuantity());
            m.setActive(selected.isActive());
            service.updateMedicine(m);
            int delta = requestedQuantity - selected.getQuantity();
            if (delta != 0) {
                var user = SessionManager.getCurrentUser().orElseThrow(() -> new IllegalStateException("Please log in."));
                inventoryService.adjustStock(selected.getMedicineId(), delta, "Quantity corrected from Medicine Management", user.getUserId());
            }
            clearForm();
            refresh();
            message("Medicine details and quantity saved successfully.");
        } catch (Exception e) {
            error(e);
        }
    }

    @FXML
    private void handleDeactivate() {
        if (selected == null) {
            message("Select a medicine first.");
            return;
        }
        try {
            boolean wasActive = selected.isActive();
            if (wasActive) service.deactivateMedicine(selected.getMedicineId());
            else service.activateMedicine(selected.getMedicineId());
            clearForm();
            refresh();
            message(wasActive ? "Medicine deactivated." : "Medicine activated.");
        } catch (Exception e) {
            error(e);
        }
    }

    @FXML
    private void handleSearch() {
        try {
            medicineTable.setItems(FXCollections.observableArrayList(service.searchMedicines(searchField.getText())));
        } catch (Exception e) {
            error(e);
        }
    }

    @FXML
    private void handleRefresh() {
        searchField.clear();
        refresh();
    }

    @FXML
    private void handleClear() {
        clearForm();
        statusLabel.setText("");
    }

    @FXML
    private void handleAddCategory() {
        TextInputDialog d = new TextInputDialog();
        d.setTitle("Add category");
        d.setHeaderText("New medicine category");
        d.setContentText("Category name:");
        d.showAndWait().ifPresent(name -> {
            try {
                Category c = service.addCategory(name, "");
                loadCategories();
                categoryBox.getSelectionModel().select(c);
                message("Category added.");
            } catch (Exception e) {
                error(e);
            }
        });
    }

    private Medicine readForm() {
        Category c = categoryBox.getValue();
        if (c == null) throw new IllegalArgumentException("Select a category.");
        String name = nameField.getText(), barcode = barcodeField.getText();
        BigDecimal price = new BigDecimal(priceField.getText().trim());
        int min = Integer.parseInt(minimumField.getText().trim());
        LocalDate expiry = expiryPicker.getValue();
        return new Medicine(0, name, barcode, descriptionField.getText(), price, 0, expiry, min, c.getCategoryId(), true);
    }

    private void populate(Medicine m) {
        selected = m;
        if (m == null) return;
        nameField.setText(m.getName());
        barcodeField.setText(m.getBarcode());
        descriptionField.setText(m.getDescription());
        priceField.setText(m.getPrice().toPlainString());
        quantityField.setText(Integer.toString(m.getQuantity()));
        minimumField.setText(Integer.toString(m.getMinimumStockLevel()));
        expiryPicker.setValue(m.getExpiryDate());
        categoryBox.getItems().stream().filter(c -> c.getCategoryId() == m.getCategoryId()).findFirst().ifPresent(categoryBox.getSelectionModel()::select);
        if (activationButton != null)
            activationButton.setText(m.isActive() ? "Deactivate selected" : "Activate selected");
    }

    @FXML
    private void handleRenameCategory() {
        Category selectedCategory = categoryBox.getValue();
        if (selectedCategory == null) {
            message("Select a category first.");
            return;
        }
        TextInputDialog d = new TextInputDialog(selectedCategory.getCategoryName());
        d.setTitle("Rename category");
        d.setHeaderText("Update category name");
        d.setContentText("Category name:");
        d.showAndWait().ifPresent(name -> {
            try {
                selectedCategory.setCategoryName(name.trim());
                service.updateCategory(selectedCategory);
                loadCategories();
                categoryBox.getItems().stream().filter(c -> c.getCategoryId() == selectedCategory.getCategoryId()).findFirst().ifPresent(categoryBox.getSelectionModel()::select);
                message("Category updated.");
            } catch (Exception e) {
                error(e);
            }
        });
    }

    private void clearForm() {
        selected = null;
        if (activationButton != null) activationButton.setText("Deactivate selected");
        medicineTable.getSelectionModel().clearSelection();
        nameField.clear();
        barcodeField.clear();
        descriptionField.clear();
        priceField.clear();
        quantityField.clear();
        minimumField.clear();
        expiryPicker.setValue(null);
        categoryBox.getSelectionModel().clearSelection();
    }

    private void refresh() {
        try {
            loadCategories();
            medicineTable.setItems(FXCollections.observableArrayList(service.getAllMedicines()));
        } catch (Exception e) {
            error(e);
        }
    }

    private void loadCategories() throws Exception {
        categoryBox.setItems(FXCollections.observableArrayList(service.getCategories()));
    }

    private void message(String s) {
        statusLabel.setText(s);
    }

    private void error(Exception e) {
        statusLabel.setText(e.getMessage() == null ? "Operation failed." : e.getMessage());
        new Alert(Alert.AlertType.ERROR, "Operation failed: " + e.getMessage(), ButtonType.OK).showAndWait();
    }
}
