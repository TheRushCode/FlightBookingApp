/**
 * AeroLux — Minimal, Ultra-Premium Flight Booking UI
 * Vanilla JavaScript interacting with Java REST Backend
 */

(function () {
    'use strict';

    // Relative API Base: ensures all API calls (/api/flights, /api/bookings) work on the same deployed domain
    const API_BASE = window.location.protocol.startsWith('http') ? '' : 'http://localhost:8080';

    const state = {
        flights: [],
        filteredFlights: [],
        selectedFlight: null,
        latestBooking: null,
        isSubmitting: false,
        backendOnline: false
    };

    // Cache DOM Elements
    const elements = {
        // Nav & Status
        connectionStatus: document.getElementById('connectionStatus'),
        mobileToggle: document.getElementById('mobileToggle'),
        navLinks: document.getElementById('navLinks'),

        // Search Form
        searchForm: document.getElementById('flightSearchForm'),
        searchSource: document.getElementById('searchSource'),
        searchDestination: document.getElementById('searchDestination'),
        searchPassengerType: document.getElementById('searchPassengerType'),
        searchTickets: document.getElementById('searchTickets'),
        searchResetBtn: document.getElementById('searchResetBtn'),
        clearFilterBtn: document.getElementById('clearFilterBtn'),

        // Flight Cards Grid
        flightsGrid: document.getElementById('flightsGrid'),
        flightsCountText: document.getElementById('flightsCountText'),
        emptyFlightsState: document.getElementById('emptyFlightsState'),

        // Booking Modal
        bookingModalOverlay: document.getElementById('bookingModalOverlay'),
        modalCloseBtn: document.getElementById('modalCloseBtn'),
        modalCancelBtn: document.getElementById('modalCancelBtn'),
        modalFlightSummary: document.getElementById('modalFlightSummary'),
        bookingForm: document.getElementById('bookingForm'),
        bookingFlightCode: document.getElementById('bookingFlightCode'),
        passengerName: document.getElementById('passengerName'),
        passengerAge: document.getElementById('passengerAge'),
        bookingTickets: document.getElementById('bookingTickets'),
        modalTicketMinus: document.getElementById('modalTicketMinus'),
        modalTicketPlus: document.getElementById('modalTicketPlus'),
        confirmBookingBtn: document.getElementById('confirmBookingBtn'),
        bookingSpinner: document.getElementById('bookingSpinner'),
        nameError: document.getElementById('nameError'),
        ageError: document.getElementById('ageError'),
        ticketsError: document.getElementById('ticketsError'),

        // Fare Breakdown Preview
        previewBaseFare: document.getElementById('previewBaseFare'),
        previewTicketCount: document.getElementById('previewTicketCount'),
        previewSubtotal: document.getElementById('previewSubtotal'),
        previewDiscountRow: document.getElementById('previewDiscountRow'),
        previewDiscountPercent: document.getElementById('previewDiscountPercent'),
        previewDiscountAmount: document.getElementById('previewDiscountAmount'),
        previewFinalFare: document.getElementById('previewFinalFare'),

        // Confirmation Modal
        confirmationModalOverlay: document.getElementById('confirmationModalOverlay'),
        confirmedBoardingPass: document.getElementById('confirmedBoardingPass'),
        printPassBtn: document.getElementById('printPassBtn'),
        viewInSummaryBtn: document.getElementById('viewInSummaryBtn'),
        bookAnotherBtn: document.getElementById('bookAnotherBtn'),

        // My Booking Section
        bookingSummaryWrapper: document.getElementById('bookingSummaryWrapper'),
        toastContainer: document.getElementById('toastContainer')
    };

    // ==========================================
    // Initialization
    // ==========================================
    document.addEventListener('DOMContentLoaded', () => {
        initEvents();
        checkBackendHealth();
        loadFlights();
        loadLatestBooking();

        // Periodic health check every 20 seconds
        setInterval(checkBackendHealth, 20000);
    });

    function initEvents() {
        // Mobile navigation toggle
        elements.mobileToggle.addEventListener('click', () => {
            elements.navLinks.classList.toggle('mobile-open');
        });

        document.querySelectorAll('.nav-link').forEach(link => {
            link.addEventListener('click', () => {
                elements.navLinks.classList.remove('mobile-open');
            });
        });

        // Search Form Submit & Reset
        elements.searchForm.addEventListener('submit', (e) => {
            e.preventDefault();
            filterFlights();
            document.getElementById('flights').scrollIntoView({ behavior: 'smooth' });
        });

        elements.searchResetBtn.addEventListener('click', resetFilters);
        elements.clearFilterBtn.addEventListener('click', resetFilters);

        // Modal Steppers
        elements.modalTicketMinus.addEventListener('click', () => {
            let val = parseInt(elements.bookingTickets.value, 10) || 1;
            if (val > 1) {
                elements.bookingTickets.value = val - 1;
                updateFarePreview();
            }
        });

        elements.modalTicketPlus.addEventListener('click', () => {
            let val = parseInt(elements.bookingTickets.value, 10) || 1;
            const max = state.selectedFlight ? state.selectedFlight.availableSeats : 10;
            if (val < max) {
                elements.bookingTickets.value = val + 1;
                updateFarePreview();
            } else {
                showToast(`Only ${max} seats available on this flight`, 'error');
            }
        });

        elements.bookingTickets.addEventListener('input', updateFarePreview);

        // Passenger Type radio changes in modal
        document.querySelectorAll('input[name="passengerType"]').forEach(radio => {
            radio.addEventListener('change', updateFarePreview);
        });

        // Modal Close Controls
        elements.modalCloseBtn.addEventListener('click', closeBookingModal);
        elements.modalCancelBtn.addEventListener('click', closeBookingModal);

        elements.bookingModalOverlay.addEventListener('click', (e) => {
            if (e.target === elements.bookingModalOverlay) closeBookingModal();
        });

        elements.confirmationModalOverlay.addEventListener('click', (e) => {
            if (e.target === elements.confirmationModalOverlay) closeConfirmationModal();
        });

        // Booking Submission
        elements.bookingForm.addEventListener('submit', handleBookingSubmit);

        // Confirmation Actions
        elements.printPassBtn.addEventListener('click', () => {
            window.print();
        });

        elements.viewInSummaryBtn.addEventListener('click', () => {
            closeConfirmationModal();
            document.getElementById('my-booking').scrollIntoView({ behavior: 'smooth' });
        });

        elements.bookAnotherBtn.addEventListener('click', () => {
            closeConfirmationModal();
            document.getElementById('flights').scrollIntoView({ behavior: 'smooth' });
        });
    }

    // ==========================================
    // API Communication
    // ==========================================

    async function checkBackendHealth() {
        try {
            const res = await fetch(`${API_BASE}/api/health`, { method: 'GET' });
            if (res.ok) {
                state.backendOnline = true;
                elements.connectionStatus.querySelector('.status-dot').style.backgroundColor = 'var(--state-success)';
                elements.connectionStatus.querySelector('.status-text').textContent = 'Server Online';
            } else {
                setBackendOffline();
            }
        } catch (err) {
            setBackendOffline();
        }
    }

    function setBackendOffline() {
        state.backendOnline = false;
        elements.connectionStatus.querySelector('.status-dot').style.backgroundColor = 'var(--state-error)';
        elements.connectionStatus.querySelector('.status-text').textContent = 'Connecting...';
    }

    async function loadFlights() {
        try {
            const res = await fetch(`${API_BASE}/api/flights`);
            if (!res.ok) throw new Error(`HTTP ${res.status}`);
            const data = await res.json();

            if (data.success && Array.isArray(data.flights)) {
                state.flights = data.flights;
                state.filteredFlights = [...data.flights];
                renderFlightCards();
            } else {
                showToast('Unable to load flight inventory', 'error');
            }
        } catch (err) {
            console.error('Flight fetch error:', err);
            elements.flightsGrid.innerHTML = `
                <div class="empty-state">
                    <h3>Connecting to Java Server...</h3>
                    <p>Make sure <code>.\\run-server.bat</code> is running in your terminal.</p>
                    <button class="btn btn-secondary" onclick="location.reload()">Retry</button>
                </div>
            `;
        }
    }

    async function loadLatestBooking() {
        try {
            const res = await fetch(`${API_BASE}/api/bookings/latest`);
            if (!res.ok) return;
            const data = await res.json();
            if (data.success && data.hasBooking && data.booking) {
                state.latestBooking = data.booking;
                renderLatestBookingSummary(data.booking);
            } else {
                renderEmptyBookingSummary();
            }
        } catch (err) {
            renderEmptyBookingSummary();
        }
    }

    // ==========================================
    // UI Rendering
    // ==========================================

    function renderFlightCards() {
        const flights = state.filteredFlights;
        elements.flightsCountText.textContent = `${flights.length} scheduled route${flights.length === 1 ? '' : 's'} available today`;

        if (flights.length === 0) {
            elements.flightsGrid.innerHTML = '';
            elements.emptyFlightsState.classList.remove('hidden');
            return;
        }

        elements.emptyFlightsState.classList.add('hidden');
        elements.flightsGrid.innerHTML = flights.map(flight => {
            const seats = flight.availableSeats;
            let seatPillClass = '';
            let seatText = `${seats} seats left`;

            if (seats === 0) {
                seatPillClass = 'sold-out';
                seatText = 'Sold Out';
            } else if (seats <= 5) {
                seatPillClass = 'low';
                seatText = `Only ${seats} seats left`;
            }

            return `
                <article class="flight-card" data-code="${escapeHtml(flight.code)}">
                    <div>
                        <div class="card-top">
                            <span class="card-airline">${escapeHtml(flight.airline)}</span>
                            <span class="card-code">${escapeHtml(flight.code)}</span>
                        </div>

                        <div class="card-route">
                            <div class="route-stop">
                                <span class="route-code">${getAirportCode(flight.source)}</span>
                                <span class="route-city">${escapeHtml(flight.source)}</span>
                            </div>

                            <div class="route-line-wrap">
                                <span class="route-duration">${escapeHtml(flight.duration || '2h 15m')}</span>
                                <div class="route-line">
                                    <svg class="route-plane" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M17.8 19.2 16 11l3.5-3.5C21 6 21.5 4 21 3c-1-.5-3 0-4.5 1.5L13 8 4.8 6.2c-.5-.1-.9.1-1.1.5l-.3.5c-.2.5-.1 1 .3 1.3L9 12l-2 3H4l-1 1 3 2 2 3 1-1v-3l3-2 3.5 5.3c.3.4.8.5 1.3.3l.5-.3c.4-.2.6-.6.5-1.1z"/></svg>
                                </div>
                            </div>

                            <div class="route-stop dest">
                                <span class="route-code">${getAirportCode(flight.destination)}</span>
                                <span class="route-city">${escapeHtml(flight.destination)}</span>
                            </div>
                        </div>
                    </div>

                    <div>
                        <div class="card-divider"></div>
                        <div class="card-bottom">
                            <div class="card-fare-block">
                                <span class="card-fare-label">Base Fare</span>
                                <span class="card-fare-val">₹${formatCurrency(flight.baseFare)}</span>
                                <span class="card-seat-pill ${seatPillClass}">● ${seatText}</span>
                            </div>
                            <button class="btn btn-primary btn-card-book btn-book-trigger" 
                                    data-code="${escapeHtml(flight.code)}"
                                    ${seats <= 0 ? 'disabled' : ''}>
                                ${seats <= 0 ? 'Full' : 'Book Flight'}
                            </button>
                        </div>
                    </div>
                </article>
            `;
        }).join('');

        // Attach listeners
        document.querySelectorAll('.btn-book-trigger').forEach(btn => {
            btn.addEventListener('click', (e) => {
                const code = e.currentTarget.getAttribute('data-code');
                openBookingModal(code);
            });
        });
    }

    function renderLatestBookingSummary(booking) {
        if (!booking) {
            renderEmptyBookingSummary();
            return;
        }

        elements.bookingSummaryWrapper.innerHTML = `
            <div class="boarding-pass" style="max-width: 680px; margin: 0 auto;">
                <div class="pass-row-head">
                    <span class="pass-brand">AeroLux Boarding Pass</span>
                    <span class="pass-id">${escapeHtml(booking.bookingId)}</span>
                </div>

                <div class="pass-grid">
                    <div class="pass-col">
                        <span class="pass-col-label">Passenger</span>
                        <span class="pass-col-val">${escapeHtml(booking.passengerName)}</span>
                    </div>
                    <div class="pass-col">
                        <span class="pass-col-label">Type</span>
                        <span class="pass-col-val">${escapeHtml(booking.passengerType)} ${booking.passengerType === 'Student' ? '(10% Off)' : ''}</span>
                    </div>
                    <div class="pass-col">
                        <span class="pass-col-label">Age</span>
                        <span class="pass-col-val">${booking.passengerAge} yrs</span>
                    </div>
                    <div class="pass-col">
                        <span class="pass-col-label">Flight</span>
                        <span class="pass-col-val">${escapeHtml(booking.flight.code)} • ${escapeHtml(booking.flight.airline)}</span>
                    </div>
                    <div class="pass-col">
                        <span class="pass-col-label">Route</span>
                        <span class="pass-col-val">${escapeHtml(booking.flight.source)} ➔ ${escapeHtml(booking.flight.destination)}</span>
                    </div>
                    <div class="pass-col">
                        <span class="pass-col-label">Seats Booked</span>
                        <span class="pass-col-val">${booking.ticketCount}</span>
                    </div>
                </div>

                <div class="pass-dashed-divider"></div>

                <div class="pass-grid" style="margin-bottom: 0;">
                    <div class="pass-col">
                        <span class="pass-col-label">Base / Ticket</span>
                        <span class="pass-col-val">₹${formatCurrency(booking.flight.baseFare)}</span>
                    </div>
                    <div class="pass-col">
                        <span class="pass-col-label">Subtotal</span>
                        <span class="pass-col-val">₹${formatCurrency(booking.subtotal)}</span>
                    </div>
                    <div class="pass-col">
                        <span class="pass-col-label">Discount</span>
                        <span class="pass-col-val" style="color: var(--state-success)">
                            ${booking.discountPercentage > 0 ? `-₹${formatCurrency(booking.discountAmount)} (${booking.discountPercentage}%)` : '₹0.00'}
                        </span>
                    </div>
                </div>

                <div class="pass-dashed-divider"></div>

                <div class="pass-row-foot">
                    <div>
                        <span class="pass-total-label">Final Amount Paid</span>
                        <div class="pass-total-val">₹${formatCurrency(booking.totalFare)}</div>
                    </div>
                    <span class="pass-badge-verified">✓ Verified Java Record</span>
                </div>
            </div>
        `;
    }

    function renderEmptyBookingSummary() {
        elements.bookingSummaryWrapper.innerHTML = `
            <div class="empty-state" style="max-width: 580px; margin: 0 auto;">
                <h3>No Confirmed Booking Found</h3>
                <p>You have not reserved any flights in this session. Book one of our scheduled flights to view your live boarding pass.</p>
                <a href="#flights" class="btn btn-primary" style="margin-top: 8px;">Explore Flights</a>
            </div>
        `;
    }

    // ==========================================
    // Filter Logic
    // ==========================================

    function filterFlights() {
        const source = elements.searchSource.value.trim().toLowerCase();
        const destination = elements.searchDestination.value.trim().toLowerCase();

        state.filteredFlights = state.flights.filter(f => {
            const matchesSource = !source || f.source.toLowerCase() === source;
            const matchesDest = !destination || f.destination.toLowerCase() === destination;
            return matchesSource && matchesDest;
        });

        renderFlightCards();
    }

    function resetFilters() {
        elements.searchSource.value = '';
        elements.searchDestination.value = '';
        elements.searchPassengerType.value = 'Regular';
        elements.searchTickets.value = '1';
        state.filteredFlights = [...state.flights];
        renderFlightCards();
    }

    // ==========================================
    // Booking Modal Handling
    // ==========================================

    function openBookingModal(flightCode) {
        const flight = state.flights.find(f => f.code.toLowerCase() === flightCode.toLowerCase());
        if (!flight) {
            showToast('Flight not found', 'error');
            return;
        }

        if (flight.availableSeats <= 0) {
            showToast('Flight is fully booked.', 'error');
            return;
        }

        state.selectedFlight = flight;
        elements.bookingFlightCode.value = flight.code;

        // Apply hero search preferences if chosen
        const initialType = elements.searchPassengerType.value || 'Regular';
        const radio = document.querySelector(`input[name="passengerType"][value="${initialType}"]`);
        if (radio) radio.checked = true;

        const initialTickets = Math.min(
            parseInt(elements.searchTickets.value, 10) || 1,
            flight.availableSeats
        );
        elements.bookingTickets.value = initialTickets;
        elements.bookingTickets.max = flight.availableSeats;

        // Clean Selected Flight Bar
        elements.modalFlightSummary.innerHTML = `
            <span><strong>${escapeHtml(flight.source)} ➔ ${escapeHtml(flight.destination)}</strong> (${escapeHtml(flight.code)} • ${escapeHtml(flight.airline)})</span>
            <span>Base: <strong>₹${formatCurrency(flight.baseFare)}</strong> | <strong>${flight.availableSeats} seats</strong></span>
        `;

        clearErrors();
        updateFarePreview();

        elements.bookingModalOverlay.classList.remove('hidden');
        elements.passengerName.focus();
    }

    function closeBookingModal() {
        elements.bookingModalOverlay.classList.add('hidden');
        clearErrors();
    }

    function closeConfirmationModal() {
        elements.confirmationModalOverlay.classList.add('hidden');
    }

    function updateFarePreview() {
        if (!state.selectedFlight) return;

        const baseFare = state.selectedFlight.baseFare;
        const tickets = parseInt(elements.bookingTickets.value, 10) || 1;
        const passengerType = document.querySelector('input[name="passengerType"]:checked')?.value || 'Regular';

        const subtotal = baseFare * tickets;
        const discountPercent = passengerType === 'Student' ? 10 : 0;
        const discountAmount = (subtotal * discountPercent) / 100.0;
        const finalFare = subtotal - discountAmount;

        elements.previewBaseFare.textContent = `₹${formatCurrency(baseFare)}`;
        elements.previewTicketCount.textContent = tickets;
        elements.previewSubtotal.textContent = `₹${formatCurrency(subtotal)}`;
        elements.previewDiscountPercent.textContent = `${discountPercent}%`;
        elements.previewDiscountAmount.textContent = `-₹${formatCurrency(discountAmount)}`;
        elements.previewFinalFare.textContent = `₹${formatCurrency(finalFare)}`;

        if (discountPercent > 0) {
            elements.previewDiscountRow.style.display = 'flex';
        } else {
            elements.previewDiscountRow.style.display = 'none';
        }
    }

    function clearErrors() {
        elements.nameError.textContent = '';
        elements.ageError.textContent = '';
        elements.ticketsError.textContent = '';
    }

    // ==========================================
    // Booking Submission & Validation
    // ==========================================

    async function handleBookingSubmit(e) {
        e.preventDefault();
        clearErrors();

        if (state.isSubmitting) return;

        const flightCode = elements.bookingFlightCode.value.trim();
        const name = elements.passengerName.value.trim();
        const age = parseInt(elements.passengerAge.value, 10);
        const tickets = parseInt(elements.bookingTickets.value, 10);
        const passengerType = document.querySelector('input[name="passengerType"]:checked')?.value;

        // Validation
        let hasError = false;

        if (!name) {
            elements.nameError.textContent = 'Passenger name cannot be blank.';
            hasError = true;
        }

        if (isNaN(age) || age <= 0) {
            elements.ageError.textContent = 'Age must be greater than 0.';
            hasError = true;
        }

        if (isNaN(tickets) || tickets <= 0) {
            elements.ticketsError.textContent = 'Please enter at least 1 ticket.';
            hasError = true;
        } else if (state.selectedFlight && tickets > state.selectedFlight.availableSeats) {
            elements.ticketsError.textContent = `Only ${state.selectedFlight.availableSeats} seat(s) remaining.`;
            hasError = true;
        }

        if (hasError) return;

        setSubmitting(true);

        try {
            const payload = {
                flightCode,
                passengerName: name,
                age,
                passengerType,
                tickets
            };

            const response = await fetch(`${API_BASE}/api/bookings`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });

            const data = await response.json();

            if (response.ok && data.success && data.booking) {
                const booking = data.booking;

                // Update local seat count
                const bookedFlight = state.flights.find(f => f.code === booking.flight.code);
                if (bookedFlight) {
                    bookedFlight.availableSeats = booking.flight.availableSeats;
                }

                // Refresh UI
                renderFlightCards();

                // Update My Booking
                state.latestBooking = booking;
                renderLatestBookingSummary(booking);

                // Close booking form, open confirmation
                closeBookingModal();
                showConfirmationModal(booking);

                elements.bookingForm.reset();
                showToast('Booking successfully confirmed!', 'success');
            } else {
                const errMsg = data.message || 'Booking rejected by server.';
                showToast(errMsg, 'error');
                elements.nameError.textContent = errMsg;
            }
        } catch (err) {
            console.error('Submission error:', err);
            showToast('Unable to reach Java backend.', 'error');
        } finally {
            setSubmitting(false);
        }
    }

    function setSubmitting(isSubmitting) {
        state.isSubmitting = isSubmitting;
        elements.confirmBookingBtn.disabled = isSubmitting;
        if (isSubmitting) {
            elements.bookingSpinner.classList.remove('hidden');
            elements.confirmBookingBtn.querySelector('.btn-text').textContent = 'Confirming...';
        } else {
            elements.bookingSpinner.classList.add('hidden');
            elements.confirmBookingBtn.querySelector('.btn-text').textContent = 'Confirm Booking';
        }
    }

    // ==========================================
    // Confirmation Modal
    // ==========================================

    function showConfirmationModal(booking) {
        elements.confirmedBoardingPass.innerHTML = `
            <div class="pass-row-head">
                <span class="pass-brand">AeroLux Boarding Pass</span>
                <span class="pass-id">${escapeHtml(booking.bookingId)}</span>
            </div>

            <div class="pass-grid">
                <div class="pass-col">
                    <span class="pass-col-label">Passenger</span>
                    <span class="pass-col-val">${escapeHtml(booking.passengerName)}</span>
                </div>
                <div class="pass-col">
                    <span class="pass-col-label">Passenger Type</span>
                    <span class="pass-col-val">${escapeHtml(booking.passengerType)} ${booking.passengerType === 'Student' ? '(10% Off)' : ''}</span>
                </div>
                <div class="pass-col">
                    <span class="pass-col-label">Age</span>
                    <span class="pass-col-val">${booking.passengerAge} yrs</span>
                </div>
                <div class="pass-col">
                    <span class="pass-col-label">Flight</span>
                    <span class="pass-col-val">${escapeHtml(booking.flight.code)} • ${escapeHtml(booking.flight.airline)}</span>
                </div>
                <div class="pass-col">
                    <span class="pass-col-label">Route</span>
                    <span class="pass-col-val">${escapeHtml(booking.flight.source)} ➔ ${escapeHtml(booking.flight.destination)}</span>
                </div>
                <div class="pass-col">
                    <span class="pass-col-label">Tickets</span>
                    <span class="pass-col-val">${booking.ticketCount}</span>
                </div>
            </div>

            <div class="pass-dashed-divider"></div>

            <div class="pass-grid" style="margin-bottom: 0;">
                <div class="pass-col">
                    <span class="pass-col-label">Base Fare</span>
                    <span class="pass-col-val">₹${formatCurrency(booking.flight.baseFare)}</span>
                </div>
                <div class="pass-col">
                    <span class="pass-col-label">Subtotal</span>
                    <span class="pass-col-val">₹${formatCurrency(booking.subtotal)}</span>
                </div>
                <div class="pass-col">
                    <span class="pass-col-label">Discount</span>
                    <span class="pass-col-val" style="color: var(--state-success)">
                        ${booking.discountPercentage > 0 ? `-₹${formatCurrency(booking.discountAmount)} (${booking.discountPercentage}%)` : '₹0.00'}
                    </span>
                </div>
            </div>

            <div class="pass-dashed-divider"></div>

            <div class="pass-row-foot">
                <div>
                    <span class="pass-total-label">Final Amount Paid</span>
                    <div class="pass-total-val">₹${formatCurrency(booking.totalFare)}</div>
                </div>
                <span class="pass-badge-verified">✓ Confirmed & Reserved</span>
            </div>
        `;

        elements.confirmationModalOverlay.classList.remove('hidden');
    }

    // ==========================================
    // Toast Notifications
    // ==========================================

    function showToast(message, type = 'info') {
        const toast = document.createElement('div');
        toast.className = `toast toast-${type}`;
        toast.textContent = message;

        elements.toastContainer.appendChild(toast);

        setTimeout(() => {
            toast.style.opacity = '0';
            toast.style.transform = 'translateY(8px)';
            setTimeout(() => toast.remove(), 200);
        }, 3500);
    }

    // ==========================================
    // Utility Helpers
    // ==========================================

    function formatCurrency(val) {
        if (typeof val !== 'number') val = parseFloat(val) || 0;
        return val.toLocaleString('en-IN', {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        });
    }

    function getAirportCode(cityName) {
        if (!cityName) return 'AIR';
        const map = {
            'pune': 'PNQ',
            'delhi': 'DEL',
            'mumbai': 'BOM',
            'bengaluru': 'BLR',
            'bangalore': 'BLR',
            'hyderabad': 'HYD'
        };
        return map[cityName.trim().toLowerCase()] || cityName.substring(0, 3).toUpperCase();
    }

    function escapeHtml(str) {
        if (!str) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

})();
