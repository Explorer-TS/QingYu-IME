import com.local.qingyuime.ime.Candidate;
import com.local.qingyuime.ime.EnglishDictionary;
import com.local.qingyuime.ime.PinyinEngine;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

public class PinyinCheck {
    static int failed = 0;
    static EnglishDictionary english;
    static void expect(PinyinEngine e, boolean t9, String input, String first, String contains) {
        List<Candidate> c = t9 ? e.candidatesForT9(input, 100) : e.candidatesForPinyin(input, 100);
        if (!t9 && english != null && english.isReady() && english.containsWord(input)) {
            List<Candidate> kept = new ArrayList<>();
            for (Candidate x : c) {
                if (!x.reading.startsWith("⇄ ") && !x.reading.startsWith("→ ")) kept.add(x);
            }
            c = kept;
        }
        boolean ok = !c.isEmpty() && (first == null || c.get(0).text.equals(first))
                && (contains == null || c.stream().anyMatch(x -> x.text.equals(contains)));
        System.out.println((ok ? "OK  " : "FAIL") + (t9 ? " T9 " : " PY ") + input + " -> " + c);
        if (!ok) failed++;
        for (Candidate x : c) {
            if (x.consume <= 0 || x.consume > input.length()) { System.out.println("FAIL bad consume"); failed++; }
        }
    }
    public static void main(String[] args) throws Exception {
        PinyinEngine e = new PinyinEngine();
        e.load(new FileInputStream("app/src/main/assets/dict/chars.tsv.gz"),
               new FileInputStream("app/src/main/assets/dict/words.tsv.gz"));
        english = new EnglishDictionary();
        english.load(new FileInputStream("app/src/main/assets/dict/english.tsv.gz"));
        String customPinyin = e.pinyinForText("轻语输入法");
        String customT9 = e.t9ForText("轻语输入法");
        if (!"qingyushurufa".equals(customPinyin) || !"7464987487832".equals(customT9)) {
            System.out.println("FAIL custom word pinyin=" + customPinyin + " t9=" + customT9);
            failed++;
        } else {
            System.out.println("OK  custom word pinyin/t9");
        }
        if (!"bu".equals(e.fourteenForText("你"))) {
            System.out.println("FAIL 14-key code " + e.fourteenForText("你"));
            failed++;
        } else {
            List<Candidate> c14 = e.candidatesFor14("bu", 60);
            boolean hasNi = c14.stream().anyMatch(x -> "你".equals(x.text));
            System.out.println((hasNi ? "OK  " : "FAIL") + " 14-key bu -> " + c14);
            if (!hasNi) failed++;
        }
        expect(e, false, "ni", "你", null);
        expect(e, false, "nihao", "你好", "你");
        expect(e, false, "nihaoma", "你好吗", "你好吗");
        expect(e, false, "shenduqiusuo", "深度求索", "深度求索");
        expect(e, false, "qiusuo", "求索", "求索");
        expect(e, false, "nihaoshijie", "你好", null);
        expect(e, false, "wobuzhidao", "我", null);
        expect(e, false, "zhongguo", "中国", null);
        expect(e, false, "xianzai", "现在", null);
        expect(e, false, "hello", "hello", null);
        expect(e, false, "haode", "好的", null);
        expect(e, false, "jian", null, "键");
        expect(e, false, "chongzhi", "重置", null);
        expect(e, false, "wenquxing", "文曲星", null);
        expect(e, false, "w", "我", "w");
        expect(e, false, "s", "是", "s");
        expect(e, false, "sh", "是", "sh");
        expect(e, false, "xian", "先", "西安");
        expect(e, true, "96", "我", null);
        expect(e, true, "64426", "你好", null);
        expect(e, true, "426", "好", null);
        expect(e, true, "64", "你", "米");
        List<Candidate> step = e.candidatesForPinyin("nihaoshijie", 100);
        List<Candidate> wq = e.candidatesForPinyin("wenquxing", 100);
        boolean wqTone = false, typoPresent = false;
        for (Candidate x : wq) {
            if ("文曲星".equals(x.text) && x.reading.contains("qǔ")) wqTone = true;
            if ("闻曲星".equals(x.text)) typoPresent = true;
        }
        if (!wqTone || typoPresent) {
            System.out.println("FAIL wenquxing tone/typo wq=" + wq);
            failed++;
        } else {
            System.out.println("OK  wenquxing qǔ and no 闻曲星");
        }
        boolean fullGuess = false;
        for (Candidate x : step) {
            if (x.consume == "nihaoshijie".length() && !x.text.equals("nihaoshijie")) {
                fullGuess = true;
            }
        }
        System.out.println((fullGuess ? "FAIL" : "OK  ") + " no full-sentence guess for nihaoshijie");
        if (fullGuess) failed++;
        System.out.println(failed == 0 ? "ALL PASS" : ("FAILED " + failed));
        if (failed != 0) System.exit(1);
    }
}
