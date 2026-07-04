package com.dms.exception;

/**
 * Thrown when trying to create a user with a username that already exists.
 */
public class DuplicateUserException extends DMSException {
    public DuplicateUserException(String message) {
        super(message);
    }
}
