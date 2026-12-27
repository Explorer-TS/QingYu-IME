import com.local.qingyuime.ime.Candidate;
import com.local.qingyuime.ime.PinyinCorrection;
import com.local.qingyuime.ime.PinyinEngine;
import java.io.FileInputStream;
import java.util.List;

/** Host check for pinyin typing corrections (swap/missing/wrong/extra). */
public class TypoCheck {
    static int failed = 0;
    static void check(boolean ok, String msg) {
        System.out.println((ok ? "OK  " : "FAIL") + " " + msg);
        if (!ok) failed++;
    }
    public static void main(String[] args) throws Exception {
        PinyinEngine e = new PinyinEngine();
        e.load(new FileInputStream("app/src/main/assets/dict/chars.tsv.gz"),
               new FileInputStream("app/src/main/assets/dict/words.tsv.gz"));
        PinyinCorrection swap = e.correctionForPinyin("shne");
        check(swap != null && "shen".equals(swap.corrected) && swap.swap
                && swap.markStart == 2 && swap.markEnd == 4, "shne -> shen (swap)");
        List<Candidate> swapped = e.candidatesForPinyin("shne", 20);
        check(!swapped.isEmpty() && swapped.get(0).text.equals("身")
                && swapped.get(0).reading.startsWith("⇄ "), "shne first candidate annotated");
        PinyinCorrection missing = e.correctionForPinyin("shn");
        check(missing != null && missing.corrected.length() > 3, "shn offers missing-letter fix");
        List<Candidate> missingCandidates = e.candidatesForPinyin("shn", 30);
        boolean hasShen = false;
        for (Candidate c : missingCandidates) {
            if (c.text.equals("身") && c.reading.startsWith("→ ")) hasShen = true;
        }
        check(hasShen, "shn candidates include shen fix");
        List<Candidate> wordCandidates = e.candidatesForPinyin("shendo", 30);
        boolean hasShendu = false;
        for (Candidate c : wordCandidates) {
            if (c.text.equals("深度")) hasShendu = true;
        }
        check(hasShendu, "shendo candidates include shendu");
        check(e.correctionForPinyin("shen") == null, "valid shen is not corrected");
        // A neighbouring key (j next to h) inside a valid word.
        PinyinCorrection near = e.correctionForPinyin("nijao");
        check(near != null && "nihao".equals(near.corrected), "nijao -> nihao (neighbour key)");
        PinyinCorrection nihap = e.correctionForPinyin("nihap");
        check(nihap != null && "nihao".equals(nihap.corrected), "nihap -> nihao");
        // A typo inside a long pinyin string is repaired, not just a short word.
        PinyinCorrection longFix = e.correctionForPinyin("nihaoshijje");
        check(longFix != null && "nihaoshijie".equals(longFix.corrected),
                "nihaoshijje -> nihaoshijie (long string)");
        List<Candidate> longCandidates = e.candidatesForPinyin("nihaoshijje", 30);
        check(!longCandidates.isEmpty() && longCandidates.get(0).text.equals("你好世界")
                && longCandidates.get(0).reading.startsWith("→ "),
                "long typo first candidate is the repaired sentence");
        // Valid pinyin and a trailing partial syllable are not "corrected".
        check(e.correctionForPinyin("nihaoshijie") == null,
                "valid nihaoshijie is not corrected");
        check(e.correctionForPinyin("woxiangq") == null,
                "partial woxiangq is not treated as a typo");
        List<Candidate> qv = e.candidatesForPinyin("woxiangqv", 30);
        boolean repaired = false;
        for (Candidate c : qv) {
            if (c.corrected && (c.text.equals("我想起") || c.text.equals("我相去"))) {
                repaired = true;
            }
        }
        check(repaired, "woxiangqv offers a repaired sentence candidate");
        System.out.println(failed == 0 ? "ALL PASS" : ("FAILED " + failed));
        if (failed != 0) System.exit(1);
    }
}
