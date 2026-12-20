package com.swynex.banking.exception;

/**
 * Thrown when user-supplied input fails business or format validation rules.
 */
public class ValidationException extends Exception {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
