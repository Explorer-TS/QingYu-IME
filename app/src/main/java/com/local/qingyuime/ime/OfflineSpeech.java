package com.local.qingyuime.ime;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;

import com.k2fsa.sherpa.onnx.FeatureConfig;
import com.k2fsa.sherpa.onnx.OfflineModelConfig;
import com.k2fsa.sherpa.onnx.OfflineRecognizer;
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig;
import com.k2fsa.sherpa.onnx.OfflineRecognizerResult;
import com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig;
import com.k2fsa.sherpa.onnx.OfflineStream;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Fully offline speech recognition using sherpa-onnx + SenseVoice.
 * Chinese, English, Japanese and Korean share one high-accuracy int8 model.
 * No system SpeechRecognizer service is called.
 */
public final class OfflineSpeech {
    private static final String TAG = "QingYuOfflineSpeech";
    private static final int SAMPLE_RATE = 16000;
    private static final int READ_SAMPLES = 1600; // 100 ms
    private static final String MODEL_ASSET_DIR = "sensevoice";
    private static final String MODEL_NAME = "model.int8.onnx";
    private static final String TOKENS_NAME = "tokens.txt";
    private static final String MODEL_DIR_NAME = "sensevoice-2024-07-17";
    private static final long MODEL_MIN_BYTES = 200_000_000L;
    private static final long TOKENS_MIN_BYTES = 100_000L;

    public interface Listener {
        void onPartial(String text);
        void onResult(String text);
        void onError(String message);
    }

    private static final class Session {
        final String hint;
        final Listener listener;
        final OfflineRecognizer recognizer;
        volatile boolean stopRequested;
        volatile boolean cancelled;
        boolean finished;

        Session(String hint, Listener listener, OfflineRecognizer recognizer) {
            this.hint = hint;
            this.listener = listener;
            this.recognizer = recognizer;
        }
    }

    private static final class ShortAccumulator {
        private short[] data = new short[16000];
        private int size;

        void add(short[] src, int count) {
            if (count <= 0) return;
            ensure(size + count);
            System.arraycopy(src, 0, data, size, count);
            size += count;
        }

        int size() {
            return size;
        }

        short[] toArray() {
            return Arrays.copyOf(data, size);
        }

        private void ensure(int capacity) {
            if (capacity <= data.length) return;
            int next = Math.max(capacity, data.length * 2);
            data = Arrays.copyOf(data, next);
        }
    }

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService loadExecutor = Executors.newSingleThreadExecutor();
    private final Object lock = new Object();

    private OfflineRecognizer recognizer;
    private String recognizerHint;
    private String requestedHint;
    private boolean loading;
    private String loadingHint;
    private String lastError;
    private boolean releaseRequested;
    private Session session;

    public OfflineSpeech(Context context) {
        this.context = context.getApplicationContext();
    }

    /** True when the model for this language is loaded and ready to use. */
    public boolean isReady(String language) {
        String hint = hintFor(language);
        synchronized (lock) {
            return recognizer != null && hint.equals(recognizerHint) && session == null
                    && !loading;
        }
    }

    public String getLastError() {
        synchronized (lock) {
            return lastError;
        }
    }

    /** Extracts/loads the model in the background without recording audio. */
    public void preload(String language) {
        final String hint = hintFor(language);
        synchronized (lock) {
            if (releaseRequested) return;
            requestedHint = hint;
            if (recognizer != null && hint.equals(recognizerHint)) return;
            if (loading && hint.equals(loadingHint)) return;
            if (session != null) return;
        }
        loadExecutor.execute(() -> loadNow(hint));
    }

    private void loadNow(String hint) {
        synchronized (lock) {
            if (releaseRequested || session != null) return;
            if (recognizer != null && hint.equals(recognizerHint)) return;
            if (!hint.equals(requestedHint)) return;
            loading = true;
            loadingHint = hint;
        }
        OfflineRecognizer loaded = null;
        String failure = null;
        try {
            File dir = ensureModelFiles();
            FeatureConfig feat = new FeatureConfig();
            feat.setSampleRate(SAMPLE_RATE);
            feat.setFeatureDim(80);
            OfflineSenseVoiceModelConfig sv = new OfflineSenseVoiceModelConfig();
            sv.setModel(new File(dir, MODEL_NAME).getAbsolutePath());
            sv.setLanguage(hint);
            sv.setUseInverseTextNormalization(true);
            OfflineModelConfig mc = new OfflineModelConfig();
            mc.setSenseVoice(sv);
            mc.setTokens(new File(dir, TOKENS_NAME).getAbsolutePath());
            mc.setNumThreads(2);
            mc.setDebug(false);
            OfflineRecognizerConfig cfg = new OfflineRecognizerConfig();
            cfg.setFeatConfig(feat);
            cfg.setModelConfig(mc);
            cfg.setDecodingMethod("greedy_search");
            Log.i(TAG, "loading SenseVoice model from " + dir + " hint=" + hint);
            loaded = new OfflineRecognizer(null, cfg);
        } catch (Throwable t) {
            failure = t.getMessage();
            Log.e(TAG, "offline voice model load failed", t);
        }
        OfflineRecognizer toClose = null;
        boolean closeLoaded = false;
        synchronized (lock) {
            loading = false;
            loadingHint = null;
            if (loaded == null) {
                lastError = failure == null ? "离线语音包加载失败" : failure;
                return;
            }
            if (releaseRequested || session != null || !hint.equals(requestedHint)) {
                closeLoaded = true;
            } else {
                toClose = recognizer;
                recognizer = loaded;
                recognizerHint = hint;
                lastError = null;
            }
        }
        if (closeLoaded) safeRelease(loaded);
        if (toClose != null) safeRelease(toClose);
    }

