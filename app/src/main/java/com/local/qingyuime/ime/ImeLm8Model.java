package com.local.qingyuime.ime;

import ai.onnxruntime.OnnxJavaType;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OnnxValue;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.LongBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure Java runner for the optional 8M keystroke reranker
 * (chinese-ime-lm pinyin-ime-keystroke-reranker-8M, 6x256, Apache-2.0).
 *
 * <p>The released graph is an ORT-format "lm_step" map. For safety this runner
 * encodes the context from an empty cache and then scores the candidate
 * prefixes for the current call; it does not keep cross-keystroke cache state.
 * That keeps every call independent and avoids stale cache after composition,
 * backspace, or model switches.
 */
public final class ImeLm8Model implements AutoCloseable {
    private static final int MAX_CANDIDATES = 16;
    private static final int MAX_CANDIDATE_CHARS = 63;

    private final OrtEnvironment environment;
    private final OrtSession session;
    private final OrtSession.SessionOptions options;
    private final Map<Integer, Integer> charToId = new HashMap<>();
    private final int layers;
    private final int heads;
    private final int headDim;
    private final int width;
    private final int contextChars;
    private final int bos;
    private final int unk;
    private boolean closed;

    public ImeLm8Model(byte[] model, byte[] metaJson, byte[] vocabJson)
            throws Exception {
        JSONObject meta = new JSONObject(new String(metaJson, StandardCharsets.UTF_8));
        layers = meta.optInt("layers", 6);
        heads = meta.optInt("heads", 4);
        headDim = meta.optInt("head_dim", 64);
        width = meta.optInt("width", 256);
        contextChars = Math.max(1, meta.optInt("context_chars", 64));
        bos = meta.optInt("bos", 2);
        unk = meta.optInt("unk", 1);
        JSONObject vocab = new JSONObject(new String(vocabJson, StandardCharsets.UTF_8));
        JSONArray tokens = vocab.optJSONArray("tokens");
        if (tokens != null) {
            for (int i = 0; i < tokens.length(); i++) {
                String token = tokens.optString(i, "");
                if (token.codePointCount(0, token.length()) == 1) {
                    charToId.put(token.codePointAt(0), i);
                }
            }
        }
        environment = OrtEnvironment.getEnvironment();
        options = new OrtSession.SessionOptions();
        OrtSession created = null;
        boolean ok = false;
        try {
            options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            options.setIntraOpNumThreads(2);
            options.setInterOpNumThreads(1);
            options.addCPU(true);
            created = environment.createSession(model, options);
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
            if (!containsHan(c.text)) continue;
            if (c.text.codePointCount(0, c.text.length()) > MAX_CANDIDATE_CHARS) continue;
            positions.add(i);
            selected.add(c);
        }
        if (selected.size() < 2) return input;

        String ctx = context == null ? "" : context;
        int[] contextPoints = ctx.codePoints().toArray();
        int textChars = Math.min(contextPoints.length, contextChars);
        long[] contextIds = new long[textChars + 1];
        contextIds[0] = bos;
        for (int i = 0; i < textChars; i++) {
            contextIds[1 + i] = idFor(contextPoints[contextPoints.length - textChars + i]);
        }
        int nContext = contextIds.length;

        int batch = selected.size();
        int maxLen = 0;
        int[][] bodies = new int[batch][];
        for (int b = 0; b < batch; b++) {
            int[] cps = selected.get(b).text.codePoints().toArray();
            bodies[b] = new int[cps.length];
            for (int j = 0; j < cps.length; j++) bodies[b][j] = idFor(cps[j]);
            maxLen = Math.max(maxLen, cps.length);
        }

        // Build the per-call candidate prefix tree (the last character of each
        // candidate is predicted from its prefix node, exactly like the model's
        // reference step_inputs).
        Map<String, Integer> prefixIndex = new HashMap<>();
        List<int[]> fresh = new ArrayList<>();
        for (int[] body : bodies) {
            for (int t = 1; t < body.length; t++) {
                int[] prefix = Arrays.copyOf(body, t);
                String key = Arrays.toString(prefix);
                if (!prefixIndex.containsKey(key)) {
                    prefixIndex.put(key, fresh.size());
                    fresh.add(prefix);
                }
            }
        }
        int nFresh = fresh.size();

        OrtSession.Result contextResult = null;
        OrtSession.Result candidateResult = null;
        List<OnnxTensor> contextInputs = new ArrayList<>();
        List<OnnxTensor> candidateInputs = new ArrayList<>();
        try {
            Map<String, OnnxTensor> contextFeed = new HashMap<>();
            contextFeed.put("cache_k", emptyCache(contextInputs, layers, heads, 0, headDim));
            contextFeed.put("cache_v", emptyCache(contextInputs, layers, heads, 0, headDim));
            contextFeed.put("cache_h", emptyCache2(contextInputs, 0, width));
            contextFeed.put("cache_z", emptyFlatCache(contextInputs));
            contextFeed.put("nodes", longTensor(contextInputs, contextIds, nContext));
            long[] contextPositions = new long[nContext];
            for (int i = 0; i < nContext; i++) contextPositions[i] = i;
            contextFeed.put("positions", longTensor(contextInputs, contextPositions, nContext));
            boolean[] diagonal = new boolean[nContext * nContext];
            for (int i = 0; i < nContext; i++) {
                for (int j = 0; j <= i; j++) diagonal[i * nContext + j] = true;
            }
            contextFeed.put("visible", boolTensor(contextInputs, diagonal, nContext, nContext));
            contextFeed.put("candidates", matrixTensor(contextInputs,
                    new long[][]{{contextIds[0]}}));
            contextFeed.put("steps", matrixTensor(contextInputs, new long[][]{{0}}));
            contextFeed.put("lengths", longTensor(contextInputs, new long[]{1}, 1));
            contextResult = session.run(contextFeed);

            OnnxValue nextK = contextResult.get("next_k").orElse(null);
            OnnxValue nextV = contextResult.get("next_v").orElse(null);
            OnnxValue nextH = contextResult.get("next_h").orElse(null);
            OnnxValue nextZ = contextResult.get("next_z").orElse(null);
            if (!(nextK instanceof OnnxTensor) || !(nextV instanceof OnnxTensor)
                    || !(nextH instanceof OnnxTensor) || !(nextZ instanceof OnnxTensor)) {
                return input;
            }

            long[] nodes = new long[nFresh];
            long[] nodePositions = new long[nFresh];
            boolean[] visible = new boolean[nFresh * (nContext + nFresh)];
            for (int i = 0; i < nFresh; i++) {
                int[] p = fresh.get(i);
                nodes[i] = p[p.length - 1];
                nodePositions[i] = nContext + p.length - 1;
                int row = i * (nContext + nFresh);
                for (int j = 0; j < nContext; j++) visible[row + j] = true;
                for (int j = 0; j < nFresh; j++) {
                    int[] q = fresh.get(j);
                    visible[row + nContext + j] = isPrefix(q, p);
                }
            }
            long[][] candidates = new long[batch][maxLen];
            long[][] steps = new long[batch][maxLen];
            long[] lengths = new long[batch];
            for (int b = 0; b < batch; b++) {
                int[] body = bodies[b];
                lengths[b] = body.length;
                for (int t = 0; t < maxLen; t++) {
                    if (t < body.length) {
                        candidates[b][t] = body[t];
                        if (t == 0) {
                            steps[b][t] = nContext - 1;
                        } else {
                            Integer prefixAt = prefixIndex.get(
                                    Arrays.toString(Arrays.copyOf(body, t)));
                            steps[b][t] = prefixAt == null ? 0 : nContext + prefixAt;
                        }
                    }
                }
            }

            Map<String, OnnxTensor> candidateFeed = new HashMap<>();
            candidateFeed.put("cache_k", (OnnxTensor) nextK);
            candidateFeed.put("cache_v", (OnnxTensor) nextV);
            candidateFeed.put("cache_h", (OnnxTensor) nextH);
            candidateFeed.put("cache_z", (OnnxTensor) nextZ);
            candidateFeed.put("nodes", longTensor(candidateInputs, nodes, nFresh));
            candidateFeed.put("positions", longTensor(candidateInputs, nodePositions, nFresh));
            candidateFeed.put("visible", boolTensor(candidateInputs, visible,
                    nFresh, nContext + nFresh));
            candidateFeed.put("candidates", matrixTensor(candidateInputs, candidates));
            candidateFeed.put("steps", matrixTensor(candidateInputs, steps));
            candidateFeed.put("lengths", longTensor(candidateInputs, lengths, batch));
            candidateResult = session.run(candidateFeed);

            OnnxValue scoreValue = candidateResult.get("scores").orElse(null);
            if (!(scoreValue instanceof OnnxTensor)) return input;
            Object raw = ((OnnxTensor) scoreValue).getValue();
            if (!(raw instanceof float[]) || ((float[]) raw).length < batch) return input;
            float[] rawScores = (float[]) raw;
            double[] scores = new double[batch];
            for (int b = 0; b < batch; b++) scores[b] = rawScores[b];
            List<Integer> order = LmRerankPolicy.order(selected, scores, coreWords);
            List<Candidate> out = new ArrayList<>(input);
            for (int i = 0; i < positions.size(); i++) {
                out.set(positions.get(i), selected.get(order.get(i)));
            }
            return out;
        } finally {
            closeResult(candidateResult);
            closeResult(contextResult);
            closeAll(candidateInputs);
            closeAll(contextInputs);
        }
    }

