package com.gaadigo.web;

import com.sun.net.httpserver.HttpExchange;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/**
 * WHAT: Sends the web page files (index.html, style.css, app.js) from the webapp/ folder.
 *       Only these three names are allowed, so no other file on the PC can be read.
 * OOP: INHERITANCE (extends BaseHandler) and OVERRIDING handle() from the HttpHandler interface.
 */
public class StaticFileHandler extends BaseHandler {

    private final File folder;

    public StaticFileHandler(String folderName) {
        this.folder = new File(folderName);
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String fileName;
        String contentType;
        switch (path) {
            case "/":
            case "/index.html":
                fileName = "index.html";
                contentType = "text/html; charset=utf-8";
                break;
            case "/style.css":
                fileName = "style.css";
                contentType = "text/css; charset=utf-8";
                break;
            case "/app.js":
                fileName = "app.js";
                contentType = "text/javascript; charset=utf-8";
                break;
            default:
                sendText(exchange, NOT_FOUND, "Not found: " + path);
                return;
        }
        File file = new File(folder, fileName);
        if (!file.isFile()) {
            sendText(exchange, NOT_FOUND, "Missing file " + file.getPath()
                    + ". Start the server from the project folder.");
            return;
        }
        send(exchange, OK, contentType, Files.readAllBytes(file.toPath()));
    }
}
