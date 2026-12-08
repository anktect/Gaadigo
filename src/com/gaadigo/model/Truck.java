package com.gaadigo.model;

import com.gaadigo.contracts.Insurable;
import com.gaadigo.contracts.Trackable;

/**
 * WHAT: A truck. Rs.3000/day for Standard class (more for higher classes) + Rs.12 per km + Rs.1000/day if capacity is over 10 tonnes.
 *       Insurance is mandatory at Rs.500/day. Has a (fake) GPS location.
 * OOP: INHERITANCE (extends Vehicle), MULTIPLE INTERFACES (Insurable AND Trackable),
 *      OVERLOADING (two calculateRent methods with different parameters).
 */
public class Truck extends Vehicle implements Insurable, Trackable {

    public static final String TYPE = "TRUCK";
    public static final double BASE_RATE_PER_DAY = 3000.0;
    public static final double RATE_PER_KM = 12.0;
    public static final double HEAVY_LOAD_EXTRA_PER_DAY = 1000.0;
    public static final double HEAVY_LOAD_LIMIT_TONNES = 10.0;
    public static final double INSURANCE_PER_DAY = 500.0;
    public static final String FAKE_GPS_LOCATION = "19.0760 N, 72.8777 E (Mumbai depot)";

    // Shared by ALL Truck objects: gives TRK-301, TRK-302, ...
    private static int nextIdNumber = 301;

    private final double capacityTonnes;

    // A Standard-class truck. OOP: this(...) calls the constructor below (overloading).
    public Truck(String brand, String model, double capacityTonnes) {
        this(brand, model, capacityTonnes, Segment.STANDARD);
    }

    // OOP: super(...) constructor chaining + validation.
    public Truck(String brand, String model, double capacityTonnes, Segment segment) {
        super(generateId(), brand, model, BASE_RATE_PER_DAY, segment);
        if (capacityTonnes <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than 0 tonnes");
        }
        this.capacityTonnes = capacityTonnes;
    }

    // OOP: static method using the static counter.
    private static String generateId() {
        String id = "TRK-" + nextIdNumber;
        nextIdNumber++;
        return id;
    }

    /**
     * Rent when the km are not known yet (for example, an estimate): 0 km.
     * OOP: OVERRIDING Vehicle.calculateRent(int) and also one half of OVERLOADING.
     */
    @Override
    public double calculateRent(int days) {
        return calculateRent(days, 0);
    }

    /**
     * Full truck rent: (daily rate + heavy-load extra) x days + km x Rs.12.
     * OOP: OVERLOADING - same name as calculateRent(int) but different parameters;
     *      the compiler picks the right one (compile-time polymorphism).
     */
    public double calculateRent(int days, int km) {
        if (days <= 0) {
            throw new IllegalArgumentException("Days must be greater than 0");
        }
        if (km < 0) {
            throw new IllegalArgumentException("Km cannot be negative");
        }
        double dailyRate = getBaseDailyRate();   // Rs.3000 for a Standard truck
        if (capacityTonnes > HEAVY_LOAD_LIMIT_TONNES) {
            dailyRate = dailyRate + HEAVY_LOAD_EXTRA_PER_DAY;
        }
        return (dailyRate * days) + (km * RATE_PER_KM);
    }

    /**
     * Trucks also charge per km, so they replace the parent's default trip rent.
     * OOP: OVERRIDING Vehicle.calculateRentForTrip.
     */
    @Override
    public double calculateRentForTrip(int days, int km) {
        return calculateRent(days, km);
    }

    @Override
    public String getType() {
        return TYPE;
    }

    // From Insurable: truck insurance costs Rs.500 per day.
    @Override
    public double getInsurancePerDay() {
        return INSURANCE_PER_DAY;
    }

    // From Insurable: always charged for trucks.
    @Override
    public boolean isInsuranceMandatory() {
        return true;
    }

    // From Trackable: a fixed, pretend location (no real GPS in this project).
    @Override
    public String getGpsLocation() {
        return FAKE_GPS_LOCATION;
    }

    // OOP: overrides the abstract getDetails() from Vehicle.
    @Override
    public String getDetails() {
        return capacityTonnes + " tonnes";
    }

    // OOP: OVERRIDES Vehicle.getLocation() - a truck reports its GPS position (Trackable).
    @Override
    public String getLocation() {
        return "GPS: " + getGpsLocation();
    }

    public double getCapacityTonnes() {
        return capacityTonnes;
    }

    @Override
    public String toString() {
        return super.toString() + " | " + capacityTonnes + " t | GPS: " + getGpsLocation();
    }
}
