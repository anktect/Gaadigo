package com.gaadigo.web;

import com.gaadigo.access.Account;
import com.gaadigo.access.Permission;
import com.gaadigo.access.Role;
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
import com.gaadigo.util.InvoicePrinter;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * WHAT: The web API. Each /api/... address first checks the caller's permission, then calls
 *       one RentalAgency method and answers in JSON. GET reads data; POST changes data.
 *       The page says which mode it is in with the header "X-GaadiGo-Role" (USER or ADMIN)
 *       and, in user mode, which customer it is with "X-GaadiGo-Customer".
 * OOP: INHERITANCE (extends BaseHandler), OVERRIDING handle(), RBAC through the Account,
 *      Role and Permission classes, and EXCEPTION HANDLING: our checked exceptions become
 *      HTTP error codes (400, 403, 409) instead of crashing the server.
 */
public class ApiHandler extends BaseHandler {

    public static final String ROLE_HEADER = "X-GaadiGo-Role";
    public static final String CUSTOMER_HEADER = "X-GaadiGo-Customer";

    private final RentalAgency agency;

    public ApiHandler(RentalAgency agency) {
        this.agency = agency;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        try {
            Account account = accountFor(exchange);
            String json;
            if (method.equals("GET")) {
                json = handleGet(account, path, parse(exchange.getRequestURI().getRawQuery()));
            } else if (method.equals("POST")) {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                json = handlePost(account, path, parse(body));
            } else {
                sendJson(exchange, METHOD_NOT_ALLOWED, Json.error("Use GET or POST"));
                return;
            }
            if (json == null) {
                sendJson(exchange, NOT_FOUND, Json.error("Unknown address " + method + " " + path));
            } else {
                sendJson(exchange, OK, json);
            }
        } catch (AccessDeniedException e) {
            sendJson(exchange, FORBIDDEN, Json.error(e.getMessage()));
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

    /**
     * Builds the Account for this request from the two headers.
     * A missing or unknown role means USER, the role with the fewest permissions.
     */
    private Account accountFor(HttpExchange exchange) {
        Role role = Role.fromText(exchange.getRequestHeaders().getFirst(ROLE_HEADER));
        Customer customer = null;
        String customerId = exchange.getRequestHeaders().getFirst(CUSTOMER_HEADER);
        if (customerId != null && !customerId.isBlank()) {
            try {
                customer = agency.findCustomer(customerId);
            } catch (InvalidInputException e) {
                customer = null;   // unknown ID: act as no customer chosen
            }
        }
        return new Account(role, customer);
    }

    // ---------------- GET: read data ----------------

    private String handleGet(Account account, String path, Map<String, String> query)
            throws InvalidInputException, AccessDeniedException {
        switch (path) {
            case "/api/access":
                account.check(Permission.BROWSE_VEHICLES);
                return Json.access();
            case "/api/config":
                account.check(Permission.BROWSE_VEHICLES);
                return config();
            case "/api/vehicles":
                account.check(Permission.BROWSE_VEHICLES);
                return Json.vehicleList(agency.getAllVehicles());
            case "/api/me":
                account.check(Permission.VIEW_OWN_RENTALS);
                return me(account);
            case "/api/customers":
                account.check(Permission.VIEW_CUSTOMERS);
                return Json.customerList(agency.getAllCustomers());
            case "/api/rentals":
                account.check(Permission.VIEW_ALL_RENTALS);
                return Json.rentalList(agency.getAllRentals());
            case "/api/summary":
                account.check(Permission.VIEW_REPORTS);
                return summary();
            case "/api/invoice":
                account.check(Permission.VIEW_OWN_RENTALS);
                return invoice(account, required(query, "id"));
            default:
                return null;
        }
    }

    // The customer using the site, with their own rentals only.
    private String me(Account account) throws InvalidInputException {
        Customer customer = account.requireCustomer();
        List<Rental> rentals = agency.getRentalsOf(customer);
        return "{\"customer\":" + Json.customer(customer)
                + ",\"rentals\":" + Json.rentalList(rentals)
                + "}";
    }

    // An invoice, but only if this account may see that rental (its own, or any for admin).
    private String invoice(Account account, String invoiceId)
            throws InvalidInputException, AccessDeniedException {
        Rental rental = agency.findRentalByInvoice(invoiceId);
        if (!account.canSee(rental)) {
            throw new AccessDeniedException("Invoice " + rental.getInvoiceId() + " belongs to another customer.");
        }
        return "{\"rental\":" + Json.rental(rental)
                + ",\"text\":" + Json.text(InvoicePrinter.buildInvoice(rental))
                + "}";
    }

    // Totals for the admin overview, including revenue and counts per vehicle type.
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
        Segment[] segments = Segment.values();
        StringBuilder segmentJson = new StringBuilder("[");
        for (int i = 0; i < segments.length; i++) {
            if (i > 0) {
                segmentJson.append(',');
            }
            segmentJson.append("{\"name\":").append(Json.text(segments[i].name()))
                    .append(",\"label\":").append(Json.text(segments[i].getLabel()))
                    .append(",\"ratePercent\":").append(segments[i].getRatePercent())
                    .append('}');
        }
        segmentJson.append(']');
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
                + ",\"segments\":" + segmentJson
                + "}";
    }

    // ---------------- POST: change data ----------------

    private String handlePost(Account account, String path, Map<String, String> form)
            throws InvalidInputException, VehicleNotAvailableException, AccessDeniedException {
        switch (path) {
            case "/api/customers":
                account.check(Permission.REGISTER_CUSTOMER);
                return Json.customer(agency.registerCustomer(required(form, "name"), required(form, "phone")));
            case "/api/quote":
                account.check(Permission.GET_QUOTE);
                return quote(account, form);
            case "/api/rent":
                account.check(Permission.RENT_VEHICLE);
                return rent(account, form);
            case "/api/return":
                account.check(Permission.RETURN_VEHICLE);
                return returnVehicle(form);
            case "/api/vehicles":
                account.check(Permission.MANAGE_FLEET);
                return Json.vehicle(addVehicle(form));
            case "/api/maintenance":
                account.check(Permission.MANAGE_FLEET);
                return Json.vehicle(agency.setMaintenance(required(form, "vehicleId"), yes(form, "on")));
            default:
                return null;
        }
    }

    // A user always books as themselves; staff choose the customer (Account decides).
    private String rent(Account account, Map<String, String> form)
            throws InvalidInputException, VehicleNotAvailableException {
        String customerId = account.customerIdFor(form.get("customerId"));
        Rental rental = agency.rentVehicle(customerId, required(form, "vehicleId"),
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

    // Live price: the full bill, but nothing is rented or saved.
    private String quote(Account account, Map<String, String> form) throws InvalidInputException {
        String customerId = account.customerIdFor(form.get("customerId"));
        int daysBooked = whole(form, "daysBooked");
        int daysUsed = daysBooked;
        if (form.containsKey("daysUsed") && !form.get("daysUsed").isBlank()) {
            daysUsed = whole(form, "daysUsed");
        }
        Rental preview = agency.previewBill(customerId, required(form, "vehicleId"),
                daysBooked, daysUsed, whole(form, "km"), yes(form, "insurance"), yes(form, "helmet"));
        return Json.rental(preview);
    }

    // Creates a Car, Bike or Truck of the chosen class. Each constructor checks its own values.
    private Vehicle addVehicle(Map<String, String> form) throws InvalidInputException {
        String type = required(form, "type").toUpperCase();
        String brand = required(form, "brand");
        String model = required(form, "model");
        Segment segment = Segment.STANDARD;
        if (form.containsKey("segment") && !form.get("segment").isBlank()) {
            try {
                segment = Segment.valueOf(form.get("segment").trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new InvalidInputException("Class must be STANDARD, COMFORT, PREMIUM or LUXURY");
            }
        }
        Vehicle vehicle;
        if (type.equals(Car.TYPE)) {
            FuelType fuel;
            try {
                fuel = FuelType.valueOf(required(form, "fuel").toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new InvalidInputException("Fuel must be PETROL, DIESEL or EV");
            }
            vehicle = new Car(brand, model, whole(form, "seats"), fuel, segment);
        } else if (type.equals(Bike.TYPE)) {
            vehicle = new Bike(brand, model, whole(form, "engineCc"), segment);
        } else if (type.equals(Truck.TYPE)) {
            vehicle = new Truck(brand, model, decimal(form, "tonnes"), segment);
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
