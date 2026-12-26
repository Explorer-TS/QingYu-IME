package com.local.qingyuime.offline.translation;

import android.content.res.AssetManager;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OnnxValue;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.LongBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * fastText lid.176 language identification (int8 ONNX export, 176 languages).
 * The model's string hashing stays in Java; the ONNX graph computes the
 * averaged feature embedding and the hierarchical-softmax node probabilities.
 */
public final class FastTextLanguageDetector implements AutoCloseable {
    private static final String MODEL = "lid/lid176.int8.onnx";
    private static final String VOCAB = "lid/vocab.txt";
    private static final String LABELS = "lid/labels.json";
    private static final String TREE = "lid/hs_tree.json";
    private static final int NWORDS = 40010;
    private static final int MINN = 2;
    private static final int MAXN = 4;
    private static final int BUCKET = 2_000_000;
    private static final String EOS = "</s>";
    private static final String BOW = "<";
    private static final String EOW = ">";

    private final OrtEnvironment environment;
    private final OrtSession session;
    private final OrtSession.SessionOptions options;
    private final Map<String, Integer> wordToId = new HashMap<>();
    private final String[] labels;
    private final int[][] paths;
    private final boolean[][] pathCodes;
    private final Map<String, Integer> labelIndex = new HashMap<>();
    private final Map<Integer, List<Long>> knownSubwords = new HashMap<>();
    private final String[] words;
    private boolean closed;

