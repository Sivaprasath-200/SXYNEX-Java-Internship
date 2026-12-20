package com.swynex.banking.exception;

/**
 * Thrown when authentication fails due to invalid credentials or closed account state.
 */
public class AuthenticationException extends Exception {
    private static final long serialVersionUID = 1L;

    public AuthenticationException(String message) {
        super(message);
    }
}
