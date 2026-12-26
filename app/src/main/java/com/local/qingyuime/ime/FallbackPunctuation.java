package com.local.qingyuime.ime;

import android.content.Context;

import com.k2fsa.sherpa.onnx.OfflinePunctuation;
import com.k2fsa.sherpa.onnx.OfflinePunctuationConfig;
import com.k2fsa.sherpa.onnx.OfflinePunctuationModelConfig;
import com.local.qingyuime.model.ModelCatalog;
import com.local.qingyuime.model.ModelStore;

import java.io.File;

/**
 * CT-Transformer fallback via sherpa-onnx. It is only loaded when FireRedPunc
 * cannot run on the device; it does not depend on the Java ONNX Runtime JNI.
 */
public final class FallbackPunctuation implements AutoCloseable {
    private final OfflinePunctuation punctuation;
    private boolean closed;

    public FallbackPunctuation(Context context) {
        File modelFile = new File(
                ModelStore.modelDir(context, ModelCatalog.voiceBase()),
                "punc/model.int8.onnx");
        if (!modelFile.isFile()) {
            throw new IllegalStateException("ct-punc 模型未下载");
        }
        OfflinePunctuationModelConfig model = new OfflinePunctuationModelConfig();
        model.setCtTransformer(modelFile.getAbsolutePath());
        model.setNumThreads(2);
        OfflinePunctuationConfig config = new OfflinePunctuationConfig(model);
        punctuation = new OfflinePunctuation(null, config);
    }

    public String punctuate(String text) {
        if (closed || text == null || text.isEmpty()) return text;
        try {
            String restored = punctuation.addPunctuation(text);
            return restored == null || restored.isEmpty() ? text : restored;
        } catch (Throwable ignored) {
            return text;
        }
    }

    public String boundaryPunctuation(String before, String text) {
        if (closed || before == null || before.isEmpty() || text == null || text.isEmpty()) return "";
        String input = before + text;
        String output;
        try {
            output = punctuation.addPunctuation(input);
        } catch (Throwable ignored) {
            return "";
        }
        if (output == null || output.equals(input)) return "";
        int inputIndex = 0;
        int outputIndex = 0;
        while (inputIndex < input.length() && outputIndex < output.length()) {
            char original = input.charAt(inputIndex);
            char candidate = output.charAt(outputIndex);
            if (original == candidate) {
                inputIndex++;
                outputIndex++;
                continue;
            }
            if (isPunctuation(candidate)) {
                if (inputIndex == before.length()) return String.valueOf(candidate);
                outputIndex++;
                continue;
            }
            return "";
        }
        return "";
    }

    private static boolean isPunctuation(char c) {
        switch (c) {
            case '，':
            case '。':
            case '？':
            case '！':
            case '、':
            case '；':
            case '：':
            case ',':
            case '.':
            case '?':
            case '!':
            case ';':
            case ':':
                return true;
            default:
                return false;
        }
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        try { punctuation.release(); } catch (Throwable ignored) {}
    }
}
