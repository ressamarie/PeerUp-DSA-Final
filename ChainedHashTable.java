package com.peerup.structures;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Hand-written hash table using separate chaining. Used by PeerUp for account lookup (keyed by email).
 * Each bucket is a singly linked chain of nodes; the table doubles and rehashes when the load factor
 * exceeds 0.75. Average cost of get/put/containsKey is O(1).
 */
public class ChainedHashTable<V> implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final int INITIAL_CAPACITY = 8;
    private static final double MAX_LOAD_FACTOR = 0.75;

    private static final class Node<V> implements Serializable {
        private static final long serialVersionUID = 1L;
        final String key;
        V value;
        Node<V> next;
        Node(String key, V value, Node<V> next) { this.key = key; this.value = value; this.next = next; }
    }

    private Node<V>[] buckets = newTable(INITIAL_CAPACITY);
    private int size;

    @SuppressWarnings("unchecked")
    private static <V> Node<V>[] newTable(int capacity) { return (Node<V>[]) new Node[capacity]; }

    private static int indexFor(String key, int capacity) { return (key.hashCode() & 0x7fffffff) % capacity; }

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }

    public V get(String key) {
        if (key == null) return null;
        for (Node<V> n = buckets[indexFor(key, buckets.length)]; n != null; n = n.next) {
            if (n.key.equals(key)) return n.value;
        }
        return null;
    }

    public boolean containsKey(String key) { return get(key) != null; }

    /** Inserts or replaces the value for the key. */
    public void put(String key, V value) {
        if (key == null) throw new IllegalArgumentException("key must not be null");
        int i = indexFor(key, buckets.length);
        for (Node<V> n = buckets[i]; n != null; n = n.next) {
            if (n.key.equals(key)) { n.value = value; return; }
        }
        buckets[i] = new Node<>(key, value, buckets[i]);
        size++;
        if ((double) size / buckets.length > MAX_LOAD_FACTOR) rehash();
    }

    private void rehash() {
        Node<V>[] old = buckets;
        buckets = newTable(old.length * 2);
        for (Node<V> head : old) {
            for (Node<V> n = head; n != null; ) {
                Node<V> next = n.next;
                int i = indexFor(n.key, buckets.length);
                n.next = buckets[i];
                buckets[i] = n;
                n = next;
            }
        }
    }

    public void putAll(Map<String, V> other) { for (Map.Entry<String, V> e : other.entrySet()) put(e.getKey(), e.getValue()); }

    /** Copies the contents to a plain map (used when saving to disk). */
    public Map<String, V> toMap() {
        Map<String, V> copy = new HashMap<>();
        for (Node<V> head : buckets) for (Node<V> n = head; n != null; n = n.next) copy.put(n.key, n.value);
        return copy;
    }
}

