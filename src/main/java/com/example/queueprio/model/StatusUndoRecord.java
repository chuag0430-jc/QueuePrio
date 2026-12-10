package com.example.queueprio.model;

public class StatusUndoRecord {
    public Complaint complaint;
    public String oldStatus;
    public String newStatus;

    public StatusUndoRecord(Complaint c, String oldStatus, String newStatus) {
        this.complaint = c;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
    }
}