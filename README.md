# ✈️ AeroLux — Premium Flight Booking Web Application
### Core Java OOP Project Refactored into a Commercial Web Experience

![Java 21](https://img.shields.io/badge/Java-21_LTS-orange.svg)
![Architecture](https://img.shields.io/badge/Architecture-Java_OOP_%2B_REST_API-blue.svg)
![Frontend](https://img.shields.io/badge/Frontend-HTML5_%2F_CSS3_%2F_Vanilla_JS-purple.svg)
![Dependencies](https://img.shields.io/badge/Dependencies-Zero_External_JARs-success.svg)

---

## 1. Executive Summary

**AeroLux** is an executive-tier, full-stack flight reservation platform engineered by transforming an existing console-based Java application (`FlightBookingApp.java`) into a commercial-grade web application.

The project strictly preserves the original college assignment requirements:
- **Abstract Base Class**: `Passenger`
- **Subclasses**: `RegularPassenger` (0% discount) & `StudentPassenger` (10% discount)
- **Flight Entity**: `Flight` with seat validation & thread-safe deductions
- **3 Predefined Flights**:
  1. `PN101` — Kiran Air (Pune ➔ Delhi, ₹4,000, 20 seats)
  2. `MB202` — Sky India (Mumbai ➔ Bengaluru, ₹3,500, 25 seats)
  3. `PN303` — Air Bharat (Pune ➔ Hyderabad, ₹3,000, 18 seats)
- **Reservation Engine**: Java backend is the **sole source of truth** for fare calculations, student discounts, seat allocations, and booking ID generation.

---

## 2. System Architecture

```
                                  +----------------------------------------------------+
                                  |            AeroLux Client (Browser)                |
                                  |  HTML5 • Vanilla JS (Fetch API) • Minimal Luxury Design System |
                                  +-------------------------+--------------------------+
                                                            |
                                      REST JSON HTTP (Port 8080)
                                                            |
                                  +-------------------------v--------------------------+
                                  |         AeroLux Java 21 Web Server                 |
                                  |   (com.sun.net.httpserver.HttpServer)              |
                                  +-------------------------+--------------------------+
                                                            |
                                  +-------------------------v--------------------------+
                                  |             FlightBookingService                   |
                                  |      - Validates passenger details & seats         |
                                  |      - In-Memory Concurrent Collections            |
                                  +------------+---------------------------+-----------+
                                               |                           |
                       +-----------------------v-------+       +-----------v-----------+
                       |           Passenger           |       |        Flight         |
                       |       (Abstract Class)        |       | - availableSeats      |
                       +---------------+---------------+       | - baseFare            |
                                       ^                       | - reserveSeats()      |
                                       |                       +-----------------------+
                      +----------------+----------------+
                      |                                 |
           +----------+-----------+          +----------+-----------+
           |   RegularPassenger   |          |   StudentPassenger   |
           |   (0% Concession)    |          |   (10% Concession)   |
           +----------------------+          +----------------------+
```

### Why a Zero-Dependency Java Standard Server?
In viva and college lab evaluations, machines often lack Maven installations, specific IDE plugins, or unrestricted internet access. 
- AeroLux leverages the JDK standard library (`com.sun.net.httpserver.HttpServer`), which compiles with standard `javac` and starts in **under 1 second** on **any** machine with Java installed.
- For modern enterprise compatibility, a standard **`pom.xml`** and Spring Boot controller are also included.

---

## 3. Java OOP Concepts Guide (Viva & Practical Q&A)

| OOP Principle | Class / Implementation | How It Works & Viva Explanation |
| :--- | :--- | :--- |
| **1. Abstraction** | [`Passenger.java`](file:///a:/kiran%20academy/231026/backend/src/main/java/com/aerolux/model/Passenger.java) | `Passenger` is an abstract base class with `public abstract double getDiscountPercentage()`. It defines the contract without exposing the specific arithmetic of each passenger category. |
| **2. Inheritance** | [`RegularPassenger.java`](file:///a:/kiran%20academy/231026/backend/src/main/java/com/aerolux/model/RegularPassenger.java)<br>[`StudentPassenger.java`](file:///a:/kiran%20academy/231026/backend/src/main/java/com/aerolux/model/StudentPassenger.java) | Both classes extend `Passenger` via `extends`. They inherit passenger fields (`name`, `age`) and methods while providing clean specialization. |
| **3. Polymorphism** | [`Booking.java`](file:///a:/kiran%20academy/231026/backend/src/main/java/com/aerolux/model/Booking.java) & [`FlightBookingService.java`](file:///a:/kiran%20academy/231026/backend/src/main/java/com/aerolux/service/FlightBookingService.java) | Dynamic method dispatch: `passenger.getDiscountPercentage()` is evaluated at runtime based on the instantiated object (`RegularPassenger` returns `0.0`, `StudentPassenger` returns `10.0`). |
| **4. Encapsulation** | [`Flight.java`](file:///a:/kiran%20academy/231026/backend/src/main/java/com/aerolux/model/Flight.java) | All fields (`availableSeats`, `baseFare`, `code`) are `private`. Seats can only be decremented via the thread-safe `synchronized reserveSeats(int tickets)` method, safeguarding inventory integrity. |

---

## 4. How to Run & Deploy the Application

### Option A: Docker (Production & Render Testing)

Build the lightweight multi-stage Docker image:
```bash
docker build -t aerolux-flight-booking .
```

Run the container locally:
```bash
docker run --rm -p 8080:8080 -e PORT=8080 aerolux-flight-booking
```

Open your browser at **`http://localhost:8080`**.

---

### Option B: Deploying on Render (Step-by-Step)

Render builds and runs the application using the root `Dockerfile` and assigns a public HTTPS URL.

1. **Push your repository** to GitHub:
   ```bash
   git add .
   git commit -m "Configure Dockerfile and Render deployment"
   git push origin main
   ```
2. Log in to [Render Dashboard](https://dashboard.render.com).
3. Click **New +** ➔ **Web Service**.
4. Select **Build and deploy from a Git repository** and connect:
   `https://github.com/TheRushCode/FlightBookingApp`
5. Configure the service settings:
   - **Name**: `aerolux-flight-booking` (or your choice)
   - **Region**: Closest to you (e.g., Singapore, Frankfurt, Oregon)
   - **Branch**: `main`
   - **Runtime**: **Docker** (Render will automatically detect the root `Dockerfile`)
   - **Instance Type**: **Free**
6. Click **Deploy Web Service**.
7. Render will build the multi-stage image, allocate a dynamic `PORT`, and launch the container.
8. Once deployment is live, your app is accessible at:
   👉 **`https://<your-service-name>.onrender.com`**

---

### Option C: One-Click Runner (Windows)
Double-click `run-server.bat` in the project root:
```cmd
.\run-server.bat
```

---

### Option D: Terminal (Pure Java 21)
Open PowerShell or Command Prompt in the project folder and run:
```powershell
# 1. Compile all Java backend classes into the 'out' directory
javac -encoding UTF-8 -d out backend/src/main/java/com/aerolux/model/*.java backend/src/main/java/com/aerolux/service/*.java backend/src/main/java/com/aerolux/server/*.java

# 2. Launch the AeroLux Web & API Server (reads PORT env var or defaults to 8080)
java -cp out com.aerolux.server.AeroLuxHttpServer 8080
```

---

### Option E: Maven / Spring Boot (If Maven is installed)
```bash
cd backend
mvn spring-boot:run
```

---

## 5. Known Limitations & Architecture Notes

- **In-Memory Storage**: Per the assignment specification, flight inventories and bookings are maintained in memory within `FlightBookingService`. When the Docker container restarts or Render spins down the free instance during inactivity, data resets to the original 3 predefined flights.
- **Single Public URL**: Both the HTML/CSS/JS frontend and REST API are served from the same container on the same port, completely eliminating CORS issues and cross-origin configuration.


## 6. REST API Documentation

Base URL: `http://localhost:8080`

### 1. Retrieve Available Flights
- **Endpoint**: `GET /api/flights`
- **Description**: Returns all 3 predefined flights with remaining seats and pricing.
- **Sample Response (200 OK)**:
```json
{
  "success": true,
  "total": 3,
  "flights": [
    {
      "code": "PN101",
      "airline": "Kiran Air",
      "source": "Pune",
      "destination": "Delhi",
      "availableSeats": 20,
      "baseFare": 4000.0,
      "departureTime": "08:30 AM",
      "arrivalTime": "10:45 AM",
      "duration": "2h 15m"
    },
    {
      "code": "MB202",
      "airline": "Sky India",
      "source": "Mumbai",
      "destination": "Bengaluru",
      "availableSeats": 25,
      "baseFare": 3500.0,
      "departureTime": "11:15 AM",
      "arrivalTime": "01:00 PM",
      "duration": "1h 45m"
    },
    {
      "code": "PN303",
      "airline": "Air Bharat",
      "source": "Pune",
      "destination": "Hyderabad",
      "availableSeats": 18,
      "baseFare": 3000.0,
      "departureTime": "04:45 PM",
      "arrivalTime": "06:10 PM",
      "duration": "1h 25m"
    }
  ]
}
```

---

### 2. Create Flight Booking
- **Endpoint**: `POST /api/bookings`
- **Headers**: `Content-Type: application/json`
- **Request Body**:
```json
{
  "flightCode": "PN101",
  "passengerName": "Priya Sharma",
  "age": 21,
  "passengerType": "Student",
  "tickets": 1
}
```
- **Success Response (201 Created)**:
```json
{
  "success": true,
  "message": "Booking confirmed successfully!",
  "booking": {
    "bookingId": "BK1001",
    "flight": {
      "code": "PN101",
      "airline": "Kiran Air",
      "source": "Pune",
      "destination": "Delhi",
      "availableSeats": 19,
      "baseFare": 4000.0
    },
    "passengerName": "Priya Sharma",
    "passengerAge": 21,
    "passengerType": "Student",
    "ticketCount": 1,
    "baseFare": 4000.0,
    "subtotal": 4000.0,
    "discountPercentage": 10.0,
    "discountAmount": 400.0,
    "totalFare": 3600.0,
    "remainingSeats": 19,
    "bookingTimestamp": "23 Oct 2026, 11:30 PM"
  }
}
```
- **Validation Failure Response (400 Bad Request)**:
```json
{
  "success": false,
  "message": "Booking failed: Not enough seats available. (Requested: 50, Remaining: 19)"
}
```

---

### 3. Retrieve Latest Booking
- **Endpoint**: `GET /api/bookings/latest`
- **Description**: Returns the most recent confirmed booking boarding pass.
- **Sample Response (200 OK)**:
```json
{
  "success": true,
  "hasBooking": true,
  "booking": {
    "bookingId": "BK1001",
    "passengerName": "Priya Sharma",
    "passengerType": "Student",
    "totalFare": 3600.0
  }
}
```

---

### 4. Health Check
- **Endpoint**: `GET /api/health`
- **Sample Response (200 OK)**:
```json
{
  "status": "UP",
  "application": "AeroLux Flight Booking System",
  "version": "2.0"
}
```

---

## 7. Verification and Manual Testing Steps

| Test # | Test Scenario | Steps to Execute | Expected Result |
| :---: | :--- | :--- | :--- |
| **1** | **Load Inventory** | Open `http://localhost:8080` in browser. | All 3 flights (`PN101`, `MB202`, `PN303`) render with badges, remaining seats, and correct fares. |
| **2** | **Regular Passenger Booking** | Click "Book Flight" on `PN101`, enter Name: "Rahul", Age: 28, select "Regular", 2 tickets. | Subtotal = ₹8,000, Discount = 0%, Final Fare = ₹8,000. Seats decrease from 20 to 18. Booking ID `BK1001` issued. |
| **3** | **Student Passenger Booking** | Click "Book Flight" on `PN101`, enter Name: "Aarav", Age: 20, select "Student", 1 ticket. | Subtotal = ₹4,000, 10% Discount = ₹400, Final Fare = ₹3,600. Seats decrease to 17. Booking ID `BK1002` issued. |
| **4** | **Input Validation: Blank Name** | Try booking with an empty passenger name. | Frontend and backend reject with: *"Passenger name cannot be blank."* No seats deducted. |
| **5** | **Input Validation: Invalid Age** | Try booking with Age = 0 or -5. | Frontend and backend reject with: *"Age must be greater than 0."* No seats deducted. |
| **6** | **Seat Limit Validation** | Try booking 50 tickets on `PN303` (18 seats available). | Rejected with: *"Booking failed: Not enough seats available."* Seats remain 18. |
| **7** | **Latest Booking Summary** | Navigate to `#my-booking` section. | Displays the official boarding pass of the latest confirmed booking with matching details. |
| **8** | **Print Ticket Feature** | Click "Print Ticket" in the confirmation modal. | Clean browser print dialog displays the isolated boarding pass without navigation or backgrounds. |
| **9** | **Route Search Filter** | Select Origin "Pune" and Destination "Delhi" in hero search bar. | Displays only `PN101`. Empty state appears if an invalid combination is chosen. |
| **10** | **Mobile Responsiveness** | Resize browser window to mobile width (<768px). | Mobile hamburger menu toggles, search grid stacks, and modal fits gracefully. |

---

## 8. Project Directory Structure

```text
FlightBookingApp/
├── Dockerfile                        <-- Production multi-stage Docker build for Render
├── .dockerignore                     <-- Excludes git, target, out, and temporary files
├── .gitignore                        <-- Git ignore rules for build artifacts
├── FlightBookingApp.java             <-- Original assignment console application (Preserved)
├── run-server.bat                    <-- 1-Click Windows execution script
├── README.md                         <-- Complete documentation & deployment guide
├── backend/
│   ├── pom.xml                       <-- Maven configuration for Spring Boot
│   └── src/main/
│       ├── java/com/aerolux/
│       │   ├── model/
│       │   │   ├── Passenger.java          (Abstract Base Class)
│       │   │   ├── RegularPassenger.java   (0% discount)
│       │   │   ├── StudentPassenger.java   (10% discount)
│       │   │   ├── Flight.java             (Flight entity & synchronized seats)
│       │   │   └── Booking.java            (Calculations & ticket generation)
│       │   ├── service/
│       │   │   └── FlightBookingService.java (Business logic & validation)
│       │   ├── server/
│       │   │   └── AeroLuxHttpServer.java    (Zero-dependency Java 21 REST server, 0.0.0.0 & PORT support)
│       │   └── springboot/
│       │       ├── FlightApiController.java       (Spring REST controller)
│       │       └── FlightBookingApplication.java  (Spring Boot entrypoint)
│       └── resources/
│           └── application.properties
└── frontend/
    ├── index.html                    <-- Semantic HTML5 luxury interface
    ├── css/
    │   └── style.css                 <-- Minimal ultra-premium design system (Navy & Champagne)
    └── js/
        └── app.js                    <-- Vanilla JS Fetch client with relative API routing
```

---

## 9. Original Console App Compatibility

The original file [`FlightBookingApp.java`](file:///a:/kiran%20academy/231026/FlightBookingApp.java) is retained unchanged in the root directory. If an examiner requests to see the original console version, it can still be executed anytime:
```powershell
javac FlightBookingApp.java
java FlightBookingApp
```
