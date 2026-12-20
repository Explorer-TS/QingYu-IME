import com.local.qingyuime.ime.NextCharRanker;
import com.local.qingyuime.ime.PinyinEngine;

import java.io.FileInputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class NextCharCheck {
    public static void main(String[] args) throws Exception {
        PinyinEngine engine = new PinyinEngine();
        engine.load(new FileInputStream("app/src/main/assets/dict/chars.tsv.gz"),
                new FileInputStream("app/src/main/assets/dict/words.tsv.gz"));
        List<PinyinEngine.NextChar> ni = engine.nextCharsFor("你", 20);
        List<PinyinEngine.NextChar> dian = engine.nextCharsFor("电", 20);
        List<PinyinEngine.NextChar> none = engine.nextCharsFor("A", 20);
        System.out.println("你 -> " + names(ni));
        System.out.println("电 -> " + names(dian));
        boolean ok = !ni.isEmpty() && contains(ni, "好")
                && !dian.isEmpty() && contains(dian, "视")
                && none.isEmpty();
        Map<String, Integer> personal = new HashMap<>();
        personal.put("家", 1);
        List<String> once = NextCharRanker.rank(personal, ni, 10);
        personal.put("家", 20);
        List<String> many = NextCharRanker.rank(personal, ni, 10);
        System.out.println("你 + 家(1) -> " + once);
        System.out.println("你 + 家(20) -> " + many);
        ok = ok && once.contains("家") && "家".equals(many.get(0));
        List<String[]> pairs = NextCharRanker.transitions("我", "你好。世界");
        List<String[]> single = NextCharRanker.transitions("", "你");
        System.out.println("pairs -> " + describe(pairs));
        ok = ok && pairs.size() == 3 && "我".equals(pairs.get(0)[0])
                && "你".equals(pairs.get(0)[1])
                && "你".equals(pairs.get(1)[0]) && "好".equals(pairs.get(1)[1])
                && "世".equals(pairs.get(2)[0]) && "界".equals(pairs.get(2)[1])
                && single.isEmpty();
        System.out.println(ok ? "NEXT CHAR ALL PASS" : "NEXT CHAR FAIL");
        if (!ok) System.exit(1);
    }

    private static boolean contains(List<PinyinEngine.NextChar> list, String text) {
        for (PinyinEngine.NextChar item : list) {
            if (text.equals(item.text) && item.weight > 0) return true;
        }
        return false;
    }

    private static String describe(List<String[]> pairs) {
        StringBuilder b = new StringBuilder();
        for (String[] pair : pairs) {
            if (b.length() > 0) b.append(' ');
            b.append(pair[0]).append('>').append(pair[1]);
        }
        return b.toString();
    }

    private static String names(List<PinyinEngine.NextChar> list) {
        StringBuilder b = new StringBuilder();
        for (PinyinEngine.NextChar item : list) {
            if (b.length() > 0) b.append(' ');
            b.append(item.text).append('(').append(item.weight).append(')');
        }
        return b.toString();
    }
}
