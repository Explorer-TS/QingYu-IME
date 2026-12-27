package com.local.qingyuime.ime;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Offline five-stroke lookup.  The CC0 stroke-order table stores 1=横 2=竖
 * 3=撇 4=点 5=折.  The caller may pass either the five stroke symbols
 * (一丨丿丶乙) or the digits; results are prefix matches ordered by the
 * character frequency in the main dictionary.
 */
public final class StrokeEngine {
    private static final int PREFIX_LENGTH = 5;
    private static final char[] DIGIT_TO_STROKE = {'一', '丨', '丿', '丶', '乙'};

    private volatile boolean ready;
    private String loadError;
    private Entry[] entries = new Entry[0];
    private final Map<String, int[]> prefix = new HashMap<>();

    private static final class Entry {
        final String text;
        final String code;
        final int weight;

        Entry(String text, String code, int weight) {
            this.text = text;
            this.code = code;
            this.weight = weight;
        }
    }

    public synchronized void load(InputStream in) throws IOException {
        if (ready) return;
        if (in == null) throw new IOException("stroke asset missing");
        Map<String, Integer> indexes = new HashMap<>();
        List<Entry> list = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(new GZIPInputStream(in, 65536), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty()) continue;
                int t1 = line.indexOf('\t');
                int t2 = t1 < 0 ? -1 : line.indexOf('\t', t1 + 1);
                if (t1 <= 0 || t2 <= t1 + 1) continue;
                String text = line.substring(0, t1);
                String code = line.substring(t1 + 1, t2);
                if (text.isEmpty() || code.isEmpty() || !isDigits(code)) continue;
                int weight = 0;
                try {
                    weight = Integer.parseInt(line.substring(t2 + 1));
                } catch (NumberFormatException ignored) {
                }
                Integer old = indexes.get(text);
                if (old != null) {
                    Entry previous = list.get(old);
                    if (weight > previous.weight) {
                        list.set(old, new Entry(text, code, weight));
                    }
                } else {
                    indexes.put(text, list.size());
                    list.add(new Entry(text, code, weight));
                }
            }
        }
        Collections.sort(list, (a, b) -> {
            int byWeight = Integer.compare(b.weight, a.weight);
            if (byWeight != 0) return byWeight;
            return a.text.compareTo(b.text);
        });
        entries = list.toArray(new Entry[0]);
        buildPrefixIndex();
        ready = true;
    }

    private void buildPrefixIndex() {
        Map<String, List<Integer>> temp = new HashMap<>();
        for (int i = 0; i < entries.length; i++) {
            String code = entries[i].code;
            int max = Math.min(PREFIX_LENGTH, code.length());
            for (int len = 1; len <= max; len++) {
                String key = code.substring(0, len);
                List<Integer> bucket = temp.get(key);
                if (bucket == null) {
                    bucket = new ArrayList<>();
                    temp.put(key, bucket);
                }
                bucket.add(i);
            }
        }
        for (Map.Entry<String, List<Integer>> e : temp.entrySet()) {
            List<Integer> v = e.getValue();
            int[] a = new int[v.size()];
            for (int i = 0; i < v.size(); i++) a[i] = v.get(i);
            prefix.put(e.getKey(), a);
        }
    }

    public boolean isReady() {
        return ready;
    }

    public String loadError() {
        return loadError;
    }

    public List<Candidate> candidatesForInput(String input, int limit) {
        if (!ready || input == null || input.isEmpty()) return Collections.emptyList();
        String digits = toDigits(input);
        if (digits.isEmpty() || limit <= 0) return Collections.emptyList();
        int[] bucket;
        if (digits.length() <= PREFIX_LENGTH) {
            bucket = prefix.get(digits);
        } else {
            bucket = prefix.get(digits.substring(0, PREFIX_LENGTH));
        }
        if (bucket == null || bucket.length == 0) return Collections.emptyList();
        List<Candidate> out = new ArrayList<>(Math.min(limit, bucket.length));
        for (int idx : bucket) {
            Entry e = entries[idx];
            if (digits.length() > PREFIX_LENGTH && !e.code.startsWith(digits)) continue;
            out.add(new Candidate(e.text, input.length()));
            if (out.size() >= limit) break;
        }
        return out;
    }

    /** Convert typed stroke symbols (or digits) into canonical 1..5 digits. */
    public static String toDigits(String input) {
        if (input == null || input.isEmpty()) return "";
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c >= '1' && c <= '5') {
                out.append(c);
            } else if (c == '一' || c == '丨' || c == '丿' || c == '丶' || c == '乙') {
                if (c == '一') out.append('1');
                else if (c == '丨') out.append('2');
                else if (c == '丿') out.append('3');
                else if (c == '丶') out.append('4');
                else out.append('5');
            } else {
                return "";
            }
        }
        return out.toString();
    }

    public static char strokeForDigit(int digit) {
        if (digit < 1 || digit > 5) return 0;
        return DIGIT_TO_STROKE[digit - 1];
    }

    private static boolean isDigits(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '1' || c > '5') return false;
        }
        return true;
    }
}
