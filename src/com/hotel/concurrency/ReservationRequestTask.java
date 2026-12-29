package com.hotel.concurrency;

import com.hotel.exceptions.HotelException;
import com.hotel.model.Reservation;
import com.hotel.service.ReservationOperations;

import java.time.LocalDate;
import java.util.concurrent.Callable;

/**
 * Runnable/Callable task representing a concurrent reservation request.
 */
public class ReservationRequestTask implements Callable<String> {
    private final ReservationOperations manager;
    private final String requestLabel;
    private final String customerId;
    private final String roomNumber;
    private final LocalDate checkInDate;
    private final LocalDate checkOutDate;

    public ReservationRequestTask(ReservationOperations manager, String requestLabel,
                                  String customerId, String roomNumber,
                                  LocalDate checkInDate, LocalDate checkOutDate) {
        this.manager = manager;
        this.requestLabel = requestLabel;
        this.customerId = customerId;
        this.roomNumber = roomNumber;
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
    }

    @Override
    public String call() {
        String threadName = Thread.currentThread().getName();
        try {
            Reservation reservation = manager.createReservation(customerId, roomNumber, checkInDate, checkOutDate);
            return String.format("[%s | %s] SUCCESS -> %s allocated Room %s (%s to %s)",
                    threadName, requestLabel, reservation.getBookingId(), roomNumber, checkInDate, checkOutDate);
        } catch (HotelException e) {
            return String.format("[%s | %s] REJECTED -> %s",
                    threadName, requestLabel, e.getMessage());
        }
    }
}
