package com.gaadigo.exceptions;

/**
 * WHAT: Thrown when someone tries to rent a vehicle that is already rented.
 * OOP: Custom CHECKED exception (extends Exception), so the compiler forces callers
 *      to handle it with try/catch or declare it with "throws".
 */
public class VehicleNotAvailableException extends Exception {

    // Exception is Serializable; this version number removes the javac -Xlint "serial" warning.
    private static final long serialVersionUID = 1L;

    public VehicleNotAvailableException(String message) {
        super(message);
    }
}
