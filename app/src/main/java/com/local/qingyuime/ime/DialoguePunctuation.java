package com.local.qingyuime.ime;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Adds dialogue double quotes and colons for direct speech, while leaving
 * reported speech alone. The rules are deliberately conservative:
 *
 * - a speech verb followed by a colon is direct speech;
 * - a speech verb followed by a comma is direct speech unless the quoted
 *   clause starts with a third-person pronoun and ends as a plain statement
 *   (e.g. 他说，他明天来 — reported speech);
 * - a speech verb without a comma/colon is left untouched.
 *
 * It also upgrades a comma to a colon after common explanatory cues such as
 * 比如 / 例如 / 原因很简单 / 如下.
 */
public final class DialoguePunctuation {
    private DialoguePunctuation() {
    }

    private static final String[] SPEECH_VERBS = {
            "解释说", "补充说", "强调说", "笑着说", "哭着说", "低声说", "大声说",
            "连忙说", "接着说", "继续说", "回答说", "问道", "答道", "喊道",
            "叫道", "嚷道", "讲道", "写道", "念道", "读道", "说道",
            "告诉", "提醒", "补充", "解释", "强调", "回答", "问", "说", "答",
            "喊", "叫", "嚷", "讲"
    };

    private static final Set<String> SPEECH_TAILS = new HashSet<>(Arrays.asList(
            "", "我", "你", "他", "她", "它", "我们", "你们", "他们", "她们", "它们",
            "咱们", "大家", "同学们", "诸位", "着", "了", "道", "一声", "一句",
            "了一声", "了一句", "我道", "他道", "我一句", "他一句", "了一遍",
            "了一声道", "了一句道"
    ));

    /** Phrases that end in a speech verb but are narrative/reporting, not dialogue. */
    private static final String[] NON_DIALOGUE_ENDINGS = {
            "小说", "传说", "据说", "听说", "学说", "解说", "演说", "评说", "述说",
            "再说", "也就是说", "换句话说", "简单来说", "总的来说", "一般来说",
            "老实说", "说实话", "客观来说", "准确地说", "说白了", "话说", "按理说",
            "照说", "虽说", "如果说", "比如说", "比方说", "举例说", "反过来说",
            "不用说", "可以这么说", "也可以说", "坦白说", "坦白讲", "老实讲",
            "简单来讲", "具体来讲", "总体来说", "一般来讲", "总的来讲", "客观来讲",
            "换句话讲", "访问", "疑问", "顾问", "过问", "难说", "不好说",
            "演讲", "听讲", "呐喊", "鸣叫"
    };

    private static final String[] THIRD_PERSON_STARTS = {
            "他们", "她们", "它们", "他", "她", "它"
    };

    private static final String SENTENCE_PARTICLES = "吧呢吗啊呀嘛哦啦咯喽呗";

    private static final String[] COLON_CUES = {
            "如下", "以下", "例如", "比如", "比如说", "包括", "分别是", "主要有",
            "分为", "原因是", "理由是", "结果是", "结论是", "具体来说", "简单来说",
            "换句话说", "也就是说", "换言之", "总的来说", "总之", "重点是",
            "关键是", "问题在于",
            "原因很简单", "理由很简单", "具体如下", "如下所示", "如下几点",
            "以下几点", "注意", "提示", "譬如", "譬如说", "例如说",
            "举例来说", "举个例子"
    };

    public static String apply(String text, boolean colonEnabled, boolean quotesEnabled) {
        if (text == null || text.isEmpty()) return text;
        if (!colonEnabled && !quotesEnabled) return text;
        String result = applySpeech(text, colonEnabled, quotesEnabled);
        if (colonEnabled) result = applyColonCues(result);
        return result;
    }

    private static String applySpeech(String text, boolean colonEnabled, boolean quotesEnabled) {
        StringBuilder out = new StringBuilder(text.length() + 8);
        int n = text.length();
        int start = 0;
        int i = 0;
        while (i < n) {
            char c = text.charAt(i);
            if (c == '…') {
                while (i < n && text.charAt(i) == '…') i++;
            } else if (c == '。' || c == '！' || c == '？' || c == '!' || c == '?'
                    || c == '\n' || c == '\r') {
                i++;
            } else {
                i++;
                continue;
            }
            out.append(processSentence(text.substring(start, i), colonEnabled, quotesEnabled));
            start = i;
        }
        if (start < n) {
            out.append(processSentence(text.substring(start), colonEnabled, quotesEnabled));
        }
        return out.toString();
    }

