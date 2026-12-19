package com.pharmacy.repository;

import com.pharmacy.database.DatabaseConnection;
import com.pharmacy.enums.PurchaseStatus;
import com.pharmacy.model.Purchase;
import com.pharmacy.model.PurchaseItem;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PurchaseRepository {

    // Save a purchas and all its items in one transaction.
    public int savePurchase(Purchase purchase, List<PurchaseItem> items)
            throws SQLException {

        if (purchase == null || items == null || items.isEmpty()) {
            throw new IllegalArgumentException(
                    "Purchase and purchase items are required."
            );
        }

        String purchaseSql =
                "INSERT INTO purchases (total_amount, status, user_id) " +
                "VALUES (?, ?, ?)";

        String itemSql =
                "INSERT INTO purchase_items " +
                "(purchase_id, medicine_id, quantity, unit_cost, subtotal) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                int purchaseId;

                try (PreparedStatement statement = connection.prepareStatement(
                        purchaseSql, Statement.RETURN_GENERATED_KEYS)) {

                    statement.setBigDecimal(1, purchase.getTotalAmount());
                    statement.setString(2, purchase.getStatus().name());
                    statement.setInt(3, purchase.getUserId());

                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException(
                                    "Could not get the purchase ID."
                            );
                        }

                        purchaseId = keys.getInt(1);
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(itemSql)) {

                    for (PurchaseItem item : items) {

                        statement.setInt(1, purchaseId);
                        statement.setInt(2, item.getMedicineId());
                        statement.setInt(3, item.getQuantity());
                        statement.setBigDecimal(4, item.getUnitCost());
                        statement.setBigDecimal(5, item.getSubtotal());

                        statement.addBatch();
                    }

                    statement.executeBatch();
                }

                connection.commit();

                purchase.setPurchaseId(purchaseId);

                return purchaseId;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    // Return all purchases, newest first.
    public List<Purchase> findAll() throws SQLException {

        List<Purchase> purchases = new ArrayList<>();

        String sql =
                "SELECT * FROM purchases ORDER BY purchase_date DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                purchases.add(mapPurchase(result));
            }
        }

        return purchases;
    }

    // Find one purchase using its ID.
    public Optional<Purchase> findById(int purchaseId) throws SQLException {

        String sql =
                "SELECT * FROM purchases WHERE purchase_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, purchaseId);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return Optional.of(mapPurchase(result));
                }
            }
        }

        return Optional.empty();
    }

    // Get all items belong to a purchase.
    public List<PurchaseItem> findItemsByPurchaseId(int purchaseId)
            throws SQLException {

        List<PurchaseItem> items = new ArrayList<>();

        String sql =
                "SELECT * FROM purchase_items WHERE purchase_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, purchaseId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    PurchaseItem item = new PurchaseItem();

                    item.setPurchaseItemId(
                            result.getInt("purchase_item_id")
                    );
                    item.setPurchaseId(
                            result.getInt("purchase_id")
                    );
                    item.setMedicineId(
                            result.getInt("medicine_id")
                    );
                    item.setQuantity(
                            result.getInt("quantity")
                    );
                    item.setUnitCost(
                            result.getBigDecimal("unit_cost")
                    );
                    item.setSubtotal(
                            result.getBigDecimal("subtotal")
                    );

                    items.add(item);
                }
            }
        }

        return items;
    }

    public boolean updateStatus(
            int purchaseId,
            PurchaseStatus status,
            LocalDateTime receivedDate
    ) throws SQLException {

        String sql =
                "UPDATE purchases " +
                "SET status = ?, received_date = ? " +
                "WHERE purchase_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, status.name());

            if (receivedDate == null) {
                statement.setNull(2, java.sql.Types.VARCHAR);
            } else {
                statement.setString(2, receivedDate.toString());
            }

            statement.setInt(3, purchaseId);

            return statement.executeUpdate() > 0;
        }
    }

    // Convert a database row into a Purchase object.
    private Purchase mapPurchase(ResultSet result) throws SQLException {

        Purchase purchase = new Purchase();

        purchase.setPurchaseId(result.getInt("purchase_id"));

        String purchaseDate = result.getString("purchase_date");

        if (purchaseDate != null) {
            purchase.setPurchaseDate(
                    LocalDateTime.parse(purchaseDate.replace(" ", "T"))
            );
        }

        purchase.setTotalAmount(
                result.getBigDecimal("total_amount")
        );

        purchase.setStatus(
                PurchaseStatus.valueOf(result.getString("status"))
        );

        String receivedDate = result.getString("received_date");

        if (receivedDate != null && !receivedDate.isEmpty()) {
            purchase.setReceivedDate(
                    LocalDateTime.parse(receivedDate.replace(" ", "T"))
            );
        }

        purchase.setUserId(result.getInt("user_id"));

        return purchase;
    }
}
