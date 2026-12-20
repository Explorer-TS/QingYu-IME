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
        System.out.println("VOICE TEXT ALL PASS");
    }

    private static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
    }
}
