package com.hotel;

import com.hotel.concurrency.ReservationRequestTask;
import com.hotel.enums.RoomCategory;
import com.hotel.enums.RoomStatus;
import com.hotel.exceptions.HotelException;
import com.hotel.model.Bill;
import com.hotel.model.Customer;
import com.hotel.model.DeluxeRoom;
import com.hotel.model.ExecutiveRoom;
import com.hotel.model.Hotel;
import com.hotel.model.Reservation;
import com.hotel.model.Room;
import com.hotel.model.StandardRoom;
import com.hotel.model.SuiteRoom;
import com.hotel.service.HotelReservationManager;
import com.hotel.web.WebServer;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Entry point for the Hotel Reservation Management System.
 * Run with `--demo` for an automated end-to-end showcase, or without arguments for the interactive CLI.
 */
public class Main {

    public static void main(String[] args) {
        Hotel hotel = createSampleHotel();
        HotelReservationManager manager = new HotelReservationManager(hotel);

        if (args.length > 0 && "--demo".equalsIgnoreCase(args[0])) {
            runAutomatedDemo(manager);
            return;
        }
        if (args.length > 0 && "--web".equalsIgnoreCase(args[0])) {
            int port = args.length > 1 ? Integer.parseInt(args[1]) : 8080;
            try {
                new WebServer(manager, port).start();
            } catch (IOException e) {
                System.err.println("Failed to start web server: " + e.getMessage());
            }
            return;
        }

        runInteractiveCli(manager);
    }

    private static Hotel createSampleHotel() {
        Hotel hotel = new Hotel(
                "Grand Horizon Hotel",
                "420 Skyline Boulevard, Downtown",
                "+1-555-0199",
                "reservations@grandhorizon.com",
                5
        );

        hotel.addRoom(new StandardRoom("101", 1, 2));
        hotel.addRoom(new StandardRoom("102", 1, 2));
        hotel.addRoom(new DeluxeRoom("201", 2, 3));
        hotel.addRoom(new DeluxeRoom("202", 2, 3));
        hotel.addRoom(new SuiteRoom("301", 3, 4));
        hotel.addRoom(new ExecutiveRoom("401", 4, 4));

        Room maintenanceRoom = new StandardRoom("103", 1, 2);
        maintenanceRoom.setStatus(RoomStatus.MAINTENANCE);
        hotel.addRoom(maintenanceRoom);

        return hotel;
    }

    private static void runAutomatedDemo(HotelReservationManager manager) {
        System.out.println("=== HOTEL RESERVATION MANAGEMENT SYSTEM (AUTOMATED DEMO) ===\n");
        System.out.println(manager.getHotel().getHotelInfo());
        System.out.println("\n--- Room Inventory ---");
        manager.getHotel().getRooms().forEach(System.out::println);

        System.out.println("\n--- Registering Customers ---");
        Customer alice = manager.registerCustomer("Alice Johnson", "Passport", "P-984512", "555-1001", "alice@example.com");
        Customer bob = manager.registerCustomer("Bob Smith", "Driver License", "DL-44210", "555-1002", "bob@example.com");
        Customer carol = manager.registerCustomer("Carol Lee", "National ID", "NID-77812", "555-1003", "carol@example.com");
        System.out.println(alice);
        System.out.println(bob);
        System.out.println(carol);

        LocalDate today = LocalDate.now();
        LocalDate checkIn = today.plusDays(2);
        LocalDate checkOut = today.plusDays(5);

        System.out.println("\n--- Searching Available DELUXE Rooms (" + checkIn + " to " + checkOut + ") ---");
        try {
            List<Room> availableDeluxe = manager.searchAvailableRooms(checkIn, checkOut, RoomCategory.DELUXE);
            availableDeluxe.forEach(System.out::println);
        } catch (HotelException e) {
            System.out.println("Search error: " + e.getMessage());
        }

        System.out.println("\n--- Creating Reservations & Tariff Calculation ---");
        try {
            Reservation r1 = manager.createReservation(alice.getCustomerId(), "201", checkIn, checkOut);
            System.out.println("Created: " + r1);

            Reservation r2 = manager.createReservation(bob.getCustomerId(), "301", today.plusDays(1), today.plusDays(4));
            System.out.println("Created: " + r2);

            System.out.println("\n--- Testing Check-In, Food & Additional Services, and Check-Out ---");
            manager.checkIn(r1.getBookingId());
            System.out.println("Checked in: " + r1.getBookingId() + " | Room 201 status: "
                    + manager.getHotel().findRoomByNumber("201").orElseThrow().getStatus());

            manager.addFoodExpense(r1.getBookingId(), "Room Service Dinner", 65.00);
            manager.addFoodExpense(r1.getBookingId(), "Breakfast Buffet", 30.00);
            manager.addAdditionalService(r1.getBookingId(), "Spa Massage", 120.00);
            manager.addAdditionalService(r1.getBookingId(), "Airport Pickup", 45.00);

            Bill bill = manager.checkOut(r1.getBookingId());
            System.out.println(bill.formatInvoice());
            System.out.println("After checkout, Room 201 status: "
                    + manager.getHotel().findRoomByNumber("201").orElseThrow().getStatus());
        } catch (HotelException e) {
            System.out.println("Unexpected error: " + e.getMessage());
        }

        System.out.println("--- Testing Custom Exceptions (Invalid Dates, Maintenance Room, Duplicate & Overlap) ---");
        try {
            manager.createReservation(alice.getCustomerId(), "101", today.minusDays(1), today.plusDays(2));
        } catch (HotelException e) {
            System.out.println("Expected InvalidBookingDateException: " + e.getMessage());
        }

        try {
            manager.createReservation(alice.getCustomerId(), "103", checkIn, checkOut);
        } catch (HotelException e) {
            System.out.println("Expected RoomUnavailableException (Maintenance): " + e.getMessage());
        }

        try {
            manager.createReservation(bob.getCustomerId(), "301", today.plusDays(2), today.plusDays(5));
        } catch (HotelException e) {
            System.out.println("Expected DuplicateReservationException: " + e.getMessage());
        }

        try {
            manager.createReservation(carol.getCustomerId(), "301", today.plusDays(2), today.plusDays(5));
        } catch (HotelException e) {
            System.out.println("Expected RoomUnavailableException (Overlap): " + e.getMessage());
        }

        System.out.println("\n--- Testing Multithreaded Concurrent Reservations on Room 401 & 101 ---");
        runConcurrentSimulation(manager, alice, bob, carol);
    }

