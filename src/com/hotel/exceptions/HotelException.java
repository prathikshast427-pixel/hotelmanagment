package com.hotel.exceptions;

/**
 * Base checked exception for all hotel reservation system errors.
 */
public class HotelException extends Exception {
    public HotelException(String message) {
        super(message);
    }

    public HotelException(String message, Throwable cause) {
        super(message, cause);
    }
}
