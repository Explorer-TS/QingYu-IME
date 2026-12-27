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
 * Offline Cangjie 5 code lookup.  The bundled table is derived from the MIT
 * licensed Jackchows/Cangjie5 table (Cangjie5_SC.txt).  Codes use the 24 basic
 * Cangjie letters plus X for 難; Z is intentionally not part of a character
 * code and is rejected.
 */
public final class CangjieEngine {
    private volatile boolean ready;
    private String loadError;
    private final Map<String, List<Entry>> byCode = new HashMap<>();

    private static final class Entry {
        final String text;
        final int weight;

        Entry(String text, int weight) {
            this.text = text;
            this.weight = weight;
        }
    }

    public synchronized void load(InputStream in) throws IOException {
        if (ready) return;
        if (in == null) throw new IOException("cangjie asset missing");
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(new GZIPInputStream(in, 65536), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty()) continue;
                int t1 = line.indexOf('\t');
                int t2 = t1 < 0 ? -1 : line.indexOf('\t', t1 + 1);
                if (t1 <= 0 || t2 <= t1 + 1) continue;
                String text = line.substring(0, t1);
                String code = line.substring(t1 + 1, t2).toLowerCase();
                if (text.isEmpty() || !isCode(code)) continue;
                int weight = 0;
                try {
                    weight = Integer.parseInt(line.substring(t2 + 1));
                } catch (NumberFormatException ignored) {
                }
                List<Entry> list = byCode.get(code);
                if (list == null) {
                    list = new ArrayList<>();
                    byCode.put(code, list);
                }
                boolean duplicate = false;
                for (Entry old : list) {
                    if (old.text.equals(text)) {
                        duplicate = true;
                        if (weight > old.weight) list.set(list.indexOf(old),
                                new Entry(text, weight));
                        break;
                    }
                }
                if (!duplicate) list.add(new Entry(text, weight));
            }
        }
        for (List<Entry> list : byCode.values()) {
            Collections.sort(list, (a, b) -> {
                int byWeight = Integer.compare(b.weight, a.weight);
                if (byWeight != 0) return byWeight;
                return a.text.compareTo(b.text);
            });
        }
        ready = true;
    }

    public boolean isReady() {
        return ready;
    }

    public String loadError() {
        return loadError;
    }

    public List<Candidate> candidatesForCode(String input, int limit) {
        if (!ready || input == null || input.isEmpty()) return Collections.emptyList();
        String code = input.toLowerCase();
        if (!isCode(code)) return Collections.emptyList();
        List<Entry> list = byCode.get(code);
        if (list == null || list.isEmpty()) return Collections.emptyList();
        int max = limit > 0 ? Math.min(limit, list.size()) : list.size();
        List<Candidate> out = new ArrayList<>(max);
        for (int i = 0; i < max; i++) {
            out.add(new Candidate(list.get(i).text, input.length()));
        }
        return out;
    }

    private static boolean isCode(String s) {
        if (s == null || s.isEmpty() || s.length() > 5) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            // A-Y includes X (難); Z is reserved for special symbols.
            if (c < 'a' || c > 'y') return false;
        }
        return true;
    }
}
