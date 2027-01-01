package com.local.qingyuime.ime;

import android.content.res.AssetManager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Set;

/** Android asset wrapper for the optional 8M keystroke reranker. */
public final class ImeLm8Reranker implements ImeReranker {
    private static final String MODEL = "ime-lm-8m.ort";
    private static final String META = "ime-lm-8m-model.json";
    private static final String VOCAB = "ime-lm-8m-vocab.json";

    private final ImeLm8Model model;

    public ImeLm8Reranker(AssetManager assets) throws Exception {
        model = new ImeLm8Model(readAsset(assets, MODEL), readAsset(assets, META),
                readAsset(assets, VOCAB));
    }

    @Override
    public List<Candidate> rerank(String context, List<Candidate> input,
                                  int compositionLength, Set<String> coreWords)
            throws Exception {
        return model.rerank(context, input, compositionLength, coreWords);
    }

    @Override
    public void close() {
        model.close();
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
