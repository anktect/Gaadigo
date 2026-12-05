package com.gaadigo.util;

import com.gaadigo.model.Rental;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * WHAT: Builds a boxed invoice for a returned rental, prints it on screen and
 *       saves it to invoices/INV-<number>.txt.
 * OOP: Utility class - only STATIC methods, and a private constructor so nobody
 *      creates an object of it.
 */
public class InvoicePrinter {

    public static final String INVOICE_FOLDER = "invoices";
    private static final String BORDER = "+------------------------------------------------+";

    // Private constructor: this class is only a holder for static methods.
    private InvoicePrinter() {
    }

    // Formats money the same way everywhere: Rs. with 2 decimals, e.g. Rs.6195.00
    public static String money(double amount) {
        return String.format("Rs.%.2f", amount);
    }

    // Prints the invoice and saves it to a text file.
    public static void printAndSave(Rental rental) {
        String invoice = buildInvoice(rental);
        System.out.print(invoice);
        saveToFile(rental, invoice);
    }

    // Builds the whole invoice as one String, line by line.
    public static String buildInvoice(Rental rental) {
        StringBuilder text = new StringBuilder();
        text.append(BORDER).append("\n");
        text.append(textLine("          GaadiGo Vehicle Rental - INVOICE"));
        text.append(textLine("Invoice  : " + rental.getInvoiceId()));
        text.append(BORDER).append("\n");
        text.append(textLine("Customer : " + rental.getCustomer().getName()
                + " (" + rental.getCustomer().getId() + ")"));
        text.append(textLine("Tier     : " + rental.getBilledTier()));
        text.append(textLine("Vehicle  : " + rental.getVehicle().getId()
                + " " + rental.getVehicle().getName()));
        int lateDays = rental.getDaysUsed() - rental.getDaysBooked();
        String days = "Days     : booked " + rental.getDaysBooked() + ", used " + rental.getDaysUsed();
        if (lateDays > 0) {
            days = days + " (" + lateDays + " late)";
        }
        text.append(textLine(days));
        if (rental.getKmDriven() > 0) {
            text.append(textLine("Km       : " + rental.getKmDriven()));
        }
        text.append(BORDER).append("\n");
        text.append(moneyLine("Rent", rental.getRentAmount()));
        if (rental.isHelmetOpted()) {
            text.append(moneyLine("Helmet", rental.getHelmetCharge()));
        }
        text.append(moneyLine("Late penalty", rental.getLatePenalty()));
        text.append(moneyLine("Insurance", rental.getInsuranceAmount()));
        text.append(moneyLine("Subtotal", rental.getSubtotal()));
        text.append(moneyLine("Less membership discount (" + rental.getDiscountPercent() + "%)",
                rental.getDiscountAmount()));
        text.append(moneyLine("Amount after discount", rental.getAmountAfterDiscount()));
        text.append(moneyLine("GST (18%)", rental.getGstAmount()));
        text.append(BORDER).append("\n");
        text.append(moneyLine("TOTAL", rental.getTotalAmount()));
        text.append(BORDER).append("\n");
        return text.toString();
    }

    // One text row inside the box, padded to the box width.
    private static String textLine(String content) {
        return String.format("| %-46s |\n", content);
    }

    // One money row: label on the left, amount right-aligned.
    private static String moneyLine(String label, double amount) {
        return String.format("| %-31s Rs.%11.2f |\n", label, amount);
    }

    /**
     * Writes the invoice to invoices/INV-<number>.txt.
     * try-with-resources closes the file automatically, even if an error happens.
     */
    private static void saveToFile(Rental rental, String invoice) {
        File folder = new File(INVOICE_FOLDER);
        if (!folder.exists() && !folder.mkdirs()) {
            System.out.println("Warning: could not create folder '" + INVOICE_FOLDER + "'");
            return;
        }
        File file = new File(folder, rental.getInvoiceId() + ".txt");
        try (PrintWriter writer = new PrintWriter(new FileWriter(file))) {
            writer.print(invoice);
            System.out.println("Invoice saved to " + INVOICE_FOLDER + "/" + file.getName());
        } catch (IOException e) {
            System.out.println("Warning: could not save invoice: " + e.getMessage());
        }
    }
}
