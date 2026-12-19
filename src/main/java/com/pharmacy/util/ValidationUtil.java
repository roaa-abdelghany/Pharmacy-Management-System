package com.pharmacy.util;

import java.math.BigDecimal;
import java.util.regex.Pattern;

public final class ValidationUtil {
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$", Pattern.CASE_INSENSITIVE);

    private ValidationUtil() {
    }

    public static boolean isNotBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static boolean isValidEmail(String value) {
        return value != null && EMAIL.matcher(value.trim()).matches();
    }

    public static boolean isPositive(int value) {
        return value > 0;
    }

    public static boolean isNonNegative(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) >= 0;
    }

    public static void requireNotBlank(String value, String fieldName) {
        if (!isNotBlank(value)) throw new IllegalArgumentException(fieldName + " is required.");
    }

    public static void requireNonNegative(BigDecimal value, String fieldName) {
        if (!isNonNegative(value)) throw new IllegalArgumentException(fieldName + " must be zero or greater.");
    }
}
