package com.local.qingyuime.ime;

import android.content.Context;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OnnxValue;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import com.local.qingyuime.model.ModelCatalog;
import com.local.qingyuime.model.ModelStore;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * FireRedPunc (Apache-2.0) punctuation restoration, using an Android-friendly
 * dynamic int8 ONNX export. The model is a 12-layer Chinese-LERT BERT with a
 * 5-class token classifier: none, comma, period, question mark, exclamation mark.
 *
 * Tokenization mirrors BERT's basic Chinese/English behavior: CJK characters
 * are individual tokens, English words are lowercased WordPiece tokens, and
 * spaces are preserved in the rendered result.
 */
public final class VoicePunctuation implements AutoCloseable {
    private static final int MAX_TOKENS = 510;
    private static final String MODEL_PATH = "firered/punc.int8.onnx";
    private static final long MODEL_BYTES = 102558533L;
    private static final String VOCAB_PATH = "firered/vocab.txt";
    private static final char[] LABELS = {0, '，', '。', '？', '！'};

    private final OrtEnvironment environment;
    private final OrtSession session;
    private final OrtSession.SessionOptions options;
    private final Map<String, Integer> tokenIds = new HashMap<>();
    private final int unkId;
    private boolean closed;

    /** One reconstructable input unit: a CJK char, punctuation, or an English word. */
    private static final class Unit {
        final String surface;
        final int[] tokens;
        final int start;
        final int end;
        final boolean asciiWord;
        final boolean punctuationOnly;
        final boolean spaceBefore;
        int label;
        float questionScore;
        float exclamationScore;

        Unit(String surface, int[] tokens, int start, int end,
             boolean asciiWord, boolean punctuationOnly, boolean spaceBefore) {
            this.surface = surface;
            this.tokens = tokens;
            this.start = start;
            this.end = end;
            this.asciiWord = asciiWord;
            this.punctuationOnly = punctuationOnly;
            this.spaceBefore = spaceBefore;
        }
    }

