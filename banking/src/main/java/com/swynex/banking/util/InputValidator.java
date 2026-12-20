package com.swynex.banking.util;

import com.swynex.banking.exception.InvalidAmountException;
import com.swynex.banking.exception.ValidationException;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Centralized input and business rule validation helpers.
 */
public final class InputValidator {
    private static final Pattern NAME_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z .'-]{1,59}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern MOBILE_PATTERN = Pattern.compile("^[0-9]{10}$");
    private static final Pattern ACCOUNT_NUMBER_PATTERN = Pattern.compile("^[0-9]{8}$");
    private static final double MAX_TRANSACTION_AMOUNT = 10_000_000.00;

    private InputValidator() {
    }

    public static String validateName(String name) throws ValidationException {
        String trimmed = normalize(name);
        if (trimmed.isEmpty() || !NAME_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException(
                    "Full name must be 2 to 60 characters and contain only letters, spaces, dots, hyphens, or apostrophes.");
        }
        return trimmed;
    }

    public static int validateAge(int age) throws ValidationException {
        if (age < 18 || age > 120) {
            throw new ValidationException("Customer must be at least 18 years old (valid range: 18 - 120).");
        }
        return age;
    }

    public static String validateEmail(String email) throws ValidationException {
        String normalized = normalize(email).toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || normalized.length() > 100 || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new ValidationException("Please enter a valid email address (e.g., name@example.com).");
        }
        return normalized;
    }

    public static String validateMobileNumber(String mobileNumber) throws ValidationException {
        String trimmed = normalize(mobileNumber);
        if (!MOBILE_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Mobile number must be exactly 10 digits (e.g., 9876543210).");
        }
        return trimmed;
    }

    public static String validateAddress(String address) throws ValidationException {
        String trimmed = normalize(address);
        if (trimmed.length() < 5 || trimmed.length() > 150) {
            throw new ValidationException("Address must be between 5 and 150 characters.");
        }
        return trimmed;
    }

    public static String validatePassword(String password) throws ValidationException {
        if (password == null || password.length() < 6 || password.length() > 64) {
            throw new ValidationException("Password must be between 6 and 64 characters.");
        }
        if (password.contains(" ")) {
            throw new ValidationException("Password must not contain spaces.");
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (char c : password.toCharArray()) {
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        if (!hasLetter || !hasDigit) {
            throw new ValidationException("Password must contain at least one letter and one number.");
        }
        return password;
    }

    public static String validateAccountNumber(String accountNumber) throws ValidationException {
        String trimmed = normalize(accountNumber);
        if (!ACCOUNT_NUMBER_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Account number must be an 8-digit number (e.g., 10000001).");
        }
        return trimmed;
    }

    public static double validatePositiveAmount(double amount) throws InvalidAmountException {
        if (!Double.isFinite(amount) || amount <= 0.0) {
            throw new InvalidAmountException("Amount must be greater than zero.");
        }
        double rounded = roundAmount(amount);
        if (rounded <= 0.0) {
            throw new InvalidAmountException("Amount must be at least Rs. 0.01.");
        }
        if (rounded > MAX_TRANSACTION_AMOUNT) {
            throw new InvalidAmountException(
                    String.format("Amount cannot exceed Rs. %,.2f per transaction.", MAX_TRANSACTION_AMOUNT));
        }
        return rounded;
    }

    public static double roundAmount(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public static String normalize(String input) {
        return input == null ? "" : input.trim().replaceAll("\\s+", " ");
    }
}
