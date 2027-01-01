package com.local.qingyuime.model;

import android.content.Context;

import com.local.qingyuime.Prefs;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Download, extract, validate and delete optional on-device model files. */
public final class ModelStore {
    public interface Progress {
        void onProgress(String stage, int percent, long downloaded, long total);
    }

    public interface Cancel {
        boolean isCancelled();
    }

    public static final class CancelledException extends IOException {
        CancelledException() {
            super("已取消下载");
        }
    }

    private static final String BASE_DIR = "model_store";
    private static final String VOICE_DIR = "voice";
    private static final String TRANSLATION_DIR = "translation";
    private static final String PACK_DIR = "packs";
    private static final String DOWNLOAD_DIR = "downloads";
    private static final String COMPLETE = ".complete";

    private ModelStore() {
    }

    public static File baseDir(Context context) {
        return new File(context.getApplicationContext().getFilesDir(), BASE_DIR);
    }

    public static File voiceDir(Context context, OfflineModel model) {
        return new File(new File(baseDir(context), VOICE_DIR), model.id);
    }

    public static File translationDir(Context context, OfflineModel model) {
        return new File(new File(baseDir(context), TRANSLATION_DIR), model.id);
    }

    public static File packDir(Context context, OfflineModel model) {
        return new File(new File(baseDir(context), PACK_DIR), model.id);
    }

    public static File modelDir(Context context, OfflineModel model) {
        if (model.kind == OfflineModel.Kind.PACK) return packDir(context, model);
        if (model.kind == OfflineModel.Kind.VOICE) return voiceDir(context, model);
        return translationDir(context, model);
    }

    public static boolean isInstalled(Context context, OfflineModel model) {
        if (model.bundled) return true;
        File dir = modelDir(context, model);
        if (isFileListPack(model)) {
            // File-list packs (currently only tinyasr-base) have no zip and
            // therefore no .complete marker: every catalog file, at its exact
            // expected size, is the installation proof.
            for (OfflineModel.FileSpec spec : model.files) {
                File file = new File(dir, spec.relativePath);
                if (!file.isFile()) return false;
                if (spec.bytes > 0 && file.length() != spec.bytes) return false;
            }
            return true;
        }
        return new File(dir, COMPLETE).isFile();
    }

    /** A pack distributed as individual FileSpec downloads instead of one zip. */
    private static boolean isFileListPack(OfflineModel model) {
        return model != null && model.kind == OfflineModel.Kind.PACK
                && model.zipUrl == null && model.files != null && !model.files.isEmpty();
    }

    public static void delete(Context context, OfflineModel model) {
        if (model == null || model.bundled) return;
        deleteRecursively(modelDir(context, model));
    }

    public static void install(Context context, OfflineModel model, Progress progress)
            throws IOException {
        install(context, model, progress, null);
    }

    public static void install(Context context, OfflineModel model, Progress progress,
                               Cancel cancel) throws IOException {
        checkCancelled(cancel);
        if (model == null) throw new IOException("模型不存在");
        if (model.bundled) return;
        if (model.kind == OfflineModel.Kind.TRANSLATION || isFileListPack(model)) {
            installFiles(context, model, progress, cancel);
        } else {
            installZipModel(context, model, progress, cancel);
        }
    }

    private static void installZipModel(Context context, OfflineModel model, Progress progress,
                                       Cancel cancel)
            throws IOException {
        File downloads = new File(baseDir(context), DOWNLOAD_DIR);
        ensureDir(downloads);
        File zip = new File(downloads, model.id + ".zip.part");
        try {
            downloadWithFallback(new String[]{
                            resolvePackUrl(context, model.zipUrl),
                            resolvePackUrl(context, model.zipFallbackUrl)},
                    zip, 0L, model.bytes, "下载", progress, model.sha256, cancel);
            checkCancelled(cancel);
            if (progress != null) progress.onProgress("解压", 100, model.bytes, model.bytes);
            File parent = new File(baseDir(context),
                    model.kind == OfflineModel.Kind.PACK ? PACK_DIR : VOICE_DIR);
            ensureDir(parent);
            File target = new File(parent, model.id);
            File tmp = new File(parent, model.id + ".tmp");
            deleteRecursively(tmp);
            deleteRecursively(target);
            ensureDir(tmp);
            try {
                extractVoiceZip(zip, tmp, cancel);
                checkCancelled(cancel);
                writeComplete(tmp);
                moveDir(tmp, target);
            } finally {
                deleteRecursively(tmp);
            }
        } finally {
            zip.delete();
        }
    }

