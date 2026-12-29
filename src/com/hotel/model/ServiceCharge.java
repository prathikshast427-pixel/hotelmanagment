package com.hotel.model;

/**
 * Represents an itemized food or additional service charge linked to a reservation.
 */
public class ServiceCharge {
    public enum ChargeType {
        FOOD("Food & Dining"),
        ADDITIONAL_SERVICE("Additional Service");

        private final String label;

        ChargeType(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private final ChargeType type;
    private final String description;
    private final double amount;

    public ServiceCharge(ChargeType type, String description, double amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Charge amount cannot be negative.");
        }
        this.type = type;
        this.description = description;
        this.amount = amount;
    }

    public ChargeType getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public double getAmount() {
        return amount;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s: $%.2f", type.getLabel(), description, amount);
    }
}
