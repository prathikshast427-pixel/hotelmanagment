package com.hotel.model;

import com.hotel.enums.RoomCategory;
import com.hotel.enums.Season;

/**
 * Executive / Presidential category room with VIP concierge and private services.
 */
public class ExecutiveRoom extends Room {
    private static final double VIP_CONCIERGE_FEE_PER_DAY = 50.0;
    private static final double EXECUTIVE_LUXURY_FACTOR = 1.15;

    public ExecutiveRoom(String roomNumber, int floorNumber, int capacity) {
        super(roomNumber, floorNumber, capacity, RoomCategory.EXECUTIVE.getDefaultBaseRate(), RoomCategory.EXECUTIVE);
    }

    public ExecutiveRoom(String roomNumber, int floorNumber, int capacity, double baseRatePerDay) {
        super(roomNumber, floorNumber, capacity, baseRatePerDay, RoomCategory.EXECUTIVE);
    }

    @Override
    public double calculateTariff(long days, Season season) {
        double seasonalBase = getBaseRatePerDay() * days * season.getMultiplier() * EXECUTIVE_LUXURY_FACTOR;
        return seasonalBase + (VIP_CONCIERGE_FEE_PER_DAY * days);
    }

    @Override
    public String getAmenitiesSummary() {
        return "Private Terrace, Butler Service, Airport Transfer, Spa Access, All Meals";
    }
}
