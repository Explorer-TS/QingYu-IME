package com.local.qingyuime.ime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Combines dictionary continuation frequency with the user's own previous
 * character -> next character history.
 */
public final class NextCharRanker {
    private static final double PERSONAL_PRIOR = 4.0;

    private NextCharRanker() {
    }

    /**
     * Adjacent Han pairs that should be learned from the text just committed.
     * The last Han character before {@code before}'s end is the starting point;
     * punctuation, spaces and Latin letters break the chain.
     */
    public static List<String[]> transitions(String before, String committed) {
        List<String[]> out = new ArrayList<>();
        if (committed == null || committed.isEmpty()) return out;
        String previous = null;
        if (before != null && !before.isEmpty()) {
            int cp = before.codePointBefore(before.length());
            if (isHan(cp)) previous = new String(Character.toChars(cp));
        }
        for (int i = 0; i < committed.length(); ) {
            int cp = committed.codePointAt(i);
            i += Character.charCount(cp);
            if (!isHan(cp)) {
                previous = null;
                continue;
            }
            String current = new String(Character.toChars(cp));
            if (previous != null) out.add(new String[]{previous, current});
            previous = current;
        }
        return out;
    }

    private static boolean isHan(int cp) {
        return Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN;
    }

    public static List<String> rank(Map<String, Integer> personal,
                                    List<PinyinEngine.NextChar> dictionary,
                                    int limit) {
        if (limit <= 0) return Collections.emptyList();
        Map<String, Double> scores = new HashMap<>();
        double personalTotal = 0.0;
        if (personal != null) {
            for (Integer count : personal.values()) {
                if (count != null && count > 0) personalTotal += count;
            }
        }
        double dictionaryTotal = 0.0;
        if (dictionary != null) {
            for (PinyinEngine.NextChar item : dictionary) {
                if (item != null && item.weight > 0) dictionaryTotal += item.weight;
            }
        }
        if (personalTotal > 0.0 && dictionaryTotal > 0.0) {
            double personalWeight = personalTotal / (personalTotal + PERSONAL_PRIOR);
            for (Map.Entry<String, Integer> entry : personal.entrySet()) {
                Integer count = entry.getValue();
                if (count == null || count <= 0) continue;
                scores.put(entry.getKey(),
                        personalWeight * count / personalTotal);
            }
            for (PinyinEngine.NextChar item : dictionary) {
                if (item == null || item.text == null || item.text.isEmpty()
                        || item.weight <= 0) continue;
                Double old = scores.get(item.text);
                double add = (1.0 - personalWeight) * item.weight / dictionaryTotal;
                scores.put(item.text, old == null ? add : old.doubleValue() + add);
            }
        } else if (dictionaryTotal > 0.0) {
            for (PinyinEngine.NextChar item : dictionary) {
                if (item == null || item.text == null || item.text.isEmpty()
                        || item.weight <= 0) continue;
                scores.put(item.text, (double) item.weight);
            }
        } else if (personalTotal > 0.0) {
            for (Map.Entry<String, Integer> entry : personal.entrySet()) {
                Integer count = entry.getValue();
                if (count == null || count <= 0) continue;
                scores.put(entry.getKey(), count.doubleValue());
            }
        }
        List<Map.Entry<String, Double>> entries = new ArrayList<>(scores.entrySet());
        Collections.sort(entries, new Comparator<Map.Entry<String, Double>>() {
            @Override
            public int compare(Map.Entry<String, Double> a, Map.Entry<String, Double> b) {
                int byScore = Double.compare(b.getValue(), a.getValue());
                if (byScore != 0) return byScore;
                return a.getKey().compareTo(b.getKey());
            }
        });
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Double> entry : entries) {
            if (out.size() >= limit) break;
            out.add(entry.getKey());
        }
        return out;
    }
}
