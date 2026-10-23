package com.aerolux.service;

import com.aerolux.model.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Service Layer: FlightBookingService
 * Encapsulates core flight management, booking operations, and thread-safe seat allocation.
 */
public class FlightBookingService {
    private final List<Flight> flights = new ArrayList<>();
    private final List<Booking> bookings = new ArrayList<>();
    private int nextBookingNumber = 1001;

    public FlightBookingService() {
        initializeDefaultFlights();
    }

    /**
     * Initializes the 3 predefined flights from the original assignment.
     */
    private void initializeDefaultFlights() {
        flights.add(new Flight(
                "PN101", "Kiran Air", "Pune", "Delhi", 20, 4000.0,
                "08:30 AM", "10:45 AM", "2h 15m"
        ));
        flights.add(new Flight(
                "MB202", "Sky India", "Mumbai", "Bengaluru", 25, 3500.0,
                "11:15 AM", "01:00 PM", "1h 45m"
        ));
        flights.add(new Flight(
                "PN303", "Air Bharat", "Pune", "Hyderabad", 18, 3000.0,
                "04:45 PM", "06:10 PM", "1h 25m"
        ));
    }

    public synchronized List<Flight> getAllFlights() {
        return Collections.unmodifiableList(new ArrayList<>(flights));
    }

    public synchronized Flight findFlightByCode(String code) {
        if (code == null) return null;
        for (Flight f : flights) {
            if (f.getCode().equalsIgnoreCase(code.trim())) {
                return f;
            }
        }
        return null;
    }

    public synchronized Booking getLatestBooking() {
        if (bookings.isEmpty()) {
            return null;
        }
        return bookings.get(bookings.size() - 1);
    }

    public synchronized List<Booking> getAllBookings() {
        return Collections.unmodifiableList(new ArrayList<>(bookings));
    }

    /**
     * Booking Result Container for clear status reporting
     */
    public static class BookingResult {
        private final boolean success;
        private final String message;
        private final Booking booking;

        public BookingResult(boolean success, String message, Booking booking) {
            this.success = success;
            this.message = message;
            this.booking = booking;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public Booking getBooking() {
            return booking;
        }
    }

    /**
     * Processes booking request with strict assignment validation.
     * Thread-safe to prevent race conditions during seat deduction.
     */
    public synchronized BookingResult processBooking(
            String flightCode,
            String passengerName,
            int age,
            String passengerType,
            int tickets
    ) {
        // 1. Validate Flight Code
        if (flightCode == null || flightCode.trim().isEmpty()) {
            return new BookingResult(false, "Flight code is required.", null);
        }
        Flight flight = findFlightByCode(flightCode);
        if (flight == null) {
            return new BookingResult(false, "Error: Flight code '" + flightCode + "' does not exist.", null);
        }

        // 2. Validate Passenger Name
        if (passengerName == null || passengerName.trim().isEmpty()) {
            return new BookingResult(false, "Error: Passenger name cannot be blank.", null);
        }

        // 3. Validate Passenger Age
        if (age <= 0) {
            return new BookingResult(false, "Error: Age must be greater than 0.", null);
        }

        // 4. Validate Ticket Count
        if (tickets <= 0) {
            return new BookingResult(false, "Error: Number of tickets must be greater than 0.", null);
        }

        // 5. Validate Passenger Type
        if (passengerType == null || 
            (!passengerType.equalsIgnoreCase("Regular") && !passengerType.equalsIgnoreCase("Student"))) {
            return new BookingResult(false, "Error: Passenger type must be Regular or Student.", null);
        }

        // 6. Check Seat Availability
        if (!flight.hasEnoughSeats(tickets)) {
            return new BookingResult(
                    false,
                    "Booking failed: Not enough seats available. (Requested: " + tickets 
                            + ", Remaining: " + flight.getAvailableSeats() + ")",
                    null
            );
        }

        // 7. Polymorphic Passenger Creation (OOP core requirement)
        Passenger passenger;
        if (passengerType.equalsIgnoreCase("Student")) {
            passenger = new StudentPassenger(passengerName.trim(), age);
        } else {
            passenger = new RegularPassenger(passengerName.trim(), age);
        }

        // 8. Deduct Seats & Confirm Booking
        boolean reserved = flight.reserveSeats(tickets);
        if (!reserved) {
            return new BookingResult(false, "Booking failed: Seat reservation could not be completed.", null);
        }

        String bookingId = "BK" + nextBookingNumber++;
        Booking booking = new Booking(bookingId, flight, passenger, tickets);
        bookings.add(booking);

        return new BookingResult(true, "Booking confirmed successfully!", booking);
    }
}
