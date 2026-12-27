import com.local.qingyuime.ime.Candidate;
import com.local.qingyuime.ime.CangjieEngine;
import com.local.qingyuime.ime.StrokeEngine;

import java.io.FileInputStream;
import java.util.List;

public final class ShapeInputCheck {
    public static void main(String[] args) throws Exception {
        CangjieEngine cj = new CangjieEngine();
        cj.load(new FileInputStream("app/src/main/assets/dict/cangjie.tsv.gz"));
        assertContains(cj.candidatesForCode("a", 60), "日");
        assertContains(cj.candidatesForCode("ab", 60), "明");
        assertContains(cj.candidatesForCode("vnd", 60), "好");
        assertContains(cj.candidatesForCode("wirm", 60), "國");
        if (!cj.candidatesForCode("z", 10).isEmpty()) {
            throw new AssertionError("cangjie z must be rejected");
        }

        StrokeEngine st = new StrokeEngine();
        st.load(new FileInputStream("app/src/main/assets/dict/stroke.tsv.gz"));
        assertContains(st.candidatesForInput("1", 100), "一");
        assertContains(st.candidatesForInput("11", 100), "二");
        assertContains(st.candidatesForInput("111", 100), "三");
        assertContains(st.candidatesForInput("34", 100), "人");
        assertContains(st.candidatesForInput("2512", 100), "中");
        assertContains(st.candidatesForInput("一一", 100), "二");
        if (!"12".equals(StrokeEngine.toDigits("一丨"))) {
            throw new AssertionError("stroke symbols did not normalize");
        }
        if (StrokeEngine.strokeForDigit(3) != '丿') {
            throw new AssertionError("stroke digit 3 should be 撇");
        }
        if (!StrokeEngine.toDigits("6x").isEmpty()) {
            throw new AssertionError("invalid stroke input should be empty");
        }
        System.out.println("ShapeInputCheck OK");
    }

    private static void assertContains(List<Candidate> list, String text) {
        for (Candidate c : list) {
            if (text.equals(c.text)) return;
        }
        throw new AssertionError("missing " + text + " in " + list);
    }
}
