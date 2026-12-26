package com.local.qingyuime.ime;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OnnxValue;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Sentence-level Chinese error correction with MacBERT4CSC (Apache-2.0).
 * Neighbouring committed text can be supplied so the bidirectional encoder
 * sees both the preceding and following context; only characters belonging
 * to the current utterance are allowed to change.
 */
public final class MacBertCorrector implements AutoCloseable {
    private static final int MAX_SEQ = 512;
    private static final int MAX_CURRENT = 400;
    private static final String MODEL_ASSET = "csc/model_quantized.onnx";
    private static final String VOCAB_ASSET = "csc/vocab.txt";

    private final OrtEnvironment environment;
    private final OrtSession session;
    private final OrtSession.SessionOptions options;
    private final Map<String, Integer> tokenIds = new HashMap<>();
    private final String[] tokens;
    private final int clsId;
    private final int sepId;
    private final int unkId;
    private boolean closed;

    public MacBertCorrector(Context context) throws Exception {
        environment = OrtEnvironment.getEnvironment();
        options = new OrtSession.SessionOptions();
        OrtSession created = null;
        boolean ok = false;
        try {
            options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            options.setIntraOpNumThreads(2);
            options.setInterOpNumThreads(1);
            options.addCPU(true);
            File model = installModel(context);
            created = environment.createSession(model.getAbsolutePath(), options);
            String raw = new String(readAsset(context.getAssets(), VOCAB_ASSET),
                    StandardCharsets.UTF_8);
            String[] lines = raw.split("\n", -1);
            int n = lines.length;
            if (n > 0 && lines[n - 1].isEmpty()) n--;
            tokens = new String[n];
            for (int i = 0; i < n; i++) {
                String token = lines[i];
                if (token.endsWith("\r")) token = token.substring(0, token.length() - 1);
                tokens[i] = token;
                tokenIds.put(token, i);
            }
            clsId = id("[CLS]", 101);
            sepId = id("[SEP]", 102);
            unkId = id("[UNK]", 100);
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

    private int id(String token, int fallback) {
        Integer v = tokenIds.get(token);
        return v == null ? fallback : v;
    }

    public String correct(String text, String contextBefore, String contextAfter) throws Exception {
        if (closed || session == null || text == null || text.isEmpty()) return text;
        if (text.length() > MAX_CURRENT) return text;
        String before = contextBefore == null ? "" : contextBefore;
        String after = contextAfter == null ? "" : contextAfter;
        int available = MAX_SEQ - 2 - text.length();
        if (available < 0) return text;
        int beforeKeep = Math.min(before.length(), Math.min(96, Math.max(0, available / 2)));
        int afterKeep = Math.min(after.length(), Math.min(64, Math.max(0, available - beforeKeep)));
        String beforePart = before.substring(before.length() - beforeKeep);
        String afterPart = after.substring(0, afterKeep);

        int seqLen = 1 + beforePart.length() + text.length() + afterPart.length() + 1;
        long[][] ids = new long[1][seqLen];
        long[][] mask = new long[1][seqLen];
        long[][] types = new long[1][seqLen];
        int p = 0;
        ids[0][p++] = clsId;
        for (int i = 0; i < beforePart.length(); i++) ids[0][p++] = tokenFor(beforePart.charAt(i));
        int currentStart = p;
        for (int i = 0; i < text.length(); i++) ids[0][p++] = tokenFor(text.charAt(i));
        for (int i = 0; i < afterPart.length(); i++) ids[0][p++] = tokenFor(afterPart.charAt(i));
        ids[0][p] = sepId;
        for (int i = 0; i < seqLen; i++) {
            mask[0][i] = 1;
            types[0][i] = 0;
        }

        OnnxTensor idTensor = null;
        OnnxTensor maskTensor = null;
        OnnxTensor typeTensor = null;
        OrtSession.Result result = null;
        try {
            idTensor = OnnxTensor.createTensor(environment, ids);
            maskTensor = OnnxTensor.createTensor(environment, mask);
            typeTensor = OnnxTensor.createTensor(environment, types);
            Map<String, OnnxTensor> inputs = new HashMap<>();
            inputs.put("input_ids", idTensor);
            inputs.put("attention_mask", maskTensor);
            inputs.put("token_type_ids", typeTensor);
            result = session.run(inputs);
            OnnxValue output = result.get(0);
            if (output == null) return text;
            Object raw = output.getValue();
            if (!(raw instanceof float[][][])) return text;
            float[][][] logits = (float[][][]) raw;
            if (logits.length == 0 || logits[0] == null) return text;
            StringBuilder out = new StringBuilder(text);
            for (int i = 0; i < text.length(); i++) {
                char original = text.charAt(i);
                if (!isHan(original)) continue;
                int position = currentStart + i;
                float[] row = logits[0][position];
                if (row == null) continue;
                int best = 0;
                float bestValue = Float.NEGATIVE_INFINITY;
                for (int v = 0; v < row.length; v++) {
                    if (row[v] > bestValue) {
                        bestValue = row[v];
                        best = v;
                    }
                }
                if (best < 0 || best >= tokens.length) continue;
                String token = tokens[best];
                if (token == null || token.length() != 1) continue;
                char replacement = token.charAt(0);
                if (replacement != original && isHan(replacement)) {
                    out.setCharAt(i, replacement);
                }
            }
            return out.toString();
        } finally {
            if (result != null) {
                try { result.close(); } catch (Exception ignored) {}
            }
            if (idTensor != null) {
                try { idTensor.close(); } catch (Exception ignored) {}
            }
            if (maskTensor != null) {
                try { maskTensor.close(); } catch (Exception ignored) {}
            }
            if (typeTensor != null) {
                try { typeTensor.close(); } catch (Exception ignored) {}
            }
        }
    }

    private int tokenFor(char c) {
        String key = String.valueOf(c);
        if (c >= 'A' && c <= 'Z') key = key.toLowerCase();
        Integer id = tokenIds.get(key);
        return id == null ? unkId : id;
    }

    private static boolean isHan(char c) {
        return Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN;
    }

    private static File installModel(Context context) throws IOException {
        File dir = new File(context.getFilesDir(), "voice-correction");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("无法创建纠错模型目录");
        File target = new File(dir, "macbert4csc.int8.onnx");
        long expected = -1;
        AssetFileDescriptor fd = null;
        try {
            fd = context.getAssets().openFd(MODEL_ASSET);
            expected = fd.getLength();
        } catch (Throwable ignored) {
        } finally {
            if (fd != null) {
                try { fd.close(); } catch (IOException ignored) {}
            }
        }
        if (target.exists() && (expected < 0 || target.length() == expected)) return target;
        File part = new File(dir, "macbert4csc.int8.onnx.part");
        try (InputStream in = context.getAssets().open(MODEL_ASSET);
             FileOutputStream out = new FileOutputStream(part)) {
            byte[] buffer = new byte[1024 * 1024];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
        }
        if (!part.renameTo(target)) {
            try (FileInputStream in = new FileInputStream(part);
                 FileOutputStream out = new FileOutputStream(target)) {
                byte[] buffer = new byte[1024 * 1024];
                int n;
                while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            }
            if (!part.delete()) part.deleteOnExit();
        }
        return target;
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

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        try { session.close(); } catch (Exception ignored) {}
        try { options.close(); } catch (Exception ignored) {}
    }
}
