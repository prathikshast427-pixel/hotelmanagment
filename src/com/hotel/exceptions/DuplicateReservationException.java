package com.hotel.exceptions;

/**
 * Thrown when a customer attempts to create a duplicate reservation for the same room and dates.
 */
public class DuplicateReservationException extends HotelException {
    public DuplicateReservationException(String message) {
        super(message);
    }
}
