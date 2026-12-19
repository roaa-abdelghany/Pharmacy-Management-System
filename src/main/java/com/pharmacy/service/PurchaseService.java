package com.pharmacy.service;

import com.pharmacy.enums.PurchaseStatus;
import com.pharmacy.database.DatabaseConnection;
import com.pharmacy.model.Purchase;
import com.pharmacy.model.PurchaseItem;
import com.pharmacy.repository.PurchaseRepository;
import com.pharmacy.util.SessionManager;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class PurchaseService {

    private final PurchaseRepository purchaseRepository;

    public PurchaseService() {
        this.purchaseRepository = new PurchaseRepository();
    }

    public int createPurchase(List<PurchaseItem> items) throws Exception {
        AccessControl.require("MANAGE_PURCHASES");

        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException(
                    "A purchase must contain at least one medicine."
            );
        }

        int userId = SessionManager.getCurrentUser()
                .orElseThrow(() ->
                        new IllegalStateException("Please log in first.")
                )
                .getUserId();

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (PurchaseItem item : items) {

            if (item.getMedicineId() <= 0) {
                throw new IllegalArgumentException(
                        "Invalid medicine ID."
                );
            }

            if (item.getQuantity() <= 0) {
                throw new IllegalArgumentException(
                        "Quantity must be greater than zero."
                );
            }

            if (item.getUnitCost() == null ||
                    item.getUnitCost().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                        "Unit cost cannot be negative or empty."
                );
            }

            BigDecimal subtotal = item.getUnitCost()
                    .multiply(BigDecimal.valueOf(item.getQuantity()));

            item.setSubtotal(subtotal);

            totalAmount = totalAmount.add(subtotal);
        }

        Purchase purchase = new Purchase();

        purchase.setPurchaseDate(LocalDateTime.now());
        purchase.setTotalAmount(totalAmount);
        purchase.setStatus(PurchaseStatus.PENDING);
        purchase.setReceivedDate(null);
        purchase.setUserId(userId);

        return purchaseRepository.savePurchase(purchase, items);
    }

    public List<Purchase> getAllPurchases() throws Exception {
        AccessControl.require("MANAGE_PURCHASES");
        return purchaseRepository.findAll();
    }

    public Optional<Purchase> getPurchaseById(int purchaseId)
            throws Exception {
        AccessControl.require("MANAGE_PURCHASES");

        if (purchaseId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid purchase ID."
            );
        }

        return purchaseRepository.findById(purchaseId);
    }

    public List<PurchaseItem> getPurchaseItems(int purchaseId)
            throws Exception {
        AccessControl.require("MANAGE_PURCHASES");

        if (purchaseId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid purchase ID."
            );
        }

        return purchaseRepository.findItemsByPurchaseId(purchaseId);
    }

    public void cancelPurchase(int purchaseId) throws Exception {
        AccessControl.require("MANAGE_PURCHASES");

        Purchase purchase = purchaseRepository.findById(purchaseId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Purchase not found.")
                );

        if (purchase.getStatus() != PurchaseStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending purchases can be cancelled."
            );
        }

        boolean updated = purchaseRepository.updateStatus(
                purchaseId,
                PurchaseStatus.CANCELLED,
                null
        );

        if (!updated) {
            throw new IllegalStateException(
                    "Could not cancel the purchase."
            );
        }
    }

    public void receivePurchase(int purchaseId) throws Exception {
        AccessControl.require("MANAGE_PURCHASES");
        int userId = SessionManager.getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("Please log in first."))
                .getUserId();
        InventoryService inventory = new InventoryService();
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String currentStatus;
                try (PreparedStatement statusQuery = connection.prepareStatement(
                        "SELECT status FROM purchases WHERE purchase_id=?")) {
                    statusQuery.setInt(1, purchaseId);
                    try (ResultSet statusResult = statusQuery.executeQuery()) {
                        if (!statusResult.next()) throw new IllegalArgumentException("Purchase not found.");
                        currentStatus = statusResult.getString("status");
                    }
                }
                if (!PurchaseStatus.PENDING.name().equals(currentStatus)) {
                    throw new IllegalStateException("Only pending purchases can be received.");
                }
                List<PurchaseItem> items;
                try (PreparedStatement ps = connection.prepareStatement(
                        "SELECT medicine_id, quantity FROM purchase_items WHERE purchase_id=?")) {
                    ps.setInt(1, purchaseId);
                    try (ResultSet rs = ps.executeQuery()) {
                        items = new java.util.ArrayList<>();
                        while (rs.next()) {
                            PurchaseItem item = new PurchaseItem();
                            item.setMedicineId(rs.getInt("medicine_id"));
                            item.setQuantity(rs.getInt("quantity"));
                            items.add(item);
                        }
                    }
                }
                if (items.isEmpty()) throw new IllegalStateException("This purchase has no items.");
                for (PurchaseItem item : items) {
                    inventory.increaseStockFromPurchase(connection, item.getMedicineId(), item.getQuantity(), userId);
                }
                try (PreparedStatement ps = connection.prepareStatement(
                        "UPDATE purchases SET status='RECEIVED', received_date=? WHERE purchase_id=? AND status='PENDING'")) {
                    ps.setString(1, LocalDateTime.now().toString());
                    ps.setInt(2, purchaseId);
                    if (ps.executeUpdate() != 1)
                        throw new SQLException("Purchase status changed before it could be received.");
                }
                connection.commit();
            } catch (Exception ex) {
                connection.rollback();
                throw ex;
            }
        }
    }
}
