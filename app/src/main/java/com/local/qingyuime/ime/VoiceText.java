package com.local.qingyuime.ime;

/** Small rules for turning a speech-engine result into committed text. */
public final class VoiceText {
    private VoiceText() {
    }

    /** True when the result contains a letter/digit/CJK character, not just punctuation. */
    public static boolean hasSpokenContent(String text) {
        if (text == null) return false;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (Character.isLetterOrDigit(cp)) return true;
            int type = Character.getType(cp);
            if (type == Character.LETTER_NUMBER || type == Character.OTHER_NUMBER) {
                return true;
            }
        }
        return false;
    }

    public static boolean endsWithPunctuation(String text) {
        if (text == null || text.isEmpty()) return false;
        int cp = text.codePointBefore(text.length());
        int type = Character.getType(cp);
        return type == Character.OTHER_PUNCTUATION
                || type == Character.END_PUNCTUATION
                || type == Character.FINAL_QUOTE_PUNCTUATION
                || type == Character.CONNECTOR_PUNCTUATION;
    }

    /**
     * Empty/punctuation-only results are discarded; real text gets a trailing
     * comma only when it does not already end with punctuation.
     */
    public static String addCommaIfNeeded(String text, boolean englishMode) {
        if (!hasSpokenContent(text)) return "";
        if (endsWithPunctuation(text)) return text;
        return text + (englishMode ? ", " : "，");
    }
}
