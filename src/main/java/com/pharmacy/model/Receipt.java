package com.pharmacy.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Receipt {
    private int receiptId;
    private int saleId;
    private String receiptNumber;
    private java.time.LocalDateTime issueDate;
    private java.math.BigDecimal totalAmount;

    public Receipt() {
    }

    public Receipt(int receiptId, int saleId, String receiptNumber, java.time.LocalDateTime issueDate, java.math.BigDecimal totalAmount) {
        this.receiptId = receiptId;
        this.saleId = saleId;
        this.receiptNumber = receiptNumber;
        this.issueDate = issueDate;
        this.totalAmount = totalAmount;
    }

    public int getReceiptId() {
        return receiptId;
    }

    public void setReceiptId(int receiptId) {
        this.receiptId = receiptId;
    }

    public int getSaleId() {
        return saleId;
    }

    public void setSaleId(int saleId) {
        this.saleId = saleId;
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public void setReceiptNumber(String receiptNumber) {
        this.receiptNumber = receiptNumber;
    }

    public java.time.LocalDateTime getIssueDate() {
        return issueDate;
    }

    public void setIssueDate(java.time.LocalDateTime issueDate) {
        this.issueDate = issueDate;
    }

    public java.math.BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(java.math.BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }
}