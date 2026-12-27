package com.local.qingyuime.ime;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;

/**
 * Whole-stream Morse-code prefix prediction.
 *
 * The user types only dots and dashes (no letter separators).  English mode
 * predicts dictionary words, plus an individual letter when the stream exactly
 * matches that letter's standard Morse code.  Chinese mode predicts Chinese
 * words/characters whose toneless pinyin has the stream as a prefix.  All
 * candidates are ordered by frequency and carry their own Morse code for the
 * candidate strip.
 */
public final class MorseEngine {
    private static final int MAX_PREFIX = 6;
    private static final int MAX_CHINESE_WORDS = 20000;

    private static final String[] LETTERS = {
            "a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l", "m",
            "n", "o", "p", "q", "r", "s", "t", "u", "v", "w", "x", "y", "z"
    };
    private static final String[] LETTER_CODES = {
            ".-", "-...", "-.-.", "-..", ".", "..-.", "--.", "....", "..", ".---",
            "-.-", ".-..", "--", "-.", "---", ".--.", "--.-", ".-.", "...", "-",
            "..-", "...-", ".--", "-..-", "-.--", "--.."
    };

    private static final class Entry {
        final String text;
        final String pinyin;
        final String reading;
        final String morse;
        final int weight;

        Entry(String text, String pinyin, String reading, String morse, int weight) {
            this.text = text;
            this.pinyin = pinyin;
            this.reading = reading;
            this.morse = morse;
            this.weight = weight;
        }
    }

    private static final class Index {
        Entry[] entries = new Entry[0];
        final Map<String, int[]> prefixes = new HashMap<>();
        final Map<String, int[]> exact = new HashMap<>();
    }

    private volatile boolean ready;
    private String loadError;
    private final Index english = new Index();
    private final Index chinese = new Index();

    public boolean isReady() {
        return ready;
    }

    public String loadError() {
        return loadError;
    }

    public int englishCount() {
        return english.entries.length;
    }

    public int chineseCount() {
        return chinese.entries.length;
    }

    public synchronized void load(InputStream englishIn, InputStream wordsIn,
                                  InputStream charsIn) throws IOException {
        if (ready) return;
        if (englishIn == null || wordsIn == null || charsIn == null) {
            throw new IOException("morse dictionary assets missing");
        }
        try {
            List<Entry> englishList = readEnglish(englishIn);
            List<Entry> chineseList = readChineseWords(wordsIn);
            chineseList.addAll(readChineseChars(charsIn));
            buildIndex(englishList, english);
            buildIndex(chineseList, chinese);
            ready = true;
        } catch (IOException | RuntimeException e) {
            loadError = e.toString();
            throw e;
        }
    }

