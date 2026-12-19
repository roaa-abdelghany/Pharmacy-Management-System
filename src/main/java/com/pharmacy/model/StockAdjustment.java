package com.pharmacy.model;

import java.time.LocalDateTime;

public class StockAdjustment {
    private int adjustmentId;
    private int medicineId;
    private java.time.LocalDateTime adjustmentDate;
    private int quantityChange;
    private String reason;
    private int userId;

    public StockAdjustment() {
    }

    public StockAdjustment(int adjustmentId, int medicineId, java.time.LocalDateTime adjustmentDate, int quantityChange, String reason, int userId) {
        this.adjustmentId = adjustmentId;
        this.medicineId = medicineId;
        this.adjustmentDate = adjustmentDate;
        this.quantityChange = quantityChange;
        this.reason = reason;
        this.userId = userId;
    }

    public int getAdjustmentId() {
        return adjustmentId;
    }

    public void setAdjustmentId(int adjustmentId) {
        this.adjustmentId = adjustmentId;
    }

    public int getMedicineId() {
        return medicineId;
    }

    public void setMedicineId(int medicineId) {
        this.medicineId = medicineId;
    }

    public java.time.LocalDateTime getAdjustmentDate() {
        return adjustmentDate;
    }

    public void setAdjustmentDate(java.time.LocalDateTime adjustmentDate) {
        this.adjustmentDate = adjustmentDate;
    }

    public int getQuantityChange() {
        return quantityChange;
    }

    public void setQuantityChange(int quantityChange) {
        this.quantityChange = quantityChange;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }
}