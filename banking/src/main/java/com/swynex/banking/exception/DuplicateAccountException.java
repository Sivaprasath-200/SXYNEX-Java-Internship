package com.swynex.banking.exception;

/**
 * Thrown when attempting to register with an email already associated with an active customer.
 */
public class DuplicateAccountException extends Exception {
    private static final long serialVersionUID = 1L;

    public DuplicateAccountException(String message) {
        super(message);
    }
}
