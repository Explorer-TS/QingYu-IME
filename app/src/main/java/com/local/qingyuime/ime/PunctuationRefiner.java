package com.local.qingyuime.ime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure-Java punctuation post-processing for voice results.
 *
 * FireRedPunc/ct-punc can only emit comma/period/question/exclamation. This
 * class keeps those decisions, fills in sentence endings when the model did not,
 * and conservatively adds ellipsis / book-title marks and upgrades comma
 * separated clauses that are clearly independent questions or exclamations.
 */
public final class PunctuationRefiner {
    private PunctuationRefiner() {
    }

    public static final class Options {
        public boolean titles = true;
        public boolean colon = true;
        public boolean quotes = true;
        public boolean ellipsis = true;
        public List<String> customTitles = Collections.emptyList();
    }

    private static final String[] QUESTION_WORDS = sortedByLength(new String[]{
            "什么时候", "怎么可能", "怎么回事", "多少钱", "多少岁", "多少人", "多少斤",
            "多少公里", "多少米", "多少度", "为什么", "怎么样", "怎么着", "怎么办",
            "怎么了", "干什么", "做什么", "凭什么", "真的假的", "不会吧", "怎样",
            "哪里", "哪儿", "哪个", "哪些", "哪位", "哪天", "哪年", "哪边", "哪家",
            "哪样", "什么", "怎么", "为啥", "为何", "如何", "是否", "难道", "谁",
            "谁的", "多久", "多远", "多长", "多大", "多高", "多重", "多宽", "多深",
            "多厚", "几点", "几号", "几月", "几岁", "咋", "啥", "咋办", "咋回事"
    });

    private static final String[] A_NOT_A_PHRASES = {
            "知道不知道", "认识不认识", "愿意不愿意", "可以不可以", "喜欢不喜欢",
            "高兴不高兴", "方便不方便", "明白不明白", "清楚不清楚", "记得不记得",
            "了解不了解", "需要不需要", "应该不应该", "能够不能够", "熟悉不熟悉"
    };

    private static final String[] DECLARATIVE_LEADS = {
            "我知道", "我不知道", "不知道", "我明白", "我不明白", "不明白",
            "我忘了", "忘了", "忘记", "我记得", "记得", "我想知道", "我很好奇",
            "我好奇", "我怀疑", "我发现", "我觉得", "我怕", "他告诉我",
            "她告诉我", "不管", "无论", "随便", "取决于", "如果", "要是",
            "假如", "即使", "虽然", "尽管", "看情况", "不清楚", "不确定"
    };

    private static final String[] HESITATION_ENDINGS = {
            "呃", "嗯", "额", "那个", "这个", "就是", "怎么说呢", "怎么讲",
            "我想想", "让我想想", "等一下"
    };

    private static final String[] ELLIPSIS_ENDINGS = {
            "呃", "嗯", "额", "那个", "这个", "就是", "然后", "还有", "而且",
            "但是", "可是", "因为", "所以", "比如", "比如说", "如果", "虽然",
            "不过", "只是", "怎么讲", "怎么说呢", "让我想想", "我想一下",
            "等一下", "另外", "还有就是", "尤其是", "特别是", "像是", "例如",
            "比方说"
    };

    private static final String[] EXCLAMATION_PARTICLES = {
            "啊", "呀", "哇", "啦", "哟", "哎", "诶", "喔"
    };

    private static final String[] EXCLAMATION_START_PHRASES = {
            "哇", "哇塞", "天哪", "天呐", "天啊", "哎呀", "哎哟", "我的天",
            "我的妈呀", "老天爷", "救命", "快跑", "快点", "快走", "快去",
            "快来", "快过来", "小心", "住手", "闭嘴", "滚出去", "别动",
            "不要这样", "不要了", "不要啊", "求求你", "笑死我了", "吓死我了",
            "气死我了"
    };

