import com.local.qingyuime.ime.Candidate;
import com.local.qingyuime.ime.EnglishDictionary;
import com.local.qingyuime.ime.PinyinEngine;
import java.io.FileInputStream;
import java.util.List;

/** Host checks for front/back nasal Pinyin and English spelling suggestions. */
public class CorrectionCheck {
    static int failed = 0;

    static void check(boolean ok, String message) {
        System.out.println((ok ? "OK  " : "FAIL") + " " + message);
        if (!ok) failed++;
    }

    static Candidate find(List<Candidate> list, String text, boolean corrected) {
        for (Candidate c : list) {
            if (c.text.equals(text) && c.corrected == corrected) return c;
        }
        return null;
    }

    public static void main(String[] args) throws Exception {
        PinyinEngine p = new PinyinEngine();
        p.load(new FileInputStream("app/src/main/assets/dict/chars.tsv.gz"),
               new FileInputStream("app/src/main/assets/dict/words.tsv.gz"));

        Candidate shengCandidate = find(p.candidatesForPinyin("shen", 30), "生", true);
        check(shengCandidate != null, "pinyin shen suggests 生 as a nasal correction");
        check(shengCandidate != null && shengCandidate.reading.equals("shēng"),
                "shen correction carries tone-marked reading: "
                        + (shengCandidate == null ? "" : shengCandidate.reading));
        Candidate nihao = find(p.candidatesForPinyin("nihao", 30), "你好", false);
        check(nihao != null && nihao.reading.equals("nǐ hǎo"),
                "word candidate carries tone-marked reading");
        check(find(p.candidatesForPinyin("sheng", 30), "身", true) != null,
                "pinyin sheng suggests 身 as a nasal correction");
        check(find(p.candidatesForPinyin("shenri", 30), "生日", true) != null,
                "pinyin shenri suggests 生日");
        check(find(p.candidatesForPinyin("qinnian", 30), "青年", true) != null,
                "pinyin qinnian suggests 青年");
        check(find(p.candidatesForPinyin("xian", 30), "向", true) != null,
                "pinyin xian suggests 向");
        check(find(p.candidatesForT9("7436", 30), "生", true) != null,
                "T9 7436 suggests 生");
        check(find(p.candidatesForT9("74364", 30), "身", true) != null,
                "T9 74364 suggests 身");
        check(find(p.candidatesForT9("826", 30), "唐", true) != null,
                "T9 826 suggests 唐");

        EnglishDictionary e = new EnglishDictionary();
        e.load(new FileInputStream("app/src/main/assets/dict/english.tsv.gz"));
        List<String> helo = e.suggest("helo", 6);
        check(!helo.isEmpty() && helo.get(0).equals("hello"), "helo -> hello: " + helo);
        List<String> wrold = e.suggest("wrold", 6);
        check(!wrold.isEmpty() && wrold.get(0).equals("world"), "wrold -> world: " + wrold);
        check(e.suggest("recieve", 6).contains("receive"), "recieve -> receive: " + e.suggest("recieve", 6));
        check(e.suggest("definately", 6).contains("definitely"), "definately -> definitely");
        check(e.suggest("adress", 6).contains("address"), "adress -> address");
        check(e.suggest("teh", 6).contains("the"), "teh -> the");
        check(e.suggest("hello", 6).isEmpty(), "hello is treated as a correct word");
        check(e.meaning("hello").contains("喂"), "English candidates carry a Chinese gloss: "
                + e.meaning("hello"));
        check(e.meaning("address").contains("地址"), "gloss for address: " + e.meaning("address"));
        check(e.suggest("hel", 6).contains("help"), "prefix hel -> help");
        check(e.suggest("wor", 6).contains("work"), "prefix wor -> work");
        int[] seg = p.syllableAt("nihaoma", 2);
        check(seg != null && seg[0] == 2 && seg[1] == 5,
                "syllableAt selects hao inside nihaoma");
        int[] first = p.syllableAt("nihaoma", 0);
        check(first != null && first[0] == 0 && first[1] == 2,
                "syllableAt selects ni inside nihaoma");

        System.out.println(failed == 0 ? "ALL PASS" : ("FAILED " + failed));
        if (failed != 0) System.exit(1);
    }
}
