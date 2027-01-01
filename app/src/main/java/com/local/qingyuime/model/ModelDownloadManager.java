package com.local.qingyuime.model;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** A tiny app-scoped downloader for optional offline models. */
public final class ModelDownloadManager {
    public interface Listener {
        void onModelProgress(String modelId, String stage, int percent);

        void onModelFinished(String modelId, boolean success, String error);

        default void onModelCancelled(String modelId) {
        }
    }

    public static final class State {
        public final boolean busy;
        public final String stage;
        public final int percent;
        public final String error;

        State(boolean busy, String stage, int percent, String error) {
            this.busy = busy;
            this.stage = stage;
            this.percent = percent;
            this.error = error;
        }
    }

    private static ModelDownloadManager instance;

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Set<String> busy = new HashSet<>();
    private final Map<String, String> stages = new HashMap<>();
    private final Map<String, Integer> percents = new HashMap<>();
    private final Map<String, String> errors = new HashMap<>();
    private final Set<String> cancelRequests = new HashSet<>();
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();

    private ModelDownloadManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public static synchronized ModelDownloadManager get(Context context) {
        if (instance == null) instance = new ModelDownloadManager(context);
        return instance;
    }

    public void addListener(Listener listener) {
        if (listener != null) listeners.addIfAbsent(listener);
    }

    public void removeListener(Listener listener) {
        if (listener != null) listeners.remove(listener);
    }

    public synchronized boolean isBusy(String modelId) {
        return busy.contains(modelId);
    }

    public synchronized State getState(String modelId) {
        return new State(busy.contains(modelId), stages.get(modelId),
                percents.containsKey(modelId) ? percents.get(modelId) : 0,
                errors.get(modelId));
    }

    public void download(OfflineModel model) {
        if (model == null || model.bundled) return;
        synchronized (this) {
            if (busy.contains(model.id)) return;
            if (ModelStore.isInstalled(context, model)) return;
            busy.add(model.id);
            stages.put(model.id, "等待中");
            percents.put(model.id, 0);
            errors.remove(model.id);
            cancelRequests.remove(model.id);
        }
        notifyProgress(model.id, "等待中", 0);
        executor.execute(() -> runDownload(model));
    }

    /** Requests cancellation of a queued or active download. */
    public boolean cancel(String modelId) {
        if (modelId == null) return false;
        int percent = 0;
        synchronized (this) {
            if (!busy.contains(modelId)) return false;
            if (!cancelRequests.add(modelId)) return true;
            stages.put(modelId, "取消中");
            percent = percents.containsKey(modelId) ? percents.get(modelId) : 0;
        }
        notifyProgress(modelId, "取消中", percent);
        return true;
    }

    private boolean isCancelRequested(String modelId) {
        synchronized (this) {
            return cancelRequests.contains(modelId);
        }
    }

    private void cleanup(String modelId) {
        synchronized (this) {
            busy.remove(modelId);
            stages.remove(modelId);
            percents.remove(modelId);
            cancelRequests.remove(modelId);
        }
    }

    private void runDownload(OfflineModel model) {
        if (isCancelRequested(model.id)) {
            cleanup(model.id);
            notifyCancelled(model.id);
            return;
        }
        synchronized (this) {
            stages.put(model.id, "准备中");
        }
        try {
            ModelStore.install(context, model, (stage, percent, downloaded, total) -> {
                synchronized (ModelDownloadManager.this) {
                    if (cancelRequests.contains(model.id)) return;
                    stages.put(model.id, stage);
                    percents.put(model.id, Math.max(0, Math.min(100, percent)));
                }
                notifyProgress(model.id, stage, Math.max(0, Math.min(100, percent)));
            }, () -> isCancelRequested(model.id));
            cleanup(model.id);
            synchronized (this) {
                errors.remove(model.id);
            }
            notifyFinished(model.id, true, null);
        } catch (Throwable t) {
            boolean cancelled = isCancelRequested(model.id)
                    || t instanceof ModelStore.CancelledException;
            cleanup(model.id);
            if (cancelled) {
                notifyCancelled(model.id);
            } else {
                String message = t.getMessage();
                if (message == null || message.isEmpty()) message = t.getClass().getSimpleName();
                synchronized (this) {
                    errors.put(model.id, message);
                }
                notifyFinished(model.id, false, message);
            }
        }
    }

    private void notifyProgress(String modelId, String stage, int percent) {
        main.post(() -> {
            for (Listener l : listeners) l.onModelProgress(modelId, stage, percent);
        });
    }

    private void notifyFinished(String modelId, boolean success, String error) {
        main.post(() -> {
            for (Listener l : listeners) l.onModelFinished(modelId, success, error);
        });
    }

    private void notifyCancelled(String modelId) {
        main.post(() -> {
            for (Listener l : listeners) l.onModelCancelled(modelId);
        });
    }
}
