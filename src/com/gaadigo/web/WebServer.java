package com.gaadigo.web;

import com.gaadigo.service.DemoData;
import com.gaadigo.service.RentalAgency;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.BindException;
import java.net.InetAddress;
import java.net.InetSocketAddress;

/**
 * WHAT: Starts GaadiGo as a website at http://localhost:8080 using the web server that
 *       comes with the JDK (com.sun.net.httpserver), so nothing extra is installed.
 *       It opens in user mode; the page can switch to admin mode (no login - proof of concept).
 * OOP: COMPOSITION - the server holds two handler objects. Both are used through the
 *      HttpHandler INTERFACE, so the server does not care which class answers a request.
 */
public class WebServer {

    public static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0].trim());
            } catch (NumberFormatException e) {
                System.out.println("'" + args[0] + "' is not a port number. Using " + DEFAULT_PORT + ".");
            }
        }

        RentalAgency agency = new RentalAgency("GaadiGo");
        DemoData.load(agency);
        DemoData.loadFullFleet(agency);   // 100 more vehicles for the website

        try {
            // Loopback address only: the site opens on this computer and nowhere else.
            InetSocketAddress address = new InetSocketAddress(InetAddress.getLoopbackAddress(), port);
            HttpServer server = HttpServer.create(address, 0);
            server.createContext("/api/", new ApiHandler(agency));
            server.createContext("/", new StaticFileHandler("webapp"));
            // null executor: requests are handled one at a time, so our lists never clash.
            server.setExecutor(null);
            server.start();
            System.out.println("GaadiGo web app is running.");
            System.out.println("Open http://localhost:" + port + " in your browser.");
            System.out.println("Press Ctrl+C here to stop the server.");
        } catch (BindException e) {
            System.out.println("Port " + port + " is already in use. Close the other program,"
                    + " or start with another port, for example: run-web.sh 8081");
        } catch (IOException e) {
            System.out.println("Could not start the web server: " + e.getMessage());
        }
    }
}
