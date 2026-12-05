package com.gaadigo.contracts;

/**
 * WHAT: Any vehicle that has a GPS tracker. Only Truck implements it.
 * OOP: Interface. Truck implements both Insurable and Trackable, which shows
 *      multiple inheritance through interfaces (a class can extend only one class).
 */
public interface Trackable {

    // Returns the current location as text (a fake, fixed location in this project).
    String getGpsLocation();
}
