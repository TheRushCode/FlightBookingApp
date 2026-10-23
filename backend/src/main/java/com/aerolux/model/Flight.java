package com.aerolux.model;

/**
 * Flight entity class.
 * Demonstrates Encapsulation with private fields and controlled state transitions.
 * Holds assignment flight details along with presentation placeholders.
 */
public class Flight {
    private String code;
    private String airline;
    private String source;
    private String destination;
    private int availableSeats;
    private double baseFare;

    // Presentation-only fields to elevate UI experience
    private String departureTime;
    private String arrivalTime;
    private String duration;

    public Flight(String code, String airline, String source, String destination,
                  int availableSeats, double baseFare) {
        this(code, airline, source, destination, availableSeats, baseFare, "09:00 AM", "11:00 AM", "2h 00m");
    }

    public Flight(String code, String airline, String source, String destination,
                  int availableSeats, double baseFare,
                  String departureTime, String arrivalTime, String duration) {
        this.code = code;
        this.airline = airline;
        this.source = source;
        this.destination = destination;
        this.availableSeats = availableSeats;
        this.baseFare = baseFare;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.duration = duration;
    }

    public String getCode() {
        return code;
    }

    public String getAirline() {
        return airline;
    }

    public String getSource() {
        return source;
    }

    public String getDestination() {
        return destination;
    }

    public int getAvailableSeats() {
        return availableSeats;
    }

    public double getBaseFare() {
        return baseFare;
    }

    public String getDepartureTime() {
        return departureTime;
    }

    public String getArrivalTime() {
        return arrivalTime;
    }

    public String getDuration() {
        return duration;
    }

    /**
     * Checks if requested number of seats are available.
     */
    public boolean hasEnoughSeats(int tickets) {
        return tickets > 0 && tickets <= availableSeats;
    }

    /**
     * Thread-safe seat deduction after validation passes.
     */
    public synchronized boolean reserveSeats(int tickets) {
        if (hasEnoughSeats(tickets)) {
            this.availableSeats -= tickets;
            return true;
        }
        return false;
    }

    /**
     * Converts Flight object to a clean JSON string.
     */
    public String toJson() {
        return "{"
                + "\"code\":\"" + escapeJson(code) + "\","
                + "\"airline\":\"" + escapeJson(airline) + "\","
                + "\"source\":\"" + escapeJson(source) + "\","
                + "\"destination\":\"" + escapeJson(destination) + "\","
                + "\"availableSeats\":" + availableSeats + ","
                + "\"baseFare\":" + baseFare + ","
                + "\"departureTime\":\"" + escapeJson(departureTime) + "\","
                + "\"arrivalTime\":\"" + escapeJson(arrivalTime) + "\","
                + "\"duration\":\"" + escapeJson(duration) + "\""
                + "}";
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