    private static final String[] EXCLAMATION_END_PHRASES = {
            "太好了", "太棒了", "太可爱了", "太可惜了", "太不可思议了", "太离谱了",
            "太夸张了", "太坑了", "太气人了", "太难受了", "太舒服了", "太幸福了",
            "太痛苦了", "太伤心了", "太难过了", "太烦了", "太惨了", "太感动了",
            "太刺激了", "太神奇了", "太聪明了", "太笨了", "太丢人了", "太尴尬了",
            "太无聊了", "太有意思了", "太有趣了", "太恐怖了", "太危险了", "太贵了",
            "太热了", "太冷了", "太累了", "太困了", "太饿了", "太漂亮了", "太美了",
            "太帅了", "太麻烦了", "太慢了", "太快了", "太大了", "太小了", "太多了",
            "太少了", "太远了", "太近了", "太晚了", "太早了", "太久了", "太长了",
            "太短了", "太难了", "好厉害", "好漂亮", "好可爱", "好可怕", "好麻烦",
            "好难", "好开心", "好高兴", "好激动", "好吓人", "好累", "好困", "好饿",
            "好冷", "好热", "真棒", "真厉害", "真漂亮", "真可爱", "真倒霉",
            "真可怕", "真好", "真美", "真香", "真好玩", "真有趣", "真有意思",
            "真开心", "真高兴", "真舒服", "真幸福", "真不错", "真快", "真慢",
            "真大", "真小", "真多", "真少", "真远", "真近", "真长", "真短",
            "真重", "真轻", "真甜", "真酸", "真辣", "真咸", "真苦", "真热", "真冷",
            "太好了啊", "我成功了", "我们成功了", "我赢了", "我们赢了", "我做到了",
            "我们做到了", "终于成功了", "终于完成了", "考上了", "通过了", "救命",
            "天哪", "天呐", "天啊", "哎呀", "哎哟", "我的天", "我的妈呀", "老天爷",
            "哇塞", "笑死我了", "吓死我了", "气死我了", "累死我了", "饿死我了",
            "困死我了", "热死了", "冷死了", "美死了", "帅呆了", "酷毙了", "好棒",
            "太赞了", "太牛了", "牛啊", "绝了", "无敌了", "太强了", "好强"
    };

    /** Softer exclamations only when the clause also ends with 啊/呀/… */
    private static final String[] PARTICLE_END_PHRASES = {
            "好", "很好", "真好", "好美", "好漂亮", "好可爱", "好厉害", "好可怕",
            "好累", "好困", "好饿", "好冷", "好热", "好麻烦", "好难", "好开心",
            "好高兴", "好激动", "好吓人", "好舒服", "好香", "好看", "好听", "好吃",
            "好玩", "好棒", "好强", "好大", "好小", "好多", "好少", "好远", "好近",
            "好长", "好短", "真热", "真冷", "真美", "真香", "真甜", "真酸", "真辣",
            "真咸", "真苦", "真快", "真慢", "真大", "真小", "真多", "真少", "真远",
            "真近", "真长", "真短", "真重", "真轻", "真不错", "真开心", "真高兴",
            "真舒服", "真幸福", "真有意思", "真有趣", "真麻烦", "真难", "真贵",
            "谢谢", "你好"
    };

    /** Post-process one recognized Chinese result. Non-Chinese text is untouched. */
    public static String refine(String text) {
        return refine(text, new Options());
    }

    /**
     * @param includeSymbols legacy toggle for all symbol-level rules. When
     *        false the sentence punctuation and ending rules still run.
     */
    public static String refine(String text, boolean includeSymbols) {
        Options options = new Options();
        options.titles = includeSymbols;
        options.colon = includeSymbols;
        options.quotes = includeSymbols;
        options.ellipsis = includeSymbols;
        return refine(text, options);
    }

