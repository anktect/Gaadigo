package com.gaadigo.model;

/**
 * WHAT: A bike. Rs.400/day for Standard class (more for Comfort/Premium/Luxury), 15% off the base rent for rentals of 7 days or more.
 *       A helmet (Rs.50/day) can be added; it is billed in Rental and is not discounted.
 * OOP: INHERITANCE (extends Vehicle). Bike implements NO interface: it has no insurance
 *      and no GPS, so it does not promise those methods.
 */
public class Bike extends Vehicle {

    public static final String TYPE = "BIKE";
    public static final double BASE_RATE_PER_DAY = 400.0;
    public static final double HELMET_PER_DAY = 50.0;
    public static final int LONG_RENTAL_DAYS = 7;
    public static final double LONG_RENTAL_DISCOUNT_RATE = 0.15;

    // Shared by ALL Bike objects: gives BIKE-201, BIKE-202, ...
    private static int nextIdNumber = 201;

    private final int engineCc;

    // A Standard-class bike. OOP: this(...) calls the constructor below (overloading).
    public Bike(String brand, String model, int engineCc) {
        this(brand, model, engineCc, Segment.STANDARD);
    }

    // OOP: super(...) constructor chaining + validation.
    public Bike(String brand, String model, int engineCc, Segment segment) {
        super(generateId(), brand, model, BASE_RATE_PER_DAY, segment);
        if (engineCc <= 0) {
            throw new IllegalArgumentException("Engine cc must be greater than 0");
        }
        this.engineCc = engineCc;
    }

    // OOP: static method using the static counter.
    private static String generateId() {
        String id = "BIKE-" + nextIdNumber;
        nextIdNumber++;
        return id;
    }

    /**
     * Bike rent = daily rate (Rs.400 for Standard) x days, minus 15% if days is 7 or more.
     * OOP: OVERRIDING Vehicle.calculateRent (runtime polymorphism).
     */
    @Override
    public double calculateRent(int days) {
        if (days <= 0) {
            throw new IllegalArgumentException("Days must be greater than 0");
        }
        double rent = getBaseDailyRate() * days;
        if (days >= LONG_RENTAL_DAYS) {
            rent = rent - (rent * LONG_RENTAL_DISCOUNT_RATE);
        }
        return rent;
    }

    @Override
    public String getType() {
        return TYPE;
    }

    // OOP: overrides the abstract getDetails() from Vehicle.
    @Override
    public String getDetails() {
        return engineCc + " cc";
    }

    public int getEngineCc() {
        return engineCc;
    }

    @Override
    public String toString() {
        return super.toString() + " | " + engineCc + " cc";
    }
}
