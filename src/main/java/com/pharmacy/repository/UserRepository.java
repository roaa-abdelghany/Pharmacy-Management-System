package com.pharmacy.repository;

import com.pharmacy.database.DatabaseConnection;
import com.pharmacy.model.Role;
import com.pharmacy.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserRepository {


    public int countUsers() {
        String sql = "SELECT COUNT(*) FROM users";
        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            return result.next() ? result.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not check whether users exist.", e);
        }
    }

    public Optional<User> findByLogin(String login) {
        String sql = """
                SELECT user_id, name, username, email, password_hash, role_id, is_active
                FROM users
                WHERE lower(username) = lower(?) OR lower(email) = lower(?)
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, login);
            statement.setString(2, login);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return Optional.of(mapUser(result));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not find the user.", e);
        }

        return Optional.empty();
    }

    public Optional<User> findById(int userId) {
        String sql = """
                SELECT user_id, name, username, email, password_hash, role_id, is_active
                FROM users
                WHERE user_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return Optional.of(mapUser(result));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not find the selected user.", e);
        }

        return Optional.empty();
    }

    public List<User> findAll() {
        String sql = """
                SELECT user_id, name, username, email, password_hash, role_id, is_active
                FROM users
                ORDER BY name COLLATE NOCASE
                """;

        List<User> users = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                users.add(mapUser(result));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load users.", e);
        }

        return users;
    }

    public List<Role> findAllRoles() {
        String sql = "SELECT role_id, role_name, description FROM roles ORDER BY role_id";
        List<Role> roles = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                roles.add(new Role(
                        result.getInt("role_id"),
                        result.getString("role_name"),
                        result.getString("description")
                ));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load roles.", e);
        }

        return roles;
    }

    public Optional<String> findRoleName(int roleId) {
        String sql = "SELECT role_name FROM roles WHERE role_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, roleId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return Optional.ofNullable(result.getString("role_name"));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not find the user's role.", e);
        }

        return Optional.empty();
    }

    public boolean roleExists(int roleId) {
        String sql = "SELECT 1 FROM roles WHERE role_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, roleId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not validate the selected role.", e);
        }
    }

    public boolean usernameExists(String username, int excludedUserId) {
        String sql = "SELECT 1 FROM users WHERE lower(username) = lower(?) AND user_id <> ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);
            statement.setInt(2, excludedUserId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not validate the username.", e);
        }
    }

    public boolean emailExists(String email, int excludedUserId) {
        String sql = "SELECT 1 FROM users WHERE lower(email) = lower(?) AND user_id <> ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);
            statement.setInt(2, excludedUserId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not validate the email.", e);
        }
    }

    public boolean hasPermission(int roleId, String permissionName) {
        String sql = """
                SELECT 1
                FROM role_permissions rp
                JOIN permissions p ON p.permission_id = rp.permission_id
                WHERE rp.role_id = ? AND p.permission_name = ?
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, roleId);
            statement.setString(2, permissionName);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not check user permissions.", e);
        }
    }

    public void insert(User user) {
        String sql = """
                INSERT INTO users(name, username, email, password_hash, role_id, is_active)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, user.getName());
            statement.setString(2, user.getUsername());
            statement.setString(3, user.getEmail());
            statement.setString(4, user.getPasswordHash());
            statement.setInt(5, user.getRoleId());
            statement.setInt(6, user.isActive() ? 1 : 0);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    user.setUserId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not create the user.", e);
        }
    }

    public void update(User user) {
        String sql;
        if (user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
            sql = """
                    UPDATE users
                    SET name = ?, username = ?, email = ?, role_id = ?
                    WHERE user_id = ?
                    """;
        } else {
            sql = """
                    UPDATE users
                    SET name = ?, username = ?, email = ?, role_id = ?, password_hash = ?
                    WHERE user_id = ?
                    """;
        }

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, user.getName());
            statement.setString(2, user.getUsername());
            statement.setString(3, user.getEmail());
            statement.setInt(4, user.getRoleId());

            if (user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
                statement.setInt(5, user.getUserId());
            } else {
                statement.setString(5, user.getPasswordHash());
                statement.setInt(6, user.getUserId());
            }

            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("The selected user no longer exists.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not update the user.", e);
        }
    }

    public void deactivate(int userId) {
        String sql = "UPDATE users SET is_active = 0 WHERE user_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("The selected user no longer exists.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not deactivate the user.", e);
        }
    }

    public void activate(int userId) {
        String sql = "UPDATE users SET is_active = 1 WHERE user_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            if (statement.executeUpdate() == 0)
                throw new IllegalArgumentException("The selected user no longer exists.");
        } catch (SQLException e) {
            throw new IllegalStateException("Could not activate the user.", e);
        }
    }

    private User mapUser(ResultSet result) throws SQLException {
        return new User(
                result.getInt("user_id"),
                result.getString("name"),
                result.getString("username"),
                result.getString("email"),
                result.getString("password_hash"),
                result.getInt("role_id"),
                result.getInt("is_active") == 1
        );
    }
}
