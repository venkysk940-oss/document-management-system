package com.dms.exception;

/**
 * Thrown when concurrent uploads try to commit the same document version number.
 */
public class ConcurrentUploadException extends DMSException {
    public ConcurrentUploadException(String message) {
        super(message);
    }
    
    public ConcurrentUploadException(String message, Throwable cause) {
        super(message, cause);
    }
}
