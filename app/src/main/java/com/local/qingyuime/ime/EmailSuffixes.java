package com.local.qingyuime.ime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Common email suffixes and their usage-count ordering. */
public final class EmailSuffixes {
    private static final String[] DEFAULTS = {
            "qq.com", "gmail.com", "163.com", "outlook.com",
            "foxmail.com", "126.com", "icloud.com", "sina.com"
    };

    private static final Map<String, String> LABELS = new HashMap<>();

    static {
        LABELS.put("qq.com", "QQ邮箱");
        LABELS.put("gmail.com", "Gmail");
        LABELS.put("163.com", "网易邮箱");
        LABELS.put("outlook.com", "Outlook");
        LABELS.put("foxmail.com", "Foxmail");
        LABELS.put("126.com", "网易邮箱");
        LABELS.put("icloud.com", "iCloud");
        LABELS.put("sina.com", "新浪邮箱");
    }

    private EmailSuffixes() {
    }

    /** Default order on a tie; higher usage counts move a suffix to the front. */
    public static List<String> ranked(Map<String, Integer> counts) {
        return ranked(counts, null);
    }

    /**
     * Includes user-defined suffixes. A custom suffix that has not been used
     * yet is placed first; after its first use it ranks by usage like a normal
     * suffix. Custom suffixes are accepted as full email addresses or domains.
     */
    public static List<String> ranked(Map<String, Integer> counts,
                                      List<String> customEntries) {
        List<String> custom = customSuffixes(customEntries);
        LinkedHashSet<String> all = new LinkedHashSet<>(custom);
        all.addAll(Arrays.asList(DEFAULTS));
        List<String> out = new ArrayList<>(all);
        Map<String, Integer> customOrder = new HashMap<>();
        for (int i = 0; i < custom.size(); i++) customOrder.put(custom.get(i), i);
        out.sort((a, b) -> {
            int ca = counts == null ? 0 : counts.getOrDefault(a, 0);
            int cb = counts == null ? 0 : counts.getOrDefault(b, 0);
            boolean unusedCustomA = customOrder.containsKey(a) && ca == 0;
            boolean unusedCustomB = customOrder.containsKey(b) && cb == 0;
            if (unusedCustomA != unusedCustomB) return unusedCustomA ? -1 : 1;
            if (ca != cb) return Integer.compare(cb, ca);
            int ia = indexOf(a);
            int ib = indexOf(b);
            if (ia != ib) return Integer.compare(ia, ib);
            int oa = customOrder.getOrDefault(a, Integer.MAX_VALUE);
            int ob = customOrder.getOrDefault(b, Integer.MAX_VALUE);
            return Integer.compare(oa, ob);
        });
        return out;
    }

    /** Extract valid, de-duplicated email suffixes from user entries. */
    public static List<String> customSuffixes(List<String> entries) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        if (entries != null) {
            for (String entry : entries) {
                String suffix = suffixFromEntry(entry);
                if (suffix != null) out.add(suffix);
            }
        }
        return new ArrayList<>(out);
    }

    /** Accepts "name@example.com", "@example.com" or "example.com". */
    public static String suffixFromEntry(String entry) {
        if (entry == null) return null;
        String value = entry.trim().toLowerCase(Locale.ROOT).replace('＠', '@');
        int at = value.lastIndexOf('@');
        if (at >= 0) value = value.substring(at + 1);
        while (value.startsWith("@")) value = value.substring(1);
        if (value.isEmpty() || value.length() > 253) return null;
        boolean dot = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isLetterOrDigit(c)) continue;
            if (c == '.') {
                dot = true;
                continue;
            }
            if (c == '-') continue;
            return null;
        }
        if (!dot || value.startsWith(".") || value.endsWith(".")
                || value.startsWith("-") || value.endsWith("-") || value.contains("..")) {
            return null;
        }
        return value;
    }

    public static String labelFor(String suffix) {
        String label = LABELS.get(suffix);
        return label == null ? "自定义" : label;
    }

    private static int indexOf(String suffix) {
        for (int i = 0; i < DEFAULTS.length; i++) {
            if (DEFAULTS[i].equals(suffix)) return i;
        }
        return Integer.MAX_VALUE;
    }
}
