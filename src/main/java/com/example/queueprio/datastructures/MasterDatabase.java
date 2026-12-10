package com.example.queueprio.datastructures;

import com.example.queueprio.model.Complaint;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class MasterDatabase {
    private Complaint[] elements = new Complaint[10];
    private int size = 0;

    public Complaint insert(Complaint c) {

        for (int i = 0; i < size; i++) {
            Complaint existing = elements[i];
            boolean isOpen = !"Resolved".equalsIgnoreCase(existing.status);
            long daysApart = Math.abs(ChronoUnit.DAYS.between(existing.dateReceived, c.dateReceived));

            if (isOpen && existing.candidateParentCode == null && existing.confirmedParentCode == null
                    && existing.category.equals(c.category)
                    && existing.location.equalsIgnoreCase(c.location)
                    && daysApart <= 7) {

                c.candidateParentCode = existing.trackingCode;
                c.statusHistory.add("Held for duplicate review", "Possible repeat of " + existing.trackingCode);
                break;
            }
        }

        if (size >= elements.length) {
            Complaint[] newArr = new Complaint[elements.length * 2];
            System.arraycopy(elements, 0, newArr, 0, elements.length);
            elements = newArr;
        }
        elements[size++] = c;
        return c;
    }

    public Complaint searchByCode(String code) {
        for (int i = 0; i < size; i++) {
            if (elements[i].trackingCode.equalsIgnoreCase(code)) {
                return elements[i];
            }
        }
        return null;
    }

    public Complaint[] masterList() {
        Complaint[] active = new Complaint[size];
        System.arraycopy(elements, 0, active, 0, size);
        return active;
    }

    public List<Complaint> getPendingRepeatReviews() {
        List<Complaint> pending = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            if (elements[i].candidateParentCode != null) {
                pending.add(elements[i]);
            }
        }
        return pending;
    }

    public void confirmRepeat(Complaint candidate) {
        if (candidate == null || candidate.candidateParentCode == null) return;
        Complaint parent = searchByCode(candidate.candidateParentCode);
        if (parent != null) {
            parent.reportCount++;
            parent.statusHistory.add("Repeat confirmed (" + candidate.trackingCode + ")",
                    "Linked duplicate report; similar reports now " + parent.reportCount);
        }
        candidate.confirmedParentCode = candidate.candidateParentCode;
        candidate.candidateParentCode = null;
        candidate.statusHistory.add("Confirmed as repeat",
                "Linked to " + candidate.confirmedParentCode + "; tracking code remains valid");
    }

    public void rejectRepeat(Complaint candidate) {
        if (candidate == null || candidate.candidateParentCode == null) return;
        String formerCandidate = candidate.candidateParentCode;
        candidate.candidateParentCode = null;
        candidate.statusHistory.add("Marked as separate fault",
                "Reviewed against " + formerCandidate + " and kept independent");
    }
    public void clear() {
        elements = new Complaint[10];
        size = 0;
    }

    public void replaceAll(java.util.List<Complaint> newRecords) {
        clear();
        for (Complaint c : newRecords) {
            if (size >= elements.length) {
                Complaint[] newArr = new Complaint[elements.length * 2];
                System.arraycopy(elements, 0, newArr, 0, elements.length);
                elements = newArr;
            }
            elements[size++] = c;
        }
    }
}