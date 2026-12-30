package com.hotel.web;

import com.hotel.concurrency.ReservationRequestTask;
import com.hotel.enums.RoomCategory;
import com.hotel.exceptions.HotelException;
import com.hotel.model.Bill;
import com.hotel.model.Customer;
import com.hotel.model.Hotel;
import com.hotel.model.IssueReport;
import com.hotel.model.Reservation;
import com.hotel.model.Room;
import com.hotel.service.HotelReservationManager;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Lightweight embedded HTTP server exposing a web UI and JSON API for the Hotel Reservation System.
 */
public class WebServer {
    private final HotelReservationManager manager;
    private final int port;

    public WebServer(HotelReservationManager manager, int port) {
        this.manager = manager;
        this.port = port;
    }

    public void start() throws IOException {
        seedInitialDataIfEmpty();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", this::handleIndex);
        server.createContext("/api/state", this::handleState);
        server.createContext("/api/customers", this::handleRegisterCustomer);
        server.createContext("/api/search", this::handleSearchRooms);
        server.createContext("/api/reservations", this::handleCreateReservation);
        server.createContext("/api/checkin", this::handleCheckIn);
        server.createContext("/api/charge", this::handleAddCharge);
        server.createContext("/api/checkout", this::handleCheckOut);
        server.createContext("/api/cancel", this::handleCancel);
        server.createContext("/api/concurrent-demo", this::handleConcurrentDemo);
        server.createContext("/api/issues", this::handleSubmitIssue);
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        System.out.println("Hotel Reservation Web UI running at http://localhost:" + port);
    }

    private void seedInitialDataIfEmpty() {
        if (manager.getAllCustomers().isEmpty()) {
            manager.registerCustomer("Alice Johnson", "Passport", "P-984512", "555-1001", "alice@example.com");
            manager.registerCustomer("Bob Smith", "Driver License", "DL-44210", "555-1002", "bob@example.com");
            manager.registerCustomer("Carol Lee", "National ID", "NID-77812", "555-1003", "carol@example.com");
        }
    }

