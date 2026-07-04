package com.dms.exception;

/**
 * Base custom exception for the Document Management System.
 */
public class DMSException extends RuntimeException {
    public DMSException(String message) {
        super(message);
    }

    public DMSException(String message, Throwable cause) {
        super(message, cause);
    }
}
