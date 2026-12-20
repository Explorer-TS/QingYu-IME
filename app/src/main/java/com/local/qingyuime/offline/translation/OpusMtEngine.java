package com.local.qingyuime.offline.translation;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Offline Opus-MT (Marian) translation engine for Android / plain Java 8.
 *
 * <p>Loads one language-pair model directory containing:</p>
 * <ul>
 *   <li>{@code tokenizer.json}</li>
 *   <li>{@code config.json}</li>
 *   <li>{@code generation_config.json} (optional overlay)</li>
 *   <li>{@code encoder_model.onnx} (also accepts {@code encoder_model_int8.onnx})</li>
 *   <li>{@code decoder_model_merged.onnx} (also accepts
 *       {@code decoder_model_merged_int8.onnx})</li>
 * </ul>
 *
 * <p>The engine runs CPU inference through the ONNX Runtime Java API. It uses one
 * encoder pass and a beam-search decoder loop with the decoder's KV cache. Instances
 * are thread-safe: {@link #translate(String)} and {@link #close()} are synchronized.
 * Model loading is relatively expensive, so callers should cache one engine per
 * direction and reuse it.</p>
 *
 * <p>Unlike the desktop prototype, the cached decoder branch is fed only the last
 * token (shape [1, 1]) on each step, which is what the merged ONNX decoder expects.
 * The prototype fed the entire decoder prefix again on every step.</p>
 */
public final class OpusMtEngine implements AutoCloseable {

    /** Default number of beams; 2 keeps quality reasonable on a phone. */
    public static final int DEFAULT_NUM_BEAMS = 2;

    /** Default maximum number of new tokens generated per segment. */
    public static final int DEFAULT_MAX_NEW_TOKENS = 256;

    /** Default number of CPU threads used by ONNX Runtime. */
    public static final int DEFAULT_THREADS = 2;

    private static final int MAX_ENCODER_TOKENS = 512;
    private static final int MAX_NEW_TOKENS_LIMIT = 511;
    private static final int MAX_BEAMS = 16;
    private static final HashSet<String> ABBREVIATIONS = new HashSet<String>(
            Arrays.asList("mr", "mrs", "ms", "dr", "prof", "sr", "jr", "st", "vs",
                    "etc", "e.g", "i.e", "inc", "ltd", "co", "no", "fig", "vol",
                    "a.m", "p.m", "u.s", "u.k"));

    private static final Comparator<Beam> BEAM_ORDER = new Comparator<Beam>() {
        @Override
        public int compare(Beam a, Beam b) {
            return Float.compare(b.score, a.score);
        }
    };

    private final UnigramTokenizer tokenizer;
    private final MarianEncoder encoder;
    private final MarianDecoder decoder;
    private final OrtEnvironment ortEnv;
    private final TensorBase tensors;
    private final long eosId;
    private final long padId;
    private final long decoderStartId;
    private final int decoderHeads;
    private final int headDim;

    private int numBeams = DEFAULT_NUM_BEAMS;
    private int maxNewTokens = DEFAULT_MAX_NEW_TOKENS;
    private boolean closed;

    /**
     * Creates an engine for the model directory using {@link #DEFAULT_THREADS}.
     *
     * @param modelDir directory with the tokenizer, config and ONNX model files
     * @throws Exception if files are missing or ONNX Runtime fails to load the models
     */
    public OpusMtEngine(String modelDir) throws Exception {
        this(modelDir, DEFAULT_THREADS);
    }

    /**
     * Creates an engine with an explicit ONNX Runtime intra-op thread count.
     */
    public OpusMtEngine(String modelDir, int numThreads) throws Exception {
        if (modelDir == null || modelDir.trim().isEmpty()) {
            throw new IllegalArgumentException("modelDir 不能为空");
        }
        File dir = new File(modelDir);
        if (!dir.isDirectory()) {
            throw new FileNotFoundException("模型目录不存在: " + dir.getAbsolutePath());
        }

        File tokenizerFile = requiredFile(dir, "tokenizer.json");
        File configFile = requiredFile(dir, "config.json");
        File generationFile = firstExisting(dir, "generation_config.json");
        File encoderFile = requiredFile(dir,
                "encoder_model.onnx", "encoder_model_int8.onnx", "encoder_model_quantized.onnx");
        File decoderFile = requiredFile(dir,
                "decoder_model_merged.onnx",
                "decoder_model_merged_int8.onnx",
                "decoder_model_merged_quantized.onnx");

        int threads = numThreads <= 0 ? DEFAULT_THREADS : numThreads;

        UnigramTokenizer tok = new UnigramTokenizer(tokenizerFile);
        ModelConfig cfg = new ModelConfig(configFile);
        if (generationFile != null) {
            cfg.loadOptional(generationFile);
        }

        long eos = tok.getEosId() >= 0 ? tok.getEosId() : cfg.getInt("eos_token_id", -1);
        if (eos < 0) {
            throw new IOException("无法确定 eos token id（tokenizer.json / config.json）");
        }
        long pad = tok.getPadId() >= 0 ? tok.getPadId() : cfg.getInt("pad_token_id", -1);
        long start = cfg.getInt("decoder_start_token_id",
                pad >= 0 ? (int) pad : (int) eos);
        int heads = cfg.getInt("decoder_attention_heads", 8);
        int dModel = cfg.getInt("d_model", 512);
        if (heads <= 0 || dModel <= 0 || dModel % heads != 0) {
            throw new IOException("config.json 中的 d_model / decoder_attention_heads 无效");
        }
        int dim = dModel / heads;

        OrtEnvironment env;
        try {
            env = OrtEnvironment.getEnvironment();
        } catch (LinkageError e) {
            throw new IllegalStateException(
                    "ONNX Runtime 原生库加载失败（需要 libonnxruntime4j_jni.so）: " + e, e);
        }

        MarianEncoder enc = null;
        MarianDecoder dec = null;
        boolean ok = false;
        try {
            enc = new MarianEncoder(env, encoderFile.getAbsolutePath(), threads);
            dec = new MarianDecoder(env, decoderFile.getAbsolutePath(), threads);
            if (!enc.hasInputs()) {
                throw new IOException(
                        "encoder_model.onnx 缺少 input_ids / attention_mask 输入");
            }
            if (!dec.hasMergedInputs()) {
                throw new IOException(
                        "decoder_model_merged.onnx 不是带 KV 缓存的合并解码器"
                                + "（缺少 input_ids / encoder_hidden_states / use_cache_branch /"
                                + " past_key_values）");
            }
            ok = true;
        } finally {
            if (!ok) {
                if (dec != null) {
                    dec.close();
                }
                if (enc != null) {
                    enc.close();
                }
            }
        }

        this.tokenizer = tok;
        this.encoder = enc;
        this.decoder = dec;
        this.ortEnv = env;
        this.tensors = new TensorBase(env);
        this.eosId = eos;
        this.padId = pad;
        this.decoderStartId = start;
        this.decoderHeads = heads;
        this.headDim = dim;
    }

    /**
     * Translates text with the default beam count and max length.
     *
     * <p>Never throws for model/runtime failures; inspect {@link Result#ok} and
     * {@link Result#error} instead. Empty input is reported as a failure.</p>
     */
    public synchronized Result translate(String text) {
        return translateInternal(text, maxNewTokens, numBeams);
    }

    /**
     * Translates text with an explicit max new-token count and beam count.
     * Values of zero or less fall back to the configured defaults.
     */
    public synchronized Result translate(String text, int maxNewTokens, int numBeams) {
        return translateInternal(text, maxNewTokens, numBeams);
    }

    /** Sets the beam count used by {@link #translate(String)} (1 = greedy). */
    public synchronized void setNumBeams(int numBeams) {
        if (numBeams < 1) {
            throw new IllegalArgumentException("numBeams 必须大于 0");
        }
        this.numBeams = Math.min(numBeams, MAX_BEAMS);
    }

    /** Sets the maximum number of new tokens per translate call. */
    public synchronized void setMaxNewTokens(int maxNewTokens) {
        if (maxNewTokens < 1) {
            throw new IllegalArgumentException("maxNewTokens 必须大于 0");
        }
        this.maxNewTokens = Math.min(maxNewTokens, MAX_NEW_TOKENS_LIMIT);
    }

    private Result translateInternal(String text, int requestedMaxNewTokens, int requestedBeams) {
        if (closed) {
            return Result.failure("翻译引擎已关闭");
        }
        if (text == null || text.trim().isEmpty()) {
            return Result.failure("没有可翻译的文字");
        }
        // The Xenova tokenizer relies on SentencePiece's Precompiled
        // normalization. The biggest practical effect for Chinese input is
        // turning full-width punctuation (，？；：) into ASCII forms that are
        // present in tokenizer.json. Without this, an unknown full-width comma
        // breaks the Unigram Viterbi path and the text after it is lost.
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFKC);
        if (normalized.trim().isEmpty()) {
            return Result.failure("没有可翻译的文字");
        }
        int beams = requestedBeams <= 0 ? numBeams : Math.min(requestedBeams, MAX_BEAMS);
        int limit = requestedMaxNewTokens <= 0
                ? maxNewTokens : Math.min(requestedMaxNewTokens, MAX_NEW_TOKENS_LIMIT);
        try {
            List<String> segments = splitForModel(normalized);
            StringBuilder output = new StringBuilder();
            for (int i = 0; i < segments.size(); i++) {
                String segment = segments.get(i);
                if (segment.trim().isEmpty()) {
                    continue;
                }
                long[] ids = tokenizer.encode(segment);
                if (ids.length > MAX_ENCODER_TOKENS) {
                    // Defensive: splitForEncoderLimit should already guarantee this.
                    return Result.failure("文本过长，请分段翻译");
                }
                String translated = translateSegment(ids, limit, beams);
                if (translated == null) {
                    translated = "";
                }
                translated = translated.trim();
                if (translated.isEmpty()) {
                    continue;
                }
                if (output.length() > 0) {
                    char last = output.charAt(output.length() - 1);
                    if (!Character.isWhitespace(last)) {
                        output.append(' ');
                    }
                }
                output.append(translated);
            }
            String result = output.toString().trim();
            if (result.isEmpty()) {
                return Result.failure("未能生成译文");
            }
            return Result.success(result);
        } catch (Throwable t) {
            return Result.failure(describe(t));
        }
    }

    /**
     * Runs encoder + beam-search decoder for one tokenized segment.
     */
    private String translateSegment(long[] sourceIds, int maxNewTokens, int beamCount)
            throws OrtException {
        final int sourceLength = sourceIds.length;
        long[] maskValues = new long[sourceLength];
        Arrays.fill(maskValues, 1L);

        OnnxTensor inputIdsTensor = null;
        OnnxTensor maskTensor = null;
        OnnxTensor encoderHidden = null;
        HashMap<String, OnnxTensor> encoderOtherOutputs = null;
        HashMap<String, OnnxTensor> encoderPast = new HashMap<String, OnnxTensor>();
        HashMap<String, OnnxTensor> emptyPast = null;
        List<Beam> beams = new ArrayList<Beam>();

        try {
            inputIdsTensor = tensors.longTensor(sourceIds, new long[]{1L, (long) sourceLength});
            maskTensor = tensors.longTensor(maskValues, new long[]{1L, (long) sourceLength});

            HashMap<String, OnnxTensor> encoderOutputs = encoder.predict(inputIdsTensor, maskTensor);
            encoderHidden = encoderOutputs.remove("last_hidden_state");
            encoderOtherOutputs = encoderOutputs;
            if (encoderHidden == null) {
                throw new IllegalStateException("encoder 输出缺少 last_hidden_state");
            }

            emptyPast = decoder.createEmptyPast(decoderHeads, headDim);
            beams.add(new Beam(new long[]{decoderStartId}, 0.0f, false, null));

            for (int step = 0; step < maxNewTokens; step++) {
                List<Beam> candidates = new ArrayList<Beam>();
                List<HashMap<String, OnnxTensor>> producedPastMaps =
                        new ArrayList<HashMap<String, OnnxTensor>>();
                List<OnnxTensor> temporaryTensors = new ArrayList<OnnxTensor>();
                boolean stepOk = false;
                try {
                    for (Beam beam : beams) {
                        if (beam.finished) {
                            candidates.add(beam);
                            continue;
                        }

                        long lastToken = beam.tokens[beam.tokens.length - 1];
                        OnnxTensor ids = tensors.longTensor(
                                new long[]{lastToken}, new long[]{1L, 1L});
                        temporaryTensors.add(ids);

                        HashMap<String, OnnxTensor> pastFeed = new HashMap<String, OnnxTensor>();
                        if (step == 0) {
                            pastFeed.putAll(emptyPast);
                        } else {
                            pastFeed.putAll(encoderPast);
                            if (beam.past != null) {
                                pastFeed.putAll(beam.past);
                            }
                        }

                        HashMap<String, OnnxTensor> outputs = decoder.predict(
                                ids, maskTensor, encoderHidden, step > 0, pastFeed);

                        HashMap<String, OnnxTensor> decoderPast = new HashMap<String, OnnxTensor>();
                        producedPastMaps.add(decoderPast);
                        OnnxTensor logitsTensor = outputs.remove("logits");
                        try {
                            // Move the present tensors to the maps that own them and
                            // close everything else. Removing transferred entries lets
                            // the finally block safely close whatever is left on error.
                            Iterator<Map.Entry<String, OnnxTensor>> iterator =
                                    outputs.entrySet().iterator();
                            while (iterator.hasNext()) {
                                Map.Entry<String, OnnxTensor> entry = iterator.next();
                                String name = entry.getKey();
                                OnnxTensor tensor = entry.getValue();
                                if (name.startsWith("present.")) {
                                    String pastName = "past_key_values."
                                            + name.substring("present.".length());
                                    if (pastName.contains(".encoder.")) {
                                        // The cached branch returns empty dummy encoder
                                        // presents; only the first step's are real.
                                        if (step == 0) {
                                            encoderPast.put(pastName, tensor);
                                        } else {
                                            TensorBase.closeTensor(tensor);
                                        }
                                        iterator.remove();
                                    } else {
                                        decoderPast.put(pastName, tensor);
                                        iterator.remove();
                                    }
                                } else {
                                    TensorBase.closeTensor(tensor);
                                    iterator.remove();
                                }
                            }
                        } finally {
                            TensorBase.closeMap(outputs);
                        }

                        if (logitsTensor == null) {
                            throw new IllegalStateException(
                                    "decoder_model_merged.onnx 输出缺少 logits");
                        }
                        float[][][] logits;
                        try {
                            Object value = logitsTensor.getValue();
                            if (!(value instanceof float[][][])) {
                                throw new IllegalStateException("decoder logits 类型异常: "
                                        + (value == null ? "null" : value.getClass().getName()));
                            }
                            logits = (float[][][]) value;
                        } finally {
                            TensorBase.closeTensor(logitsTensor);
                        }
                        if (logits.length == 0 || logits[0].length == 0) {
                            throw new IllegalStateException("decoder logits 为空");
                        }

                        float[] lastLogits = logits[0][logits[0].length - 1];
                        if (padId >= 0 && padId < lastLogits.length) {
                            lastLogits[(int) padId] = Float.NEGATIVE_INFINITY;
                        }
                        float logZ = TensorBase.logSumExp(lastLogits);
                        int k = Math.max(1, Math.min(beamCount, lastLogits.length));
                        int[] top = TensorBase.topK(lastLogits, k);
                        for (int i = 0; i < top.length; i++) {
                            int tokenIndex = top[i];
                            float candidateScore = beam.score + (lastLogits[tokenIndex] - logZ);
                            long[] sequence = Arrays.copyOf(
                                    beam.tokens, beam.tokens.length + 1);
                            sequence[sequence.length - 1] = tokenIndex;
                            boolean finished = tokenIndex == eosId;
                            candidates.add(new Beam(sequence, candidateScore, finished,
                                    finished ? null : decoderPast));
                        }
                    }

                    Collections.sort(candidates, BEAM_ORDER);
                    List<Beam> selected = new ArrayList<Beam>(
                            candidates.subList(0, Math.min(beamCount, candidates.size())));

                    // Close new past maps that no selected beam references.
                    for (int i = 0; i < producedPastMaps.size(); i++) {
                        HashMap<String, OnnxTensor> map = producedPastMaps.get(i);
                        boolean kept = false;
                        for (int j = 0; j < selected.size(); j++) {
                            if (selected.get(j).past == map) {
                                kept = true;
                                break;
                            }
                        }
                        if (!kept) {
                            TensorBase.closeMap(map);
                        }
                    }
                    // Old beams are replaced now; their past caches are no longer needed
                    // after every active beam has run for this step.
                    for (int i = 0; i < beams.size(); i++) {
                        Beam beam = beams.get(i);
                        if (beam.past != null) {
                            TensorBase.closeMap(beam.past);
                        }
                    }
                    beams = selected;
                    stepOk = true;
                } finally {
                    for (int i = 0; i < temporaryTensors.size(); i++) {
                        TensorBase.closeTensor(temporaryTensors.get(i));
                    }
                    if (!stepOk) {
                        for (int i = 0; i < producedPastMaps.size(); i++) {
                            TensorBase.closeMap(producedPastMaps.get(i));
                        }
                    }
                }

                boolean allFinished = true;
                for (int i = 0; i < beams.size(); i++) {
                    if (!beams.get(i).finished) {
                        allFinished = false;
                        break;
                    }
                }
                if (allFinished) {
                    break;
                }
            }

            Beam best = null;
            for (int i = 0; i < beams.size(); i++) {
                Beam beam = beams.get(i);
                if (best == null || beam.score > best.score) {
                    best = beam;
                }
            }
            if (best == null) {
                return "";
            }
            return tokenizer.decode(best.tokens, true);
        } finally {
            for (int i = 0; i < beams.size(); i++) {
                TensorBase.closeMap(beams.get(i).past);
            }
            TensorBase.closeMap(encoderPast);
            TensorBase.closeMap(emptyPast);
            TensorBase.closeMap(encoderOtherOutputs);
            TensorBase.closeTensor(encoderHidden);
            TensorBase.closeTensor(inputIdsTensor);
            TensorBase.closeTensor(maskTensor);
        }
    }

    /**
     * Splits text so every piece encodes to at most 512 tokens (including EOS).
     * This only kicks in for very long input; normal UI-sized chunks pass through
     * unchanged. Sentence punctuation in the second half of a piece is preferred
     * as the cut point.
     */
    private List<String> splitForEncoderLimit(String text) {
        List<String> parts = new ArrayList<String>();
        int length = text.length();
        int start = 0;
        while (start < length) {
            long[] whole = tokenizer.encode(text.substring(start));
            if (whole.length <= MAX_ENCODER_TOKENS) {
                parts.add(text.substring(start));
                break;
            }

            int low = start + 1;
            int high = length;
            int fit = start + 1;
            while (low <= high) {
                int mid = (low + high) >>> 1;
                int testEnd = mid;
                if (testEnd > start && testEnd < length
                        && Character.isLowSurrogate(text.charAt(testEnd))
                        && Character.isHighSurrogate(text.charAt(testEnd - 1))) {
                    testEnd--;
                }
                if (testEnd <= start) {
                    low = mid + 1;
                    continue;
                }
                long[] ids = tokenizer.encode(text.substring(start, testEnd));
                if (ids.length <= MAX_ENCODER_TOKENS) {
                    if (testEnd > fit) {
                        fit = testEnd;
                    }
                    low = mid + 1;
                } else {
                    high = mid - 1;
                }
            }

            int cut = fit;
            int lowerBound = start + (cut - start) / 2;
            for (int i = cut - 1; i > lowerBound; i--) {
                char c = text.charAt(i);
                if (c == '\n' || c == '。' || c == '！' || c == '？' || c == '；' || c == '，'
                        || c == '、' || c == '.' || c == '!' || c == '?' || c == ';'
                        || c == ',' || c == ' ') {
                    cut = i + 1;
                    break;
                }
            }
            if (cut > start && cut < length
                    && Character.isLowSurrogate(text.charAt(cut))
                    && Character.isHighSurrogate(text.charAt(cut - 1))) {
                cut--;
            }
            while (cut > start + 1
                    && tokenizer.encode(text.substring(start, cut)).length > MAX_ENCODER_TOKENS) {
                cut--;
                if (cut > start && cut < length
                        && Character.isLowSurrogate(text.charAt(cut))
                        && Character.isHighSurrogate(text.charAt(cut - 1))) {
                    cut--;
                }
            }
            if (cut <= start) {
                cut = Math.min(length, start + 1);
            }
            parts.add(text.substring(start, cut));
            start = cut;
        }
        return parts;
    }

    /**
     * Translate sentence by sentence. Opus-MT models often stop after the
     * first sentence when a short input contains several sentences, so
     * splitting before generation gives much more complete results for pasted
     * paragraphs. Each sentence is still split further for the encoder limit.
     */
    private List<String> splitForModel(String text) {
        List<String> parts = new ArrayList<String>();
        List<String> sentences = splitSentences(text);
        for (String sentence : sentences) {
            parts.addAll(splitForEncoderLimit(sentence));
        }
        if (parts.isEmpty()) parts.add(text);
        return parts;
    }

    private static List<String> splitSentences(String text) {
        List<String> out = new ArrayList<String>();
        int length = text.length();
        int start = 0;
        int i = 0;
        while (i < length) {
            int cp = text.codePointAt(i);
            int after = i + Character.charCount(cp);
            boolean boundary = false;
            if (cp == '。' || cp == '！' || cp == '？' || cp == '!' || cp == '?'
                    || cp == '\n') {
                boundary = true;
            } else if (cp == '.') {
                int k = after;
                while (k < length && Character.isWhitespace(text.charAt(k))) k++;
                if (k >= length) {
                    boundary = true;
                } else {
                    int nextCp = text.codePointAt(k);
                    if ((Character.isUpperCase(nextCp)
                            || isOpeningQuote(nextCp))
                            && !isAbbreviation(text, i)) {
                        boundary = true;
                    }
                }
            }
            if (boundary) {
                int end = after;
                while (end < length) {
                    char c = text.charAt(end);
                    if (c == '!' || c == '?' || c == '！' || c == '？' || c == '。'
                            || c == '.' || c == '"' || c == '\'' || c == '”'
                            || c == '’' || c == '」' || c == '』' || c == '）'
                            || c == ')' || c == ']' || c == '】' || c == '》'
                            || c == '\n') {
                        end++;
                    } else {
                        break;
                    }
                }
                String part = text.substring(start, end).trim();
                if (!part.isEmpty()) out.add(part);
                while (end < length && Character.isWhitespace(text.charAt(end))) end++;
                start = end;
                i = end;
                continue;
            }
            i = after;
        }
        if (start < length) {
            String part = text.substring(start).trim();
            if (!part.isEmpty()) out.add(part);
        }
        return out;
    }

    private static boolean isOpeningQuote(int cp) {
        return cp == '“' || cp == '‘' || cp == '「' || cp == '『'
                || cp == '（' || cp == '《' || cp == '(' || cp == '[' || cp == '"';
    }

    private static boolean isAbbreviation(String text, int dotIndex) {
        int start = dotIndex;
        while (start > 0) {
            char c = text.charAt(start - 1);
            if (Character.isLetter(c) || c == '.') {
                start--;
            } else {
                break;
            }
        }
        String token = text.substring(start, dotIndex).toLowerCase(Locale.ROOT);
        if (token.length() <= 1) return true;
        return ABBREVIATIONS.contains(token);
    }

    private static String describe(Throwable t) {
        if (t instanceof OutOfMemoryError) {
            return "离线翻译失败：内存不足";
        }
        String message = t.getMessage();
        if (message == null || message.trim().isEmpty()) {
            message = t.getClass().getSimpleName();
        }
        if (message.startsWith("离线翻译失败")) {
            return message;
        }
        return "离线翻译失败：" + message;
    }

    private static File firstExisting(File dir, String... names) {
        for (int i = 0; i < names.length; i++) {
            File candidate = new File(dir, names[i]);
            if (candidate.isFile()) {
                return candidate;
            }
        }
        return null;
    }

    private static File requiredFile(File dir, String... names) throws IOException {
        File file = firstExisting(dir, names);
        if (file == null) {
            throw new FileNotFoundException(
                    "模型文件缺失: " + new File(dir, names[0]).getAbsolutePath());
        }
        return file;
    }

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;
        decoder.close();
        encoder.close();
    }

    private static final class Beam {
        final long[] tokens;
        final float score;
        final boolean finished;
        final HashMap<String, OnnxTensor> past;

        Beam(long[] tokens, float score, boolean finished, HashMap<String, OnnxTensor> past) {
            this.tokens = tokens;
            this.score = score;
            this.finished = finished;
            this.past = past;
        }
    }

    /** Result of a translation attempt. Never null fields. */
    public static final class Result {
        public final boolean ok;
        public final String text;
        public final String error;

        public Result(boolean ok, String text, String error) {
            this.ok = ok;
            this.text = text == null ? "" : text;
            this.error = error == null ? "" : error;
        }

        public static Result success(String text) {
            return new Result(true, text, "");
        }

        public static Result failure(String error) {
            return new Result(false, "", error);
        }

        @Override
        public String toString() {
            return ok
                    ? "Result{ok=true, text=" + text + "}"
                    : "Result{ok=false, error=" + error + "}";
        }
    }
}
