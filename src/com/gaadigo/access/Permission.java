package com.gaadigo.access;

/**
 * WHAT: Every action the app can be asked to do. A Role is allowed some of them.
 * OOP: Enum with a private final field (the description shown on the Access page).
 */
public enum Permission {
    BROWSE_VEHICLES("Browse vehicles and prices"),
    GET_QUOTE("See the price of a trip before booking"),
    RENT_VEHICLE("Reserve a vehicle"),
    VIEW_OWN_RENTALS("See your own trips and invoices"),
    REGISTER_CUSTOMER("Sign up a new customer"),
    RETURN_VEHICLE("Return a vehicle and bill the customer"),
    MANAGE_FLEET("Add vehicles and send them to maintenance"),
    VIEW_ALL_RENTALS("See every customer's rentals and invoices"),
    VIEW_CUSTOMERS("See the customer list"),
    VIEW_REPORTS("See revenue and fleet reports");

    private final String description;

    Permission(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
