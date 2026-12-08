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
 *       On a hosting service such as Render, the PORT environment variable is set: the server
 *       then uses that port and accepts visitors from the internet.
 * OOP: COMPOSITION - the server holds two handler objects. Both are used through the
 *      HttpHandler INTERFACE, so the server does not care which class answers a request.
 */
public class WebServer {

    public static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) {
        // Port: the command-line argument first, then the host's PORT variable, then 8080.
        String hostPort = System.getenv("PORT");
        boolean onHost = hostPort != null && !hostPort.isBlank();
        String portText = null;
        if (args.length > 0) {
            portText = args[0];
        } else if (onHost) {
            portText = hostPort;
        }
        int port = DEFAULT_PORT;
        if (portText != null) {
            try {
                port = Integer.parseInt(portText.trim());
            } catch (NumberFormatException e) {
                System.out.println("'" + portText + "' is not a port number. Using " + DEFAULT_PORT + ".");
            }
        }

        RentalAgency agency = new RentalAgency("GaadiGo");
        DemoData.load(agency);
        DemoData.loadFullFleet(agency);   // 100 more vehicles for the website

        try {
            // On your PC: loopback only, so the site opens on this computer and nowhere else.
            // On a host (PORT is set): all network interfaces, so visitors can reach it.
            InetSocketAddress address;
            if (onHost) {
                address = new InetSocketAddress(port);
            } else {
                address = new InetSocketAddress(InetAddress.getLoopbackAddress(), port);
            }
            HttpServer server = HttpServer.create(address, 0);
            server.createContext("/api/", new ApiHandler(agency));
            server.createContext("/", new StaticFileHandler("webapp"));
            // null executor: requests are handled one at a time, so our lists never clash.
            server.setExecutor(null);
            server.start();
            System.out.println("GaadiGo web app is running.");
            if (onHost) {
                System.out.println("Listening on port " + port + " for visitors.");
            } else {
                System.out.println("Open http://localhost:" + port + " in your browser.");
            }
            System.out.println("Press Ctrl+C here to stop the server.");
        } catch (BindException e) {
            System.out.println("Port " + port + " is already in use. Close the other program,"
                    + " or start with another port, for example: run-web.sh 8081");
        } catch (IOException e) {
            System.out.println("Could not start the web server: " + e.getMessage());
        }
    }
}
