package com.dms.exception;

/**
 * Thrown when a user tries to perform an action their role does not permit.
 */
public class UnauthorizedActionException extends DMSException {
    public UnauthorizedActionException(String message) {
        super(message);
    }
}
