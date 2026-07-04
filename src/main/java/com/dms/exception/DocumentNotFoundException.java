package com.dms.exception;

/**
 * Thrown when a document cannot be found.
 */
public class DocumentNotFoundException extends DMSException {
    public DocumentNotFoundException(String message) {
        super(message);
    }
}
