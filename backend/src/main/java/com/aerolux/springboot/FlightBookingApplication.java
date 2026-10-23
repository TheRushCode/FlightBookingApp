package com.aerolux.springboot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot Application Entrypoint.
 * Used when running via Maven (`mvn spring-boot:run`).
 */
@SpringBootApplication(scanBasePackages = "com.aerolux")
public class FlightBookingApplication {

    public static void main(String[] args) {
        SpringApplication.run(FlightBookingApplication.class, args);
        System.out.println("\n>> AeroLux Spring Boot Application is running!");
        System.out.println(">> Web UI: http://localhost:8080");
    }
}
