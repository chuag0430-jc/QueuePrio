package com.example.queueprio.model;

import com.example.queueprio.datastructures.DoublyLinkedList;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class Complaint {
    public String trackingCode;
    public String firstName;
    public String lastName;
    public String suffix;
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
    public boolean countedAsRepeat = false;
    public DoublyLinkedList statusHistory;

    // Structured constructor (used by Resident Submission Form & Staff Entry Mode)
    public Complaint(String trackingCode, String firstName, String lastName, String suffix,
                     String contactNumber, String category, String complaintType,
                     String location, String description, String receivedThrough,
                     String status, String referral, LocalDateTime dateReceived) {
        this.trackingCode = trackingCode;
        setStructuredName(firstName, lastName, suffix);
        this.contactNumber = contactNumber == null ? "" : contactNumber.trim();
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
        this.statusHistory.add(formattedDate, "Recorded as " + status, "Complaint recorded (" + receivedThrough + ")");
    }

    // Backward-compatible constructor (used by preloadSampleData & Data File loader)
    public Complaint(String trackingCode, String complainantName, String contactNumber, String category,
                     String complaintType, String location, String description, String receivedThrough,
                     String status, String referral, LocalDateTime dateReceived) {
        this.trackingCode = trackingCode;
        parseAndSetFullName(complainantName);
        this.contactNumber = contactNumber == null ? "" : contactNumber.trim();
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

    public void setStructuredName(String first, String last, String suf) {
        this.firstName = first == null ? "" : first.trim();
        this.lastName = last == null ? "" : last.trim();
        this.suffix = (suf == null || suf.isBlank() || "None".equalsIgnoreCase(suf.trim())) ? "" : suf.trim();

        StringBuilder sb = new StringBuilder();
        if (!this.firstName.isEmpty()) sb.append(this.firstName);
        if (!this.lastName.isEmpty()) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(this.lastName);
        }
        if (!this.suffix.isEmpty()) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(this.suffix);
        }
        this.complainantName = sb.toString();
    }

    private void parseAndSetFullName(String fullName) {
        String clean = fullName == null ? "" : fullName.trim();
        this.complainantName = clean;
        this.suffix = "";
        if (clean.isEmpty()) {
            this.firstName = "";
            this.lastName = "";
            return;
        }
        String[] parts = clean.split("\\s+");
        if (parts.length == 1) {
            this.firstName = parts[0];
            this.lastName = "";
        } else {
            this.firstName = parts[0];
            this.lastName = String.join(" ", java.util.Arrays.copyOfRange(parts, 1, parts.length));
        }
    }

    public boolean isAwaitingDuplicateReview() {
        return candidateParentCode != null && !candidateParentCode.isBlank();
    }

    public boolean isConfirmedRepeat() {
        return confirmedParentCode != null && !confirmedParentCode.isBlank();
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
        long hours = Math.max(0, ChronoUnit.HOURS.between(dateReceived, LocalDateTime.now()));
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
        if (isOverdue() || score >= 80) return "CRITICAL";
        if (score >= 50) return "HIGH";
        if (score >= 25) return "MEDIUM";
        return "LOW";
    }

    public long getRawWaitingHours() {
        return Math.max(0, ChronoUnit.HOURS.between(dateReceived, LocalDateTime.now()));
    }

    public boolean isOverdue() {
        return getRawWaitingHours() > 48 && !"Resolved".equalsIgnoreCase(status);
    }

    public String getWaitingDisplay() {
        long hours = getRawWaitingHours();
        return isOverdue() ? hours + " h OVERDUE" : hours + " h";
    }

    /**
     * Canonical ranking rule shared by ComplaintMergeSort, BinaryMaxHeap, and PriorityOrderedQueue:
     * 1. Overdue unresolved complaints (> 48h) first
     * 2. Among overdue complaints, oldest first (higher raw waiting hours first)
     * 3. Otherwise, highest priority score first
     * 4. Deterministic tie-breaker: earlier filing timestamp first, then tracking code
     */
    public static int comparePriority(Complaint a, Complaint b) {
        if (a == b) return 0;
        if (a == null) return 1;
        if (b == null) return -1;

        boolean aOver = a.isOverdue();
        boolean bOver = b.isOverdue();

        if (aOver && !bOver) return -1;
        if (!aOver && bOver) return 1;

        if (aOver && bOver) {
            int waitCmp = Long.compare(b.getRawWaitingHours(), a.getRawWaitingHours());
            if (waitCmp != 0) return waitCmp;
        }

        int scoreCmp = Integer.compare(b.calculatePriorityScore(), a.calculatePriorityScore());
        if (scoreCmp != 0) return scoreCmp;

        int timeCmp = a.dateReceived.compareTo(b.dateReceived);
        if (timeCmp != 0) return timeCmp;

        return a.trackingCode.compareToIgnoreCase(b.trackingCode);
    }
}