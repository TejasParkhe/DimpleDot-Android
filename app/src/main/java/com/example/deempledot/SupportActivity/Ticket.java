package com.example.deempledot.SupportActivity;


public class Ticket {
    private String id;
    private String subject;
    private String description;
    private String status; // "Open", "Closed", "Pending"
    private long timestamp;

    public Ticket() {}

    public Ticket(String id, String subject, String description) {
        this.id = id;
        this.subject = subject;
        this.description = description;
        this.status = "Open";
        this.timestamp = System.currentTimeMillis();
    }

    public String getId() { return id; }
    public String getSubject() { return subject; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public long getTimestamp() { return timestamp; }
}