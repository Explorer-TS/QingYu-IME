import com.local.qingyuime.ime.VoiceText;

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
        System.out.println("VOICE TEXT ALL PASS");
    }

    private static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
    }
}
