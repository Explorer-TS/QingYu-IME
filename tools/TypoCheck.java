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
        System.out.println(failed == 0 ? "ALL PASS" : ("FAILED " + failed));
        if (failed != 0) System.exit(1);
    }
}
