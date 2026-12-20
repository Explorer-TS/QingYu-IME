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

import org.json.JSONObject;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;

/**
 * Streaming offline speech recognition backed by Vosk (vosk-android 0.3.75 +
 * JNA 5.18.1). The caller supplies an already-extracted Vosk model directory
 * (the directory containing am/, conf/, graph/, ...); downloading and
 * unpacking models is handled elsewhere.
 *
 * <p>Audio is captured at 16 kHz mono PCM16 with VOICE_RECOGNITION. Captured
 * chunks are streamed to a Vosk {@link Recognizer} so {@link Listener#onPartial}
 * can show live text, while the final result is decoded from the complete
 * utterance after applying {@link VoiceAudio#normalize(short[], int)}. All
 * listener callbacks are delivered on the main thread. After {@link #cancel()}
 * or {@link #release()} no further callbacks from that session are delivered.
 *
 * <p>Model loading happens on a private background executor (never on the
 * caller's thread). {@link #start(String, Listener)} returns {@code false}
 * synchronously when the requested model is not loaded yet or is invalid; it
 * also schedules a background load for an existing-but-unloaded model. Callers
 * can poll {@link #isReady(String)} and inspect {@link #getLastError()}.
 */
public final class VoskSpeech {
    private static final String TAG = "QingYuVoskSpeech";
    private static final int SAMPLE_RATE = 16000;
    private static final int READ_SAMPLES = 1600; // 100 ms
    private static final long PARTIAL_INTERVAL_MS = 300L;
    private static final int MIN_PARTIAL_SAMPLES = SAMPLE_RATE / 5; // 200 ms
    private static final int MIN_FINAL_SAMPLES = SAMPLE_RATE / 10; // 100 ms

    public interface Listener {
        void onPartial(String text);
        void onResult(String text);
        void onError(String message);
    }

    private static final class Session {
        final Listener listener;
        final Model model;
        volatile boolean stopRequested;
        volatile boolean cancelled;
        volatile boolean finished;

        Session(Listener listener, Model model) {
            this.listener = listener;
            this.model = model;
        }
    }

