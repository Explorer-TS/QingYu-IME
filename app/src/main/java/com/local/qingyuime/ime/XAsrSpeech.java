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
import com.k2fsa.sherpa.onnx.OnlineModelConfig;
import com.k2fsa.sherpa.onnx.OnlineRecognizer;
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig;
import com.k2fsa.sherpa.onnx.OnlineStream;
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig;
import com.local.qingyuime.model.ModelCatalog;
import com.local.qingyuime.model.ModelStore;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/**
 * Streaming offline X-ASR (480ms chunk zipformer2 transducer). Captured
 * chunks are fed to sherpa-onnx while recording so the UI receives partial
 * text; the same stream is finished on release for the final text.
 */
public final class XAsrSpeech {
    private static final String TAG = "QingYuXAsrSpeech";
    private static final int SAMPLE_RATE = 16000;
    private static final int READ_SAMPLES = 1600;
    private static final long PARTIAL_INTERVAL_MS = 300L;
    private static final int MIN_PARTIAL_SAMPLES = SAMPLE_RATE / 5;
    private static final int MIN_FINAL_SAMPLES = SAMPLE_RATE / 10;

    public interface Listener {
        void onPartial(String text);
        void onResult(String text);
        void onError(String message);
    }

    private static final class Session {
        final Listener listener;
        final OnlineStream stream;
        volatile boolean stopRequested;
        volatile boolean cancelled;
        volatile boolean finished;
        int totalSamples;

