package com.hotel.exceptions;

/**
 * Thrown when a requested room is unavailable due to maintenance or overlapping reservations.
 */
public class RoomUnavailableException extends HotelException {
    public RoomUnavailableException(String message) {
        super(message);
    }
}