    public static String refine(String text, Options options) {
        if (text == null || text.isEmpty()) return text;
        if (!containsCjk(text)) return text;
        if (!hasSpokenContent(text)) return text;
        if (options == null) options = new Options();
        String s = text;
        if (options.ellipsis) {
            s = normalizeEllipsis(s);
            s = normalizeTrailingPause(s);
        }
        if (options.titles) s = TitleLexicon.wrapTitles(s, options.customTitles);
        s = refineSentences(s, options.ellipsis);
        if (options.colon || options.quotes) {
            s = DialoguePunctuation.apply(s, options.colon, options.quotes);
        }
        return s;
    }

    /**
     * Symbol-only enhancement used when voice punctuation is off. It does not
     * add sentence-final punctuation, but still applies each enabled symbol
     * rule (titles/colon/quotes/ellipsis).
     */
    public static String enhanceSymbols(String text, Options options) {
        if (text == null || text.isEmpty()) return text;
        if (!containsCjk(text)) return text;
        if (!hasSpokenContent(text)) return text;
        if (options == null) options = new Options();
        if (!options.titles && !options.colon && !options.quotes && !options.ellipsis) {
            return text;
        }
        String s = text;
        if (options.ellipsis) s = applyEllipsisOnly(s);
        if (options.titles) s = TitleLexicon.wrapTitles(s, options.customTitles);
        if (options.colon || options.quotes) {
            s = DialoguePunctuation.apply(s, options.colon, options.quotes);
        }
        return s;
    }

    /**
     * Legacy title-only helper, without adding sentence punctuation or other
     * symbol rules.
     */
    public static String refineSymbols(String text) {
        Options options = new Options();
        options.titles = true;
        options.colon = false;
        options.quotes = false;
        options.ellipsis = false;
        return enhanceSymbols(text, options);
    }

