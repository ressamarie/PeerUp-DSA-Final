package com.peerup.structures;

import com.peerup.data.PeerUpData.Tutor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Hand-written search and sort algorithms for the tutor list. */
public final class TutorAlgorithms {
    private TutorAlgorithms() {}

    /**
     * Linear search: scans every tutor once (O(n)) and keeps those whose name, subjects, availability,
     * program or year contain the query. When availableOnly is true, tutors with "Not set" availability are skipped.
     */
    public static List<Tutor> linearSearch(List<Tutor> tutors, String query, boolean availableOnly) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Tutor> found = new ArrayList<>();
        for (int i = 0; i < tutors.size(); i++) {
            Tutor t = tutors.get(i);
            String text = (t.name() + " " + t.subjects() + " " + t.availability() + " " + t.program() + " " + t.year()).toLowerCase(Locale.ROOT);
            if (!text.contains(q)) continue;
            if (availableOnly && t.availability().equalsIgnoreCase("Not set")) continue;
            found.add(t);
        }
        return found;
    }

    /**
     * Bubble sort with early exit: repeatedly swaps adjacent out-of-order tutors and stops as soon as a full
     * pass makes no swap. Sorts the given list in place; O(n^2) worst case, O(n) when already sorted.
     */
    public static void bubbleSort(List<Tutor> list, Comparator<Tutor> order) {
        int n = list.size();
        for (int pass = 0; pass < n - 1; pass++) {
            boolean swapped = false;
            for (int j = 0; j < n - 1 - pass; j++) {
                if (order.compare(list.get(j), list.get(j + 1)) > 0) {
                    Tutor tmp = list.get(j);
                    list.set(j, list.get(j + 1));
                    list.set(j + 1, tmp);
                    swapped = true;
                }
            }
            if (!swapped) break;
        }
    }
}

