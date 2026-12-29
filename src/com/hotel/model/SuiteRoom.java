package com.hotel.model;

import com.hotel.enums.RoomCategory;
import com.hotel.enums.Season;

/**
 * Suite room category with separate living area and lounge access.
 */
public class SuiteRoom extends Room {
    private static final double SUITE_LOUNGE_FEE_PER_STAY = 60.0;
    private static final double SUITE_PREMIUM_FACTOR = 1.10;

    public SuiteRoom(String roomNumber, int floorNumber, int capacity) {
        super(roomNumber, floorNumber, capacity, RoomCategory.SUITE.getDefaultBaseRate(), RoomCategory.SUITE);
    }

    public SuiteRoom(String roomNumber, int floorNumber, int capacity, double baseRatePerDay) {
        super(roomNumber, floorNumber, capacity, baseRatePerDay, RoomCategory.SUITE);
    }

    @Override
    public double calculateTariff(long days, Season season) {
        double seasonalBase = getBaseRatePerDay() * days * season.getMultiplier() * SUITE_PREMIUM_FACTOR;
        return seasonalBase + SUITE_LOUNGE_FEE_PER_STAY;
    }

    @Override
    public String getAmenitiesSummary() {
        return "Living Room, Jacuzzi, Executive Lounge Access, Breakfast & High Tea";
    }
}
