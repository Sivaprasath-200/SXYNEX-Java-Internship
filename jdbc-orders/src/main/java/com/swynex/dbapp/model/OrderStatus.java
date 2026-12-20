package com.swynex.dbapp.model;

import com.swynex.dbapp.exception.ValidationException;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Allowed lifecycle statuses for an order record.
 */
public enum OrderStatus {
    PENDING,
    CONFIRMED,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    /**
     * Parses a case-insensitive string into an {@link OrderStatus}.
     *
     * @throws ValidationException if the input does not match any allowed status
     */
    public static OrderStatus fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("Order status cannot be empty. Allowed values: " + allowedValues());
        }
        String normalized = raw.trim().toUpperCase();
        for (OrderStatus status : values()) {
            if (status.name().equals(normalized)) {
                return status;
            }
        }
        throw new ValidationException(
                "Invalid order status '" + raw.trim() + "'. Allowed values: " + allowedValues());
    }

    public static String allowedValues() {
        return Arrays.stream(values())
                .map(Enum::name)
                .collect(Collectors.joining(", "));
    }
}
