package com.pharmacy.service;

import com.pharmacy.database.DatabaseConnection;
import com.pharmacy.enums.PaymentMethod;
import com.pharmacy.enums.PaymentStatus;
import com.pharmacy.enums.SaleStatus;
import com.pharmacy.exception.PaymentException;
import com.pharmacy.model.Payment;
import com.pharmacy.model.Receipt;
import com.pharmacy.model.Sale;
import com.pharmacy.model.SaleItem;
import com.pharmacy.payment.PaymentGateway;
import com.pharmacy.payment.SimulatedPaymentGateway;
import com.pharmacy.repository.PaymentRepository;
import com.pharmacy.repository.SaleRepository;
import com.pharmacy.util.SessionManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final SaleRepository saleRepository;
    private final InventoryService inventoryService;
    private final PaymentGateway gateway;

    public PaymentService() {
        this(new PaymentRepository(), new SaleRepository(), new InventoryService(), new SimulatedPaymentGateway());
    }

    public PaymentService(PaymentRepository paymentRepository, PaymentGateway gateway) {
        this(paymentRepository, new SaleRepository(), new InventoryService(), gateway);
    }

    public PaymentService(PaymentRepository paymentRepository, SaleRepository saleRepository,
                          InventoryService inventoryService, PaymentGateway gateway) {
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.saleRepository = Objects.requireNonNull(saleRepository);
        this.inventoryService = Objects.requireNonNull(inventoryService);
        this.gateway = Objects.requireNonNull(gateway);
    }

    public PaymentResult processPayment(int saleId, PaymentMethod method, BigDecimal amountReceived)
            throws PaymentException {
        try {
            AccessControl.require("PROCESS_PAYMENTS");
        } catch (SecurityException ex) {
            throw new PaymentException(ex.getMessage(), ex);
        }
        int userId = SessionManager.getCurrentUser()
                .orElseThrow(() -> new PaymentException("Please log in before processing a payment."))
                .getUserId();
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                PaymentResult result = processPayment(connection, saleId, method, amountReceived, userId);
                connection.commit();
                return result;
            } catch (Exception e) {
                connection.rollback();
                if (e instanceof PaymentException pe) throw pe;
                if (e instanceof SQLException se)
                    throw new PaymentException("Could not complete the sale transaction.", se);
                if (e instanceof RuntimeException re) throw re;
                throw new PaymentException("Payment could not be completed.", e);
            }
        } catch (SQLException e) {
            throw new PaymentException("Database error while processing payment.", e);
        }
    }

    private PaymentResult processPayment(Connection connection, int saleId, PaymentMethod method,
                                         BigDecimal amountReceived, int userId) throws Exception {
        Objects.requireNonNull(method, "Payment method is required.");
        Sale sale = saleRepository.findById(connection, saleId)
                .orElseThrow(() -> new PaymentException("Sale #" + saleId + " was not found."));
        BigDecimal total = sale.getTotalAmount();
        if (total == null || total.signum() <= 0) throw new PaymentException("Sale total must be greater than zero.");
        if (sale.getStatus() == SaleStatus.COMPLETED) throw new PaymentException("This sale is already completed.");
        if (sale.getStatus() == SaleStatus.CANCELLED) throw new PaymentException("A cancelled sale cannot be paid.");
        if (sale.getStatus() != SaleStatus.DRAFT && sale.getStatus() != SaleStatus.PENDING_PAYMENT)
            throw new PaymentException("Only draft or pending-payment sales can be paid.");
        if (saleRepository.hasSuccessfulPayment(connection, saleId, total))
            throw new PaymentException("This sale already has a successful full payment.");

        List<SaleItem> saleItems = saleRepository.findItemsBySaleId(connection, saleId);
        if (saleItems.isEmpty()) throw new PaymentException("This sale has no items.");
        for (SaleItem item : saleItems) {
            var medicine = inventoryService.findMedicineById(item.getMedicineId())
                    .orElseThrow(() -> new PaymentException("A medicine in this sale no longer exists."));
            if (!medicine.isActive())
                throw new PaymentException("Inactive medicine cannot be sold: " + medicine.getName());
            if (medicine.getExpiryDate() == null || medicine.getExpiryDate().isBefore(java.time.LocalDate.now()))
                throw new PaymentException("Expired medicine cannot be paid for or sold: " + medicine.getName());
        }

        BigDecimal chargedAmount = total;
        BigDecimal change = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        PaymentStatus paymentStatus;
        String reference;
        if (method == PaymentMethod.CASH) {
            if (amountReceived == null || amountReceived.compareTo(total) < 0)
                throw new PaymentException("Cash received must be at least the sale total.");
            change = amountReceived.subtract(total).setScale(2, RoundingMode.HALF_UP);
            paymentStatus = PaymentStatus.SUCCESSFUL;
            reference = "CASH-" + saleId + "-" + System.currentTimeMillis();
        } else {
            try {
                PaymentGateway.GatewayResult gatewayResult = gateway.charge(total, method);
                paymentStatus = gatewayResult == null || gatewayResult.status() == null
                        ? PaymentStatus.FAILED : gatewayResult.status();
                reference = gatewayResult == null ? "GATEWAY-INVALID-RESPONSE" : gatewayResult.transactionReference();
            } catch (Exception ex) {
                paymentStatus = PaymentStatus.FAILED;
                reference = "GATEWAY-ERROR-" + ex.getClass().getSimpleName();
            }
        }

        Payment payment = new Payment(0, saleId, chargedAmount, LocalDateTime.now(), method, paymentStatus, reference);
        payment.setPaymentId(paymentRepository.insert(connection, payment));

        if (paymentStatus == PaymentStatus.SUCCESSFUL) {
            for (SaleItem item : saleItems) {
                inventoryService.decreaseStockForSale(connection, item.getMedicineId(), item.getQuantity(), userId);
            }
            saleRepository.updateStatus(connection, saleId, SaleStatus.COMPLETED);
            Receipt receipt = saleRepository.insertReceipt(connection, saleId, total);
            return new PaymentResult(payment, change, receipt);
        }
        return new PaymentResult(payment, change, null);
    }

    public record PaymentResult(Payment payment, BigDecimal change, Receipt receipt) {
    }
}
