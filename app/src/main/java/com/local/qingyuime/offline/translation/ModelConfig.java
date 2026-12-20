package com.local.qingyuime.offline.translation;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;

/**
 * Values from {@code config.json} optionally overlaid with {@code generation_config.json}.
 *
 * <p>The Marian/Opus-MT configs are shallow (numbers, strings, small arrays), so a flat
 * map is enough for the fields the engine needs.</p>
 */
final class ModelConfig {

    private final HashMap<String, Object> values = new HashMap<String, Object>();

    ModelConfig(File configFile) throws IOException, JSONException {
        load(configFile);
    }

    /** Loads an optional overlay file; missing files are ignored. */
    void loadOptional(File file) throws IOException, JSONException {
        if (file != null && file.isFile()) {
            load(file);
        }
    }

    private void load(File file) throws IOException, JSONException {
        JSONObject object = JsonIO.readObject(file);
        Iterator<String> keys = object.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            values.put(key, object.get(key));
        }
    }

    int getInt(String key, int defaultValue) {
        Object value = values.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt(((String) value).trim());
            } catch (NumberFormatException ignored) {
                // fall through to the default
            }
        }
        return defaultValue;
    }

    boolean getBoolean(String key, boolean defaultValue) {
        Object value = values.get(key);
        if (value instanceof Boolean) {
            return ((Boolean) value).booleanValue();
        }
        if (value instanceof String) {
            return Boolean.parseBoolean(((String) value).trim());
        }
        return defaultValue;
    }
}
