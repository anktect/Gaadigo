package com.gaadigo.service;

import com.gaadigo.exceptions.InvalidInputException;
import com.gaadigo.exceptions.VehicleNotAvailableException;
import com.gaadigo.model.Bike;
import com.gaadigo.model.Car;
import com.gaadigo.model.Customer;
import com.gaadigo.model.FuelType;
import com.gaadigo.model.Segment;
import com.gaadigo.model.Truck;
import com.gaadigo.model.Vehicle;

/**
 * WHAT: Preloads demo data.
 *       load()          - 6 vehicles and 2 customers (used by the console app and the tests).
 *       loadFullFleet() - 100 more vehicles, 8 more customers and some past trips,
 *                         so the website has a real catalogue to browse (web app only).
 * OOP: Utility class - static methods and a private constructor. Creates many OBJECTS
 *      (instances) of Car, Bike, Truck and Customer from the same few classes.
 */
public class DemoData {

    // Private constructor: nobody needs a DemoData object.
    private DemoData() {
    }

    // Adds the demo vehicles (one EV, one 7-seater, one 12-tonne truck) and customers.
    public static void load(RentalAgency agency) {
        agency.addVehicle(new Car("Mahindra", "XUV700", 7, FuelType.DIESEL));
        agency.addVehicle(new Car("Tata", "Nexon EV", 5, FuelType.EV));
        agency.addVehicle(new Bike("Honda", "Activa 6G", 110));
        agency.addVehicle(new Bike("Royal Enfield", "Classic 350", 349));
        agency.addVehicle(new Truck("Tata", "Ace Gold", 0.75));
        agency.addVehicle(new Truck("Ashok Leyland", "Ecomet 1615", 12.0));

        agency.addCustomer(new Customer("Rahul Sharma", "9876543210"));
        agency.addCustomer(new Customer("Priya Nair", "9123456780", 2));
    }

