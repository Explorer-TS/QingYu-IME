package com.local.qingyuime.ime;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;

/**
 * Offline English spelling suggestions. Vocabulary is a frequency-ranked list
 * derived from pyspellchecker's MIT-licensed English dictionary.
 */
public final class EnglishDictionary {
    private static final int TOP_SCAN = 3000;
    private static final int MAX_WORD_LENGTH = 30;

    private static final class Suggestion {
        final String word;
        final int distance;

        Suggestion(String word, int distance) {
            this.word = word;
            this.distance = distance;
        }
    }

    private String[] words = new String[0];
    private int[] scores = new int[0];
    private final Map<String, Integer> index = new HashMap<>();
    private final Map<String, String> glosses = new HashMap<>();
    private volatile boolean ready;
    private String loadError;

    // Reused DP rows for the distance-2 scan.
    private int[] dPrev2 = new int[0];
    private int[] dPrev = new int[0];
    private int[] dCur = new int[0];

    public boolean isReady() {
        return ready;
    }

    public String getLoadError() {
        return loadError;
    }

    public int wordCount() {
        return words.length;
    }

    public String meaning(String word) {
        if (word == null) return "";
        String m = glosses.get(word.toLowerCase(Locale.ROOT));
        return m == null ? "" : m;
    }

    public boolean containsWord(String word) {
        if (!ready || word == null) return false;
        return index.containsKey(word.toLowerCase(Locale.ROOT));
    }

