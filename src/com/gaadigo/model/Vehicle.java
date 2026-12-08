package com.gaadigo.model;

/**
 * WHAT: The common parent of Car, Bike and Truck. Holds what every vehicle has
 *       (ID, brand, model, class, base daily rate, availability).
 * OOP: ABSTRACTION - the class is abstract (you cannot create a plain "Vehicle")
 *      and calculateRent() is abstract, so every subclass must give its own formula.
 *      ENCAPSULATION - all fields are private; they are read through getters.
 *      COMPOSITION - every vehicle HAS-A Segment (Standard, Comfort, Premium or Luxury).
 */
public abstract class Vehicle {

    // Late penalty = 50% of the base daily rate for every extra day.
    public static final double LATE_PENALTY_RATE = 0.50;

    private final String id;
    private final String brand;
    private final String model;
    private final Segment segment;
    private final double baseDailyRate;
    private boolean available;
    private boolean inMaintenance;
    private int timesRented;

    /**
     * Called by subclasses through super(...). Validates the data before storing it.
     * standardRate is the type's normal rate (for example Rs.1500 for a car); the segment
     * turns it into this vehicle's own daily rate.
     * OOP: Constructor chaining (Car/Bike/Truck call this) + validation (encapsulation).
     */
    protected Vehicle(String id, String brand, String model, double standardRate, Segment segment) {
        if (brand == null || brand.trim().isEmpty()) {
            throw new IllegalArgumentException("Brand cannot be empty");
        }
        if (model == null || model.trim().isEmpty()) {
            throw new IllegalArgumentException("Model cannot be empty");
        }
        if (standardRate <= 0) {
            throw new IllegalArgumentException("Base daily rate must be greater than 0");
        }
        if (segment == null) {
            throw new IllegalArgumentException("Vehicle class is required");
        }
        this.id = id;
        this.brand = brand.trim();
        this.model = model.trim();
        this.segment = segment;
        this.baseDailyRate = segment.applyTo(standardRate);
        this.available = true;
        this.timesRented = 0;
    }

    /**
     * Rent for the given number of days, before insurance, penalty, discount and GST.
     * OOP: ABSTRACT method - no body here; each subclass OVERRIDES it (runtime polymorphism).
     */
    public abstract double calculateRent(int days);

    /**
     * Returns "CAR", "BIKE" or "TRUCK". Used for search and for menu questions.
     * OOP: Abstract method, overridden in each subclass.
     */
    public abstract String getType();

    /**
     * Short type-specific details, e.g. "7 seats, DIESEL" or "349 cc" (shown in the web UI).
     * OOP: Abstract method - each subclass describes itself, so no instanceof is needed.
     */
    public abstract String getDetails();

    /**
     * Rent for a finished trip. Most vehicles ignore the km driven, so the default
     * simply calls calculateRent(days). Truck overrides this to charge per km.
     * OOP: Runtime polymorphism - the caller does not need to know the vehicle type.
     */
    public double calculateRentForTrip(int days, int km) {
        return calculateRent(days);
    }

    /**
     * true for electric vehicles. Most vehicles are not, so the default is false;
     * Car overrides it. OOP: a normal method that a subclass may OVERRIDE.
     */
    public boolean isElectric() {
        return false;
    }

    /**
     * Where the vehicle is. Most vehicles wait in the yard; Truck overrides this with
     * its GPS location (from the Trackable interface).
     */
    public String getLocation() {
        return "GaadiGo yard, Mumbai";
    }

    // Late penalty for ONE extra day: 50% of the base daily rate.
    public double getLatePenaltyPerDay() {
        return baseDailyRate * LATE_PENALTY_RATE;
    }

    public String getId() {
        return id;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public String getName() {
        return brand + " " + model;
    }

    public Segment getSegment() {
        return segment;
    }

    public double getBaseDailyRate() {
        return baseDailyRate;
    }

    public boolean isAvailable() {
        return available;
    }

    // Setter needed: the agency marks a vehicle rented / returned.
    public void setAvailable(boolean available) {
        this.available = available;
    }

    public boolean isInMaintenance() {
        return inMaintenance;
    }

    // Setter needed: the agency sends a vehicle to maintenance and back.
    public void setInMaintenance(boolean inMaintenance) {
        this.inMaintenance = inMaintenance;
    }

    // true only if the vehicle is not rented AND not in maintenance.
    public boolean isReadyToRent() {
        return available && !inMaintenance;
    }

    // "Available", "Rented" or "Maintenance".
    public String getStatus() {
        if (!available) {
            return "Rented";
        } else if (inMaintenance) {
            return "Maintenance";
        } else {
            return "Available";
        }
    }

    public int getTimesRented() {
        return timesRented;
    }

    // Called once each time the vehicle is rented (used for "most rented vehicle").
    public void incrementTimesRented() {
        timesRented++;
    }

    /**
     * One-line description shared by all vehicles. Subclasses add their own details.
     * OOP: Overrides Object.toString().
     */
    @Override
    public String toString() {
        return String.format("%-9s | %-28s | Rs.%7.2f/day | %-11s",
                id, getName(), baseDailyRate, getStatus());
    }
}
