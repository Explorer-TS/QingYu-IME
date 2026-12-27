import com.local.qingyuime.ime.VoiceText;
import com.local.qingyuime.ime.PunctuationRefiner;

public final class VoiceCommaCheck {
    public static void main(String[] args) {
        check(!VoiceText.hasSpokenContent("，"), "comma-only");
        check(!VoiceText.hasSpokenContent("。！？"), "punctuation-only");
        check(VoiceText.hasSpokenContent("你好"), "Chinese text");
        check(VoiceText.hasSpokenContent("Hello"), "English text");
        check(VoiceText.hasSpokenContent("123"), "digits");
        check("你好，".equals(VoiceText.addCommaIfNeeded("你好", false)), "append Chinese comma");
        check("你好。".equals(VoiceText.addCommaIfNeeded("你好。", false)), "keep existing period");
        check("你好，".equals(VoiceText.addCommaIfNeeded("你好，", false)), "no duplicate comma");
        check("Hello, ".equals(VoiceText.addCommaIfNeeded("Hello", true)), "append English comma");
        check("".equals(VoiceText.addCommaIfNeeded("，", false)), "discard punctuation-only");
        check("你好。 ".equals(VoiceText.addCommaIfNeeded("你好。 ", false)), "punctuation before trailing space");
        check("你好，\n".equals(VoiceText.addCommaIfNeeded("你好，\n", false)), "comma before trailing newline");
        check("你好，世界。".equals(VoiceText.collapseRepeatedPunctuation("你好，，世界。。")), "collapse duplicate punctuation");
        check("你好？！".equals(VoiceText.collapseRepeatedPunctuation("你好？！")), "keep different punctuation");
        check("你好 我是头牛我来帮你守护房子".equals(VoiceText.stripPunctuation("你好， 我是头牛。我来帮你守护房子。")), "strip all punctuation");
        check("你好。".equals(VoiceText.collapseRepeatedPunctuation("你好，。")), "comma then period");
        check("你好。".equals(VoiceText.collapseRepeatedPunctuation("你好。，")), "period then comma");
        check("你好？".equals(VoiceText.collapseRepeatedPunctuation("你好，？")), "comma then question");
        check("你好，我是头牛。".equals(
                VoiceText.normalizePunctuationSpacing("你好， 我是头牛。")),
                "remove space after full-width comma");
        check("你好，我是头牛。".equals(
                VoiceText.normalizePunctuationSpacing("你好 ， 我是头牛 。")),
                "remove spaces around full-width punctuation");
        check("OK，你试一下。".equals(
                VoiceText.normalizePunctuationSpacing("OK， 你试一下。")),
                "mixed English/Chinese punctuation");
        check("Hello, world".equals(
                VoiceText.normalizePunctuationSpacing("Hello, world")),
                "keep ASCII comma space");
        check("你好。".equals(PunctuationRefiner.refine("你好")), "refine plain sentence");
        check("你好吗？".equals(PunctuationRefiner.refine("你好吗")), "question particle");
        check("你去哪里？".equals(PunctuationRefiner.refine("你去哪里")), "question word");
        check("你叫什么名字？".equals(PunctuationRefiner.refine("你叫什么名字")),
                "mid-sentence question word");
        check("太好了！".equals(PunctuationRefiner.refine("太好了")), "strong exclamation");
        check("天哪！".equals(PunctuationRefiner.refine("天哪")), "interjection exclamation");
        check("你在家呢。".equals(PunctuationRefiner.refine("你在家呢")), "declarative 呢");
        check("你说呢？".equals(PunctuationRefiner.refine("你说呢")), "question 呢");
        check("我知道你去哪里。".equals(PunctuationRefiner.refine("我知道你去哪里")),
                "embedded question stays statement");
        check("我什么都吃。".equals(PunctuationRefiner.refine("我什么都吃")),
                "question word with 都 stays statement");
        check("我那个……".equals(PunctuationRefiner.refine("我那个")), "ellipsis tail");
        check("我那个……我想想。".equals(PunctuationRefiner.refine("我那个，我想想")),
                "ellipsis before another clause");
        check("太好了！我们走吧。".equals(PunctuationRefiner.refine("太好了，我们走吧")),
                "exclamation comma upgrade");
        check("你去哪里？我跟你去。".equals(PunctuationRefiner.refine("你去哪里，我跟你去")),
                "question comma upgrade");
        check("我看过《红楼梦》。".equals(PunctuationRefiner.refine("我看过红楼梦")),
                "known book title");
        check("《红楼梦》很好看。".equals(PunctuationRefiner.refine("红楼梦很好看")),
                "known title at sentence start");
        check("我看过《三体》。".equals(PunctuationRefiner.refine("我看过三体")),
                "soft title with cue");
        check("三体问题很难。".equals(PunctuationRefiner.refine("三体问题很难")),
                "technical term not wrapped");
        check("《红楼梦》很好看。".equals(PunctuationRefiner.refine("“红楼梦”很好看")),
                "quoted title gets book marks");
        check("我那个……".equals(PunctuationRefiner.refine("我那个...")),
                "ASCII ellipsis normalized");
        check("你好……".equals(PunctuationRefiner.refine("你好……")),
                "existing ellipsis preserved");
        check("Hello.".equals(PunctuationRefiner.refine("Hello.")),
                "English text untouched by Chinese refiner");
        check("今天天气很好啊！".equals(PunctuationRefiner.refine("今天天气很好啊")),
                "particle exclamation with cue");
        check("太阳出来了啊。".equals(PunctuationRefiner.refine("太阳出来了啊")),
                "太阳 is not 太 intensifier");
        check("你好啊！".equals(PunctuationRefiner.refine("你好啊")), "greeting exclamation");
        check("你好。".equals(VoiceText.addSentenceEndingIfNeeded("你好", false)),
                "sentence-ending fallback uses period");
        check("你好吗？".equals(VoiceText.addSentenceEndingIfNeeded("你好吗", false)),
                "sentence-ending fallback uses question");
        check("Hello, ".equals(VoiceText.addSentenceEndingIfNeeded("Hello", true)),
                "English fallback still uses comma");
        check("".equals(VoiceText.addSentenceEndingIfNeeded("，", false)),
                "punctuation-only stays empty");
        check(VoiceText.endsWithEllipsis("你好……"), "detect ellipsis trailing");
        check(!VoiceText.endsWithEllipsis("你好。"), "plain period is not ellipsis");
        String once = PunctuationRefiner.refine("我看过红楼梦，太好了，你去哪里");
        check(once.equals(PunctuationRefiner.refine(once)), "refiner is idempotent");
        System.out.println("VOICE TEXT ALL PASS");
    }

    private static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
    }
}
