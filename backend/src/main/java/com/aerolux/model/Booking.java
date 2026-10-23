package com.aerolux.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Booking entity class.
 * Calculates subtotal, discount based on passenger type polymorphism,
 * and final payable total fare.
 */
public class Booking {
    private String bookingId;
    private Flight flight;
    private Passenger passenger;
    private int ticketCount;
    private double subtotal;
    private double discount;
    private double totalFare;
    private String bookingTimestamp;

    public Booking(String bookingId, Flight flight, Passenger passenger, int ticketCount) {
        this.bookingId = bookingId;
        this.flight = flight;
        this.passenger = passenger;
        this.ticketCount = ticketCount;

        // Core business logic from original assignment
        this.subtotal = flight.getBaseFare() * ticketCount;
        this.discount = subtotal * passenger.getDiscountPercentage() / 100.0;
        this.totalFare = subtotal - discount;
        this.bookingTimestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"));
    }

    public String getBookingId() {
        return bookingId;
    }

    public Flight getFlight() {
        return flight;
    }

    public Passenger getPassenger() {
        return passenger;
    }

    public int getTicketCount() {
        return ticketCount;
    }

    public double getSubtotal() {
        return subtotal;
    }

    public double getDiscount() {
        return discount;
    }

    public double getTotalFare() {
        return totalFare;
    }

    public String getBookingTimestamp() {
        return bookingTimestamp;
    }

    /**
     * Converts Booking object to JSON string.
     */
    public String toJson() {
        return "{"
                + "\"bookingId\":\"" + escapeJson(bookingId) + "\","
                + "\"flight\":" + flight.toJson() + ","
                + "\"passengerName\":\"" + escapeJson(passenger.getName()) + "\","
                + "\"passengerAge\":" + passenger.getAge() + ","
                + "\"passengerType\":\"" + escapeJson(passenger.getPassengerType()) + "\","
                + "\"ticketCount\":" + ticketCount + ","
                + "\"baseFare\":" + flight.getBaseFare() + ","
                + "\"subtotal\":" + subtotal + ","
                + "\"discountPercentage\":" + passenger.getDiscountPercentage() + ","
                + "\"discountAmount\":" + discount + ","
                + "\"totalFare\":" + totalFare + ","
                + "\"remainingSeats\":" + flight.getAvailableSeats() + ","
                + "\"bookingTimestamp\":\"" + escapeJson(bookingTimestamp) + "\""
                + "}";
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