    // Call after load(): 48 cars, 33 bikes, 19 trucks, 8 customers and a few trips.
    public static void loadFullFleet(RentalAgency agency) {
        // ---- Cars: brand, model, seats, fuel, class ----
        Vehicle swift = car(agency, "Maruti Suzuki", "Swift", 5, FuelType.PETROL, Segment.STANDARD);
        car(agency, "Maruti Suzuki", "Dzire", 5, FuelType.PETROL, Segment.STANDARD);
        car(agency, "Maruti Suzuki", "Baleno", 5, FuelType.PETROL, Segment.STANDARD);
        car(agency, "Maruti Suzuki", "Wagon R", 5, FuelType.PETROL, Segment.STANDARD);
        car(agency, "Maruti Suzuki", "Alto K10", 4, FuelType.PETROL, Segment.STANDARD);
        Vehicle ertiga = car(agency, "Maruti Suzuki", "Ertiga", 7, FuelType.PETROL, Segment.STANDARD);
        car(agency, "Hyundai", "Grand i10 Nios", 5, FuelType.PETROL, Segment.STANDARD);
        car(agency, "Tata", "Tiago", 5, FuelType.PETROL, Segment.STANDARD);
        car(agency, "Tata", "Tiago EV", 5, FuelType.EV, Segment.STANDARD);
        car(agency, "Tata", "Punch", 5, FuelType.PETROL, Segment.STANDARD);
        Vehicle punchEv = car(agency, "Tata", "Punch EV", 5, FuelType.EV, Segment.STANDARD);
        car(agency, "Renault", "Triber", 7, FuelType.PETROL, Segment.STANDARD);
        car(agency, "Nissan", "Magnite", 5, FuelType.PETROL, Segment.STANDARD);
        car(agency, "Citroen", "C3", 5, FuelType.PETROL, Segment.STANDARD);
        car(agency, "MG", "Comet EV", 4, FuelType.EV, Segment.STANDARD);

        car(agency, "Hyundai", "i20", 5, FuelType.PETROL, Segment.COMFORT);
        car(agency, "Hyundai", "Venue", 5, FuelType.DIESEL, Segment.COMFORT);
        Vehicle creta = car(agency, "Hyundai", "Creta", 5, FuelType.DIESEL, Segment.COMFORT);
        car(agency, "Hyundai", "Verna", 5, FuelType.PETROL, Segment.COMFORT);
        car(agency, "Kia", "Sonet", 5, FuelType.DIESEL, Segment.COMFORT);
        car(agency, "Kia", "Seltos", 5, FuelType.DIESEL, Segment.COMFORT);
        car(agency, "Kia", "Carens", 7, FuelType.DIESEL, Segment.COMFORT);
        car(agency, "Maruti Suzuki", "Brezza", 5, FuelType.PETROL, Segment.COMFORT);
        car(agency, "Maruti Suzuki", "Grand Vitara", 5, FuelType.PETROL, Segment.COMFORT);
        Vehicle city = car(agency, "Honda", "City", 5, FuelType.PETROL, Segment.COMFORT);
        car(agency, "Honda", "Elevate", 5, FuelType.PETROL, Segment.COMFORT);
        car(agency, "Tata", "Nexon", 5, FuelType.DIESEL, Segment.COMFORT);
        car(agency, "Tata", "Curvv EV", 5, FuelType.EV, Segment.COMFORT);
        car(agency, "Mahindra", "XUV 3XO", 5, FuelType.DIESEL, Segment.COMFORT);
        Vehicle thar = car(agency, "Mahindra", "Thar", 4, FuelType.DIESEL, Segment.COMFORT);
        car(agency, "Skoda", "Kushaq", 5, FuelType.PETROL, Segment.COMFORT);
        car(agency, "Volkswagen", "Taigun", 5, FuelType.PETROL, Segment.COMFORT);
        car(agency, "Toyota", "Urban Cruiser Hyryder", 5, FuelType.PETROL, Segment.COMFORT);
        car(agency, "MG", "Windsor EV", 5, FuelType.EV, Segment.COMFORT);

        Vehicle innova = car(agency, "Toyota", "Innova Crysta", 7, FuelType.DIESEL, Segment.PREMIUM);
        car(agency, "Toyota", "Innova Hycross", 7, FuelType.PETROL, Segment.PREMIUM);
        car(agency, "Mahindra", "Scorpio-N", 7, FuelType.DIESEL, Segment.PREMIUM);
        car(agency, "Tata", "Harrier", 5, FuelType.DIESEL, Segment.PREMIUM);
        car(agency, "Tata", "Safari", 7, FuelType.DIESEL, Segment.PREMIUM);
        car(agency, "Jeep", "Compass", 5, FuelType.DIESEL, Segment.PREMIUM);
        car(agency, "Hyundai", "Alcazar", 7, FuelType.DIESEL, Segment.PREMIUM);
        car(agency, "Mahindra", "XEV 9e", 5, FuelType.EV, Segment.PREMIUM);
        car(agency, "BYD", "Atto 3", 5, FuelType.EV, Segment.PREMIUM);

        Vehicle fortuner = car(agency, "Toyota", "Fortuner", 7, FuelType.DIESEL, Segment.LUXURY);
        car(agency, "Hyundai", "Ioniq 5", 5, FuelType.EV, Segment.LUXURY);
        car(agency, "Mercedes-Benz", "C-Class", 5, FuelType.PETROL, Segment.LUXURY);
        car(agency, "BMW", "3 Series", 5, FuelType.PETROL, Segment.LUXURY);
        car(agency, "Audi", "Q3", 5, FuelType.PETROL, Segment.LUXURY);

        // ---- Bikes: brand, model, engine cc, class ----
        Vehicle splendor = bike(agency, "Hero", "Splendor Plus", 97, Segment.STANDARD);
        bike(agency, "Hero", "HF Deluxe", 97, Segment.STANDARD);
        bike(agency, "Honda", "Shine", 124, Segment.STANDARD);
        bike(agency, "Honda", "Activa 125", 124, Segment.STANDARD);
        Vehicle jupiter = bike(agency, "TVS", "Jupiter", 113, Segment.STANDARD);
        bike(agency, "Bajaj", "Platina 110", 115, Segment.STANDARD);
        bike(agency, "Suzuki", "Access 125", 124, Segment.STANDARD);
        bike(agency, "TVS", "Raider 125", 124, Segment.STANDARD);
        bike(agency, "Honda", "SP 125", 124, Segment.STANDARD);
        bike(agency, "Bajaj", "Pulsar 150", 149, Segment.STANDARD);

        bike(agency, "Bajaj", "Pulsar NS200", 199, Segment.COMFORT);
        bike(agency, "TVS", "Apache RTR 160 4V", 159, Segment.COMFORT);
        bike(agency, "Yamaha", "FZ-S", 149, Segment.COMFORT);
        bike(agency, "TVS", "Ntorq 125", 124, Segment.COMFORT);
        bike(agency, "Yamaha", "Aerox 155", 155, Segment.COMFORT);
        Vehicle hunter = bike(agency, "Royal Enfield", "Hunter 350", 349, Segment.COMFORT);
        bike(agency, "Royal Enfield", "Bullet 350", 349, Segment.COMFORT);
        bike(agency, "Honda", "Hness CB350", 348, Segment.COMFORT);
        bike(agency, "Hero", "Xtreme 160R", 163, Segment.COMFORT);
        bike(agency, "Suzuki", "Gixxer SF", 155, Segment.COMFORT);
        bike(agency, "Bajaj", "Avenger Cruise 220", 220, Segment.COMFORT);

        bike(agency, "Royal Enfield", "Meteor 350", 349, Segment.PREMIUM);
        Vehicle himalayan = bike(agency, "Royal Enfield", "Himalayan 450", 452, Segment.PREMIUM);
        bike(agency, "Yamaha", "R15 V4", 155, Segment.PREMIUM);
        bike(agency, "KTM", "200 Duke", 199, Segment.PREMIUM);
        bike(agency, "KTM", "390 Duke", 399, Segment.PREMIUM);
        bike(agency, "Bajaj", "Dominar 400", 373, Segment.PREMIUM);
        bike(agency, "TVS", "Apache RR 310", 312, Segment.PREMIUM);
        bike(agency, "Royal Enfield", "Interceptor 650", 648, Segment.PREMIUM);

        bike(agency, "Harley-Davidson", "X440", 440, Segment.LUXURY);
        bike(agency, "Triumph", "Speed 400", 398, Segment.LUXURY);
        bike(agency, "Kawasaki", "Ninja 650", 649, Segment.LUXURY);
        bike(agency, "Royal Enfield", "Super Meteor 650", 648, Segment.LUXURY);

        // ---- Trucks: brand, model, capacity in tonnes, class ----
        truck(agency, "Tata", "Intra V30", 1.3, Segment.STANDARD);
        truck(agency, "Mahindra", "Supro Mini Truck", 0.9, Segment.STANDARD);
        truck(agency, "Maruti Suzuki", "Super Carry", 0.74, Segment.STANDARD);
        Vehicle dost = truck(agency, "Ashok Leyland", "Dost Plus", 1.5, Segment.STANDARD);
        truck(agency, "Mahindra", "Bolero Pik-Up", 1.7, Segment.STANDARD);
        truck(agency, "Tata", "Yodha 2.0", 1.75, Segment.STANDARD);
        truck(agency, "Tata", "407 Gold SFC", 2.5, Segment.STANDARD);
        truck(agency, "Eicher", "Pro 2049", 3.5, Segment.STANDARD);
        truck(agency, "Mahindra", "Furio 7", 4.5, Segment.STANDARD);
        truck(agency, "Isuzu", "D-Max", 1.2, Segment.STANDARD);
        truck(agency, "Ashok Leyland", "Bada Dost", 1.9, Segment.STANDARD);

        truck(agency, "Tata", "Signa 1923.K", 12.5, Segment.COMFORT);
        truck(agency, "Eicher", "Pro 3015", 9.5, Segment.COMFORT);
        truck(agency, "Ashok Leyland", "Boss 1115", 7.5, Segment.COMFORT);
        Vehicle blazo = truck(agency, "Mahindra", "Blazo X 28", 18.0, Segment.COMFORT);
        truck(agency, "BharatBenz", "1217C", 8.5, Segment.COMFORT);
        truck(agency, "BharatBenz", "2823R", 18.5, Segment.COMFORT);
        truck(agency, "Tata", "Prima 2830.K", 19.0, Segment.COMFORT);
        truck(agency, "Eicher", "Pro 6028", 17.5, Segment.COMFORT);

        // ---- Customers: name, phone, rentals before this session ----
        Customer aarav = addCustomer(agency, "Aarav Mehta", "9811122233", 0);
        Customer sneha = addCustomer(agency, "Sneha Iyer", "9822233344", 4);
        Customer vikram = addCustomer(agency, "Vikram Singh", "9833344455", 7);
        Customer fatima = addCustomer(agency, "Fatima Sheikh", "9844455566", 1);
        Customer rohan = addCustomer(agency, "Rohan Das", "9855566677", 3);
        Customer meera = addCustomer(agency, "Meera Krishnan", "9866677788", 5);
        Customer arjun = addCustomer(agency, "Arjun Reddy", "9877788899", 0);
        addCustomer(agency, "Kavya Joshi", "9888899900", 2);

        // ---- Some trips, so reports and "My trips" are not empty ----
        try {
            trip(agency, vikram, fortuner, 4, 4, 0, true);
            trip(agency, sneha, creta, 3, 3, 0, true);
            trip(agency, meera, innova, 5, 6, 0, false);
            trip(agency, rohan, himalayan, 7, 7, 0, false);
            trip(agency, aarav, swift, 2, 2, 0, false);
            trip(agency, fatima, blazo, 2, 2, 420, false);
            trip(agency, sneha, splendor, 3, 3, 0, false);
            trip(agency, vikram, city, 2, 3, 0, true);

            agency.rentVehicle(arjun.getId(), thar.getId(), 3, true, false);
            agency.rentVehicle(meera.getId(), ertiga.getId(), 5, false, false);
            agency.rentVehicle(rohan.getId(), hunter.getId(), 4, false, true);
            agency.rentVehicle(fatima.getId(), dost.getId(), 2, false, false);

            agency.setMaintenance(punchEv.getId(), true);
            agency.setMaintenance(jupiter.getId(), true);
        } catch (InvalidInputException | VehicleNotAvailableException e) {
            // Only happens if the demo data above is wrong - a programming mistake.
            throw new IllegalStateException("Demo data is broken: " + e.getMessage());
        }
    }

