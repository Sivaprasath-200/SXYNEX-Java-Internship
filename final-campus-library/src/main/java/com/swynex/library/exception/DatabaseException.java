package com.swynex.library.exception;

/**
 * Thrown when a relational database connection, query, or transaction error occurs.
 */
public class DatabaseException extends LibraryException {

    private static final long serialVersionUID = 1L;

    private final String sqlState;

    public DatabaseException(String message) {
        super(message);
        this.sqlState = null;
    }

    public DatabaseException(String message, String sqlState, Throwable cause) {
        super(message, cause);
        this.sqlState = sqlState;
    }

    public String getSqlState() {
        return sqlState;
    }
}
