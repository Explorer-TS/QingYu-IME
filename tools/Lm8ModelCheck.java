import com.local.qingyuime.ime.Candidate;
import com.local.qingyuime.ime.ImeLm8Model;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Optional host check for the 8M ORT reranker. Needs onnxruntime + json jars. */
public class Lm8ModelCheck {
    static int failed = 0;
    static void check(boolean ok, String msg) {
        System.out.println((ok ? "OK  " : "FAIL") + " " + msg);
        if (!ok) failed++;
    }
    public static void main(String[] args) throws Exception {
        String dir = args.length > 0 ? args[0] : "app/src/main/assets";
        try (ImeLm8Model model = new ImeLm8Model(
                Files.readAllBytes(Paths.get(dir, "ime-lm-8m.ort")),
                Files.readAllBytes(Paths.get(dir, "ime-lm-8m-model.json")),
                Files.readAllBytes(Paths.get(dir, "ime-lm-8m-vocab.json")))) {
            List<Candidate> idiom = new ArrayList<>();
            String[] words = {"琳琅满目", "林浪漫墓", "林浪漫木", "林浪漫目",
                    "临浪漫墓", "临浪漫木", "林浪漫母", "林浪漫亩"};
            for (String w : words) idiom.add(new Candidate(w, 12));
            Set<String> core = new HashSet<>();
            core.add("琳琅满目");
            List<Candidate> out = model.rerank("", idiom, 12, core);
            check(out.get(0).text.equals("琳琅满目"), "8M rerank picks 琳琅满目");
            check(out.size() == idiom.size(), "8M rerank preserves candidate count");

            List<Candidate> singles = new ArrayList<>();
            for (String s : new String[]{"见", "间", "剑", "建"}) {
                singles.add(new Candidate(s, 4));
            }
            List<Candidate> singleOut = model.rerank("", singles, 4, new HashSet<String>());
            check(singleOut.size() == singles.size(), "8M handles N=0 (single-character candidates)");
            boolean all = true;
            for (Candidate c : singles) {
                boolean found = false;
                for (Candidate x : singleOut) if (x.text.equals(c.text)) found = true;
                if (!found) all = false;
            }
            check(all, "8M single-character rerank preserves all candidates");
        }
        System.out.println(failed == 0 ? "ALL PASS" : ("FAILED " + failed));
        if (failed != 0) System.exit(1);
    }
}
