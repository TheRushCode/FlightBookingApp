package com.aerolux.springboot;

import com.aerolux.model.Booking;
import com.aerolux.model.Flight;
import com.aerolux.service.FlightBookingService;
import com.aerolux.service.FlightBookingService.BookingResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Spring Boot REST Controller.
 * Exposes endpoints for flights and bookings when running in Spring Boot environment.
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class FlightApiController {

    private final FlightBookingService bookingService = new FlightBookingService();

    @GetMapping("/flights")
    public ResponseEntity<Map<String, Object>> getFlights() {
        List<Flight> flights = bookingService.getAllFlights();
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("total", flights.size());
        response.put("flights", flights);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/flights/{code}")
    public ResponseEntity<Map<String, Object>> getFlightByCode(@PathVariable String code) {
        Flight flight = bookingService.findFlightByCode(code);
        Map<String, Object> response = new HashMap<>();
        if (flight == null) {
            response.put("success", false);
            response.put("message", "Flight not found: " + code);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
        response.put("success", true);
        response.put("flight", flight);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/bookings/latest")
    public ResponseEntity<Map<String, Object>> getLatestBooking() {
        Booking latest = bookingService.getLatestBooking();
        Map<String, Object> response = new HashMap<>();
        if (latest == null) {
            response.put("success", false);
            response.put("hasBooking", false);
            response.put("message", "No confirmed booking exists yet.");
            return ResponseEntity.ok(response);
        }
        response.put("success", true);
        response.put("hasBooking", true);
        response.put("booking", latest);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/bookings")
    public ResponseEntity<Map<String, Object>> createBooking(@RequestBody Map<String, Object> payload) {
        String flightCode = payload.get("flightCode") != null ? payload.get("flightCode").toString() : null;
        String passengerName = payload.get("passengerName") != null ? payload.get("passengerName").toString() : null;
        String passengerType = payload.get("passengerType") != null ? payload.get("passengerType").toString() : null;

        int age = -1;
        if (payload.get("age") != null) {
            try {
                age = Integer.parseInt(payload.get("age").toString());
            } catch (NumberFormatException ignored) {}
        }

        int tickets = 1;
        if (payload.get("tickets") != null) {
            try {
                tickets = Integer.parseInt(payload.get("tickets").toString());
            } catch (NumberFormatException ignored) {}
        }

        BookingResult result = bookingService.processBooking(flightCode, passengerName, age, passengerType, tickets);
        Map<String, Object> response = new HashMap<>();

        if (result.isSuccess()) {
            response.put("success", true);
            response.put("message", result.getMessage());
            response.put("booking", result.getBooking());
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } else {
            response.put("success", false);
            response.put("message", result.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }
    }
}
