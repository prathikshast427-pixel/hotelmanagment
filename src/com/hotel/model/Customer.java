package com.hotel.model;

/**
 * Represents a registered hotel customer with identification and contact details.
 */
public class Customer {
    private final String customerId;
    private final String fullName;
    private final String idType;
    private final String idNumber;
    private final String phone;
    private final String email;

    public Customer(String customerId, String fullName, String idType, String idNumber, String phone, String email) {
        this.customerId = customerId;
        this.fullName = fullName;
        this.idType = idType;
        this.idNumber = idNumber;
        this.phone = phone;
        this.email = email;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getIdType() {
        return idType;
    }

    public String getIdNumber() {
        return idNumber;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    @Override
    public String toString() {
        return String.format("Customer[%s] %s | ID: %s (%s) | Phone: %s | Email: %s",
                customerId, fullName, idNumber, idType, phone, email);
    }
}