    public static boolean containsCjk(String text) {
        if (text == null || text.isEmpty()) return false;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN) return true;
        }
        return false;
    }

    /** True when a clause is very likely an interrogative clause. */
    public static boolean looksLikeQuestion(String clause) {
        String s = cleanClause(clause);
        if (s.isEmpty()) return false;
        if (s.equals("哪里哪里") || s.equals("哪里哪儿")
                || s.equals("哪儿哪里") || s.equals("哪儿哪儿")) {
            return false;
        }
        if (s.endsWith("吗")) return true;
        if (isShortNeQuestion(s)) return true;
        if (s.contains("难道")) return true;
        if (looksLikeAnotA(s)) return true;
        if (looksLikeQuestionWord(s)) return true;
        String base = stripEndingParticles(s);
        if (base.endsWith("哪")) {
            int pos = base.length() - 1;
            if (!base.endsWith("没有哪") && !base.endsWith("天哪")
                    && !hasDeclarativeLeadBefore(base, pos)) {
                return true;
            }
        }
        return false;
    }

    /** True when a clause is very likely an exclamation. */
    public static boolean looksLikeExclamation(String clause) {
        String s = cleanClause(clause);
        if (s.isEmpty() || s.endsWith("吗")) return false;
        String base = stripEndingParticles(s);
        if (startsWithAny(s, EXCLAMATION_START_PHRASES)) return true;
        if (endsWithAny(s, EXCLAMATION_END_PHRASES)
                || endsWithAny(base, EXCLAMATION_END_PHRASES)) {
            return true;
        }
        if (endsWithAny(s, EXCLAMATION_PARTICLES)
                && endsWithAny(base, PARTICLE_END_PHRASES)) {
            return true;
        }
        return false;
    }

    private static String normalizeEllipsis(String text) {
        StringBuilder out = new StringBuilder(text.length());
        int n = text.length();
        int i = 0;
        while (i < n) {
            char c = text.charAt(i);
            if (c == '…') {
                while (i < n && text.charAt(i) == '…') i++;
                out.append("……");
            } else if (c == '.') {
                int j = i;
                while (j < n && text.charAt(j) == '.') j++;
                if (j - i >= 2) out.append("……");
                else out.append(text, i, j);
                i = j;
            } else if (c == '。') {
                int j = i;
                while (j < n && text.charAt(j) == '。') j++;
                if (j - i >= 2) out.append("……");
                else out.append(text, i, j);
                i = j;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private static String normalizeTrailingPause(String text) {
        int end = text.length();
        while (end > 0 && Character.isWhitespace(text.charAt(end - 1))) end--;
        if (end <= 0) return text;
        char c = text.charAt(end - 1);
        if (c == '，' || c == ',' || c == '、') {
            return text.substring(0, end - 1) + "……" + text.substring(end);
        }
        return text;
    }

    /**
     * Ellipsis-only handling for when voice punctuation is off but the
     * ellipsis toggle is on: normalize existing dots/ellipses, turn a trailing
     * pause comma into an ellipsis, and finish clearly hesitant tails.
     */
    private static String applyEllipsisOnly(String text) {
        String s = normalizeTrailingPause(normalizeEllipsis(text));
        return appendEllipsisForUnfinishedTail(s);
    }

    private static String appendEllipsisForUnfinishedTail(String text) {
        int end = text.length();
        while (end > 0 && Character.isWhitespace(text.charAt(end - 1))) end--;
        if (end <= 0) return text;
        if (!Character.isLetterOrDigit(text.charAt(end - 1))) return text;
        int start = end;
        while (start > 0) {
            char c = text.charAt(start - 1);
            if (c == '。' || c == '！' || c == '？' || c == '…' || c == '，' || c == ','
                    || c == '；' || c == ';' || c == '：' || c == ':' || c == '\n' || c == '\r') {
                break;
            }
            start--;
        }
        String tail = cleanClause(text.substring(start, end));
        if (looksLikeHesitation(tail) || looksLikeEllipsisTail(tail)) {
            return text.substring(0, end) + "……" + text.substring(end);
        }
        return text;
    }

    private static String refineSentences(String text, boolean allowEllipsis) {
        StringBuilder out = new StringBuilder(text.length() + 8);
        int n = text.length();
        int start = 0;
        int i = 0;
        while (i < n) {
            char c = text.charAt(i);
            if (c == '。' || c == '？' || c == '！') {
                out.append(refineSentence(text.substring(start, i), String.valueOf(c),
                        allowEllipsis));
                i++;
                start = i;
            } else if (c == '…') {
                int j = i;
                while (j < n && text.charAt(j) == '…') j++;
                String terminal = text.substring(i, j);
                if (allowEllipsis && terminal.length() < 2) terminal = "……";
                out.append(refineSentence(text.substring(start, i), terminal, allowEllipsis));
                i = j;
                start = j;
            } else {
                i++;
            }
        }
        if (start < n) out.append(refineSentence(text.substring(start), "", allowEllipsis));
        return out.toString();
    }

    private static String refineSentence(String content, String terminal,
                                         boolean allowEllipsis) {
        if (content == null) content = "";
        if (!hasSpokenContent(content)) {
            return content + (terminal == null ? "" : terminal);
        }
        if (terminal == null) terminal = "";
        if (terminal.isEmpty() && endsWithAsciiSentenceMark(content)) {
            return content;
        }
        List<String> parts = splitClauses(content);
        while (parts.size() > 1 && parts.get(parts.size() - 1).trim().isEmpty()) {
            parts.remove(parts.size() - 1);
        }
        if (parts.isEmpty()) parts.add("");
        StringBuilder out = new StringBuilder(content.length() + 4);
        int last = parts.size() - 1;
        for (int i = 0; i < last; i++) {
            String clause = parts.get(i);
            out.append(clause);
            out.append(internalMark(clause, allowEllipsis));
        }
        String lastClause = parts.get(last);
        out.append(lastClause);
        out.append(chooseTerminal(lastClause, terminal, allowEllipsis));
        return out.toString();
    }

    private static List<String> splitClauses(String content) {
        List<String> parts = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inBook = false;
        boolean inDoubleQuote = false;
        boolean inCornerQuote = false;
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (c == '《') inBook = true;
            else if (c == '》') inBook = false;
            else if (c == '“') inDoubleQuote = true;
            else if (c == '”') inDoubleQuote = false;
            else if (c == '「') inCornerQuote = true;
            else if (c == '」') inCornerQuote = false;
            if (c == '，' && !inBook && !inDoubleQuote && !inCornerQuote) {
                parts.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        parts.add(cur.toString());
        return parts;
    }

    private static String internalMark(String clause, boolean allowEllipsis) {
        String c = cleanClause(clause);
        if (c.isEmpty()) return "，";
        if (looksLikeQuestion(c)) return "？";
        if (looksLikeExclamation(c)) return "！";
        if (allowEllipsis && looksLikeHesitation(c)) return "……";
        return "，";
    }

    private static String chooseTerminal(String lastClause, String terminal,
                                         boolean allowEllipsis) {
        if (terminal != null && !terminal.isEmpty() && !"。".equals(terminal)) {
            return terminal;
        }
        String c = cleanClause(lastClause);
        if (looksLikeQuestion(c)) return "？";
        if (looksLikeExclamation(c)) return "！";
        if (allowEllipsis && looksLikeEllipsisTail(c)) return "……";
        return "。";
    }

    private static boolean isShortNeQuestion(String s) {
        if (!s.endsWith("呢")) return false;
        String prefix = s.substring(0, s.length() - 1);
        return prefix.equals("你") || prefix.equals("我") || prefix.equals("他")
                || prefix.equals("她") || prefix.equals("它") || prefix.equals("我们")
                || prefix.equals("你们") || prefix.equals("他们") || prefix.equals("咱们")
                || prefix.equals("然后") || prefix.equals("后来") || prefix.equals("接下来")
                || prefix.equals("下面") || prefix.equals("那么") || prefix.equals("还有")
                || prefix.equals("你说") || prefix.equals("那") || prefix.equals("这")
                || prefix.equals("咋") || prefix.equals("为什么");
    }

    private static boolean looksLikeAnotA(String s) {
        for (int i = 1; i + 1 < s.length(); i++) {
            if (s.charAt(i) == '不' && s.charAt(i - 1) == s.charAt(i + 1)) {
                int start = i - 1;
                int after = i + 2;
                if (!hasDeclarativeLeadBefore(s, start) && !blockedAfterAnotA(s, after)) {
                    return true;
                }
                i = after - 1;
            }
        }
        for (String phrase : A_NOT_A_PHRASES) {
            int from = 0;
            while (true) {
                int idx = s.indexOf(phrase, from);
                if (idx < 0) break;
                int after = idx + phrase.length();
                if (!hasDeclarativeLeadBefore(s, idx) && !blockedAfterAnotA(s, after)) {
                    return true;
                }
                from = idx + 1;
            }
        }
        return false;
    }

    private static boolean blockedAfterAnotA(String s, int after) {
        if (after >= s.length()) return false;
        char c = s.charAt(after);
        if (c == '都' || c == '也' || c == '就') return true;
        String tail = s.substring(after);
        return tail.startsWith("的话") || tail.startsWith("无所谓")
                || tail.startsWith("都行") || tail.startsWith("也行");
    }

    private static boolean looksLikeQuestionWord(String s) {
        int n = s.length();
        for (int i = 0; i < n; ) {
            String matched = null;
            for (String w : QUESTION_WORDS) {
                if (s.startsWith(w, i)) {
                    matched = w;
                    break;
                }
            }
            if (matched == null) {
                i++;
                continue;
            }
            int after = i + matched.length();
            boolean blocked = isBlockedAfterQuestionWord(s, after, matched)
                    || isNoQuestionPrefix(s, i, matched);
            if (!blocked && !hasDeclarativeLeadBefore(s, i)) return true;
            i = after;
        }
        return false;
    }

    private static boolean isBlockedAfterQuestionWord(String s, int after, String word) {
        if (after < s.length()) {
            char c = s.charAt(after);
            if (c == '都' || c == '也' || c == '就') return true;
            if ((word.equals("哪里") || word.equals("哪儿"))
                    && (s.startsWith("哪里", after) || s.startsWith("哪儿", after))) {
                return true;
            }
            if (word.equals("谁") && c == '谁') return true;
        }
        return false;
    }

    private static boolean isNoQuestionPrefix(String s, int start, String word) {
        char prev = start > 0 ? s.charAt(start - 1) : 0;
        boolean prevTwoNo = start >= 2
                && s.charAt(start - 2) == '没' && s.charAt(start - 1) == '有';
        boolean prevTwoNotCount = start >= 2
                && s.charAt(start - 2) == '不' && s.charAt(start - 1) == '算';
        if (word.startsWith("怎么")) {
            return prev == '不' || prev == '没';
        }
        if (word.startsWith("什么") || word.equals("为什么")) {
            if (prev == '没' || prevTwoNo || prevTwoNotCount) return true;
            return word.equals("为什么") && prev == '不';
        }
        if (word.startsWith("多少") || word.startsWith("多")) {
            return prev == '没' || prevTwoNo;
        }
        if (word.startsWith("哪") || word.equals("谁")) {
            return prev == '没' || prevTwoNo;
        }
        if (word.equals("啥") || word.equals("咋")) {
            return prev == '不' || prev == '没' || prevTwoNo;
        }
        return false;
    }

    private static boolean hasDeclarativeLeadBefore(String s, int index) {
        for (String lead : DECLARATIVE_LEADS) {
            int pos = s.indexOf(lead);
            if (pos >= 0 && pos < index) return true;
        }
        return false;
    }

    private static String cleanClause(String clause) {
        if (clause == null) return "";
        int start = 0;
        int end = clause.length();
        while (start < end && isClauseTrim(clause.charAt(start))) start++;
        while (end > start && isClauseTrim(clause.charAt(end - 1))) end--;
        return clause.substring(start, end);
    }

    private static boolean isClauseTrim(char c) {
        if (Character.isWhitespace(c)) return true;
        return "，。！？；：、,.!?;:“”‘’「」『』（）()《》【】".indexOf(c) >= 0;
    }

    private static String stripEndingParticles(String s) {
        int end = s.length();
        while (end > 0 && "啊呀哇啦哟喔哦吧嘛呢".indexOf(s.charAt(end - 1)) >= 0) {
            end--;
        }
        return s.substring(0, end);
    }

    private static boolean startsWithAny(String s, String[] phrases) {
        for (String p : phrases) {
            if (s.startsWith(p)) return true;
        }
        return false;
    }

    private static boolean endsWithAny(String s, String[] phrases) {
        for (String p : phrases) {
            if (s.endsWith(p)) return true;
        }
        return false;
    }

    private static boolean looksLikeHesitation(String clause) {
        String s = cleanClause(clause);
        return !s.isEmpty() && endsWithAny(s, HESITATION_ENDINGS);
    }

    private static boolean looksLikeEllipsisTail(String clause) {
        String s = cleanClause(clause);
        return !s.isEmpty() && endsWithAny(s, ELLIPSIS_ENDINGS);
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

    private static boolean endsWithAsciiSentenceMark(String text) {
        int end = text.length();
        while (end > 0) {
            char c = text.charAt(end - 1);
            if (Character.isWhitespace(c) || c == '"' || c == '”' || c == '’'
                    || c == '」' || c == '』') {
                end--;
            } else {
                break;
            }
        }
        if (end <= 0) return false;
        char c = text.charAt(end - 1);
        return c == '.' || c == '!' || c == '?';
    }

    private static String[] sortedByLength(String[] source) {
        String[] out = source.clone();
        for (int i = 1; i < out.length; i++) {
            String value = out[i];
            int j = i - 1;
            while (j >= 0 && out[j].length() < value.length()) {
                out[j + 1] = out[j];
                j--;
            }
            out[j + 1] = value;
        }
        return out;
    }
}
