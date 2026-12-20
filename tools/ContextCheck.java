import com.local.qingyuime.ime.PinyinEngine;
import java.io.FileInputStream;

/** Host check for the local context bonus used before personal ranking. */
public class ContextCheck {
    static int failed = 0;
    static void expect(PinyinEngine e, String before, String candidate, String after, boolean positive) {
        double score = e.contextScore(before, candidate, after);
        boolean ok = positive ? score > 0 : score == 0;
        System.out.println((ok ? "OK  " : "FAIL") + " " + before + " + " + candidate + " + "
                + after + " -> " + score);
        if (!ok) failed++;
    }
    public static void main(String[] args) throws Exception {
        PinyinEngine e = new PinyinEngine();
        e.load(new FileInputStream("app/src/main/assets/dict/chars.tsv.gz"),
               new FileInputStream("app/src/main/assets/dict/words.tsv.gz"));
        expect(e, "电", "视", "", true);
        expect(e, "电", "是", "", false);
        expect(e, "深度", "求索", "", true);
        expect(e, "深度", "求所", "", false);
        expect(e, "", "是", "", false);
        System.out.println(failed == 0 ? "ALL PASS" : ("FAILED " + failed));
        if (failed != 0) System.exit(1);
    }
}
