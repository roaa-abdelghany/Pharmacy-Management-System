package com.pharmacy.repository;

import com.pharmacy.database.DatabaseConnection;
import com.pharmacy.model.Medicine;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class MedicineRepository {
    private static final String SELECT = "SELECT medicine_id,name,barcode,description,price,quantity,expiry_date,minimum_stock_level,category_id,is_active FROM medicines";

    public Medicine save(Medicine m) throws SQLException {
        String sql = "INSERT INTO medicines(name,barcode,description,price,quantity,expiry_date,minimum_stock_level,category_id,is_active) VALUES(?,?,?,?,?,?,?,?,?)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(p, m, false);
            p.executeUpdate();
            try (ResultSet k = p.getGeneratedKeys()) {
                if (k.next()) m.setMedicineId(k.getInt(1));
            }
        }
        return m;
    }

    public boolean update(Medicine m) throws SQLException {
        String sql = "UPDATE medicines SET name=?,barcode=?,description=?,price=?,expiry_date=?,minimum_stock_level=?,category_id=?,is_active=? WHERE medicine_id=?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, m.getName().trim());
            p.setString(2, m.getBarcode().trim());
            p.setString(3, m.getDescription());
            p.setBigDecimal(4, m.getPrice());
            p.setString(5, m.getExpiryDate().toString());
            p.setInt(6, m.getMinimumStockLevel());
            p.setInt(7, m.getCategoryId());
            p.setInt(8, m.isActive() ? 1 : 0);
            p.setInt(9, m.getMedicineId());
            return p.executeUpdate() == 1;
        }
    }

    private void bind(PreparedStatement p, Medicine m, boolean ignored) throws SQLException {
        p.setString(1, m.getName().trim());
        p.setString(2, m.getBarcode().trim());
        p.setString(3, m.getDescription());
        p.setBigDecimal(4, m.getPrice());
        p.setInt(5, m.getQuantity());
        p.setString(6, m.getExpiryDate().toString());
        p.setInt(7, m.getMinimumStockLevel());
        p.setInt(8, m.getCategoryId());
        p.setInt(9, m.isActive() ? 1 : 0);
    }

    public Optional<Medicine> findById(int id) throws SQLException {
        return one(SELECT + " WHERE medicine_id=?", id);
    }

    public Optional<Medicine> findByBarcode(String barcode) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(SELECT + " WHERE barcode=?")) {
            p.setString(1, barcode);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? Optional.of(map(r)) : Optional.empty();
            }
        }
    }

    public List<Medicine> findAll() throws SQLException {
        return many(SELECT + " ORDER BY name COLLATE NOCASE");
    }

    public List<Medicine> search(String term) throws SQLException {
        String q = "%" + (term == null ? "" : term.trim()) + "%";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(SELECT + " WHERE name LIKE ? OR barcode LIKE ? ORDER BY name COLLATE NOCASE")) {
            p.setString(1, q);
            p.setString(2, q);
            try (ResultSet r = p.executeQuery()) {
                List<Medicine> out = new ArrayList<>();
                while (r.next()) out.add(map(r));
                return out;
            }
        }
    }

    public List<Medicine> findLowStock() throws SQLException {
        return many(SELECT + " WHERE is_active=1 AND quantity<=minimum_stock_level ORDER BY quantity");
    }

    public List<Medicine> findExpired(LocalDate today) throws SQLException {
        return dateQuery("expiry_date < ?", today);
    }

    public List<Medicine> findExpiringWithin(LocalDate today, int days) throws SQLException {
        String sql = SELECT + " WHERE is_active=1 AND expiry_date>=? AND expiry_date<=? ORDER BY expiry_date";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, today.toString());
            p.setString(2, today.plusDays(days).toString());
            try (ResultSet r = p.executeQuery()) {
                List<Medicine> a = new ArrayList<>();
                while (r.next()) a.add(map(r));
                return a;
            }
        }
    }

    private List<Medicine> dateQuery(String where, LocalDate d) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(SELECT + " WHERE is_active=1 AND " + where)) {
            p.setString(1, d.toString());
            try (ResultSet r = p.executeQuery()) {
                List<Medicine> a = new ArrayList<>();
                while (r.next()) a.add(map(r));
                return a;
            }
        }
    }

    private Optional<Medicine> one(String sql, int id) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? Optional.of(map(r)) : Optional.empty();
            }
        }
    }

    private List<Medicine> many(String sql) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql); ResultSet r = p.executeQuery()) {
            List<Medicine> a = new ArrayList<>();
            while (r.next()) a.add(map(r));
            return a;
        }
    }

    private Medicine map(ResultSet r) throws SQLException {
        return new Medicine(r.getInt("medicine_id"), r.getString("name"), r.getString("barcode"), r.getString("description"), r.getBigDecimal("price"), r.getInt("quantity"), LocalDate.parse(r.getString("expiry_date")), r.getInt("minimum_stock_level"), r.getInt("category_id"), r.getInt("is_active") == 1);
    }
}
