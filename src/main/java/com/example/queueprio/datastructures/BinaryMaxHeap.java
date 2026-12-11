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
        if (c == null) return;
        if (size >= heap.length) {
            heap = java.util.Arrays.copyOf(heap, heap.length * 2);
        }
        capacity = heap.length;
        heap[size] = c;
        siftUp(size);
        size++;
    }

    public Complaint peek() {
        return size == 0 ? null : heap[0];
    }

    public Complaint extractMax() {
        if (size == 0) return null;
        Complaint top = heap[0];
        size--;
        if (size > 0) {
            heap[0] = heap[size];
            heap[size] = null;
            siftDown(0);
        } else {
            heap[0] = null;
        }
        return top;
    }

    // Uses Complaint.comparePriority so heap ordering matches ComplaintMergeSort exactly
    private void siftUp(int index) {
        int parent = (index - 1) / 2;
        while (index > 0 && Complaint.comparePriority(heap[index], heap[parent]) < 0) {
            Complaint temp = heap[index];
            heap[index] = heap[parent];
            heap[parent] = temp;
            index = parent;
            parent = (index - 1) / 2;
        }
    }

    private void siftDown(int index) {
        while (true) {
            int left = 2 * index + 1;
            int right = 2 * index + 2;
            int highest = index;

            if (left < size && Complaint.comparePriority(heap[left], heap[highest]) < 0) {
                highest = left;
            }
            if (right < size && Complaint.comparePriority(heap[right], heap[highest]) < 0) {
                highest = right;
            }
            if (highest != index) {
                Complaint temp = heap[index];
                heap[index] = heap[highest];
                heap[highest] = temp;
                index = highest;
            } else {
                break;
            }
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