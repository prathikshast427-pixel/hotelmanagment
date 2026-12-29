package com.hotel.enums;

/**
 * Categories of hotel rooms available for booking.
 */
public enum RoomCategory {
    STANDARD("Standard", 100.0),
    DELUXE("Deluxe", 180.0),
    SUITE("Suite", 320.0),
    EXECUTIVE("Executive", 450.0);

    private final String displayName;
    private final double defaultBaseRate;

    RoomCategory(String displayName, double defaultBaseRate) {
        this.displayName = displayName;
        this.defaultBaseRate = defaultBaseRate;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getDefaultBaseRate() {
        return defaultBaseRate;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
