package com.gaadigo;

import com.gaadigo.access.Account;
import com.gaadigo.access.Permission;
import com.gaadigo.access.Role;
import com.gaadigo.contracts.Trackable;
import com.gaadigo.exceptions.AccessDeniedException;
import com.gaadigo.exceptions.InvalidInputException;
import com.gaadigo.exceptions.VehicleNotAvailableException;
import com.gaadigo.model.Bike;
import com.gaadigo.model.Car;
import com.gaadigo.model.Customer;
import com.gaadigo.model.FuelType;
import com.gaadigo.model.MembershipTier;
import com.gaadigo.model.Rental;
import com.gaadigo.model.Segment;
import com.gaadigo.model.Truck;
import com.gaadigo.model.Vehicle;
import com.gaadigo.service.RentalAgency;

import java.util.ArrayList;
import java.util.List;

/**
 * WHAT: A plain-Java test program (no JUnit). It checks worked examples A-D and a few
 *       other rules with "assert". Run with: java -ea -cp out com.gaadigo.SelfCheck
 * OOP: Uses the real classes exactly as Main does, so it tests the same code.
 */
public class SelfCheck {

    // Two amounts are "equal" if they differ by less than half a paisa.
    private static final double TOLERANCE = 0.005;

    private static int checksPassed = 0;

    public static void main(String[] args) {
        // "assert" only runs with -ea. This trick sets the flag only when asserts are on.
        boolean assertsOn = false;
        assert assertsOn = true;
        if (!assertsOn) {
            System.out.println("Asserts are OFF. Run with: java -ea -cp out com.gaadigo.SelfCheck");
            System.exit(1);
        }

        exampleA();
        exampleB();
        exampleC();
        exampleD();
        overloadingAndPolymorphism();
        silverDiscountAndTierUpgrade();
        exceptionsAndValidation();
        maintenanceAndPreview();
        vehicleClasses();
        rolesAndPermissions();

        System.out.println();
        System.out.println("ALL CHECKS PASSED (" + checksPassed + " checks)");
    }

    // Compares two amounts; stops the program with a clear message if they differ.
    private static void check(String what, double actual, double expected) {
        assert Math.abs(actual - expected) < TOLERANCE
                : what + ": expected " + expected + " but got " + actual;
        checksPassed++;
    }

    // Compares two true/false values.
    private static void checkTrue(String what, boolean condition) {
        assert condition : what;
        checksPassed++;
    }

    // A. Petrol 5-seater car, booked 3, used 3, insurance yes, REGULAR.
    private static void exampleA() {
        Customer customer = new Customer("Test A", "9000000001");
        Car car = new Car("Maruti", "Swift", 5, FuelType.PETROL);
        Rental rental = new Rental(customer, car, 3, true, false);
        rental.closeRental(3, 0);
        check("A rent", rental.getRentAmount(), 4500.00);
        check("A late penalty", rental.getLatePenalty(), 0.00);
        check("A insurance", rental.getInsuranceAmount(), 750.00);
        check("A subtotal", rental.getSubtotal(), 5250.00);
        check("A discount", rental.getDiscountAmount(), 0.00);
        check("A GST", rental.getGstAmount(), 945.00);
        check("A total", rental.getTotalAmount(), 6195.00);
        System.out.println("PASS  Example A: total Rs.6195.00");
    }

    // B. Bike, booked 7, used 7, helmet yes, REGULAR.
    private static void exampleB() {
        Customer customer = new Customer("Test B", "9000000002");
        Bike bike = new Bike("Honda", "Shine", 125);
        Rental rental = new Rental(customer, bike, 7, false, true);
        rental.closeRental(7, 0);
        check("B rent after 15% off", rental.getRentAmount(), 2380.00);
        check("B helmet", rental.getHelmetCharge(), 350.00);
        check("B insurance", rental.getInsuranceAmount(), 0.00);
        check("B subtotal", rental.getSubtotal(), 2730.00);
        check("B GST", rental.getGstAmount(), 491.40);
        check("B total", rental.getTotalAmount(), 3221.40);
        System.out.println("PASS  Example B: total Rs.3221.40");
    }

