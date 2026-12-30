package com.hotel.service;

import com.hotel.enums.ReservationStatus;
import com.hotel.enums.RoomCategory;
import com.hotel.enums.RoomStatus;
import com.hotel.enums.Season;
import com.hotel.exceptions.DuplicateReservationException;
import com.hotel.exceptions.InvalidBookingDateException;
import com.hotel.exceptions.ReservationNotFoundException;
import com.hotel.exceptions.RoomUnavailableException;
import com.hotel.model.Bill;
import com.hotel.model.Customer;
import com.hotel.model.Hotel;
import com.hotel.model.IssueReport;
import com.hotel.model.Reservation;
import com.hotel.model.Room;
import com.hotel.model.ServiceCharge;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread-safe manager implementing all hotel reservation, check-in, check-out, and billing operations.
 */
public class HotelReservationManager implements ReservationOperations {
    private final Hotel hotel;
    private final Map<String, Customer> customers = new LinkedHashMap<>();
    private final Map<String, Reservation> reservations = new LinkedHashMap<>();
    private final Map<String, IssueReport> issues = new LinkedHashMap<>();
    private final AtomicInteger customerSequence = new AtomicInteger(100);
    private final AtomicInteger bookingSequence = new AtomicInteger(1000);
    private final AtomicInteger billSequence = new AtomicInteger(5000);
    private final AtomicInteger issueSequence = new AtomicInteger(1000);
    private final Object bookingLock = new Object();

    public HotelReservationManager(Hotel hotel) {
        this.hotel = hotel;
    }

    public Hotel getHotel() {
        return hotel;
    }

    @Override
    public Customer registerCustomer(String fullName, String idType, String idNumber, String phone, String email) {
        synchronized (bookingLock) {
            String customerId = "CUST-" + customerSequence.incrementAndGet();
            Customer customer = new Customer(customerId, fullName, idType, idNumber, phone, email);
            customers.put(customerId, customer);
            return customer;
        }
    }

    public List<Customer> getAllCustomers() {
        synchronized (bookingLock) {
            return Collections.unmodifiableList(new ArrayList<>(customers.values()));
        }
    }

    public Customer getCustomer(String customerId) throws ReservationNotFoundException {
        synchronized (bookingLock) {
            Customer customer = customers.get(customerId);
            if (customer == null) {
                throw new ReservationNotFoundException("Customer not found with ID: " + customerId);
            }
            return customer;
        }
    }

    @Override
    public List<Room> searchAvailableRooms(LocalDate checkInDate, LocalDate checkOutDate, RoomCategory category)
            throws InvalidBookingDateException {
        validateDates(checkInDate, checkOutDate);
        synchronized (bookingLock) {
            List<Room> available = new ArrayList<>();
            for (Room room : hotel.getRooms()) {
                if (category != null && room.getCategory() != category) {
                    continue;
                }
                if (isRoomAvailableForDates(room, checkInDate, checkOutDate)) {
                    available.add(room);
                }
            }
            return available;
        }
    }

    @Override
    public Reservation createReservation(String customerId, String roomNumber,
                                         LocalDate checkInDate, LocalDate checkOutDate)
            throws InvalidBookingDateException, RoomUnavailableException,
                   DuplicateReservationException, ReservationNotFoundException {
        validateDates(checkInDate, checkOutDate);

        synchronized (bookingLock) {
            Customer customer = customers.get(customerId);
            if (customer == null) {
                throw new ReservationNotFoundException("Customer not found with ID: " + customerId);
            }

            Room room = hotel.findRoomByNumber(roomNumber)
                    .orElseThrow(() -> new RoomUnavailableException("Room " + roomNumber + " does not exist."));

            if (room.getStatus() == RoomStatus.MAINTENANCE) {
                throw new RoomUnavailableException("Room " + roomNumber + " is currently under maintenance.");
            }

            for (Reservation existing : reservations.values()) {
                if (!isActiveReservation(existing)) {
                    continue;
                }
                if (existing.getRoom().getRoomNumber().equalsIgnoreCase(roomNumber)
                        && existing.overlapsWith(checkInDate, checkOutDate)) {
                    if (existing.getCustomer().getCustomerId().equalsIgnoreCase(customerId)) {
                        throw new DuplicateReservationException(
                                String.format("Duplicate reservation: Customer %s already has booking %s for Room %s (%s to %s).",
                                        customerId, existing.getBookingId(), roomNumber,
                                        existing.getCheckInDate(), existing.getCheckOutDate()));
                    }
                    throw new RoomUnavailableException(
                            String.format("Room %s is already booked from %s to %s (Booking %s).",
                                    roomNumber, existing.getCheckInDate(), existing.getCheckOutDate(),
                                    existing.getBookingId()));
                }
            }

            String bookingId = "BKG-" + bookingSequence.incrementAndGet();
            Season season = Season.fromDate(checkInDate);
            Reservation reservation = new Reservation(bookingId, customer, room, checkInDate, checkOutDate, season);
            reservations.put(bookingId, reservation);
            refreshRoomStatus(room);
            return reservation;
        }
    }

