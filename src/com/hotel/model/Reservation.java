package com.hotel.model;

import com.hotel.enums.ReservationStatus;
import com.hotel.enums.Season;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a customer's reservation for a specific room and date range.
 */
public class Reservation {
    private final String bookingId;
    private final Customer customer;
    private final Room room;
    private final LocalDate checkInDate;
    private final LocalDate checkOutDate;
    private final Season season;
    private final double roomTariff;
    private final List<ServiceCharge> serviceCharges;
    private ReservationStatus status;
    private Bill finalBill;

    public Reservation(String bookingId, Customer customer, Room room,
                       LocalDate checkInDate, LocalDate checkOutDate, Season season) {
        this.bookingId = bookingId;
        this.customer = customer;
        this.room = room;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
        this.season = season;
        this.roomTariff = room.calculateTariff(getNumberOfNights(), season);
        this.serviceCharges = new ArrayList<>();
        this.status = ReservationStatus.CONFIRMED;
    }

    public long getNumberOfNights() {
        return ChronoUnit.DAYS.between(checkInDate, checkOutDate);
    }

    public boolean overlapsWith(LocalDate otherCheckIn, LocalDate otherCheckOut) {
        return checkInDate.isBefore(otherCheckOut) && checkOutDate.isAfter(otherCheckIn);
    }

    public synchronized void addCharge(ServiceCharge charge) {
        serviceCharges.add(charge);
    }

    public synchronized List<ServiceCharge> getServiceCharges() {
        return Collections.unmodifiableList(new ArrayList<>(serviceCharges));
    }

    public String getBookingId() {
        return bookingId;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Room getRoom() {
        return room;
    }

    public LocalDate getCheckInDate() {
        return checkInDate;
    }

    public LocalDate getCheckOutDate() {
        return checkOutDate;
    }

    public Season getSeason() {
        return season;
    }

    public double getRoomTariff() {
        return roomTariff;
    }

    public synchronized ReservationStatus getStatus() {
        return status;
    }

    public synchronized void setStatus(ReservationStatus status) {
        this.status = status;
    }

    public synchronized Bill getFinalBill() {
        return finalBill;
    }

    public synchronized void setFinalBill(Bill finalBill) {
        this.finalBill = finalBill;
    }

    @Override
    public String toString() {
        return String.format("Booking[%s] | %s | Room %s (%s) | %s to %s (%d nights) | Season: %s | Tariff: $%.2f | Status: %s",
                bookingId, customer.getFullName(), room.getRoomNumber(), room.getCategory().getDisplayName(),
                checkInDate, checkOutDate, getNumberOfNights(), season.getDisplayName(), roomTariff, status);
    }
}
