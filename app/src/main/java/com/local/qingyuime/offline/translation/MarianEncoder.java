package com.local.qingyuime.offline.translation;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OnnxValue;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Opus-MT / Marian encoder (encoder_model.onnx, CPU inference).
 */
final class MarianEncoder extends TensorBase {

    private final String modelPath;
    private final OrtSession session;
    private final OrtSession.SessionOptions options;
    private final List<String> inputNames;
    private boolean closed;

    MarianEncoder(OrtEnvironment env, String modelPath, int numThreads) throws Exception {
        super(env);
        this.modelPath = modelPath;
        OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
        OrtSession created = null;
        List<String> names = null;
        boolean ok = false;
        try {
            opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            opts.setIntraOpNumThreads(numThreads);
            opts.setInterOpNumThreads(1);
            opts.addCPU(true);
            created = env.createSession(modelPath, opts);
            names = new ArrayList<String>(created.getInputNames());
            ok = true;
        } finally {
            if (!ok) {
                if (created != null) {
                    try {
                        created.close();
                    } catch (Exception ignored) {
                        // Ignore cleanup failures.
                    }
                }
                try {
                    opts.close();
                } catch (Exception ignored) {
                    // Ignore cleanup failures.
                }
            }
        }
        this.session = created;
        this.options = opts;
        this.inputNames = names;
    }

    boolean hasInputs() {
        boolean hasIds = false;
        boolean hasMask = false;
        for (String name : inputNames) {
            if ("input_ids".equals(name)) {
                hasIds = true;
            } else if ("attention_mask".equals(name)) {
                hasMask = true;
            }
        }
        return hasIds && hasMask;
    }

    /**
     * Runs the encoder and takes ownership of the returned tensors. The caller must close
     * every value in the returned map. Only {@code last_hidden_state} is kept.
     */
    HashMap<String, OnnxTensor> predict(OnnxTensor inputIds, OnnxTensor attentionMask)
            throws OrtException {
        if (closed) {
            throw new IllegalStateException("Encoder session is closed");
        }
        HashMap<String, OnnxTensor> inputs = new HashMap<String, OnnxTensor>();
        for (String name : inputNames) {
            if ("input_ids".equals(name)) {
                inputs.put(name, inputIds);
            } else if ("attention_mask".equals(name)) {
                inputs.put(name, attentionMask);
            }
        }
        if (inputs.size() < 2) {
            throw new IllegalStateException(
                    "encoder_model.onnx 缺少 input_ids 或 attention_mask 输入: " + inputNames);
        }

        HashMap<String, OnnxTensor> outputs = new HashMap<String, OnnxTensor>();
        OrtSession.Result result = session.run(inputs);
        boolean found = false;
        for (Map.Entry<String, OnnxValue> entry : result) {
            OnnxValue value = entry.getValue();
            if ("last_hidden_state".equals(entry.getKey()) && value instanceof OnnxTensor) {
                outputs.put(entry.getKey(), (OnnxTensor) value);
                found = true;
            } else {
                try {
                    value.close();
                } catch (Exception ignored) {
                    // Ignore unused output cleanup failures.
                }
            }
        }
        if (!found) {
            closeMap(outputs);
            throw new IllegalStateException("encoder_model.onnx 没有 last_hidden_state 输出");
        }
        return outputs;
    }

    void close() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            session.close();
        } catch (Exception ignored) {
            // Ignore close failures.
        }
        try {
            options.close();
        } catch (Exception ignored) {
            // Ignore close failures.
        }
    }

    @Override
    public String toString() {
        return "MarianEncoder(" + modelPath + ")";
    }
}
