package com.gaadigo.model;

/**
 * WHAT: A registered customer with a loyalty tier (REGULAR, SILVER or GOLD).
 * OOP: ENCAPSULATION - private fields, validation in the constructor, and the tier
 *      can only change through recordCompletedRental() (no public setter).
 *      CONSTRUCTOR OVERLOADING - two constructors with different parameters.
 */
public class Customer {

    public static final int SILVER_MIN_RENTALS = 3;
    public static final int GOLD_MIN_RENTALS = 6;
    public static final int PHONE_DIGITS = 10;

    // Shared by ALL Customer objects: gives CUST-501, CUST-502, ...
    private static int nextIdNumber = 501;

    private final String id;
    private final String name;
    private final String phone;
    private int completedRentals;
    private MembershipTier tier;

    // New customer with no rental history.
    public Customer(String name, String phone) {
        this(name, phone, 0);
    }

    /**
     * Customer who already has some completed rentals (used for demo data).
     * OOP: Overloaded constructor; this(...) above chains to this one.
     */
    public Customer(String name, String phone, int previousRentals) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty");
        }
        if (!isValidPhone(phone)) {
            throw new IllegalArgumentException("Phone must be exactly " + PHONE_DIGITS + " digits");
        }
        if (previousRentals < 0) {
            throw new IllegalArgumentException("Previous rentals cannot be negative");
        }
        this.id = "CUST-" + nextIdNumber;
        nextIdNumber++;
        this.name = name.trim();
        this.phone = phone.trim();
        this.completedRentals = previousRentals;
        this.tier = tierFor(previousRentals);
    }

    // true if the phone number is exactly 10 digits (checked with a simple loop).
    private static boolean isValidPhone(String phone) {
        if (phone == null) {
            return false;
        }
        String trimmed = phone.trim();
        if (trimmed.length() != PHONE_DIGITS) {
            return false;
        }
        for (int i = 0; i < trimmed.length(); i++) {
            if (!Character.isDigit(trimmed.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    // Which tier a customer gets for a number of completed rentals.
    private static MembershipTier tierFor(int rentals) {
        if (rentals >= GOLD_MIN_RENTALS) {
            return MembershipTier.GOLD;
        } else if (rentals >= SILVER_MIN_RENTALS) {
            return MembershipTier.SILVER;
        } else {
            return MembershipTier.REGULAR;
        }
    }

    /**
     * Called after every completed return. Adds one rental and updates the tier.
     * Returns true if the tier went up (so the caller can print "Tier upgraded!").
     */
    public boolean recordCompletedRental() {
        MembershipTier oldTier = tier;
        completedRentals++;
        tier = tierFor(completedRentals);
        return tier != oldTier;
    }

    // How many more completed rentals are needed for the next tier (0 if already GOLD).
    public int getRentalsToNextTier() {
        if (tier == MembershipTier.GOLD) {
            return 0;
        } else if (tier == MembershipTier.SILVER) {
            return GOLD_MIN_RENTALS - completedRentals;
        } else {
            return SILVER_MIN_RENTALS - completedRentals;
        }
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public int getCompletedRentals() {
        return completedRentals;
    }

    public MembershipTier getTier() {
        return tier;
    }

    @Override
    public String toString() {
        return String.format("%-9s | %-18s | %s | %-7s (%d%% off) | %d completed rentals",
                id, name, phone, tier, tier.getDiscountPercent(), completedRentals);
    }
}
