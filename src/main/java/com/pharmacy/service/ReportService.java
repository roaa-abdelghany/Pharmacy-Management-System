package com.pharmacy.service;

import com.pharmacy.database.DatabaseConnection;
import com.pharmacy.enums.ReportType;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ReportService {
    public DashboardSummary getDashboardSummary() throws SQLException {
        AccessControl.requireAuthenticated();
        try (Connection c = DatabaseConnection.getConnection()) {
            BigDecimal sales = scalarAmount(c, "SELECT COALESCE(SUM(total_amount),0) FROM sales WHERE status='COMPLETED' AND date(sale_date)=date('now','localtime')");
            BigDecimal payments = scalarAmount(c, "SELECT COALESCE(SUM(amount),0) FROM payments WHERE payment_status='SUCCESSFUL' AND date(payment_date)=date('now','localtime')");
            int medicines = scalarInt(c, "SELECT COUNT(*) FROM medicines WHERE is_active=1");
            int lowStock = scalarInt(c, "SELECT COUNT(*) FROM medicines WHERE is_active=1 AND quantity<=minimum_stock_level");
            int expired = scalarInt(c, "SELECT COUNT(*) FROM medicines WHERE is_active=1 AND date(expiry_date)<date('now','localtime')");
            int nearExpiry = scalarInt(c, "SELECT COUNT(*) FROM medicines WHERE is_active=1 AND date(expiry_date)>=date('now','localtime') AND date(expiry_date)<=date('now','localtime','+30 day')");
            return new DashboardSummary(sales, payments, medicines, lowStock, expired, nearExpiry);
        }
    }

    public List<MedicineAlert> getStockAndExpiryAlerts() throws SQLException {
        AccessControl.requireAuthenticated();
        String sql = "SELECT medicine_id,name,quantity,minimum_stock_level,expiry_date, " +
                "CASE WHEN date(expiry_date)<date('now','localtime') THEN 'EXPIRED' " +
                "WHEN date(expiry_date)<=date('now','localtime','+30 day') THEN 'NEAR EXPIRY' " +
                "WHEN quantity<=minimum_stock_level THEN 'LOW STOCK' ELSE 'OK' END AS alert_status " +
                "FROM medicines WHERE is_active=1 AND (quantity<=minimum_stock_level OR date(expiry_date)<=date('now','localtime','+30 day')) " +
                "ORDER BY CASE WHEN date(expiry_date)<date('now','localtime') THEN 0 WHEN quantity<=minimum_stock_level THEN 1 ELSE 2 END, expiry_date";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            List<MedicineAlert> rows = new ArrayList<>();
            while (rs.next())
                rows.add(new MedicineAlert(rs.getInt("medicine_id"), rs.getString("name"), rs.getInt("quantity"), rs.getInt("minimum_stock_level"), LocalDate.parse(rs.getString("expiry_date")), rs.getString("alert_status")));
            return rows;
        }
    }

    public List<SalesReportRow> getSalesReport(LocalDate start, LocalDate end) throws SQLException {
        AccessControl.require("VIEW_REPORTS");
        validateRange(start, end);
        String sql = "SELECT s.sale_id,s.sale_date,s.total_amount,s.status,u.name AS cashier " +
                "FROM sales s JOIN users u ON u.user_id=s.user_id WHERE date(s.sale_date) BETWEEN ? AND ? ORDER BY s.sale_date DESC";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, start.toString());
            ps.setString(2, end.toString());
            try (ResultSet rs = ps.executeQuery()) {
                List<SalesReportRow> rows = new ArrayList<>();
                while (rs.next())
                    rows.add(new SalesReportRow(rs.getInt("sale_id"), rs.getString("sale_date"), rs.getBigDecimal("total_amount"), rs.getString("status"), rs.getString("cashier")));
                return rows;
            }
        }
    }

    public List<InventoryReportRow> getInventoryReport() throws SQLException {
        AccessControl.require("VIEW_REPORTS");
        String sql = "SELECT m.medicine_id,m.name,m.barcode,m.quantity,m.minimum_stock_level,m.expiry_date, " +
                "CASE WHEN date(m.expiry_date)<date('now','localtime') THEN 'EXPIRED' WHEN date(m.expiry_date)<=date('now','localtime','+30 day') THEN 'NEAR EXPIRY' WHEN m.quantity<=m.minimum_stock_level THEN 'LOW STOCK' ELSE 'NORMAL' END AS stock_status " +
                "FROM medicines m WHERE m.is_active=1 ORDER BY m.name";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            List<InventoryReportRow> rows = new ArrayList<>();
            while (rs.next())
                rows.add(new InventoryReportRow(rs.getInt("medicine_id"), rs.getString("name"), rs.getString("barcode"), rs.getInt("quantity"), rs.getInt("minimum_stock_level"), LocalDate.parse(rs.getString("expiry_date")), rs.getString("stock_status")));
            return rows;
        }
    }

    public List<PaymentReportRow> getPaymentReport(LocalDate start, LocalDate end) throws SQLException {
        AccessControl.require("VIEW_REPORTS");
        validateRange(start, end);
        String sql = "SELECT p.payment_id,p.sale_id,p.payment_date,p.amount,p.payment_method,p.payment_status,p.transaction_reference " +
                "FROM payments p WHERE date(p.payment_date) BETWEEN ? AND ? ORDER BY p.payment_date DESC";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, start.toString());
            ps.setString(2, end.toString());
            try (ResultSet rs = ps.executeQuery()) {
                List<PaymentReportRow> rows = new ArrayList<>();
                while (rs.next())
                    rows.add(new PaymentReportRow(rs.getInt("payment_id"), rs.getInt("sale_id"), rs.getString("payment_date"), rs.getBigDecimal("amount"), rs.getString("payment_method"), rs.getString("payment_status"), rs.getString("transaction_reference")));
                return rows;
            }
        }
    }

    public int saveReportHistory(ReportType type, LocalDate start, LocalDate end, int userId) throws SQLException {
        AccessControl.require("VIEW_REPORTS");
        if (type == null || userId <= 0)
            throw new IllegalArgumentException("Report type and logged-in user are required.");
        if (start != null && end != null) validateRange(start, end);
        String sql = "INSERT INTO reports(report_type,generated_date,start_date,end_date,user_id) VALUES(?,?,?,?,?)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, type.name());
            ps.setString(2, LocalDateTime.now().toString());
            if (start == null) ps.setNull(3, Types.VARCHAR);
            else ps.setString(3, start.toString());
            if (end == null) ps.setNull(4, Types.VARCHAR);
            else ps.setString(4, end.toString());
            ps.setInt(5, userId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("Could not save report history.");
    }

    private static void validateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) throw new IllegalArgumentException("Select both start and end dates.");
        if (end.isBefore(start)) throw new IllegalArgumentException("End date cannot be earlier than start date.");
    }

    private static BigDecimal scalarAmount(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
        }
    }

    private static int scalarInt(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public record DashboardSummary(BigDecimal salesToday, BigDecimal paymentsToday, int activeMedicines,
                                   int lowStockCount, int expiredCount, int nearExpiryCount) {
    }

    public record MedicineAlert(int medicineId, String name, int quantity, int minimumStock, LocalDate expiryDate,
                                String status) {
    }

    public record SalesReportRow(int saleId, String saleDate, BigDecimal total, String status, String cashier) {
    }

    public record InventoryReportRow(int medicineId, String name, String barcode, int quantity, int minimumStock,
                                     LocalDate expiryDate, String status) {
    }

    public record PaymentReportRow(int paymentId, int saleId, String paymentDate, BigDecimal amount, String method,
                                   String status, String reference) {
    }
}
