package com.pharmacy.database;

import org.junit.jupiter.api.Test;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import static org.junit.jupiter.api.Assertions.*;

class DatabaseInitializerTest {
    @Test
    void initializesSchemaAndSeedsRoles() throws Exception {
        DatabaseInitializer.initializeDatabase();
        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM roles")) {
            assertTrue(result.next());
            assertEquals(3, result.getInt(1));
        }
    }
}
