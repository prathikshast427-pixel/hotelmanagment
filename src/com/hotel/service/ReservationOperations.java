package com.hotel.service;

import com.hotel.enums.RoomCategory;
import com.hotel.exceptions.DuplicateReservationException;
import com.hotel.exceptions.InvalidBookingDateException;
import com.hotel.exceptions.ReservationNotFoundException;
import com.hotel.exceptions.RoomUnavailableException;
import com.hotel.model.Bill;
import com.hotel.model.Customer;
import com.hotel.model.Reservation;
import com.hotel.model.Room;

import java.time.LocalDate;
import java.util.List;

/**
 * Contract for core hotel reservation, check-in, check-out, and billing operations.
 */
public interface ReservationOperations {

    Customer registerCustomer(String fullName, String idType, String idNumber, String phone, String email);

    List<Room> searchAvailableRooms(LocalDate checkInDate, LocalDate checkOutDate, RoomCategory category)
            throws InvalidBookingDateException;

    Reservation createReservation(String customerId, String roomNumber, LocalDate checkInDate, LocalDate checkOutDate)
            throws InvalidBookingDateException, RoomUnavailableException,
                   DuplicateReservationException, ReservationNotFoundException;

    void checkIn(String bookingId) throws ReservationNotFoundException, RoomUnavailableException;

    void addFoodExpense(String bookingId, String description, double amount) throws ReservationNotFoundException;

    void addAdditionalService(String bookingId, String description, double amount) throws ReservationNotFoundException;

    Bill checkOut(String bookingId) throws ReservationNotFoundException;

    void cancelReservation(String bookingId) throws ReservationNotFoundException;
}