    private static void runConcurrentSimulation(HotelReservationManager manager,
                                                Customer c1, Customer c2, Customer c3) {
        LocalDate start = LocalDate.now().plusDays(10);
        LocalDate end = LocalDate.now().plusDays(13);

        ExecutorService executor = Executors.newFixedThreadPool(4);
        List<ReservationRequestTask> tasks = List.of(
                new ReservationRequestTask(manager, "Req-1 (Room 401)", c1.getCustomerId(), "401", start, end),
                new ReservationRequestTask(manager, "Req-2 (Room 401)", c2.getCustomerId(), "401", start, end),
                new ReservationRequestTask(manager, "Req-3 (Room 401)", c3.getCustomerId(), "401", start, end),
                new ReservationRequestTask(manager, "Req-4 (Room 101)", c3.getCustomerId(), "101", start, end)
        );

        try {
            List<Future<String>> results = executor.invokeAll(tasks);
            for (Future<String> future : results) {
                System.out.println(future.get());
            }
        } catch (InterruptedException | ExecutionException e) {
            System.out.println("Concurrency simulation error: " + e.getMessage());
        } finally {
            executor.shutdown();
        }
    }

    private static void runInteractiveCli(HotelReservationManager manager) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        System.out.println("Welcome to " + manager.getHotel().getName() + " Reservation System");

        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1" -> {
                        System.out.println("\n" + manager.getHotel().getHotelInfo());
                        System.out.println("\nRooms:");
                        manager.getHotel().getRooms().forEach(System.out::println);
                    }
                    case "2" -> registerCustomerFlow(scanner, manager);
                    case "3" -> searchRoomsFlow(scanner, manager);
                    case "4" -> createReservationFlow(scanner, manager);
                    case "5" -> checkInFlow(scanner, manager);
                    case "6" -> addExpenseFlow(scanner, manager, true);
                    case "7" -> addExpenseFlow(scanner, manager, false);
                    case "8" -> checkOutFlow(scanner, manager);
                    case "9" -> cancelFlow(scanner, manager);
                    case "10" -> {
                        System.out.println("\n--- All Reservations ---");
                        List<Reservation> all = manager.getAllReservations();
                        if (all.isEmpty()) {
                            System.out.println("No reservations found.");
                        } else {
                            all.forEach(System.out::println);
                        }
                    }
                    case "11" -> {
                        Customer c1 = manager.registerCustomer("Thread Guest A", "Passport", "TA-1", "555-0001", "a@test.com");
                        Customer c2 = manager.registerCustomer("Thread Guest B", "Passport", "TB-2", "555-0002", "b@test.com");
                        Customer c3 = manager.registerCustomer("Thread Guest C", "Passport", "TC-3", "555-0003", "c@test.com");
                        runConcurrentSimulation(manager, c1, c2, c3);
                    }
                    case "0" -> {
                        running = false;
                        System.out.println("Goodbye!");
                    }
                    default -> System.out.println("Invalid option. Please choose 0-11.");
                }
            } catch (HotelException | IllegalArgumentException | DateTimeParseException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n---------------- MENU ----------------");
        System.out.println("1.  View Hotel Info & Rooms");
        System.out.println("2.  Register Customer");
        System.out.println("3.  Search Available Rooms");
        System.out.println("4.  Create Reservation");
        System.out.println("5.  Check-In");
        System.out.println("6.  Add Food Expense");
        System.out.println("7.  Add Additional Service");
        System.out.println("8.  Check-Out & Generate Final Bill");
        System.out.println("9.  Cancel Reservation");
        System.out.println("10. View All Reservations");
        System.out.println("11. Run Concurrent Reservation Simulation");
        System.out.println("0.  Exit");
        System.out.print("Select option: ");
    }

    private static void registerCustomerFlow(Scanner scanner, HotelReservationManager manager) {
        System.out.print("Full Name: ");
        String name = scanner.nextLine().trim();
        System.out.print("ID Type (e.g., Passport, Driver License): ");
        String idType = scanner.nextLine().trim();
        System.out.print("ID Number: ");
        String idNumber = scanner.nextLine().trim();
        System.out.print("Phone: ");
        String phone = scanner.nextLine().trim();
        System.out.print("Email: ");
        String email = scanner.nextLine().trim();

        Customer c = manager.registerCustomer(name, idType, idNumber, phone, email);
        System.out.println("Registered: " + c);
    }

    private static void searchRoomsFlow(Scanner scanner, HotelReservationManager manager) throws HotelException {
        System.out.print("Check-in Date (YYYY-MM-DD): ");
        LocalDate checkIn = LocalDate.parse(scanner.nextLine().trim());
        System.out.print("Check-out Date (YYYY-MM-DD): ");
        LocalDate checkOut = LocalDate.parse(scanner.nextLine().trim());
        System.out.print("Category (STANDARD, DELUXE, SUITE, EXECUTIVE, or blank for all): ");
        String catStr = scanner.nextLine().trim();
        RoomCategory category = catStr.isEmpty() ? null : RoomCategory.valueOf(catStr.toUpperCase());

        List<Room> available = manager.searchAvailableRooms(checkIn, checkOut, category);
        if (available.isEmpty()) {
            System.out.println("No rooms available for the selected criteria.");
        } else {
            available.forEach(System.out::println);
        }
    }

    private static void createReservationFlow(Scanner scanner, HotelReservationManager manager) throws HotelException {
        System.out.print("Customer ID (e.g., CUST-101): ");
        String customerId = scanner.nextLine().trim();
        System.out.print("Room Number (e.g., 101, 201, 301, 401): ");
        String roomNumber = scanner.nextLine().trim();
        System.out.print("Check-in Date (YYYY-MM-DD): ");
        LocalDate checkIn = LocalDate.parse(scanner.nextLine().trim());
        System.out.print("Check-out Date (YYYY-MM-DD): ");
        LocalDate checkOut = LocalDate.parse(scanner.nextLine().trim());

        Reservation reservation = manager.createReservation(customerId, roomNumber, checkIn, checkOut);
        System.out.println("Reservation confirmed: " + reservation);
    }

    private static void checkInFlow(Scanner scanner, HotelReservationManager manager) throws HotelException {
        System.out.print("Booking ID (e.g., BKG-1001): ");
        String bookingId = scanner.nextLine().trim();
        manager.checkIn(bookingId);
        System.out.println("Check-in successful for " + bookingId);
    }

    private static void addExpenseFlow(Scanner scanner, HotelReservationManager manager, boolean isFood)
            throws HotelException {
        System.out.print("Booking ID: ");
        String bookingId = scanner.nextLine().trim();
        System.out.print("Description: ");
        String description = scanner.nextLine().trim();
        System.out.print("Amount ($): ");
        double amount = Double.parseDouble(scanner.nextLine().trim());

        if (isFood) {
            manager.addFoodExpense(bookingId, description, amount);
            System.out.println("Food expense added.");
        } else {
            manager.addAdditionalService(bookingId, description, amount);
            System.out.println("Additional service charge added.");
        }
    }

    private static void checkOutFlow(Scanner scanner, HotelReservationManager manager) throws HotelException {
        System.out.print("Booking ID: ");
        String bookingId = scanner.nextLine().trim();
        Bill bill = manager.checkOut(bookingId);
        System.out.println(bill.formatInvoice());
    }

    private static void cancelFlow(Scanner scanner, HotelReservationManager manager) throws HotelException {
        System.out.print("Booking ID: ");
        String bookingId = scanner.nextLine().trim();
        manager.cancelReservation(bookingId);
        System.out.println("Reservation " + bookingId + " cancelled.");
    }
}
