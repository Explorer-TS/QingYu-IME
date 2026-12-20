package com.local.qingyuime;

/** Target-language labels used by the offline translation panel. */
public final class TranslateClient {
    public static final String[][] LANGUAGES = {
            {"zh-Hans", "简体中文"},
            {"zh-Hant", "繁體中文"},
            {"en", "English"},
            {"ko", "한국어"},
            {"ja", "日本語"},
            {"ru", "Русский"},
            {"fr", "Français"},
            {"de", "Deutsch"},
            {"es", "Español"},
    };

    private TranslateClient() {
    }

    public static String labelForCode(String code) {
        for (String[] row : LANGUAGES) {
            if (row[0].equals(code)) return row[1];
        }
        return code == null ? "" : code;
    }
}
