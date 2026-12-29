# Hotel Reservation Management System

A Java application for managing hotel rooms, customer registrations, room availability search, seasonal tariff calculation, reservations, check-in/check-out, itemized billing, and concurrent booking requests, with both a CLI and an embedded Web UI.

## Features & Implementation

- **Room Categories & Inheritance**: `Room` abstract base class extended by `StandardRoom`, `DeluxeRoom`, `SuiteRoom`, and `ExecutiveRoom`, each overriding `calculateTariff(long days, Season season)`.
- **Enumerations**: `RoomStatus`, `RoomCategory`, `Season`, and `ReservationStatus`.
- **Interface & Service**: `ReservationOperations` implemented by `HotelReservationManager`.
- **Custom Exceptions**: `HotelException`, `InvalidBookingDateException`, `RoomUnavailableException`, `DuplicateReservationException`, and `ReservationNotFoundException`.
- **Multithreading & Synchronization**: `ReservationRequestTask` (`Callable<String>`) executed via `ExecutorService` against synchronized booking logic in `HotelReservationManager`.
- **Web UI**: Lightweight embedded HTTP server (`com.hotel.web.WebServer`) with a sidebar menu for Dashboard & Rooms, Search & Book, Reservations & Billing, Customers, and Concurrency Test.

## How to Run

### Compile
```powershell
javac -d out (Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName })
```

### Run Web UI
```powershell
java -cp out com.hotel.Main --web 8090
```
Then open `http://localhost:8090` in your browser.

### Run Automated Demo
```powershell
java -cp out com.hotel.Main --demo
```

### Run Interactive CLI
```powershell
java -cp out com.hotel.Main
```
