
package com.pharmacy.service;

import com.pharmacy.database.DatabaseConnection;
import com.pharmacy.enums.SaleStatus;
import com.pharmacy.model.Medicine;
import com.pharmacy.model.Receipt;
import com.pharmacy.model.Sale;
import com.pharmacy.model.SaleItem;
import com.pharmacy.repository.MedicineRepository;
import com.pharmacy.repository.SaleRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SalesService {

    private final SaleRepository saleRepository;
    private final MedicineRepository medicineRepository;
    private final InventoryService inventoryService;

    public SalesService() {

        saleRepository = new SaleRepository();
        medicineRepository = new MedicineRepository();
        inventoryService = new InventoryService();
    }

    public List<Medicine> searchMedicines(String searchText)
            throws SQLException {
        AccessControl.requireAuthenticated();

        if (searchText == null || searchText.trim().isEmpty()) {
            return medicineRepository.findAll();
        }

        return medicineRepository.search(searchText.trim());
    }

    public BigDecimal calculateSubtotal(
            int quantity, BigDecimal unitPrice) {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }

        if (unitPrice == null ||
                unitPrice.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Medicine price is invalid.");
        }

        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public BigDecimal calculateTotal(List<SaleItem> items) {

        BigDecimal total = BigDecimal.ZERO;

        for (SaleItem item : items) {

            if (item == null || item.getSubtotal() == null) {
                throw new IllegalArgumentException(
                        "Invalid item in shopping cart.");
            }

            total = total.add(item.getSubtotal());
        }

        return total;
    }

    public int createDraftSale(
            List<SaleItem> cartItems,
            int userId) throws SQLException {
        AccessControl.require("PROCESS_SALES");

        if (cartItems == null || cartItems.isEmpty()) {
            throw new IllegalArgumentException(
                    "Add medicines to the cart first.");
        }

        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "A valid user is required.");
        }

        List<SaleItem> itemsToSave = new ArrayList<>();

        for (SaleItem cartItem : cartItems) {

            if (cartItem.getQuantity() <= 0) {
                throw new IllegalArgumentException(
                        "Quantity must be greater than zero.");
            }

            Optional<Medicine> medicineResult =
                    medicineRepository.findById(
                            cartItem.getMedicineId());

            if (medicineResult.isEmpty()) {
                throw new IllegalArgumentException(
                        "Medicine was not found.");
            }

            Medicine medicine = medicineResult.get();

            if (!medicine.isActive()) {
                throw new IllegalArgumentException(medicine.getName() + " is not active.");
            }
            if (medicine.getExpiryDate() == null || medicine.getExpiryDate().isBefore(java.time.LocalDate.now())) {
                throw new IllegalArgumentException("Expired medicine cannot be sold: " + medicine.getName());
            }
            int availableStock =
                    inventoryService.getAvailableStock(
                            medicine.getMedicineId());

            if (cartItem.getQuantity() > availableStock) {
                throw new IllegalArgumentException(
                        "Not enough stock for " + medicine.getName()
                                + ". Available: " + availableStock);
            }
            BigDecimal price = medicine.getPrice();

            BigDecimal subtotal = calculateSubtotal(
                    cartItem.getQuantity(), price);

            SaleItem item = new SaleItem(
                    0,
                    0,
                    medicine.getMedicineId(),
                    cartItem.getQuantity(),
                    price,
                    subtotal
            );

            itemsToSave.add(item);
        }

        BigDecimal total = calculateTotal(itemsToSave);

        Sale sale = new Sale(
                0,
                LocalDateTime.now(),
                total,
                SaleStatus.DRAFT,
                userId
        );
        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                int saleId =
                        saleRepository.insertSale(connection, sale);

                saleRepository.insertSaleItems(
                        connection, saleId, itemsToSave);

                connection.commit();

                return saleId;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();
                throw e;
            }
        }
    }

    public Receipt completeSaleAfterSuccessfulPayment(
            int saleId, int userId) throws SQLException {
        AccessControl.require("PROCESS_PAYMENTS");

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                Sale sale = saleRepository.findById(
                        connection, saleId
                ).orElseThrow(() ->
                        new IllegalArgumentException(
                                "Sale was not found."));

                if (sale.getStatus() == SaleStatus.COMPLETED) {
                    return saleRepository.findReceiptBySaleId(saleId)
                            .orElseThrow(() -> new IllegalStateException("Completed sale has no receipt."));
                }

                if (sale.getStatus() == SaleStatus.CANCELLED) {
                    throw new IllegalArgumentException(
                            "This sale has been cancelled.");
                }

                boolean paymentSuccessful =
                        saleRepository.hasSuccessfulPayment(
                                connection,
                                saleId,
                                sale.getTotalAmount());

                if (!paymentSuccessful) {
                    throw new IllegalStateException(
                            "Successful full payment is required.");
                }

                List<SaleItem> items =
                        saleRepository.findItemsBySaleId(
                                connection, saleId);

                if (items.isEmpty()) {
                    throw new IllegalArgumentException(
                            "This sale has no items.");
                }
                for (SaleItem item : items) {

                    inventoryService.decreaseStockForSale(
                            connection,
                            item.getMedicineId(),
                            item.getQuantity(),
                            userId
                    );
                }

                saleRepository.updateStatus(
                        connection,
                        saleId,
                        SaleStatus.COMPLETED
                );
                Receipt receipt =
                        saleRepository.insertReceipt(
                                connection,
                                saleId,
                                sale.getTotalAmount()
                        );

                connection.commit();

                return receipt;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();
                throw e;
            }
        }
    }

    public void cancelDraftSale(int saleId) throws SQLException {
        AccessControl.require("PROCESS_SALES");

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                Sale sale = saleRepository.findById(
                        connection, saleId
                ).orElseThrow(() ->
                        new IllegalArgumentException(
                                "Sale was not found."));

                if (sale.getStatus() != SaleStatus.DRAFT) {
                    throw new IllegalArgumentException(
                            "Only draft sales can be cancelled.");
                }

                saleRepository.updateStatus(
                        connection,
                        saleId,
                        SaleStatus.CANCELLED
                );

                connection.commit();

            } catch (SQLException | RuntimeException e) {

                connection.rollback();
                throw e;
            }
        }
    }

    public List<Sale> getSalesHistory() throws SQLException {
        AccessControl.require("PROCESS_SALES");
        return saleRepository.findAll();
    }

    public Optional<Receipt> getReceiptForSale(
            int saleId) throws SQLException {
        AccessControl.require("PROCESS_SALES");

        return saleRepository.findReceiptBySaleId(saleId);
    }
}
