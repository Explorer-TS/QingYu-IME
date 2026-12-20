package com.local.qingyuime.offline.translation;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Unigram (SentencePiece) tokenizer for Helsinki-NLP Opus-MT Hugging Face tokenizer.json.
 *
 * <p>Port of the desktop prototype's UnigramTokenizer. Only the pieces Opus-MT needs are
 * implemented: whitespace pre-tokenization with the SentencePiece {@code ▁} marker,
 * Viterbi segmentation over the Unigram vocabulary, an EOS token appended to the input
 * ids, and decoding back to text. No {@code java.nio.file} APIs are used.</p>
 */
final class UnigramTokenizer {

    private static final String SPACE_MARKER = "\u2581"; // ▁

    private final Map<String, Integer> tokenToId = new HashMap<String, Integer>();
    private final Map<String, Float> tokenToScore = new HashMap<String, Float>();
    private final Map<Long, String> idToToken = new HashMap<Long, String>();
    private int unkId = 0;
    private int eosId = -1;
    private int padId = -1;
    private int maxTokenLen = 1;

    UnigramTokenizer(File tokenizerJsonFile) throws IOException, JSONException {
        JSONObject cfg = JsonIO.readObject(tokenizerJsonFile);

        JSONObject model = cfg.getJSONObject("model");
        JSONArray vocab = model.getJSONArray("vocab");
        for (int i = 0; i < vocab.length(); i++) {
            JSONArray entry = vocab.getJSONArray(i);
            String token = entry.getString(0);
            float score = (float) entry.getDouble(1);
            tokenToId.put(token, Integer.valueOf(i));
            tokenToScore.put(token, Float.valueOf(score));
            idToToken.put(Long.valueOf(i), token);
            int length = token.codePointCount(0, token.length());
            if (length > maxTokenLen) {
                maxTokenLen = length;
            }
        }

        Integer unkFromVocab = tokenToId.get("<unk>");
        unkId = model.optInt("unk_id", unkFromVocab == null ? 0 : unkFromVocab.intValue());

        JSONArray addedTokens = cfg.optJSONArray("added_tokens");
        if (addedTokens != null) {
            for (int i = 0; i < addedTokens.length(); i++) {
                JSONObject token = addedTokens.getJSONObject(i);
                String content = token.optString("content", "");
                int id = token.optInt("id", -1);
                if (id < 0) {
                    continue;
                }
                if ("</s>".equals(content)) {
                    eosId = id;
                } else if ("<pad>".equals(content)) {
                    padId = id;
                } else if ("<unk>".equals(content)) {
                    // The model's unk_id is authoritative; this is only a fallback.
                    if (!model.has("unk_id")) {
                        unkId = id;
                    }
                }
            }
        }

        // Fallbacks for exports that keep the special tokens only in the vocabulary.
        if (eosId < 0) {
            Integer id = tokenToId.get("</s>");
            if (id != null) {
                eosId = id.intValue();
            }
        }
        if (padId < 0) {
            Integer id = tokenToId.get("<pad>");
            if (id != null) {
                padId = id.intValue();
            }
        }
    }

    int getUnkId() {
        return unkId;
    }

    int getEosId() {
        return eosId;
    }

    int getPadId() {
        return padId;
    }

    /**
     * Encodes text to token ids, including the trailing EOS token.
     */
    long[] encode(String text) {
        List<String> words = new ArrayList<String>();
        String trimmed = text == null ? "" : text.trim();
        if (!trimmed.isEmpty()) {
            String[] pieces = trimmed.split("\\s+");
            for (String piece : pieces) {
                if (!piece.isEmpty()) {
                    words.add(SPACE_MARKER + piece);
                }
            }
        }
        StringBuilder joined = new StringBuilder();
        for (String word : words) {
            joined.append(word);
        }
        String sentence = joined.toString();
        int[] codePoints = sentence.codePoints().toArray();
        int n = codePoints.length;

        double[] bestScore = new double[n + 1];
        int[] previous = new int[n + 1];
        Arrays.fill(bestScore, Double.NEGATIVE_INFINITY);
        Arrays.fill(previous, -1);
        bestScore[0] = 0.0;

        for (int i = 0; i < n; i++) {
            if (bestScore[i] == Double.NEGATIVE_INFINITY) {
                continue;
            }
            StringBuilder token = new StringBuilder();
            int maxLength = Math.min(maxTokenLen, n - i);
            for (int length = 1; length <= maxLength; length++) {
                token.appendCodePoint(codePoints[i + length - 1]);
                Float score = tokenToScore.get(token.toString());
                if (score != null) {
                    double candidate = bestScore[i] + score.floatValue();
                    if (candidate > bestScore[i + length]) {
                        bestScore[i + length] = candidate;
                        previous[i + length] = i;
                    }
                }
            }
        }

        List<Long> reversed = new ArrayList<Long>();
        int position = n;
        while (position > 0) {
            int start = previous[position];
            if (start >= 0) {
                String token = new String(codePoints, start, position - start);
                Integer id = tokenToId.get(token);
                reversed.add(Long.valueOf(id == null ? unkId : id.intValue()));
                position = start;
            } else {
                reversed.add(Long.valueOf(unkId));
                position--;
            }
        }
        Collections.reverse(reversed);
        if (eosId >= 0) {
            reversed.add(Long.valueOf(eosId));
        }
        long[] ids = new long[reversed.size()];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = reversed.get(i).longValue();
        }
        return ids;
    }

    /**
     * Decodes token ids back to text. {@code skipSpecialTokens} removes EOS/PAD/UNK.
     */
    String decode(long[] ids, boolean skipSpecialTokens) {
        StringBuilder text = new StringBuilder();
        if (ids != null) {
            for (long id : ids) {
                String token = idToToken.get(Long.valueOf(id));
                if (token == null) {
                    continue;
                }
                if (skipSpecialTokens && isSpecial(token)) {
                    continue;
                }
                text.append(token);
            }
        }
        return text.toString().replace(SPACE_MARKER, " ").trim();
    }

    String decode(List<Long> ids, boolean skipSpecialTokens) {
        if (ids == null) {
            return "";
        }
        long[] array = new long[ids.size()];
        for (int i = 0; i < array.length; i++) {
            array[i] = ids.get(i).longValue();
        }
        return decode(array, skipSpecialTokens);
    }

    private static boolean isSpecial(String token) {
        return "</s>".equals(token) || "<pad>".equals(token) || "<unk>".equals(token)
                || "<s>".equals(token);
    }
}
