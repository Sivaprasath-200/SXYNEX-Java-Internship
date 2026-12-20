package com.swynex.dbapp.exception;

import java.sql.SQLException;

/**
 * Wraps JDBC {@link SQLException} instances with clear, user-friendly messages
 * and preserves the SQLState code for diagnostics.
 */
public class DatabaseException extends RuntimeException {

    private final String sqlState;

    public DatabaseException(String message) {
        super(message);
        this.sqlState = null;
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
        this.sqlState = (cause instanceof SQLException sqlEx) ? sqlEx.getSQLState() : null;
    }

    public String getSqlState() {
        return sqlState;
    }

    /**
     * Converts a {@link SQLException} into a descriptive {@link DatabaseException}
     * based on standard PostgreSQL SQLState codes.
     */
    public static DatabaseException fromSqlException(String operation, SQLException ex) {
        String state = ex.getSQLState() == null ? "" : ex.getSQLState();
        String friendly = switch (state) {
            case "08001", "08004", "08006" ->
                    "Could not connect to the PostgreSQL server. Verify the host, port, and that PostgreSQL is running.";
            case "28P01", "28000" ->
                    "Database authentication failed. Check your DB_USER and DB_PASSWORD configuration.";
            case "3D000" ->
                    "Target database does not exist. Create it first and run sql/schema.sql.";
            case "42P01" ->
                    "Required table does not exist. Run sql/schema.sql to initialize the database schema.";
            case "23505" ->
                    "A record with that unique value already exists (duplicate constraint violation).";
            case "23503" ->
                    "Operation blocked by a relational reference (foreign key constraint). Ensure the referenced record exists or remove dependent records first.";
            case "23514" ->
                    "Database rejected the value because it violated a check constraint.";
            case "22001" ->
                    "Input value exceeds the maximum allowed column length.";
            default -> ex.getMessage();
        };
        return new DatabaseException(operation + " failed: " + friendly, ex);
    }
}