    private static void installFiles(Context context, OfflineModel model, Progress progress,
                                     Cancel cancel)
            throws IOException {
        File downloads = new File(baseDir(context), DOWNLOAD_DIR);
        ensureDir(downloads);
        File tmp = new File(downloads, model.id + ".tmp");
        deleteRecursively(tmp);
        ensureDir(tmp);
        long total = Math.max(1L, model.bytes);
        long downloaded = 0L;
        try {
            for (OfflineModel.FileSpec spec : model.files) {
                checkCancelled(cancel);
                File dest = new File(tmp, spec.relativePath);
                ensureDir(dest.getParentFile());
                downloadWithFallback(new String[]{spec.url, spec.fallbackUrl},
                        dest, downloaded, total, "下载", progress, null, cancel);
                downloaded += Math.max(1L, spec.bytes);
                if (progress != null) {
                    int pct = (int) Math.min(100L, downloaded * 100L / total);
                    progress.onProgress("下载", pct, downloaded, total);
                }
            }
            checkCancelled(cancel);
            writeComplete(tmp);
            File target = modelDir(context, model);
            deleteRecursively(target);
            moveDir(tmp, target);
        } finally {
            deleteRecursively(tmp);
        }
    }

    /** Resolve "pack:<filename>" against the user-configurable pack mirror. */
    private static String resolvePackUrl(Context context, String url) {
        if (url == null) return null;
        if (!url.startsWith("pack:")) return url;
        return Prefs.getModelPackBaseUrl(context) + url.substring("pack:".length());
    }

