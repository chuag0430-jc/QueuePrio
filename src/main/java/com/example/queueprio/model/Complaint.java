package com.example.queueprio.model;

import com.example.queueprio.datastructures.DoublyLinkedList;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class Complaint {
    public String trackingCode;
    public String complainantName;
    public String contactNumber;
    public String category;
    public String complaintType;
    public String location;
    public String description;
    public String receivedThrough;
    public String status;
    public String referral;
    public LocalDateTime dateReceived;
    public int reportCount = 1;
    public String candidateParentCode = null;
    public String confirmedParentCode = null;
    public DoublyLinkedList statusHistory;

    public Complaint(String trackingCode, String complainantName, String contactNumber, String category,
                     String complaintType, String location, String description, String receivedThrough,
                     String status, String referral, LocalDateTime dateReceived) {
        this.trackingCode = trackingCode;
        this.complainantName = complainantName;
        this.contactNumber = contactNumber;
        this.category = category;
        this.complaintType = complaintType;
        this.location = location;
        this.description = description;
        this.receivedThrough = receivedThrough;
        this.status = status;
        this.referral = referral;
        this.dateReceived = dateReceived;
        this.statusHistory = new DoublyLinkedList();

        String formattedDate = dateReceived.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        this.statusHistory.add(formattedDate, "Recorded as " + status, "Complaint recorded by staff (" + receivedThrough + ")");
    }

    public int getCategoryPoints() {
        switch (category) {
            case "Drainage": return 40;
            case "Road": return 30;
            case "Dumping": return 25;
            case "Streetlight": return 20;
            case "Community Dispute": return 35;
            default: return 10;
        }
    }

    public long getWaitingHours() {
        long hours = ChronoUnit.HOURS.between(dateReceived, LocalDateTime.now());
        return Math.min(hours, 48);
    }

    public int calculatePriorityScore() {
        int catPoints = getCategoryPoints();
        int reportPoints = reportCount * 8;
        long waitingPoints = getWaitingHours();
        return catPoints + reportPoints + (int) waitingPoints;
    }

    public String getClassification() {
        int score = calculatePriorityScore();
        if (score >= 80) return "CRITICAL";
        if (score >= 50) return "HIGH";
        if (score >= 25) return "MEDIUM";
        return "LOW";
    }

    public long getRawWaitingHours() {
        return ChronoUnit.HOURS.between(dateReceived, LocalDateTime.now());
    }

    public boolean isOverdue() {
        return getRawWaitingHours() > 48 && !"Resolved".equalsIgnoreCase(status);
    }

    public String getWaitingDisplay() {
        long hours = getRawWaitingHours();
        return isOverdue() ? hours + " h OVERDUE" : hours + " h";
    }
    /**
     * Ranking rule:
     * 1. Overdue complaints first
     * 2. Among overdue complaints, oldest first (higher waiting hours first)
     * 3. Otherwise, highest priority score first
     */
    public static int comparePriority(Complaint a, Complaint b) {
        boolean aOver = a.isOverdue();
        boolean bOver = b.isOverdue();

        if (aOver && !bOver) return -1;
        if (!aOver && bOver) return 1;

        if (aOver && bOver) {
            return Long.compare(b.getRawWaitingHours(), a.getRawWaitingHours());
        }
        return Integer.compare(b.calculatePriorityScore(), a.calculatePriorityScore());
    }
}