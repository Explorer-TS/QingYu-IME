package com.local.qingyuime.ime;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Final ordering policy for the optional 4M sentence reranker.
 *
 * <p>A small character-level LM can prefer common-character lookalikes such as
 * 林浪漫目 over an exact (but low-frequency) dictionary idiom like 琳琅满目.
 * Main-dictionary complete-word candidates therefore stay ahead of speculative
 * multi-word segmentations; the LM only reorders within each group.
 */
public final class LmRerankPolicy {
    private LmRerankPolicy() {
    }

    /**
     * @param candidates the candidates being reranked (same order as scores)
     * @param scores LM score per candidate
     * @param coreWords exact main-dictionary words eligible for protection
     * @return indices into {@code candidates}, core words first, then by score
     */
    public static List<Integer> order(List<Candidate> candidates, double[] scores,
                                      Set<String> coreWords) {
        List<Integer> order = new ArrayList<>();
        if (candidates == null) return order;
        for (int i = 0; i < candidates.size(); i++) order.add(i);
        order.sort((a, b) -> {
            Candidate ca = candidates.get(a);
            Candidate cb = candidates.get(b);
            boolean aCore = ca != null && !ca.corrected && coreWords != null
                    && coreWords.contains(ca.text);
            boolean bCore = cb != null && !cb.corrected && coreWords != null
                    && coreWords.contains(cb.text);
            if (aCore != bCore) return aCore ? -1 : 1;
            double sa = scores != null && a < scores.length ? scores[a] : 0.0;
            double sb = scores != null && b < scores.length ? scores[b] : 0.0;
            int byScore = Double.compare(sb, sa);
            if (byScore != 0) return byScore;
            return Integer.compare(a, b);
        });
        return order;
    }
}