    // ---------------- Small helpers: create, add and return the new object ----------------

    private static Vehicle car(RentalAgency agency, String brand, String model, int seats,
                               FuelType fuel, Segment segment) {
        Vehicle vehicle = new Car(brand, model, seats, fuel, segment);
        agency.addVehicle(vehicle);
        return vehicle;
    }

    private static Vehicle bike(RentalAgency agency, String brand, String model, int engineCc,
                                Segment segment) {
        Vehicle vehicle = new Bike(brand, model, engineCc, segment);
        agency.addVehicle(vehicle);
        return vehicle;
    }

    private static Vehicle truck(RentalAgency agency, String brand, String model, double tonnes,
                                 Segment segment) {
        Vehicle vehicle = new Truck(brand, model, tonnes, segment);
        agency.addVehicle(vehicle);
        return vehicle;
    }

    private static Customer addCustomer(RentalAgency agency, String name, String phone, int previous) {
        Customer customer = new Customer(name, phone, previous);
        agency.addCustomer(customer);
        return customer;
    }

    // A finished trip: rent the vehicle, then return it straight away.
    private static void trip(RentalAgency agency, Customer customer, Vehicle vehicle, int daysBooked,
                             int daysUsed, int km, boolean insurance)
            throws InvalidInputException, VehicleNotAvailableException {
        agency.rentVehicle(customer.getId(), vehicle.getId(), daysBooked, insurance, false);
        agency.returnVehicle(vehicle.getId(), daysUsed, km);
    }
}
