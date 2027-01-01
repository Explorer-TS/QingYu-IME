package com.local.qingyuime.ime;

/**
 * Small policy for keeping unfinished Latin/letter input as English text.
 *
 * <p>In Chinese 26-key pinyin mode, space normally selects the first Chinese
 * candidate. The user asked for space (and switching to English) to preserve
 * the typed Latin letters instead. Numeric T9/14-key codes are intentionally
 * excluded because inserting raw digits on space would be surprising.
 */
public final class LatinFallback {
    private LatinFallback() {}

    public static boolean isAsciiLetters(String text) {
        if (text == null || text.isEmpty()) return false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z'))) return false;
        }
        return true;
    }

    /** Space in Chinese 26-key input preserves the Latin composition. */
    public static boolean keepOnSpace(Page page, String composition) {
        return page == Page.CN_QWERTY && isAsciiLetters(composition);
    }

    /**
     * Switching from a letter-based Chinese input page to English preserves
     * the unfinished Latin letters. T9/14-key digit streams are not text.
     */
    public static boolean keepOnEnglishSwitch(boolean englishMode, Page page,
                                              String composition) {
        if (englishMode) return false;
        if (!isAsciiLetters(composition)) return false;
        return page == Page.CN_QWERTY || page == Page.WUBI
                || page == Page.CANGJIE || page == Page.STROKE;
    }
}
