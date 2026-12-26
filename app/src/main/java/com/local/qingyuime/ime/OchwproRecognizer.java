package com.local.qingyuime.ime;

import android.content.res.AssetManager;

import ai.onnxruntime.OnnxJavaType;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OnnxValue;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stroke-trajectory handwriting recognizer using the ochwpro ONNX model.
 * The model was trained for 7356 characters and consumes the last 8 points
 * of each stroke, normalized into a 200 x 5 sequence.
 */
public final class OchwproRecognizer implements AutoCloseable {
    private static final int FIXED_LEN = 200;
    private static final int FEATURES = 5;
    private static final int MAX_POINTS_PER_STROKE = 8;

    private final OrtEnvironment environment;
    private final OrtSession session;
    private final OrtSession.SessionOptions options;
    private final String[] indexToChar;
    private boolean closed;

    public OchwproRecognizer(AssetManager assets, String modelName, String charsetName)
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
            indexToChar = loadChars(assets, charsetName);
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

    public Result[] predict(float[] points, int[] counts, int topK) throws Exception {
        if (closed || session == null || points == null || counts == null || topK <= 0) {
            return new Result[0];
        }
        Prepared prepared = prepare(points, counts);
        if (prepared == null) return new Result[0];

        ByteBuffer inputBuffer = ByteBuffer.allocateDirect(FIXED_LEN * FEATURES * 4)
                .order(ByteOrder.nativeOrder());
        for (float v : prepared.input) inputBuffer.putFloat(v);
        inputBuffer.rewind();
        ByteBuffer maskBuffer = ByteBuffer.allocateDirect(FIXED_LEN)
                .order(ByteOrder.nativeOrder());
        for (boolean v : prepared.mask) maskBuffer.put((byte) (v ? 1 : 0));
        maskBuffer.rewind();

        OnnxTensor inputTensor = null;
        OnnxTensor maskTensor = null;
        OrtSession.Result result = null;
        try {
            inputTensor = OnnxTensor.createTensor(environment, inputBuffer,
                    new long[]{1, FIXED_LEN, FEATURES}, OnnxJavaType.FLOAT);
            maskTensor = OnnxTensor.createTensor(environment, maskBuffer,
                    new long[]{1, FIXED_LEN}, OnnxJavaType.BOOL);
            Map<String, OnnxTensor> inputs = new HashMap<>();
            inputs.put("input", inputTensor);
            inputs.put("mask", maskTensor);
            result = session.run(inputs);
            OnnxValue output = result.get(0);
            if (output == null) return new Result[0];
            Object raw = output.getValue();
            if (!(raw instanceof float[][])) return new Result[0];
            float[][] batch = (float[][]) raw;
            if (batch.length == 0 || batch[0] == null) return new Result[0];
            float[] logits = batch[0];
            return topResults(logits, topK);
        } finally {
            if (result != null) {
                try { result.close(); } catch (Exception ignored) {}
            }
            if (inputTensor != null) {
                try { inputTensor.close(); } catch (Exception ignored) {}
            }
            if (maskTensor != null) {
                try { maskTensor.close(); } catch (Exception ignored) {}
            }
        }
    }

    private Result[] topResults(float[] logits, int topK) {
        if (logits == null || logits.length == 0) return new Result[0];
        float max = Float.NEGATIVE_INFINITY;
        for (float v : logits) if (v > max) max = v;
        double sum = 0;
        for (float v : logits) sum += Math.exp(v - max);
        if (!(sum > 0) || Double.isInfinite(sum)) return new Result[0];
        int n = Math.min(logits.length, indexToChar.length);
        int k = Math.min(topK, n);
        int[] chosen = new int[k];
        boolean[] used = new boolean[n];
        float[] chosenProb = new float[k];
        for (int i = 0; i < k; i++) {
            int best = -1;
            float bestProb = -1f;
            for (int j = 0; j < n; j++) {
                if (used[j]) continue;
                float p = (float) (Math.exp(logits[j] - max) / sum);
                if (p > bestProb) {
                    bestProb = p;
                    best = j;
                }
            }
            if (best < 0) break;
            used[best] = true;
            chosen[i] = best;
            chosenProb[i] = bestProb;
        }
        List<Result> out = new ArrayList<>();
        for (int i = 0; i < k; i++) {
            int idx = chosen[i];
            if (idx < 0 || idx >= indexToChar.length) continue;
            String text = indexToChar[idx];
            if (text == null || text.isEmpty()) continue;
            out.add(new Result(text, chosenProb[i]));
        }
        return out.toArray(new Result[0]);
    }

    private static Prepared prepare(float[] points, int[] counts) {
        if (points.length < 2 || counts.length == 0) return null;
        List<float[]> all = new ArrayList<>();
        List<Boolean> penDown = new ArrayList<>();
        int pointOffset = 0;
        for (int count : counts) {
            if (count <= 0) continue;
            if (pointOffset + count * 2 > points.length) return null;
            int keep = Math.min(count, MAX_POINTS_PER_STROKE);
            for (int j = 0; j < keep; j++) {
                int source = count <= MAX_POINTS_PER_STROKE ? j
                        : Math.round(j * (count - 1f) / (keep - 1f));
                int base = (pointOffset + source) * 2;
                all.add(new float[]{points[base], points[base + 1]});
                penDown.add(j != keep - 1);
            }
            pointOffset += count;
        }
        if (all.isEmpty()) return null;
        float minX = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (float[] p : all) {
            if (p[0] < minX) minX = p[0];
            if (p[0] > maxX) maxX = p[0];
            if (p[1] < minY) minY = p[1];
            if (p[1] > maxY) maxY = p[1];
        }
        float rangeX = Math.max(maxX - minX, 1f);
        float rangeY = Math.max(maxY - minY, 1f);
        int used = Math.min(all.size(), FIXED_LEN);
        float[] input = new float[FIXED_LEN * FEATURES];
        boolean[] mask = new boolean[FIXED_LEN];
        for (int i = 0; i < used; i++) {
            float[] p = all.get(i);
            float prevX = i == 0 ? p[0] : all.get(i - 1)[0];
            float prevY = i == 0 ? p[1] : all.get(i - 1)[1];
            int base = i * FEATURES;
            input[base] = (p[0] - minX) / rangeX;
            input[base + 1] = (p[1] - minY) / rangeY;
            input[base + 2] = (p[0] - prevX) / rangeX;
            input[base + 3] = (p[1] - prevY) / rangeY;
            input[base + 4] = penDown.get(i) ? 1f : 0f;
            mask[i] = true;
        }
        return new Prepared(input, mask);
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

    private static String[] loadChars(AssetManager assets, String name) throws Exception {
        byte[] bytes = readAsset(assets, name);
        JSONObject root = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
        JSONArray array = root.getJSONArray("chars");
        String[] chars = new String[array.length()];
        for (int i = 0; i < chars.length; i++) chars[i] = array.optString(i, "");
        return chars;
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        try { session.close(); } catch (Exception ignored) {}
        try { options.close(); } catch (Exception ignored) {}
    }

    private static final class Prepared {
        final float[] input;
        final boolean[] mask;

        Prepared(float[] input, boolean[] mask) {
            this.input = input;
            this.mask = mask;
        }
    }

    public static final class Result {
        public final String text;
        public final float probability;

        Result(String text, float probability) {
            this.text = text;
            this.probability = probability;
        }
    }
}
