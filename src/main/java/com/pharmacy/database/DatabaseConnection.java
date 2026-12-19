package com.pharmacy.database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {
    private static final Path DATABASE_PATH = Path.of("data", "pharmacy.db");
    private static final String JDBC_PREFIX = "jdbc:sqlite:";

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        try {
            Files.createDirectories(DATABASE_PATH.getParent());
        } catch (IOException e) {
            throw new SQLException("Could not create database directory: " + DATABASE_PATH.getParent(), e);
        }
        Connection connection = DriverManager.getConnection(JDBC_PREFIX + DATABASE_PATH.toAbsolutePath());
        try (var statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }

    public static Path getDatabasePath() {
        return DATABASE_PATH.toAbsolutePath();
    }
}
