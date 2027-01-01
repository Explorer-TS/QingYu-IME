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
        int end = text.length();
        while (end > 0 && Character.isWhitespace(text.charAt(end - 1))) end--;
        if (end <= 0) return false;
        int cp = text.codePointBefore(end);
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

    /**
     * Sentence-ending fallback for a voice result. Chinese text is passed
     * through the punctuation refiner so a complete utterance gets 。/？/！/……
     * instead of always a comma. Non-Chinese results keep the old comma
     * fallback so English spacing/behavior does not change unexpectedly.
     */
    public static String addSentenceEndingIfNeeded(String text, boolean englishMode) {
        return addSentenceEndingIfNeeded(text, englishMode, new PunctuationRefiner.Options());
    }

    public static String addSentenceEndingIfNeeded(String text, boolean englishMode,
                                                   boolean includeSymbols) {
        PunctuationRefiner.Options options = new PunctuationRefiner.Options();
        options.titles = includeSymbols;
        options.colon = includeSymbols;
        options.quotes = includeSymbols;
        options.ellipsis = includeSymbols;
        return addSentenceEndingIfNeeded(text, englishMode, options);
    }

    public static String addSentenceEndingIfNeeded(String text, boolean englishMode,
                                                   PunctuationRefiner.Options options) {
        if (!hasSpokenContent(text)) return "";
        if (PunctuationRefiner.containsCjk(text)) {
            return PunctuationRefiner.refine(text, options);
        }
        if (endsWithPunctuation(text)) return text;
        return text + (englishMode ? ", " : "，");
    }

    public static boolean endsWithEllipsis(String text) {
        if (text == null) return false;
        int end = text.length();
        while (end > 0 && Character.isWhitespace(text.charAt(end - 1))) end--;
        if (end >= 1 && text.charAt(end - 1) == '…') return true;
        return end >= 3 && text.startsWith("...", end - 3);
    }

    /** Collapse accidental adjacent identical punctuation (e.g. ，， / 。。). */
    public static String collapseRepeatedPunctuation(String text) {
        if (text == null || text.length() < 2) return text;
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (isPunctuation(c) && out.length() > 0) {
                char prev = out.charAt(out.length() - 1);
                if (isPunctuation(prev)) {
                    if (prev == c) continue;
                    if (prev == '，' || prev == ',') {
                        out.setCharAt(out.length() - 1, c);
                        continue;
                    }
                    if (c == '，' || c == ',') {
                        continue;
                    }
                }
            }
            out.append(c);
        }
        return out.toString();
    }

    /**
     * Remove spaces/tabs next to full-width Chinese punctuation. ASR results
     * sometimes contain "你好， 我是头牛"; FireRedPunc keeps that input text
     * while ct-punc used to render it without the space. ASCII punctuation
     * ("Hello, world") is left untouched so English spacing is preserved.
     */
    public static String normalizePunctuationSpacing(String text) {
        if (text == null || text.isEmpty()) return text;
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == ' ' || c == '\t') {
                if (out.length() > 0 && isFullWidthPunctuation(out.charAt(out.length() - 1))) {
                    continue;
                }
                int j = i + 1;
                while (j < text.length()
                        && (text.charAt(j) == ' ' || text.charAt(j) == '\t')) {
                    j++;
                }
                if (j < text.length() && isFullWidthPunctuation(text.charAt(j))) {
                    i = j - 1;
                    continue;
                }
                out.append(c);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private static boolean isFullWidthPunctuation(char c) {
        return c == '，' || c == '。' || c == '？' || c == '！' || c == '、'
                || c == '；' || c == '：';
    }

    private static boolean isPunctuation(char c) {
        return c == '，' || c == '。' || c == '？' || c == '！' || c == '、'
                || c == '；' || c == '：' || c == ',' || c == '.' || c == '?'
                || c == '!' || c == ';' || c == ':';
    }

    /** Remove all punctuation from a voice result when auto punctuation is disabled. */
    public static String stripPunctuation(String text) {
        if (text == null || text.isEmpty()) return "";
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (isPunctuation(c)) continue;
            out.append(c);
        }
        return out.toString().replaceAll("\\s+", " ").trim();
    }

    /** Remove a trailing voice comma/period when auto punctuation is disabled. */
    public static String stripTrailingCommaPeriod(String text) {
        if (text == null || text.isEmpty()) return "";
        int end = text.length();
        while (end > 0) {
            char c = text.charAt(end - 1);
            if (c == ' ' || c == '\t' || c == '，' || c == '。'
                    || c == ',' || c == '.' || c == '．') {
                end--;
            } else {
                break;
            }
        }
        return text.substring(0, end);
    }

    /**
     * Removes sentence-ending punctuation emitted by an ASR model when the
     * per-voice punctuation toggle is off. Internal punctuation and words are
     * preserved.
     */
    public static String stripTrailingPunctuation(String text) {
        if (text == null || text.isEmpty()) return "";
        int end = text.length();
        while (end > 0) {
            char c = text.charAt(end - 1);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r'
                    || c == '，' || c == '。' || c == '？' || c == '！'
                    || c == '、' || c == '；' || c == '：'
                    || c == ',' || c == '.' || c == '?' || c == '!'
                    || c == ';' || c == ':' || c == '…' || c == '．') {
                end--;
            } else {
                break;
            }
        }
        return text.substring(0, end);
    }
}
