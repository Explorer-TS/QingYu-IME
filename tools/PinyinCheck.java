import com.local.qingyuime.ime.Candidate;
import com.local.qingyuime.ime.EnglishDictionary;
import com.local.qingyuime.ime.LatinFallback;
import com.local.qingyuime.ime.LmRerankPolicy;
import com.local.qingyuime.ime.Page;
import com.local.qingyuime.ime.PinyinEngine;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
        e.loadExtra(new FileInputStream("app/src/main/assets/dict/extra-words.tsv.gz"));
        System.out.println((e.extraWordCount() > 900000 ? "OK  " : "FAIL")
                + " extra coverage words=" + e.extraWordCount());
        if (e.extraWordCount() <= 900000) failed++;
        english = new EnglishDictionary();
        english.load(new FileInputStream("app/src/main/assets/dict/english.tsv.gz"));
        String customPinyin = e.pinyinForText("墨海输入法");
        String customT9 = e.t9ForText("墨海输入法");
        if (!"mohaishurufa".equals(customPinyin) || !"664247487832".equals(customT9)) {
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
        expect(e, false, "nihaoshijie", "你好世界", "你好");
        expect(e, false, "wobuzhidao", "我不知道", "我");
        expect(e, false, "zhongguo", "中国", null);
        expect(e, false, "xianzai", "现在", null);
        expect(e, false, "hello", "hello", null);
        expect(e, false, "haode", "好的", null);
        // Expanded modern lexicon coverage and polyphonic overrides.
        expect(e, false, "chongdianbao", null, "充电宝");
        expect(e, false, "pengyouquan", null, "朋友圈");
        expect(e, false, "dianzan", null, "点赞");
        expect(e, false, "zhibojian", null, "直播间");
        expect(e, false, "neijuan", null, "内卷");
        expect(e, false, "tiaoxiu", null, "调休");
        expect(e, false, "huankuan", null, "还款");
        expect(e, false, "yueping", null, "乐评");
        expect(e, false, "chailv", null, "差旅");
        expect(e, false, "tanchuang", null, "弹窗");
        expect(e, false, "changtongwa", null, "长筒袜");
        // THUOCL high-frequency place/institution terms and classical phrases.
        expect(e, false, "gouwuzhongxin", null, "购物中心");
        expect(e, false, "guojijichang", null, "国际机场");
        expect(e, false, "pifashichang", null, "批发市场");
        expect(e, false, "shiyanxiaoxue", null, "实验小学");
        expect(e, false, "minyishiweitian", null, "民以食为天");
        expect(e, false, "meifengjiajiebeisiqin", null, "每逢佳节倍思亲");
        expect(e, false, "shangdu", null, "上都");
        expect(e, false, "duyun", null, "都匀");
        expect(e, false, "jian", null, "键");
        expect(e, false, "bengcu", "崩殂", null);
        expect(e, false, "zhongdaobengcu", "中道崩殂", null);
        expect(e, false, "xiandichuangyeweiban", "先帝创业未半", null);
        expect(e, false, "xiandichuangyeweibanerzhongdaobengcu",
                "先帝创业未半而中道崩殂", null);
        expect(e, false, "xilianyi", "洗脸仪", null);
        expect(e, false, "luoxiayuguwuqifei", "落霞与孤鹜齐飞", null);
        expect(e, false, "gengshangyicenglou", "更上一层楼", null);
        expect(e, false, "jinshuiloutaixiandeyue", "近水楼台先得月", null);
        expect(e, false, "yyds", "yyds", null);
        expect(e, false, "emo", "emo", null);
        expect(e, false, "made", "妈的", null);
        expect(e, false, "shabi", "傻逼", null);
        expect(e, false, "caonima", "操你妈", null);
        expect(e, false, "chiguaqunzhong", "吃瓜群众", null);
        expect(e, false, "sima", null, "死妈");
        expect(e, false, "yunshanfu", null, "云闪付");
        expect(e, false, "weilai", null, "蔚来");
        expect(e, false, "yibaodianzipingzheng", null, "医保电子凭证");
        expect(e, false, "jiaoshizigezheng", null, "教师资格证");
        expect(e, false, "emole", "emo了", null);
        expect(e, false, "shuanq", "栓Q", null);
        expect(e, false, "eryingzhangnitaniangdeyidalipaone",
                "二营长，你他娘的意大利炮呢", null);
        expect(e, false, "changjiangchangjiangwoshihuanghe",
                "长江长江，我是黄河", null);
        expect(e, false, "dnadongle", "DNA动了", null);
        expect(e, false, "linlangmanmu", "琳琅满目", null);
        List<Candidate> idiomAll = e.candidatesForPinyin("linlangmanmu", 100);
        boolean idiomJunk = false;
        for (Candidate c : idiomAll) {
            if ("林浪漫目".equals(c.text) || "林浪漫木".equals(c.text)
                    || "林浪漫墓".equals(c.text)) {
                idiomJunk = true;
            }
        }
        System.out.println((idiomJunk ? "FAIL" : "OK  ")
                + " no composed junk for linlangmanmu");
        if (idiomJunk) failed++;
        List<Candidate> mingtianAll = e.candidatesForPinyin("mingtian", 100);
        boolean mingtianJunk = false;
        for (Candidate c : mingtianAll) {
            if ("命题按".equals(c.text) || "命题安".equals(c.text)
                    || "名提案".equals(c.text)) {
                mingtianJunk = true;
            }
        }
        System.out.println((mingtianJunk ? "FAIL" : "OK  ")
                + " no composed junk for mingtian");
        if (mingtianJunk) failed++;
        List<Candidate> jianyiAll = e.candidatesForPinyin("jianyi", 100);
        boolean jianyiExtra = false;
        for (Candidate c : jianyiAll) {
            if ("冀安怡".equals(c.text)) jianyiExtra = true;
        }
        System.out.println((jianyiExtra ? "FAIL" : "OK  ")
                + " coverage-only junk hidden when a full dictionary word exists");
        if (jianyiExtra) failed++;
        List<Candidate> idiomCandidates = new ArrayList<>();
        idiomCandidates.add(new Candidate("琳琅满目", 12));
        idiomCandidates.add(new Candidate("林浪漫目", 12));
        idiomCandidates.add(new Candidate("林浪漫木", 12));
        Set<String> coreIdioms = new HashSet<>();
        coreIdioms.add("琳琅满目");
        List<Integer> idiomOrder = LmRerankPolicy.order(
                idiomCandidates, new double[]{-7.43, -6.60, -6.50}, coreIdioms);
        boolean protectedIdiomFirst = idiomOrder.size() == 3
                && idiomOrder.get(0) == 0 && idiomOrder.get(1) == 2
                && idiomOrder.get(2) == 1;
        System.out.println((protectedIdiomFirst ? "OK  " : "FAIL")
                + " LM rerank keeps core idiom 琳琅满目 ahead of 林浪漫目");
        if (!protectedIdiomFirst) failed++;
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
            if (x.consume == "nihaoshijie".length() && "你好世界".equals(x.text)) {
                fullGuess = true;
            }
        }
        System.out.println((fullGuess ? "OK  " : "FAIL") + " full-sentence guess for nihaoshijie");
        if (!fullGuess) failed++;
        // 简拼 (initials-only) inference.
        expect(e, false, "nh", "你好", null);
        expect(e, false, "wm", "我们", null);
        expect(e, false, "wsm", "为什么", null);
        expect(e, false, "zgr", "中国人", null);
        // The large coverage layer answers exact rare words but does not steal
        // ranking from the core dictionary or respond to a partial pinyin.
        expect(e, false, "aaitaren", "阿埃塔人", null);
        boolean partialExtra = false;
        for (Candidate x : e.candidatesForPinyin("aaitare", 100)) {
            if ("阿埃塔人".equals(x.text)) partialExtra = true;
        }
        System.out.println((partialExtra ? "FAIL" : "OK  ") + " extra layer requires exact pinyin");
        if (partialExtra) failed++;
        // Long pinyin infers a multi-word sentence, not just the first word.
        expect(e, false, "jinwantianqi", "今晚天气", null);
        expect(e, false, "woxiangqubeijing", "我想去北京", null);
        expect(e, false, "zheshishenme", "这是什么", null);
        // 4.6.0: modern dictionary coverage and long-phrase sentence guesses.
        expect(e, false, "mohai", "墨海", null);
        expect(e, false, "baocuo", "报错", null);
        expect(e, false, "houduan", "后端", null);
        expect(e, false, "womashangdao", "我马上到", null);
        expect(e, false, "nengkuaidianma", "能快点吗", null);
        expect(e, false, "woyihuiergeinidadianhua", "我一会儿给你打电话", null);
        expect(e, false, "niyaochifanma", null, "你要吃饭吗");
        expect(e, false, "shoujimeidianle", null, "手机没电了");
        expect(e, false, "woyaoemole", "我要emo了", null);
        List<Candidate> emo = e.candidatesForPinyin("emole", 5);
        boolean emoReadingOk = !emo.isEmpty() && "emo le".equals(emo.get(0).reading);
        System.out.println((emoReadingOk ? "OK  " : "FAIL")
                + " mixed-word reading is syllable-spaced: "
                + (emo.isEmpty() ? "<none>" : emo.get(0).reading));
        if (!emoReadingOk) failed++;
        List<Candidate> eChars = e.candidatesForPinyin("e", 10);
        List<Candidate> moChars = e.candidatesForPinyin("mo", 10);
        boolean rareCharDown = eChars.stream().noneMatch(x -> "鄂".equals(x.text))
                && moChars.stream().noneMatch(x -> "銆".equals(x.text));
        System.out.println((rareCharDown ? "OK  " : "FAIL")
                + " rare glyphs 鄂/銆 not in top sentence chars");
        if (!rareCharDown) failed++;
        boolean knowsWords = e.containsWord("墨海") && e.containsWord("报错")
                && !e.containsWord("瞎编词");
        System.out.println((knowsWords ? "OK  " : "FAIL") + " dictionary word membership");
        if (!knowsWords) failed++;
        boolean rawPolicy = LatinFallback.keepOnSpace(Page.CN_QWERTY, "nihao")
                && !LatinFallback.keepOnSpace(Page.CN_QWERTY, "ni3hao")
                && !LatinFallback.keepOnSpace(Page.EN_QWERTY, "hello")
                && LatinFallback.keepOnEnglishSwitch(false, Page.CN_QWERTY, "hello")
                && LatinFallback.keepOnEnglishSwitch(false, Page.WUBI, "abc")
                && !LatinFallback.keepOnEnglishSwitch(false, Page.T9, "123")
                && !LatinFallback.keepOnEnglishSwitch(true, Page.CN_QWERTY, "hello");
        System.out.println((rawPolicy ? "OK  " : "FAIL")
                + " Latin fallback keeps 26-key/letter pages as English");
        if (!rawPolicy) failed++;
        // Trailing partial syllable must not produce a full-sentence guess.
        boolean partialGuess = false;
        for (Candidate x : e.candidatesForPinyin("woxiangq", 100)) {
            if (x.consume == "woxiangq".length() && x.corrected) partialGuess = true;
        }
        System.out.println((partialGuess ? "FAIL" : "OK  ") + " no repaired guess for partial woxiangq");
        if (partialGuess) failed++;
        System.out.println(failed == 0 ? "ALL PASS" : ("FAILED " + failed));
        if (failed != 0) System.exit(1);
    }
}