    private static List<Entry> readEnglish(InputStream in) throws IOException {
        List<Entry> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(new GZIPInputStream(in, 65536), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] f = line.split("\t");
                if (f.length < 2) continue;
                String word = f[0].toLowerCase(Locale.ROOT);
                if (!isAsciiLetters(word) || word.length() > 30) continue;
                int freq;
                try {
                    freq = Integer.parseInt(f[1]);
                } catch (NumberFormatException e) {
                    continue;
                }
                String morse = morseFor(word);
                if (!morse.isEmpty()) out.add(new Entry(word, "", "", morse, freq));
            }
        }
        return out;
    }

    private static List<Entry> readChineseWords(InputStream in) throws IOException {
        List<Entry> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(new GZIPInputStream(in, 65536), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null && out.size() < MAX_CHINESE_WORDS) {
                String[] f = line.split("\t");
                if (f.length < 3) continue;
                String word = f[0];
                String pinyin = f[1];
                if (word.isEmpty() || !isAsciiLetters(pinyin)) continue;
                int freq;
                try {
                    freq = Integer.parseInt(f[2]);
                } catch (NumberFormatException e) {
                    continue;
                }
                String reading = f.length > 3 && !f[3].isEmpty() ? f[3] : pinyin;
                String morse = morseFor(pinyin);
                if (!morse.isEmpty()) out.add(new Entry(word, pinyin, reading, morse, freq));
            }
        }
        return out;
    }

    private static List<Entry> readChineseChars(InputStream in) throws IOException {
        List<Entry> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(new GZIPInputStream(in, 65536), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab <= 0 || tab + 1 >= line.length()) continue;
                String pinyin = line.substring(0, tab);
                if (!isAsciiLetters(pinyin)) continue;
                String morse = morseFor(pinyin);
                if (morse.isEmpty()) continue;
                String[] parts = line.substring(tab + 1).split(" ");
                for (String part : parts) {
                    String[] fields = part.split(":", 4);
                    if (fields.length < 3 || fields[0].isEmpty()) continue;
                    int freq;
                    try {
                        freq = Integer.parseInt(fields[1]);
                    } catch (NumberFormatException e) {
                        continue;
                    }
                    String ch = fields[0];
                    String reading = fields.length > 3 && !fields[3].isEmpty()
                            ? fields[3] : pinyin;
                    String key = ch + '\u0001' + pinyin;
                    if (!seen.add(key)) continue;
                    out.add(new Entry(ch, pinyin, reading, morse, freq));
                }
            }
        }
        return out;
    }

    private static void buildIndex(List<Entry> list, Index target) {
        Collections.sort(list, (a, b) -> {
            int byWeight = Integer.compare(b.weight, a.weight);
            if (byWeight != 0) return byWeight;
            int byText = a.text.compareTo(b.text);
            if (byText != 0) return byText;
            return a.pinyin.compareTo(b.pinyin);
        });
        target.entries = list.toArray(new Entry[0]);
        Map<String, List<Integer>> temp = new HashMap<>();
        Map<String, List<Integer>> exactTemp = new HashMap<>();
        for (int i = 0; i < target.entries.length; i++) {
            String morse = target.entries[i].morse;
            List<Integer> exactBucket = exactTemp.get(morse);
            if (exactBucket == null) {
                exactBucket = new ArrayList<>();
                exactTemp.put(morse, exactBucket);
            }
            exactBucket.add(i);
            int max = Math.min(MAX_PREFIX, morse.length());
            for (int len = 1; len <= max; len++) {
                String key = morse.substring(0, len);
                List<Integer> bucket = temp.get(key);
                if (bucket == null) {
                    bucket = new ArrayList<>();
                    temp.put(key, bucket);
                }
                bucket.add(i);
            }
        }
        target.prefixes.clear();
        for (Map.Entry<String, List<Integer>> e : temp.entrySet()) {
            List<Integer> v = e.getValue();
            int[] a = new int[v.size()];
            for (int i = 0; i < v.size(); i++) a[i] = v.get(i);
            target.prefixes.put(e.getKey(), a);
        }
        target.exact.clear();
        for (Map.Entry<String, List<Integer>> e : exactTemp.entrySet()) {
            List<Integer> v = e.getValue();
            int[] a = new int[v.size()];
            for (int i = 0; i < v.size(); i++) a[i] = v.get(i);
            target.exact.put(e.getKey(), a);
        }
    }

    public List<Candidate> candidatesForInput(String input, boolean chineseMode, int limit) {
        if (!ready || input == null || input.isEmpty() || limit <= 0) {
            return Collections.emptyList();
        }
        String raw = normalizeInput(input);
        if (raw == null || raw.isEmpty()) return Collections.emptyList();
        Index index = chineseMode ? chinese : english;
        List<Candidate> out = new ArrayList<>(limit);
        if (!chineseMode) {
            String letter = exactLetter(raw);
            if (letter != null) {
                out.add(new Candidate(letter, input.length(), false, "", "", raw));
            }
        }
        int[] exact = index.exact.get(raw);
        if (exact != null) {
            for (int idx : exact) {
                if (out.size() >= limit) break;
                Entry e = index.entries[idx];
                out.add(new Candidate(e.text, input.length(), false, e.reading, e.pinyin, e.morse));
            }
        }
        if (out.size() < limit) {
            int[] bucket;
            if (raw.length() <= MAX_PREFIX) {
                bucket = index.prefixes.get(raw);
            } else {
                bucket = index.prefixes.get(raw.substring(0, MAX_PREFIX));
            }
            if (bucket != null) {
                for (int idx : bucket) {
                    Entry e = index.entries[idx];
                    if (e.morse.length() <= raw.length()) continue;
                    if (raw.length() > MAX_PREFIX && !e.morse.startsWith(raw)) continue;
                    out.add(new Candidate(e.text, input.length(), false,
                            e.reading, e.pinyin, e.morse));
                    if (out.size() >= limit) break;
                }
            }
        }
        return out;
    }

    private static String exactLetter(String raw) {
        for (int i = 0; i < LETTER_CODES.length; i++) {
            if (LETTER_CODES[i].equals(raw)) return LETTERS[i];
        }
        return null;
    }

    /** Normalize keyboard dots/dashes to the canonical "." / "-" form. */
    public static String normalizeInput(String input) {
        if (input == null || input.isEmpty()) return null;
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '.') out.append('.');
            else if (c == '-') out.append('-');
            else if (c == '·' || c == '•') out.append('.');
            else if (c == '—' || c == '–' || c == '−') out.append('-');
            else return null;
        }
        return out.toString();
    }

    /** Display form used by the candidate strip: middle dot and em dash. */
    public static String display(String raw) {
        String normalized = normalizeInput(raw);
        if (normalized == null) return raw == null ? "" : raw;
        StringBuilder out = new StringBuilder(normalized.length());
        for (int i = 0; i < normalized.length(); i++) {
            out.append(normalized.charAt(i) == '.' ? '·' : '—');
        }
        return out.toString();
    }

    /** Morse code for a lower-case letter string (pinyin or English word). */
    public static String morseFor(String letters) {
        if (letters == null || letters.isEmpty()) return "";
        StringBuilder out = new StringBuilder(letters.length() * 4);
        for (int i = 0; i < letters.length(); i++) {
            char c = Character.toLowerCase(letters.charAt(i));
            if (c < 'a' || c > 'z') return "";
            out.append(LETTER_CODES[c - 'a']);
        }
        return out.toString();
    }

    public static boolean isAsciiLetters(String s) {
        if (s == null || s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < 'a' || c > 'z') return false;
        }
        return true;
    }
}
