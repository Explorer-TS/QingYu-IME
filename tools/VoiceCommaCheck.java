import com.local.qingyuime.ime.VoiceText;
import com.local.qingyuime.ime.PunctuationRefiner;
import com.local.qingyuime.ime.ClassicalPhraseCorrector;

import java.util.Arrays;

public final class VoiceCommaCheck {
    public static void main(String[] args) throws Exception {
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
        check("你好".equals(VoiceText.stripTrailingPunctuation("你好。")),
                "strip trailing period only");
        check("你好，世界".equals(VoiceText.stripTrailingPunctuation("你好，世界！")),
                "strip trailing exclamation only");
        check("Hello".equals(VoiceText.stripTrailingPunctuation("Hello.")),
                "strip trailing ASCII period");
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
        check("周杰伦的《晴天》，是我非常喜欢的一首歌。".equals(
                PunctuationRefiner.refine("周杰伦的晴天，是我非常喜欢的一首歌。")),
                "soft title across comma copula");
        check("周杰伦的《晴天》是我非常喜欢的一首歌。".equals(
                PunctuationRefiner.refine("周杰伦的晴天是我非常喜欢的一首歌")),
                "soft title without comma");
        check("《西游记》是一部小说。".equals(
                PunctuationRefiner.refine("西游记是一部小说")),
                "strong title at sentence start");
        check("《红楼梦》又名《石头城》。".equals(
                PunctuationRefiner.refine("红楼梦又名石头城")),
                "alias title after known work");
        check("《红楼梦》又名《石头记》。".equals(
                PunctuationRefiner.refine("红楼梦又名石头记")),
                "alias title 石头记");
        check("南京又名石头城。".equals(
                PunctuationRefiner.refine("南京又名石头城")),
                "place alias not wrapped");
        check("我的朋友，他看了一部电影。".equals(
                PunctuationRefiner.refine("我的朋友，他看了一部电影。")),
                "soft title comma not work cue");
        check("周杰伦的晴天是我非常喜欢的一首歌。".equals(
                PunctuationRefiner.refine("周杰伦的晴天是我非常喜欢的一首歌", false)),
                "voice punctuation without title symbols");
        check("《红楼梦》又名《石头城》".equals(
                PunctuationRefiner.refineSymbols("红楼梦又名石头城")),
                "symbol-only title wrapping");
        check("周杰伦的《晴天》，是我非常喜欢的一首歌。".equals(
                PunctuationRefiner.refineSymbols("周杰伦的晴天，是我非常喜欢的一首歌。")),
                "symbol-only title wrapping across comma");
        check("周杰伦的晴天是我非常喜欢的一首歌。".equals(
                VoiceText.addSentenceEndingIfNeeded(
                        "周杰伦的晴天是我非常喜欢的一首歌", false, false)),
                "sentence ending without title symbols");
        check("周杰伦的《晴天》是我非常喜欢的一首歌。".equals(
                VoiceText.addSentenceEndingIfNeeded(
                        "周杰伦的晴天是我非常喜欢的一首歌", false, true)),
                "sentence ending with title symbols");
        check("他说：“我今天不去了。”".equals(
                PunctuationRefiner.refine("他说，我今天不去了。")),
                "direct speech gets colon and quotes");
        check("他告诉我，他明天来。".equals(
                PunctuationRefiner.refine("他告诉我，他明天来。")),
                "reported speech stays unquoted");
        check("他说他明天来。".equals(
                PunctuationRefiner.refine("他说他明天来")),
                "speech without comma stays reported");
        check("他说：“明天会下雨。”".equals(
                PunctuationRefiner.refine("他说，明天会下雨。")),
                "comma speech with plain content is quoted");
        check("他问我：“你去哪儿？”".equals(
                PunctuationRefiner.refine("他问我，你去哪儿？")),
                "question dialogue gets quotes");
        check("他说：“他明天来吗？”".equals(
                PunctuationRefiner.refine("他说，他明天来吗？")),
                "third person question is direct speech");
        check("据说，明天会下雨。".equals(
                PunctuationRefiner.refine("据说，明天会下雨。")),
                "reportative 据说 is not dialogue");
        check("原因很简单：他没来。".equals(
                PunctuationRefiner.refine("原因很简单，他没来。")),
                "explanatory colon cue");
        check("我喜欢水果，比如：苹果和香蕉。".equals(
                PunctuationRefiner.refine("我喜欢水果，比如，苹果和香蕉。")),
                "colon after 比如");
        check("注意：安全第一。".equals(
                PunctuationRefiner.refine("注意，安全第一。")),
                "colon after 注意");
        check("也就是说：他不来。".equals(
                PunctuationRefiner.refine("也就是说，他不来。")),
                "colon after 也就是说");
        PunctuationRefiner.Options noQuotes = new PunctuationRefiner.Options();
        noQuotes.quotes = false;
        check("他问我：你去哪儿？".equals(
                PunctuationRefiner.refine("他问我，你去哪儿？", noQuotes)),
                "colon without dialogue quotes");
        PunctuationRefiner.Options noColon = new PunctuationRefiner.Options();
        noColon.colon = false;
        check("他说，“我今天不去了。”".equals(
                PunctuationRefiner.refine("他说，我今天不去了。", noColon)),
                "dialogue quotes without colon");
        check("我那个……".equals(PunctuationRefiner.refine("我那个..")),
                "double dot ellipsis normalized");
        check("我想说……".equals(PunctuationRefiner.refine("我想说，")),
                "trailing pause becomes ellipsis");
        check("他说：“我那个……”".equals(
                PunctuationRefiner.refine("他说，我那个……")),
                "dialogue ending in ellipsis");
        PunctuationRefiner.Options noEllipsis = new PunctuationRefiner.Options();
        noEllipsis.ellipsis = false;
        check("我那个。".equals(PunctuationRefiner.refine("我那个", noEllipsis)),
                "ellipsis recognition can be disabled");
        PunctuationRefiner.Options customTitles = new PunctuationRefiner.Options();
        customTitles.customTitles = Arrays.asList("我的小说", "晴天");
        check("你看过《我的小说》吗？".equals(
                PunctuationRefiner.refine("你看过我的小说吗", customTitles)),
                "custom title from manual input");
        check("今天《晴天》。".equals(
                PunctuationRefiner.refine("今天晴天", customTitles)),
                "custom title beats missing built-in cue");
        check("他说：“《我的小说》很好看。”".equals(
                PunctuationRefiner.refine("他说，我的小说很好看。", customTitles)),
                "custom title inside dialogue");
        PunctuationRefiner.Options symbolsOnly = new PunctuationRefiner.Options();
        check("他说：“我那个……”".equals(
                PunctuationRefiner.enhanceSymbols("他说，我那个", symbolsOnly)),
                "symbol-only dialogue and ellipsis");
        check("原因很简单：他没来".equals(
                PunctuationRefiner.enhanceSymbols("原因很简单，他没来", symbolsOnly)),
                "symbol-only colon cue");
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
        ClassicalPhraseCorrector classical = ClassicalPhraseCorrector.fromLines(
                Arrays.asList("先帝创业未半而中道崩殂"));
        check("先帝创业未半而中道崩殂".equals(
                classical.correct("先帝创业未半而中道奔走")),
                "classical quote corrective match");
        check("先帝创业未半，而中道崩殂。".equals(
                classical.correct("先帝创业未半，而中道奔走。")),
                "classical correction preserves punctuation");
        check("今天天气很好。".equals(classical.correct("今天天气很好。")),
                "unrelated speech text untouched");
        try (java.io.InputStream in = new java.io.FileInputStream(
                "app/src/main/assets/dict/classical-quotes.txt")) {
            ClassicalPhraseCorrector asset = ClassicalPhraseCorrector.fromAsset(in);
            check("先帝创业未半而中道崩殂".equals(
                    asset.correct("先帝创业未半而中道奔走")),
                    "bundled classical quote list corrects the speech result");
        }
        ClassicalPhraseCorrector multiple = ClassicalPhraseCorrector.fromLines(
                Arrays.asList("先帝创业未半而中道崩殂", "落霞与孤鹜齐飞"));
        check("先帝创业未半而中道崩殂落霞与孤鹜齐飞".equals(
                multiple.correct("先帝创业未半而中道奔走落霞与孤鹜齐非")),
                "multiple classical phrases corrected in one final result");
        System.out.println("VOICE TEXT ALL PASS");
    }

    private static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
    }
}
