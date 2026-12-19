package com.pharmacy.repository;

import com.pharmacy.database.DatabaseConnection;
import com.pharmacy.enums.PaymentMethod;
import com.pharmacy.enums.PaymentStatus;
import com.pharmacy.model.Payment;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PaymentRepository {
    public int insert(Connection connection, Payment payment) throws SQLException {
        String sql = "INSERT INTO payments(sale_id,amount,payment_date,payment_method,payment_status,transaction_reference) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, payment.getSaleId());
            ps.setBigDecimal(2, payment.getAmount());
            ps.setString(3, payment.getPaymentDate() == null ? LocalDateTime.now().toString() : payment.getPaymentDate().toString());
            ps.setString(4, payment.getPaymentMethod().name());
            ps.setString(5, payment.getPaymentStatus().name());
            ps.setString(6, payment.getTransactionReference());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
            if (rs.next()) return rs.getInt(1);
        }
        throw new SQLException("Could not obtain generated payment ID.");
    }

    public Optional<Payment> findById(int id) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM payments WHERE payment_id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? Optional.of(map(rs)) : Optional.empty(); }
        }
    }

    public List<Payment> findBySaleId(int saleId) throws SQLException {
        return query("SELECT * FROM payments WHERE sale_id=? ORDER BY payment_date DESC", saleId);
    }

    public List<Payment> findAll() throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM payments ORDER BY payment_date DESC"); ResultSet rs = ps.executeQuery()) {
            List<Payment> rows = new ArrayList<>(); while (rs.next()) rows.add(map(rs)); return rows;
        }
    }

    public boolean updateStatus(int paymentId, PaymentStatus status) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement("UPDATE payments SET payment_status=? WHERE payment_id=?")) {
            ps.setString(1, status.name()); ps.setInt(2, paymentId); return ps.executeUpdate() == 1;
        }
    }

    private List<Payment> query(String sql, int value) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, value); try (ResultSet rs = ps.executeQuery()) { List<Payment> rows = new ArrayList<>(); while (rs.next()) rows.add(map(rs)); return rows; }
        }
    }

    private Payment map(ResultSet rs) throws SQLException {
        String date = rs.getString("payment_date");
        LocalDateTime dateTime;
        try { dateTime = LocalDateTime.parse(date.replace(' ', 'T')); } catch (Exception ignored) { dateTime = LocalDateTime.now(); }
        return new Payment(rs.getInt("payment_id"), rs.getInt("sale_id"), rs.getBigDecimal("amount"), dateTime,
                PaymentMethod.valueOf(rs.getString("payment_method")), PaymentStatus.valueOf(rs.getString("payment_status")), rs.getString("transaction_reference"));
    }
}
