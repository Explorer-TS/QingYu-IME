import com.local.qingyuime.ime.Candidate;
import com.local.qingyuime.ime.WubiEngine;
import java.io.FileInputStream;
import java.util.List;

public final class WubiCheck {
    public static void main(String[] args) throws Exception {
        WubiEngine e = new WubiEngine();
        e.load(new FileInputStream("app/src/main/assets/dict/wubi.tsv.gz"));
        assertContains(e, "a", "工");
        assertContains(e, "aa", "式");
        assertContains(e, "aaaa", "恭恭敬敬");
        if (!e.candidatesForCode("zzzzz", 10).isEmpty()) {
            throw new AssertionError("unknown code returned candidates");
        }
        System.out.println("WubiCheck OK");
    }

    private static void assertContains(WubiEngine e, String code, String text) {
        List<Candidate> list = e.candidatesForCode(code, 60);
        for (Candidate c : list) {
            if (text.equals(c.text)) return;
        }
        throw new AssertionError(code + " missing " + text + " in " + list);
    }
}
