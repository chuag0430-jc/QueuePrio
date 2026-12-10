package com.example.queueprio.datastructures;

import com.example.queueprio.model.Complaint;
import java.util.ArrayList;
import java.util.List;

public class PriorityOrderedQueue {
    private static class Node {
        Complaint complaint;
        Node next;
        Node(Complaint c) { this.complaint = c; }
    }
    private Node head = null;

    public void insert(Complaint c) {
        Node newNode = new Node(c);
        if (head == null || Complaint.comparePriority(c, head.complaint) < 0) {
            newNode.next = head;
            head = newNode;
        } else {
            Node curr = head;
            while (curr.next != null && Complaint.comparePriority(curr.next.complaint, c) <= 0) {
                curr = curr.next;
            }
            newNode.next = curr.next;
            curr.next = newNode;
        }
    }

    public void rebuild(Complaint[] allComplaints) {
        head = null;
        for (Complaint c : allComplaints) {
            insert(c);
        }
    }

    public List<Complaint> toList() {
        List<Complaint> list = new ArrayList<>();
        Node curr = head;
        while (curr != null) {
            list.add(curr.complaint);
            curr = curr.next;
        }
        return list;
    }
}