package com.dms.exception;

/**
 * Thrown when a specific version of a document is not found.
 */
public class VersionNotFoundException extends DMSException {
    public VersionNotFoundException(String message) {
        super(message);
    }
}
