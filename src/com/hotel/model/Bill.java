package com.hotel.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Represents the itemized final bill generated at checkout.
 */
public class Bill {
    private static final double TAX_RATE = 0.12;

    private final String billId;
    private final String bookingId;
    private final String customerName;
    private final String roomNumber;
    private final long nights;
    private final double roomCharges;
    private final double foodExpenses;
    private final double additionalServiceCharges;
    private final List<ServiceCharge> itemizedCharges;
    private final double taxAmount;
    private final double totalAmount;
    private final LocalDateTime generatedAt;

    public Bill(String billId, String bookingId, String customerName, String roomNumber, long nights,
                double roomCharges, List<ServiceCharge> itemizedCharges) {
        this.billId = billId;
        this.bookingId = bookingId;
        this.customerName = customerName;
        this.roomNumber = roomNumber;
        this.nights = nights;
        this.roomCharges = roomCharges;
        this.itemizedCharges = List.copyOf(itemizedCharges);
        this.foodExpenses = itemizedCharges.stream()
                .filter(c -> c.getType() == ServiceCharge.ChargeType.FOOD)
                .mapToDouble(ServiceCharge::getAmount)
                .sum();
        this.additionalServiceCharges = itemizedCharges.stream()
                .filter(c -> c.getType() == ServiceCharge.ChargeType.ADDITIONAL_SERVICE)
                .mapToDouble(ServiceCharge::getAmount)
                .sum();
        double subtotal = roomCharges + foodExpenses + additionalServiceCharges;
        this.taxAmount = subtotal * TAX_RATE;
        this.totalAmount = subtotal + taxAmount;
        this.generatedAt = LocalDateTime.now();
    }

    public String getBillId() {
        return billId;
    }

    public double getRoomCharges() {
        return roomCharges;
    }

    public double getFoodExpenses() {
        return foodExpenses;
    }

    public double getAdditionalServiceCharges() {
        return additionalServiceCharges;
    }

    public double getTaxAmount() {
        return taxAmount;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public String formatInvoice() {
        StringBuilder sb = new StringBuilder();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        sb.append("\n==================== FINAL BILL ====================\n");
        sb.append(String.format("Bill ID       : %s\n", billId));
        sb.append(String.format("Booking ID    : %s\n", bookingId));
        sb.append(String.format("Customer      : %s\n", customerName));
        sb.append(String.format("Room          : %s (%d night(s))\n", roomNumber, nights));
        sb.append(String.format("Generated At  : %s\n", generatedAt.format(fmt)));
        sb.append("----------------------------------------------------\n");
        sb.append(String.format("Room Charges              : $%10.2f\n", roomCharges));
        sb.append(String.format("Food Expenses             : $%10.2f\n", foodExpenses));
        sb.append(String.format("Additional Services       : $%10.2f\n", additionalServiceCharges));
        if (!itemizedCharges.isEmpty()) {
            sb.append("  Itemized Extras:\n");
            for (ServiceCharge charge : itemizedCharges) {
                sb.append(String.format("    - %-35s $%8.2f\n", charge.getDescription(), charge.getAmount()));
            }
        }
        sb.append("----------------------------------------------------\n");
        sb.append(String.format("Taxes (12%%)               : $%10.2f\n", taxAmount));
        sb.append(String.format("TOTAL PAYABLE             : $%10.2f\n", totalAmount));
        sb.append("====================================================\n");
        return sb.toString();
    }
}