    // C. 12-tonne truck, booked 2, used 2, 150 km, REGULAR.
    private static void exampleC() {
        Customer customer = new Customer("Test C", "9000000003");
        Truck truck = new Truck("Tata", "Signa 1923", 12.0);
        Rental rental = new Rental(customer, truck, 2, false, false);
        rental.closeRental(2, 150);
        check("C rent (6000 + 2000 + 1800)", rental.getRentAmount(), 9800.00);
        check("C insurance (mandatory)", rental.getInsuranceAmount(), 1000.00);
        check("C subtotal", rental.getSubtotal(), 10800.00);
        check("C GST", rental.getGstAmount(), 1944.00);
        check("C total", rental.getTotalAmount(), 12744.00);
        System.out.println("PASS  Example C: total Rs.12744.00");
    }

    // D. Car as in A, but used 4 days (1 day late).
    private static void exampleD() {
        Customer customer = new Customer("Test D", "9000000004");
        Car car = new Car("Maruti", "Swift", 5, FuelType.PETROL);
        Rental rental = new Rental(customer, car, 3, true, false);
        rental.closeRental(4, 0);
        check("D rent for 4 days", rental.getRentAmount(), 6000.00);
        check("D late penalty", rental.getLatePenalty(), 750.00);
        check("D insurance for 4 days", rental.getInsuranceAmount(), 1000.00);
        check("D subtotal", rental.getSubtotal(), 7750.00);
        check("D GST", rental.getGstAmount(), 1395.00);
        check("D total", rental.getTotalAmount(), 9145.00);
        System.out.println("PASS  Example D: total Rs.9145.00");
    }

    // Overloading (Truck), overriding (each type) and other pricing rules.
    private static void overloadingAndPolymorphism() {
        Truck heavy = new Truck("Ashok Leyland", "Ecomet 1615", 12.0);
        Truck light = new Truck("Tata", "Ace Gold", 0.75);
        check("Truck calculateRent(days)", heavy.calculateRent(2), 8000.00);
        check("Truck calculateRent(days, km)", heavy.calculateRent(2, 150), 9800.00);
        check("Light truck, no heavy-load extra", light.calculateRent(1), 3000.00);

        Car ev = new Car("Tata", "Nexon EV", 5, FuelType.EV);
        Car sevenSeater = new Car("Mahindra", "XUV700", 7, FuelType.DIESEL);
        check("EV 5% green discount", ev.calculateRent(2), 2850.00);
        check("7-seater extra", sevenSeater.calculateRent(2), 3600.00);
        check("Late penalty uses base rate only", sevenSeater.getLatePenaltyPerDay(), 750.00);

        Bike bike = new Bike("Honda", "Activa 6G", 110);
        check("Bike 6 days, no long-rental discount", bike.calculateRent(6), 2400.00);

        // Runtime polymorphism: one List<Vehicle>, each object uses its own formula.
        List<Vehicle> fleet = new ArrayList<>();
        fleet.add(sevenSeater);
        fleet.add(bike);
        fleet.add(heavy);
        double total = 0;
        for (int i = 0; i < fleet.size(); i++) {
            total = total + fleet.get(i).calculateRent(1);
        }
        check("Polymorphic total for 1 day (1800 + 400 + 4000)", total, 6200.00);

        Trackable tracker = heavy;
        checkTrue("Truck has a GPS location", tracker.getGpsLocation().length() > 0);
        System.out.println("PASS  Overloading, overriding and pricing rules");
    }

