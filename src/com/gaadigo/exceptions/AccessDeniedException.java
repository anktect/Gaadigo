package com.gaadigo.exceptions;

/**
 * WHAT: Thrown when the current role is not allowed to do something
 *       (for example, a user trying to add a vehicle).
 * OOP: CUSTOM CHECKED EXCEPTION (extends Exception), like our other two exceptions.
 */
public class AccessDeniedException extends Exception {

    private static final long serialVersionUID = 1L;

    public AccessDeniedException(String message) {
        super(message);
    }
}
