package com.hotel.model;

import com.hotel.enums.RoomCategory;
import com.hotel.enums.RoomStatus;
import com.hotel.enums.Season;

import java.util.Objects;

/**
 * Abstract base class representing a hotel room.
 * Subclasses represent specific room categories and override tariff calculation.
 */
public abstract class Room {
    private final String roomNumber;
    private final int floorNumber;
    private final int capacity;
    private final double baseRatePerDay;
    private final RoomCategory category;
    private RoomStatus status;

    protected Room(String roomNumber, int floorNumber, int capacity, double baseRatePerDay, RoomCategory category) {
        this.roomNumber = Objects.requireNonNull(roomNumber, "Room number cannot be null");
        this.floorNumber = floorNumber;
        this.capacity = capacity;
        this.baseRatePerDay = baseRatePerDay;
        this.category = Objects.requireNonNull(category, "Room category cannot be null");
        this.status = RoomStatus.AVAILABLE;
    }

    /**
     * Calculates the total room tariff for the given number of days and pricing season.
     * Subclasses override this method to apply category-specific pricing rules.
     */
    public abstract double calculateTariff(long days, Season season);

    public abstract String getAmenitiesSummary();

    public String getRoomNumber() {
        return roomNumber;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public int getCapacity() {
        return capacity;
    }

    public double getBaseRatePerDay() {
        return baseRatePerDay;
    }

    public RoomCategory getCategory() {
        return category;
    }

    public synchronized RoomStatus getStatus() {
        return status;
    }

    public synchronized void setStatus(RoomStatus status) {
        this.status = Objects.requireNonNull(status, "Room status cannot be null");
    }

    @Override
    public String toString() {
        return String.format("Room %s | Type: %-9s | Floor: %d | Capacity: %d | Base Rate: $%.2f/day | Status: %s | Amenities: %s",
                roomNumber, category.getDisplayName(), floorNumber, capacity, baseRatePerDay, status, getAmenitiesSummary());
    }
}