    public VoicePunctuation(Context context) {
        environment = OrtEnvironment.getEnvironment();
        options = new OrtSession.SessionOptions();
        OrtSession created = null;
        boolean ok = false;
        try {
            options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            options.setIntraOpNumThreads(2);
            options.setInterOpNumThreads(1);
            options.addCPU(true);
            File dir = ModelStore.modelDir(context, ModelCatalog.voiceBase());
            File model = new File(dir, MODEL_PATH);
            File vocab = new File(dir, VOCAB_PATH);
            if (!model.isFile() || model.length() != MODEL_BYTES) {
                throw new IOException("FireRedPunc 模型未下载或不完整");
            }
            if (!vocab.isFile()) throw new IOException("FireRedPunc 词表未下载");
            String raw = new String(readFile(vocab),
                    StandardCharsets.UTF_8);
            String[] lines = raw.split("\n", -1);
            int n = lines.length;
            if (n > 0 && lines[n - 1].isEmpty()) n--;
            for (int i = 0; i < n; i++) {
                String token = lines[i];
                if (token.endsWith("\r")) token = token.substring(0, token.length() - 1);
                tokenIds.put(token, i);
            }
            Integer unk = tokenIds.get("[UNK]");
            unkId = unk == null ? 100 : unk;
            created = environment.createSession(model.getAbsolutePath(), options);
            ok = true;
        } catch (Throwable t) {
            throw new IllegalStateException("无法加载 FireRedPunc 标点模型", t);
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

    /** Restore punctuation throughout a final voice result. */
    public String punctuate(String text) {
        if (closed || text == null || text.isEmpty()) return text;
        List<Unit> units = tokenize(text);
        if (units.isEmpty()) return text;
        if (!analyze(units)) return text;
        return render(units);
    }

    /**
     * Return only punctuation inserted at the boundary between already
     * committed text and the new voice result.
     */
    public String boundaryPunctuation(String before, String text) {
        if (closed || before == null || before.isEmpty() || text == null || text.isEmpty()) {
            return "";
        }
        String input = before + text;
        List<Unit> units = tokenize(input);
        if (units.isEmpty()) return "";
        if (!analyze(units)) return "";
        int boundary = before.length();
        Unit atBoundary = null;
        for (Unit unit : units) {
            if (unit.end == boundary) {
                atBoundary = unit;
            }
        }
        if (atBoundary == null || atBoundary.label == 0) return "";
        return punctuationFor(atBoundary, atBoundary.label, true);
    }

    private boolean analyze(List<Unit> units) {
        int total = 0;
        int maxStart = -1;
        for (Unit u : units) {
            total += u.tokens.length;
            maxStart = Math.max(maxStart, u.start);
            maxStart = Math.max(maxStart, u.end);
        }
        if (total == 0 || total > MAX_TOKENS) return false;

        long[][] ids = new long[1][total];
        long[] lengths = new long[1];
        int p = 0;
        for (Unit u : units) {
            for (int id : u.tokens) ids[0][p++] = id;
        }
        lengths[0] = total;

        OnnxTensor idTensor = null;
        OnnxTensor lengthTensor = null;
        OrtSession.Result result = null;
        try {
            idTensor = OnnxTensor.createTensor(environment, ids);
            lengthTensor = OnnxTensor.createTensor(environment, lengths);
            Map<String, OnnxTensor> inputs = new HashMap<>();
            inputs.put("input_ids", idTensor);
            inputs.put("lengths", lengthTensor);
            result = session.run(inputs);
            OnnxValue output = result.get(0);
            if (output == null) return false;
            Object raw = output.getValue();
            if (!(raw instanceof float[][][])) return false;
            float[][][] logits = (float[][][]) raw;
            if (logits.length == 0 || logits[0] == null) return false;
            int tokenAt = 0;
            for (Unit unit : units) {
                int lastToken = tokenAt + unit.tokens.length - 1;
                unit.questionScore = 0f;
                unit.exclamationScore = 0f;
                if (lastToken < 0 || lastToken >= logits[0].length) {
                    unit.label = 0;
                } else {
                    float[] row = logits[0][lastToken];
                    int best = 0;
                    float bestValue = Float.NEGATIVE_INFINITY;
                    if (row != null) {
                        int classes = Math.min(row.length, LABELS.length);
                        for (int v = 0; v < classes; v++) {
                            if (row[v] > bestValue) {
                                bestValue = row[v];
                                best = v;
                            }
                        }
                        if (classes > 0) {
                            float max = Float.NEGATIVE_INFINITY;
                            for (int v = 0; v < classes; v++) {
                                if (row[v] > max) max = row[v];
                            }
                            double sum = 0;
                            for (int v = 0; v < classes; v++) {
                                sum += Math.exp(row[v] - max);
                            }
                            if (sum > 0) {
                                if (classes > 3) {
                                    unit.questionScore =
                                            (float) (Math.exp(row[3] - max) / sum);
                                }
                                if (classes > 4) {
                                    unit.exclamationScore =
                                            (float) (Math.exp(row[4] - max) / sum);
                                }
                            }
                        }
                    }
                    unit.label = best;
                }
                tokenAt += unit.tokens.length;
            }
            adjustFinalPunctuation(units);
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (result != null) {
                try { result.close(); } catch (Exception ignored) {}
            }
            if (idTensor != null) {
                try { idTensor.close(); } catch (Exception ignored) {}
            }
            if (lengthTensor != null) {
                try { lengthTensor.close(); } catch (Exception ignored) {}
            }
        }
    }

    /**
     * FireRedPunc tends to prefer a period when a question word is present
     * mid-sentence (它把问号概率给到 0.3–0.5，但句号略高). Use that confidence
     * plus the conservative lexical rules only for the final clause, so
     * ordinary declarative question-word uses (我什么都吃) stay periods.
     */
    private static void adjustFinalPunctuation(List<Unit> units) {
        int finalIndex = -1;
        for (int i = units.size() - 1; i >= 0; i--) {
            Unit u = units.get(i);
            if (!u.punctuationOnly) {
                finalIndex = i;
                break;
            }
        }
        if (finalIndex < 0) return;
        Unit unit = units.get(finalIndex);
        if (unit.label != 2 && unit.label != 0) return;
        String clause = finalClause(units, finalIndex);
        if (clause.isEmpty() || !PunctuationRefiner.containsCjk(clause)) return;
        boolean question = unit.questionScore >= 0.18f
                || (unit.questionScore >= 0.08f
                && PunctuationRefiner.looksLikeQuestion(clause));
        if (question) unit.label = 3;
    }

    private static String finalClause(List<Unit> units, int finalIndex) {
        int start = 0;
        for (int i = finalIndex - 1; i >= 0; i--) {
            Unit u = units.get(i);
            boolean separator = false;
            if (u.punctuationOnly && u.surface != null && !u.surface.isEmpty()) {
                char c = u.surface.charAt(0);
                separator = c == '，' || c == ',' || c == '；' || c == ';'
                        || c == '：' || c == ':' || c == '。' || c == '？'
                        || c == '！' || c == '…' || c == '.' || c == '?'
                        || c == '!';
            }
            if (separator || (u.label > 0 && !u.punctuationOnly)) {
                start = i + 1;
                break;
            }
        }
        StringBuilder out = new StringBuilder();
        for (int i = start; i <= finalIndex; i++) {
            Unit u = units.get(i);
            if (i > start && u.spaceBefore && out.length() > 0
                    && out.charAt(out.length() - 1) != ' ') {
                out.append(' ');
            }
            out.append(u.surface);
        }
        return out.toString().trim();
    }

    private String render(List<Unit> units) {
        StringBuilder out = new StringBuilder();
        boolean forceSpace = false;
        for (int i = 0; i < units.size(); i++) {
            Unit u = units.get(i);
            if (u.spaceBefore && out.length() > 0 && out.charAt(out.length() - 1) != ' ') {
                out.append(' ');
            } else if (forceSpace && out.length() > 0
                    && out.charAt(out.length() - 1) != ' ') {
                out.append(' ');
            }
            forceSpace = false;
            out.append(u.surface);
            boolean nextIsPunctuation = i + 1 < units.size()
                    && units.get(i + 1).punctuationOnly;
            if (!u.punctuationOnly && u.label > 0 && !nextIsPunctuation) {
                String punctuation = punctuationFor(u, u.label, false);
                out.append(punctuation);
                if (u.asciiWord && i + 1 < units.size()
                        && !units.get(i + 1).spaceBefore) {
                    forceSpace = true;
                }
            }
        }
        return out.toString();
    }

    private String punctuationFor(Unit unit, int label, boolean boundary) {
        int index = Math.max(1, Math.min(LABELS.length - 1, label));
        char p = LABELS[index];
        if (!unit.asciiWord) return String.valueOf(p);
        String ascii;
        switch (p) {
            case '，': ascii = ","; break;
            case '。': ascii = "."; break;
            case '？': ascii = "?"; break;
            case '！': ascii = "!"; break;
            default: ascii = String.valueOf(p); break;
        }
        return boundary ? ascii + " " : ascii;
    }

    private List<Unit> tokenize(String text) {
        List<Unit> units = new ArrayList<>();
        StringBuilder word = new StringBuilder();
        int wordStart = -1;
        boolean wordSpace = false;
        boolean pendingSpace = false;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            int len = Character.charCount(cp);
            if (Character.isWhitespace(cp)) {
                if (word.length() > 0) {
                    addWordUnit(units, word.toString(), wordStart, i, wordSpace);
                    word.setLength(0);
                    wordStart = -1;
                }
                pendingSpace = true;
                i += len;
                continue;
            }
            if (isWordCharacter(cp)) {
                if (word.length() == 0) {
                    wordStart = i;
                    wordSpace = pendingSpace;
                    pendingSpace = false;
                }
                word.appendCodePoint(cp);
                i += len;
                continue;
            }
            if (word.length() > 0) {
                addWordUnit(units, word.toString(), wordStart, i, wordSpace);
                word.setLength(0);
                wordStart = -1;
            }
            String surface = text.substring(i, i + len);
            boolean punctuation = Character.getType(cp) != Character.OTHER_LETTER
                    && Character.getType(cp) != Character.LETTER_NUMBER;
            int[] tokens = singleToken(surface);
            units.add(new Unit(surface, tokens, i, i + len, false, punctuation, pendingSpace));
            pendingSpace = false;
            i += len;
        }
        if (word.length() > 0) {
            addWordUnit(units, word.toString(), wordStart, text.length(), wordSpace);
        }
        return units;
    }

    private void addWordUnit(List<Unit> units, String word, int start, int end,
                             boolean spaceBefore) {
        int[] ids = wordPiece(word);
        units.add(new Unit(word, ids, start, end, true, false, spaceBefore));
    }

    private int[] singleToken(String surface) {
        String key = surface;
        Integer id = tokenIds.get(key);
        if (id == null) {
            int cp = surface.codePointAt(0);
            if (cp <= 127) {
                key = surface.toLowerCase(Locale.ROOT);
                id = tokenIds.get(key);
            }
        }
        return new int[]{id == null ? unkId : id};
    }

    private int[] wordPiece(String word) {
        String lower = word.toLowerCase(Locale.ROOT);
        if (lower.length() > 100) return new int[]{unkId};
        List<Integer> ids = new ArrayList<>();
        int start = 0;
        while (start < lower.length()) {
            int end = lower.length();
            Integer found = null;
            while (start < end) {
                String sub = lower.substring(start, end);
                if (start > 0) sub = "##" + sub;
                Integer id = tokenIds.get(sub);
                if (id != null) {
                    found = id;
                    break;
                }
                end--;
            }
            if (found == null) return new int[]{unkId};
            ids.add(found);
            start = end;
        }
        int[] out = new int[ids.size()];
        for (int i = 0; i < out.length; i++) out[i] = ids.get(i);
        return out;
    }

    private static boolean isWordCharacter(int cp) {
        return (cp >= 'a' && cp <= 'z') || (cp >= 'A' && cp <= 'Z')
                || (cp >= '0' && cp <= '9') || cp == '\'';
    }

    private static byte[] readFile(File file) throws IOException {
        try (FileInputStream in = new FileInputStream(file)) {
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
