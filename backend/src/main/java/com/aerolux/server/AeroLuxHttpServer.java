package com.aerolux.server;

import com.aerolux.model.Booking;
import com.aerolux.model.Flight;
import com.aerolux.service.FlightBookingService;
import com.aerolux.service.FlightBookingService.BookingResult;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AeroLux Pure Java Web & REST API Server.
 * Built with standard JDK library (com.sun.net.httpserver.HttpServer).
 * Zero external JARs required! Instant compile and run on Java 21.
 * Serves both the RESTful API and the static frontend assets.
 */
public class AeroLuxHttpServer {
    private static final int DEFAULT_PORT = 8080;
    private final FlightBookingService bookingService;
    private final Path frontendPath;
    private HttpServer server;

    public AeroLuxHttpServer(FlightBookingService service, Path frontendPath) {
        this.bookingService = service;
        this.frontendPath = frontendPath;
    }

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        
        // Priority 1: Check PORT environment variable (standard for Render, Heroku, Cloud Run)
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.trim().isEmpty()) {
            try {
                port = Integer.parseInt(envPort.trim());
                System.out.println("Configuring port from PORT environment variable: " + port);
            } catch (NumberFormatException e) {
                System.err.println("Invalid PORT env var ('" + envPort + "'), using default: " + DEFAULT_PORT);
            }
        } else if (args.length > 0) {
            // Priority 2: Command line argument
            try {
                port = Integer.parseInt(args[0]);
                System.out.println("Configuring port from command line argument: " + port);
            } catch (NumberFormatException ignored) {}
        }

        // Locate frontend directory: check FRONTEND_PATH env, then ./frontend, then ../frontend
        String envFrontend = System.getenv("FRONTEND_PATH");
        Path frontendDir;
        if (envFrontend != null && !envFrontend.trim().isEmpty()) {
            frontendDir = Paths.get(envFrontend.trim()).toAbsolutePath().normalize();
        } else {
            frontendDir = Paths.get("frontend").toAbsolutePath().normalize();
            if (!Files.exists(frontendDir)) {
                Path parentFrontend = Paths.get("..", "frontend").toAbsolutePath().normalize();
                if (Files.exists(parentFrontend)) {
                    frontendDir = parentFrontend;
                }
            }
        }

        System.out.println("==================================================");
        System.out.println("   AEROLUX PREMIUM FLIGHT BOOKING SERVER");
        System.out.println("   Java 21 Pure Standard Library REST & Web Server");
        System.out.println("==================================================");
        System.out.println("Host binding:       0.0.0.0 (All interfaces)");
        System.out.println("Port:               " + port);
        System.out.println("Frontend directory: " + frontendDir);

        FlightBookingService service = new FlightBookingService();
        AeroLuxHttpServer appServer = new AeroLuxHttpServer(service, frontendDir);
        try {
            appServer.start(port);
            System.out.println("\n>> Server successfully started!");
            System.out.println(">> Web UI & API available at: http://0.0.0.0:" + port);
            System.out.println(">> Local URL:                 http://localhost:" + port);
            System.out.println(">> Endpoints available:");
            System.out.println("     GET  /api/health");
            System.out.println("     GET  /api/flights");
            System.out.println("     GET  /api/bookings/latest");
            System.out.println("     POST /api/bookings");
            System.out.println("==================================================");
        } catch (IOException e) {
            System.err.println("FATAL: Failed to start server on port " + port + ": " + e.getMessage());
            System.exit(1);
        }
    }

    public void start(int port) throws IOException {
        // Explicitly bind to 0.0.0.0 to accept container / public traffic
        server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor()); // Java 21 Virtual Threads

        // API Contexts
        server.createContext("/api/flights", new FlightsHandler());
        server.createContext("/api/bookings", new BookingsHandler());
        server.createContext("/api/health", new HealthHandler());

        // Static Files Handler (Root context)
        server.createContext("/", new StaticFileHandler(frontendPath));

        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    // ==========================================
    // API HANDLERS
    // ==========================================

    private class FlightsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            String method = exchange.getRequestMethod();

            if ("OPTIONS".equalsIgnoreCase(method)) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!"GET".equalsIgnoreCase(method)) {
                sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }

            String path = exchange.getRequestURI().getPath();
            // Check if specific flight requested: /api/flights/{code}
            if (path.startsWith("/api/flights/") && path.length() > "/api/flights/".length()) {
                String code = path.substring("/api/flights/".length()).trim();
                Flight flight = bookingService.findFlightByCode(code);
                if (flight == null) {
                    sendJsonResponse(exchange, 404, "{\"success\":false,\"message\":\"Flight not found: " + escapeJson(code) + "\"}");
                } else {
                    sendJsonResponse(exchange, 200, "{\"success\":true,\"flight\":" + flight.toJson() + "}");
                }
                return;
            }

            // Return all flights
            List<Flight> flights = bookingService.getAllFlights();
            StringBuilder sb = new StringBuilder();
            sb.append("{\"success\":true,\"total\":").append(flights.size()).append(",\"flights\":[");
            for (int i = 0; i < flights.size(); i++) {
                sb.append(flights.get(i).toJson());
                if (i < flights.size() - 1) sb.append(",");
            }
            sb.append("]}");

            sendJsonResponse(exchange, 200, sb.toString());
        }
    }

    private class BookingsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            String method = exchange.getRequestMethod();

            if ("OPTIONS".equalsIgnoreCase(method)) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();

            // Handle GET /api/bookings/latest
            if ("GET".equalsIgnoreCase(method) && path.endsWith("/latest")) {
                Booking latest = bookingService.getLatestBooking();
                if (latest == null) {
                    sendJsonResponse(exchange, 200, "{\"success\":false,\"message\":\"No confirmed booking exists yet.\",\"hasBooking\":false}");
                } else {
                    sendJsonResponse(exchange, 200, "{\"success\":true,\"hasBooking\":true,\"booking\":" + latest.toJson() + "}");
                }
                return;
            }

            // Handle GET /api/bookings (all bookings)
            if ("GET".equalsIgnoreCase(method)) {
                List<Booking> list = bookingService.getAllBookings();
                StringBuilder sb = new StringBuilder();
                sb.append("{\"success\":true,\"total\":").append(list.size()).append(",\"bookings\":[");
                for (int i = 0; i < list.size(); i++) {
                    sb.append(list.get(i).toJson());
                    if (i < list.size() - 1) sb.append(",");
                }
                sb.append("]}");
                sendJsonResponse(exchange, 200, sb.toString());
                return;
            }

            // Handle POST /api/bookings
            if ("POST".equalsIgnoreCase(method)) {
                String requestBody = readBody(exchange);
                Map<String, String> jsonMap = parseSimpleJson(requestBody);

                String flightCode = jsonMap.get("flightCode");
                String passengerName = jsonMap.get("passengerName");
                String passengerType = jsonMap.get("passengerType");

                int age = -1;
                try {
                    if (jsonMap.containsKey("age")) {
                        age = Integer.parseInt(jsonMap.get("age").trim());
                    }
                } catch (NumberFormatException ignored) {}

                int tickets = 1; // default to 1 if not specified
                try {
                    if (jsonMap.containsKey("tickets")) {
                        tickets = Integer.parseInt(jsonMap.get("tickets").trim());
                    }
                } catch (NumberFormatException ignored) {}

                BookingResult result = bookingService.processBooking(flightCode, passengerName, age, passengerType, tickets);

                if (result.isSuccess()) {
                    String json = "{"
                            + "\"success\":true,"
                            + "\"message\":\"" + escapeJson(result.getMessage()) + "\","
                            + "\"booking\":" + result.getBooking().toJson()
                            + "}";
                    sendJsonResponse(exchange, 201, json);
                } else {
                    String json = "{"
                            + "\"success\":false,"
                            + "\"message\":\"" + escapeJson(result.getMessage()) + "\""
                            + "}";
                    sendJsonResponse(exchange, 400, json);
                }
                return;
            }

            sendJsonResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
        }
    }

    private class HealthHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);
            sendJsonResponse(exchange, 200, "{\"status\":\"UP\",\"application\":\"AeroLux Flight Booking System\",\"version\":\"2.0\"}");
        }
    }

    // ==========================================
    // STATIC FILE HANDLER
    // ==========================================

    private class StaticFileHandler implements HttpHandler {
        private final Path baseDir;

        public StaticFileHandler(Path baseDir) {
            this.baseDir = baseDir;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            if (!"GET".equalsIgnoreCase(method) && !"HEAD".equalsIgnoreCase(method)) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            String rawPath = exchange.getRequestURI().getPath();
            String path = URLDecoder.decode(rawPath, StandardCharsets.UTF_8);

            if (path.isEmpty() || "/".equals(path)) {
                path = "/index.html";
            }

            // Prevent path traversal
            Path targetFile = baseDir.resolve(path.substring(1)).normalize();
            if (!targetFile.startsWith(baseDir) || !Files.exists(targetFile) || Files.isDirectory(targetFile)) {
                // If requesting html or route, fallback to index.html
                Path indexFile = baseDir.resolve("index.html");
                if (Files.exists(indexFile)) {
                    serveFile(exchange, indexFile, "text/html; charset=UTF-8");
                    return;
                }
                byte[] notFound = "<h1>404 Not Found</h1><p>Resource not found.</p>".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(404, notFound.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(notFound);
                }
                return;
            }

            String contentType = determineContentType(targetFile.getFileName().toString());
            serveFile(exchange, targetFile, contentType);
        }

        private void serveFile(HttpExchange exchange, Path file, String contentType) throws IOException {
            byte[] fileBytes = Files.readAllBytes(file);
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.getResponseHeaders().set("Cache-Control", "no-cache, must-revalidate");
            exchange.sendResponseHeaders(200, fileBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(fileBytes);
            }
        }

        private String determineContentType(String fileName) {
            String lower = fileName.toLowerCase();
            if (lower.endsWith(".html") || lower.endsWith(".htm")) return "text/html; charset=UTF-8";
            if (lower.endsWith(".css")) return "text/css; charset=UTF-8";
            if (lower.endsWith(".js")) return "application/javascript; charset=UTF-8";
            if (lower.endsWith(".json")) return "application/json; charset=UTF-8";
            if (lower.endsWith(".svg")) return "image/svg+xml";
            if (lower.endsWith(".png")) return "image/png";
            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
            if (lower.endsWith(".ico")) return "image/x-icon";
            if (lower.endsWith(".woff2")) return "font/woff2";
            if (lower.endsWith(".woff")) return "font/woff";
            return "application/octet-stream";
        }
    }

    // ==========================================
    // UTILITIES
    // ==========================================

    private static void addCorsHeaders(HttpExchange exchange) {
        Headers headers = exchange.getResponseHeaders();
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        headers.set("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    private static void sendJsonResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[2048];
            int read;
            while ((read = is.read(buf)) != -1) {
                baos.write(buf, 0, read);
            }
            return baos.toString(StandardCharsets.UTF_8);
        }
    }

    /**
     * Lightweight JSON parser for standard key-value inputs without third-party dependencies.
     */
    private static Map<String, String> parseSimpleJson(String json) {
        Map<String, String> map = new HashMap<>();
        if (json == null || json.trim().isEmpty()) return map;

        // Pattern matches: "key"\s*:\s*("([^"]*)"|(\d+)|(true|false)|null)
        Pattern pattern = Pattern.compile("\"([a-zA-Z0-9_]+)\"\\s*:\\s*(?:\"([^\"]*)\"|([0-9.]+)|(true|false)|(null))");
        Matcher matcher = pattern.matcher(json);
        while (matcher.find()) {
            String key = matcher.group(1);
            String strVal = matcher.group(2);
            String numVal = matcher.group(3);
            String boolVal = matcher.group(4);

            if (strVal != null) {
                map.put(key, strVal);
            } else if (numVal != null) {
                map.put(key, numVal);
            } else if (boolVal != null) {
                map.put(key, boolVal);
            }
        }
        return map;
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
