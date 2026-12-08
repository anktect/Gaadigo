package com.gaadigo.model;

import com.gaadigo.contracts.Insurable;

/**
 * WHAT: A car. Rs.1500/day for Standard class (more for higher classes), +Rs.300/day for a 7-seater, 5% green discount for EVs.
 *       Insurance is optional at Rs.250/day.
 * OOP: INHERITANCE (extends Vehicle), INTERFACE (implements Insurable),
 *      STATIC counter for IDs, FINAL constants for prices.
 */
public class Car extends Vehicle implements Insurable {

    public static final String TYPE = "CAR";
    public static final double BASE_RATE_PER_DAY = 1500.0;
    public static final double SEVEN_SEATER_EXTRA_PER_DAY = 300.0;
    public static final int SEVEN_SEATER_SEATS = 7;
    public static final double EV_GREEN_DISCOUNT_RATE = 0.05;
    public static final double INSURANCE_PER_DAY = 250.0;

    // Shared by ALL Car objects: gives CAR-101, CAR-102, ...
    private static int nextIdNumber = 101;

    private final int seats;
    private final FuelType fuelType;

    /**
     * Creates a Standard-class car with an automatic ID.
     * OOP: this(...) - calls the other constructor below (constructor OVERLOADING + chaining).
     */
    public Car(String brand, String model, int seats, FuelType fuelType) {
        this(brand, model, seats, fuelType, Segment.STANDARD);
    }

    /**
     * Creates a car of any class (Standard, Comfort, Premium or Luxury).
     * OOP: super(...) - constructor chaining to Vehicle's constructor.
     */
    public Car(String brand, String model, int seats, FuelType fuelType, Segment segment) {
        super(generateId(), brand, model, BASE_RATE_PER_DAY, segment);
        if (seats < 2 || seats > SEVEN_SEATER_SEATS) {
            throw new IllegalArgumentException("Seats must be between 2 and " + SEVEN_SEATER_SEATS);
        }
        if (fuelType == null) {
            throw new IllegalArgumentException("Fuel type is required");
        }
        this.seats = seats;
        this.fuelType = fuelType;
    }

    // OOP: static method - works on the class-level counter, not on one object.
    private static String generateId() {
        String id = "CAR-" + nextIdNumber;
        nextIdNumber++;
        return id;
    }

    /**
     * Car rent = daily rate (+7-seater extra) x days, then 5% off for an EV.
     * OOP: OVERRIDING the abstract method from Vehicle (runtime polymorphism).
     */
    @Override
    public double calculateRent(int days) {
        if (days <= 0) {
            throw new IllegalArgumentException("Days must be greater than 0");
        }
        double dailyRate = getBaseDailyRate();   // Rs.1500 for a Standard car
        if (seats >= SEVEN_SEATER_SEATS) {
            dailyRate = dailyRate + SEVEN_SEATER_EXTRA_PER_DAY;
        }
        double rent = dailyRate * days;
        if (fuelType == FuelType.EV) {
            rent = rent - (rent * EV_GREEN_DISCOUNT_RATE);
        }
        return rent;
    }

    @Override
    public String getType() {
        return TYPE;
    }

    // OOP: OVERRIDES Vehicle.isElectric() - only a car can be an EV in this project.
    @Override
    public boolean isElectric() {
        return fuelType == FuelType.EV;
    }

    // From Insurable: car insurance costs Rs.250 per day.
    @Override
    public double getInsurancePerDay() {
        return INSURANCE_PER_DAY;
    }

    // From Insurable: for cars the customer may choose (optional).
    @Override
    public boolean isInsuranceMandatory() {
        return false;
    }

    // OOP: overrides the abstract getDetails() from Vehicle.
    @Override
    public String getDetails() {
        return seats + " seats, " + fuelType;
    }

    public int getSeats() {
        return seats;
    }

    public FuelType getFuelType() {
        return fuelType;
    }

    // OOP: overrides toString() and reuses the parent's version with super.toString().
    @Override
    public String toString() {
        return super.toString() + " | " + seats + " seats, " + fuelType;
    }
}
