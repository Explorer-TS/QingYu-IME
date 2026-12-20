import com.local.qingyuime.ime.ZhVariantConverter;

import java.io.FileInputStream;
import java.util.zip.GZIPInputStream;

public final class ZhConvertCheck {
    private static int failed;

    public static void main(String[] args) throws Exception {
        ZhVariantConverter c;
        try (FileInputStream a = new FileInputStream("app/src/main/assets/zhconverter/STCharacters.txt.gz");
             FileInputStream b = new FileInputStream("app/src/main/assets/zhconverter/STPhrases.txt.gz");
             FileInputStream d = new FileInputStream("app/src/main/assets/zhconverter/TSCharacters.txt.gz");
             FileInputStream e = new FileInputStream("app/src/main/assets/zhconverter/TSPhrases.txt.gz");
             GZIPInputStream ga = new GZIPInputStream(a);
             GZIPInputStream gb = new GZIPInputStream(b);
             GZIPInputStream gd = new GZIPInputStream(d);
             GZIPInputStream ge = new GZIPInputStream(e)) {
            c = ZhVariantConverter.load(ga, gb, gd, ge);
        }
        expect(c, true, "简体中文", "簡體中文");
        expect(c, true, "软件", "軟件");
        expect(c, true, "鼠标", "鼠標");
        expect(c, true, "发展", "發展");
        expect(c, true, "一目了然", "一目瞭然");
        expect(c, false, "繁體中文", "繁体中文");
        expect(c, false, "鼠標", "鼠标");
        expect(c, false, "後面", "后面");
        System.out.println(c.looksTraditional("繁體中文") && !c.looksTraditional("简体中文")
                ? "OK  detection" : "FAIL detection");
        if (!(c.looksTraditional("繁體中文") && !c.looksTraditional("简体中文"))) failed++;
        System.out.println(failed == 0 ? "ZH CONVERT ALL PASS" : "ZH CONVERT FAIL: " + failed);
        if (failed != 0) System.exit(1);
    }

    private static void expect(ZhVariantConverter c, boolean toTrad, String in, String want) {
        String got = toTrad ? c.toTraditional(in) : c.toSimplified(in);
        boolean ok = want.equals(got);
        System.out.println((ok ? "OK  " : "FAIL") + " " + (toTrad ? "S2T " : "T2S ")
                + in + " -> " + got + (ok ? "" : " (want " + want + ")"));
        if (!ok) failed++;
    }
}
