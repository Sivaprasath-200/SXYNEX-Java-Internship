package com.swynex.library.exception;

/**
 * Thrown when an operation violates a domain or circulation policy rule
 * (e.g., borrowing a reference book, exceeding loan limits, or zero stock).
 */
public class BusinessRuleException extends LibraryException {

    private static final long serialVersionUID = 1L;

    public BusinessRuleException(String message) {
        super(message);
    }
}
