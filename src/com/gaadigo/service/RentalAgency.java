package com.gaadigo.service;

import com.gaadigo.exceptions.InvalidInputException;
import com.gaadigo.exceptions.VehicleNotAvailableException;
import com.gaadigo.model.Bike;
import com.gaadigo.model.Customer;
import com.gaadigo.model.MembershipTier;
import com.gaadigo.model.Rental;
import com.gaadigo.model.Truck;
import com.gaadigo.model.Vehicle;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * WHAT: The "shop". Keeps all vehicles, customers and rentals, and does
 *       renting, returning, searching, listing and the summary.
 * OOP: RUNTIME POLYMORPHISM - every vehicle is stored as a Vehicle (List<Vehicle>),
 *      and calculateRent() is called without knowing if it is a Car, Bike or Truck.
 *      ENCAPSULATION - the collections are private; outside code gets copies.
 */
public class RentalAgency {

    private final String name;
    private final List<Vehicle> vehicles = new ArrayList<>();
    private final Map<String, Customer> customers = new LinkedHashMap<>();   // keeps sign-up order
    private final List<Rental> rentals = new ArrayList<>();

    public RentalAgency(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    // Adds a vehicle to the fleet. Car, Bike and Truck are all accepted as a Vehicle.
    public void addVehicle(Vehicle vehicle) {
        vehicles.add(vehicle);
    }

    // Creates a customer, stores it by ID and returns it.
    public Customer registerCustomer(String customerName, String phone) {
        Customer customer = new Customer(customerName, phone);
        customers.put(customer.getId(), customer);
        return customer;
    }

    // Stores an already-created customer (used for demo data).
    public void addCustomer(Customer customer) {
        customers.put(customer.getId(), customer);
    }

    // Finds a customer by ID (case does not matter), or throws InvalidInputException.
    public Customer findCustomer(String customerId) throws InvalidInputException {
        Customer customer = customers.get(customerId.trim().toUpperCase());
        if (customer == null) {
            throw new InvalidInputException("No customer with ID '" + customerId + "'");
        }
        return customer;
    }

    // Finds a vehicle by ID (case does not matter), or throws InvalidInputException.
    public Vehicle findVehicle(String vehicleId) throws InvalidInputException {
        for (int i = 0; i < vehicles.size(); i++) {
            Vehicle vehicle = vehicles.get(i);
            if (vehicle.getId().equalsIgnoreCase(vehicleId.trim())) {
                return vehicle;
            }
        }
        throw new InvalidInputException("No vehicle with ID '" + vehicleId + "'");
    }

    /**
     * Finds a vehicle and makes sure it is free to rent.
     * Throws the custom checked exception if it is already rented or in maintenance.
     */
    public Vehicle findAvailableVehicle(String vehicleId)
            throws InvalidInputException, VehicleNotAvailableException {
        Vehicle vehicle = findVehicle(vehicleId);
        if (!vehicle.isAvailable()) {
            throw new VehicleNotAvailableException("Vehicle " + vehicle.getId() + " ("
                    + vehicle.getName() + ") is already rented. Please choose another vehicle.");
        }
        if (vehicle.isInMaintenance()) {
            throw new VehicleNotAvailableException("Vehicle " + vehicle.getId() + " ("
                    + vehicle.getName() + ") is in maintenance. Please choose another vehicle.");
        }
        return vehicle;
    }

    /**
     * Sends a vehicle to maintenance (true) or brings it back (false).
     * A rented vehicle cannot go to maintenance until it is returned.
     */
    public Vehicle setMaintenance(String vehicleId, boolean inMaintenance) throws InvalidInputException {
        Vehicle vehicle = findVehicle(vehicleId);
        if (inMaintenance && !vehicle.isAvailable()) {
            throw new InvalidInputException("Vehicle " + vehicle.getId()
                    + " is rented right now. It can go to maintenance after it is returned.");
        }
        vehicle.setInMaintenance(inMaintenance);
        return vehicle;
    }

    /**
     * Estimated rent for some days, before insurance, penalty, discount and GST.
     * OOP: RUNTIME POLYMORPHISM - "vehicle" may be a Car, Bike or Truck; Java calls
     *      the right calculateRent() at run time.
     */
    public double estimateRent(Vehicle vehicle, int days) {
        return vehicle.calculateRent(days);
    }

    /**
     * Rents a vehicle to a customer and returns the new Rental.
     * Throws VehicleNotAvailableException if the vehicle is already rented.
     */
    public Rental rentVehicle(String customerId, String vehicleId, int days,
                              boolean insuranceOpted, boolean helmetOpted)
            throws InvalidInputException, VehicleNotAvailableException {
        if (days <= 0) {
            throw new InvalidInputException("Days must be greater than 0");
        }
        Customer customer = findCustomer(customerId);
        Vehicle vehicle = findAvailableVehicle(vehicleId);
        boolean helmet = helmetOpted && Bike.TYPE.equals(vehicle.getType());

        Rental rental = new Rental(customer, vehicle, days, insuranceOpted, helmet);
        rentals.add(rental);
        vehicle.setAvailable(false);
        vehicle.incrementTimesRented();
        return rental;
    }

    // Finds the rental that is still open for this vehicle, or throws InvalidInputException.
    public Rental findActiveRental(String vehicleId) throws InvalidInputException {
        for (int i = 0; i < rentals.size(); i++) {
            Rental rental = rentals.get(i);
            if (!rental.isReturned() && rental.getVehicle().getId().equalsIgnoreCase(vehicleId.trim())) {
                return rental;
            }
        }
        throw new InvalidInputException("Vehicle '" + vehicleId + "' is not currently rented");
    }

    /**
     * Returns a vehicle: closes the rental (calculates the bill), frees the vehicle
     * and updates the customer's loyalty tier. Returns the closed Rental.
     */
    public Rental returnVehicle(String vehicleId, int daysUsed, int kmDriven)
            throws InvalidInputException {
        if (daysUsed <= 0) {
            throw new InvalidInputException("Days used must be greater than 0");
        }
        if (kmDriven < 0) {
            throw new InvalidInputException("Km cannot be negative");
        }
        Rental rental = findActiveRental(vehicleId);
        if (!Truck.TYPE.equals(rental.getVehicle().getType())) {
            kmDriven = 0;   // only trucks are charged per km
        }
        rental.closeRental(daysUsed, kmDriven);
        rental.getVehicle().setAvailable(true);
        rental.getCustomer().recordCompletedRental();
        return rental;
    }

    // All vehicles (a copy, so callers cannot change our private list).
    public List<Vehicle> getAllVehicles() {
        return new ArrayList<>(vehicles);
    }

    /**
     * Price calculator: works out the full bill for a possible rental WITHOUT renting anything.
     * The preview Rental is not stored, the vehicle stays as it is and no invoice number is used.
     */
    public Rental previewBill(String customerId, String vehicleId, int daysBooked, int daysUsed,
                              int kmDriven, boolean insuranceOpted, boolean helmetOpted)
            throws InvalidInputException {
        if (daysBooked <= 0 || daysUsed <= 0) {
            throw new InvalidInputException("Days booked and days used must be greater than 0");
        }
        if (kmDriven < 0) {
            throw new InvalidInputException("Km cannot be negative");
        }
        Customer customer = findCustomer(customerId);
        Vehicle vehicle = findVehicle(vehicleId);
        boolean helmet = helmetOpted && Bike.TYPE.equals(vehicle.getType());
        if (!Truck.TYPE.equals(vehicle.getType())) {
            kmDriven = 0;   // only trucks are charged per km
        }
        Rental preview = new Rental(customer, vehicle, daysBooked, insuranceOpted, helmet);
        preview.calculateBill(daysUsed, kmDriven);
        return preview;
    }

    // Finds a returned rental by its invoice ID such as "INV-1001".
    public Rental findRentalByInvoice(String invoiceId) throws InvalidInputException {
        for (int i = 0; i < rentals.size(); i++) {
            Rental rental = rentals.get(i);
            if (rental.isReturned() && rental.getInvoiceId().equalsIgnoreCase(invoiceId.trim())) {
                return rental;
            }
        }
        throw new InvalidInputException("No invoice with ID '" + invoiceId + "'");
    }

    // All rentals, active and returned (a copy).
    public List<Rental> getAllRentals() {
        return new ArrayList<>(rentals);
    }

    // Number of vehicles of one type ("CAR", "BIKE" or "TRUCK").
    public int countVehiclesOfType(String type) {
        return searchByType(type).size();
    }

    // Number of vehicles that are in maintenance right now.
    public int countInMaintenance() {
        int count = 0;
        for (int i = 0; i < vehicles.size(); i++) {
            if (vehicles.get(i).isInMaintenance()) {
                count++;
            }
        }
        return count;
    }

    // Number of rentals (active and returned) of one vehicle type.
    public int countRentalsOfType(String type) {
        int count = 0;
        for (int i = 0; i < rentals.size(); i++) {
            if (rentals.get(i).getVehicle().getType().equalsIgnoreCase(type)) {
                count++;
            }
        }
        return count;
    }

    // Revenue (with GST) from returned rentals of one vehicle type.
    public double getRevenueOfType(String type) {
        double total = 0;
        for (int i = 0; i < rentals.size(); i++) {
            Rental rental = rentals.get(i);
            if (rental.isReturned() && rental.getVehicle().getType().equalsIgnoreCase(type)) {
                total = total + rental.getTotalAmount();
            }
        }
        return total;
    }

    // Number of customers in one membership tier.
    public int countCustomersInTier(MembershipTier tier) {
        int count = 0;
        List<Customer> all = getAllCustomers();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getTier() == tier) {
                count++;
            }
        }
        return count;
    }

    // Vehicles that can be rented right now (not rented and not in maintenance).
    public List<Vehicle> getAvailableVehicles() {
        List<Vehicle> result = new ArrayList<>();
        for (int i = 0; i < vehicles.size(); i++) {
            if (vehicles.get(i).isReadyToRent()) {
                result.add(vehicles.get(i));
            }
        }
        return result;
    }

    // Vehicles whose type matches "CAR", "BIKE" or "TRUCK" (case does not matter).
    public List<Vehicle> searchByType(String type) {
        List<Vehicle> result = new ArrayList<>();
        for (int i = 0; i < vehicles.size(); i++) {
            if (vehicles.get(i).getType().equalsIgnoreCase(type.trim())) {
                result.add(vehicles.get(i));
            }
        }
        return result;
    }

    // All rentals (active and returned) of one customer.
    public List<Rental> getRentalsOf(Customer customer) {
        List<Rental> result = new ArrayList<>();
        for (int i = 0; i < rentals.size(); i++) {
            if (rentals.get(i).getCustomer() == customer) {
                result.add(rentals.get(i));
            }
        }
        return result;
    }

    public List<Customer> getAllCustomers() {
        return new ArrayList<>(customers.values());
    }

    public int getTotalRentals() {
        return rentals.size();
    }

    public int getActiveRentals() {
        int count = 0;
        for (int i = 0; i < rentals.size(); i++) {
            if (!rentals.get(i).isReturned()) {
                count++;
            }
        }
        return count;
    }

    // Sum of the final totals (with GST) of all returned rentals.
    public double getTotalRevenue() {
        double total = 0;
        for (int i = 0; i < rentals.size(); i++) {
            if (rentals.get(i).isReturned()) {
                total = total + rentals.get(i).getTotalAmount();
            }
        }
        return total;
    }

    // The vehicle rented the most times, or null if nothing has been rented yet.
    public Vehicle getMostRentedVehicle() {
        Vehicle best = null;
        for (int i = 0; i < vehicles.size(); i++) {
            Vehicle vehicle = vehicles.get(i);
            if (vehicle.getTimesRented() > 0) {
                if (best == null || vehicle.getTimesRented() > best.getTimesRented()) {
                    best = vehicle;
                }
            }
        }
        return best;
    }
}