    private static String sha256(File file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new BufferedInputStream(new FileInputStream(file))) {
                byte[] buffer = new byte[1024 * 1024];
                int n;
                while ((n = in.read(buffer)) != -1) digest.update(buffer, 0, n);
            }
            StringBuilder out = new StringBuilder();
            for (byte b : digest.digest()) out.append(String.format("%02x", b & 0xff));
            return out.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException("SHA-256 不可用", e);
        }
    }

    private static void downloadWithFallback(String[] urls, File dest,
                                             long baseDownloaded, long total,
                                             String stage, Progress progress,
                                             String expectedSha256, Cancel cancel)
            throws IOException {
        IOException last = null;
        for (String url : urls) {
            checkCancelled(cancel);
            if (url == null || url.isEmpty()) continue;
            try {
                File parent = dest.getParentFile();
                if (parent != null) ensureDir(parent);
                downloadOne(url, dest, baseDownloaded, total, stage, progress, cancel);
                if (expectedSha256 != null && !expectedSha256.isEmpty()) {
                    String actual = sha256(dest);
                    if (!expectedSha256.equalsIgnoreCase(actual)) {
                        dest.delete();
                        throw new IOException("文件校验失败：" + url);
                    }
                }
                return;
            } catch (IOException e) {
                if (e instanceof CancelledException) throw e;
                checkCancelled(cancel);
                last = e;
                dest.delete();
            }
        }
        throw last == null ? new IOException("下载地址为空") : last;
    }

    private static void downloadOne(String urlText, File dest,
                                    long baseDownloaded, long total,
                                    String stage, Progress progress, Cancel cancel)
            throws IOException {
        HttpURLConnection connection = null;
        try {
            checkCancelled(cancel);
            connection = openFollowingRedirects(urlText);
            checkCancelled(cancel);
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + code + "：" + urlText);
            }
            long contentLength = connection.getContentLengthLong();
            long knownTotal = contentLength > 0 ? contentLength : Math.max(0L, total - baseDownloaded);
            long before = 0L;
            byte[] buffer = new byte[64 * 1024];
            try (InputStream in = new BufferedInputStream(connection.getInputStream());
                 OutputStream out = new BufferedOutputStream(new FileOutputStream(dest))) {
                int n;
                long lastReport = 0L;
                while ((n = in.read(buffer)) != -1) {
                    checkCancelled(cancel);
                    out.write(buffer, 0, n);
                    before += n;
                    long now = System.currentTimeMillis();
                    if (now - lastReport >= 250L) {
                        lastReport = now;
                        if (progress != null) {
                            long done = baseDownloaded + before;
                            int pct = total > 0 ? (int) Math.min(100L, done * 100L / total) : -1;
                            progress.onProgress(stage, pct, done, total);
                        }
                    }
                }
            }
            if (progress != null) {
                long done = baseDownloaded + before;
                int pct = total > 0 ? (int) Math.min(100L, done * 100L / total) : 100;
                progress.onProgress(stage, pct, done, total);
            }
            if (knownTotal > 0 && before < knownTotal && connection.getContentLengthLong() > 0) {
                throw new IOException("下载不完整：" + before + "/" + knownTotal + " 字节");
            }
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static HttpURLConnection openFollowingRedirects(String urlText) throws IOException {
        String current = urlText;
        for (int i = 0; i < 6; i++) {
            HttpURLConnection c = (HttpURLConnection) new URL(current).openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(20000);
            c.setReadTimeout(60000);
            c.setRequestProperty("User-Agent", "QingYuIME/4.0.0");
            c.setRequestProperty("Accept-Encoding", "identity");
            int code = c.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_PERM
                    || code == HttpURLConnection.HTTP_MOVED_TEMP
                    || code == HttpURLConnection.HTTP_SEE_OTHER
                    || code == 307 || code == 308) {
                String location = c.getHeaderField("Location");
                c.disconnect();
                if (location == null || location.isEmpty()) throw new IOException("重定向缺少地址");
                current = new URL(new URL(current), location).toString();
                continue;
            }
            return c;
        }
        throw new IOException("重定向次数过多");
    }

    private static void extractVoiceZip(File zip, File target, Cancel cancel) throws IOException {
        String stripPrefix = null;
        ZipInputStream in = new ZipInputStream(new BufferedInputStream(new FileInputStream(zip)));
        try {
            ZipEntry entry;
            boolean first = true;
            byte[] buffer = new byte[64 * 1024];
            while ((entry = in.getNextEntry()) != null) {
                checkCancelled(cancel);
                String name = entry.getName();
                if (first) {
                    first = false;
                    int slash = name.indexOf('/');
                    if (slash > 0) stripPrefix = name.substring(0, slash + 1);
                }
                if (stripPrefix != null && name.startsWith(stripPrefix)) {
                    name = name.substring(stripPrefix.length());
                }
                name = name.replace('\\', '/');
                if (name.isEmpty() || name.startsWith("__MACOSX/")
                        || name.equals(".DS_Store")) {
                    continue;
                }
                File outFile = new File(target, name);
                String canonicalTarget = target.getCanonicalPath();
                String canonicalOut = outFile.getCanonicalPath();
                if (!canonicalOut.startsWith(canonicalTarget + File.separator)) {
                    throw new IOException("压缩包路径不安全：" + entry.getName());
                }
                if (entry.isDirectory()) {
                    ensureDir(outFile);
                } else {
                    ensureDir(outFile.getParentFile());
                    try (OutputStream out = new BufferedOutputStream(
                            new FileOutputStream(outFile))) {
                        int n;
                        while ((n = in.read(buffer)) != -1) {
                            checkCancelled(cancel);
                            out.write(buffer, 0, n);
                        }
                    }
                }
            }
        } finally {
            in.close();
        }
    }

    private static void checkCancelled(Cancel cancel) throws CancelledException {
        if (cancel != null && cancel.isCancelled()) throw new CancelledException();
    }

    private static void writeComplete(File dir) throws IOException {
        ensureDir(dir);
        File marker = new File(dir, COMPLETE);
        try (FileOutputStream out = new FileOutputStream(marker)) {
            out.write("ok\n".getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void moveDir(File src, File dst) throws IOException {
        deleteRecursively(dst);
        if (src.renameTo(dst)) return;
        // Same filesystem normally supports rename; copy as a fallback.
        ensureDir(dst);
        copyDir(src, dst);
    }

    private static void copyDir(File src, File dst) throws IOException {
        File[] children = src.listFiles();
        if (children == null) return;
        for (File child : children) {
            File target = new File(dst, child.getName());
            if (child.isDirectory()) {
                ensureDir(target);
                copyDir(child, target);
            } else {
                try (InputStream in = new FileInputStream(child);
                     OutputStream out = new FileOutputStream(target)) {
                    byte[] buffer = new byte[64 * 1024];
                    int n;
                    while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                }
            }
        }
    }

    private static void ensureDir(File dir) throws IOException {
        if (dir == null) return;
        if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) {
            throw new IOException("无法创建目录：" + dir.getAbsolutePath());
        }
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) deleteRecursively(child);
            }
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }
}