    @Override
    public void checkIn(String bookingId) throws ReservationNotFoundException, RoomUnavailableException {
        synchronized (bookingLock) {
            Reservation reservation = getReservationOrThrow(bookingId);
            if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
                throw new ReservationNotFoundException(
                        "Cannot check in booking " + bookingId + " because its status is " + reservation.getStatus());
            }
            Room room = reservation.getRoom();
            if (room.getStatus() == RoomStatus.OCCUPIED) {
                throw new RoomUnavailableException("Room " + room.getRoomNumber() + " is currently occupied.");
            }
            reservation.setStatus(ReservationStatus.CHECKED_IN);
            refreshRoomStatus(room);
        }
    }

    @Override
    public void addFoodExpense(String bookingId, String description, double amount) throws ReservationNotFoundException {
        synchronized (bookingLock) {
            Reservation reservation = getReservationOrThrow(bookingId);
            if (reservation.getStatus() != ReservationStatus.CHECKED_IN) {
                throw new ReservationNotFoundException(
                        "Food expenses can only be added to CHECKED_IN reservations. Current status: " + reservation.getStatus());
            }
            reservation.addCharge(new ServiceCharge(ServiceCharge.ChargeType.FOOD, description, amount));
        }
    }

    @Override
    public void addAdditionalService(String bookingId, String description, double amount)
            throws ReservationNotFoundException {
        synchronized (bookingLock) {
            Reservation reservation = getReservationOrThrow(bookingId);
            if (reservation.getStatus() != ReservationStatus.CHECKED_IN) {
                throw new ReservationNotFoundException(
                        "Additional services can only be added to CHECKED_IN reservations. Current status: " + reservation.getStatus());
            }
            reservation.addCharge(new ServiceCharge(ServiceCharge.ChargeType.ADDITIONAL_SERVICE, description, amount));
        }
    }

    @Override
    public Bill checkOut(String bookingId) throws ReservationNotFoundException {
        synchronized (bookingLock) {
            Reservation reservation = getReservationOrThrow(bookingId);
            if (reservation.getStatus() != ReservationStatus.CHECKED_IN) {
                throw new ReservationNotFoundException(
                        "Cannot check out booking " + bookingId + " because its status is " + reservation.getStatus());
            }

            String billId = "BILL-" + billSequence.incrementAndGet();
            Bill bill = new Bill(
                    billId,
                    reservation.getBookingId(),
                    reservation.getCustomer().getFullName(),
                    reservation.getRoom().getRoomNumber(),
                    reservation.getNumberOfNights(),
                    reservation.getRoomTariff(),
                    reservation.getServiceCharges()
            );

            reservation.setFinalBill(bill);
            reservation.setStatus(ReservationStatus.CHECKED_OUT);
            refreshRoomStatus(reservation.getRoom());
            return bill;
        }
    }

    @Override
    public void cancelReservation(String bookingId) throws ReservationNotFoundException {
        synchronized (bookingLock) {
            Reservation reservation = getReservationOrThrow(bookingId);
            if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
                throw new ReservationNotFoundException(
                        "Only CONFIRMED reservations can be cancelled. Current status: " + reservation.getStatus());
            }
            reservation.setStatus(ReservationStatus.CANCELLED);
            refreshRoomStatus(reservation.getRoom());
        }
    }

    public List<Reservation> getAllReservations() {
        synchronized (bookingLock) {
            return Collections.unmodifiableList(new ArrayList<>(reservations.values()));
        }
    }

    public IssueReport submitIssue(String title, String category, String priority,
                                   String bookingId, String roomNumber, String description,
                                   String attachmentName, String contactEmail) {
        if (title == null || title.isBlank()) throw new IllegalArgumentException("Issue title is required.");
        if (category == null || category.isBlank()) throw new IllegalArgumentException("Issue category is required.");
        if (priority == null || priority.isBlank()) throw new IllegalArgumentException("Priority is required.");
        if (description == null || description.isBlank()) throw new IllegalArgumentException("Description is required.");
        if (contactEmail == null || !contactEmail.contains("@")) {
            throw new IllegalArgumentException("A valid contact email is required.");
        }
        synchronized (bookingLock) {
            String issueId = "ISS-" + issueSequence.incrementAndGet();
            IssueReport report = new IssueReport(issueId, title.trim(), category.trim(), priority.trim(),
                    bookingId, roomNumber, description.trim(), attachmentName, contactEmail.trim());
            issues.put(issueId, report);
            return report;
        }
    }

    public List<IssueReport> getAllIssues() {
        synchronized (bookingLock) {
            return Collections.unmodifiableList(new ArrayList<>(issues.values()));
        }
    }

    private Reservation getReservationOrThrow(String bookingId) throws ReservationNotFoundException {
        Reservation reservation = reservations.get(bookingId);
        if (reservation == null) {
            throw new ReservationNotFoundException("Reservation not found with Booking ID: " + bookingId);
        }
        return reservation;
    }

    private void validateDates(LocalDate checkInDate, LocalDate checkOutDate) throws InvalidBookingDateException {
        if (checkInDate == null || checkOutDate == null) {
            throw new InvalidBookingDateException("Check-in and check-out dates must not be null.");
        }
        if (checkInDate.isBefore(LocalDate.now())) {
            throw new InvalidBookingDateException("Check-in date (" + checkInDate + ") cannot be in the past.");
        }
        if (!checkOutDate.isAfter(checkInDate)) {
            throw new InvalidBookingDateException(
                    "Check-out date (" + checkOutDate + ") must be after check-in date (" + checkInDate + ").");
        }
    }

    private boolean isRoomAvailableForDates(Room room, LocalDate checkInDate, LocalDate checkOutDate) {
        if (room.getStatus() == RoomStatus.MAINTENANCE) {
            return false;
        }
        for (Reservation existing : reservations.values()) {
            if (isActiveReservation(existing)
                    && existing.getRoom().getRoomNumber().equalsIgnoreCase(room.getRoomNumber())
                    && existing.overlapsWith(checkInDate, checkOutDate)) {
                return false;
            }
        }
        return true;
    }

    private boolean isActiveReservation(Reservation reservation) {
        ReservationStatus status = reservation.getStatus();
        return status == ReservationStatus.CONFIRMED || status == ReservationStatus.CHECKED_IN;
    }

    private void refreshRoomStatus(Room room) {
        if (room.getStatus() == RoomStatus.MAINTENANCE) {
            return;
        }
        boolean hasCheckedIn = false;
        boolean hasConfirmed = false;
        for (Reservation r : reservations.values()) {
            if (r.getRoom().getRoomNumber().equalsIgnoreCase(room.getRoomNumber())) {
                if (r.getStatus() == ReservationStatus.CHECKED_IN) {
                    hasCheckedIn = true;
                    break;
                }
                if (r.getStatus() == ReservationStatus.CONFIRMED) {
                    hasConfirmed = true;
                }
            }
        }
        if (hasCheckedIn) {
            room.setStatus(RoomStatus.OCCUPIED);
        } else if (hasConfirmed) {
            room.setStatus(RoomStatus.RESERVED);
        } else {
            room.setStatus(RoomStatus.AVAILABLE);
        }
    }
}
