package com.hotel.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Maintains hotel metadata and its inventory of rooms.
 */
public class Hotel {
    private final String name;
    private final String address;
    private final String contactPhone;
    private final String contactEmail;
    private final int starRating;
    private final List<Room> rooms;

    public Hotel(String name, String address, String contactPhone, String contactEmail, int starRating) {
        this.name = name;
        this.address = address;
        this.contactPhone = contactPhone;
        this.contactEmail = contactEmail;
        this.starRating = starRating;
        this.rooms = new ArrayList<>();
    }

    public synchronized void addRoom(Room room) {
        if (findRoomByNumber(room.getRoomNumber()).isPresent()) {
            throw new IllegalArgumentException("Room " + room.getRoomNumber() + " already exists.");
        }
        rooms.add(room);
    }

    public synchronized Optional<Room> findRoomByNumber(String roomNumber) {
        return rooms.stream()
                .filter(r -> r.getRoomNumber().equalsIgnoreCase(roomNumber))
                .findFirst();
    }

    public synchronized List<Room> getRooms() {
        return Collections.unmodifiableList(new ArrayList<>(rooms));
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public int getStarRating() {
        return starRating;
    }

    public String getHotelInfo() {
        return String.format("%s (%d-Star)\nAddress: %s\nPhone: %s | Email: %s | Total Rooms: %d",
                name, starRating, address, contactPhone, contactEmail, rooms.size());
    }
}
