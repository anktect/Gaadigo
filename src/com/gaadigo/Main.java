package com.gaadigo;

import com.gaadigo.exceptions.InvalidInputException;
import com.gaadigo.exceptions.VehicleNotAvailableException;
import com.gaadigo.model.Bike;
import com.gaadigo.model.Car;
import com.gaadigo.model.Customer;
import com.gaadigo.model.FuelType;
import com.gaadigo.model.MembershipTier;
import com.gaadigo.model.Rental;
import com.gaadigo.model.Truck;
import com.gaadigo.model.Vehicle;
import com.gaadigo.service.RentalAgency;
import com.gaadigo.util.InvoicePrinter;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * WHAT: Starts GaadiGo: loads demo data and runs the menu loop.
 * OOP: EXCEPTION HANDLING - try/catch for our custom exceptions and try/finally to
 *      always close the Scanner. Every input is read with nextLine() and parsed inside
 *      try/catch, so bad input never crashes the program.
 */
public class Main {

    private static final Scanner SCANNER = new Scanner(System.in);
    private static final String LINE = "----------------------------------------------------------------------";

    // When true, every line the user types is printed again (used for the recorded demo).
    private static boolean echoInput = false;

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--echo")) {
            echoInput = true;
        }
        RentalAgency agency = new RentalAgency("GaadiGo");
        loadDemoData(agency);
        System.out.println("Welcome to GaadiGo - Vehicle Rental System");

        try {
            boolean running = true;
            while (running) {
                printMenu();
                try {
                    int choice = readInt("Enter your choice: ");
                    switch (choice) {
                        case 1:
                            showVehicles("Available vehicles", agency.getAvailableVehicles());
                            break;
                        case 2:
                            showVehicles("All vehicles", agency.getAllVehicles());
                            break;
                        case 3:
                            registerCustomer(agency);
                            break;
                        case 4:
                            rentVehicle(agency);
                            break;
                        case 5:
                            returnVehicle(agency);
                            break;
                        case 6:
                            searchByType(agency);
                            break;
                        case 7:
                            showCustomerHistory(agency);
                            break;
                        case 8:
                            showSummary(agency);
                            break;
                        case 0:
                            running = false;
                            break;
                        default:
                            System.out.println("Please choose a number from the menu (0-8).");
                    }
                } catch (InvalidInputException e) {
                    System.out.println("Invalid input: " + e.getMessage());
                } catch (VehicleNotAvailableException e) {
                    System.out.println("Not available: " + e.getMessage());
                } catch (IllegalArgumentException e) {
                    System.out.println("Error: " + e.getMessage());
                }
            }
            System.out.println("Thank you for using GaadiGo. Goodbye!");
        } catch (NoSuchElementException e) {
            // Happens if the input ends (for example, at the end of a piped demo file).
            System.out.println();
            System.out.println("No more input. Exiting GaadiGo.");
        } finally {
            // finally ALWAYS runs, whether we left the loop normally or by an exception.
            SCANNER.close();
            System.out.println("Scanner closed. Program ended.");
        }
    }

    // Preloads 6 vehicles and 2 customers so the demo works immediately.
    private static void loadDemoData(RentalAgency agency) {
        agency.addVehicle(new Car("Mahindra", "XUV700", 7, FuelType.DIESEL));
        agency.addVehicle(new Car("Tata", "Nexon EV", 5, FuelType.EV));
        agency.addVehicle(new Bike("Honda", "Activa 6G", 110));
        agency.addVehicle(new Bike("Royal Enfield", "Classic 350", 349));
        agency.addVehicle(new Truck("Tata", "Ace Gold", 0.75));
        agency.addVehicle(new Truck("Ashok Leyland", "Ecomet 1615", 12.0));

        agency.addCustomer(new Customer("Rahul Sharma", "9876543210"));
        agency.addCustomer(new Customer("Priya Nair", "9123456780", 2));
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("=============== GaadiGo Menu ===============");
        System.out.println("1. Show available vehicles");
        System.out.println("2. Show all vehicles");
        System.out.println("3. Register customer");
        System.out.println("4. Rent a vehicle");
        System.out.println("5. Return a vehicle");
        System.out.println("6. Search by type");
        System.out.println("7. Customer history and tier");
        System.out.println("8. Agency summary");
        System.out.println("0. Exit");
    }

    // ---------------- Menu actions ----------------

    // Prints a list of vehicles. Each one prints itself with its own toString() (polymorphism).
    private static void showVehicles(String title, List<Vehicle> list) {
        System.out.println(title + ":");
        System.out.println(LINE);
        if (list.isEmpty()) {
            System.out.println("None.");
        }
        for (int i = 0; i < list.size(); i++) {
            System.out.println(list.get(i));
        }
        System.out.println(LINE);
    }

    private static void registerCustomer(RentalAgency agency) {
        String name = readLine("Customer name: ");
        String phone = readLine("Phone (10 digits): ");
        Customer customer = agency.registerCustomer(name, phone);
        System.out.println("Registered: " + customer);
    }

    /**
     * Asks for customer, vehicle and days, then the extras that depend on the type.
     * VehicleNotAvailableException is thrown here if the vehicle is already rented.
     */
    private static void rentVehicle(RentalAgency agency)
            throws InvalidInputException, VehicleNotAvailableException {
        Customer customer = agency.findCustomer(readLine("Customer ID (e.g. CUST-501): "));
        Vehicle vehicle = agency.findAvailableVehicle(readLine("Vehicle ID (e.g. CAR-101): "));
        int days = readPositiveInt("Number of days to book: ", "Days");

        boolean insurance = false;
        boolean helmet = false;
        String type = vehicle.getType();
        if (type.equals(Car.TYPE)) {
            insurance = readYesNo("Add optional insurance at "
                    + InvoicePrinter.money(Car.INSURANCE_PER_DAY) + "/day? (y/n): ");
        } else if (type.equals(Bike.TYPE)) {
            helmet = readYesNo("Add a helmet at "
                    + InvoicePrinter.money(Bike.HELMET_PER_DAY) + "/day? (y/n): ");
        } else if (type.equals(Truck.TYPE)) {
            System.out.println("Note: truck insurance is mandatory at "
                    + InvoicePrinter.money(Truck.INSURANCE_PER_DAY) + "/day, and "
                    + InvoicePrinter.money(Truck.RATE_PER_KM) + " per km is charged on return.");
        }

        Rental rental = agency.rentVehicle(customer.getId(), vehicle.getId(), days, insurance, helmet);
        System.out.println("Rental confirmed: " + vehicle.getId() + " " + vehicle.getName()
                + " for " + customer.getName() + ", " + rental.getDaysBooked() + " day(s).");
        System.out.println("Estimated rent: " + InvoicePrinter.money(agency.estimateRent(vehicle, days))
                + " (before insurance, discount and GST)");
    }

    /**
     * Asks for the vehicle, days used (and km for trucks), closes the rental,
     * prints and saves the invoice, and announces a tier upgrade.
     */
    private static void returnVehicle(RentalAgency agency) throws InvalidInputException {
        String vehicleId = readLine("Vehicle ID to return: ");
        Rental active = agency.findActiveRental(vehicleId);
        System.out.println("Rented by " + active.getCustomer().getName()
                + ", booked for " + active.getDaysBooked() + " day(s).");

        int daysUsed = readPositiveInt("Days actually used: ", "Days used");
        int km = 0;
        if (active.getVehicle().getType().equals(Truck.TYPE)) {
            km = readNonNegativeInt("Km driven: ", "Km");
        }

        MembershipTier oldTier = active.getCustomer().getTier();
        Rental closed = agency.returnVehicle(vehicleId, daysUsed, km);
        InvoicePrinter.printAndSave(closed);

        MembershipTier newTier = closed.getCustomer().getTier();
        if (newTier != oldTier) {
            System.out.println("Tier upgraded! " + closed.getCustomer().getName() + " is now "
                    + newTier + " (" + newTier.getDiscountPercent() + "% off future rentals).");
        }
    }

    private static void searchByType(RentalAgency agency) throws InvalidInputException {
        String type = readLine("Type (CAR / BIKE / TRUCK): ").trim().toUpperCase();
        if (!type.equals(Car.TYPE) && !type.equals(Bike.TYPE) && !type.equals(Truck.TYPE)) {
            throw new InvalidInputException("'" + type + "' is not CAR, BIKE or TRUCK");
        }
        showVehicles("Vehicles of type " + type, agency.searchByType(type));
    }

    private static void showCustomerHistory(RentalAgency agency) throws InvalidInputException {
        List<Customer> all = agency.getAllCustomers();
        System.out.println("Registered customers:");
        for (int i = 0; i < all.size(); i++) {
            System.out.println("  " + all.get(i).getId() + "  " + all.get(i).getName());
        }
        Customer customer = agency.findCustomer(readLine("Customer ID: "));
        System.out.println(LINE);
        System.out.println(customer);
        List<Rental> history = agency.getRentalsOf(customer);
        if (history.isEmpty()) {
            System.out.println("No rentals in this session yet.");
        }
        for (int i = 0; i < history.size(); i++) {
            System.out.println("  " + history.get(i));
        }
        System.out.println(LINE);
    }

    private static void showSummary(RentalAgency agency) {
        System.out.println("Agency summary - " + agency.getName());
        System.out.println(LINE);
        System.out.println("Total rentals     : " + agency.getTotalRentals()
                + " (" + agency.getActiveRentals() + " still active)");
        System.out.println("Total revenue     : " + InvoicePrinter.money(agency.getTotalRevenue())
                + " (returned rentals, incl. GST)");
        Vehicle most = agency.getMostRentedVehicle();
        if (most == null) {
            System.out.println("Most rented       : none yet");
        } else {
            System.out.println("Most rented       : " + most.getId() + " " + most.getName()
                    + " (" + most.getTimesRented() + " time(s))");
        }
        System.out.println("Fleet             : " + agency.getAllVehicles().size() + " vehicles, "
                + agency.getAvailableVehicles().size() + " available");
        System.out.println("Customers         : " + agency.getAllCustomers().size());
        System.out.println(LINE);
    }

    // ---------------- Safe input helpers ----------------

    // Reads one full line. Every input in the program goes through here.
    private static String readLine(String prompt) {
        System.out.print(prompt);
        String line = SCANNER.nextLine();
        if (echoInput) {
            System.out.println(line);
        }
        return line;
    }

    // Reads a whole number. Text like "abc" becomes an InvalidInputException, not a crash.
    private static int readInt(String prompt) throws InvalidInputException {
        String text = readLine(prompt);
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException("'" + text + "' is not a whole number");
        }
    }

    // Reads a number that must be 1 or more (for example, days).
    private static int readPositiveInt(String prompt, String what) throws InvalidInputException {
        int value = readInt(prompt);
        if (value <= 0) {
            throw new InvalidInputException(what + " must be greater than 0 (you typed " + value + ")");
        }
        return value;
    }

    // Reads a number that must be 0 or more (for example, km).
    private static int readNonNegativeInt(String prompt, String what) throws InvalidInputException {
        int value = readInt(prompt);
        if (value < 0) {
            throw new InvalidInputException(what + " cannot be negative (you typed " + value + ")");
        }
        return value;
    }

    // Reads y/yes or n/no (any case).
    private static boolean readYesNo(String prompt) throws InvalidInputException {
        String answer = readLine(prompt).trim().toLowerCase();
        if (answer.equals("y") || answer.equals("yes")) {
            return true;
        }
        if (answer.equals("n") || answer.equals("no")) {
            return false;
        }
        throw new InvalidInputException("Please answer y or n");
    }
}
