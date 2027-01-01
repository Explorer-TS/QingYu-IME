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

import com.imgndragon.tinyasr.TinyAsrModels;
import com.imgndragon.tinyasr.TinyAsrSession;
import com.local.qingyuime.model.ModelCatalog;
import com.local.qingyuime.model.ModelStore;
import com.local.qingyuime.model.OfflineModel;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.zip.GZIPInputStream;

/**
 * Offline speech recognition backed by TinyASR (Apache-2.0, 中/英轻量模型).
 *
 * <p>Audio is captured at 16 kHz mono PCM16 and fed to the TinyASR streaming
 * session. Commit/partial events are decoded while the user is still holding
 * the voice key; {@link Listener#onPartial} receives the current cumulative
 * text (committed words plus the current open words), and {@code finish()}
 * supplies the final text on release like the other streaming engines.
 *
 * <p>The downloaded pack ships gzip-compressed models. Before loading, the
 * needed {@code .tzf} (and the VAD {@code .onnx}) are decompressed next to the
 * originals; an already-decompressed file is reused. Only one language model
 * is loaded at a time; switching between Chinese and English unloads (closes)
 * the previous native object before loading the other one.
 *
 * <p>All listener callbacks are delivered on the main thread. After
 * {@link #cancel()} or {@link #release()} no further callbacks from that
 * session are delivered.
 */
public final class TinyAsrSpeech {
    private static final String TAG = "QingYuTinyAsrSpeech";
    private static final int SAMPLE_RATE = 16000;
    private static final int READ_SAMPLES = 1600; // 100 ms
    private static final int MIN_FINAL_SAMPLES = SAMPLE_RATE / 10; // 100 ms
    private static final int BEAM = 4;
    private static final int THREADS = 2;
    private static final long PARTIAL_INTERVAL_MS = 200L;
    private static final String LANG_ZH = "zh-Hans";
    private static final String LANG_EN = "en";
    private static final String ZH_MODEL = "zh.tzf";
    private static final String EN_MODEL = "en-es-it-pt.tzf";
    private static final String VAD_MODEL = "silero_vad.onnx";

    public interface Listener {
        void onPartial(String text);
        void onResult(String text);
        void onError(String message);
    }

    private static final class Session {
        final Listener listener;
        final TinyAsrModels models;
        final String language;
        TinyAsrSession stream;
        volatile boolean stopRequested;
        volatile boolean cancelled;
        volatile boolean finished;
        int totalSamples;
        String committedText = "";
        String partialText = "";
        String lastPartialShown = "";
        long nextPartialAt;

        Session(Listener listener, TinyAsrModels models, String language,
                TinyAsrSession stream) {
            this.listener = listener;
            this.models = models;
            this.language = language;
            this.stream = stream;
        }
    }

    private static final class ShortAccumulator {
        private short[] data = new short[SAMPLE_RATE];
        private int size;

        void add(short[] src, int count) {
            if (count <= 0) return;
            if (size + count > data.length) {
                data = Arrays.copyOf(data, Math.max(size + count, data.length * 2));
            }
            System.arraycopy(src, 0, data, size, count);
            size += count;
        }

        int size() {
            return size;
        }

