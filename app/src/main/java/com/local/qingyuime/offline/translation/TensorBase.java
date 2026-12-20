package com.local.qingyuime.offline.translation;

import ai.onnxruntime.OnnxJavaType;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;

/**
 * Tensor helpers shared by the encoder, decoder and engine.
 *
 * <p>Only the operations the Marian ONNX graphs need are kept: creating int64 input
 * tensors and zero-length float past tensors, selecting the best logits, computing
 * log-sum-exp and closing native tensors safely.</p>
 */
class TensorBase {

    protected final OrtEnvironment ortEnv;

    TensorBase(OrtEnvironment ortEnv) {
        this.ortEnv = ortEnv;
    }

    /** Creates an int64 tensor with the given flat values and shape. */
    OnnxTensor longTensor(long[] values, long[] shape) throws OrtException {
        int count = values == null ? 0 : values.length;
        ByteBuffer buffer = ByteBuffer.allocateDirect(count * 8).order(ByteOrder.nativeOrder());
        if (values != null) {
            for (int i = 0; i < values.length; i++) {
                buffer.putLong(values[i]);
            }
        }
        buffer.rewind();
        return OnnxTensor.createTensor(ortEnv, buffer, shape, OnnxJavaType.INT64);
    }

    /** Creates a zero-filled tensor with the given shape and type. */
    OnnxTensor zeroTensor(long[] shape, OnnxJavaType type) throws OrtException {
        long elements = 1L;
        for (int i = 0; i < shape.length; i++) {
            long dim = shape[i];
            if (dim < 0) {
                throw new IllegalArgumentException("Negative tensor dimension: " + dim);
            }
            elements *= dim;
        }
        long bytes = elements * type.size;
        if (bytes > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Tensor is too large: " + bytes + " bytes");
        }
        ByteBuffer buffer = ByteBuffer.allocateDirect((int) bytes).order(ByteOrder.nativeOrder());
        return OnnxTensor.createTensor(ortEnv, buffer, shape, type);
    }

    /**
     * Returns the indices of the {@code k} largest values, in descending order.
     */
    static int[] topK(float[] values, int k) {
        int n = values.length;
        if (k <= 0 || n == 0) {
            return new int[0];
        }
        k = Math.min(k, n);
        int[] indices = new int[n];
        for (int i = 0; i < n; i++) {
            indices[i] = i;
        }
        for (int i = 0; i < k; i++) {
            int best = i;
            for (int j = i + 1; j < n; j++) {
                if (values[indices[j]] > values[indices[best]]) {
                    best = j;
                }
            }
            int swap = indices[i];
            indices[i] = indices[best];
            indices[best] = swap;
        }
        int[] result = new int[k];
        System.arraycopy(indices, 0, result, 0, k);
        return result;
    }

    /**
     * log(sum(exp(values))). Finite for logits that contain negative infinity;
     * returns negative infinity when every value is negative infinity.
     */
    static float logSumExp(float[] values) {
        float max = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < values.length; i++) {
            float value = values[i];
            if (value > max) {
                max = value;
            }
        }
        if (max == Float.NEGATIVE_INFINITY || max == Float.POSITIVE_INFINITY) {
            return max;
        }
        double sum = 0.0;
        for (int i = 0; i < values.length; i++) {
            float value = values[i];
            if (value != Float.NEGATIVE_INFINITY) {
                sum += Math.exp(value - max);
            }
        }
        return max + (float) Math.log(sum);
    }

    static void closeTensor(OnnxTensor tensor) {
        if (tensor != null && !tensor.isClosed()) {
            try {
                tensor.close();
            } catch (Exception ignored) {
                // Closing is best effort.
            }
        }
    }

    static void closeMap(Map<String, OnnxTensor> tensors) {
        if (tensors == null || tensors.isEmpty()) {
            return;
        }
        for (OnnxTensor tensor : tensors.values()) {
            closeTensor(tensor);
        }
    }
}
