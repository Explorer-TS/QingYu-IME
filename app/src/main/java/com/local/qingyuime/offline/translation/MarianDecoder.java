package com.local.qingyuime.offline.translation;

import ai.onnxruntime.OnnxJavaType;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OnnxValue;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Opus-MT / Marian merged decoder (decoder_model_merged.onnx, CPU inference).
 *
 * <p>The merged graph runs two branches selected by {@code use_cache_branch}. The first
 * step passes an empty past cache; later steps pass the previous presents. The cached
 * branch expects only the <b>last</b> token in {@code input_ids}, not the whole
 * sequence, and returns dummy encoder-side presents that must be ignored (the encoder
 * cross-attention presents computed on the first step stay valid).</p>
 */
final class MarianDecoder extends TensorBase {

    private final String modelPath;
    private final OrtSession session;
    private final OrtSession.SessionOptions options;
    private final List<String> inputNames;
    private final List<String> pastInputNames;
    private boolean closed;

    MarianDecoder(OrtEnvironment env, String modelPath, int numThreads) throws Exception {
        super(env);
        this.modelPath = modelPath;
        OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
        OrtSession created = null;
        List<String> names = null;
        List<String> pastNames = null;
        boolean ok = false;
        try {
            opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            opts.setIntraOpNumThreads(numThreads);
            opts.setInterOpNumThreads(1);
            opts.addCPU(true);
            created = env.createSession(modelPath, opts);
            names = new ArrayList<String>(created.getInputNames());
            pastNames = new ArrayList<String>();
            for (String name : names) {
                if (name.startsWith("past_key_values.")) {
                    pastNames.add(name);
                }
            }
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
        this.pastInputNames = pastNames;
    }

    /** True when the required merged-decoder inputs are present. */
    boolean hasMergedInputs() {
        boolean hasIds = false;
        boolean hasEncStates = false;
        boolean hasBranch = false;
        for (String name : inputNames) {
            if ("input_ids".equals(name)) {
                hasIds = true;
            } else if ("encoder_hidden_states".equals(name)) {
                hasEncStates = true;
            } else if ("use_cache_branch".equals(name)) {
                hasBranch = true;
            }
        }
        return hasIds && hasEncStates && hasBranch && !pastInputNames.isEmpty();
    }

    List<String> getPastInputNames() {
        return pastInputNames;
    }

    /**
     * Creates zero-length past tensors for every past input. The cross-attention
     * (encoder.*) pasts use the decoder head count and head size, as Marian's
     * cross-attention projects keys/values with the decoder's attention heads.
     */
    HashMap<String, OnnxTensor> createEmptyPast(int numHeads, int headDim) throws OrtException {
        HashMap<String, OnnxTensor> past = new HashMap<String, OnnxTensor>();
        boolean ok = false;
        try {
            long[] shape = new long[]{1L, (long) numHeads, 0L, (long) headDim};
            for (String name : pastInputNames) {
                past.put(name, zeroTensor(shape, OnnxJavaType.FLOAT));
            }
            ok = true;
        } finally {
            if (!ok) {
                closeMap(past);
            }
        }
        return past;
    }

    /**
     * Runs one decoder step. {@code past} must contain every {@code past_key_values.*}
     * input. Only {@code input_ids} of shape [1, 1] is expected: the start token on the
     * first step, the last generated token afterwards.
     *
     * <p>Takes ownership of the returned tensors; the caller must close every value in
     * the returned map. The small {@code use_cache_branch} input tensor is owned and
     * closed by this method.</p>
     */
    HashMap<String, OnnxTensor> predict(OnnxTensor inputIds,
                                       OnnxTensor encoderAttentionMask,
                                       OnnxTensor encoderHiddenStates,
                                       boolean useCacheBranch,
                                       Map<String, OnnxTensor> past) throws OrtException {
        if (closed) {
            throw new IllegalStateException("Decoder session is closed");
        }
        HashMap<String, OnnxTensor> inputs = new HashMap<String, OnnxTensor>();
        OnnxTensor branchTensor = null;
        try {
            for (String name : inputNames) {
                if ("input_ids".equals(name)) {
                    inputs.put(name, inputIds);
                } else if ("encoder_attention_mask".equals(name)) {
                    inputs.put(name, encoderAttentionMask);
                } else if ("encoder_hidden_states".equals(name)) {
                    inputs.put(name, encoderHiddenStates);
                } else if ("use_cache_branch".equals(name)) {
                    if (branchTensor == null) {
                        ByteBuffer buffer = ByteBuffer.allocateDirect(1)
                                .order(ByteOrder.nativeOrder());
                        buffer.put((byte) (useCacheBranch ? 1 : 0));
                        buffer.rewind();
                        branchTensor = OnnxTensor.createTensor(
                                ortEnv, buffer, new long[]{1L}, OnnxJavaType.BOOL);
                    }
                    inputs.put(name, branchTensor);
                } else {
                    OnnxTensor pastTensor = past == null ? null : past.get(name);
                    if (pastTensor != null) {
                        inputs.put(name, pastTensor);
                    }
                    // A missing past input is reported by ONNX Runtime itself.
                }
            }

            HashMap<String, OnnxTensor> outputs = new HashMap<String, OnnxTensor>();
            OrtSession.Result result = session.run(inputs);
            for (Map.Entry<String, OnnxValue> entry : result) {
                OnnxValue value = entry.getValue();
                if (value instanceof OnnxTensor) {
                    outputs.put(entry.getKey(), (OnnxTensor) value);
                } else {
                    try {
                        value.close();
                    } catch (Exception ignored) {
                        // Ignore non-tensor cleanup failures.
                    }
                }
            }
            return outputs;
        } finally {
            closeTensor(branchTensor);
        }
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
        return "MarianDecoder(" + modelPath + ")";
    }
}
