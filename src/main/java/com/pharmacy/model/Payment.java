package com.pharmacy.model;

import com.pharmacy.enums.PaymentMethod;
import com.pharmacy.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Payment {
    private int paymentId;
    private int saleId;
    private java.math.BigDecimal amount;
    private java.time.LocalDateTime paymentDate;
    private com.pharmacy.enums.PaymentMethod paymentMethod;
    private com.pharmacy.enums.PaymentStatus paymentStatus;
    private String transactionReference;

    public Payment() {
    }

    public Payment(int paymentId, int saleId, java.math.BigDecimal amount, java.time.LocalDateTime paymentDate, com.pharmacy.enums.PaymentMethod paymentMethod, com.pharmacy.enums.PaymentStatus paymentStatus, String transactionReference) {
        this.paymentId = paymentId;
        this.saleId = saleId;
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.paymentMethod = paymentMethod;
        this.paymentStatus = paymentStatus;
        this.transactionReference = transactionReference;
    }

    public int getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(int paymentId) {
        this.paymentId = paymentId;
    }

    public int getSaleId() {
        return saleId;
    }

    public void setSaleId(int saleId) {
        this.saleId = saleId;
    }

    public java.math.BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(java.math.BigDecimal amount) {
        this.amount = amount;
    }

    public java.time.LocalDateTime getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(java.time.LocalDateTime paymentDate) {
        this.paymentDate = paymentDate;
    }

    public com.pharmacy.enums.PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(com.pharmacy.enums.PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public com.pharmacy.enums.PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(com.pharmacy.enums.PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }
}