    private int idFor(int codePoint) {
        Integer id = charToId.get(codePoint);
        return id == null ? unk : id;
    }

    private OnnxTensor emptyCache(List<OnnxTensor> owned, int l, int h, int m, int d)
            throws Exception {
        OnnxTensor t = OnnxTensor.createTensor(environment,
                FloatBuffer.wrap(new float[0]), new long[]{l, h, m, d});
        owned.add(t);
        return t;
    }

    private OnnxTensor emptyCache2(List<OnnxTensor> owned, int m, int w)
            throws Exception {
        OnnxTensor t = OnnxTensor.createTensor(environment,
                FloatBuffer.wrap(new float[0]), new long[]{m, w});
        owned.add(t);
        return t;
    }

    private OnnxTensor emptyFlatCache(List<OnnxTensor> owned) throws Exception {
        OnnxTensor t = OnnxTensor.createTensor(environment,
                FloatBuffer.wrap(new float[0]), new long[]{0});
        owned.add(t);
        return t;
    }

    private OnnxTensor longTensor(List<OnnxTensor> owned, long[] values, int length)
            throws Exception {
        OnnxTensor t = OnnxTensor.createTensor(environment,
                LongBuffer.wrap(values), new long[]{length});
        owned.add(t);
        return t;
    }

    private OnnxTensor matrixTensor(List<OnnxTensor> owned, long[][] values)
            throws Exception {
        OnnxTensor t = OnnxTensor.createTensor(environment, values);
        owned.add(t);
        return t;
    }

    private OnnxTensor boolTensor(List<OnnxTensor> owned, boolean[] values,
                                  int rows, int cols) throws Exception {
        byte[] bytes = new byte[values.length];
        for (int i = 0; i < values.length; i++) bytes[i] = (byte) (values[i] ? 1 : 0);
        OnnxTensor t = OnnxTensor.createTensor(environment,
                ByteBuffer.wrap(bytes), new long[]{rows, cols}, OnnxJavaType.BOOL);
        owned.add(t);
        return t;
    }

    private static boolean isPrefix(int[] prefix, int[] whole) {
        if (prefix.length > whole.length) return false;
        for (int i = 0; i < prefix.length; i++) {
            if (prefix[i] != whole[i]) return false;
        }
        return true;
    }

    private static void closeAll(List<OnnxTensor> tensors) {
        for (OnnxTensor tensor : tensors) {
            try { tensor.close(); } catch (Exception ignored) {}
        }
        tensors.clear();
    }

    private static void closeResult(OrtSession.Result result) {
        if (result != null) {
            try { result.close(); } catch (Exception ignored) {}
        }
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
}