    private static final class ShortAccumulator {
        private short[] data = new short[SAMPLE_RATE];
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
    private final Object lock = new Object();
    private final ExecutorService loadExecutor = Executors.newSingleThreadExecutor(new ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread thread = new Thread(r, "qingyu-vosk-loader");
            thread.setDaemon(true);
            return thread;
        }
    });

    private Model model;
    private String modelPath;
    private String requestedPath;
    private boolean loading;
    private String loadingPath;
    private String lastError;
    private boolean releaseRequested;
    private Session session;

    public VoskSpeech(Context context) {
        this.context = context == null ? null : context.getApplicationContext();
    }

    /**
     * True when the model at modelDir is loaded, usable and no recognition
     * session is currently active. Only one model is cached at a time.
     */
    public boolean isReady(String modelDir) {
        String path = normalizePath(modelDir);
        if (path == null) return false;
        synchronized (lock) {
            return !releaseRequested && model != null && path.equals(modelPath)
                    && !loading && session == null;
        }
    }

    /**
     * Loads the model in the background without recording. Repeated calls are
     * coalesced. If another path is currently loaded it is replaced (and the
     * old model released) once loading succeeds. Loading is deferred while a
     * recognition session is active.
     */
    public void preload(String modelDir) {
        final String path = normalizePath(modelDir);
        if (path == null) {
            synchronized (lock) {
                if (!releaseRequested) lastError = "语音模型目录无效";
            }
            return;
        }
        synchronized (lock) {
            if (releaseRequested) return;
            if (model != null && path.equals(modelPath) && !loading) {
                requestedPath = path;
                return;
            }
            String problem = validateModelDir(path);
            if (problem != null) {
                if (!loading) {
                    requestedPath = null;
                    lastError = problem;
                }
                return;
            }
            requestedPath = path;
            if (loading) return;
        }
        submitLoadIfIdle();
    }

    /**
     * Starts one recognition session. Returns false (without a listener
     * callback) when the model is missing, incomplete, still loading, already
     * loaded for another path, or a session is already running; the reason is
     * available from {@link #getLastError()}. If the directory is valid but not
     * loaded yet, this also kicks off a background preload.
     */
    public boolean start(String modelDir, Listener listener) {
        if (listener == null) {
            synchronized (lock) {
                lastError = "语音监听器为空";
            }
            return false;
        }
        final String path = normalizePath(modelDir);
        if (path == null) {
            synchronized (lock) {
                lastError = "语音模型目录无效";
            }
            return false;
        }
        final Session created;
        final boolean loadNeeded;
        synchronized (lock) {
            if (releaseRequested) {
                lastError = "语音引擎已释放";
                return false;
            }
            if (session != null) {
                lastError = "语音识别正在进行";
                return false;
            }
            if (loading) {
                lastError = "语音模型正在加载";
                return false;
            }
            if (model == null || !path.equals(modelPath)) {
                String problem = validateModelDir(path);
                if (problem != null) {
                    lastError = problem;
                    return false;
                }
                lastError = "语音模型尚未加载完成";
                created = null;
                loadNeeded = true;
            } else {
                created = new Session(listener, model);
                session = created;
                loadNeeded = false;
            }
        }
        if (loadNeeded) {
            preload(path);
            return false;
        }
        try {
            Thread thread = new Thread(() -> captureLoop(created), "qingyu-vosk-capture");
            thread.setDaemon(true);
            thread.start();
        } catch (Throwable t) {
            synchronized (lock) {
                if (session == created) session = null;
                lastError = messageOf(t, "无法启动语音识别");
            }
            if (created != null) afterSessionEnded();
            return false;
        }
        return true;
    }

    /** Stops recording; the capture thread decodes and delivers onResult. */
    public void stop() {
        Session s;
        synchronized (lock) {
            s = session;
        }
        if (s != null) s.stopRequested = true;
    }

    /** Aborts the current session (recording or pending result) silently. */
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

    /**
     * Cancels any session, waits for the capture thread to release its native
     * objects and unloads the cached model. The instance cannot be reused
     * after this call.
     */
    public void release() {
        synchronized (lock) {
            if (releaseRequested) return;
            releaseRequested = true;
            requestedPath = null;
            Session s = session;
            if (s != null) {
                s.cancelled = true;
                s.stopRequested = true;
            }
        }
        try {
            loadExecutor.shutdownNow();
        } catch (RuntimeException ignored) {
        }
        closeModelIfReleased();
    }

    public String getLastError() {
        synchronized (lock) {
            return lastError;
        }
    }

    private void submitLoadIfIdle() {
        final String path;
        synchronized (lock) {
            if (releaseRequested || loading || session != null) return;
            if (requestedPath == null) return;
            if (model != null && requestedPath.equals(modelPath)) return;
            path = requestedPath;
            loading = true;
            loadingPath = path;
        }
        try {
            loadExecutor.execute(() -> runLoad(path));
        } catch (RejectedExecutionException e) {
            synchronized (lock) {
                if (path.equals(loadingPath)) {
                    loading = false;
                    loadingPath = null;
                }
                if (!releaseRequested) lastError = "语音模型加载已取消";
            }
        } catch (RuntimeException e) {
            synchronized (lock) {
                loading = false;
                loadingPath = null;
                if (!releaseRequested) lastError = "语音模型加载失败";
            }
        }
    }

    private void runLoad(String path) {
        synchronized (lock) {
            if (releaseRequested) {
                loading = false;
                loadingPath = null;
                return;
            }
        }
        String problem = validateModelDir(path);
        Model loaded = null;
        String failure;
        if (problem == null) {
            // Swapping models: drop the old native model before allocating the
            // new one, so two large Vosk graphs never have to fit in memory
            // together.
            Model replaced = null;
            synchronized (lock) {
                if (model != null && !path.equals(modelPath)) {
                    replaced = model;
                    model = null;
                    modelPath = null;
                }
            }
            if (replaced != null) safeCloseModel(replaced);
            try {
                Log.i(TAG, "loading Vosk model from " + path);
                loaded = new Model(path);
                failure = null;
            } catch (Throwable t) {
                failure = messageOf(t, "语音模型加载失败");
                Log.e(TAG, "Vosk model load failed", t);
            }
        } else {
            failure = problem;
        }

        Model discard = null;
        boolean keep = false;
        synchronized (lock) {
            loading = false;
            loadingPath = null;
            if (loaded != null && !releaseRequested && session == null
                    && path.equals(requestedPath)) {
                model = loaded;
                modelPath = path;
                lastError = null;
                keep = true;
            } else if (loaded != null) {
                discard = loaded;
            } else if (!releaseRequested && path.equals(requestedPath)) {
                lastError = failure;
                requestedPath = null;
            }
        }
        if (discard != null) safeCloseModel(discard);
        if (keep) return;
        if (releaseRequested) {
            closeModelIfReleased();
            return;
        }
        submitLoadIfIdle();
    }

    private void captureLoop(Session s) {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
        } catch (Throwable ignored) {
        }
        AudioRecord recorder = null;
        Recognizer streaming = null;
        ShortAccumulator audio = new ShortAccumulator();
        StringBuilder committed = new StringBuilder();
        String streamFinal = "";
        String error = null;
        try {
            streaming = new Recognizer(s.model, SAMPLE_RATE);
            if (s.cancelled) return;
            int min = AudioRecord.getMinBufferSize(SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            if (min <= 0) throw new IOException("无法获取录音缓冲区");
            // Keep enough queued audio to cover the short partial queries
            // without dropping microphone samples.
            int bufferBytes = Math.max(min, SAMPLE_RATE * 4);
            recorder = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, bufferBytes);
            if (recorder.getState() != AudioRecord.STATE_INITIALIZED) {
                throw new IOException("麦克风初始化失败");
            }
            if (s.cancelled) return;
            recorder.startRecording();
            short[] buffer = new short[READ_SAMPLES];
            long nextPartialAt = 0L;
            String lastPartial = "";
            while (!s.stopRequested && !s.cancelled) {
                int read = recorder.read(buffer, 0, buffer.length);
                if (read > 0) {
                    audio.add(buffer, read);
                    try {
                        // Level-normalize each chunk for live decoding too, so
                        // quiet speech still produces partial text. The final
                        // pass below normalizes the whole utterance at once.
                        short[] chunk = VoiceAudio.normalize(buffer, read);
                        if (streaming.acceptWaveForm(chunk, read)) {
                            String segment = extractText(streaming.getResult(), "text");
                            if (!segment.isEmpty()) {
                                committed = new StringBuilder(
                                        joinText(committed.toString(), segment));
                            }
                        }
                    } catch (Throwable t) {
                        Log.w(TAG, "Vosk streaming decode failed", t);
                    }
                    long now = SystemClock.uptimeMillis();
                    if (!s.stopRequested && audio.size() >= MIN_PARTIAL_SAMPLES
                            && now >= nextPartialAt) {
                        nextPartialAt = now + PARTIAL_INTERVAL_MS;
                        try {
                            String partial = extractText(streaming.getPartialResult(), "partial");
                            String shown = joinText(committed.toString(), partial);
                            if (!shown.isEmpty() && !shown.equals(lastPartial) && !s.cancelled) {
                                lastPartial = shown;
                                final Listener listener = s.listener;
                                final String live = shown;
                                main.post(() -> {
                                    if (s.cancelled) return;
                                    try {
                                        listener.onPartial(live);
                                    } catch (Throwable t) {
                                        Log.w(TAG, "Vosk partial listener failed", t);
                                    }
                                });
                            }
                        } catch (Throwable t) {
                            Log.w(TAG, "Vosk partial query failed", t);
                        }
                    }
                } else if (read < 0) {
                    error = read == AudioRecord.ERROR_INVALID_OPERATION
                            ? "麦克风正在被占用" : "录音失败";
                    break;
                }
            }
        } catch (Throwable t) {
            error = messageOf(t, "录音或离线语音引擎初始化失败");
            Log.w(TAG, "Vosk capture failed", t);
        } finally {
            if (streaming != null) {
                if (error == null && !s.cancelled) {
                    try {
                        streamFinal = extractText(streaming.getFinalResult(), "text");
                    } catch (Throwable t) {
                        Log.w(TAG, "Vosk streaming final result failed", t);
                    }
                }
                try {
                    streaming.close();
                } catch (Throwable t) {
                    Log.w(TAG, "Vosk recognizer close failed", t);
                }
            }
            if (recorder != null) {
                try {
                    recorder.stop();
                } catch (RuntimeException ignored) {
                }
                try {
                    recorder.release();
                } catch (RuntimeException ignored) {
                }
            }
        }
        if (s.cancelled) {
            clearSession(s);
            return;
        }
        if (error != null) {
            finishSession(s, null, error);
            return;
        }
        if (audio.size() < MIN_FINAL_SAMPLES) {
            finishSession(s, null, "没有检测到语音");
            return;
        }
        // Final pass: normalize the complete captured utterance (as the
        // SenseVoice engine does) and decode it from scratch for an accurate
        // final result. Fall back to the streaming text if that pass fails.
        String normalized = null;
        try {
            normalized = decodeFull(s.model, audio.toArray());
        } catch (Throwable t) {
            Log.e(TAG, "Vosk normalized final decode failed", t);
        }
        String fallback = joinText(committed.toString(), streamFinal);
        String result = normalized != null && !normalized.isEmpty() ? normalized : fallback;
        finishSession(s, result, null);
    }

    private String decodeFull(Model model, short[] raw) throws IOException {
        short[] processed = VoiceAudio.normalize(raw, raw.length);
        if (processed.length == 0) return "";
        Recognizer recognizer = null;
        try {
            recognizer = new Recognizer(model, SAMPLE_RATE);
            StringBuilder out = new StringBuilder();
            short[] chunk = new short[READ_SAMPLES];
            for (int offset = 0; offset < processed.length; offset += READ_SAMPLES) {
                int count = Math.min(READ_SAMPLES, processed.length - offset);
                System.arraycopy(processed, offset, chunk, 0, count);
                if (recognizer.acceptWaveForm(chunk, count)) {
                    String segment = extractText(recognizer.getResult(), "text");
                    if (!segment.isEmpty()) {
                        out = new StringBuilder(joinText(out.toString(), segment));
                    }
                }
            }
            String tail = extractText(recognizer.getFinalResult(), "text");
            if (!tail.isEmpty()) {
                out = new StringBuilder(joinText(out.toString(), tail));
            }
            return out.toString();
        } finally {
            if (recognizer != null) {
                try {
                    recognizer.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private void finishSession(Session s, String text, String error) {
        synchronized (lock) {
            if (s.finished) return;
            s.finished = true;
            if (error != null) {
                lastError = error;
            } else {
                lastError = null;
            }
        }
        final Listener listener = (s.cancelled || releaseRequested) ? null : s.listener;
        if (listener == null) {
            clearSession(s);
            return;
        }
        final String value = text == null ? "" : text;
        main.post(() -> {
            synchronized (lock) {
                if (session == s) session = null;
            }
            try {
                if (!s.cancelled) {
                    if (error != null) listener.onError(error);
                    else listener.onResult(value);
                }
            } catch (Throwable t) {
                Log.w(TAG, "Vosk listener failed", t);
            } finally {
                afterSessionEnded();
            }
        });
    }

    private void clearSession(Session s) {
        boolean ended = false;
        synchronized (lock) {
            s.finished = true;
            if (session == s) {
                session = null;
                ended = true;
            }
        }
        if (ended) afterSessionEnded();
    }

    private void afterSessionEnded() {
        boolean released;
        synchronized (lock) {
            released = releaseRequested;
        }
        if (released) {
            closeModelIfReleased();
            return;
        }
        submitLoadIfIdle();
    }

    private void closeModelIfReleased() {
        Model toClose = null;
        synchronized (lock) {
            if (releaseRequested && session == null && model != null) {
                toClose = model;
                model = null;
                modelPath = null;
            }
        }
        if (toClose != null) closeModelAsync(toClose);
    }

    private static void closeModelAsync(final Model m) {
        try {
            Thread thread = new Thread(() -> safeCloseModel(m), "qingyu-vosk-close");
            thread.setDaemon(true);
            thread.start();
        } catch (Throwable t) {
            safeCloseModel(m);
        }
    }

    private static void safeCloseModel(Model m) {
        try {
            m.close();
        } catch (Throwable t) {
            Log.w(TAG, "Vosk model close failed", t);
        }
    }

    private String normalizePath(String modelDir) {
        if (modelDir == null) return null;
        String trimmed = modelDir.trim();
        if (trimmed.isEmpty()) return null;
        File dir = new File(trimmed);
        if (!dir.isAbsolute() && context != null) {
            try {
                File files = context.getFilesDir();
                if (files != null) dir = new File(files, trimmed);
            } catch (Throwable ignored) {
            }
        }
        try {
            return dir.getCanonicalPath();
        } catch (IOException e) {
            return dir.getAbsolutePath();
        }
    }

    private static String validateModelDir(String path) {
        File dir = new File(path);
        if (!dir.isDirectory()) return "语音模型目录不存在";
        if (!new File(dir, "am" + File.separator + "final.mdl").isFile()
                && !new File(dir, "conf" + File.separator + "mfcc.conf").isFile()
                && !new File(dir, "final.mdl").isFile()
                && !new File(dir, "graph").isDirectory()) {
            return "语音模型文件不完整";
        }
        return null;
    }

    private static String extractText(String json, String key) {
        if (json == null) return "";
        try {
            JSONObject object = new JSONObject(json);
            return cleanText(object.optString(key, ""));
        } catch (Throwable t) {
            return "";
        }
    }

    /**
     * Trims and compacts whitespace. Vosk emits space-separated tokens even
     * for Chinese models; spaces are kept only between ASCII word characters
     * so English stays readable while Chinese is not broken up by spaces.
     */
    private static String cleanText(String value) {
        if (value == null) return "";
        StringBuilder out = new StringBuilder(value.length());
        int length = value.length();
        for (int i = 0; i < length; i++) {
            char c = value.charAt(i);
            if (isSpace(c)) {
                if (out.length() == 0) continue;
                int j = i + 1;
                while (j < length && isSpace(value.charAt(j))) j++;
                if (j >= length) break;
                char prev = out.charAt(out.length() - 1);
                char next = value.charAt(j);
                if (isAsciiWord(prev) && isAsciiWord(next)) out.append(' ');
                i = j - 1;
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private static String joinText(String left, String right) {
        if (left == null || left.isEmpty()) return right == null ? "" : right;
        if (right == null || right.isEmpty()) return left;
        char a = left.charAt(left.length() - 1);
        char b = right.charAt(0);
        if (isAsciiWord(a) && isAsciiWord(b)) return left + " " + right;
        return left + right;
    }

    private static boolean isAsciiWord(char c) {
        return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    private static boolean isSpace(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\u00a0';
    }

    private static String messageOf(Throwable t, String fallback) {
        if (t == null) return fallback;
        String message = t.getMessage();
        if (message == null) return fallback;
        message = message.trim();
        if (message.isEmpty()) return fallback;
        return fallback + "：" + message;
    }
}
