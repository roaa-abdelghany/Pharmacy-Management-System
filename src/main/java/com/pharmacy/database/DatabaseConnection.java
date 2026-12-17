
package com.pharmacy.database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String DB_DIRECTORY = "data";
    private static final String DB_NAME = "pharmacy.db";

    private static final String DB_URL =
            "jdbc:sqlite:" + DB_DIRECTORY + "/" + DB_NAME;

    public static Connection getConnection() throws SQLException {

        try {
            Files.createDirectories(Path.of(DB_DIRECTORY));
        } catch (Exception e) {
            throw new SQLException("Could not create database directory", e);
        }

        Connection connection = DriverManager.getConnection(DB_URL);

        try (var statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }

        return connection;
    }
}
