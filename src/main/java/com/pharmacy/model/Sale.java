package com.pharmacy.model;

import com.pharmacy.enums.SaleStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Sale {
    private int saleId;
    private java.time.LocalDateTime saleDate;
    private java.math.BigDecimal totalAmount;
    private com.pharmacy.enums.SaleStatus status;
    private int userId;

    public Sale() {
    }

    public Sale(int saleId, java.time.LocalDateTime saleDate, java.math.BigDecimal totalAmount, com.pharmacy.enums.SaleStatus status, int userId) {
        this.saleId = saleId;
        this.saleDate = saleDate;
        this.totalAmount = totalAmount;
        this.status = status;
        this.userId = userId;
    }

    public int getSaleId() {
        return saleId;
    }

    public void setSaleId(int saleId) {
        this.saleId = saleId;
    }

    public java.time.LocalDateTime getSaleDate() {
        return saleDate;
    }

    public void setSaleDate(java.time.LocalDateTime saleDate) {
        this.saleDate = saleDate;
    }

    public java.math.BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(java.math.BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public com.pharmacy.enums.SaleStatus getStatus() {
        return status;
    }

    public void setStatus(com.pharmacy.enums.SaleStatus status) {
        this.status = status;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }
}