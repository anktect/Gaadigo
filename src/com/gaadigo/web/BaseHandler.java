package com.gaadigo.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * WHAT: Shared code for sending an answer back to the browser.
 * OOP: ABSTRACT CLASS that implements the HttpHandler INTERFACE but leaves handle() to its
 *      subclasses (StaticFileHandler, ApiHandler). INHERITANCE lets both reuse send().
 */
public abstract class BaseHandler implements HttpHandler {

    public static final int OK = 200;
    public static final int BAD_REQUEST = 400;
    public static final int FORBIDDEN = 403;
    public static final int NOT_FOUND = 404;
    public static final int METHOD_NOT_ALLOWED = 405;
    public static final int CONFLICT = 409;
    public static final int SERVER_ERROR = 500;

    // Sends bytes with a status code (200, 404, ...) and a content type, then closes the exchange.
    protected void send(HttpExchange exchange, int status, String contentType, byte[] body)
            throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    // Sends a JSON text (used by the API).
    protected void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        send(exchange, status, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
    }

    // Sends plain text (used for "not found" and similar messages).
    protected void sendText(HttpExchange exchange, int status, String text) throws IOException {
        send(exchange, status, "text/plain; charset=utf-8", text.getBytes(StandardCharsets.UTF_8));
    }
}
