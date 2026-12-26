package com.local.qingyuime;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * On-device diagnostic records for voice input. Records are kept in the same
 * SharedPreferences file as other preferences, so the IME service and the
 * developer page (same process) read and write the same ring buffer.
 */
public final class VoiceDiagnostics {
    public static final String KEY_RECORDS = "voice_diagnostics";
    public static final int MAX_RECORDS = 30;
    public static final String RECORD_SEPARATOR = "\n\n";

    private VoiceDiagnostics() {
    }

    /** One timestamped record. Field values are kept on a single line. */
    public static final class Record {
        private final StringBuilder text = new StringBuilder();

        public Record(String title) {
            text.append('[')
                    .append(new SimpleDateFormat("MM-dd HH:mm:ss", Locale.US)
                            .format(new Date()))
                    .append("] ")
                    .append(title == null ? "" : title);
        }

        public Record field(String name, String value) {
            text.append('\n').append(name).append(": ").append(sanitize(value));
            return this;
        }

        public Record field(String name, int value) {
            return field(name, String.valueOf(value));
        }

        public Record field(String name, boolean value) {
            return field(name, value ? "是" : "否");
        }

        public String build() {
            return text.toString();
        }

        public void save(Context context) {
            VoiceDiagnostics.save(context, build());
        }
    }

    public static String sanitize(String value) {
        if (value == null || value.isEmpty()) return "(空)";
        String s = value.replace("\r", " ").replace("\n", "\\n");
        if (s.length() > 300) s = s.substring(0, 300) + "…";
        return s;
    }

    public static void save(Context context, String record) {
        if (context == null || record == null || record.isEmpty()) return;
        SharedPreferences sp = Prefs.shared(context);
        String old = sp.getString(KEY_RECORDS, "");
        String all = record
                + (old == null || old.isEmpty() ? "" : RECORD_SEPARATOR + old);
        String[] parts = all.split(RECORD_SEPARATOR);
        if (parts.length > MAX_RECORDS) {
            StringBuilder trimmed = new StringBuilder();
            for (int i = 0; i < MAX_RECORDS; i++) {
                if (i > 0) trimmed.append(RECORD_SEPARATOR);
                trimmed.append(parts[i]);
            }
            all = trimmed.toString();
        }
        sp.edit().putString(KEY_RECORDS, all).apply();
    }

    public static String load(Context context) {
        String value = Prefs.shared(context).getString(KEY_RECORDS, "");
        return value == null ? "" : value;
    }

    public static int count(Context context) {
        String value = load(context);
        if (value.isEmpty()) return 0;
        return value.split(RECORD_SEPARATOR).length;
    }

    public static void clear(Context context) {
        Prefs.shared(context).edit().remove(KEY_RECORDS).apply();
    }
}