    private void handleIndex(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "text/plain", "Method Not Allowed");
            return;
        }
        sendResponse(exchange, 200, "text/html; charset=UTF-8", buildHtmlPage());
    }

    private void handleState(HttpExchange exchange) throws IOException {
        Hotel hotel = manager.getHotel();
        StringBuilder json = new StringBuilder();
        json.append("{");
        json.append("\"hotel\":{")
            .append("\"name\":").append(q(hotel.getName())).append(",")
            .append("\"address\":").append(q(hotel.getAddress())).append(",")
            .append("\"phone\":").append(q(hotel.getContactPhone())).append(",")
            .append("\"email\":").append(q(hotel.getContactEmail())).append(",")
            .append("\"starRating\":").append(hotel.getStarRating())
            .append("},");

        json.append("\"rooms\":[");
        List<Room> rooms = hotel.getRooms();
        for (int i = 0; i < rooms.size(); i++) {
            Room r = rooms.get(i);
            if (i > 0) json.append(",");
            json.append("{")
                .append("\"roomNumber\":").append(q(r.getRoomNumber())).append(",")
                .append("\"category\":").append(q(r.getCategory().name())).append(",")
                .append("\"categoryLabel\":").append(q(r.getCategory().getDisplayName())).append(",")
                .append("\"floor\":").append(r.getFloorNumber()).append(",")
                .append("\"capacity\":").append(r.getCapacity()).append(",")
                .append("\"baseRate\":").append(r.getBaseRatePerDay()).append(",")
                .append("\"status\":").append(q(r.getStatus().getDisplayName())).append(",")
                .append("\"amenities\":").append(q(r.getAmenitiesSummary()))
                .append("}");
        }
        json.append("],");

        json.append("\"customers\":[");
        List<Customer> customers = manager.getAllCustomers();
        for (int i = 0; i < customers.size(); i++) {
            Customer c = customers.get(i);
            if (i > 0) json.append(",");
            json.append("{")
                .append("\"customerId\":").append(q(c.getCustomerId())).append(",")
                .append("\"fullName\":").append(q(c.getFullName())).append(",")
                .append("\"idType\":").append(q(c.getIdType())).append(",")
                .append("\"idNumber\":").append(q(c.getIdNumber())).append(",")
                .append("\"phone\":").append(q(c.getPhone())).append(",")
                .append("\"email\":").append(q(c.getEmail()))
                .append("}");
        }
        json.append("],");

        json.append("\"reservations\":[");
        List<Reservation> reservations = manager.getAllReservations();
        for (int i = 0; i < reservations.size(); i++) {
            Reservation res = reservations.get(i);
            if (i > 0) json.append(",");
            double extras = res.getServiceCharges().stream().mapToDouble(c -> c.getAmount()).sum();
            json.append("{")
                .append("\"bookingId\":").append(q(res.getBookingId())).append(",")
                .append("\"customerId\":").append(q(res.getCustomer().getCustomerId())).append(",")
                .append("\"customerName\":").append(q(res.getCustomer().getFullName())).append(",")
                .append("\"roomNumber\":").append(q(res.getRoom().getRoomNumber())).append(",")
                .append("\"category\":").append(q(res.getRoom().getCategory().getDisplayName())).append(",")
                .append("\"checkIn\":").append(q(res.getCheckInDate().toString())).append(",")
                .append("\"checkOut\":").append(q(res.getCheckOutDate().toString())).append(",")
                .append("\"nights\":").append(res.getNumberOfNights()).append(",")
                .append("\"season\":").append(q(res.getSeason().getDisplayName())).append(",")
                .append("\"roomTariff\":").append(res.getRoomTariff()).append(",")
                .append("\"extrasTotal\":").append(extras).append(",")
                .append("\"status\":").append(q(res.getStatus().name())).append(",")
                .append("\"statusLabel\":").append(q(res.getStatus().getDisplayName())).append(",")
                .append("\"billInvoice\":").append(res.getFinalBill() != null ? q(res.getFinalBill().formatInvoice()) : "null")
                .append("}");
        }
        json.append("],");

        json.append("\"issues\":[");
        List<IssueReport> issues = manager.getAllIssues();
        for (int i = 0; i < issues.size(); i++) {
            IssueReport iss = issues.get(i);
            if (i > 0) json.append(",");
            json.append("{")
                .append("\"issueId\":").append(q(iss.getIssueId())).append(",")
                .append("\"title\":").append(q(iss.getTitle())).append(",")
                .append("\"category\":").append(q(iss.getCategory())).append(",")
                .append("\"priority\":").append(q(iss.getPriority())).append(",")
                .append("\"bookingId\":").append(q(iss.getBookingId())).append(",")
                .append("\"roomNumber\":").append(q(iss.getRoomNumber())).append(",")
                .append("\"description\":").append(q(iss.getDescription())).append(",")
                .append("\"attachmentName\":").append(q(iss.getAttachmentName())).append(",")
                .append("\"contactEmail\":").append(q(iss.getContactEmail())).append(",")
                .append("\"dateReported\":").append(q(iss.getDateReported().toString())).append(",")
                .append("\"status\":").append(q(iss.getStatus()))
                .append("}");
        }
        json.append("]}");
        sendJson(exchange, 200, json.toString());
    }

    private void handleRegisterCustomer(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseFormBody(exchange);
        Customer c = manager.registerCustomer(
                params.getOrDefault("fullName", "Guest"),
                params.getOrDefault("idType", "Passport"),
                params.getOrDefault("idNumber", "N/A"),
                params.getOrDefault("phone", "N/A"),
                params.getOrDefault("email", "N/A")
        );
        sendJson(exchange, 200, "{\"ok\":true,\"message\":" + q("Registered " + c.getCustomerId() + " - " + c.getFullName()) + "}");
    }

    private void handleSearchRooms(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseFormBody(exchange);
        try {
            LocalDate checkIn = LocalDate.parse(params.get("checkIn"));
            LocalDate checkOut = LocalDate.parse(params.get("checkOut"));
            String cat = params.getOrDefault("category", "");
            RoomCategory category = cat.isEmpty() ? null : RoomCategory.valueOf(cat.toUpperCase());
            List<Room> available = manager.searchAvailableRooms(checkIn, checkOut, category);
            StringBuilder sb = new StringBuilder("{\"ok\":true,\"rooms\":[");
            for (int i = 0; i < available.size(); i++) {
                Room r = available.get(i);
                if (i > 0) sb.append(",");
                sb.append("{\"roomNumber\":").append(q(r.getRoomNumber()))
                  .append(",\"category\":").append(q(r.getCategory().getDisplayName()))
                  .append(",\"floor\":").append(r.getFloorNumber())
                  .append(",\"capacity\":").append(r.getCapacity())
                  .append(",\"baseRate\":").append(r.getBaseRatePerDay())
                  .append("}");
            }
            sb.append("]}");
            sendJson(exchange, 200, sb.toString());
        } catch (Exception e) {
            sendJson(exchange, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private void handleCreateReservation(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseFormBody(exchange);
        try {
            LocalDate checkIn = LocalDate.parse(params.get("checkIn"));
            LocalDate checkOut = LocalDate.parse(params.get("checkOut"));
            Reservation r = manager.createReservation(
                    params.get("customerId"),
                    params.get("roomNumber"),
                    checkIn,
                    checkOut
            );
            sendJson(exchange, 200, "{\"ok\":true,\"message\":" + q("Confirmed " + r.getBookingId() + " | Tariff: $" + String.format("%.2f", r.getRoomTariff())) + "}");
        } catch (Exception e) {
            sendJson(exchange, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private void handleCheckIn(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseFormBody(exchange);
        try {
            String bookingId = params.get("bookingId");
            manager.checkIn(bookingId);
            sendJson(exchange, 200, "{\"ok\":true,\"message\":" + q("Checked in " + bookingId) + "}");
        } catch (HotelException e) {
            sendJson(exchange, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private void handleAddCharge(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseFormBody(exchange);
        try {
            String bookingId = params.get("bookingId");
            String type = params.getOrDefault("type", "FOOD");
            String desc = params.getOrDefault("description", "Service");
            double amount = Double.parseDouble(params.getOrDefault("amount", "0"));
            if ("FOOD".equalsIgnoreCase(type)) {
                manager.addFoodExpense(bookingId, desc, amount);
            } else {
                manager.addAdditionalService(bookingId, desc, amount);
            }
            sendJson(exchange, 200, "{\"ok\":true,\"message\":" + q("Added $" + String.format("%.2f", amount) + " (" + desc + ") to " + bookingId) + "}");
        } catch (Exception e) {
            sendJson(exchange, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private void handleCheckOut(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseFormBody(exchange);
        try {
            String bookingId = params.get("bookingId");
            Bill bill = manager.checkOut(bookingId);
            sendJson(exchange, 200, "{\"ok\":true,\"message\":" + q("Checked out " + bookingId) + ",\"invoice\":" + q(bill.formatInvoice()) + "}");
        } catch (HotelException e) {
            sendJson(exchange, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private void handleCancel(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseFormBody(exchange);
        try {
            String bookingId = params.get("bookingId");
            manager.cancelReservation(bookingId);
            sendJson(exchange, 200, "{\"ok\":true,\"message\":" + q("Cancelled " + bookingId) + "}");
        } catch (HotelException e) {
            sendJson(exchange, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private void handleConcurrentDemo(HttpExchange exchange) throws IOException {
        List<Customer> customers = manager.getAllCustomers();
        Customer c1 = customers.get(0);
        Customer c2 = customers.size() > 1 ? customers.get(1) : c1;
        Customer c3 = customers.size() > 2 ? customers.get(2) : c1;

        LocalDate start = LocalDate.now().plusDays(15);
        LocalDate end = LocalDate.now().plusDays(18);

        ExecutorService executor = Executors.newFixedThreadPool(4);
        List<ReservationRequestTask> tasks = List.of(
                new ReservationRequestTask(manager, "Req-1 (Room 401)", c1.getCustomerId(), "401", start, end),
                new ReservationRequestTask(manager, "Req-2 (Room 401)", c2.getCustomerId(), "401", start, end),
                new ReservationRequestTask(manager, "Req-3 (Room 401)", c3.getCustomerId(), "401", start, end),
                new ReservationRequestTask(manager, "Req-4 (Room 101)", c3.getCustomerId(), "101", start, end)
        );

        List<String> logs = new ArrayList<>();
        try {
            List<Future<String>> futures = executor.invokeAll(tasks);
            for (Future<String> f : futures) {
                logs.add(f.get());
            }
        } catch (InterruptedException | ExecutionException e) {
            logs.add("Error: " + e.getMessage());
        } finally {
            executor.shutdown();
        }

        StringBuilder sb = new StringBuilder("{\"ok\":true,\"logs\":[");
        for (int i = 0; i < logs.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(q(logs.get(i)));
        }
        sb.append("]}");
        sendJson(exchange, 200, sb.toString());
    }

    private void handleSubmitIssue(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseFormBody(exchange);
        try {
            IssueReport report = manager.submitIssue(
                    params.get("title"),
                    params.get("category"),
                    params.get("priority"),
                    params.get("bookingId"),
                    params.get("roomNumber"),
                    params.get("description"),
                    params.get("attachmentName"),
                    params.get("contactEmail")
            );
            sendJson(exchange, 200, "{\"ok\":true,\"issueId\":" + q(report.getIssueId()) + ",\"message\":"
                    + q("Your issue has been submitted successfully. Issue ID: " + report.getIssueId()) + "}");
        } catch (IllegalArgumentException e) {
            sendJson(exchange, 400, "{\"ok\":false,\"error\":" + q(e.getMessage()) + "}");
        }
    }

    private Map<String, String> parseFormBody(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> map = new HashMap<>();
        if (body.isEmpty()) return map;
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                map.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
            }
        }
        return map;
    }

    private void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        sendResponse(exchange, status, "application/json; charset=UTF-8", json);
    }

    private void sendResponse(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String q(String s) {
        if (s == null) return "null";
        return "\"" + s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "") + "\"";
    }

    private String buildHtmlPage() {
        return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Grand Horizon — Hotel Reservation System</title>
  <style>
    :root {
      --bg:#f1f5f9; --sidebar:#ffffff; --card:#ffffff; --card-hover:#f8fafc;
      --muted:#64748b; --text:#0f172a; --accent:#0284c7; --accent-dark:#0369a1;
      --ok:#16a34a; --warn:#d97706; --err:#dc2626; --border:#e2e8f0;
    }
    * { box-sizing:border-box; font-family: 'Inter', system-ui, -apple-system, Segoe UI, Roboto, sans-serif; }
    body { margin:0; background:var(--bg); color:var(--text); display:flex; min-height:100vh; }

    /* Sidebar Navigation Menu */
    .sidebar {
      width:260px; background:var(--sidebar); border-right:1px solid var(--border);
      display:flex; flex-direction:column; padding:20px 14px; position:sticky; top:0; height:100vh;
    }
    .brand { padding:6px 10px 18px; border-bottom:1px solid var(--border); margin-bottom:16px; }
    .brand h1 { margin:0; font-size:1.2rem; color:var(--accent); letter-spacing:0.3px; }
    .brand p { margin:4px 0 0; font-size:0.78rem; color:var(--muted); }
    .menu-label { font-size:0.72rem; text-transform:uppercase; letter-spacing:1px; color:var(--muted); padding:8px 12px 6px; }
    .nav-btn {
      display:flex; align-items:center; gap:10px; width:100%; text-align:left;
      padding:11px 12px; margin-bottom:4px; border:none; border-radius:10px;
      background:transparent; color:#475569; font-size:0.92rem; font-weight:500;
      cursor:pointer; transition:all 0.15s ease;
    }
    .nav-btn:hover { background:#f1f5f9; color:#0f172a; }
    .nav-btn.active { background:#e0f2fe; color:#0369a1; font-weight:600; border:1px solid #bae6fd; }
    .nav-badge { margin-left:auto; background:#e2e8f0; color:#334155; font-size:0.72rem; padding:2px 7px; border-radius:999px; }
    .sidebar-footer { margin-top:auto; padding-top:14px; border-top:1px solid var(--border); font-size:0.78rem; color:var(--muted); padding-left:8px; }

    /* Main Content */
    .main { flex:1; padding:28px 32px; overflow-y:auto; max-width:1280px; }
    .topbar { display:flex; justify-content:space-between; align-items:center; margin-bottom:22px; flex-wrap:wrap; gap:12px; }
    .topbar h2 { margin:0; font-size:1.5rem; }
    .topbar .sub { color:var(--muted); font-size:0.88rem; margin-top:4px; }

    /* KPI Cards */
    .kpis { display:grid; grid-template-columns:repeat(auto-fit, minmax(190px, 1fr)); gap:14px; margin-bottom:22px; }
    .kpi { background:var(--card); border:1px solid var(--border); border-radius:12px; padding:16px; }
    .kpi .label { font-size:0.78rem; color:var(--muted); text-transform:uppercase; letter-spacing:0.5px; }
    .kpi .val { font-size:1.7rem; font-weight:700; margin-top:6px; color:var(--text); }

    .grid-2 { display:grid; grid-template-columns:repeat(auto-fit, minmax(340px, 1fr)); gap:18px; }
    .card { background:var(--card); border:1px solid var(--border); border-radius:14px; padding:20px; margin-bottom:20px; box-shadow:0 1px 3px rgba(15,23,42,0.05); }
    .card h3 { margin:0 0 14px; font-size:1.08rem; color:#0f172a; }

    label { display:block; font-size:0.8rem; color:var(--muted); margin:10px 0 4px; }
    input, select {
      width:100%; padding:9px 11px; border-radius:8px; border:1px solid var(--border);
      background:#ffffff; color:var(--text); font-size:0.9rem;
    }
    input:focus, select:focus { outline:none; border-color:var(--accent); box-shadow:0 0 0 3px rgba(2,132,199,0.12); }

    .btn {
      margin-top:14px; padding:9px 16px; border:none; border-radius:8px;
      background:var(--accent); color:#ffffff; font-weight:600; font-size:0.88rem; cursor:pointer;
    }
    .btn:hover { background:#0369a1; }
    .btn-sm { margin-top:0; padding:6px 10px; font-size:0.78rem; }
    .btn-sec { background:#e2e8f0; color:#1e293b; }
    .btn-sec:hover { background:#cbd5e1; }
    .btn-ok { background:var(--ok); color:#ffffff; }
    .btn-warn { background:var(--warn); color:#ffffff; }
    .btn-err { background:var(--err); color:#ffffff; }

    table { width:100%; border-collapse:collapse; font-size:0.88rem; }
    th, td { text-align:left; padding:11px 10px; border-bottom:1px solid var(--border); }
    th { color:var(--muted); font-weight:600; font-size:0.8rem; text-transform:uppercase; }
    tr:hover td { background:#f8fafc; }

    .badge { display:inline-block; padding:3px 9px; border-radius:999px; font-size:0.75rem; font-weight:600; }
    .b-Available { background:#dcfce7; color:#166534; }
    .b-Reserved { background:#fef3c7; color:#92400e; }
    .b-Occupied { background:#dbeafe; color:#1e40af; }
    .b-UnderMaintenance { background:#fee2e2; color:#991b1b; }

    .b-Low { background:#e2e8f0; color:#334155; }
    .b-Medium { background:#fef3c7; color:#92400e; }
    .b-High { background:#ffedd5; color:#9a3412; }
    .b-Critical { background:#fee2e2; color:#991b1b; }

    .b-Open { background:#dbeafe; color:#1e40af; }
    .b-InProgress { background:#fef3c7; color:#92400e; }
    .b-Resolved { background:#dcfce7; color:#166534; }
    .b-Closed { background:#e2e8f0; color:#475569; }

    .req { color:var(--err); }
    .field-error { color:var(--err); font-size:0.78rem; margin-top:4px; display:none; }
    .alert { padding:12px 16px; border-radius:10px; margin-bottom:16px; font-size:0.9rem; display:none; border:1px solid transparent; }
    .alert-ok { background:#dcfce7; color:#166534; border-color:#86efac; }
    .alert-err { background:#fee2e2; color:#991b1b; border-color:#fca5a5; }
    textarea {
      width:100%; padding:9px 11px; border-radius:8px; border:1px solid var(--border);
      background:#ffffff; color:var(--text); font-size:0.9rem; resize:vertical; min-height:110px;
    }
    textarea:focus { outline:none; border-color:var(--accent); box-shadow:0 0 0 3px rgba(2,132,199,0.12); }
    .form-actions { display:flex; gap:10px; flex-wrap:wrap; margin-top:16px; }
    .form-actions .btn { margin-top:0; }

    .view { display:none; }
    .view.active { display:block; }

    .filter-bar { display:flex; gap:10px; margin-bottom:14px; flex-wrap:wrap; align-items:center; }
    .filter-bar select { width:auto; min-width:170px; }

    .actions { display:flex; gap:6px; flex-wrap:wrap; }
    pre { background:#f8fafc; padding:14px; border-radius:10px; overflow:auto; font-size:0.84rem; color:#1e293b; border:1px solid var(--border); line-height:1.45; }

    #toast {
      position:fixed; bottom:22px; right:22px; padding:12px 18px; border-radius:10px;
      display:none; max-width:440px; font-size:0.9rem; font-weight:500;
      box-shadow:0 12px 30px rgba(0,0,0,0.45); z-index:999;
    }

    /* Modal */
    .modal-backdrop {
      position:fixed; inset:0; background:rgba(0,0,0,0.65); display:none;
      align-items:center; justify-content:center; z-index:998; padding:16px;
    }
    .modal {
      background:var(--card); border:1px solid var(--border); border-radius:14px;
      padding:22px; width:100%; max-width:520px; box-shadow:0 20px 40px rgba(0,0,0,0.5);
    }
    .modal-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:12px; }
    .modal-header h3 { margin:0; }

    @media (max-width: 820px) {
      body { flex-direction:column; }
      .sidebar { width:100%; height:auto; position:static; flex-direction:row; flex-wrap:wrap; align-items:center; gap:6px; }
      .brand, .menu-label, .sidebar-footer { display:none; }
      .nav-btn { width:auto; }
    }
  </style>
</head>
<body>
  <aside class="sidebar">
    <div class="brand">
      <h1 id="hotelName">Grand Horizon</h1>
      <p id="hotelContact">5-Star Hotel System</p>
    </div>
    <div class="menu-label">Main Menu</div>
    <button class="nav-btn active" data-view="dashboard" onclick="switchView('dashboard', this)">
      <span>🏨</span> Dashboard & Rooms <span class="nav-badge" id="navRoomsCount">0</span>
    </button>
    <button class="nav-btn" data-view="booking" onclick="switchView('booking', this)">
      <span>🔎</span> Search & Book Room
    </button>
    <button class="nav-btn" data-view="reservations" onclick="switchView('reservations', this)">
      <span>📋</span> Reservations & Billing <span class="nav-badge" id="navResCount">0</span>
    </button>
    <button class="nav-btn" data-view="customers" onclick="switchView('customers', this)">
      <span>👤</span> Customers <span class="nav-badge" id="navCustCount">0</span>
    </button>
    <button class="nav-btn" data-view="concurrency" onclick="switchView('concurrency', this)">
      <span>⚡</span> Concurrency Test
    </button>
    <button class="nav-btn" data-view="issues" onclick="switchView('issues', this)">
      <span>🛠️</span> Report an Issue <span class="nav-badge" id="navIssuesCount">0</span>
    </button>
    <div class="sidebar-footer" id="hotelAddress">Loading address...</div>
  </aside>

  <main class="main">
    <div class="topbar">
      <div>
        <h2 id="viewTitle">Dashboard & Room Inventory</h2>
        <div class="sub" id="viewSub">Real-time overview of hotel rooms, statuses, and occupancy</div>
      </div>
      <div style="display:flex; gap:8px; align-items:center;">
        <button class="btn btn-sec btn-sm" id="backToDashBtn" style="display:none;" onclick="goToDashboard()">← Back to Dashboard</button>
        <button class="btn btn-sec btn-sm" onclick="loadState()">↻ Refresh Data</button>
      </div>
    </div>

    <!-- VIEW 1: DASHBOARD & ROOMS -->
    <section id="view-dashboard" class="view active">
      <div class="kpis">
        <div class="kpi"><div class="label">Total Rooms</div><div class="val" id="kpiTotal">0</div></div>
        <div class="kpi"><div class="label">Available Now</div><div class="val" style="color:var(--ok)" id="kpiAvail">0</div></div>
        <div class="kpi"><div class="label">Reserved / Occupied</div><div class="val" style="color:var(--accent)" id="kpiBusy">0</div></div>
        <div class="kpi"><div class="label">Active Reservations</div><div class="val" style="color:var(--warn)" id="kpiRes">0</div></div>
      </div>

      <div class="card">
        <div class="filter-bar">
          <h3 style="margin:0; margin-right:auto;">Room Inventory</h3>
          <select id="filterCat" onchange="renderRooms()">
            <option value="">All Categories</option>
            <option value="STANDARD">Standard</option>
            <option value="DELUXE">Deluxe</option>
            <option value="SUITE">Suite</option>
            <option value="EXECUTIVE">Executive</option>
          </select>
          <select id="filterStatus" onchange="renderRooms()">
            <option value="">All Statuses</option>
            <option value="Available">Available</option>
            <option value="Reserved">Reserved</option>
            <option value="Occupied">Occupied</option>
            <option value="Under Maintenance">Under Maintenance</option>
          </select>
        </div>
        <table>
          <thead><tr><th>Room</th><th>Category</th><th>Floor</th><th>Capacity</th><th>Base Rate/Day</th><th>Status</th><th>Amenities</th></tr></thead>
          <tbody id="roomsBody"></tbody>
        </table>
      </div>
    </section>

    <!-- VIEW 2: SEARCH & BOOK -->
    <section id="view-booking" class="view">
      <div class="grid-2">
        <div class="card">
          <h3>1. Search Available Rooms</h3>
          <label>Check-in Date</label><input type="date" id="sIn" />
          <label>Check-out Date</label><input type="date" id="sOut" />
          <label>Room Category</label>
          <select id="sCat">
            <option value="">All Categories</option>
            <option value="STANDARD">Standard ($100/day)</option>
            <option value="DELUXE">Deluxe ($180/day + amenities)</option>
            <option value="SUITE">Suite ($320/day + lounge)</option>
            <option value="EXECUTIVE">Executive ($450/day + VIP)</option>
          </select>
          <button class="btn" onclick="searchRooms()">Search Availability</button>
          <div id="searchResults" style="margin-top:16px;"></div>
        </div>

        <div class="card">
          <h3>2. Create Reservation</h3>
          <label>Customer</label><select id="rCust"></select>
          <label>Room</label><select id="rRoom"></select>
          <label>Check-in Date</label><input type="date" id="rIn" />
          <label>Check-out Date</label><input type="date" id="rOut" />
          <button class="btn" onclick="createReservation()">Confirm Booking</button>
        </div>
      </div>
    </section>

    <!-- VIEW 3: RESERVATIONS & BILLING -->
    <section id="view-reservations" class="view">
      <div class="card">
        <h3>All Reservations</h3>
        <table>
          <thead><tr><th>Booking ID</th><th>Customer</th><th>Room</th><th>Dates</th><th>Season</th><th>Tariff</th><th>Extras</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody id="resBody"></tbody>
        </table>
      </div>
    </section>

    <!-- VIEW 4: CUSTOMERS -->
    <section id="view-customers" class="view">
      <div class="grid-2">
        <div class="card">
          <h3>Register New Customer</h3>
          <label>Full Name</label><input id="cName" placeholder="e.g. Diana Prince" />
          <label>ID Type</label>
          <select id="cIdType">
            <option value="Passport">Passport</option>
            <option value="Driver License">Driver License</option>
            <option value="National ID">National ID</option>
          </select>
          <label>ID Number</label><input id="cIdNum" placeholder="e.g. P-55290" />
          <label>Phone</label><input id="cPhone" placeholder="555-2040" />
          <label>Email</label><input id="cEmail" placeholder="diana@example.com" />
          <button class="btn" onclick="registerCustomer()">Register Customer</button>
        </div>
        <div class="card">
          <h3>Registered Customers</h3>
          <table>
            <thead><tr><th>ID</th><th>Name</th><th>Identification</th><th>Contact</th></tr></thead>
            <tbody id="custBody"></tbody>
          </table>
        </div>
      </div>
    </section>

    <!-- VIEW 5: CONCURRENCY TEST -->
    <section id="view-concurrency" class="view">
      <div class="card">
        <h3>Multithreaded Concurrent Reservation Simulation</h3>
        <p style="color:var(--muted); font-size:0.9rem; line-height:1.5;">
          Launches 4 simultaneous threads via <code>ExecutorService</code>: 3 threads compete to book
          <strong>Room 401</strong> for the same dates, and 1 thread books <strong>Room 101</strong>.
          Synchronization ensures only one thread wins Room 401 while the others receive a clean conflict exception.
        </p>
        <button class="btn" onclick="runConcurrentDemo()">▶ Run Concurrent Simulation</button>
        <pre id="concurrentLog" style="margin-top:16px; display:none;"></pre>
      </div>
    </section>

    <!-- VIEW 6: REPORT AN ISSUE -->
    <section id="view-issues" class="view">
      <div class="card">
        <h3>Submit a Support Issue</h3>
        <div id="issueBanner" class="alert"></div>
        <form id="issueForm" onsubmit="submitIssueForm(event)" novalidate>
          <div class="grid-2">
            <div>
              <label for="iTitle">Issue Title <span class="req">*</span></label>
              <input id="iTitle" placeholder="Short description of the problem" />
              <div class="field-error" id="errTitle">Please enter an issue title.</div>
            </div>
            <div>
              <label for="iCategory">Issue Category <span class="req">*</span></label>
              <select id="iCategory">
                <option value="">-- Select Category --</option>
                <option value="Room Management">Room Management</option>
                <option value="Reservation / Booking">Reservation / Booking</option>
                <option value="Customer Management">Customer Management</option>
                <option value="Check-in / Check-out">Check-in / Check-out</option>
                <option value="Billing and Payments">Billing and Payments</option>
                <option value="Website / Technical Problem">Website / Technical Problem</option>
                <option value="Other">Other</option>
              </select>
              <div class="field-error" id="errCategory">Please select an issue category.</div>
            </div>
            <div>
              <label for="iPriority">Priority <span class="req">*</span></label>
              <select id="iPriority">
                <option value="">-- Select Priority --</option>
                <option value="Low">Low</option>
                <option value="Medium">Medium</option>
                <option value="High">High</option>
                <option value="Critical">Critical</option>
              </select>
              <div class="field-error" id="errPriority">Please select a priority level.</div>
            </div>
            <div>
              <label for="iEmail">Contact Email <span class="req">*</span></label>
              <input id="iEmail" type="email" placeholder="you@example.com" />
              <div class="field-error" id="errEmail">Please enter a valid contact email address.</div>
            </div>
            <div>
              <label for="iBookingId">Related Booking ID (Optional)</label>
              <input id="iBookingId" placeholder="e.g. BKG-1001" />
            </div>
            <div>
              <label for="iRoomNumber">Room Number (Optional)</label>
              <input id="iRoomNumber" placeholder="e.g. 201" />
            </div>
          </div>

          <label for="iDescription">Description <span class="req">*</span></label>
          <textarea id="iDescription" placeholder="Explain the issue in detail, including steps to reproduce..."></textarea>
          <div class="field-error" id="errDescription">Please provide a description of the issue.</div>

          <label for="iAttachment">Attachment (Screenshot or Supporting Document)</label>
          <input id="iAttachment" type="file" accept="image/*,.pdf,.doc,.docx,.txt" />

          <div class="form-actions">
            <button type="submit" class="btn">Submit Issue</button>
            <button type="button" class="btn btn-sec" onclick="resetIssueForm()">Reset Form</button>
            <button type="button" class="btn btn-err" onclick="cancelIssueForm()">Cancel</button>
          </div>
        </form>
      </div>

      <div class="card">
        <div class="filter-bar">
          <h3 style="margin:0; margin-right:auto;">My Reported Issues</h3>
          <input id="issueSearch" placeholder="Search by ID, title, room, booking..." style="width:240px;" oninput="renderIssuesTable()" />
          <select id="issueStatusFilter" onchange="renderIssuesTable()">
            <option value="">All Statuses</option>
            <option value="Open">Open</option>
            <option value="In Progress">In Progress</option>
            <option value="Resolved">Resolved</option>
            <option value="Closed">Closed</option>
          </select>
        </div>
        <div style="overflow-x:auto;">
          <table>
            <thead>
              <tr>
                <th>Issue ID</th>
                <th>Issue Title</th>
                <th>Category</th>
                <th>Priority</th>
                <th>Date Reported</th>
                <th>Status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody id="issuesBody"></tbody>
          </table>
        </div>
      </div>
    </section>
  </main>

  <!-- Modal for Charges & Final Bill -->
  <div class="modal-backdrop" id="modalBackdrop" onclick="if(event.target===this) closeModal()">
    <div class="modal">
      <div class="modal-header">
        <h3 id="modalTitle">Details</h3>
        <button class="btn btn-sec btn-sm" onclick="closeModal()">✕</button>
      </div>
      <div id="modalBody"></div>
    </div>
  </div>

  <div id="toast"></div>

<script>
let appState = { hotel:{}, rooms:[], customers:[], reservations:[] };

const viewMeta = {
  dashboard: ['Dashboard & Room Inventory', 'Real-time overview of hotel rooms, statuses, and occupancy'],
  booking: ['Search & Book Room', 'Check room availability by date and category, then allocate rooms'],
  reservations: ['Reservations & Billing', 'Manage check-in, food & additional service charges, and check-out'],
  customers: ['Customer Directory', 'Register new guests and view identification details'],
  concurrency: ['Concurrency & Synchronization', 'Test simultaneous multithreaded reservation requests'],
  issues: ['Report an Issue', 'Facing a problem? Submit an issue and our team will look into it.']
};

function switchView(name, btn) {
  document.querySelectorAll('.view').forEach(v => v.classList.remove('active'));
  document.getElementById('view-' + name).classList.add('active');
  document.querySelectorAll('.nav-btn').forEach(b => b.classList.remove('active'));
  if (btn) btn.classList.add('active');
  document.getElementById('viewTitle').textContent = viewMeta[name][0];
  document.getElementById('viewSub').textContent = viewMeta[name][1];
  document.getElementById('backToDashBtn').style.display = name === 'issues' ? 'inline-block' : 'none';
}

function goToDashboard() {
  switchView('dashboard', document.querySelector('.nav-btn'));
}

const today = new Date();
const fmt = d => d.toISOString().slice(0,10);
const addDays = (d, n) => { const x = new Date(d); x.setDate(x.getDate()+n); return fmt(x); };
document.getElementById('sIn').value = addDays(today, 2);
document.getElementById('sOut').value = addDays(today, 5);
document.getElementById('rIn').value = addDays(today, 2);
document.getElementById('rOut').value = addDays(today, 5);

function toast(msg, ok=true) {
  const el = document.getElementById('toast');
  el.textContent = msg;
  el.style.display = 'block';
  el.style.background = ok ? '#14532d' : '#7f1d1d';
  el.style.color = ok ? '#bbf7d0' : '#fecaca';
  setTimeout(() => el.style.display = 'none', 4000);
}

async function post(url, data) {
  const body = new URLSearchParams(data).toString();
  const res = await fetch(url, { method:'POST', headers:{'Content-Type':'application/x-www-form-urlencoded'}, body });
  return res.json();
}

async function loadState() {
  const res = await fetch('/api/state');
  appState = await res.json();

  document.getElementById('hotelName').textContent = appState.hotel.name;
  document.getElementById('hotelContact').textContent = `${appState.hotel.starRating}-Star • ${appState.hotel.phone}`;
  document.getElementById('hotelAddress').textContent = appState.hotel.address;

  document.getElementById('navRoomsCount').textContent = appState.rooms.length;
  document.getElementById('navResCount').textContent = appState.reservations.length;
  document.getElementById('navCustCount').textContent = appState.customers.length;
  document.getElementById('navIssuesCount').textContent = (appState.issues || []).length;
  renderIssuesTable();

  document.getElementById('kpiTotal').textContent = appState.rooms.length;
  document.getElementById('kpiAvail').textContent = appState.rooms.filter(r => r.status === 'Available').length;
  document.getElementById('kpiBusy').textContent = appState.rooms.filter(r => r.status === 'Reserved' || r.status === 'Occupied').length;
  document.getElementById('kpiRes').textContent = appState.reservations.filter(r => r.status === 'CONFIRMED' || r.status === 'CHECKED_IN').length;

  renderRooms();

  document.getElementById('rCust').innerHTML = appState.customers.map(c =>
    `<option value="${c.customerId}">${c.customerId} - ${c.fullName}</option>`).join('');
  document.getElementById('rRoom').innerHTML = appState.rooms.map(r =>
    `<option value="${r.roomNumber}">Room ${r.roomNumber} (${r.categoryLabel} - $${r.baseRate}/day)</option>`).join('');

  document.getElementById('custBody').innerHTML = appState.customers.map(c => `
    <tr>
      <td><strong>${c.customerId}</strong></td>
      <td>${c.fullName}</td>
      <td>${c.idType}: ${c.idNumber}</td>
      <td style="color:var(--muted)">${c.phone}<br>${c.email}</td>
    </tr>
  `).join('');

  document.getElementById('resBody').innerHTML = appState.reservations.length === 0
    ? '<tr><td colspan="9" style="color:var(--muted)">No reservations yet. Use "Search & Book Room" from the menu to create one.</td></tr>'
    : appState.reservations.map(b => `
      <tr>
        <td><strong>${b.bookingId}</strong></td>
        <td>${b.customerName}</td>
        <td>${b.roomNumber} (${b.category})</td>
        <td>${b.checkIn} → ${b.checkOut} (${b.nights}n)</td>
        <td>${b.season}</td>
        <td>$${b.roomTariff.toFixed(2)}</td>
        <td>$${b.extrasTotal.toFixed(2)}</td>
        <td>${b.statusLabel}</td>
        <td class="actions">
          ${b.status === 'CONFIRMED' ? `<button class="btn btn-sm btn-ok" onclick="checkIn('${b.bookingId}')">Check-In</button><button class="btn btn-sm btn-err" onclick="cancelRes('${b.bookingId}')">Cancel</button>` : ''}
          ${b.status === 'CHECKED_IN' ? `<button class="btn btn-sm btn-sec" onclick="openChargeModal('${b.bookingId}')">+ Add Charge</button><button class="btn btn-sm btn-warn" onclick="checkOut('${b.bookingId}')">Check-Out</button>` : ''}
          ${b.billInvoice ? `<button class="btn btn-sm btn-sec" onclick='showBillModal("${b.bookingId}", ${JSON.stringify(b.billInvoice)})'>View Bill</button>` : ''}
        </td>
      </tr>
    `).join('');
}

function renderRooms() {
  const cat = document.getElementById('filterCat').value;
  const st = document.getElementById('filterStatus').value;
  const filtered = appState.rooms.filter(r => (!cat || r.category === cat) && (!st || r.status === st));
  document.getElementById('roomsBody').innerHTML = filtered.map(r => `
    <tr>
      <td><strong>${r.roomNumber}</strong></td>
      <td>${r.categoryLabel}</td>
      <td>Floor ${r.floor}</td>
      <td>${r.capacity} guests</td>
      <td>$${r.baseRate.toFixed(2)}</td>
      <td><span class="badge b-${r.status.replace(/\\s+/g,'')}">${r.status}</span></td>
      <td style="color:var(--muted)">${r.amenities}</td>
    </tr>
  `).join('');
}

async function searchRooms() {
  const checkIn = document.getElementById('sIn').value;
  const checkOut = document.getElementById('sOut').value;
  const res = await post('/api/search', {
    checkIn, checkOut, category: document.getElementById('sCat').value
  });
  if (!res.ok) return toast(res.error, false);
  const el = document.getElementById('searchResults');
  if (res.rooms.length === 0) {
    el.innerHTML = '<div style="color:var(--warn)">No rooms available for those dates.</div>';
    return;
  }
  el.innerHTML = `<table><thead><tr><th>Room</th><th>Category</th><th>Rate</th><th></th></tr></thead><tbody>` +
    res.rooms.map(r => `
      <tr>
        <td><strong>${r.roomNumber}</strong> (Floor ${r.floor})</td>
        <td>${r.category}</td>
        <td>$${r.baseRate}/day</td>
        <td><button class="btn btn-sm" onclick="selectForBooking('${r.roomNumber}','${checkIn}','${checkOut}')">Select</button></td>
      </tr>
    `).join('') + `</tbody></table>`;
}

function selectForBooking(roomNumber, checkIn, checkOut) {
  document.getElementById('rRoom').value = roomNumber;
  document.getElementById('rIn').value = checkIn;
  document.getElementById('rOut').value = checkOut;
  toast('Selected Room ' + roomNumber + ' for booking');
}

async function createReservation() {
  const res = await post('/api/reservations', {
    customerId: document.getElementById('rCust').value,
    roomNumber: document.getElementById('rRoom').value,
    checkIn: document.getElementById('rIn').value,
    checkOut: document.getElementById('rOut').value
  });
  toast(res.ok ? res.message : res.error, res.ok);
  loadState();
}

async function registerCustomer() {
  const res = await post('/api/customers', {
    fullName: document.getElementById('cName').value,
    idType: document.getElementById('cIdType').value,
    idNumber: document.getElementById('cIdNum').value,
    phone: document.getElementById('cPhone').value,
    email: document.getElementById('cEmail').value
  });
  toast(res.ok ? res.message : res.error, res.ok);
  if (res.ok) {
    document.getElementById('cName').value = '';
    document.getElementById('cIdNum').value = '';
    document.getElementById('cPhone').value = '';
    document.getElementById('cEmail').value = '';
  }
  loadState();
}

async function checkIn(bookingId) {
  const res = await post('/api/checkin', { bookingId });
  toast(res.ok ? res.message : res.error, res.ok);
  loadState();
}

function openChargeModal(bookingId) {
  document.getElementById('modalTitle').textContent = 'Add Charge to ' + bookingId;
  document.getElementById('modalBody').innerHTML = `
    <label>Charge Type</label>
    <select id="mType">
      <option value="FOOD">Food & Dining</option>
      <option value="ADDITIONAL_SERVICE">Additional Service (Spa, Laundry, Transfer)</option>
    </select>
    <label>Description</label>
    <input id="mDesc" value="Room Service Dinner" />
    <label>Amount ($)</label>
    <input id="mAmt" type="number" step="0.01" value="45.00" />
    <button class="btn" onclick="submitCharge('${bookingId}')">Add Charge</button>
  `;
  document.getElementById('modalBackdrop').style.display = 'flex';
}

async function submitCharge(bookingId) {
  const res = await post('/api/charge', {
    bookingId,
    type: document.getElementById('mType').value,
    description: document.getElementById('mDesc').value,
    amount: document.getElementById('mAmt').value
  });
  toast(res.ok ? res.message : res.error, res.ok);
  closeModal();
  loadState();
}

async function checkOut(bookingId) {
  const res = await post('/api/checkout', { bookingId });
  toast(res.ok ? res.message : res.error, res.ok);
  if (res.ok && res.invoice) showBillModal(bookingId, res.invoice);
  loadState();
}

async function cancelRes(bookingId) {
  const res = await post('/api/cancel', { bookingId });
  toast(res.ok ? res.message : res.error, res.ok);
  loadState();
}

async function runConcurrentDemo() {
  const res = await post('/api/concurrent-demo', {});
  const pre = document.getElementById('concurrentLog');
  pre.style.display = 'block';
  pre.textContent = res.logs.join('\\n');
  loadState();
}

function showBillModal(bookingId, invoice) {
  document.getElementById('modalTitle').textContent = 'Final Bill — ' + bookingId;
  document.getElementById('modalBody').innerHTML = `<pre>${invoice}</pre>`;
  document.getElementById('modalBackdrop').style.display = 'flex';
}

function closeModal() {
  document.getElementById('modalBackdrop').style.display = 'none';
}

function clearIssueErrors() {
  ['errTitle','errCategory','errPriority','errEmail','errDescription'].forEach(id => {
    document.getElementById(id).style.display = 'none';
  });
}

function showIssueBanner(msg, ok) {
  const b = document.getElementById('issueBanner');
  b.textContent = msg;
  b.className = 'alert ' + (ok ? 'alert-ok' : 'alert-err');
  b.style.display = 'block';
}

async function submitIssueForm(e) {
  e.preventDefault();
  clearIssueErrors();
  document.getElementById('issueBanner').style.display = 'none';

  const title = document.getElementById('iTitle').value.trim();
  const category = document.getElementById('iCategory').value;
  const priority = document.getElementById('iPriority').value;
  const contactEmail = document.getElementById('iEmail').value.trim();
  const bookingId = document.getElementById('iBookingId').value.trim();
  const roomNumber = document.getElementById('iRoomNumber').value.trim();
  const description = document.getElementById('iDescription').value.trim();
  const fileInput = document.getElementById('iAttachment');

  let valid = true;
  if (!title) { document.getElementById('errTitle').style.display = 'block'; valid = false; }
  if (!category) { document.getElementById('errCategory').style.display = 'block'; valid = false; }
  if (!priority) { document.getElementById('errPriority').style.display = 'block'; valid = false; }
  if (!contactEmail || !/^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$/.test(contactEmail)) {
    document.getElementById('errEmail').style.display = 'block'; valid = false;
  }
  if (!description) { document.getElementById('errDescription').style.display = 'block'; valid = false; }

  if (!valid) {
    showIssueBanner('Please fill in all required fields before submitting.', false);
    return;
  }

  const attachmentName = (fileInput.files && fileInput.files[0]) ? fileInput.files[0].name : '';
  const res = await post('/api/issues', {
    title, category, priority, bookingId, roomNumber, description, attachmentName, contactEmail
  });
  if (!res.ok) {
    showIssueBanner(res.error, false);
    return toast(res.error, false);
  }
  document.getElementById('issueForm').reset();
  showIssueBanner(res.message, true);
  toast('Issue ' + res.issueId + ' submitted');
  loadState();
}

function resetIssueForm() {
  document.getElementById('issueForm').reset();
  clearIssueErrors();
  document.getElementById('issueBanner').style.display = 'none';
}

function cancelIssueForm() {
  resetIssueForm();
  goToDashboard();
}

function viewIssueDetails(issueId) {
  const issue = (appState.issues || []).find(x => x.issueId === issueId);
  if (!issue) return;
  document.getElementById('modalTitle').textContent = 'Issue Details — ' + issue.issueId;
  document.getElementById('modalBody').innerHTML = `
    <div style="display:grid; gap:8px; font-size:0.9rem;">
      <div><strong>Title:</strong> ${issue.title}</div>
      <div><strong>Category:</strong> ${issue.category}</div>
      <div><strong>Priority:</strong> <span class="badge b-${issue.priority}">${issue.priority}</span></div>
      <div><strong>Status:</strong> <span class="badge b-${issue.status.replace(/\\s+/g,'')}">${issue.status}</span></div>
      <div><strong>Date Reported:</strong> ${issue.dateReported}</div>
      <div><strong>Contact Email:</strong> ${issue.contactEmail}</div>
      <div><strong>Related Booking ID:</strong> ${issue.bookingId || '—'}</div>
      <div><strong>Room Number:</strong> ${issue.roomNumber || '—'}</div>
      <div><strong>Attachment:</strong> ${issue.attachmentName || 'None'}</div>
      <div><strong>Description:</strong><pre style="margin-top:6px; white-space:pre-wrap;">${issue.description}</pre></div>
    </div>
  `;
  document.getElementById('modalBackdrop').style.display = 'flex';
}

function renderIssuesTable() {
  const list = appState.issues || [];
  const q = (document.getElementById('issueSearch').value || '').toLowerCase().trim();
  const st = document.getElementById('issueStatusFilter').value;
  const filtered = list.filter(i => {
    if (st && i.status !== st) return false;
    if (!q) return true;
    return i.issueId.toLowerCase().includes(q)
      || i.title.toLowerCase().includes(q)
      || (i.bookingId && i.bookingId.toLowerCase().includes(q))
      || (i.roomNumber && i.roomNumber.toLowerCase().includes(q));
  });

  document.getElementById('issuesBody').innerHTML = filtered.length === 0
    ? '<tr><td colspan="7" style="color:var(--muted)">No reported issues match your filter.</td></tr>'
    : filtered.map(i => `
      <tr>
        <td><strong>${i.issueId}</strong></td>
        <td>${i.title}</td>
        <td>${i.category}</td>
        <td><span class="badge b-${i.priority}">${i.priority}</span></td>
        <td>${i.dateReported}</td>
        <td><span class="badge b-${i.status.replace(/\\s+/g,'')}">${i.status}</span></td>
        <td><button class="btn btn-sm btn-sec" onclick="viewIssueDetails('${i.issueId}')">View Details</button></td>
      </tr>
    `).join('');
}

loadState();
</script>
</body>
</html>
""";
    }
}