    private static String processSentence(String sentence, boolean colonEnabled,
                                          boolean quotesEnabled) {
        if (sentence.isEmpty()) return sentence;
        // Existing quotes are left to the model / user; adding another pair
        // here would create doubled quotes.
        if (sentence.indexOf('“') >= 0 || sentence.indexOf('”') >= 0
                || sentence.indexOf('「') >= 0 || sentence.indexOf('」') >= 0
                || sentence.indexOf('"') >= 0) {
            return sentence;
        }
        boolean inBook = false;
        for (int i = 0; i < sentence.length(); i++) {
            char c = sentence.charAt(i);
            if (c == '《') {
                inBook = true;
                continue;
            }
            if (c == '》') {
                inBook = false;
                continue;
            }
            if (inBook) continue;
            if (c != '，' && c != ',' && c != '：' && c != ':') continue;
            String prefix = sentence.substring(0, i);
            if (!isSpeechVerbPrefix(prefix)) continue;
            String content = sentence.substring(i + 1);
            if (!hasSpokenContent(content)) return sentence;
            if (!isDirectSpeech(prefix, c, content)) return sentence;
            char separator = colonEnabled ? '：' : c;
            if (!quotesEnabled) {
                return prefix + separator + content;
            }
            int contentStart = i + 1;
            int coreStart = contentStart;
            while (coreStart < sentence.length()
                    && Character.isWhitespace(sentence.charAt(coreStart))) {
                coreStart++;
            }
            int coreEnd = sentence.length();
            while (coreEnd > coreStart
                    && Character.isWhitespace(sentence.charAt(coreEnd - 1))) {
                coreEnd--;
            }
            if (coreStart >= coreEnd) return sentence;
            return prefix + separator
                    + sentence.substring(contentStart, coreStart)
                    + "“" + sentence.substring(coreStart, coreEnd) + "”"
                    + sentence.substring(coreEnd);
        }
        return sentence;
    }

    private static boolean isSpeechVerbPrefix(String prefix) {
        String p = trimEnd(prefix);
        if (p.isEmpty()) return false;
        for (String marker : NON_DIALOGUE_ENDINGS) {
            if (p.endsWith(marker)) return false;
        }
        // “据他说 / 听老师讲” style reportative frames are not direct speech.
        if ((p.startsWith("据") || p.startsWith("听"))
                && (p.endsWith("说") || p.endsWith("讲"))) {
            return false;
        }
        for (String verb : SPEECH_VERBS) {
            int idx = p.lastIndexOf(verb);
            if (idx < 0) continue;
            String tail = p.substring(idx + verb.length());
            if (SPEECH_TAILS.contains(tail)) return true;
        }
        return false;
    }

    private static boolean isDirectSpeech(String prefix, char separator, String content) {
        if (separator == '：' || separator == ':') return true;
        String c = trim(content);
        if (c.isEmpty()) return false;
        if (startsWithAny(c, THIRD_PERSON_STARTS)) {
            // “他说，他明天来” is normally reported speech. A question,
            // exclamation or spoken particle is still treated as a direct quote.
            return endsWithQuestionOrExclamation(c) || endsWithSpokenParticle(c);
        }
        return true;
    }

    private static boolean endsWithQuestionOrExclamation(String text) {
        String s = trimEnd(text);
        if (s.isEmpty()) return false;
        char c = s.charAt(s.length() - 1);
        return c == '？' || c == '?' || c == '！' || c == '!';
    }

    private static boolean endsWithSpokenParticle(String text) {
        String s = trimEnd(text);
        int end = s.length();
        while (end > 0) {
            char c = s.charAt(end - 1);
            if (c == '。' || c == '！' || c == '？' || c == '!' || c == '?'
                    || c == '.' || c == '…' || Character.isWhitespace(c)) {
                end--;
            } else {
                break;
            }
        }
        if (end <= 0) return false;
        return SENTENCE_PARTICLES.indexOf(s.charAt(end - 1)) >= 0;
    }

    private static String applyColonCues(String text) {
        StringBuilder out = new StringBuilder(text.length() + 4);
        boolean inBook = false;
        boolean inQuote = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '《') inBook = true;
            else if (c == '》') inBook = false;
            else if (c == '“' || c == '「') inQuote = true;
            else if (c == '”' || c == '」') inQuote = false;
            if ((c == '，' || c == ',') && !inBook && !inQuote
                    && endsWithAny(trimEnd(text.substring(0, i)), COLON_CUES)) {
                out.append('：');
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private static boolean hasSpokenContent(String text) {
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

    private static boolean startsWithAny(String s, String[] prefixes) {
        for (String p : prefixes) {
            if (s.startsWith(p)) return true;
        }
        return false;
    }

    private static boolean endsWithAny(String s, String[] suffixes) {
        for (String suffix : suffixes) {
            if (s.endsWith(suffix)) return true;
        }
        return false;
    }

    private static String trim(String s) {
        int start = 0;
        int end = s.length();
        while (start < end && Character.isWhitespace(s.charAt(start))) start++;
        while (end > start && Character.isWhitespace(s.charAt(end - 1))) end--;
        return s.substring(start, end);
    }

    private static String trimEnd(String s) {
        int end = s.length();
        while (end > 0 && Character.isWhitespace(s.charAt(end - 1))) end--;
        return s.substring(0, end);
    }
}
