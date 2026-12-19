package com.pharmacy.repository;

import com.pharmacy.database.DatabaseConnection;
import com.pharmacy.enums.SaleStatus;
import com.pharmacy.model.Receipt;
import com.pharmacy.model.Sale;
import com.pharmacy.model.SaleItem;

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

public class SaleRepository {

    public int insertSale(Connection connection, Sale sale)
            throws SQLException {

        String sql = "INSERT INTO sales " + "(sale_date, total_amount, status, user_id) " + "VALUES (?, ?, ?, ?)";

        try (PreparedStatement statement =
                     connection.prepareStatement(
                             sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, sale.getSaleDate().toString());
            statement.setBigDecimal(2, sale.getTotalAmount());
            statement.setString(3, sale.getStatus().name());
            statement.setInt(4, sale.getUserId());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT last_insert_rowid()")) {
            if (result.next()) {
                return result.getInt(1);
            }
        }
        throw new SQLException("Could not retrieve the sale ID.");
    }

    public void insertSaleItems(
            Connection connection,
            int saleId,
            List<SaleItem> items) throws SQLException {

        String sql = "INSERT INTO sale_items " + "(sale_id, medicine_id, quantity, unit_price, subtotal) " + "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (SaleItem item : items) {

                statement.setInt(1, saleId);
                statement.setInt(2, item.getMedicineId());
                statement.setInt(3, item.getQuantity());
                statement.setBigDecimal(4, item.getUnitPrice());
                statement.setBigDecimal(5, item.getSubtotal());

                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    public List<Sale> findAll() throws SQLException {

        String sql = "SELECT sale_id, sale_date, total_amount, " + "status, user_id FROM sales ORDER BY sale_id DESC";

        List<Sale> sales = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                sales.add(mapSale(result));
            }
        }

        return sales;
    }

    public Optional<Sale> findById(
            Connection connection, int saleId) throws SQLException {
        String sql = "SELECT sale_id, sale_date, total_amount, " + "status, user_id FROM sales WHERE sale_id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, saleId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return Optional.of(mapSale(result));
                }
            }
        }
        return Optional.empty();
    }

    public List<SaleItem> findItemsBySaleId(
            Connection connection, int saleId) throws SQLException {

        String sql = "SELECT sale_item_id, sale_id, medicine_id, " + "quantity, unit_price, subtotal " + "FROM sale_items WHERE sale_id = ?";

        List<SaleItem> items = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, saleId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    SaleItem item = new SaleItem(
                            result.getInt("sale_item_id"),
                            result.getInt("sale_id"),
                            result.getInt("medicine_id"),
                            result.getInt("quantity"),
                            result.getBigDecimal("unit_price"),
                            result.getBigDecimal("subtotal")
                    );
                    items.add(item);
                }
            }
        }
        return items;
    }

    public void updateStatus(
            Connection connection,
            int saleId,
            SaleStatus status) throws SQLException {

        String sql = "UPDATE sales SET status = ? WHERE sale_id = ?";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, status.name());
            statement.setInt(2, saleId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Sale was not found.");
            }
        }
    }

    public boolean hasSuccessfulPayment(
            Connection connection,
            int saleId,
            BigDecimal saleTotal) throws SQLException {

        String sql = "SELECT COALESCE(SUM(amount), 0) " + "FROM payments " + "WHERE sale_id = ? " + "AND payment_status = 'SUCCESSFUL'";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, saleId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getBigDecimal(1).compareTo(saleTotal) >= 0;
            }
        }
    }

    public Receipt insertReceipt(
            Connection connection,
            int saleId,
            BigDecimal total) throws SQLException {

        String receiptNumber = "RCPT-" + saleId;
        LocalDateTime issueDate = LocalDateTime.now();

        String sql = "INSERT INTO receipts " + "(sale_id, receipt_number, issue_date, total_amount) " + "VALUES (?, ?, ?, ?)";

        try (PreparedStatement statement =
                     connection.prepareStatement(
                             sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, saleId);
            statement.setString(2, receiptNumber);
            statement.setString(3, issueDate.toString());
            statement.setBigDecimal(4, total);

            statement.executeUpdate();

            int receiptId = 0;

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    receiptId = keys.getInt(1);
                }
            }

            return new Receipt(receiptId, saleId, receiptNumber, issueDate, total);
        }
    }

    public Optional<Receipt> findReceiptBySaleId(
            int saleId) throws SQLException {

        String sql = "SELECT receipt_id, sale_id, receipt_number, " + "issue_date, total_amount " + "FROM receipts WHERE sale_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, saleId);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    Receipt receipt = new Receipt(
                            result.getInt("receipt_id"),
                            result.getInt("sale_id"),
                            result.getString("receipt_number"),
                            LocalDateTime.parse(
                                    result.getString("issue_date")
                                            .replace(" ", "T")),
                            result.getBigDecimal("total_amount")
                    );
                    return Optional.of(receipt);
                }
            }
        }
        return Optional.empty();
    }

    private Sale mapSale(ResultSet result) throws SQLException {

        String dateText = result.getString("sale_date");

        LocalDateTime date = LocalDateTime.parse(
                dateText.replace(" ", "T"));
        return new Sale(result.getInt("sale_id"), date, result.getBigDecimal("total_amount"), SaleStatus.valueOf(result.getString("status")), result.getInt("user_id"));
    }
}