    /** Loads the gzip file of "word<TAB>frequency" lines, highest first. */
    public synchronized void load(InputStream in) throws IOException {
        if (ready) return;
        if (in == null) throw new IOException("english asset missing");
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(new GZIPInputStream(in, 65536), StandardCharsets.UTF_8))) {
            List<String> wordList = new ArrayList<>();
            List<Integer> scoreList = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab <= 0 || tab + 1 >= line.length()) continue;
                String w = line.substring(0, tab).toLowerCase(Locale.ROOT);
                if (w.length() < 2 || w.length() > MAX_WORD_LENGTH) continue;
                boolean ascii = true;
                for (int i = 0; i < w.length(); i++) {
                    char c = w.charAt(i);
                    if (c < 'a' || c > 'z') {
                        ascii = false;
                        break;
                    }
                }
                if (!ascii || seen.contains(w)) continue;
                String[] rest = line.substring(tab + 1).split("\t", 2);
                int freq;
                try {
                    freq = Integer.parseInt(rest[0]);
                } catch (NumberFormatException e) {
                    continue;
                }
                seen.add(w);
                wordList.add(w);
                scoreList.add(freq);
                if (rest.length > 1 && !rest[1].trim().isEmpty()) {
                    glosses.put(w, rest[1].trim());
                }
            }
            words = wordList.toArray(new String[0]);
            scores = new int[scoreList.size()];
            for (int i = 0; i < scores.length; i++) scores[i] = scoreList.get(i);
            index.clear();
            for (int i = 0; i < words.length; i++) index.put(words[i], scores[i]);
            ready = true;
        } catch (IOException | RuntimeException e) {
            loadError = e.toString();
            throw e;
        }
    }

    /**
     * Returns up to {@code max} lowercase suggestions for a misspelled or
     * incomplete word. Correct dictionary words return an empty list.
     */
    public List<String> suggest(String input, int max) {
        if (!ready || input == null || max <= 0) return Collections.emptyList();
        String lower = input.toLowerCase(Locale.ROOT);
        int n = lower.length();
        if (n < 2 || n > MAX_WORD_LENGTH) return Collections.emptyList();
        for (int i = 0; i < n; i++) {
            char c = lower.charAt(i);
            if (c < 'a' || c > 'z') return Collections.emptyList();
        }
        if (index.containsKey(lower)) return Collections.emptyList();

        Map<String, Integer> distances = new HashMap<>();
        for (String s : editOne(lower)) {
            if (!s.equals(lower) && index.containsKey(s)) distances.put(s, 1);
        }
        // A bounded scan over the most frequent words catches two-edit typos
        // and common completions without the cost of an all-vocabulary scan.
        if (n >= 3) {
            int limit = Math.min(words.length, TOP_SCAN);
            for (int i = 0; i < limit; i++) {
                String w = words[i];
                if (distances.containsKey(w)) continue;
                int lenDiff = w.length() - n;
                if (lenDiff > 2 || lenDiff < -2) continue;
                int d = distanceLimited(lower, w, 2);
                if (d <= 2 && d > 0) distances.put(w, d);
            }
        }
        if (distances.isEmpty()) return Collections.emptyList();

        List<Suggestion> found = new ArrayList<>();
        for (Map.Entry<String, Integer> e : distances.entrySet()) {
            found.add(new Suggestion(e.getKey(), e.getValue()));
        }
        final String typed = lower;
        Collections.sort(found, new Comparator<Suggestion>() {
            @Override
            public int compare(Suggestion a, Suggestion b) {
                if (a.distance != b.distance) return Integer.compare(a.distance, b.distance);
                boolean ap = a.word.startsWith(typed);
                boolean bp = b.word.startsWith(typed);
                if (ap != bp) return ap ? -1 : 1;
                boolean af = a.word.charAt(0) == typed.charAt(0);
                boolean bf = b.word.charAt(0) == typed.charAt(0);
                if (af != bf) return af ? -1 : 1;
                boolean al = a.word.length() > typed.length();
                boolean bl = b.word.length() > typed.length();
                if (al != bl) return al ? -1 : 1;
                int sa = score(a.word), sb = score(b.word);
                return Integer.compare(sb, sa);
            }
        });
        List<String> out = new ArrayList<>();
        for (Suggestion s : found) {
            out.add(s.word);
            if (out.size() >= max) break;
        }
        return out;
    }

    private int score(String w) {
        Integer s = index.get(w);
        return s == null ? 0 : s;
    }

    private Set<String> editOne(String word) {
        Set<String> out = new HashSet<>();
        int n = word.length();
        for (int i = 0; i < n; i++) {
            out.add(word.substring(0, i) + word.substring(i + 1));
        }
        for (int i = 0; i < n - 1; i++) {
            if (word.charAt(i) != word.charAt(i + 1)) {
                out.add(word.substring(0, i) + word.charAt(i + 1) + word.charAt(i)
                        + word.substring(i + 2));
            }
        }
        for (int i = 0; i < n; i++) {
            for (char c = 'a'; c <= 'z'; c++) {
                if (c != word.charAt(i)) {
                    out.add(word.substring(0, i) + c + word.substring(i + 1));
                }
            }
        }
        for (int i = 0; i <= n; i++) {
            for (char c = 'a'; c <= 'z'; c++) {
                out.add(word.substring(0, i) + c + word.substring(i));
            }
        }
        return out;
    }

    /** Optimal-string-alignment distance, early-exiting above max. */
    private int distanceLimited(String a, String b, int max) {
        int n = a.length();
        int m = b.length();
        if (Math.abs(n - m) > max) return max + 1;
        int needed = m + 1;
        if (dPrev2.length < needed) {
            dPrev2 = new int[needed + 16];
            dPrev = new int[needed + 16];
            dCur = new int[needed + 16];
        }
        for (int j = 0; j <= m; j++) dPrev[j] = j;
        if (n == 0) return dPrev[m];
        for (int i = 1; i <= n; i++) {
            dCur[0] = i;
            for (int j = 1; j <= m; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int v = Math.min(Math.min(dCur[j - 1] + 1, dPrev[j] + 1), dPrev[j - 1] + cost);
                if (i > 1 && j > 1
                        && a.charAt(i - 1) == b.charAt(j - 2)
                        && a.charAt(i - 2) == b.charAt(j - 1)) {
                    v = Math.min(v, dPrev2[j - 2] + 1);
                }
                dCur[j] = v;
            }
            int[] tmp = dPrev2;
            dPrev2 = dPrev;
            dPrev = dCur;
            dCur = tmp;
        }
        return dPrev[m];
    }
}
