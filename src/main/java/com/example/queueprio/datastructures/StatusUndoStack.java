package com.example.queueprio.datastructures;

import com.example.queueprio.model.StatusUndoRecord;

public class StatusUndoStack {
    private static class StackNode {
        StatusUndoRecord record;
        StackNode next;
        StackNode(StatusUndoRecord r) { this.record = r; }
    }

    private StackNode top = null;

    public void push(StatusUndoRecord r) {
        StackNode newNode = new StackNode(r);
        newNode.next = top;
        top = newNode;
    }

    public StatusUndoRecord pop() {
        if (top == null) return null;
        StatusUndoRecord r = top.record;
        top = top.next;
        return r;
    }

    public boolean isEmpty() {
        return top == null;
    }
}