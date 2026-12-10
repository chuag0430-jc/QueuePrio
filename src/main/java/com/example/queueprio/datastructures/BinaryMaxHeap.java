package com.example.queueprio.datastructures;

import com.example.queueprio.model.Complaint;

public class BinaryMaxHeap {
    private Complaint[] heap;
    private int size;
    private int capacity;

    public BinaryMaxHeap(int capacity) {
        this.capacity = capacity;
        this.size = 0;
        this.heap = new Complaint[capacity];
    }

    public void insert(Complaint c) {
        if (size >= heap.length) {
            heap = java.util.Arrays.copyOf(heap, heap.length * 2);
        }
        capacity = heap.length;
        heap[size] = c;
        siftUp(size);
        size++;
    }

    private void siftUp(int index) {
        int parent = (index - 1) / 2;
        while (index > 0 && heap[index].calculatePriorityScore() > heap[parent].calculatePriorityScore()) {
            Complaint temp = heap[index];
            heap[index] = heap[parent];
            heap[parent] = temp;
            index = parent;
            parent = (index - 1) / 2;
        }
    }
    public void rebuild(Complaint[] allComplaints) {
        this.size = 0;
        this.heap = new Complaint[Math.max(capacity, allComplaints.length + 10)];
        for (Complaint c : allComplaints) {
            insert(c);
        }
    }

    public int getHeight() {
        if (size == 0) return 0;
        return (int) (Math.log(size) / Math.log(2)) + 1;
    }
}