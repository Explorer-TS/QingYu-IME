import com.local.qingyuime.ime.Candidate;
import com.local.qingyuime.ime.MorseEngine;

import java.io.FileInputStream;
import java.util.List;

public final class MorseCheck {
    public static void main(String[] args) throws Exception {
        MorseEngine e = new MorseEngine();
        e.load(new FileInputStream("app/src/main/assets/dict/english.tsv.gz"),
                new FileInputStream("app/src/main/assets/dict/words.tsv.gz"),
                new FileInputStream("app/src/main/assets/dict/chars.tsv.gz"));
        if (e.englishCount() < 1000 || e.chineseCount() < 1000) {
            throw new AssertionError("morse dictionaries too small");
        }

        // A complete standard letter must be available even if its code is a
        // prefix of longer English words.
        List<Candidate> dot = e.candidatesForInput(".", false, 60);
        if (dot.isEmpty() || !"e".equals(dot.get(0).text)) {
            throw new AssertionError("exact letter fallback failed: " + dot);
        }
        // Whole-word prefix matching, with the word's Morse carried on the
        // candidate itself.
        String helloCode = MorseEngine.morseFor("hello");
        List<Candidate> hello = e.candidatesForInput(helloCode, false, 60);
        assertContains(hello, "hello");
        Candidate found = find(hello, "hello");
        if (found == null || !helloCode.equals(found.morse)) {
            throw new AssertionError("hello missing its Morse code");
        }
        // Raw display symbols are accepted and normalized.
        assertContains(e.candidatesForInput(MorseEngine.display(helloCode), false, 60),
                "hello");
        if ("".equals(MorseEngine.morseFor("ni"))) {
            throw new AssertionError("pinyin Morse should not be empty");
        }
        if (!"—".equals(MorseEngine.display("-")) || !"·".equals(MorseEngine.display("."))) {
            throw new AssertionError("Morse display mapping wrong");
        }
        if (!"".equals(MorseEngine.morseFor("中国"))) {
            throw new AssertionError("non-ASCII text should not produce Morse");
        }

        List<Candidate> ni = e.candidatesForInput(MorseEngine.morseFor("ni"), true, 100);
        assertContains(ni, "你");
        String nihao = MorseEngine.morseFor("nihao");
        List<Candidate> niHao = e.candidatesForInput(nihao, true, 100);
        assertContains(niHao, "你好");
        Candidate chinese = find(niHao, "你好");
        if (chinese == null || !"nihao".equals(chinese.pinyin)
                || !nihao.equals(chinese.morse)) {
            throw new AssertionError("Chinese candidate detail wrong: " + chinese);
        }
        if (!e.candidatesForInput("2", false, 10).isEmpty()) {
            throw new AssertionError("non-Morse input should be rejected");
        }
        System.out.println("MorseCheck OK");
    }

    private static Candidate find(List<Candidate> list, String text) {
        for (Candidate c : list) {
            if (text.equals(c.text)) return c;
        }
        return null;
    }

    private static void assertContains(List<Candidate> list, String text) {
        if (find(list, text) == null) {
            throw new AssertionError("missing " + text + " in " + list);
        }
    }
}
