package com.pharmacy.repository;

import com.pharmacy.database.DatabaseConnection;
import com.pharmacy.model.Category;

import java.sql.*;
import java.util.*;

public class CategoryRepository {
    public Category save(Category x) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement("INSERT INTO categories(category_name,description) VALUES(?,?)", Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, x.getCategoryName().trim());
            p.setString(2, x.getDescription());
            p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) {
                if (r.next()) x.setCategoryId(r.getInt(1));
            }
        }
        return x;
    }

    public boolean update(Category x) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement("UPDATE categories SET category_name=?,description=? WHERE category_id=?")) {
            p.setString(1, x.getCategoryName().trim());
            p.setString(2, x.getDescription());
            p.setInt(3, x.getCategoryId());
            return p.executeUpdate() == 1;
        }
    }

    public List<Category> findAll() throws SQLException {
        List<Category> a = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement("SELECT category_id,category_name,description FROM categories ORDER BY category_name"); ResultSet r = p.executeQuery()) {
            while (r.next()) a.add(new Category(r.getInt(1), r.getString(2), r.getString(3)));
        }
        return a;
    }

    public Optional<Category> findById(int id) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement("SELECT category_id,category_name,description FROM categories WHERE category_id=?")) {
            p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? Optional.of(new Category(r.getInt(1), r.getString(2), r.getString(3))) : Optional.empty();
            }
        }
    }
}
