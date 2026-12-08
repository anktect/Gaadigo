package com.gaadigo.model;

/**
 * WHAT: The class of a vehicle. A Comfort or Luxury vehicle costs more per day than a
 *       Standard one of the same type. STANDARD keeps the normal rate (Rs.1500 / 400 / 3000).
 * OOP: Enum with private final fields and a constructor, like MembershipTier.
 *      Every Vehicle HAS-A Segment, so the enum and the class are linked.
 */
public enum Segment {
    STANDARD("Standard", 100),
    COMFORT("Comfort", 130),
    PREMIUM("Premium", 180),
    LUXURY("Luxury", 280);

    private final String label;
    private final int ratePercent;

    Segment(String label, int ratePercent) {
        this.label = label;
        this.ratePercent = ratePercent;
    }

    public String getLabel() {
        return label;
    }

    // Percent of the normal daily rate: 130 means 30% more than Standard.
    public int getRatePercent() {
        return ratePercent;
    }

    // Daily rate for this class, e.g. COMFORT.applyTo(1500.0) gives 1950.0.
    public double applyTo(double standardRate) {
        return standardRate * ratePercent / 100.0;
    }
}