    /**
     * Starts one hold-to-talk recognition session. Audio is recorded immediately
     * on a private thread and gain-normalized before SenseVoice decodes it.
     */
    public boolean start(String language, Listener listener) {
        final String hint = hintFor(language);
        final Session created;
        synchronized (lock) {
            if (releaseRequested || session != null) return false;
            if (recognizer == null || !hint.equals(recognizerHint) || loading) return false;
            created = new Session(hint, listener, recognizer);
            session = created;
        }
        try {
            Thread thread = new Thread(() -> captureLoop(created),
                    "qingyu-offline-voice");
            thread.setDaemon(true);
            thread.start();
        } catch (Throwable t) {
            synchronized (lock) {
                if (session == created) session = null;
            }
            lastError = t.getMessage();
            return false;
        }
        return true;
    }

    private void captureLoop(Session s) {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
        } catch (Throwable ignored) {
        }
        AudioRecord recorder = null;
        ShortAccumulator audio = new ShortAccumulator();
        String error = null;
        try {
            int min = AudioRecord.getMinBufferSize(SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            if (min <= 0) throw new IOException("无法获取录音缓冲区");
            // Leave enough queued audio to cover the short periodic partial
            // decodes without dropping microphone samples.
            int bufferBytes = Math.max(min, SAMPLE_RATE * 4);
            recorder = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, bufferBytes);
            if (recorder.getState() != AudioRecord.STATE_INITIALIZED) {
                throw new IOException("麦克风初始化失败");
            }
            if (s.cancelled) {
                cleanupSession(s);
                return;
            }
            recorder.startRecording();
            short[] buffer = new short[READ_SAMPLES];
            long nextPartialAt = 0L;
            String lastPartial = "";
            while (!s.stopRequested && !s.cancelled) {
                int read = recorder.read(buffer, 0, buffer.length);
                if (read > 0) {
                    audio.add(buffer, read);
                    long now = SystemClock.uptimeMillis();
                    if (!s.stopRequested && audio.size() >= SAMPLE_RATE / 2
                            && now >= nextPartialAt) {
                        nextPartialAt = now + 600L;
                        try {
                            short[] rawChunk = audio.toArray();
                            if (!VoiceAudio.hasSpeechForRecognition(rawChunk, rawChunk.length)) {
                                continue;
                            }
                            String partial = decodeText(s, rawChunk);
                            if (!partial.isEmpty() && !s.cancelled && !s.stopRequested
                                    && !partial.equals(lastPartial)) {
                                lastPartial = partial;
                                final Listener listener = s.listener;
                                final String live = partial;
                                main.post(() -> {
                                    if (!s.cancelled) listener.onPartial(live);
                                });
                            }
                        } catch (Throwable t) {
                            Log.w(TAG, "offline partial decode failed", t);
                        }
                    }
                } else if (read < 0) {
                    error = read == AudioRecord.ERROR_INVALID_OPERATION
                            ? "麦克风正在被占用" : "录音失败";
                    break;
                }
            }
        } catch (Throwable t) {
            error = t.getMessage();
            Log.w(TAG, "offline audio capture failed", t);
        } finally {
            if (recorder != null) {
                try { recorder.stop(); } catch (RuntimeException ignored) {}
                try { recorder.release(); } catch (RuntimeException ignored) {}
            }
        }
        if (s.cancelled) {
            cleanupSession(s);
            return;
        }
        if (error != null) {
            finishSession(s, null, error);
            return;
        }
        if (audio.size() < SAMPLE_RATE / 10) {
            finishSession(s, null, "没有检测到语音");
            return;
        }
        short[] rawAudio = audio.toArray();
        if (!VoiceAudio.hasSpeechForRecognition(rawAudio, rawAudio.length)) {
            finishSession(s, null, "没有检测到语音");
            return;
        }
        String text;
        try {
            if (s.cancelled) {
                cleanupSession(s);
                return;
            }
            text = decodeText(s, rawAudio);
        } catch (Throwable t) {
            Log.e(TAG, "offline decode failed", t);
            finishSession(s, null, "离线语音识别失败");
            return;
        }
        finishSession(s, text, null);
    }

    private String decodeText(Session s, short[] raw) throws Throwable {
        short[] processed = VoiceAudio.normalize(raw, raw.length);
        float[] samples = new float[processed.length];
        for (int i = 0; i < processed.length; i++) {
            samples[i] = processed[i] / 32768.0f;
        }
        OfflineStream stream = null;
        try {
            stream = s.recognizer.createStream();
            stream.acceptWaveform(samples, SAMPLE_RATE);
            s.recognizer.decode(stream);
            OfflineRecognizerResult result = s.recognizer.getResult(stream);
            return result == null || result.getText() == null ? "" : result.getText().trim();
        } finally {
            if (stream != null) {
                try { stream.release(); } catch (RuntimeException ignored) {}
            }
        }
    }

    private void finishSession(Session s, String text, String error) {
        Listener listener = null;
        String result = null;
        String failure = null;
        synchronized (lock) {
            if (session != s || s.finished) return;
            s.finished = true;
            session = null;
            if (error != null) {
                lastError = error;
                failure = error;
            } else {
                result = text == null ? "" : text;
            }
            if (!s.cancelled) listener = s.listener;
        }
        closeRecognizerIfReleased();
        if (listener == null) return;
        final Listener target = listener;
        final String value = result;
        final String message = failure;
        main.post(() -> {
            if (message != null) target.onError(message);
            else target.onResult(value);
        });
    }

    private void cleanupSession(Session s) {
        synchronized (lock) {
            s.finished = true;
            if (session == s) session = null;
        }
        closeRecognizerIfReleased();
    }

    private void closeRecognizerIfReleased() {
        OfflineRecognizer toClose = null;
        synchronized (lock) {
            if (releaseRequested && session == null && recognizer != null) {
                toClose = recognizer;
                recognizer = null;
                recognizerHint = null;
            }
        }
        if (toClose != null) safeRelease(toClose);
    }

    /** Stops recording; the capture thread decodes and delivers the result. */
    public void stop() {
        Session s;
        synchronized (lock) {
            s = session;
        }
        if (s != null) s.stopRequested = true;
    }

    /** Aborts the current session and discards its audio. */
    public void cancel() {
        Session s;
        synchronized (lock) {
            s = session;
        }
        if (s != null) {
            s.cancelled = true;
            s.stopRequested = true;
        }
    }

    public void release() {
        synchronized (lock) {
            releaseRequested = true;
            requestedHint = null;
            Session s = session;
            if (s != null) {
                s.cancelled = true;
                s.stopRequested = true;
            }
        }
        closeRecognizerIfReleased();
        loadExecutor.shutdownNow();
    }

    private static String hintFor(String language) {
        String lang = language == null ? "" : language.toLowerCase(Locale.ROOT);
        if (lang.startsWith("zh")) return "zh";
        if (lang.startsWith("en")) return "en";
        if (lang.startsWith("ja")) return "ja";
        if (lang.startsWith("ko")) return "ko";
        return "auto";
    }

    private File ensureModelFiles() throws IOException {
        File dir = new File(context.getFilesDir(),
                "offline_voice" + File.separator + MODEL_DIR_NAME);
        File model = new File(dir, MODEL_NAME);
        File tokens = new File(dir, TOKENS_NAME);
        if (model.isFile() && model.length() >= MODEL_MIN_BYTES
                && tokens.isFile() && tokens.length() >= TOKENS_MIN_BYTES) {
            return dir;
        }
        if (!dir.mkdirs() && !dir.isDirectory()) {
            throw new IOException("无法创建离线语音目录");
        }
        if (!(model.isFile() && model.length() >= MODEL_MIN_BYTES)) {
            copyAsset(MODEL_ASSET_DIR + "/" + MODEL_NAME, model);
        }
        if (!(tokens.isFile() && tokens.length() >= TOKENS_MIN_BYTES)) {
            copyAsset(MODEL_ASSET_DIR + "/" + TOKENS_NAME, tokens);
        }
        return dir;
    }

    private void copyAsset(String asset, File dest) throws IOException {
        File tmp = new File(dest.getParentFile(), dest.getName() + ".part");
        try (InputStream in = context.getAssets().open(asset);
             BufferedOutputStream out = new BufferedOutputStream(
                     new FileOutputStream(tmp), 65536)) {
            byte[] buffer = new byte[65536];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
        }
        if (dest.exists() && !dest.delete()) {
            throw new IOException("无法覆盖语音模型");
        }
        if (!tmp.renameTo(dest)) {
            throw new IOException("无法保存语音模型");
        }
    }

    private static void safeRelease(OfflineRecognizer recognizer) {
        try { recognizer.release(); } catch (RuntimeException ignored) {}
    }
}
