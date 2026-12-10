package com.example.queueprio.datastructures;

import com.example.queueprio.model.Complaint;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class CircularQueue {
    private final Complaint[] buffer;
    private int head = 0, tail = 0, count = 0, capacity;

    public CircularQueue(int capacity) {
        this.capacity = capacity;
        this.buffer = new Complaint[capacity];
    }

    public boolean enqueue(Complaint c) {
        if (count == capacity) return false;
        buffer[tail] = c;
        tail = (tail + 1) % capacity;
        count++;
        return true;
    }

    public Complaint dequeue() {
        if (count == 0) return null;
        Complaint c = buffer[head];
        head = (head + 1) % capacity;
        count--;
        return c;
    }

    public boolean isFull() { return count == capacity; }
    public boolean isEmpty() { return count == 0; }
    public int size() { return count; }

    public ObservableList<Complaint> getAllItems() {
        ObservableList<Complaint> list = FXCollections.observableArrayList();
        for (int i = 0; i < count; i++) {
            list.add(buffer[(head + i) % capacity]);
        }
        return list;
    }
}