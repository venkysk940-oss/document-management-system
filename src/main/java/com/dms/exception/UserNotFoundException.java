package com.dms.exception;

/**
 * Thrown when a user cannot be found in the database.
 */
public class UserNotFoundException extends DMSException {
    public UserNotFoundException(String message) {
        super(message);
    }
}
