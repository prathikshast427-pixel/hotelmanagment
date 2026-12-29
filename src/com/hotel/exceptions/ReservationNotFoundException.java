package com.hotel.exceptions;

/**
 * Thrown when a reservation or customer lookup fails, or an invalid state transition is requested.
 */
public class ReservationNotFoundException extends HotelException {
    public ReservationNotFoundException(String message) {
        super(message);
    }
}
