package com.swynex.library.exception;

/**
 * Thrown when user input fails syntactic or format validation prior to database access.
 */
public class ValidationException extends LibraryException {

    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
