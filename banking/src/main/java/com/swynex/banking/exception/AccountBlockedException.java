package com.swynex.banking.exception;

/**
 * Thrown when an operation is attempted on a blocked or closed account.
 */
public class AccountBlockedException extends Exception {
    private static final long serialVersionUID = 1L;

    public AccountBlockedException(String message) {
        super(message);
    }
}