        short[] toArray() {
            return Arrays.copyOf(data, size);
        }
    }

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Object lock = new Object();
    private final ExecutorService loadExecutor = Executors.newSingleThreadExecutor(new ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread thread = new Thread(r, "qingyu-tinyasr-loader");
            thread.setDaemon(true);
            return thread;
        }
    });
    private TinyAsrModels models;
    private String loadedLanguage;
    private String requestedLanguage;
    private boolean loading;
    private boolean releaseRequested;
    private String lastError;
    private Session session;

    public TinyAsrSpeech(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * True when the model for the keyboard's current language is loaded,
     * usable and no recognition session is running.
     */
    public boolean isReady(boolean englishMode) {
        String language = language(englishMode);
        synchronized (lock) {
            return !releaseRequested && models != null
                    && language.equals(loadedLanguage) && !loading && session == null;
        }
    }

    public String getLastError() {
        synchronized (lock) {
            return lastError;
        }
    }

    /**
     * Loads the language model for the current keyboard language in the
     * background. Repeated calls are coalesced; if the keyboard language
     * changed, the previous model is closed and the other one loaded.
     */
    public void preload(boolean englishMode) {
        String language = language(englishMode);
        synchronized (lock) {
            if (releaseRequested) return;
            requestedLanguage = language;
        }
        submitLoadIfIdle();
    }

    /**
     * Starts one recognition session. Returns false (without a listener
     * callback) when the model is missing, still loading, loaded for another
     * language, or a session is already running; the reason is available from
     * {@link #getLastError()}.
     */
    public boolean start(Listener listener, boolean englishMode) {
        if (listener == null) return false;
        String language = language(englishMode);
        final Session created;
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
                lastError = "TinyASR 模型正在加载";
                return false;
            }
            if (models == null || !language.equals(loadedLanguage)) {
                lastError = "TinyASR 模型尚未加载";
                return false;
            }
            lastError = null;
            TinyAsrSession stream;
            try {
                stream = models.openSession(language, BEAM, false);
            } catch (Throwable t) {
                lastError = messageOf(t, "TinyASR 无法创建识别会话");
                return false;
            }
            if (stream == null) {
                lastError = "TinyASR 无法创建识别会话";
                return false;
            }
            created = new Session(listener, models, language, stream);
            session = created;
        }
        try {
            Thread thread = new Thread(() -> captureLoop(created), "qingyu-tinyasr-capture");
            thread.setDaemon(true);
            thread.start();
        } catch (Throwable t) {
            synchronized (lock) {
                if (session == created) session = null;
                lastError = messageOf(t, "无法启动语音识别");
            }
            closeStream(created);
            afterSessionEnded();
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
     * Cancels any session and unloads the native models once the capture
     * thread has stopped using them. The instance cannot be reused after this
     * call.
     */
    public void release() {
        synchronized (lock) {
            if (releaseRequested) return;
            releaseRequested = true;
            requestedLanguage = null;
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
        closeModelsIfReleased();
    }

    private void submitLoadIfIdle() {
        final String language;
        synchronized (lock) {
            if (releaseRequested || loading || session != null) return;
            if (requestedLanguage == null) return;
            if (models != null && requestedLanguage.equals(loadedLanguage)) return;
            String problem = validatePack();
            if (problem != null) {
                lastError = problem;
                requestedLanguage = null;
                return;
            }
            language = requestedLanguage;
            loading = true;
        }
        try {
            loadExecutor.execute(() -> runLoad(language));
        } catch (RejectedExecutionException e) {
            synchronized (lock) {
                loading = false;
                if (!releaseRequested) lastError = "TinyASR 模型加载已取消";
            }
        } catch (RuntimeException e) {
            synchronized (lock) {
                loading = false;
                if (!releaseRequested) lastError = "TinyASR 模型加载失败";
            }
        }
    }

    private void runLoad(String language) {
        TinyAsrModels replaced = null;
        synchronized (lock) {
            if (releaseRequested || session != null) {
                loading = false;
                return;
            }
            if (models != null && !language.equals(loadedLanguage)) {
                // Drop the old language model before allocating the new one so
                // two large native models never have to fit in memory together.
                replaced = models;
                models = null;
                loadedLanguage = null;
            }
        }
        if (replaced != null) safeCloseModels(replaced);

        TinyAsrModels built = null;
        String failure = null;
        try {
            File dir = packDir();
            File asr = ensureModel(dir, language);
            File vad = ensureVad(dir);
            Log.i(TAG, "loading TinyASR model " + asr.getName() + " (" + language + ")");
            TinyAsrModels loaded = TinyAsrModels.Companion.loadFile(asr, vad);
            if (loaded == null) throw new IOException("TinyASR 模型加载失败");
            try {
                loaded.setThreads(THREADS);
            } catch (Throwable t) {
                Log.w(TAG, "TinyASR setThreads failed", t);
            }
            built = loaded;
        } catch (Throwable t) {
            failure = messageOf(t, "TinyASR 模型加载失败");
            Log.e(TAG, "TinyASR load failed", t);
        }

        TinyAsrModels discard = null;
        boolean keep = false;
        synchronized (lock) {
            loading = false;
            if (built != null && !releaseRequested && session == null
                    && language.equals(requestedLanguage)) {
                models = built;
                loadedLanguage = language;
                lastError = null;
                keep = true;
            } else if (built != null) {
                discard = built;
            } else if (!releaseRequested && language.equals(requestedLanguage)) {
                lastError = failure;
                requestedLanguage = null;
            }
        }
        if (discard != null) safeCloseModels(discard);
        if (keep) return;
        if (releaseRequested) {
            closeModelsIfReleased();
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
        ShortAccumulator audio = new ShortAccumulator();
        String error = null;
        String finalText = null;
        try {
            int min = AudioRecord.getMinBufferSize(SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            if (min <= 0) throw new IOException("无法获取录音缓冲区");
            int bufferBytes = Math.max(min, SAMPLE_RATE * 4);
            recorder = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, bufferBytes);
            if (recorder.getState() != AudioRecord.STATE_INITIALIZED) {
                throw new IOException("麦克风初始化失败");
            }
            if (s.cancelled) {
                // The finally block closes the TinyASR stream.
                return;
            }
            recorder.startRecording();
            short[] buffer = new short[READ_SAMPLES];
            while (!s.stopRequested && !s.cancelled) {
                int read = recorder.read(buffer, 0, buffer.length);
                if (read > 0) {
                    audio.add(buffer, read);
                    s.totalSamples += read;
                    short[] chunk = VoiceAudio.normalize(buffer, read);
                    float[] samples = new float[read];
                    for (int i = 0; i < read; i++) samples[i] = chunk[i] / 32768f;
                    String events = s.stream.push(samples);
                    handleStreamEvents(s, events);
                    maybePostPartial(s, SystemClock.uptimeMillis(), false);
                } else if (read < 0) {
                    error = read == AudioRecord.ERROR_INVALID_OPERATION
                            ? "麦克风正在被占用" : "录音失败";
                    break;
                }
            }
            if (error == null && !s.cancelled) {
                short[] raw = audio.toArray();
                if (s.totalSamples < MIN_FINAL_SAMPLES
                        || !VoiceAudio.hasSpeechForRecognition(raw, raw.length)) {
                    error = "没有检测到语音";
                } else {
                    String events = s.stream.finish();
                    handleStreamEvents(s, events);
                    finalText = currentText(s);
                    if (finalText.isEmpty()) finalText = s.lastPartialShown;
                }
            }
        } catch (Throwable t) {
            error = messageOf(t, "录音或 TinyASR 识别失败");
            Log.w(TAG, "TinyASR capture failed", t);
        } finally {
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
            closeStream(s);
        }
        if (s.cancelled) {
            clearSession(s);
            return;
        }
        finishSession(s, error == null ? finalText : null, error);
    }

    private static String currentText(Session s) {
        return joinText(s.committedText, s.partialText);
    }

    private void maybePostPartial(Session s, long now, boolean force) {
        if (s.cancelled) return;
        String live = currentText(s);
        if (live.isEmpty() || live.equals(s.lastPartialShown)) return;
        if (!force && now < s.nextPartialAt) return;
        s.lastPartialShown = live;
        s.nextPartialAt = now + PARTIAL_INTERVAL_MS;
        final Listener listener = s.listener;
        main.post(() -> {
            if (s.cancelled) return;
            try {
                listener.onPartial(live);
            } catch (Throwable t) {
                Log.w(TAG, "TinyASR partial listener failed", t);
            }
        });
    }

    private static void handleStreamEvents(Session s, String json) {
        if (json == null || json.trim().isEmpty()) return;
        try {
            JSONArray events = new JSONArray(json);
            for (int i = 0; i < events.length(); i++) {
                JSONObject event = events.optJSONObject(i);
                if (event == null) continue;
                String type = event.optString("type", "");
                if ("commit".equals(type)) {
                    String words = wordsText(event.optJSONArray("words"));
                    if (!words.isEmpty()) {
                        s.committedText = joinText(s.committedText, words);
                    }
                    s.partialText = "";
                } else if ("replace".equals(type)) {
                    s.committedText = wordsText(event.optJSONArray("words"));
                    s.partialText = "";
                } else if ("partial".equals(type)) {
                    String open = wordsText(event.optJSONArray("open"));
                    String tail = wordsText(event.optJSONArray("tail"));
                    s.partialText = joinText(open, tail);
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "TinyASR event parse failed", t);
        }
    }

    private static String wordsText(JSONArray words) {
        StringBuilder out = new StringBuilder();
        if (words == null) return "";
        for (int i = 0; i < words.length(); i++) {
            JSONObject word = words.optJSONObject(i);
            if (word != null) {
                appendText(out, word.optString("text", ""));
            } else {
                appendText(out, words.optString(i, ""));
            }
        }
        return out.toString();
    }

    private static String joinText(String first, String second) {
        StringBuilder out = new StringBuilder(first == null ? "" : first);
        appendText(out, second);
        return out.toString();
    }

    private static void closeStream(Session s) {
        TinyAsrSession stream = s.stream;
        s.stream = null;
        if (stream != null) {
            try {
                stream.close();
            } catch (Throwable t) {
                Log.w(TAG, "TinyASR stream close failed", t);
            }
        }
    }

    private void finishSession(Session s, String result, String error) {
        synchronized (lock) {
            if (s.finished) return;
            s.finished = true;
            if (session == s) session = null;
            if (!releaseRequested) lastError = error;
        }
        final Listener listener = s.listener;
        final String text = result == null ? "" : result;
        final String problem = error;
        main.post(() -> {
            if (s.cancelled) return;
            try {
                if (problem != null) listener.onError(problem);
                else listener.onResult(text);
            } catch (Throwable t) {
                Log.w(TAG, "TinyASR listener failed", t);
            }
        });
        afterSessionEnded();
    }

    private void clearSession(Session s) {
        synchronized (lock) {
            s.finished = true;
            if (session == s) session = null;
        }
        afterSessionEnded();
    }

    private void afterSessionEnded() {
        boolean released;
        synchronized (lock) {
            released = releaseRequested;
        }
        if (released) {
            closeModelsIfReleased();
            return;
        }
        submitLoadIfIdle();
    }

    private void closeModelsIfReleased() {
        TinyAsrModels toClose = null;
        synchronized (lock) {
            if (releaseRequested && session == null && models != null) {
                toClose = models;
                models = null;
                loadedLanguage = null;
            }
        }
        if (toClose != null) safeCloseModels(toClose);
    }

    private static void safeCloseModels(TinyAsrModels value) {
        try {
            value.close();
        } catch (Throwable t) {
            Log.w(TAG, "TinyASR model close failed", t);
        }
    }

    private File packDir() {
        return ModelStore.modelDir(context, ModelCatalog.tinyAsrBase());
    }

    /** Checks the compressed pack files downloaded from the model catalog. */
    private String validatePack() {
        try {
            File dir = packDir();
            if (!new File(dir, "tinyasr/" + ZH_MODEL + ".gz").isFile()
                    || !new File(dir, "tinyasr/" + EN_MODEL + ".gz").isFile()
                    || !new File(dir, "tinyasr/" + VAD_MODEL + ".gz").isFile()) {
                return "TinyASR 语音包未下载";
            }
            return null;
        } catch (Throwable t) {
            return "TinyASR 语音包目录不可用";
        }
    }

    private static File ensureModel(File packDir, String language) throws IOException {
        String name = LANG_EN.equals(language) ? EN_MODEL : ZH_MODEL;
        return gunzip(new File(packDir, "tinyasr/" + name + ".gz"),
                new File(packDir, "tinyasr/" + name));
    }

    private static File ensureVad(File packDir) throws IOException {
        return gunzip(new File(packDir, "tinyasr/" + VAD_MODEL + ".gz"),
                new File(packDir, "tinyasr/" + VAD_MODEL));
    }

    /**
     * Decompresses gz to target unless a non-empty target already exists.
     * The file is written to a temporary path first so an interrupted
     * decompression never leaves a half-written model that would be reused.
     */
    private static File gunzip(File gz, File target) throws IOException {
        if (target.isFile() && target.length() > 0) return target;
        if (!gz.isFile()) throw new IOException("TinyASR 模型文件不完整：" + gz.getName());
        File tmp = new File(target.getAbsolutePath() + ".tmp");
        boolean wroteTarget = false;
        try {
            //noinspection ResultOfMethodCallIgnored
            if (tmp.exists()) tmp.delete();
            try (InputStream in = new GZIPInputStream(
                    new BufferedInputStream(new FileInputStream(gz)));
                 OutputStream out = new BufferedOutputStream(new FileOutputStream(tmp))) {
                byte[] buffer = new byte[64 * 1024];
                int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            }
            if (!tmp.renameTo(target)) {
                wroteTarget = true;
                try (InputStream in = new BufferedInputStream(new FileInputStream(tmp));
                     OutputStream out = new BufferedOutputStream(new FileOutputStream(target))) {
                    byte[] buffer = new byte[64 * 1024];
                    int n;
                    while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                }
                //noinspection ResultOfMethodCallIgnored
                tmp.delete();
            }
            return target;
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            tmp.delete();
            if (wroteTarget) {
                //noinspection ResultOfMethodCallIgnored
                target.delete();
            }
            throw e;
        }
    }

    private static String language(boolean englishMode) {
        return englishMode ? LANG_EN : LANG_ZH;
    }

    private static void appendText(StringBuilder out, String raw) {
        if (raw == null) return;
        String value = raw.trim();
        if (value.isEmpty()) return;
        if (out.length() > 0) {
            char a = out.charAt(out.length() - 1);
            char b = value.charAt(0);
            if (isAsciiWord(a) && isAsciiWord(b)) out.append(' ');
        }
        out.append(value);
    }

    private static boolean isAsciiWord(char c) {
        return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    private static String messageOf(Throwable t, String fallback) {
        String s = t == null ? null : t.getMessage();
        return s == null || s.isEmpty() ? fallback : s;
    }
}
