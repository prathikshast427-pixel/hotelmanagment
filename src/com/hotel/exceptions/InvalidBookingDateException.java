package com.hotel.exceptions;

/**
 * Thrown when check-in or check-out dates are null, in the past, or otherwise invalid.
 */
public class InvalidBookingDateException extends HotelException {
    public InvalidBookingDateException(String message) {
        super(message);
    }
}