    // A SILVER customer gets 5% off; the 3rd completed rental upgrades REGULAR to SILVER.
    private static void silverDiscountAndTierUpgrade() {
        Customer silver = new Customer("Test Silver", "9000000005", 3);
        checkTrue("3 rentals = SILVER", silver.getTier() == MembershipTier.SILVER);
        Car car = new Car("Maruti", "Swift", 5, FuelType.PETROL);
        Rental rental = new Rental(silver, car, 3, true, false);
        rental.closeRental(3, 0);
        check("SILVER discount 5% of 5250", rental.getDiscountAmount(), 262.50);
        check("SILVER GST on 4987.50", rental.getGstAmount(), 897.75);
        check("SILVER total", rental.getTotalAmount(), 5885.25);

        Customer almost = new Customer("Test Upgrade", "9000000006", 2);
        checkTrue("2 rentals = REGULAR", almost.getTier() == MembershipTier.REGULAR);
        checkTrue("3rd rental upgrades", almost.recordCompletedRental());
        checkTrue("now SILVER", almost.getTier() == MembershipTier.SILVER);
        checkTrue("4th rental: no change", !almost.recordCompletedRental());
        almost.recordCompletedRental();
        checkTrue("6th rental upgrades to GOLD", almost.recordCompletedRental());
        checkTrue("now GOLD", almost.getTier() == MembershipTier.GOLD);
        System.out.println("PASS  Membership discount and tier upgrades");
    }

