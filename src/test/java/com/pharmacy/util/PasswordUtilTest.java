package com.pharmacy.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {
    @Test
    void hashesAndVerifiesPassword() {
        String hash = PasswordUtil.hashPassword("ExamplePassword123!");
        assertNotEquals("ExamplePassword123!", hash);
        assertTrue(PasswordUtil.verifyPassword("ExamplePassword123!", hash));
        assertFalse(PasswordUtil.verifyPassword("wrong-password", hash));
    }
}
