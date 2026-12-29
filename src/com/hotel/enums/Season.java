package com.hotel.enums;

import java.time.LocalDate;
import java.time.Month;

/**
 * Seasonal pricing tiers with tariff multipliers.
 */
public enum Season {
    OFF_PEAK("Off-Peak", 0.85),
    REGULAR("Regular", 1.00),
    PEAK("Peak", 1.35);

    private final String displayName;
    private final double multiplier;

    Season(String displayName, double multiplier) {
        this.displayName = displayName;
        this.multiplier = multiplier;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getMultiplier() {
        return multiplier;
    }

    /**
     * Determines the pricing season based on the check-in date.
     */
    public static Season fromDate(LocalDate date) {
        Month month = date.getMonth();
        if (month == Month.DECEMBER || month == Month.JANUARY || month == Month.MAY || month == Month.JUNE) {
            return PEAK;
        }
        if (month == Month.FEBRUARY || month == Month.SEPTEMBER) {
            return OFF_PEAK;
        }
        return REGULAR;
    }

    @Override
    public String toString() {
        return displayName + " (" + multiplier + "x)";
    }
}
