package com.gaadigo.service;

import com.gaadigo.model.Bike;
import com.gaadigo.model.Car;
import com.gaadigo.model.Customer;
import com.gaadigo.model.FuelType;
import com.gaadigo.model.Truck;

/**
 * WHAT: Preloads 6 vehicles and 2 customers so a demo works immediately.
 *       Used by both the console app (Main) and the web app (WebServer).
 * OOP: Utility class - one static method and a private constructor.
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
}
