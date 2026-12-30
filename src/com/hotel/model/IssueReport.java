package com.hotel.model;

import java.time.LocalDate;

/**
 * Represents a support issue reported by a user or staff member.
 */
public class IssueReport {
    private final String issueId;
    private final String title;
    private final String category;
    private final String priority;
    private final String bookingId;
    private final String roomNumber;
    private final String description;
    private final String attachmentName;
    private final String contactEmail;
    private final LocalDate dateReported;
    private String status;

    public IssueReport(String issueId, String title, String category, String priority,
                       String bookingId, String roomNumber, String description,
                       String attachmentName, String contactEmail) {
        this.issueId = issueId;
        this.title = title;
        this.category = category;
        this.priority = priority;
        this.bookingId = bookingId == null ? "" : bookingId;
        this.roomNumber = roomNumber == null ? "" : roomNumber;
        this.description = description;
        this.attachmentName = attachmentName == null ? "" : attachmentName;
        this.contactEmail = contactEmail;
        this.dateReported = LocalDate.now();
        this.status = "Open";
    }

    public String getIssueId() { return issueId; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getPriority() { return priority; }
    public String getBookingId() { return bookingId; }
    public String getRoomNumber() { return roomNumber; }
    public String getDescription() { return description; }
    public String getAttachmentName() { return attachmentName; }
    public String getContactEmail() { return contactEmail; }
    public LocalDate getDateReported() { return dateReported; }
    public String getStatus() { return status; }

    public void setStatus(String status) {
        this.status = status;
    }
}
