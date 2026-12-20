package com.local.qingyuime.offline.translation;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Small helpers for reading the UTF-8 JSON files shipped with an Opus-MT model.
 *
 * <p>Uses only {@code java.io} (no {@code java.nio.file}) so it works on Android API 24
 * where {@code java.nio.file} is not available. Parsing uses {@code org.json}, which
 * is part of the Android framework and is also available on desktop Java.</p>
 */
final class JsonIO {

    private JsonIO() {
    }

    static String readUtf8(File file) throws IOException {
        if (file == null) {
            throw new IOException("文件不存在");
        }
        if (!file.isFile()) {
            throw new IOException("文件不存在: " + file.getAbsolutePath());
        }
        FileInputStream in = new FileInputStream(file);
        try {
            long length = file.length();
            int initial = (int) Math.min(Math.max(length, 0L), 16L * 1024L * 1024L);
            ByteArrayOutputStream out = new ByteArrayOutputStream(initial);
            byte[] buffer = new byte[65536];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            try {
                in.close();
            } catch (IOException ignored) {
                // Nothing useful to do.
            }
        }
    }

    static JSONObject readObject(File file) throws IOException, JSONException {
        return new JSONObject(readUtf8(file));
    }
}
