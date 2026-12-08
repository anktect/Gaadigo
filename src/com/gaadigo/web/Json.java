package com.gaadigo.web;

import com.gaadigo.access.Permission;
import com.gaadigo.access.Role;
import com.gaadigo.model.Customer;
import com.gaadigo.model.MembershipTier;
import com.gaadigo.model.Rental;
import com.gaadigo.model.Vehicle;

import java.util.List;
import java.util.Locale;

/**
 * WHAT: Turns our objects into JSON text for the web page (no external JSON library).
 * OOP: Utility class with only static methods. vehicle(...) calls getDetails(), getType(),
 *      calculateRent(1), isElectric() and getLocation() on a Vehicle reference - runtime
 *      polymorphism: each subclass answers in its own way, and no instanceof is needed.
 */
public class Json {

    // Private constructor: this class only holds static helper methods.
    private Json() {
    }

    // A JSON string: "text" with quotes, backslashes and control characters escaped.
    public static String text(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"') {
                out.append("\\\"");
            } else if (c == '\\') {
                out.append("\\\\");
            } else if (c == '\n') {
                out.append("\\n");
            } else if (c == '\r') {
                out.append("\\r");
            } else if (c == '\t') {
                out.append("\\t");
            } else if (c < ' ') {
                out.append(String.format("\\u%04x", (int) c));
            } else {
                out.append(c);
            }
        }
        return out.append('"').toString();
    }

    // A money amount as a JSON number with 2 decimals (always a dot, whatever the PC's language).
    public static String money(double amount) {
        return String.format(Locale.ROOT, "%.2f", amount);
    }

    // {"error": "..."} - sent when something goes wrong.
    public static String error(String message) {
        return "{\"error\":" + text(message) + "}";
    }

    public static String vehicle(Vehicle v) {
        return "{\"id\":" + text(v.getId())
                + ",\"type\":" + text(v.getType())
                + ",\"brand\":" + text(v.getBrand())
                + ",\"model\":" + text(v.getModel())
                + ",\"name\":" + text(v.getName())
                + ",\"details\":" + text(v.getDetails())
                + ",\"segment\":" + text(v.getSegment().name())
                + ",\"segmentLabel\":" + text(v.getSegment().getLabel())
                + ",\"electric\":" + v.isElectric()
                + ",\"location\":" + text(v.getLocation())
                + ",\"baseRate\":" + money(v.getBaseDailyRate())
                + ",\"pricePerDay\":" + money(v.calculateRent(1))
                + ",\"latePenaltyPerDay\":" + money(v.getLatePenaltyPerDay())
                + ",\"status\":" + text(v.getStatus())
                + ",\"readyToRent\":" + v.isReadyToRent()
                + ",\"timesRented\":" + v.getTimesRented()
                + "}";
    }

    public static String customer(Customer c) {
        return "{\"id\":" + text(c.getId())
                + ",\"name\":" + text(c.getName())
                + ",\"phone\":" + text(c.getPhone())
                + ",\"tier\":" + text(c.getTier().name())
                + ",\"discountPercent\":" + c.getTier().getDiscountPercent()
                + ",\"completedRentals\":" + c.getCompletedRentals()
                + ",\"rentalsToNextTier\":" + c.getRentalsToNextTier()
                + "}";
    }

    // A rental with every part of its bill (amounts are 0 while it is still active).
    public static String rental(Rental r) {
        String invoice = null;
        if (r.isReturned()) {
            invoice = r.getInvoiceId();
        }
        String tier = null;
        MembershipTier billedTier = r.getBilledTier();
        if (billedTier != null) {
            tier = billedTier.name();
        }
        return "{\"invoice\":" + text(invoice)
                + ",\"returned\":" + r.isReturned()
                + ",\"customerId\":" + text(r.getCustomer().getId())
                + ",\"customerName\":" + text(r.getCustomer().getName())
                + ",\"vehicleId\":" + text(r.getVehicle().getId())
                + ",\"vehicleName\":" + text(r.getVehicle().getName())
                + ",\"vehicleType\":" + text(r.getVehicle().getType())
                + ",\"daysBooked\":" + r.getDaysBooked()
                + ",\"daysUsed\":" + r.getDaysUsed()
                + ",\"km\":" + r.getKmDriven()
                + ",\"insurance\":" + r.isInsuranceOpted()
                + ",\"helmet\":" + r.isHelmetOpted()
                + ",\"rent\":" + money(r.getRentAmount())
                + ",\"helmetCharge\":" + money(r.getHelmetCharge())
                + ",\"latePenalty\":" + money(r.getLatePenalty())
                + ",\"insuranceAmount\":" + money(r.getInsuranceAmount())
                + ",\"subtotal\":" + money(r.getSubtotal())
                + ",\"tier\":" + text(tier)
                + ",\"discountPercent\":" + r.getDiscountPercent()
                + ",\"discount\":" + money(r.getDiscountAmount())
                + ",\"afterDiscount\":" + money(r.getAmountAfterDiscount())
                + ",\"gst\":" + money(r.getGstAmount())
                + ",\"total\":" + money(r.getTotalAmount())
                + "}";
    }

    /**
     * The RBAC table: every permission, and which permissions each role has.
     * The web page uses this to decide which pages to show, so the Java enums stay in charge.
     */
    public static String access() {
        Permission[] permissions = Permission.values();
        StringBuilder out = new StringBuilder("{\"permissions\":[");
        for (int i = 0; i < permissions.length; i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append("{\"name\":").append(text(permissions[i].name()))
                    .append(",\"description\":").append(text(permissions[i].getDescription()))
                    .append('}');
        }
        out.append("],\"roles\":[");
        Role[] roles = Role.values();
        for (int r = 0; r < roles.length; r++) {
            if (r > 0) {
                out.append(',');
            }
            out.append("{\"name\":").append(text(roles[r].name()))
                    .append(",\"label\":").append(text(roles[r].getLabel()))
                    .append(",\"permissions\":[");
            boolean first = true;
            for (int i = 0; i < permissions.length; i++) {
                if (roles[r].can(permissions[i])) {
                    if (!first) {
                        out.append(',');
                    }
                    out.append(text(permissions[i].name()));
                    first = false;
                }
            }
            out.append("]}");
        }
        return out.append("]}").toString();
    }

    public static String vehicleList(List<Vehicle> list) {
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append(vehicle(list.get(i)));
        }
        return out.append(']').toString();
    }

    public static String customerList(List<Customer> list) {
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append(customer(list.get(i)));
        }
        return out.append(']').toString();
    }

    public static String rentalList(List<Rental> list) {
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append(rental(list.get(i)));
        }
        return out.append(']').toString();
    }
}
