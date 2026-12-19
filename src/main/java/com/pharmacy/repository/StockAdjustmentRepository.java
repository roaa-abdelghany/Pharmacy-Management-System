package com.pharmacy.repository;

import com.pharmacy.database.DatabaseConnection;
import com.pharmacy.model.StockAdjustment;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class StockAdjustmentRepository {
    public StockAdjustment save(Connection c, StockAdjustment a) throws SQLException {
        String sql = "INSERT INTO stock_adjustments(medicine_id,quantity_change,reason,user_id) VALUES(?,?,?,?)";
        try (PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            p.setInt(1, a.getMedicineId());
            p.setInt(2, a.getQuantityChange());
            p.setString(3, a.getReason());
            p.setInt(4, a.getUserId());
            p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) {
                if (r.next()) a.setAdjustmentId(r.getInt(1));
            }
        }
        a.setAdjustmentDate(LocalDateTime.now());
        return a;
    }

    public StockAdjustment save(StockAdjustment a) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            return save(c, a);
        }
    }

    public List<StockAdjustment> findByMedicineId(int id) throws SQLException {
        List<StockAdjustment> a = new ArrayList<>();
        String sql = "SELECT adjustment_id,medicine_id,adjustment_date,quantity_change,reason,user_id FROM stock_adjustments WHERE medicine_id=? ORDER BY adjustment_date DESC,adjustment_id DESC";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) {
                while (r.next())
                    a.add(new StockAdjustment(r.getInt(1), r.getInt(2), LocalDateTime.parse(r.getString(3).replace(' ', 'T')), r.getInt(4), r.getString(5), r.getInt(6)));
            }
        }
        return a;
    }
}
