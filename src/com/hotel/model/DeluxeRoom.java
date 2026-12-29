package com.hotel.model;

import com.hotel.enums.RoomCategory;
import com.hotel.enums.Season;

/**
 * Deluxe room category with upgraded furnishings and complimentary breakfast.
 */
public class DeluxeRoom extends Room {
    private static final double DELUXE_AMENITY_SURCHARGE_PER_DAY = 25.0;

    public DeluxeRoom(String roomNumber, int floorNumber, int capacity) {
        super(roomNumber, floorNumber, capacity, RoomCategory.DELUXE.getDefaultBaseRate(), RoomCategory.DELUXE);
    }

    public DeluxeRoom(String roomNumber, int floorNumber, int capacity, double baseRatePerDay) {
        super(roomNumber, floorNumber, capacity, baseRatePerDay, RoomCategory.DELUXE);
    }

    @Override
    public double calculateTariff(long days, Season season) {
        double seasonalBase = getBaseRatePerDay() * days * season.getMultiplier();
        return seasonalBase + (DELUXE_AMENITY_SURCHARGE_PER_DAY * days);
    }

    @Override
    public String getAmenitiesSummary() {
        return "Wi-Fi, Smart TV, Mini-bar, Balcony, Breakfast Included";
    }
}
