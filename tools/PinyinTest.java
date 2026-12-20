import com.local.qingyuime.ime.Candidate;
import com.local.qingyuime.ime.PinyinEngine;
import java.io.FileInputStream;
import java.util.List;

public class PinyinTest {
    static void show(PinyinEngine e, String kind, String input) {
        List<Candidate> c = kind.equals("p") ? e.candidatesForPinyin(input, 60) : e.candidatesForT9(input, 60);
        System.out.println((kind.equals("p") ? "P" : "T") + " " + input + " -> " + c);
    }
    public static void main(String[] args) throws Exception {
        PinyinEngine e = new PinyinEngine();
        e.load(new FileInputStream("app/src/main/assets/dict/chars.tsv.gz"),
               new FileInputStream("app/src/main/assets/dict/words.tsv.gz"));
        System.out.println("ready=" + e.isReady() + " chars=" + e.charCount() + " words=" + e.wordCount());
        for (String s : new String[]{"ni", "hao", "wo", "shi", "xian", "nihao", "nihaoma", "zhongguo", "xianzai", "w", "women", "shenme", "hello", "lv", "nv", "a", "nihaoa"}) show(e, "p", s);
        for (String s : new String[]{"64", "426", "6426", "6426426", "96", "24", "hello"}) show(e, "t", s);
    }
}
