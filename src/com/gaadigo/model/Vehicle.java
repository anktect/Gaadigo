package com.gaadigo.model;

/**
 * WHAT: The common parent of Car, Bike and Truck. Holds what every vehicle has
 *       (ID, brand, model, base daily rate, availability).
 * OOP: ABSTRACTION - the class is abstract (you cannot create a plain "Vehicle")
 *      and calculateRent() is abstract, so every subclass must give its own formula.
 *      ENCAPSULATION - all fields are private; they are read through getters.
 */
public abstract class Vehicle {

    // Late penalty = 50% of the base daily rate for every extra day.
    public static final double LATE_PENALTY_RATE = 0.50;

    private final String id;
    private final String brand;
    private final String model;
    private final double baseDailyRate;
    private boolean available;
    private int timesRented;

    /**
     * Called by subclasses through super(...). Validates the data before storing it.
     * OOP: Constructor chaining (Car/Bike/Truck call this) + validation (encapsulation).
     */
    protected Vehicle(String id, String brand, String model, double baseDailyRate) {
        if (brand == null || brand.trim().isEmpty()) {
            throw new IllegalArgumentException("Brand cannot be empty");
        }
        if (model == null || model.trim().isEmpty()) {
            throw new IllegalArgumentException("Model cannot be empty");
        }
        if (baseDailyRate <= 0) {
            throw new IllegalArgumentException("Base daily rate must be greater than 0");
        }
        this.id = id;
        this.brand = brand.trim();
        this.model = model.trim();
        this.baseDailyRate = baseDailyRate;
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
     * Rent for a finished trip. Most vehicles ignore the km driven, so the default
     * simply calls calculateRent(days). Truck overrides this to charge per km.
     * OOP: Runtime polymorphism - the caller does not need to know the vehicle type.
     */
    public double calculateRentForTrip(int days, int km) {
        return calculateRent(days);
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
        String status;
        if (available) {
            status = "Available";
        } else {
            status = "Rented";
        }
        return String.format("%-9s | %-28s | Rs.%7.2f/day | %-9s",
                id, getName(), baseDailyRate, status);
    }
}
