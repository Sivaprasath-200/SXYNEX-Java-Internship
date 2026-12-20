package com.swynex.library.exception;

/**
 * Base exception for all domain, validation, and persistence errors in the library system.
 */
public class LibraryException extends Exception {

    private static final long serialVersionUID = 1L;

    public LibraryException(String message) {
        super(message);
    }

    public LibraryException(String message, Throwable cause) {
        super(message, cause);
    }
}
