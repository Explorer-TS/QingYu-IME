package com.local.qingyuime;

import android.content.Context;
import android.content.SharedPreferences;

import com.local.qingyuime.ime.ChineseLayout;
import com.local.qingyuime.ime.UtilityAction;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Shared preferences shared by the setup Activity and the IME service. */
public final class Prefs {
    public static final String FILE = "qingyu_prefs";
    public static final String KEY_THEME = "theme_mode";
    public static final String KEY_HEIGHT = "height_percent";
    private static final String KEY_HEIGHT_SCALE_MIGRATED = "height_scale_135_migrated";
    public static final String KEY_FLOATING_SCALE = "floating_scale_percent";
    public static final int DEFAULT_FLOATING_SCALE = 96;
    public static final int MIN_FLOATING_SCALE = 60;
    public static final int MAX_FLOATING_SCALE = 100;
    public static final String KEY_LANDSCAPE_HEIGHT = "landscape_height_percent";
    public static final String KEY_UTILITY_LEFT = "utility_left";
    public static final String KEY_UTILITY_RIGHT = "utility_right";
    public static final String[] KEY_UTILITY_SLOTS = {
            "utility_slot_1", "utility_slot_2", "utility_slot_3", "utility_slot_4"
    };
    private static final UtilityAction[] DEFAULT_UTILITY_SLOTS = {
            UtilityAction.SWITCH_IME, UtilityAction.TRANSLATE,
            UtilityAction.SETTINGS, UtilityAction.CLIPBOARD
    };
    public static final String[] KEY_TOP_UTILITY_SLOTS = {
            "top_utility_slot_1", "top_utility_slot_2", "top_utility_slot_3",
            "top_utility_slot_4", "top_utility_slot_5", "top_utility_slot_6"
    };
    private static final UtilityAction[] DEFAULT_TOP_UTILITY_SLOTS = {
            UtilityAction.EMOJI, UtilityAction.COPY, UtilityAction.PASTE,
            UtilityAction.FLOATING, UtilityAction.UNDO, UtilityAction.HIDE_KEYBOARD
    };
    public static final String KEY_VOICE_LANGUAGE = "voice_language";
    public static final String KEY_CUSTOM_EMAILS = "custom_emails";
    public static final String KEY_CUSTOM_WORDS = "custom_words";
    public static final String KEY_INPUT_MODE_ORDER = "input_mode_order";
    private static final String KEY_INPUT_MODE_WUBI_MIGRATED = "input_mode_wubi_migrated";
    private static final String KEY_INPUT_MODE_SHAPE_MIGRATED = "input_mode_shape_migrated";
    private static final String KEY_INPUT_MODE_MORSE_MIGRATED = "input_mode_morse_migrated";
    public static final String KEY_VOICE_TIER = "voice_model_tier";
    public static final String KEY_HANDWRITING_MODEL = "handwriting_model";
    public static final String HANDWRITING_OCHWPRO = "ochwpro";
    public static final String HANDWRITING_LEGACY = "handwritten";
    public static final String DEFAULT_HANDWRITING_MODEL = HANDWRITING_LEGACY;
    public static final String KEY_VOICE_ENGINE = "voice_engine";
    public static final String VOICE_ENGINE_SENSEVOICE = "sensevoice";
    public static final String VOICE_ENGINE_XASR = "xasr";
    public static final String VOICE_ENGINE_TINYASR = "tinyasr";
    public static final String KEY_IME_LM_ENABLED = "ime_lm_enabled";
    public static final String KEY_IME_LM_MODEL = "ime_lm_model";
    public static final String IME_LM_MODEL_4M = "4m";
    public static final String IME_LM_MODEL_8M = "8m";
    public static final String KEY_VOICE_AUTO_PUNCTUATION = "voice_auto_punctuation";
    private static final String KEY_VOICE_AUTO_PUNCTUATION_MIGRATED =
            "voice_auto_punctuation_default_off_migrated";
    private static final String KEY_SMART_PUNCTUATION_VOICE = "smart_punctuation_voice";
    private static final String KEY_SMART_PUNCTUATION_SYMBOLS = "smart_punctuation_symbols";
    private static final String KEY_SMART_PUNCTUATION_SYMBOLS_MIGRATED =
            "smart_punctuation_symbols_migrated";
    private static final String KEY_SMART_PUNCTUATION_TITLES = "smart_punctuation_titles";
    private static final String KEY_SMART_PUNCTUATION_COLON = "smart_punctuation_colon";
    private static final String KEY_SMART_PUNCTUATION_QUOTES = "smart_punctuation_quotes";
    private static final String KEY_SMART_PUNCTUATION_ELLIPSIS = "smart_punctuation_ellipsis";
    public static final String KEY_CUSTOM_TITLES = "custom_titles";
    public static final String KEY_MODEL_PACK_BASE_URL = "model_pack_base_url";
    public static final String DEFAULT_MODEL_PACK_BASE_URL =
            "https://github.com/Explorer-TS/QingYu-IME/releases/download/v4.0.0/";
    private static final String KEY_VOICE_PACK_PROMPT_SHOWN = "voice_pack_prompt_shown";
    private static final String KEY_ONBOARDING_SHOWN = "onboarding_shown";
    private static final String KEY_CLIPBOARD_PASTE_HINT = "clipboard_paste_hint";
    private static final String KEY_SWIPE_DOWN_HIDE = "swipe_down_hide";
    private static final String KEY_DELETE_SWIPE_UP = "delete_swipe_up";
    private static final String KEY_DELETE_SWIPE_UP_ALL = "delete_swipe_up_all";

