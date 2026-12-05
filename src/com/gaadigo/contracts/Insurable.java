package com.gaadigo.contracts;

/**
 * WHAT: Any vehicle that can be insured. Car and Truck implement it; Bike does not.
 * OOP: Interface = a contract. A class that implements it promises to provide these methods.
 */
public interface Insurable {

    // Insurance price for one day, in rupees.
    double getInsurancePerDay();

    // true = insurance is always charged, false = the customer may choose.
    boolean isInsuranceMandatory();
}
