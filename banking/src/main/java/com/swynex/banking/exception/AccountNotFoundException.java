package com.swynex.banking.exception;

/**
 * Thrown when a requested bank account or customer record cannot be located.
 */
public class AccountNotFoundException extends Exception {
    private static final long serialVersionUID = 1L;

    public AccountNotFoundException(String message) {
        super(message);
    }
}