        Session(Listener listener, OnlineStream stream) {
            this.listener = listener;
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

        short[] toArray() {
            return Arrays.copyOf(data, size);
        }

        int size() {
            return size;
        }
    }

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Object lock = new Object();
    private final ExecutorService loadExecutor = Executors.newSingleThreadExecutor(new ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread thread = new Thread(r, "qingyu-xasr-loader");
            thread.setDaemon(true);
            return thread;
        }
    });
    private OnlineRecognizer recognizer;
    private boolean loading;
    private boolean releaseRequested;
    private String lastError;
    private Session session;

    public XAsrSpeech(Context context) {
        this.context = context.getApplicationContext();
    }

    public boolean isReady() {
        synchronized (lock) {
            return !releaseRequested && recognizer != null && !loading;
        }
    }

    public String getLastError() {
        synchronized (lock) {
            return lastError;
        }
    }

    public void preload() {
        File dir = ModelStore.modelDir(context, ModelCatalog.voiceBase());
        if (!new File(dir, "xasr/encoder.int8.onnx").isFile()
                || !new File(dir, "xasr/decoder.onnx").isFile()
                || !new File(dir, "xasr/joiner.int8.onnx").isFile()
                || !new File(dir, "xasr/tokens.txt").isFile()) {
            synchronized (lock) {
                lastError = "语音基础包未下载";
            }
            return;
        }
        synchronized (lock) {
            if (releaseRequested || recognizer != null || loading) return;
            loading = true;
            lastError = null;
        }
        loadExecutor.execute(() -> {
            OnlineRecognizer built = null;
            String error = null;
            try {
                File packDir = ModelStore.modelDir(context, ModelCatalog.voiceBase());
                FeatureConfig feature = new FeatureConfig(SAMPLE_RATE, 80, 0.0f);
                OnlineTransducerModelConfig transducer = new OnlineTransducerModelConfig();
                transducer.setEncoder(new File(packDir, "xasr/encoder.int8.onnx").getAbsolutePath());
                transducer.setDecoder(new File(packDir, "xasr/decoder.onnx").getAbsolutePath());
                transducer.setJoiner(new File(packDir, "xasr/joiner.int8.onnx").getAbsolutePath());
                OnlineModelConfig model = new OnlineModelConfig();
                model.setTransducer(transducer);
                model.setTokens(new File(packDir, "xasr/tokens.txt").getAbsolutePath());
                model.setNumThreads(2);
                model.setProvider("cpu");
                model.setModelType("zipformer2");
                OnlineRecognizerConfig config = new OnlineRecognizerConfig();
                config.setFeatConfig(feature);
                config.setModelConfig(model);
                config.setEnableEndpoint(false);
                config.setDecodingMethod("greedy_search");
                config.setMaxActivePaths(4);
                built = new OnlineRecognizer(null, config);
            } catch (Throwable t) {
                error = messageOf(t, "X-ASR 模型加载失败");
                Log.e(TAG, "X-ASR load failed", t);
            }
            boolean keep;
            synchronized (lock) {
                loading = false;
                keep = !releaseRequested && built != null;
                if (keep) {
                    recognizer = built;
                    lastError = null;
                } else if (error != null) {
                    lastError = error;
                }
            }
            if (!keep && built != null) {
                try { built.release(); } catch (Throwable ignored) {}
            }
        });
    }

    public boolean start(Listener listener) {
        if (listener == null) return false;
        final OnlineStream stream;
        synchronized (lock) {
            if (releaseRequested) {
                lastError = "语音引擎已释放";
                return false;
            }
            if (recognizer == null) {
                lastError = loading ? "X-ASR 模型正在加载" : "X-ASR 模型尚未加载";
                return false;
            }
            if (session != null) {
                lastError = "语音识别正在进行";
                return false;
            }
            try {
                stream = recognizer.createStream("");
            } catch (Throwable t) {
                lastError = messageOf(t, "X-ASR 流创建失败");
                return false;
            }
            lastError = null;
            session = new Session(listener, stream);
        }
        Thread thread = new Thread(() -> captureLoop(session), "qingyu-xasr-capture");
        thread.setDaemon(true);
        thread.start();
        return true;
    }

    public void stop() {
        Session current;
        synchronized (lock) { current = session; }
        if (current != null) current.stopRequested = true;
    }

    public void cancel() {
        Session current;
        synchronized (lock) {
            current = session;
            session = null;
        }
        if (current != null) {
            current.cancelled = true;
            current.finished = true;
            current.stopRequested = true;
        }
    }

    public void release() {
        synchronized (lock) { releaseRequested = true; }
        cancel();
        loadExecutor.shutdownNow();
        OnlineRecognizer old;
        synchronized (lock) {
            old = recognizer;
            recognizer = null;
        }
        if (old != null) {
            try { old.release(); } catch (Throwable ignored) {}
        }
    }

    private void captureLoop(Session s) {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
        } catch (Throwable ignored) {
        }
        AudioRecord recorder = null;
        ShortAccumulator audio = new ShortAccumulator();
        String error = null;
        String finalText = "";
        String lastPartial = "";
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
            if (s.cancelled) return;
            recorder.startRecording();
            short[] buffer = new short[READ_SAMPLES];
            long nextPartialAt = 0L;
            while (!s.stopRequested && !s.cancelled) {
                int read = recorder.read(buffer, 0, buffer.length);
                if (read > 0) {
                    audio.add(buffer, read);
                    s.totalSamples += read;
                    short[] chunk = VoiceAudio.normalize(buffer, read);
                    float[] samples = new float[read];
                    for (int i = 0; i < read; i++) samples[i] = chunk[i] / 32768f;
                    OnlineRecognizer r;
                    synchronized (lock) { r = recognizer; }
                    if (r == null) throw new IOException("X-ASR 模型已释放");
                    s.stream.acceptWaveform(samples, SAMPLE_RATE);
                    while (r.isReady(s.stream)) r.decode(s.stream);
                    long now = SystemClock.uptimeMillis();
                    if (!s.stopRequested && s.totalSamples >= MIN_PARTIAL_SAMPLES
                            && now >= nextPartialAt) {
                        nextPartialAt = now + PARTIAL_INTERVAL_MS;
                        String partial = null;
                        try {
                            partial = r.getResult(s.stream).getText().trim();
                        } catch (Throwable t) {
                            Log.w(TAG, "X-ASR partial failed", t);
                        }
                        if (partial != null && !partial.isEmpty()
                                && !partial.equals(lastPartial) && !s.cancelled) {
                            lastPartial = partial;
                            final Listener listener = s.listener;
                            final String live = partial;
                            main.post(() -> {
                                if (s.cancelled) return;
                                try { listener.onPartial(live); }
                                catch (Throwable t) { Log.w(TAG, "X-ASR partial listener failed", t); }
                            });
                        }
                    }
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
                    OnlineRecognizer r;
                    synchronized (lock) { r = recognizer; }
                    if (r == null) throw new IOException("X-ASR 模型已释放");
                    // The streaming encoder needs a little right context to
                    // emit the final characters. Feed one second of silence
                    // before finishing, matching the model's own export test.
                    s.stream.acceptWaveform(new float[SAMPLE_RATE], SAMPLE_RATE);
                    while (r.isReady(s.stream)) r.decode(s.stream);
                    s.stream.inputFinished();
                    while (r.isReady(s.stream)) r.decode(s.stream);
                    finalText = r.getResult(s.stream).getText().trim();
                    if (finalText.isEmpty()) finalText = lastPartial;
                }
            }
        } catch (Throwable t) {
            error = messageOf(t, "录音或 X-ASR 识别失败");
            Log.w(TAG, "X-ASR capture failed", t);
        } finally {
            if (recorder != null) {
                try { recorder.stop(); } catch (RuntimeException ignored) {}
                try { recorder.release(); } catch (RuntimeException ignored) {}
            }
        }
        if (s.cancelled) {
            synchronized (lock) { if (session == s) session = null; }
            try { s.stream.release(); } catch (Throwable ignored) {}
            return;
        }
        finishSession(s, error == null ? finalText : null, error);
    }

    private void finishSession(Session s, String result, String error) {
        synchronized (lock) {
            if (session == s) session = null;
            if (s.finished) return;
            s.finished = true;
        }
        try { s.stream.release(); } catch (Throwable ignored) {}
        final Listener listener = s.listener;
        final String text = result;
        final String problem = error;
        main.post(() -> {
            if (s.cancelled) return;
            try {
                if (problem != null) listener.onError(problem);
                else listener.onResult(text == null ? "" : text);
            } catch (Throwable t) {
                Log.w(TAG, "X-ASR listener failed", t);
            }
        });
    }

    private static String messageOf(Throwable t, String fallback) {
        String s = t == null ? null : t.getMessage();
        return s == null || s.isEmpty() ? fallback : s;
    }
}
