package com.local.qingyuime.ime;

import android.content.res.AssetManager;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OnnxValue;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

import org.json.JSONArray;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Optional 4M Chinese sentence reranker (chinese-ime-lm, Apache-2.0 weights).
 * It only reorders candidates that consume the whole current composition and
 * scores them after the committed text. This is the experimental, non-gated
 * path used for side-by-side testing.
 */
public final class ImeLmReranker implements ImeReranker {
    private static final int CONTEXT = 64;
    private static final int MAX_CANDIDATES = 16;
    private static final int BOS = 2;
    private static final int UNK = 1;

    private final OrtEnvironment environment;
    private final OrtSession session;
    private final OrtSession.SessionOptions options;
    private final Map<Integer, Integer> charToId = new HashMap<>();
    private boolean closed;

    public ImeLmReranker(AssetManager assets, String modelName, String vocabName)
            throws Exception {
        environment = OrtEnvironment.getEnvironment();
        options = new OrtSession.SessionOptions();
        OrtSession created = null;
        boolean ok = false;
        try {
            options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            options.setIntraOpNumThreads(2);
            options.setInterOpNumThreads(1);
            options.addCPU(true);
            byte[] model = readAsset(assets, modelName);
            created = environment.createSession(model, options);
            JSONArray vocab = new JSONArray(new String(readAsset(assets, vocabName),
                    StandardCharsets.UTF_8));
            for (int i = 0; i < vocab.length(); i++) {
                String token = vocab.optString(i, "");
                if (token.codePointCount(0, token.length()) == 1) {
                    charToId.put(token.codePointAt(0), i);
                }
            }
            ok = true;
        } finally {
            if (!ok) {
                if (created != null) {
                    try { created.close(); } catch (Exception ignored) {}
                }
                try { options.close(); } catch (Exception ignored) {}
            }
        }
        session = created;
    }

    public List<Candidate> rerank(String context, List<Candidate> input,
                                  int compositionLength, Set<String> coreWords)
            throws Exception {
        if (closed || session == null || input == null || input.size() < 2) return input;
        List<Integer> positions = new ArrayList<>();
        List<Candidate> selected = new ArrayList<>();
        for (int i = 0; i < input.size() && selected.size() < MAX_CANDIDATES; i++) {
            Candidate c = input.get(i);
            if (c == null || c.text == null || c.text.isEmpty()) continue;
            if (c.consume != compositionLength) continue;
            // The raw pinyin fallback (and English words) must be left alone:
            // the Chinese token LM would score the letter string highly and
            // could promote it above real Chinese candidates.
            if (!containsHan(c.text)) continue;
            if (c.text.codePointCount(0, c.text.length()) > CONTEXT - 1) continue;
            positions.add(i);
            selected.add(c);
        }
        if (selected.size() < 2) return input;

        int maxLen = 0;
        for (Candidate c : selected) {
            maxLen = Math.max(maxLen, c.text.codePointCount(0, c.text.length()));
        }
        if (context == null) context = "";
        int[] contextPoints = context.codePoints().toArray();
        int contextLen = Math.min(contextPoints.length, CONTEXT - 1 - maxLen);
        if (contextLen < 0) return input;
        int seqLen = 1 + contextLen + maxLen;
        int batch = selected.size();
        long[][] ids = new long[batch][seqLen];
        long[][] targetPositions = new long[batch][maxLen];
        int[] targetLengths = new int[batch];
        int[][] targetIds = new int[batch][maxLen];
        for (int b = 0; b < batch; b++) {
            Candidate c = selected.get(b);
            int[] chars = c.text.codePoints().toArray();
            targetLengths[b] = chars.length;
            ids[b][0] = BOS;
            for (int j = 0; j < contextLen; j++) {
                ids[b][1 + j] = idFor(contextPoints[contextPoints.length - contextLen + j]);
            }
            for (int j = 0; j < chars.length; j++) {
                ids[b][1 + contextLen + j] = idFor(chars[j]);
                targetPositions[b][j] = contextLen + j;
                targetIds[b][j] = idFor(chars[j]);
            }
        }

        OnnxTensor inputTensor = null;
        OnnxTensor targetTensor = null;
        OrtSession.Result result = null;
        try {
            inputTensor = OnnxTensor.createTensor(environment, ids);
            targetTensor = OnnxTensor.createTensor(environment, targetPositions);
            Map<String, OnnxTensor> inputs = new HashMap<>();
            inputs.put("input_ids", inputTensor);
            inputs.put("target_positions", targetTensor);
            result = session.run(inputs);
            OnnxValue output = result.get(0);
            if (output == null) return input;
            Object raw = output.getValue();
            if (!(raw instanceof float[][][])) return input;
            float[][][] logits = (float[][][]) raw;
            double[] scores = new double[batch];
            for (int b = 0; b < batch; b++) {
                double total = 0;
                int n = targetLengths[b];
                for (int j = 0; j < n; j++) {
                    float[] row = logits[b][j];
                    float max = Float.NEGATIVE_INFINITY;
                    for (float v : row) if (v > max) max = v;
                    double sum = 0;
                    for (float v : row) sum += Math.exp(v - max);
                    if (!(sum > 0) || !Double.isFinite(sum)) return input;
                    total += row[targetIds[b][j]] - (max + Math.log(sum));
                }
                scores[b] = total / Math.max(1, n);
            }
            List<Integer> order = LmRerankPolicy.order(selected, scores, coreWords);
            List<Candidate> out = new ArrayList<>(input);
            for (int i = 0; i < positions.size(); i++) {
                out.set(positions.get(i), selected.get(order.get(i)));
            }
            return out;
        } finally {
            if (result != null) {
                try { result.close(); } catch (Exception ignored) {}
            }
            if (inputTensor != null) {
                try { inputTensor.close(); } catch (Exception ignored) {}
            }
            if (targetTensor != null) {
                try { targetTensor.close(); } catch (Exception ignored) {}
            }
        }
    }

    private int idFor(int codePoint) {
        Integer id = charToId.get(codePoint);
        return id == null ? UNK : id;
    }

    private static boolean containsHan(String text) {
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            Character.UnicodeBlock block = Character.UnicodeBlock.of(cp);
            if (block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
                    || block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        try { session.close(); } catch (Exception ignored) {}
        try { options.close(); } catch (Exception ignored) {}
    }

    private static byte[] readAsset(AssetManager assets, String name) throws IOException {
        try (InputStream in = assets.open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            return out.toByteArray();
        }
    }
}