    // Renting a rented vehicle must throw our custom exception; bad values must be rejected.
    private static void exceptionsAndValidation() {
        RentalAgency agency = new RentalAgency("Test agency");
        Car car = new Car("Maruti", "Swift", 5, FuelType.PETROL);
        agency.addVehicle(car);
        Customer customer = agency.registerCustomer("Test Exception", "9000000007");

        boolean thrown = false;
        try {
            agency.rentVehicle(customer.getId(), car.getId(), 2, false, false);
            agency.rentVehicle(customer.getId(), car.getId(), 2, false, false);
        } catch (VehicleNotAvailableException e) {
            thrown = true;
        } catch (InvalidInputException e) {
            thrown = false;
        }
        checkTrue("Second rent throws VehicleNotAvailableException", thrown);

        boolean rejected = false;
        try {
            new Rental(customer, car, 0, false, false);
        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        checkTrue("Rental with 0 days is rejected", rejected);

        rejected = false;
        try {
            new Customer("Bad Phone", "12345");
        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        checkTrue("Phone with 5 digits is rejected", rejected);
        System.out.println("PASS  Custom exception and constructor validation");
    }

    // Web app features: maintenance blocks renting, and the price preview changes nothing.
    private static void maintenanceAndPreview() {
        RentalAgency agency = new RentalAgency("Test agency");
        Car car = new Car("Maruti", "Swift", 5, FuelType.PETROL);
        Bike bike = new Bike("Honda", "Activa", 110);
        agency.addVehicle(car);
        agency.addVehicle(bike);
        Customer customer = agency.registerCustomer("Test Preview", "9000000008");

        try {
            // Preview of example A: same numbers, but nothing is rented and no invoice number is used.
            Rental preview = agency.previewBill(customer.getId(), car.getId(), 3, 3, 0, true, false);
            check("Preview of example A total", preview.getTotalAmount(), 6195.00);
            checkTrue("Preview is not stored", agency.getAllRentals().isEmpty());
            checkTrue("Preview leaves the car available", car.isReadyToRent());
            checkTrue("Preview uses no invoice number", !preview.isReturned());

            agency.setMaintenance(car.getId(), true);
            checkTrue("Car in maintenance is not ready to rent", !car.isReadyToRent());
            checkTrue("Car in maintenance is left out of the available list",
                    agency.getAvailableVehicles().size() == 1);
        } catch (InvalidInputException e) {
            checkTrue("Unexpected error: " + e.getMessage(), false);
        }

        boolean thrown = false;
        try {
            agency.rentVehicle(customer.getId(), car.getId(), 2, false, false);
        } catch (VehicleNotAvailableException e) {
            thrown = true;
        } catch (InvalidInputException e) {
            thrown = false;
        }
        checkTrue("Renting a car in maintenance throws VehicleNotAvailableException", thrown);

        boolean rejected = false;
        try {
            agency.rentVehicle(customer.getId(), bike.getId(), 2, false, false);
            agency.setMaintenance(bike.getId(), true);
        } catch (InvalidInputException e) {
            rejected = true;
        } catch (VehicleNotAvailableException e) {
            rejected = false;
        }
        checkTrue("A rented bike cannot go to maintenance", rejected);
        System.out.println("PASS  Maintenance mode and price preview");
    }

    // Vehicle classes change the daily rate; Standard keeps the brief's numbers.
    private static void vehicleClasses() {
        Car standard = new Car("Maruti", "Swift", 5, FuelType.PETROL);
        Car comfort = new Car("Hyundai", "Creta", 5, FuelType.DIESEL, Segment.COMFORT);
        Car luxury7 = new Car("Toyota", "Fortuner", 7, FuelType.DIESEL, Segment.LUXURY);
        Bike premiumBike = new Bike("KTM", "390 Duke", 399, Segment.PREMIUM);
        Truck comfortHeavy = new Truck("Tata", "Signa", 12.5, Segment.COMFORT);

        checkTrue("Old constructor gives a Standard car", standard.getSegment() == Segment.STANDARD);
        check("Standard car keeps Rs.1500 a day", standard.calculateRent(1), 1500.00);
        check("Comfort car is 130% (1950 a day)", comfort.calculateRent(1), 1950.00);
        check("Luxury 7-seater: 4200 + 300 extra", luxury7.calculateRent(1), 4500.00);
        check("Premium bike 7 days: 720 x 7 less 15%", premiumBike.calculateRent(7), 4284.00);
        check("Comfort heavy truck: 3900 + 1000 a day", comfortHeavy.calculateRent(1), 4900.00);
        check("Late penalty uses the class rate", comfort.getLatePenaltyPerDay(), 975.00);
        checkTrue("Only an EV car says it is electric",
                new Car("Tata", "Nexon EV", 5, FuelType.EV).isElectric() && !standard.isElectric());
        System.out.println("PASS  Vehicle classes (Standard, Comfort, Premium, Luxury)");
    }

    // RBAC: what USER and ADMIN may do, and that users only see their own rentals.
    private static void rolesAndPermissions() {
        checkTrue("User can rent", Role.USER.can(Permission.RENT_VEHICLE));
        checkTrue("User cannot manage the fleet", !Role.USER.can(Permission.MANAGE_FLEET));
        checkTrue("User cannot return vehicles", !Role.USER.can(Permission.RETURN_VEHICLE));
        checkTrue("Admin has every permission", Role.ADMIN.can(Permission.MANAGE_FLEET)
                && Role.ADMIN.can(Permission.VIEW_REPORTS) && Role.ADMIN.can(Permission.RENT_VEHICLE));
        checkTrue("Unknown role text falls back to USER", Role.fromText("superuser") == Role.USER);
        checkTrue("Missing role falls back to USER", Role.fromText(null) == Role.USER);
        checkTrue("Role text ignores case", Role.fromText(" admin ") == Role.ADMIN);

        boolean denied = false;
        try {
            Role.USER.check(Permission.VIEW_CUSTOMERS);
        } catch (AccessDeniedException e) {
            denied = true;
        }
        checkTrue("User asking for the customer list gets AccessDeniedException", denied);

        Customer owner = new Customer("Owner", "9000000009");
        Customer other = new Customer("Other", "9000000010");
        Rental rental = new Rental(owner, new Bike("Honda", "Shine", 124), 2, false, false);
        checkTrue("User sees their own rental", new Account(Role.USER, owner).canSee(rental));
        checkTrue("User cannot see someone else's rental", !new Account(Role.USER, other).canSee(rental));
        checkTrue("Admin sees every rental", new Account(Role.ADMIN, null).canSee(rental));

        boolean ownId = false;
        try {
            ownId = new Account(Role.USER, owner).customerIdFor(other.getId()).equals(owner.getId());
        } catch (InvalidInputException e) {
            ownId = false;
        }
        checkTrue("A user always books as themselves", ownId);
        System.out.println("PASS  Roles and permissions (RBAC)");
    }
}
