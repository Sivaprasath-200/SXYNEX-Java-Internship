package com.swynex.dbapp.util;

import com.swynex.dbapp.exception.ValidationException;
import com.swynex.dbapp.model.OrderStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;

/**
 * Centralized input validation helpers executed before database operations.
 */
public final class InputValidator {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[+0-9()\\-\\s]{7,20}$");

    private static final BigDecimal MAX_UNIT_PRICE = new BigDecimal("999999999.99");

    private InputValidator() {
    }

    /**
     * Validates that a required text field is non-null, non-blank, and within {@code maxLength}.
     */
    public static String requireNonBlank(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " cannot be empty.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(
                    fieldName + " exceeds maximum length of " + maxLength + " characters.");
        }
        return trimmed;
    }

    /**
     * Validates optional text (returns {@code null} if blank) and enforces {@code maxLength}.
     */
    public static String optionalText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(
                    fieldName + " exceeds maximum length of " + maxLength + " characters.");
        }
        return trimmed;
    }

    /**
     * Validates and normalizes an email address.
     */
    public static String validateEmail(String rawEmail) {
        String email = requireNonBlank(rawEmail, "Email", 160).toLowerCase();
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ValidationException("Invalid email format: '" + email + "'.");
        }
        return email;
    }

    /**
     * Validates a phone number (7-20 characters, digits and common phone symbols).
     */
    public static String validatePhone(String rawPhone) {
        String phone = requireNonBlank(rawPhone, "Phone number", 20);
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            throw new ValidationException(
                    "Invalid phone number '" + phone + "'. Use 7-20 characters (digits, +, -, spaces, parentheses).");
        }
        return phone;
    }

    /**
     * Parses a positive integer (> 0) from user input.
     */
    public static int parsePositiveInt(String raw, String fieldName) {
        String trimmed = requireNonBlank(raw, fieldName, 20);
        int parsed;
        try {
            parsed = Integer.parseInt(trimmed);
        } catch (NumberFormatException ex) {
            throw new ValidationException(fieldName + " must be a valid whole number.", ex);
        }
        if (parsed <= 0) {
            throw new ValidationException(fieldName + " must be greater than zero.");
        }
        return parsed;
    }

    /**
     * Ensures an already-parsed integer is strictly positive (> 0).
     */
    public static int requirePositiveInt(int value, String fieldName) {
        if (value <= 0) {
            throw new ValidationException(fieldName + " must be greater than zero.");
        }
        return value;
    }

    /**
     * Parses a positive monetary amount from user input and scales to 2 decimal places.
     */
    public static BigDecimal parsePositiveAmount(String raw, String fieldName) {
        String trimmed = requireNonBlank(raw, fieldName, 25);
        BigDecimal amount;
        try {
            amount = new BigDecimal(trimmed);
        } catch (NumberFormatException ex) {
            throw new ValidationException(fieldName + " must be a valid decimal number.", ex);
        }
        return requirePositiveAmount(amount, fieldName);
    }

    /**
     * Validates an existing {@link BigDecimal} amount is > 0, within bounds, and scales to 2 decimals.
     */
    public static BigDecimal requirePositiveAmount(BigDecimal amount, String fieldName) {
        if (amount == null) {
            throw new ValidationException(fieldName + " cannot be null.");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException(fieldName + " must be greater than zero.");
        }
        if (amount.compareTo(MAX_UNIT_PRICE) > 0) {
            throw new ValidationException(fieldName + " exceeds the maximum allowed value (" + MAX_UNIT_PRICE + ").");
        }
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Parses and validates an {@link OrderStatus}.
     */
    public static OrderStatus parseOrderStatus(String raw) {
        return OrderStatus.fromString(raw);
    }
}
