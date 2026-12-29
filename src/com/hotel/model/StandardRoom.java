package com.hotel.model;

import com.hotel.enums.RoomCategory;
import com.hotel.enums.Season;

/**
 * Standard room category with essential amenities.
 */
public class StandardRoom extends Room {

    public StandardRoom(String roomNumber, int floorNumber, int capacity) {
        super(roomNumber, floorNumber, capacity, RoomCategory.STANDARD.getDefaultBaseRate(), RoomCategory.STANDARD);
    }

    public StandardRoom(String roomNumber, int floorNumber, int capacity, double baseRatePerDay) {
        super(roomNumber, floorNumber, capacity, baseRatePerDay, RoomCategory.STANDARD);
    }

    @Override
    public double calculateTariff(long days, Season season) {
        return getBaseRatePerDay() * days * season.getMultiplier();
    }

    @Override
    public String getAmenitiesSummary() {
        return "Wi-Fi, TV, Air Conditioning";
    }
}
