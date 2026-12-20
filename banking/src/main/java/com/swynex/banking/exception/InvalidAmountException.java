package com.swynex.banking.exception;

/**
 * Thrown when a transaction amount is zero, negative, non-numeric, or violates
 * transaction limits.
 */
public class InvalidAmountException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidAmountException(String message) {
        super(message);
    }
}
