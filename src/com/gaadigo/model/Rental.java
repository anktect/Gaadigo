package com.gaadigo.model;

import com.gaadigo.contracts.Insurable;

/**
 * WHAT: One booking of one vehicle by one customer. When the vehicle comes back,
 *       closeRental() works out the bill:
 *       rent (+ helmet) + late penalty + insurance = subtotal
 *       - membership discount, then + 18% GST = total.
 * OOP: COMPOSITION - a Rental HAS-A Customer and HAS-A Vehicle.
 *      ENCAPSULATION - bill amounts are private and only set inside closeRental().
 */
public class Rental {

    public static final double GST_RATE = 0.18;
    public static final double PERCENT = 100.0;

    // Shared counter for invoice numbers: INV-1001, INV-1002, ...
    private static int nextInvoiceNumber = 1001;

    private final Customer customer;   // HAS-A Customer
    private final Vehicle vehicle;     // HAS-A Vehicle
    private final int daysBooked;
    private final boolean insuranceOpted;
    private final boolean helmetOpted;

    private boolean returned;
    private int daysUsed;
    private int kmDriven;
    private int invoiceNumber;

    private double rentAmount;
    private double helmetCharge;
    private double latePenalty;
    private double insuranceAmount;
    private double subtotal;
    private MembershipTier billedTier;
    private int discountPercent;
    private double discountAmount;
    private double amountAfterDiscount;
    private double gstAmount;
    private double totalAmount;

    /**
     * Creates an active (not yet returned) rental.
     * OOP: Validation in the constructor - days must be > 0, objects must not be null.
     */
    public Rental(Customer customer, Vehicle vehicle, int daysBooked,
                  boolean insuranceOpted, boolean helmetOpted) {
        if (customer == null || vehicle == null) {
            throw new IllegalArgumentException("Customer and vehicle are required");
        }
        if (daysBooked <= 0) {
            throw new IllegalArgumentException("Days booked must be greater than 0");
        }
        if (helmetOpted && !Bike.TYPE.equals(vehicle.getType())) {
            throw new IllegalArgumentException("A helmet can only be added to a bike");
        }
        this.customer = customer;
        this.vehicle = vehicle;
        this.daysBooked = daysBooked;
        this.insuranceOpted = insuranceOpted;
        this.helmetOpted = helmetOpted;
        this.returned = false;
    }

    /**
     * Finishes the rental: calculates the bill, then gives it the next invoice number.
     */
    public void closeRental(int daysUsed, int kmDriven) {
        if (returned) {
            throw new IllegalStateException("This rental is already closed");
        }
        calculateBill(daysUsed, kmDriven);
        invoiceNumber = nextInvoiceNumber;
        nextInvoiceNumber++;
        returned = true;
    }

    /**
     * Calculates every part of the bill for the given days and km, WITHOUT closing the rental.
     * closeRental() uses it, and so does the price calculator (a "what will it cost?" preview).
     * OOP: vehicle.calculateRentForTrip() is a polymorphic call - Java runs the
     *      Car, Bike or Truck version depending on the real object.
     */
    public void calculateBill(int daysUsed, int kmDriven) {
        if (daysUsed <= 0) {
            throw new IllegalArgumentException("Days used must be greater than 0");
        }
        if (kmDriven < 0) {
            throw new IllegalArgumentException("Km cannot be negative");
        }
        this.daysUsed = daysUsed;
        this.kmDriven = kmDriven;

        // 1. Rent for the actual days used (polymorphic call).
        rentAmount = roundToPaise(vehicle.calculateRentForTrip(daysUsed, kmDriven));

        // 2. Helmet (bikes only) - charged for days used, never discounted.
        helmetCharge = 0;
        if (helmetOpted) {
            helmetCharge = Bike.HELMET_PER_DAY * daysUsed;
        }

        // 3. Late penalty: 50% of the base daily rate for each extra day.
        latePenalty = 0;
        int extraDays = daysUsed - daysBooked;
        if (extraDays > 0) {
            latePenalty = roundToPaise(extraDays * vehicle.getLatePenaltyPerDay());
        }

        // 4. Insurance for the actual days used. Only some vehicles can be insured.
        insuranceAmount = calculateInsurance(daysUsed);

        // 5. Subtotal, membership discount, GST and total.
        subtotal = rentAmount + helmetCharge + latePenalty + insuranceAmount;
        billedTier = customer.getTier();
        discountPercent = billedTier.getDiscountPercent();
        discountAmount = roundToPaise(subtotal * discountPercent / PERCENT);
        amountAfterDiscount = subtotal - discountAmount;
        gstAmount = roundToPaise(amountAfterDiscount * GST_RATE);
        totalAmount = roundToPaise(amountAfterDiscount + gstAmount);
    }

    /**
     * Insurance charge for the given days, or 0 if the vehicle is not insurable.
     * OOP: instanceof is used ONCE here, on purpose: Insurable is not part of Vehicle,
     *      so we must check whether this particular vehicle signed the Insurable contract
     *      before we can cast it and ask for its insurance price.
     */
    private double calculateInsurance(int days) {
        if (vehicle instanceof Insurable) {
            Insurable insurable = (Insurable) vehicle;
            if (insurable.isInsuranceMandatory() || insuranceOpted) {
                return insurable.getInsurancePerDay() * days;
            }
        }
        return 0;
    }

    // Rounds to 2 decimal places (paise) so amounts like 491.40000000001 become 491.40.
    private static double roundToPaise(double amount) {
        return Math.round(amount * PERCENT) / PERCENT;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public int getDaysBooked() {
        return daysBooked;
    }

    public boolean isInsuranceOpted() {
        return insuranceOpted;
    }

    public boolean isHelmetOpted() {
        return helmetOpted;
    }

    public boolean isReturned() {
        return returned;
    }

    public int getDaysUsed() {
        return daysUsed;
    }

    public int getKmDriven() {
        return kmDriven;
    }

    public int getInvoiceNumber() {
        return invoiceNumber;
    }

    public String getInvoiceId() {
        return "INV-" + invoiceNumber;
    }

    public double getRentAmount() {
        return rentAmount;
    }

    public double getHelmetCharge() {
        return helmetCharge;
    }

    public double getLatePenalty() {
        return latePenalty;
    }

    public double getInsuranceAmount() {
        return insuranceAmount;
    }

    public double getSubtotal() {
        return subtotal;
    }

    // The tier the customer had when this bill was made (before any upgrade).
    public MembershipTier getBilledTier() {
        return billedTier;
    }

    public int getDiscountPercent() {
        return discountPercent;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public double getAmountAfterDiscount() {
        return amountAfterDiscount;
    }

    public double getGstAmount() {
        return gstAmount;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    @Override
    public String toString() {
        if (returned) {
            return String.format("%-8s | %-9s %-28s | booked %d, used %d day(s) | Rs.%.2f",
                    getInvoiceId(), vehicle.getId(), vehicle.getName(),
                    daysBooked, daysUsed, totalAmount);
        }
        return String.format("%-8s | %-9s %-28s | booked %d day(s)      | not returned yet",
                "ACTIVE", vehicle.getId(), vehicle.getName(), daysBooked);
    }
}
