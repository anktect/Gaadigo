package com.gaadigo.web;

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
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * WHAT: The web API. Each /api/... address calls one RentalAgency method and answers in JSON.
 *       GET reads data; POST changes data (form fields in the request body).
 * OOP: INHERITANCE (extends BaseHandler), OVERRIDING handle(), and EXCEPTION HANDLING:
 *      our checked exceptions become HTTP error codes instead of crashing the server.
 */
public class ApiHandler extends BaseHandler {

    private final RentalAgency agency;

    public ApiHandler(RentalAgency agency) {
        this.agency = agency;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        try {
            String json;
            if (method.equals("GET")) {
                json = handleGet(path, parse(exchange.getRequestURI().getRawQuery()));
            } else if (method.equals("POST")) {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                json = handlePost(path, parse(body));
            } else {
                sendJson(exchange, METHOD_NOT_ALLOWED, Json.error("Use GET or POST"));
                return;
            }
            if (json == null) {
                sendJson(exchange, NOT_FOUND, Json.error("Unknown address " + method + " " + path));
            } else {
                sendJson(exchange, OK, json);
            }
        } catch (InvalidInputException e) {
            sendJson(exchange, BAD_REQUEST, Json.error(e.getMessage()));
        } catch (VehicleNotAvailableException e) {
            sendJson(exchange, CONFLICT, Json.error(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            // Thrown by constructors and setters for bad values (for example a short phone number).
            sendJson(exchange, BAD_REQUEST, Json.error(e.getMessage()));
        } catch (RuntimeException e) {
            sendJson(exchange, SERVER_ERROR, Json.error("Something went wrong on the server: " + e));
        }
    }

    // ---------------- GET: read data ----------------

    private String handleGet(String path, Map<String, String> query) throws InvalidInputException {
        switch (path) {
            case "/api/vehicles":
                return Json.vehicleList(agency.getAllVehicles());
            case "/api/customers":
                return Json.customerList(agency.getAllCustomers());
            case "/api/rentals":
                return Json.rentalList(agency.getAllRentals());
            case "/api/summary":
                return summary();
            case "/api/config":
                return config();
            case "/api/invoice":
                return invoice(agency.findRentalByInvoice(required(query, "id")));
            default:
                return null;
        }
    }

    // Totals for the dashboard, including revenue and counts per vehicle type.
    private String summary() {
        Vehicle most = agency.getMostRentedVehicle();
        String[] types = {Car.TYPE, Bike.TYPE, Truck.TYPE};
        StringBuilder byType = new StringBuilder("[");
        for (int i = 0; i < types.length; i++) {
            if (i > 0) {
                byType.append(',');
            }
            byType.append("{\"type\":").append(Json.text(types[i]))
                    .append(",\"vehicles\":").append(agency.countVehiclesOfType(types[i]))
                    .append(",\"rentals\":").append(agency.countRentalsOfType(types[i]))
                    .append(",\"revenue\":").append(Json.money(agency.getRevenueOfType(types[i])))
                    .append('}');
        }
        byType.append(']');

        MembershipTier[] tiers = MembershipTier.values();
        StringBuilder byTier = new StringBuilder("[");
        for (int i = 0; i < tiers.length; i++) {
            if (i > 0) {
                byTier.append(',');
            }
            byTier.append("{\"tier\":").append(Json.text(tiers[i].name()))
                    .append(",\"discountPercent\":").append(tiers[i].getDiscountPercent())
                    .append(",\"customers\":").append(agency.countCustomersInTier(tiers[i]))
                    .append('}');
        }
        byTier.append(']');

        String mostJson = "null";
        if (most != null) {
            mostJson = Json.vehicle(most);
        }
        return "{\"agency\":" + Json.text(agency.getName())
                + ",\"vehicles\":" + agency.getAllVehicles().size()
                + ",\"available\":" + agency.getAvailableVehicles().size()
                + ",\"inMaintenance\":" + agency.countInMaintenance()
                + ",\"customers\":" + agency.getAllCustomers().size()
                + ",\"rentals\":" + agency.getTotalRentals()
                + ",\"activeRentals\":" + agency.getActiveRentals()
                + ",\"revenue\":" + Json.money(agency.getTotalRevenue())
                + ",\"mostRented\":" + mostJson
                + ",\"byType\":" + byType
                + ",\"byTier\":" + byTier
                + "}";
    }

    // The price rules, so the web page shows the same numbers as the Java constants.
    private String config() {
        return "{\"carRate\":" + Json.money(Car.BASE_RATE_PER_DAY)
                + ",\"sevenSeaterExtra\":" + Json.money(Car.SEVEN_SEATER_EXTRA_PER_DAY)
                + ",\"evDiscountPercent\":" + Json.money(Car.EV_GREEN_DISCOUNT_RATE * Rental.PERCENT)
                + ",\"carInsurance\":" + Json.money(Car.INSURANCE_PER_DAY)
                + ",\"bikeRate\":" + Json.money(Bike.BASE_RATE_PER_DAY)
                + ",\"helmet\":" + Json.money(Bike.HELMET_PER_DAY)
                + ",\"bikeLongDays\":" + Bike.LONG_RENTAL_DAYS
                + ",\"bikeLongDiscountPercent\":" + Json.money(Bike.LONG_RENTAL_DISCOUNT_RATE * Rental.PERCENT)
                + ",\"truckRate\":" + Json.money(Truck.BASE_RATE_PER_DAY)
                + ",\"truckPerKm\":" + Json.money(Truck.RATE_PER_KM)
                + ",\"heavyExtra\":" + Json.money(Truck.HEAVY_LOAD_EXTRA_PER_DAY)
                + ",\"heavyLimit\":" + Json.money(Truck.HEAVY_LOAD_LIMIT_TONNES)
                + ",\"truckInsurance\":" + Json.money(Truck.INSURANCE_PER_DAY)
                + ",\"latePenaltyPercent\":" + Json.money(Vehicle.LATE_PENALTY_RATE * Rental.PERCENT)
                + ",\"gstPercent\":" + Json.money(Rental.GST_RATE * Rental.PERCENT)
                + ",\"silverAt\":" + Customer.SILVER_MIN_RENTALS
                + ",\"goldAt\":" + Customer.GOLD_MIN_RENTALS
                + "}";
    }

    // A rental plus its printed invoice text (the same box the console prints).
    private String invoice(Rental rental) {
        return "{\"rental\":" + Json.rental(rental)
                + ",\"text\":" + Json.text(InvoicePrinter.buildInvoice(rental))
                + "}";
    }

    // ---------------- POST: change data ----------------

    private String handlePost(String path, Map<String, String> form)
            throws InvalidInputException, VehicleNotAvailableException {
        switch (path) {
            case "/api/customers":
                return Json.customer(agency.registerCustomer(required(form, "name"), required(form, "phone")));
            case "/api/rent":
                return rent(form);
            case "/api/return":
                return returnVehicle(form);
            case "/api/vehicles":
                return Json.vehicle(addVehicle(form));
            case "/api/maintenance":
                return Json.vehicle(agency.setMaintenance(required(form, "vehicleId"),
                        yes(form, "on")));
            case "/api/quote":
                return quote(form);
            default:
                return null;
        }
    }

    private String rent(Map<String, String> form)
            throws InvalidInputException, VehicleNotAvailableException {
        Rental rental = agency.rentVehicle(required(form, "customerId"), required(form, "vehicleId"),
                whole(form, "days"), yes(form, "insurance"), yes(form, "helmet"));
        return Json.rental(rental);
    }

    // Closes a rental, saves the invoice file and tells the page if the customer moved up a tier.
    private String returnVehicle(Map<String, String> form) throws InvalidInputException {
        String vehicleId = required(form, "vehicleId");
        MembershipTier oldTier = agency.findActiveRental(vehicleId).getCustomer().getTier();
        Rental closed = agency.returnVehicle(vehicleId, whole(form, "daysUsed"), whole(form, "km"));
        InvoicePrinter.printAndSave(closed);
        MembershipTier newTier = closed.getCustomer().getTier();
        String upgrade = "null";
        if (newTier != oldTier) {
            upgrade = Json.text(newTier.name());
        }
        return "{\"rental\":" + Json.rental(closed)
                + ",\"text\":" + Json.text(InvoicePrinter.buildInvoice(closed))
                + ",\"upgradedTo\":" + upgrade
                + "}";
    }

    // Price calculator and live preview: the full bill, but nothing is rented or saved.
    private String quote(Map<String, String> form) throws InvalidInputException {
        int daysBooked = whole(form, "daysBooked");
        int daysUsed = daysBooked;
        if (form.containsKey("daysUsed") && !form.get("daysUsed").isBlank()) {
            daysUsed = whole(form, "daysUsed");
        }
        Rental preview = agency.previewBill(required(form, "customerId"), required(form, "vehicleId"),
                daysBooked, daysUsed, whole(form, "km"), yes(form, "insurance"), yes(form, "helmet"));
        return Json.rental(preview);
    }

    // Creates a Car, Bike or Truck from the form. Each constructor checks its own values.
    private Vehicle addVehicle(Map<String, String> form) throws InvalidInputException {
        String type = required(form, "type").toUpperCase();
        String brand = required(form, "brand");
        String model = required(form, "model");
        Vehicle vehicle;
        if (type.equals(Car.TYPE)) {
            FuelType fuel;
            try {
                fuel = FuelType.valueOf(required(form, "fuel").toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new InvalidInputException("Fuel must be PETROL, DIESEL or EV");
            }
            vehicle = new Car(brand, model, whole(form, "seats"), fuel);
        } else if (type.equals(Bike.TYPE)) {
            vehicle = new Bike(brand, model, whole(form, "engineCc"));
        } else if (type.equals(Truck.TYPE)) {
            vehicle = new Truck(brand, model, decimal(form, "tonnes"));
        } else {
            throw new InvalidInputException("'" + type + "' is not CAR, BIKE or TRUCK");
        }
        agency.addVehicle(vehicle);
        return vehicle;
    }

    // ---------------- Reading form and query fields safely ----------------

    // Turns "a=1&b=two" into a map {a=1, b=two}, decoding %20 and + into spaces.
    private Map<String, String> parse(String text) {
        Map<String, String> fields = new HashMap<>();
        if (text == null || text.isEmpty()) {
            return fields;
        }
        String[] pairs = text.split("&");
        for (int i = 0; i < pairs.length; i++) {
            int equals = pairs[i].indexOf('=');
            if (equals > 0) {
                String key = URLDecoder.decode(pairs[i].substring(0, equals), StandardCharsets.UTF_8);
                String value = URLDecoder.decode(pairs[i].substring(equals + 1), StandardCharsets.UTF_8);
                fields.put(key, value);
            }
        }
        return fields;
    }

    private String required(Map<String, String> fields, String name) throws InvalidInputException {
        String value = fields.get(name);
        if (value == null || value.isBlank()) {
            throw new InvalidInputException("Please fill in " + name);
        }
        return value.trim();
    }

    // A whole number field. A missing field counts as 0; text like "abc" is an error.
    private int whole(Map<String, String> fields, String name) throws InvalidInputException {
        String value = fields.get(name);
        if (value == null || value.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException("'" + value + "' is not a whole number for " + name);
        }
    }

    private double decimal(Map<String, String> fields, String name) throws InvalidInputException {
        String value = required(fields, name);
        try {
            double number = Double.parseDouble(value);
            if (Double.isNaN(number) || Double.isInfinite(number)) {
                throw new InvalidInputException("'" + value + "' is not a usable number for " + name);
            }
            return number;
        } catch (NumberFormatException e) {
            throw new InvalidInputException("'" + value + "' is not a number for " + name);
        }
    }

    // A tick box: "true", "on" or "yes" means ticked.
    private boolean yes(Map<String, String> fields, String name) {
        String value = fields.get(name);
        return value != null && (value.equals("true") || value.equals("on") || value.equals("yes"));
    }
}
