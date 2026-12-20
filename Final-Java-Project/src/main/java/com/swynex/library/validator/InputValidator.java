package com.swynex.library.validator;

import com.swynex.library.exception.ValidationException;

import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * Performs pre-database syntactic and range validation on all user inputs.
 */
public final class InputValidator {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern TEN_DIGIT_PHONE_PATTERN = Pattern.compile("^\\d{10}$");

    private InputValidator() {
    }

    public static String validateRequiredText(String value, String fieldName, int maxLength)
            throws ValidationException {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " cannot be blank.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(fieldName + " must not exceed " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static String validateEmail(String email) throws ValidationException {
        String trimmed = validateRequiredText(email, "Email", 160);
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Invalid email format: '" + trimmed + "'.");
        }
        return trimmed.toLowerCase();
    }

    public static String normalizeAndValidatePhone(String rawPhone) throws ValidationException {
        if (rawPhone == null || rawPhone.isBlank()) {
            throw new ValidationException("Phone number cannot be blank.");
        }
        String normalized = rawPhone.replaceAll("[\\s()-]", "");
        if (!TEN_DIGIT_PHONE_PATTERN.matcher(normalized).matches()) {
            throw new ValidationException("Phone number must contain exactly 10 digits.");
        }
        return normalized;
    }

    public static String normalizeAndValidateIsbn(String rawIsbn) throws ValidationException {
        if (rawIsbn == null || rawIsbn.isBlank()) {
            throw new ValidationException("ISBN cannot be blank.");
        }
        String normalized = rawIsbn.replaceAll("[\\s-]", "").toUpperCase();
        if (isValidIsbn10(normalized) || isValidIsbn13(normalized)) {
            return normalized;
        }
        throw new ValidationException(
                "Invalid ISBN '" + rawIsbn + "'. Provide a valid 10-digit or 13-digit ISBN with valid check digit.");
    }

    public static int validatePositiveInt(int value, String fieldName) throws ValidationException {
        if (value <= 0) {
            throw new ValidationException(fieldName + " must be greater than 0.");
        }
        return value;
    }

    public static int validateNonNegativeInt(int value, String fieldName) throws ValidationException {
        if (value < 0) {
            throw new ValidationException(fieldName + " cannot be negative.");
        }
        return value;
    }

    public static Long validatePositiveId(Long id, String fieldName) throws ValidationException {
        if (id == null || id <= 0) {
            throw new ValidationException(fieldName + " must be a positive ID.");
        }
        return id;
    }

    public static void validateCopyCounts(int totalCopies, int availableCopies) throws ValidationException {
        validatePositiveInt(totalCopies, "Total copies");
        validateNonNegativeInt(availableCopies, "Available copies");
        if (availableCopies > totalCopies) {
            throw new ValidationException(
                    "Available copies (" + availableCopies + ") cannot exceed total copies (" + totalCopies + ").");
        }
    }

    public static <E extends Enum<E>> E parseEnum(Class<E> enumType, String rawValue, String fieldName)
            throws ValidationException {
        if (rawValue == null || rawValue.isBlank()) {
            throw new ValidationException(
                    fieldName + " is required. Allowed values: " + Arrays.toString(enumType.getEnumConstants()));
        }
        String normalized = rawValue.trim().toUpperCase();
        for (E constant : enumType.getEnumConstants()) {
            if (constant.name().equals(normalized)) {
                return constant;
            }
        }
        throw new ValidationException(
                "Invalid " + fieldName + " '" + rawValue + "'. Allowed values: "
                        + Arrays.toString(enumType.getEnumConstants()));
    }

    static boolean isValidIsbn10(String isbn) {
        if (!isbn.matches("^\\d{9}[\\dX]$")) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            char ch = isbn.charAt(i);
            int digit = (ch == 'X') ? 10 : (ch - '0');
            sum += digit * (10 - i);
        }
        return sum % 11 == 0;
    }

    static boolean isValidIsbn13(String isbn) {
        if (!isbn.matches("^\\d{13}$")) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int digit = isbn.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        int expectedCheck = (10 - (sum % 10)) % 10;
        int actualCheck = isbn.charAt(12) - '0';
        return expectedCheck == actualCheck;
    }
}
