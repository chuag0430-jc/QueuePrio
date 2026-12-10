package com.example.queueprio.datastructures;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DoublyLinkedList {
    public static class HistoryNode {
        public String timestamp;
        public String change;
        public String note;
        public String data; // Kept for backward compatibility
        public HistoryNode next;
        public HistoryNode prev;

        public HistoryNode(String timestamp, String change, String note) {
            this.timestamp = timestamp;
            this.change = change;
            this.note = note;
            this.data = timestamp + " | " + change + (note == null || note.isEmpty() ? "" : " - " + note);
        }
    }

    public HistoryNode head = null;
    public HistoryNode tail = null;
    public int size = 0;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public void add(String change, String note) {
        add(LocalDateTime.now().format(FMT), change, note);
    }

    public void add(String timestamp, String change, String note) {
        HistoryNode newNode = new HistoryNode(timestamp, change, note);
        if (head == null) {
            head = newNode;
            tail = newNode;
        } else {
            tail.next = newNode;
            newNode.prev = tail;
            tail = newNode;
        }
        size++;
    }

    public void add(String data) {
        String ts = LocalDateTime.now().format(FMT);
        if (data.contains(": ")) {
            String[] parts = data.split(": ", 2);
            add(ts, parts[0], parts[1]);
        } else {
            add(ts, data, "—");
        }
    }
}