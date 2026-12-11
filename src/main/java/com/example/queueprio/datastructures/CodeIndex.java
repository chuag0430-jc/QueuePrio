package com.example.queueprio.datastructures;

/**
 * Custom hash table with separate chaining mapping uppercase tracking codes
 * (e.g., "BC-0231") to their index in MasterDatabase.
 * Rehashes by doubling the bucket array whenever load factor exceeds 0.75.
 */
public class CodeIndex {

    private static class Entry {
        final String key;
        int position;
        Entry next;

        Entry(String key, int position, Entry next) {
            this.key = key;
            this.position = position;
            this.next = next;
        }
    }

    private static final int DEFAULT_BUCKETS = 16;
    private Entry[] buckets;
    private int count;

    public CodeIndex() {
        this(DEFAULT_BUCKETS);
    }

    public CodeIndex(int initialBuckets) {
        int cap = Math.max(4, initialBuckets);
        this.buckets = new Entry[cap];
        this.count = 0;
    }

    private String normalize(String code) {
        if (code == null) return null;
        String trimmed = code.trim();
        return trimmed.isEmpty() ? null : trimmed.toUpperCase();
    }

    private int hashOf(String normalizedKey) {
        int h = 0;
        for (int i = 0; i < normalizedKey.length(); i++) {
            h = 31 * h + normalizedKey.charAt(i);
        }
        return (h & 0x7fffffff) % buckets.length;
    }

    public void put(String code, int position) {
        String key = normalize(code);
        if (key == null) return;

        int b = hashOf(key);
        for (Entry e = buckets[b]; e != null; e = e.next) {
            if (e.key.equals(key)) {
                e.position = position;
                return;
            }
        }

        buckets[b] = new Entry(key, position, buckets[b]);
        count++;

        if (count > (buckets.length * 3) / 4) {
            rehash();
        }
    }

    public int get(String code) {
        String key = normalize(code);
        if (key == null) return -1;

        int b = hashOf(key);
        for (Entry e = buckets[b]; e != null; e = e.next) {
            if (e.key.equals(key)) {
                return e.position;
            }
        }
        return -1;
    }

    public boolean contains(String code) {
        return get(code) >= 0;
    }

    private void rehash() {
        Entry[] oldBuckets = buckets;
        buckets = new Entry[oldBuckets.length * 2];
        count = 0;

        for (Entry head : oldBuckets) {
            for (Entry e = head; e != null; e = e.next) {
                put(e.key, e.position);
            }
        }
    }

    public void clear() {
        this.buckets = new Entry[DEFAULT_BUCKETS];
        this.count = 0;
    }

    public int size() {
        return count;
    }

    public int bucketCount() {
        return buckets.length;
    }

    public double loadFactor() {
        return (double) count / buckets.length;
    }

    public int longestChain() {
        int longest = 0;
        for (Entry head : buckets) {
            int len = 0;
            for (Entry e = head; e != null; e = e.next) {
                len++;
            }
            if (len > longest) longest = len;
        }
        return longest;
    }
}