    public FastTextLanguageDetector(AssetManager assets) throws Exception {
        environment = OrtEnvironment.getEnvironment();
        options = new OrtSession.SessionOptions();
        OrtSession created = null;
        boolean ok = false;
        try {
            options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            options.setIntraOpNumThreads(1);
            options.setInterOpNumThreads(1);
            options.addCPU(true);
            created = environment.createSession(readAsset(assets, MODEL), options);

            String[] vocabLines = new String(readAsset(assets, VOCAB),
                    StandardCharsets.UTF_8).split("\n", -1);
            int n = vocabLines.length;
            if (n > 0 && vocabLines[n - 1].isEmpty()) n--;
            words = new String[n];
            for (int i = 0; i < n; i++) {
                String w = vocabLines[i];
                if (w.endsWith("\r")) w = w.substring(0, w.length() - 1);
                words[i] = w;
                wordToId.put(w, i);
            }

            JSONArray labelArray = new JSONArray(new String(readAsset(assets, LABELS),
                    StandardCharsets.UTF_8));
            labels = new String[labelArray.length()];
            for (int i = 0; i < labels.length; i++) {
                labels[i] = labelArray.optString(i, "");
                labelIndex.put(labels[i], i);
            }
            JSONObject tree = new JSONObject(new String(readAsset(assets, TREE),
                    StandardCharsets.UTF_8));
            JSONArray p = tree.getJSONArray("paths");
            JSONArray c = tree.getJSONArray("codes");
            paths = new int[p.length()][];
            pathCodes = new boolean[c.length()][];
            for (int i = 0; i < p.length(); i++) {
                JSONArray one = p.getJSONArray(i);
                paths[i] = new int[one.length()];
                for (int j = 0; j < one.length(); j++) paths[i][j] = one.getInt(j);
            }
            for (int i = 0; i < c.length(); i++) {
                JSONArray one = c.getJSONArray(i);
                pathCodes[i] = new boolean[one.length()];
                for (int j = 0; j < one.length(); j++) pathCodes[i][j] = one.getBoolean(j);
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

    /** Returns en/fr/de/es for Latin text, or null when the model cannot tell. */
    public String detectLatin(String text) throws Exception {
        if (closed || session == null || text == null) return null;
        String sample = text;
        if (sample.length() > 2048) sample = sample.substring(0, 2048);
        List<Long> features = features(sample);
        if (features.isEmpty()) return null;
        long[] ids = new long[features.size()];
        for (int i = 0; i < ids.length; i++) ids[i] = features.get(i);

        LongBuffer buffer = ByteBuffer.allocateDirect(ids.length * Long.BYTES)
                .order(ByteOrder.nativeOrder()).asLongBuffer();
        buffer.put(ids);
        buffer.rewind();
        OnnxTensor input = null;
        OrtSession.Result result = null;
        try {
            input = OnnxTensor.createTensor(environment, buffer,
                    new long[]{ids.length});
            result = session.run(Collections.singletonMap("input_ids", input));
            OnnxValue output = result.get(0);
            if (output == null) return null;
            Object raw = output.getValue();
            float[] nodeProbs;
            if (raw instanceof float[]) {
                nodeProbs = (float[]) raw;
            } else if (raw instanceof float[][] && ((float[][]) raw).length > 0) {
                nodeProbs = ((float[][]) raw)[0];
            } else {
                return null;
            }
            double[] logF = new double[nodeProbs.length];
            double[] log1mf = new double[nodeProbs.length];
            for (int i = 0; i < nodeProbs.length; i++) {
                double p = nodeProbs[i];
                if (p < 1e-12) p = 1e-12;
                if (p > 1.0) p = 1.0;
                double q = 1.0 - p;
                if (q < 1e-12) q = 1e-12;
                if (q > 1.0) q = 1.0;
                logF[i] = Math.log(p);
                log1mf[i] = Math.log(q);
            }
            String best = null;
            double bestProb = -1;
            String[] supported = {"en", "fr", "de", "es"};
            String[] labelNames = {"__label__en", "__label__fr", "__label__de", "__label__es"};
            for (int k = 0; k < supported.length; k++) {
                Integer index = labelIndex.get(labelNames[k]);
                if (index == null || index >= paths.length) continue;
                double sum = 0;
                int[] path = paths[index];
                boolean[] code = pathCodes[index];
                for (int j = 0; j < path.length && j < code.length; j++) {
                    int node = path[j];
                    if (node < 0 || node >= logF.length) {
                        sum = Double.NEGATIVE_INFINITY;
                        break;
                    }
                    sum += code[j] ? logF[node] : log1mf[node];
                }
                double prob = Math.exp(sum);
                if (prob > bestProb) {
                    bestProb = prob;
                    best = supported[k];
                }
            }
            return best;
        } finally {
            if (result != null) {
                try { result.close(); } catch (Exception ignored) {}
            }
            if (input != null) {
                try { input.close(); } catch (Exception ignored) {}
            }
        }
    }

    private List<Long> features(String text) {
        List<Long> out = new ArrayList<>();
        String normalized = text.replace('\t', ' ').replace('\n', ' ')
                .replace('\r', ' ').replace('\u000b', ' ').replace('\f', ' ');
        String[] pieces = normalized.split(" ", -1);
        for (String token : pieces) {
            if (token.isEmpty()) continue;
            addToken(out, token);
        }
        addToken(out, EOS);
        return out;
    }

    private void addToken(List<Long> line, String token) {
        Integer wid = wordToId.get(token);
        if (wid == null) {
            if (!EOS.equals(token)) {
                addSubwords(line, BOW + token + EOW);
            }
            return;
        }
        if (MAXN <= 0) {
            line.add((long) wid);
            return;
        }
        if (EOS.equals(token)) {
            line.add((long) wid);
            return;
        }
        List<Long> cached = knownSubwords.get(wid);
        if (cached == null) {
            cached = new ArrayList<>();
            cached.add((long) wid);
            addSubwords(cached, BOW + words[wid] + EOW);
            knownSubwords.put(wid, cached);
        }
        line.addAll(cached);
    }

    private void addSubwords(List<Long> line, String word) {
        int[] chars = word.codePoints().toArray();
        int n = chars.length;
        for (int i = 0; i < n; i++) {
            StringBuilder b = new StringBuilder();
            for (int j = i; j < Math.min(n, i + MAXN); j++) {
                b.appendCodePoint(chars[j]);
                if (j - i + 1 >= MINN) {
                    line.add((long) NWORDS + fnv1a(b.toString()) % BUCKET);
                }
            }
        }
    }

    private static long fnv1a(String s) {
        int h = 0x811C9DC5;
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        for (byte b : bytes) {
            int v = b;
            h = (h ^ v) * 16777619;
        }
        return h & 0xffffffffL;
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
