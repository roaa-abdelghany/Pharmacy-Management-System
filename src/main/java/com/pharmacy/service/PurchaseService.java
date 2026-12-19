package com.pharmacy.service;

import com.pharmacy.enums.PurchaseStatus;
import com.pharmacy.model.Purchase;
import com.pharmacy.model.PurchaseItem;
import com.pharmacy.repository.PurchaseRepository;
import com.pharmacy.util.SessionManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class PurchaseService {

    private final PurchaseRepository purchaseRepository;

    public PurchaseService() {
        this.purchaseRepository = new PurchaseRepository();
    }

    // Create a new purchase & calculate its total amount.
    public int createPurchase(List<PurchaseItem> items) throws Exception {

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

    // get all purchases.
    public List<Purchase> getAllPurchases() throws Exception {
        return purchaseRepository.findAll();
    }

    // get one purchase by ID.
    public Optional<Purchase> getPurchaseById(int purchaseId)
            throws Exception {

        if (purchaseId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid purchase ID."
            );
        }

        return purchaseRepository.findById(purchaseId);
    }

    // get the medicines included in a purchase.
    public List<PurchaseItem> getPurchaseItems(int purchaseId)
            throws Exception {

        if (purchaseId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid purchase ID."
            );
        }

        return purchaseRepository.findItemsByPurchaseId(purchaseId);
    }

    // cancel a purchase that hasn't been received.
    public void cancelPurchase(int purchaseId) throws Exception {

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

    // mark a pending purchase as received.
    public void receivePurchase(int purchaseId) throws Exception {

        Purchase purchase = purchaseRepository.findById(purchaseId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Purchase not found.")
                );

        if (purchase.getStatus() == PurchaseStatus.RECEIVED) {
            throw new IllegalStateException(
                    "This purchase has already been received."
            );
        }

        if (purchase.getStatus() == PurchaseStatus.CANCELLED) {
            throw new IllegalStateException(
                    "A cancelled purchase cannot be received."
            );
        }

        boolean updated = purchaseRepository.updateStatus(
                purchaseId,
                PurchaseStatus.RECEIVED,
                LocalDateTime.now()
        );

        if (!updated) {
            throw new IllegalStateException(
                    "Could not receive the purchase."
            );
        }

    }
}
