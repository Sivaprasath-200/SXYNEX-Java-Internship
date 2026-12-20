package com.swynex.banking.exception;

/**
 * Thrown when an account does not have enough available funds (respecting
 * minimum balance or overdraft limits) to complete a withdrawal or transfer.
 */
public class InsufficientBalanceException extends Exception {
    private static final long serialVersionUID = 1L;

    public InsufficientBalanceException(String message) {
        super(message);
    }
}