    public static final String[] VOICE_LANGUAGES = {
            "跟随键盘", "中文", "English", "自动（中/英）",
            "한국어", "日本語", "Русский", "Français", "Deutsch", "Español"
    };
    public static final String[] VOICE_LANGUAGE_CODES = {
            "", "zh-CN", "en-US", "auto",
            "ko-KR", "ja-JP", "ru-RU", "fr-FR", "de-DE", "es-ES"
    };
    public static final String[] VOICE_TIER_LABELS = {
            "小模型", "中模型", "大模型"
    };

    /** Chinese input modes available to the mode-switch key. */
    public static final ChineseLayout[] INPUT_MODES = {
            ChineseLayout.QWERTY, ChineseLayout.T9, ChineseLayout.FOURTEEN,
            ChineseLayout.WUBI, ChineseLayout.CANGJIE, ChineseLayout.STROKE,
            ChineseLayout.MORSE, ChineseLayout.HANDWRITING
    };
    public static final String[] INPUT_MODE_LABELS = {
            "中文拼音", "9键", "14键", "五笔", "仓颉", "笔画", "摩斯", "手写"
    };
    private static final ChineseLayout[] DEFAULT_INPUT_MODE_ORDER = INPUT_MODES;

    public static final int THEME_SYSTEM = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;

    public static final int MIN_HEIGHT = 60;
    public static final int MAX_HEIGHT = 150;
    public static final int MIN_LANDSCAPE_HEIGHT = 80;
    public static final int MAX_LANDSCAPE_HEIGHT = 120;
    public static final int HEIGHT_STEP = 5;
    public static final int DEFAULT_HEIGHT = 100;
    public static final int DEFAULT_LANDSCAPE_HEIGHT = 100;
    /** New 100% equals the previous 135% portrait / 95% landscape height. */
    public static final float PORTRAIT_HEIGHT_BASE = 1.35f;
    public static final float LANDSCAPE_HEIGHT_BASE = 0.95f;

    private Prefs() {
    }

