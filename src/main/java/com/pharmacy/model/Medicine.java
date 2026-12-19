package com.pharmacy.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Medicine {
    private int medicineId;
    private String name;
    private String barcode;
    private String description;
    private java.math.BigDecimal price;
    private int quantity;
    private java.time.LocalDate expiryDate;
    private int minimumStockLevel;
    private int categoryId;
    private boolean active;

    public Medicine() {
    }

    public Medicine(int medicineId, String name, String barcode, String description, java.math.BigDecimal price, int quantity, java.time.LocalDate expiryDate, int minimumStockLevel, int categoryId, boolean active) {
        this.medicineId = medicineId;
        this.name = name;
        this.barcode = barcode;
        this.description = description;
        this.price = price;
        this.quantity = quantity;
        this.expiryDate = expiryDate;
        this.minimumStockLevel = minimumStockLevel;
        this.categoryId = categoryId;
        this.active = active;
    }

    public int getMedicineId() {
        return medicineId;
    }

    public void setMedicineId(int medicineId) {
        this.medicineId = medicineId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public java.math.BigDecimal getPrice() {
        return price;
    }

    public void setPrice(java.math.BigDecimal price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public java.time.LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(java.time.LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public int getMinimumStockLevel() {
        return minimumStockLevel;
    }

    public void setMinimumStockLevel(int minimumStockLevel) {
        this.minimumStockLevel = minimumStockLevel;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}