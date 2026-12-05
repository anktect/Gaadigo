package com.gaadigo.model;

/**
 * WHAT: Loyalty level of a customer. Each tier stores its own discount percent.
 * OOP: Enum with a private final field and a constructor (encapsulation inside an enum).
 */
public enum MembershipTier {
    REGULAR(0),
    SILVER(5),
    GOLD(10);

    private final int discountPercent;

    // Enum constructors are always private: only the three constants above can exist.
    MembershipTier(int discountPercent) {
        this.discountPercent = discountPercent;
    }

    public int getDiscountPercent() {
        return discountPercent;
    }
}
