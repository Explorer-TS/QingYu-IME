package com.local.qingyuime.ime;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Conservative post-correction for well-known classical Chinese phrases.
 *
 * <p>ASR occasionally produces a near-miss for a famous line (for example
 * 先帝创业未半而中道奔走 instead of 先帝创业未半而中道崩殂). The candidate
 * dictionary cannot fix an already-recognized voice result, so this class
 * compares only CJK characters against a curated public-domain quote list and
 * replaces a whole equal-length phrase only when it is a close match. It never
 * adds/removes characters and preserves punctuation and spaces, which keeps the
 * correction safe for normal speech.
 */
public final class ClassicalPhraseCorrector {
    private static final int MIN_FUZZY_LENGTH = 6;
    private static final int MAX_PHRASES = 5000;

    private final List<char[]> phrases;

    private ClassicalPhraseCorrector(List<char[]> phrases) {
        this.phrases = phrases;
    }

    /** Build from lines whose first tab-separated column is a canonical phrase. */
    public static ClassicalPhraseCorrector fromLines(List<String> lines) {
        Set<String> unique = new HashSet<>();
        for (String line : lines) {
            if (line == null) continue;
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int tab = line.indexOf('\t');
            String phrase = tab >= 0 ? line.substring(0, tab).trim() : line;
            if (phrase.length() < MIN_FUZZY_LENGTH || phrase.length() > 24) continue;
            if (!allCjk(phrase)) continue;
            unique.add(phrase);
        }
        List<String> sorted = new ArrayList<>(unique);
        Collections.sort(sorted, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return Integer.compare(b.length(), a.length());
            }
        });
        if (sorted.size() > MAX_PHRASES) sorted = sorted.subList(0, MAX_PHRASES);
        List<char[]> out = new ArrayList<>(sorted.size());
        for (String s : sorted) out.add(s.toCharArray());
        return new ClassicalPhraseCorrector(out);
    }

    public static ClassicalPhraseCorrector fromAsset(InputStream in) throws IOException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) lines.add(line);
        }
        return fromLines(lines);
    }

    /**
     * Replace a close equal-length match with the canonical phrase. Punctuation
     * and whitespace are left untouched because only CJK character positions
     * are rewritten.
     */
    public String correct(String text) {
        if (text == null || text.isEmpty()) return text;
        char[] current = text.toCharArray();
        int n = current.length;
        int[] cjkPositions = new int[n];
        int cjkCount = 0;
        for (int i = 0; i < n; i++) {
            if (isCjk(current[i])) cjkPositions[cjkCount++] = i;
        }
        if (cjkCount < MIN_FUZZY_LENGTH) return text;
        boolean changed = true;
        int passes = 0;
        while (changed && passes < 8) {
            changed = false;
            passes++;
            for (char[] phrase : phrases) {
                int len = phrase.length;
                if (len > cjkCount) continue;
                int allowed = Math.max(1, len / 5);
                for (int start = 0; start + len <= cjkCount; start++) {
                    int mismatches = 0;
                    for (int j = 0; j < len; j++) {
                        if (current[cjkPositions[start + j]] != phrase[j]) {
                            if (++mismatches > allowed) break;
                        }
                    }
                    if (mismatches == 0 || mismatches > allowed) continue;
                    for (int j = 0; j < len; j++) {
                        current[cjkPositions[start + j]] = phrase[j];
                    }
                    changed = true;
                    break;
                }
                if (changed) break;
            }
        }
        return new String(current);
    }

    private static boolean isCjk(char ch) {
        return ch >= '\u4e00' && ch <= '\u9fff';
    }

    private static boolean allCjk(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (!isCjk(text.charAt(i))) return false;
        }
        return true;
    }
}
