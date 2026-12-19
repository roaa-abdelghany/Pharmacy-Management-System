package com.pharmacy.model;

import com.pharmacy.enums.PurchaseStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Purchase {
    private int purchaseId;
    private java.time.LocalDateTime purchaseDate;
    private java.math.BigDecimal totalAmount;
    private com.pharmacy.enums.PurchaseStatus status;
    private java.time.LocalDateTime receivedDate;
    private int userId;

    public Purchase() {
    }

    public Purchase(int purchaseId, java.time.LocalDateTime purchaseDate, java.math.BigDecimal totalAmount, com.pharmacy.enums.PurchaseStatus status, java.time.LocalDateTime receivedDate, int userId) {
        this.purchaseId = purchaseId;
        this.purchaseDate = purchaseDate;
        this.totalAmount = totalAmount;
        this.status = status;
        this.receivedDate = receivedDate;
        this.userId = userId;
    }

    public int getPurchaseId() {
        return purchaseId;
    }

    public void setPurchaseId(int purchaseId) {
        this.purchaseId = purchaseId;
    }

    public java.time.LocalDateTime getPurchaseDate() {
        return purchaseDate;
    }

    public void setPurchaseDate(java.time.LocalDateTime purchaseDate) {
        this.purchaseDate = purchaseDate;
    }

    public java.math.BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(java.math.BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public com.pharmacy.enums.PurchaseStatus getStatus() {
        return status;
    }

    public void setStatus(com.pharmacy.enums.PurchaseStatus status) {
        this.status = status;
    }

    public java.time.LocalDateTime getReceivedDate() {
        return receivedDate;
    }

    public void setReceivedDate(java.time.LocalDateTime receivedDate) {
        this.receivedDate = receivedDate;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }
}