package com.example.queueprio.datastructures;

import com.example.queueprio.model.Complaint;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class MasterDatabase {
    private Complaint[] elements = new Complaint[10];
    private int size = 0;
    private final CodeIndex codeIndex = new CodeIndex();

    public CodeIndex getCodeIndex() {
        return codeIndex;
    }

    public String generateUniqueTrackingCode() {
        for (int attempt = 0; attempt < 5000; attempt++) {
            int num = ThreadLocalRandom.current().nextInt(1000, 10000);
            String candidate = "BC-" + String.format("%04d", num);
            if (!codeIndex.contains(candidate)) {
                return candidate;
            }
        }

        int fallback = 1000;
        while (codeIndex.contains("BC-" + fallback)) {
            fallback++;
        }
        return "BC-" + fallback;
    }

    public Complaint insert(Complaint c) {
        if (c.trackingCode == null || c.trackingCode.isBlank() || codeIndex.contains(c.trackingCode)) {
            c.trackingCode = generateUniqueTrackingCode();
        }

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
        int insertedIndex = size;
        elements[size++] = c;
        codeIndex.put(c.trackingCode, insertedIndex);
        return c;
    }

    public Complaint searchByCode(String code) {
        int pos = codeIndex.get(code);
        if (pos < 0 || pos >= size) {
            return null;
        }
        return elements[pos];
    }

    public Complaint[] masterList() {
        Complaint[] active = new Complaint[size];
        System.arraycopy(elements, 0, active, 0, size);
        return active;
    }

    /**
     * Returns complaints ready for the actionable ranked queue:
     * excludes unreviewed duplicate candidates while keeping confirmed repeats visible.
     */
    public Complaint[] actionableQueueList() {
        List<Complaint> actionable = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            if (!elements[i].isAwaitingDuplicateReview()) {
                actionable.add(elements[i]);
            }
        }
        return actionable.toArray(new Complaint[0]);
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
        if (candidate.countedAsRepeat) {
            candidate.candidateParentCode = null;
            return;
        }

        Complaint parent = searchByCode(candidate.candidateParentCode);
        if (parent != null) {
            parent.reportCount++;
            parent.statusHistory.add("Repeat confirmed (" + candidate.trackingCode + ")",
                    "Linked duplicate report; similar reports now " + parent.reportCount);
        }
        candidate.confirmedParentCode = candidate.candidateParentCode;
        candidate.candidateParentCode = null;
        candidate.countedAsRepeat = true;
        candidate.statusHistory.add("Confirmed as repeat",
                "Linked to " + candidate.confirmedParentCode + "; tracking code remains valid");
    }

    public void rejectRepeat(Complaint candidate) {
        if (candidate == null || candidate.candidateParentCode == null) return;
        String formerCandidate = candidate.candidateParentCode;
        candidate.candidateParentCode = null;
        candidate.confirmedParentCode = null;
        candidate.countedAsRepeat = false;
        candidate.statusHistory.add("Marked as separate fault",
                "Reviewed against " + formerCandidate + " and kept independent");
    }

    public void clear() {
        elements = new Complaint[10];
        size = 0;
        codeIndex.clear();
    }

    public void replaceAll(java.util.List<Complaint> newRecords) {
        clear();
        for (Complaint c : newRecords) {
            if (size >= elements.length) {
                Complaint[] newArr = new Complaint[elements.length * 2];
                System.arraycopy(elements, 0, newArr, 0, elements.length);
                elements = newArr;
            }
            int idx = size;
            elements[size++] = c;
            codeIndex.put(c.trackingCode, idx);
        }
    }
}