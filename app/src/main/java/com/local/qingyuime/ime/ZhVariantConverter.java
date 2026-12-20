package com.local.qingyuime.ime;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Offline Simplified/Traditional Chinese conversion using the OpenCC
 * character and phrase dictionaries. This is rule-based, not a neural model,
 * so it is small, deterministic, and requires no model download.
 */
public final class ZhVariantConverter {
    private final Map<String, String> stChars;
    private final Map<String, String> stPhrases;
    private final Map<String, String> tsChars;
    private final Map<String, String> tsPhrases;
    private final int stMaxPhrase;
    private final int tsMaxPhrase;

    private ZhVariantConverter(Map<String, String> stChars,
                               Map<String, String> stPhrases,
                               Map<String, String> tsChars,
                               Map<String, String> tsPhrases) {
        this.stChars = stChars;
        this.stPhrases = stPhrases;
        this.tsChars = tsChars;
        this.tsPhrases = tsPhrases;
        this.stMaxPhrase = maxKeyLength(stPhrases);
        this.tsMaxPhrase = maxKeyLength(tsPhrases);
    }

    /**
     * Loads the four OpenCC dictionary streams. The caller owns and closes
     * the streams.
     */
    public static ZhVariantConverter load(InputStream stChars,
                                          InputStream stPhrases,
                                          InputStream tsChars,
                                          InputStream tsPhrases)
            throws IOException {
        return new ZhVariantConverter(
                readDictionary(stChars),
                readDictionary(stPhrases),
                readDictionary(tsChars),
                readDictionary(tsPhrases));
    }

    private static Map<String, String> readDictionary(InputStream in) throws IOException {
        Map<String, String> map = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("\uFEFF")) line = line.substring(1);
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int tab = line.indexOf('\t');
                if (tab <= 0 || tab + 1 >= line.length()) continue;
                String key = line.substring(0, tab);
                String value = line.substring(tab + 1).trim();
                int space = value.indexOf(' ');
                if (space > 0) value = value.substring(0, space);
                if (!key.isEmpty() && !value.isEmpty()) {
                    map.put(key, value);
                }
            }
        }
        return map;
    }

    private static int maxKeyLength(Map<String, String> map) {
        int max = 0;
        for (String key : map.keySet()) {
            if (key.length() > max) max = key.length();
        }
        return max;
    }

    public String toTraditional(String text) {
        return convert(text, stPhrases, stChars, stMaxPhrase);
    }

    public String toSimplified(String text) {
        return convert(text, tsPhrases, tsChars, tsMaxPhrase);
    }

    private static String convert(String text, Map<String, String> phrases,
                                  Map<String, String> chars, int maxPhrase) {
        if (text == null || text.isEmpty()) return "";
        StringBuilder out = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            int remaining = text.length() - i;
            int max = Math.min(maxPhrase, remaining);
            String phraseValue = null;
            int phraseLength = 0;
            for (int len = max; len >= 2; len--) {
                String candidate = text.substring(i, i + len);
                String value = phrases.get(candidate);
                if (value != null) {
                    phraseValue = value;
                    phraseLength = len;
                    break;
                }
            }
            if (phraseValue != null) {
                out.append(phraseValue);
                i += phraseLength;
                continue;
            }
            int cp = text.codePointAt(i);
            String one = new String(Character.toChars(cp));
            String mapped = chars.get(one);
            out.append(mapped == null ? one : mapped);
            i += one.length();
        }
        return out.toString();
    }

    /**
     * True when the text contains more Traditional-only forms than
     * Simplified-only forms. Used only for auto source-language detection.
     */
    public boolean looksTraditional(String text) {
        if (text == null || text.isEmpty()) return false;
        String simplified = toSimplified(text);
        String traditional = toTraditional(text);
        int toSimplifiedChanges = changedCharacters(text, simplified);
        int toTraditionalChanges = changedCharacters(text, traditional);
        return toSimplifiedChanges > toTraditionalChanges;
    }

    private static int changedCharacters(String before, String after) {
        int common = Math.min(before.length(), after.length());
        int changes = Math.abs(before.length() - after.length());
        for (int i = 0; i < common; i++) {
            if (before.charAt(i) != after.charAt(i)) changes++;
        }
        return changes;
    }
}