    public static SharedPreferences shared(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** Ordered, de-duplicated modes used by the cycle-switch action. */
    public static List<ChineseLayout> getInputModeOrder(Context context) {
        List<ChineseLayout> out = new ArrayList<>();
        android.content.SharedPreferences sp = shared(context);
        String raw = sp.getString(KEY_INPUT_MODE_ORDER, "");
        if (raw != null && !raw.isEmpty()) {
            for (String part : raw.split(",")) {
                ChineseLayout mode = parseInputMode(part.trim());
                if (mode != null && !out.contains(mode)) out.add(mode);
            }
        }
        if (out.isEmpty()) {
            for (ChineseLayout mode : DEFAULT_INPUT_MODE_ORDER) out.add(mode);
        } else if (out.size() == 4
                && out.contains(ChineseLayout.QWERTY)
                && out.contains(ChineseLayout.T9)
                && out.contains(ChineseLayout.FOURTEEN)
                && out.contains(ChineseLayout.HANDWRITING)
                && !out.contains(ChineseLayout.WUBI)) {
            // Older builds could persist the pre-Wubi default order; restore
            // Wubi so the default switch cycle reaches all five input modes.
            out.add(out.indexOf(ChineseLayout.HANDWRITING), ChineseLayout.WUBI);
        }
        if (!sp.getBoolean(KEY_INPUT_MODE_WUBI_MIGRATED, false)) {
            // One-time repair for older settings that may have lost Wubi.
            if (!out.contains(ChineseLayout.WUBI)) {
                int hand = out.indexOf(ChineseLayout.HANDWRITING);
                if (hand >= 0) out.add(hand, ChineseLayout.WUBI);
                else out.add(ChineseLayout.WUBI);
            }
            sp.edit().putBoolean(KEY_INPUT_MODE_WUBI_MIGRATED, true).apply();
        }
        if (!sp.getBoolean(KEY_INPUT_MODE_SHAPE_MIGRATED, false)) {
            // Upgrades from 4.2 and earlier gain the two shape-based modes
            // once; users can still disable or reorder them in Settings.
            for (ChineseLayout mode : new ChineseLayout[]{
                    ChineseLayout.CANGJIE, ChineseLayout.STROKE}) {
                if (!out.contains(mode)) {
                    int hand = out.indexOf(ChineseLayout.HANDWRITING);
                    if (hand >= 0) out.add(hand, mode);
                    else out.add(mode);
                }
            }
            sp.edit().putBoolean(KEY_INPUT_MODE_SHAPE_MIGRATED, true).apply();
        }
        if (!sp.getBoolean(KEY_INPUT_MODE_MORSE_MIGRATED, false)) {
            if (!out.contains(ChineseLayout.MORSE)) {
                int hand = out.indexOf(ChineseLayout.HANDWRITING);
                if (hand >= 0) out.add(hand, ChineseLayout.MORSE);
                else out.add(ChineseLayout.MORSE);
            }
            sp.edit().putBoolean(KEY_INPUT_MODE_MORSE_MIGRATED, true).apply();
        }
        return out;
    }

    public static void setInputModeOrder(Context context, String raw) {
        List<ChineseLayout> out = new ArrayList<>();
        if (raw != null) {
            for (String line : raw.split("[\\n,，;；]+")) {
                ChineseLayout mode = parseInputMode(line.trim());
                if (mode != null && !out.contains(mode)) out.add(mode);
            }
        }
        if (out.isEmpty()) {
            for (ChineseLayout mode : DEFAULT_INPUT_MODE_ORDER) out.add(mode);
        }
        StringBuilder b = new StringBuilder();
        for (ChineseLayout mode : out) {
            if (b.length() > 0) b.append(',');
            b.append(mode.name());
        }
        shared(context).edit().putString(KEY_INPUT_MODE_ORDER, b.toString()).apply();
    }

    public static String inputModeLabel(ChineseLayout mode) {
        if (mode == null) return "";
        for (int i = 0; i < INPUT_MODES.length; i++) {
            if (INPUT_MODES[i] == mode) return INPUT_MODE_LABELS[i];
        }
        return mode.name();
    }

    private static ChineseLayout parseInputMode(String value) {
        if (value == null || value.isEmpty()) return null;
        for (int i = 0; i < INPUT_MODES.length; i++) {
            if (INPUT_MODE_LABELS[i].equals(value)
                    || INPUT_MODES[i].name().equalsIgnoreCase(value)) {
                return INPUT_MODES[i];
            }
        }
        if ("26".equals(value) || "26键".equals(value) || "拼音".equals(value)) {
            return ChineseLayout.QWERTY;
        }
        if ("9".equals(value) || "九键".equals(value)) return ChineseLayout.T9;
        if ("14".equals(value)) return ChineseLayout.FOURTEEN;
        if ("5笔".equals(value) || "wubi".equalsIgnoreCase(value)) return ChineseLayout.WUBI;
        if ("cangjie".equalsIgnoreCase(value)) return ChineseLayout.CANGJIE;
        if ("stroke".equalsIgnoreCase(value) || "bihua".equalsIgnoreCase(value)) {
            return ChineseLayout.STROKE;
        }
        if ("morse".equalsIgnoreCase(value) || "摩斯电码".equals(value)) {
            return ChineseLayout.MORSE;
        }
        return null;
    }

    public static int getThemeMode(Context context) {
        int mode = shared(context).getInt(KEY_THEME, THEME_SYSTEM);
        if (mode < THEME_SYSTEM || mode > THEME_DARK) mode = THEME_SYSTEM;
        return mode;
    }

    public static void setThemeMode(Context context, int mode) {
        if (mode < THEME_SYSTEM || mode > THEME_DARK) return;
        shared(context).edit().putInt(KEY_THEME, mode).apply();
    }

    /** User-defined email addresses or domains, one per line as entered. */
    public static List<String> getCustomEmails(Context context) {
        return splitEntries(shared(context).getString(KEY_CUSTOM_EMAILS, ""));
    }

    public static void setCustomEmails(Context context, String raw) {
        shared(context).edit()
                .putString(KEY_CUSTOM_EMAILS, joinEntries(splitEntries(raw), true))
                .apply();
    }

    /** User-defined words or phrases, one per line as entered. */
    public static List<String> getCustomWords(Context context) {
        return splitEntries(shared(context).getString(KEY_CUSTOM_WORDS, ""));
    }

    public static void setCustomWords(Context context, String raw) {
        shared(context).edit()
                .putString(KEY_CUSTOM_WORDS, joinEntries(splitEntries(raw), false))
                .apply();
    }

    private static List<String> splitEntries(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null) return out;
        for (String line : raw.split("\n")) {
            String value = line.trim();
            if (!value.isEmpty() && !out.contains(value)) out.add(value);
        }
        return out;
    }

