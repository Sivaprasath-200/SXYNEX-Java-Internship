package com.swynex.dbapp.exception;

/**
 * Thrown when user-supplied input fails domain or format validation
 * before reaching the database layer.
 */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
