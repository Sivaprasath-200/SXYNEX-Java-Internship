package com.swynex.library.config;

import com.swynex.library.exception.DatabaseException;

import java.sql.SQLException;

/**
 * Translates low-level JDBC {@link SQLException} instances and PostgreSQL SQLState codes
 * into user-friendly {@link DatabaseException} errors.
 */
public final class SqlExceptionTranslator {

    private SqlExceptionTranslator() {
    }

    public static DatabaseException translate(String operation, SQLException ex) {
        String state = ex.getSQLState();
        String message = translateState(operation, state, ex.getMessage());
        return new DatabaseException(message, state, ex);
    }

    public static String translateState(String operation, String sqlState, String rawMessage) {
        if (sqlState == null || sqlState.isBlank()) {
            return "[DATABASE ERROR] " + operation + " failed: " + safeDetail(rawMessage);
        }

        return switch (sqlState) {
            case "23505" -> "[DATABASE ERROR] " + operation
                    + " failed: Duplicate value violates a unique constraint (email or ISBN already exists).";
            case "23503" -> "[DATABASE ERROR] " + operation
                    + " failed: Referenced record is linked by existing borrow history and cannot be removed.";
            case "23514" -> "[DATABASE ERROR] " + operation
                    + " failed: Record violates a database check constraint (e.g., invalid copy count or date range).";
            case "23502" -> "[DATABASE ERROR] " + operation
                    + " failed: Required column value cannot be null.";
            case "28P01", "28000" -> "[DATABASE ERROR] " + operation
                    + " failed: Database authentication rejected. Verify DB_USER and DB_PASSWORD.";
            case "3D000" -> "[DATABASE ERROR] " + operation
                    + " failed: Target database does not exist. Create it and run sql/schema.sql.";
            case "42P01" -> "[DATABASE ERROR] " + operation
                    + " failed: Required table not found. Execute sql/schema.sql first.";
            default -> {
                if (sqlState.startsWith("08")) {
                    yield "[DATABASE ERROR] " + operation
                            + " failed: Unable to connect to PostgreSQL. Verify DB_URL and that the server is running.";
                }
                if (sqlState.startsWith("22")) {
                    yield "[DATABASE ERROR] " + operation
                            + " failed: Invalid input format or value out of range (" + safeDetail(rawMessage) + ").";
                }
                yield "[DATABASE ERROR] " + operation + " failed (SQLState " + sqlState + "): " + safeDetail(rawMessage);
            }
        };
    }

    private static String safeDetail(String rawMessage) {
        if (rawMessage == null || rawMessage.isBlank()) {
            return "No additional details";
        }
        return rawMessage.replaceAll("\\s+", " ").trim();
    }
}