    private static String joinEntries(List<String> entries, boolean splitCommas) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        if (entries != null) {
            for (String entry : entries) {
                if (entry == null) continue;
                String value = entry.trim();
                if (value.isEmpty()) continue;
                if (splitCommas) {
                    for (String part : value.split("[,，;；]")) {
                        String item = part.trim();
                        if (!item.isEmpty()) out.add(item);
                    }
                } else {
                    out.add(value);
                }
            }
        }
        StringBuilder b = new StringBuilder();
        for (String entry : out) {
            if (b.length() > 0) b.append('\n');
            b.append(entry);
        }
        return b.toString();
    }

    public static boolean isDark(Context context) {
        int mode = getThemeMode(context);
        if (mode == THEME_LIGHT) return false;
        if (mode == THEME_DARK) return true;
        return UiPalette.isSystemDark(context);
    }

    public static String themeLabel(Context context) {
        switch (getThemeMode(context)) {
            case THEME_LIGHT:
                return "浅色";
            case THEME_DARK:
                return "深色";
            default:
                return "跟随系统";
        }
    }

    public static int getHeightPercent(Context context) {
        return getHeightPercent(context, false);
    }

    private static void ensureHeightScaleMigrated(Context context) {
        SharedPreferences sp = shared(context);
        if (sp.getBoolean(KEY_HEIGHT_SCALE_MIGRATED, false)) return;
        boolean hasPortrait = sp.contains(KEY_HEIGHT);
        boolean hasLandscape = sp.contains(KEY_LANDSCAPE_HEIGHT);
        int oldPortrait = sp.getInt(KEY_HEIGHT, DEFAULT_HEIGHT);
        int oldLandscape = sp.getInt(KEY_LANDSCAPE_HEIGHT, DEFAULT_LANDSCAPE_HEIGHT);
        int newPortrait = hasPortrait
                ? Math.round(oldPortrait / PORTRAIT_HEIGHT_BASE) : DEFAULT_HEIGHT;
        int newLandscape = hasLandscape
                ? Math.round(oldLandscape / LANDSCAPE_HEIGHT_BASE) : DEFAULT_LANDSCAPE_HEIGHT;
        newPortrait = Math.max(MIN_HEIGHT, Math.min(MAX_HEIGHT, newPortrait));
        newLandscape = Math.max(MIN_LANDSCAPE_HEIGHT,
                Math.min(MAX_LANDSCAPE_HEIGHT, newLandscape));
        sp.edit()
                .putInt(KEY_HEIGHT, newPortrait)
                .putInt(KEY_LANDSCAPE_HEIGHT, newLandscape)
                .putBoolean(KEY_HEIGHT_SCALE_MIGRATED, true)
                .apply();
    }

    public static int minHeight(boolean landscape) {
        return landscape ? MIN_LANDSCAPE_HEIGHT : MIN_HEIGHT;
    }

    public static int maxHeight(boolean landscape) {
        return landscape ? MAX_LANDSCAPE_HEIGHT : MAX_HEIGHT;
    }

    public static float heightScaleForPercent(int percent, boolean landscape) {
        int min = minHeight(landscape);
        int max = maxHeight(landscape);
        if (percent < min) percent = min;
        if (percent > max) percent = max;
        return percent / 100f * (landscape ? LANDSCAPE_HEIGHT_BASE : PORTRAIT_HEIGHT_BASE);
    }

    public static float heightScale(Context context, boolean landscape) {
        return heightScaleForPercent(getHeightPercent(context, landscape), landscape);
    }

    public static int getHeightPercent(Context context, boolean landscape) {
        ensureHeightScaleMigrated(context);
        String key = landscape ? KEY_LANDSCAPE_HEIGHT : KEY_HEIGHT;
        int fallback = landscape ? DEFAULT_LANDSCAPE_HEIGHT : DEFAULT_HEIGHT;
        int value = shared(context).getInt(key, fallback);
        int min = minHeight(landscape);
        int max = maxHeight(landscape);
        if (value < min) value = min;
        if (value > max) value = max;
        return value;
    }

    public static void setHeightPercent(Context context, int percent) {
        setHeightPercent(context, percent, false);
    }

    public static void setHeightPercent(Context context, int percent, boolean landscape) {
        ensureHeightScaleMigrated(context);
        int min = minHeight(landscape);
        int max = maxHeight(landscape);
        if (percent < min) percent = min;
        if (percent > max) percent = max;
        shared(context).edit()
                .putInt(landscape ? KEY_LANDSCAPE_HEIGHT : KEY_HEIGHT, percent)
                .apply();
    }

    public static int getFloatingScalePercent(Context context) {
        int value = shared(context).getInt(KEY_FLOATING_SCALE, DEFAULT_FLOATING_SCALE);
        if (value < MIN_FLOATING_SCALE) value = MIN_FLOATING_SCALE;
        if (value > MAX_FLOATING_SCALE) value = MAX_FLOATING_SCALE;
        return value;
    }

    public static String getHandwritingModel(Context context) {
        String value = shared(context).getString(
                KEY_HANDWRITING_MODEL, DEFAULT_HANDWRITING_MODEL);
        if (HANDWRITING_LEGACY.equals(value)) return HANDWRITING_LEGACY;
        return HANDWRITING_OCHWPRO;
    }

    public static void setHandwritingModel(Context context, String model) {
        shared(context).edit()
                .putString(KEY_HANDWRITING_MODEL,
                        HANDWRITING_LEGACY.equals(model)
                                ? HANDWRITING_LEGACY : HANDWRITING_OCHWPRO)
                .apply();
    }

    public static String handwritingModelLabel(Context context) {
        return HANDWRITING_LEGACY.equals(getHandwritingModel(context))
                ? "Handwritten（旧 NCNN，3755 字）"
                : "ochwpro（新 ONNX，7356 字）";
    }

    public static String getVoiceEngine(Context context) {
        String value = shared(context).getString(
                KEY_VOICE_ENGINE, VOICE_ENGINE_XASR);
        if (VOICE_ENGINE_SENSEVOICE.equals(value)) return VOICE_ENGINE_SENSEVOICE;
        if (VOICE_ENGINE_TINYASR.equals(value)) return VOICE_ENGINE_TINYASR;
        // xasr, missing and any unknown legacy value fall back to the default.
        return VOICE_ENGINE_XASR;
    }

    public static void setVoiceEngine(Context context, String engine) {
        String value;
        if (VOICE_ENGINE_SENSEVOICE.equals(engine)) {
            value = VOICE_ENGINE_SENSEVOICE;
        } else if (VOICE_ENGINE_TINYASR.equals(engine)) {
            value = VOICE_ENGINE_TINYASR;
        } else {
            value = VOICE_ENGINE_XASR;
        }
        shared(context).edit().putString(KEY_VOICE_ENGINE, value).apply();
    }

    public static String voiceEngineLabel(Context context) {
        String engine = getVoiceEngine(context);
        if (VOICE_ENGINE_SENSEVOICE.equals(engine)) return "SenseVoice";
        if (VOICE_ENGINE_TINYASR.equals(engine)) return "TinyASR（中/英轻量）";
        return "X-ASR（480ms 流式，中英标点）";
    }

    public static boolean isImeLmEnabled(Context context) {
        return shared(context).getBoolean(KEY_IME_LM_ENABLED, true);
    }

    /** Candidate reranker model: 4M (default) or 8M. */
    public static String getImeLmModel(Context context) {
        String model = shared(context).getString(KEY_IME_LM_MODEL, IME_LM_MODEL_4M);
        return IME_LM_MODEL_8M.equalsIgnoreCase(model)
                ? IME_LM_MODEL_8M : IME_LM_MODEL_4M;
    }

    public static void setImeLmModel(Context context, String model) {
        shared(context).edit().putString(KEY_IME_LM_MODEL,
                IME_LM_MODEL_8M.equalsIgnoreCase(model)
                        ? IME_LM_MODEL_8M : IME_LM_MODEL_4M).apply();
    }

    public static String imeLmModelLabel(Context context) {
        return IME_LM_MODEL_8M.equals(getImeLmModel(context)) ? "8M" : "4M";
    }

    /** Label shown in developer mode: 关 / 4M / 8M. */
    public static String imeLmSelectionLabel(Context context) {
        return isImeLmEnabled(context) ? imeLmModelLabel(context) : "关";
    }

    /** One preference write so the service never sees an enabled/model mismatch. */
    public static void setImeLmChoice(Context context, boolean enabled, String model) {
        shared(context).edit()
                .putBoolean(KEY_IME_LM_ENABLED, enabled)
                .putString(KEY_IME_LM_MODEL,
                        IME_LM_MODEL_8M.equalsIgnoreCase(model)
                                ? IME_LM_MODEL_8M : IME_LM_MODEL_4M)
                .apply();
    }

    /**
     * Base URL for downloadable core model packs. A developer/mirror override
     * is kept in preferences so one APK can use GitHub or a local mirror.
     */
    public static String getModelPackBaseUrl(Context context) {
        String value = shared(context).getString(KEY_MODEL_PACK_BASE_URL,
                DEFAULT_MODEL_PACK_BASE_URL);
        if (value == null || value.trim().isEmpty()) {
            return DEFAULT_MODEL_PACK_BASE_URL;
        }
        value = value.trim();
        return value.endsWith("/") ? value : value + "/";
    }

    public static void setModelPackBaseUrl(Context context, String url) {
        if (url == null || url.trim().isEmpty()) {
            shared(context).edit().remove(KEY_MODEL_PACK_BASE_URL).apply();
            return;
        }
        String value = url.trim();
        if (!value.endsWith("/")) value += "/";
        shared(context).edit().putString(KEY_MODEL_PACK_BASE_URL, value).apply();
    }

    public static boolean isVoicePackPromptShown(Context context) {
        return shared(context).getBoolean(KEY_VOICE_PACK_PROMPT_SHOWN, false);
    }

    public static void setVoicePackPromptShown(Context context, boolean shown) {
        shared(context).edit().putBoolean(KEY_VOICE_PACK_PROMPT_SHOWN, shown).apply();
    }

    public static boolean isOnboardingShown(Context context) {
        return shared(context).getBoolean(KEY_ONBOARDING_SHOWN, false);
    }

    public static void setOnboardingShown(Context context, boolean shown) {
        shared(context).edit().putBoolean(KEY_ONBOARDING_SHOWN, shown).apply();
    }

    /** Whether a copy should offer the one-shot paste suggestion in the top strip. */
    public static boolean isClipboardPasteHintEnabled(Context context) {
        return shared(context).getBoolean(KEY_CLIPBOARD_PASTE_HINT, true);
    }

    public static void setClipboardPasteHintEnabled(Context context, boolean enabled) {
        shared(context).edit().putBoolean(KEY_CLIPBOARD_PASTE_HINT, enabled).apply();
    }

    /** Swipe any key downward to hide the keyboard; enabled by default. */
    public static boolean isSwipeDownHideEnabled(Context context) {
        return shared(context).getBoolean(KEY_SWIPE_DOWN_HIDE, true);
    }

    public static void setSwipeDownHideEnabled(Context context, boolean enabled) {
        shared(context).edit().putBoolean(KEY_SWIPE_DOWN_HIDE, enabled).apply();
    }

    /** Hold the delete key and swipe up to delete text; enabled by default. */
    public static boolean isDeleteSwipeUpEnabled(Context context) {
        return shared(context).getBoolean(KEY_DELETE_SWIPE_UP, true);
    }

    public static void setDeleteSwipeUpEnabled(Context context, boolean enabled) {
        shared(context).edit().putBoolean(KEY_DELETE_SWIPE_UP, enabled).apply();
    }

    /** Delete-up scope: false deletes before the caret (default), true deletes the whole field. */
    public static boolean isDeleteSwipeUpAllEnabled(Context context) {
        return shared(context).getBoolean(KEY_DELETE_SWIPE_UP_ALL, false);
    }

    public static void setDeleteSwipeUpAllEnabled(Context context, boolean all) {
        shared(context).edit().putBoolean(KEY_DELETE_SWIPE_UP_ALL, all).apply();
    }

    public static void setImeLmEnabled(Context context, boolean enabled) {
        shared(context).edit().putBoolean(KEY_IME_LM_ENABLED, enabled).apply();
    }

    public static boolean isVoiceAutoPunctuationEnabled(Context context) {
        android.content.SharedPreferences sp = shared(context);
        if (!sp.contains(KEY_VOICE_AUTO_PUNCTUATION_MIGRATED)) {
            // 3.36.18: switch is now default-off; reset the old stored value
            // once so upgrading from the old default-on build starts off.
            sp.edit()
                    .putBoolean(KEY_VOICE_AUTO_PUNCTUATION, false)
                    .putBoolean(KEY_VOICE_AUTO_PUNCTUATION_MIGRATED, true)
                    .apply();
        }
        return sp.getBoolean(KEY_VOICE_AUTO_PUNCTUATION, false);
    }

    public static void setVoiceAutoPunctuationEnabled(Context context, boolean enabled) {
        shared(context).edit().putBoolean(KEY_VOICE_AUTO_PUNCTUATION, enabled).apply();
    }

    /**
     * “智能标点”总开关沿用原来的语音自动标点存储键，升级后无需迁移；
     * 两个子项只有在总开关开启后才生效。
     */
    public static boolean isSmartPunctuationEnabled(Context context) {
        return isVoiceAutoPunctuationEnabled(context);
    }

    public static void setSmartPunctuationEnabled(Context context, boolean enabled) {
        setVoiceAutoPunctuationEnabled(context, enabled);
    }

    /** 语音输入后的标点识别（模型补标点、句末判断等），默认开。 */
    public static boolean isSmartPunctuationVoiceEnabled(Context context) {
        return shared(context).getBoolean(KEY_SMART_PUNCTUATION_VOICE, true);
    }

    public static void setSmartPunctuationVoiceEnabled(Context context, boolean enabled) {
        shared(context).edit().putBoolean(KEY_SMART_PUNCTUATION_VOICE, enabled).apply();
    }

    /** 其他标点符号的自动识别（书名号、引号等），默认开。 */
    public static boolean isSmartPunctuationSymbolsEnabled(Context context) {
        return shared(context).getBoolean(KEY_SMART_PUNCTUATION_SYMBOLS, true);
    }

    public static void setSmartPunctuationSymbolsEnabled(Context context, boolean enabled) {
        shared(context).edit().putBoolean(KEY_SMART_PUNCTUATION_SYMBOLS, enabled).apply();
    }

    private static void ensureSmartPunctuationSymbolsMigrated(Context context) {
        android.content.SharedPreferences sp = shared(context);
        if (sp.contains(KEY_SMART_PUNCTUATION_SYMBOLS_MIGRATED)) return;
        boolean legacy = sp.getBoolean(KEY_SMART_PUNCTUATION_SYMBOLS, true);
        sp.edit()
                .putBoolean(KEY_SMART_PUNCTUATION_TITLES, legacy)
                .putBoolean(KEY_SMART_PUNCTUATION_COLON, legacy)
                .putBoolean(KEY_SMART_PUNCTUATION_QUOTES, legacy)
                .putBoolean(KEY_SMART_PUNCTUATION_ELLIPSIS, legacy)
                .putBoolean(KEY_SMART_PUNCTUATION_SYMBOLS_MIGRATED, true)
                .apply();
    }

    public static boolean isSmartPunctuationTitlesEnabled(Context context) {
        ensureSmartPunctuationSymbolsMigrated(context);
        return shared(context).getBoolean(KEY_SMART_PUNCTUATION_TITLES, true);
    }

    public static void setSmartPunctuationTitlesEnabled(Context context, boolean enabled) {
        shared(context).edit().putBoolean(KEY_SMART_PUNCTUATION_TITLES, enabled).apply();
    }

    public static boolean isSmartPunctuationColonEnabled(Context context) {
        ensureSmartPunctuationSymbolsMigrated(context);
        return shared(context).getBoolean(KEY_SMART_PUNCTUATION_COLON, true);
    }

    public static void setSmartPunctuationColonEnabled(Context context, boolean enabled) {
        shared(context).edit().putBoolean(KEY_SMART_PUNCTUATION_COLON, enabled).apply();
    }

    public static boolean isSmartPunctuationQuotesEnabled(Context context) {
        ensureSmartPunctuationSymbolsMigrated(context);
        return shared(context).getBoolean(KEY_SMART_PUNCTUATION_QUOTES, true);
    }

    public static void setSmartPunctuationQuotesEnabled(Context context, boolean enabled) {
        shared(context).edit().putBoolean(KEY_SMART_PUNCTUATION_QUOTES, enabled).apply();
    }

    public static boolean isSmartPunctuationEllipsisEnabled(Context context) {
        ensureSmartPunctuationSymbolsMigrated(context);
        return shared(context).getBoolean(KEY_SMART_PUNCTUATION_ELLIPSIS, true);
    }

    public static void setSmartPunctuationEllipsisEnabled(Context context, boolean enabled) {
        shared(context).edit().putBoolean(KEY_SMART_PUNCTUATION_ELLIPSIS, enabled).apply();
    }

    /** Titles learned from manually typed 《…》 pairs, newest first. */
    public static List<String> getCustomTitles(Context context) {
        return splitEntries(shared(context).getString(KEY_CUSTOM_TITLES, ""));
    }

    public static boolean addCustomTitle(Context context, String raw) {
        String title = normalizeCustomTitle(raw);
        if (title.isEmpty()) return false;
        List<String> titles = new ArrayList<>(getCustomTitles(context));
        titles.remove(title);
        titles.add(0, title);
        if (titles.size() > 500) {
            titles = new ArrayList<>(titles.subList(0, 500));
        }
        shared(context).edit()
                .putString(KEY_CUSTOM_TITLES, joinEntries(titles, false))
                .apply();
        return true;
    }

    private static String normalizeCustomTitle(String raw) {
        if (raw == null) return "";
        String title = raw.trim();
        if (title.length() < 2 || title.length() > 40) return "";
        for (int i = 0; i < title.length(); i++) {
            char c = title.charAt(i);
            if (c == '《' || c == '》' || c == '\n' || c == '\r' || c == '\t') {
                return "";
            }
        }
        boolean hasContent = false;
        for (int i = 0; i < title.length(); ) {
            int cp = title.codePointAt(i);
            i += Character.charCount(cp);
            int type = Character.getType(cp);
            if (Character.isLetterOrDigit(cp) || type == Character.LETTER_NUMBER
                    || type == Character.OTHER_NUMBER) {
                hasContent = true;
                break;
            }
        }
        return hasContent ? title : "";
    }

    public static void setFloatingScalePercent(Context context, int percent) {
        if (percent < MIN_FLOATING_SCALE) percent = MIN_FLOATING_SCALE;
        if (percent > MAX_FLOATING_SCALE) percent = MAX_FLOATING_SCALE;
        shared(context).edit().putInt(KEY_FLOATING_SCALE, percent).apply();
    }

    public static UtilityAction getUtilityAction(Context context, String key,
                                                 UtilityAction fallback) {
        String name = shared(context).getString(key, fallback.name());
        try {
            return UtilityAction.valueOf(name);
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    public static UtilityAction getLeftUtilityAction(Context context) {
        return getUtilityAction(context, KEY_UTILITY_LEFT, UtilityAction.SWITCH_IME);
    }

    public static UtilityAction getRightUtilityAction(Context context) {
        return getUtilityAction(context, KEY_UTILITY_RIGHT, UtilityAction.CLIPBOARD);
    }

    public static void setUtilityAction(Context context, String key, UtilityAction action) {
        shared(context).edit().putString(key, action.name()).apply();
    }

    public static void swapUtilityActions(Context context) {
        UtilityAction left = getLeftUtilityAction(context);
        UtilityAction right = getRightUtilityAction(context);
        shared(context).edit()
                .putString(KEY_UTILITY_LEFT, right.name())
                .putString(KEY_UTILITY_RIGHT, left.name())
                .apply();
    }

    /** Four bottom function slots, ordered left to right around the cursor pad. */
    public static UtilityAction getUtilitySlot(Context context, int index) {
        if (index < 0 || index >= KEY_UTILITY_SLOTS.length) return UtilityAction.SWITCH_IME;
        SharedPreferences sp = shared(context);
        if (sp.contains(KEY_UTILITY_SLOTS[index])) {
            return getUtilityAction(context, KEY_UTILITY_SLOTS[index],
                    DEFAULT_UTILITY_SLOTS[index]);
        }
        // Migrate 1.9's configurable corners into slots 1 and 4.
        if (index == 0) return getLeftUtilityAction(context);
        if (index == 3) return getRightUtilityAction(context);
        return DEFAULT_UTILITY_SLOTS[index];
    }

    public static UtilityAction[] getUtilitySlots(Context context) {
        UtilityAction[] actions = new UtilityAction[KEY_UTILITY_SLOTS.length];
        for (int i = 0; i < actions.length; i++) actions[i] = getUtilitySlot(context, i);
        return actions;
    }

    public static void setUtilitySlot(Context context, int index, UtilityAction action) {
        if (index < 0 || index >= KEY_UTILITY_SLOTS.length || action == null) return;
        setUtilityAction(context, KEY_UTILITY_SLOTS[index], action);
    }

    public static UtilityAction getTopUtilitySlot(Context context, int index) {
        if (index < 0 || index >= KEY_TOP_UTILITY_SLOTS.length) return UtilityAction.NONE;
        return getUtilityAction(context, KEY_TOP_UTILITY_SLOTS[index],
                DEFAULT_TOP_UTILITY_SLOTS[index]);
    }

    public static UtilityAction[] getTopUtilitySlots(Context context) {
        UtilityAction[] actions = new UtilityAction[KEY_TOP_UTILITY_SLOTS.length];
        for (int i = 0; i < actions.length; i++) actions[i] = getTopUtilitySlot(context, i);
        return actions;
    }

    public static void setTopUtilitySlot(Context context, int index, UtilityAction action) {
        if (index < 0 || index >= KEY_TOP_UTILITY_SLOTS.length || action == null) return;
        setUtilityAction(context, KEY_TOP_UTILITY_SLOTS[index], action);
    }

    public static void resetTopUtilitySlots(Context context) {
        SharedPreferences.Editor e = shared(context).edit();
        for (int i = 0; i < DEFAULT_TOP_UTILITY_SLOTS.length; i++) {
            e.remove(KEY_TOP_UTILITY_SLOTS[i]);
        }
        e.apply();
    }

    public static void resetUtilitySlots(Context context) {
        SharedPreferences.Editor e = shared(context).edit();
        for (int i = 0; i < DEFAULT_UTILITY_SLOTS.length; i++) {
            e.putString(KEY_UTILITY_SLOTS[i], DEFAULT_UTILITY_SLOTS[i].name());
        }
        e.apply();
    }

    public static int getVoiceLanguageIndex(Context context) {
        int value = shared(context).getInt(KEY_VOICE_LANGUAGE, 0);
        if (value < 0 || value >= VOICE_LANGUAGES.length) value = 0;
        return value;
    }

    public static void setVoiceLanguageIndex(Context context, int index) {
        if (index < 0 || index >= VOICE_LANGUAGES.length) return;
        shared(context).edit().putInt(KEY_VOICE_LANGUAGE, index).apply();
    }

    public static String voiceLanguageCode(Context context, boolean englishMode) {
        int index = getVoiceLanguageIndex(context);
        if (index == 0) return englishMode ? "en-US" : "zh-CN";
        return VOICE_LANGUAGE_CODES[index];
    }

    /**
     * Language tag used by the per-language Vosk models. Follow-keyboard and
     * automatic Chinese/English follow the current keyboard language.
     */
    public static String voiceLanguageTag(Context context, boolean englishMode) {
        int index = getVoiceLanguageIndex(context);
        switch (index) {
            case 0:
            case 3:
                return englishMode ? "en" : "zh";
            case 1:
                return "zh";
            case 2:
                return "en";
            case 4:
                return "ko";
            case 5:
                return "ja";
            case 6:
                return "ru";
            case 7:
                return "fr";
            case 8:
                return "de";
            case 9:
                return "es";
            default:
                return "zh";
        }
    }

    public static boolean isAutoVoiceLanguage(Context context) {
        return getVoiceLanguageIndex(context) == 3;
    }

    /** 0 = small, 1 = medium (default, bundled), 2 = large. */
    public static int getVoiceTierIndex(Context context) {
        int value = shared(context).getInt(KEY_VOICE_TIER, 1);
        if (value < 0 || value >= VOICE_TIER_LABELS.length) value = 1;
        return value;
    }

    public static void setVoiceTierIndex(Context context, int index) {
        if (index < 0 || index >= VOICE_TIER_LABELS.length) return;
        shared(context).edit().putInt(KEY_VOICE_TIER, index).apply();
    }

    /**
     * Language hint for the offline SenseVoice model. "auto" lets the model
     * identify Chinese/English/Japanese/Korean itself; explicit choices constrain it.
     */
    public static String voiceRecognitionHint(Context context, boolean englishMode) {
        int index = getVoiceLanguageIndex(context);
        if (index == 0) return englishMode ? "en" : "zh";
        if (index == 1) return "zh";
        if (index == 2) return "en";
        if (index == 4) return "ko";
        if (index == 5) return "ja";
        return "auto";
    }
}
