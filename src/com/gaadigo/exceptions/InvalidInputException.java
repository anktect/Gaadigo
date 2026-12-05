package com.gaadigo.exceptions;

/**
 * WHAT: Thrown when the user types something invalid (text instead of a number,
 *       a negative number of days, an unknown ID, ...).
 * OOP: Custom checked exception, used so bad input is reported instead of crashing the app.
 */
public class InvalidInputException extends Exception {

    // Exception is Serializable; this version number removes the javac -Xlint "serial" warning.
    private static final long serialVersionUID = 1L;

    public InvalidInputException(String message) {
        super(message);
    }
}
