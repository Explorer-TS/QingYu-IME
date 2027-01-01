package com.local.qingyuime.ime;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import com.local.qingyuime.Prefs;
import com.local.qingyuime.UiPalette;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Custom-drawn keyboard. Drawing keys directly keeps the APK free of AndroidX
 * and gives complete control over the caps indicator, T9 key groups and
 * punctuation pages.
 */
public final class KeyboardView extends View {

    /** Standard content height of 4-row 26/9-key keyboards, in dp. */
    public static final float STANDARD_HEIGHT_DP = 4f * 46f + 4f;
    private static final String[] ROW1 = {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"};
    private static final String[] ROW1_HINT = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"};
    private static final String[] ROW2 = {"a", "s", "d", "f", "g", "h", "j", "k", "l"};
    private static final String[] ROW2_HINT = {"~", "!", "@", "#", "%", "“", "”", "*", "?"};
    private static final String[] ROW3 = {"z", "x", "c", "v", "b", "n", "m"};
    private static final String[] ROW3_HINT = {"(", ")", "-", "_", ":", ";", "/"};
    private static final String[] T9 = {
            "2", "abc", "3", "def", "4", "ghi", "5", "jkl",
            "6", "mno", "7", "pqrs", "8", "tuv", "9", "wxyz"
    };

    private static final String[][] SYMBOLS_CN = {
            {"，", "。", "？", "！", "、", "；", "：", "…"},
            {"“", "”", "‘", "’", "（", "）", "《", "》"},
            {"—", "·", "～", "￥", "@", "#", "$", "%"},
            {"&", "*", "+", "-", "=", "/", "\\", "|"}
    };
    private static final String[][] SYMBOLS_ASCII = {
            {"~", "`", "!", "?", "\"", "'", ",", "."},
            {":", ";", "(", ")", "[", "]", "{", "}"},
            {"<", ">", "/", "\\", "|", "^", "_", "•"},
            {"€", "£", "¥", "°", "×", "÷", "±", "§"}
    };

    private static final class Key {
        final String label;
        final String subLabel;
        final String hint;
        final String payload;
        final String[] choices;
        final float weight;
        final KeyAction action;
        final boolean repeatable;
        final boolean function;
        final float labelSp;
        final float subSp;
        final RectF rect = new RectF();
        final RectF hitRect = new RectF();
        boolean pressed;

        Key(String label, String subLabel, String hint, String payload, float weight,
            KeyAction action, boolean repeatable, boolean function,
            float labelSp, float subSp) {
            this(label, subLabel, hint, payload, weight, action, repeatable, function,
                    labelSp, subSp, null);
        }

        Key(String label, String subLabel, String hint, String payload, float weight,
            KeyAction action, boolean repeatable, boolean function,
            float labelSp, float subSp, String[] choices) {
            this.label = label;
            this.subLabel = subLabel;
            this.hint = hint;
            this.payload = payload;
            this.choices = choices;
            this.weight = weight;
            this.action = action;
            this.repeatable = repeatable;
            this.function = function;
            this.labelSp = labelSp;
            this.subSp = subSp;
        }
    }

    private static final class Row {
        final List<Key> keys = new ArrayList<>();
        float weightSum;

        void add(Key k) {
            keys.add(k);
            weightSum += k.weight;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final List<Key> extraKeys = new ArrayList<>();
    private final Paint keyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private InputCallbacks callbacks;
    private Page page;
    private boolean english;
    private boolean morseChinese;
    private int shiftState;
    private int symbolPage;
    private UiPalette palette = UiPalette.DARK;
    private float heightScale = 1f;
    private String enterLabel = "⏎";
    private boolean built;
    private Key activeKey;
    private float downX;
    private float downY;
    private boolean longPressFired;
    private boolean repeatFired;
    private boolean backspaceClearTriggered;
    private boolean hideGestureTriggered;
    private boolean popupOpen;
    private int popupCount = 3;
    private int popupIndex = 1;
    private final String[] popupValues = new String[5];
    private final String[] popupCaptions = {"", "", "", "", ""};
    private final RectF popupPanel = new RectF();
    private final RectF[] popupRects = {
            new RectF(), new RectF(), new RectF(), new RectF(), new RectF()
    };
    private float lastTouchX;
    private float lastTouchY;

    private final Runnable longPressRunnable = new Runnable() {
        @Override
        public void run() {
            Key k = activeKey;
            if (k == null) return;
            if (backspaceClearTriggered) return;
            if (k.action == KeyAction.SPACE) {
                longPressFired = true;
                k.pressed = false;
                invalidate();
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                if (callbacks != null) callbacks.onVoiceStart();
                return;
            }
            if (k.action == KeyAction.LETTER && k.hint != null && !k.hint.isEmpty()) {
                longPressFired = true;
                openLetterPopup(k);
                return;
            }
            if (k.action == KeyAction.PUNCTUATION && k.hint != null && !k.hint.isEmpty()) {
                longPressFired = true;
                openPunctuationPopup(k);
                return;
            }
            if (k.repeatable) {
                repeatFired = true;
                k.pressed = false;
                invalidate();
                dispatch(k);
                handler.postDelayed(this, 58);
            }
        }
    };

    public KeyboardView(Context context) {
        super(context);
        setFocusable(false);
        setClickable(false);
        setWillNotDraw(false);
        keyPaint.setStyle(Paint.Style.FILL);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        subPaint.setTextAlign(Paint.Align.CENTER);
        subPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        hintPaint.setTextAlign(Paint.Align.RIGHT);
        hintPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeCap(Paint.Cap.ROUND);
        iconPaint.setStrokeJoin(Paint.Join.ROUND);
        setPalette(palette);
    }

    public void setPalette(UiPalette palette) {
        if (palette == null) return;
        this.palette = palette;
        textPaint.setColor(palette.text);
        subPaint.setColor(palette.subText);
        hintPaint.setColor(palette.hintText);
        iconPaint.setColor(palette.hintText);
        updateBackgroundShader();
        invalidate();
    }

    private void updateBackgroundShader() {
        int height = getHeight();
        if (height <= 0) {
            bgPaint.setShader(null);
            bgPaint.setColor(palette.keyboardBg);
            return;
        }
        bgPaint.setShader(new LinearGradient(0, 0, 0, height,
                palette.windowBg, palette.keyboardBg, Shader.TileMode.CLAMP));
    }

    public void setHeightScale(float scale) {
        this.heightScale = Math.max(0.5f, scale);
        requestLayout();
        invalidate();
    }

    public void setInputCallbacks(InputCallbacks callbacks) {
        this.callbacks = callbacks;
    }

    public void setEnterLabel(String label) {
        if (label == null || label.isEmpty()) label = "⏎";
        if (!label.equals(enterLabel)) {
            enterLabel = label;
            if (built) {
                build();
                layoutRects();
                invalidate();
            }
        }
    }

    public void setKeyboard(Page page, boolean english, int shiftState, int symbolPage) {
        closePopup();
        if (built && page == this.page && english == this.english
                && shiftState == this.shiftState && symbolPage == this.symbolPage) return;
        this.page = page;
        this.english = english;
        this.shiftState = shiftState;
        this.symbolPage = symbolPage;
        build();
        layoutRects();
        requestLayout();
        invalidate();
    }

    public void setMorseChinese(boolean chinese) {
        if (morseChinese == chinese) return;
        morseChinese = chinese;
        invalidate();
    }

    private void build() {
        rows.clear();
        extraKeys.clear();
        if (page == null) {
            built = true;
            return;
        }
        switch (page) {
            case EN_QWERTY:
                buildQwerty(true);
                break;
            case CN_QWERTY:
                buildQwerty(false);
                break;
            case T9:
                buildT9();
                break;
            case FOURTEEN:
                buildFourteen();
                break;
            case WUBI:
                buildQwerty(false);
                break;
            case CANGJIE:
                buildCangjie();
                break;
            case STROKE:
                buildStroke();
                break;
            case MORSE:
                buildMorse();
                break;
            case SYMBOL:
                buildSymbols();
                break;
            case NUMBER:
                buildNumbers();
                break;
            default:
                buildQwerty(false);
                break;
        }
        built = true;
    }

    private void buildQwerty(boolean englishLetters) {
        boolean upper = englishLetters ? shiftState != 0 : true;

        Row r1 = new Row();
        for (int i = 0; i < ROW1.length; i++) {
            r1.add(letterKey(ROW1[i], upper, ROW1_HINT[i]));
        }
        rows.add(r1);

        Row r2 = new Row();
        r2.add(filler(0.5f));
        for (int i = 0; i < ROW2.length; i++) {
            r2.add(letterKey(ROW2[i], upper, ROW2_HINT[i]));
        }
        r2.add(filler(0.5f));
        rows.add(r2);

        Row r3 = new Row();
        String shiftSub = shiftState == 1 ? "单次" : (shiftState == 2 ? "锁定" : null);
        r3.add(new Key("⇧", shiftSub, null, null, 1.5f, KeyAction.SHIFT,
                false, true, 21f, 8f));
        for (int i = 0; i < ROW3.length; i++) {
            r3.add(letterKey(ROW3[i], upper, ROW3_HINT[i]));
        }
        r3.add(new Key("⌫", null, null, null, 1.5f, KeyAction.BACKSPACE,
                true, true, 21f, 8f));
        rows.add(r3);

        Row r4 = new Row();
        r4.add(new Key("符号", null, null, null, 1.25f, KeyAction.OPEN_SYMBOL,
                false, true, 12f, 8f));
        r4.add(new Key("123", null, null, null, 1.25f, KeyAction.OPEN_NUMBER,
                false, true, 12f, 8f));
        String commaLabel = english ? "," : "，";
        String periodLabel = english ? "." : "。";
        r4.add(new Key(commaLabel, null, null, commaLabel, 1.0f, KeyAction.PUNCTUATION,
                false, false, 21f, 8f));
        r4.add(new Key("空格", null, null, null, 3.0f, KeyAction.SPACE,
                false, false, 12f, 8f));
        r4.add(new Key(periodLabel, null, null, periodLabel, 1.0f, KeyAction.PUNCTUATION,
                false, false, 21f, 8f));
        r4.add(new Key("中/英", null, null, null, 1.25f,
                KeyAction.TOGGLE_LANGUAGE, false, true, 13f, 8f));
        r4.add(new Key(enterLabel, null, null, null, 1.25f, KeyAction.ENTER,
                false, true, enterLabel.length() > 1 ? 12f : 21f, 8f));
        rows.add(r4);
    }

    private Key letterKey(String lower, boolean upper, String hint) {
        String label = upper ? lower.toUpperCase() : lower;
        return new Key(label, null, hint, lower, 1.0f, KeyAction.LETTER,
                false, false, upper ? 18f : 19f, 8f);
    }

    private Key cangjieKey(String lower, String radical) {
        if (radical == null || radical.isEmpty()) {
            // Z has no Cangjie radical. Keep a useful Chinese-labelled key in
            // the familiar position instead of showing a Latin letter.
            return new Key("重", null, null, null, 1.0f, KeyAction.CLEAR_COMPOSITION,
                    false, true, 14f, 8f);
        }
        return new Key(radical, null, null, lower,
                1.0f, KeyAction.LETTER, false, false, 15f, 8f);
    }

    private void buildCangjie() {
        // Same physical 26-key arrangement as QWERTY, showing Cangjie
        // radicals only. The labels use a slightly smaller font so the
        // square Chinese glyphs keep the same keycap visual height as the
        // other layouts. Z has no radical and becomes the 重/clear key.
        String[] radicals1 = {"手", "田", "水", "口", "廿", "卜", "山", "戈", "人", "心"};
        String[] radicals2 = {"日", "尸", "木", "火", "土", "竹", "十", "大", "中"};
        String[] radicals3 = {"", "難", "金", "女", "月", "弓", "一"};
        Row r1 = new Row();
        for (int i = 0; i < ROW1.length; i++) {
            r1.add(cangjieKey(ROW1[i], radicals1[i]));
        }
        rows.add(r1);
        Row r2 = new Row();
        r2.add(filler(0.5f));
        for (int i = 0; i < ROW2.length; i++) {
            r2.add(cangjieKey(ROW2[i], radicals2[i]));
        }
        r2.add(filler(0.5f));
        rows.add(r2);
        Row r3 = new Row();
        r3.add(new Key("⇧", null, null, null, 1.5f, KeyAction.SHIFT,
                false, true, 21f, 8f));
        for (int i = 0; i < ROW3.length; i++) {
            r3.add(cangjieKey(ROW3[i], radicals3[i]));
        }
        r3.add(new Key("⌫", null, null, null, 1.5f, KeyAction.BACKSPACE,
                true, true, 21f, 8f));
        rows.add(r3);
        Row r4 = new Row();
        r4.add(new Key("符号", null, null, null, 1.25f, KeyAction.OPEN_SYMBOL,
                false, true, 12f, 8f));
        r4.add(new Key("123", null, null, null, 1.25f, KeyAction.OPEN_NUMBER,
                false, true, 12f, 8f));
        r4.add(new Key("，", null, null, "，", 1.0f, KeyAction.PUNCTUATION,
                false, false, 21f, 8f));
        r4.add(new Key("空格", null, null, null, 3.0f, KeyAction.SPACE,
                false, false, 12f, 8f));
        r4.add(new Key("。", null, null, "。", 1.0f, KeyAction.PUNCTUATION,
                false, false, 21f, 8f));
        r4.add(new Key("中/英", null, null, null, 1.25f,
                KeyAction.TOGGLE_LANGUAGE, false, true, 13f, 8f));
        r4.add(new Key(enterLabel, null, null, null, 1.25f, KeyAction.ENTER,
                false, true, enterLabel.length() > 1 ? 12f : 21f, 8f));
        rows.add(r4);
    }

    private void buildStroke() {
        // Five basic strokes stay in two rows; the lower pair is centered and
        // keeps the same key size as the top three. A dedicated clear/delete
        // row separates editing controls from the remaining bottom controls,
        // giving the layout the same four-row (188dp) height as the others.
        Row r1 = new Row();
        r1.add(strokeKey("一", "横", "1"));
        r1.add(strokeKey("丨", "竖", "2"));
        r1.add(strokeKey("丿", "撇", "3"));
        rows.add(r1);
        Row r2 = new Row();
        r2.add(filler(0.5f));
        r2.add(strokeKey("丶", "点", "4"));
        r2.add(strokeKey("乙", "折", "5"));
        r2.add(filler(0.5f));
        rows.add(r2);
        Row edit = new Row();
        edit.add(new Key("重输", null, null, null, 1.0f, KeyAction.CLEAR_COMPOSITION,
                false, true, 16f, 8f));
        edit.add(new Key("删除", null, null, null, 1.0f, KeyAction.BACKSPACE,
                true, true, 16f, 8f));
        rows.add(edit);
        Row bottom = new Row();
        bottom.add(new Key("符号", null, null, null, 1.1f, KeyAction.OPEN_SYMBOL,
                false, true, 13f, 8f));
        bottom.add(new Key("123", null, null, null, 1.0f, KeyAction.OPEN_NUMBER,
                false, true, 13f, 8f));
        bottom.add(new Key("空格", null, null, null, 2.0f, KeyAction.SPACE,
                false, false, 13f, 8f));
        bottom.add(new Key("中/英", null, null, null, 1.1f,
                KeyAction.TOGGLE_LANGUAGE, false, true, 13f, 8f));
        bottom.add(new Key(enterLabel, null, null, null, 1.1f, KeyAction.ENTER,
                false, true, enterLabel.length() > 1 ? 13f : 22f, 8f));
        rows.add(bottom);
    }

    private Key strokeKey(String symbol, String name, String digit) {
        return new Key(symbol, name, null, digit, 1f, KeyAction.T9_DIGIT,
                false, false, 24f, 9f);
    }

    private void buildMorse() {
        // The three letter rows collapse into two huge halves: dot on the
        // left, dash on the right. The row keys below are invisible hit
        // targets; onDraw() paints the two merged keys themselves.
        for (int r = 0; r < 3; r++) {
            Row row = new Row();
            row.add(new Key("", null, null, ".", 1f, KeyAction.LETTER,
                    false, false, 1f, 8f));
            row.add(new Key("", null, null, "-", 1f, KeyAction.LETTER,
                    false, false, 1f, 8f));
            rows.add(row);
        }
        Row bottom = new Row();
        bottom.add(new Key("符号", null, null, null, 1.15f, KeyAction.OPEN_SYMBOL,
                false, true, 11f, 8f));
        bottom.add(new Key("123", null, null, null, 1.1f, KeyAction.OPEN_NUMBER,
                false, true, 12f, 8f));
        bottom.add(new Key("，", null, "。", "，", 1.1f, KeyAction.PUNCTUATION,
                false, false, 21f, 8f, new String[]{"，", "。", "…", "！", "？"}));
        // The space key absorbs the former period slot and keeps the
        // shared tap-space / hold-voice behaviour, so no duplicate voice key
        // is exposed.
        bottom.add(new Key("空格", null, null, null, 3.7f, KeyAction.SPACE,
                false, false, 12f, 8f));
        bottom.add(new Key("中/英", null, null, null, 1.05f,
                KeyAction.TOGGLE_LANGUAGE, false, true, 11.5f, 8f));
        bottom.add(new Key(enterLabel, null, null, null, 1.0f, KeyAction.ENTER,
                false, true, enterLabel.length() > 1 ? 11.5f : 21f, 8f));
        bottom.add(new Key("⌫", null, null, null, 1.3f, KeyAction.BACKSPACE,
                true, true, 21f, 8f));
        rows.add(bottom);
    }

    private Key filler(float weight) {
        return new Key("", null, null, null, weight, null, false, false, 12f, 8f);
    }

    private void buildT9() {
        // Layout follows the XiaoAi-style nine-key pad: a punctuation rail on
        // the left, ABC/DEF/GHI/JKL/MNO/PQRS/TUV/WXYZ in the middle, and
        // backspace/重输/0 on the right. The small digits are hints.
        Row r1 = new Row();
        r1.add(filler(1f));
        r1.add(new Key("@#", null, "1", "@", 1f, KeyAction.INSERT_TEXT,
                false, false, 20f, 8f));
        r1.add(t9Key("ABC", "2"));
        r1.add(t9Key("DEF", "3"));
        r1.add(backspaceKey(1f));
        rows.add(r1);

        Row r2 = new Row();
        r2.add(filler(1f));
        r2.add(t9Key("GHI", "4"));
        r2.add(t9Key("JKL", "5"));
        r2.add(t9Key("MNO", "6"));
        r2.add(new Key("重输", null, null, null, 1f, KeyAction.CLEAR_COMPOSITION,
                false, true, 12f, 8f));
        rows.add(r2);

        Row r3 = new Row();
        r3.add(filler(1f));
        r3.add(t9Key("PQRS", "7"));
        r3.add(t9Key("TUV", "8"));
        r3.add(t9Key("WXYZ", "9"));
        r3.add(new Key("0", null, null, "0", 1f, KeyAction.INSERT_TEXT,
                false, true, 22f, 8f));
        rows.add(r3);

        Row r4 = new Row();
        r4.add(new Key("符号", null, null, null, 1.05f, KeyAction.OPEN_SYMBOL,
                false, true, 12f, 8f));
        r4.add(new Key("123", null, null, null, 0.9f, KeyAction.OPEN_NUMBER,
                false, true, 12f, 8f));
        r4.add(new Key("空格", null, null, null, 1.8f, KeyAction.SPACE,
                false, false, 12f, 8f));
        r4.add(new Key("中/英", null, null, null, 0.95f, KeyAction.TOGGLE_LANGUAGE,
                false, true, 12f, 8f));
        r4.add(new Key(enterLabel, null, null, null, 1.0f, KeyAction.ENTER,
                false, true, enterLabel.length() > 1 ? 12f : 21f, 8f));
        rows.add(r4);

        extraKeys.add(new Key("，", null, null, "，", 1f, KeyAction.INSERT_TEXT,
                false, true, 20f, 8f));
        extraKeys.add(new Key("。", null, null, "。", 1f, KeyAction.INSERT_TEXT,
                false, true, 20f, 8f));
        extraKeys.add(new Key("？", null, null, "？", 1f, KeyAction.INSERT_TEXT,
                false, true, 20f, 8f));
        extraKeys.add(new Key("！", null, null, "！", 1f, KeyAction.INSERT_TEXT,
                false, true, 20f, 8f));
    }

    private Key t9Key(String letters, String digit) {
        return new Key(letters, null, digit, digit, 1f, KeyAction.T9_DIGIT,
                false, false, letters.length() > 3 ? 16.5f : 19f, 8f);
    }

    private Key backspaceKey(float weight) {
        return new Key("⌫", null, null, null, weight, KeyAction.BACKSPACE,
                true, true, 21f, 8f);
    }

    private void buildSymbols() {
        String[][] grid = symbolPage == 0 ? SYMBOLS_CN : SYMBOLS_ASCII;
        for (String[] rowSymbols : grid) {
            Row r = new Row();
            for (String s : rowSymbols) {
                float size = s.length() > 1 ? 14f : 17f;
                r.add(new Key(s, null, null, s, 1f, KeyAction.INSERT_TEXT,
                        false, false, size, 8f));
            }
            rows.add(r);
        }
        Row actions = new Row();
        actions.add(new Key(symbolPage == 0 ? "更多" : "常用", null, null, null, 2f,
                KeyAction.SYMBOL_MORE, false, true, 12f, 8f));
        actions.add(new Key("空格", null, null, null, 2f, KeyAction.SPACE,
                false, true, 12f, 8f));
        actions.add(new Key("返回", null, null, null, 2f, KeyAction.BACK,
                false, true, 12f, 8f));
        actions.add(backspaceKey(2f));
        rows.add(actions);
    }

    private void buildFourteen() {
        String[] row1 = {"QW", "ER", "TY", "UI", "OP"};
        String[] row1Codes = {"q", "e", "t", "u", "o"};
        String[] row1Hints = {"1", "2", "3", "4", "5"};
        Row r1 = new Row();
        for (int i = 0; i < row1.length; i++) {
            r1.add(fourteenKey(row1[i], row1Codes[i], row1Hints[i]));
        }
        rows.add(r1);

        String[] row2 = {"AS", "DF", "GH", "JK", "L"};
        String[] row2Codes = {"a", "d", "g", "j", "l"};
        String[] row2Hints = {"6", "7", "8", "9", "0"};
        Row r2 = new Row();
        for (int i = 0; i < row2.length; i++) {
            r2.add(fourteenKey(row2[i], row2Codes[i], row2Hints[i]));
        }
        rows.add(r2);

        // Reference layout: Shift, four letter groups, backspace.
        Row r3 = new Row();
        String shiftSub = shiftState == 1 ? "单次" : (shiftState == 2 ? "锁定" : null);
        r3.add(new Key("⇧", shiftSub, null, null, 1.25f, KeyAction.SHIFT,
                false, true, 21f, 8f));
        r3.add(fourteenKey("ZX", "z", "~"));
        r3.add(fourteenKey("CV", "c", "@"));
        r3.add(fourteenKey("BN", "b", "..."));
        r3.add(fourteenKey("M", "m", ":"));
        r3.add(new Key("⌫", null, null, null, 1.25f, KeyAction.BACKSPACE,
                true, true, 21f, 8f));
        rows.add(r3);

        // Reference bottom row: 符号 123 ， 空格 。 中/英 换行.
        Row r4 = new Row();
        r4.add(new Key("符号", null, null, null, 1.05f, KeyAction.OPEN_SYMBOL,
                false, true, 12f, 8f));
        r4.add(new Key("123", null, null, null, 1.0f, KeyAction.OPEN_NUMBER,
                false, true, 12f, 8f));
        r4.add(new Key("，", null, "!", "，", 0.8f, KeyAction.PUNCTUATION,
                false, false, 21f, 8f));
        r4.add(new Key("空格", null, null, null, 2.0f, KeyAction.SPACE,
                false, false, 12f, 8f));
        r4.add(new Key("。", null, "?", "。", 0.8f, KeyAction.PUNCTUATION,
                false, false, 21f, 8f));
        r4.add(new Key("中/英", null, null, null, 1.0f, KeyAction.TOGGLE_LANGUAGE,
                false, true, 12f, 8f));
        r4.add(new Key(enterLabel, null, null, null, 1.25f, KeyAction.ENTER,
                false, true, enterLabel.length() > 1 ? 12f : 21f, 8f));
        rows.add(r4);
    }

    private Key fourteenKey(String label, String code, String hint) {
        return new Key(label, null, hint, code, 1f, KeyAction.LETTER,
                false, false, 17f, 8f);
    }

    private void buildNumbers() {
        // Layout follows the reference: a tall + - × / column on the left,
        // digits 1-9 in the middle, backspace / . / @ on the right, and
        // 符号 / 返回 / 0 / 空格 / enter on the bottom row.
        Row r1 = new Row();
        r1.add(filler(1f));
        r1.add(numberKey("1"));
        r1.add(numberKey("2"));
        r1.add(numberKey("3"));
        r1.add(backspaceKey(1f));
        rows.add(r1);

        Row r2 = new Row();
        r2.add(filler(1f));
        r2.add(numberKey("4"));
        r2.add(numberKey("5"));
        r2.add(numberKey("6"));
        r2.add(new Key(".", null, null, ".", 1f, KeyAction.INSERT_TEXT,
                false, true, 22f, 8f));
        rows.add(r2);

        Row r3 = new Row();
        r3.add(filler(1f));
        r3.add(numberKey("7"));
        r3.add(numberKey("8"));
        r3.add(numberKey("9"));
        r3.add(new Key("@", null, null, "@", 1f, KeyAction.INSERT_TEXT,
                false, true, 22f, 8f));
        rows.add(r3);

        Row r4 = new Row();
        r4.add(filler(1f));
        r4.add(new Key("返回", null, null, null, 1f, KeyAction.BACK,
                false, true, 12f, 8f));
        r4.add(numberKey("0"));
        r4.add(new Key("空格", null, null, null, 1f, KeyAction.SPACE,
                false, true, 12f, 8f));
        r4.add(new Key(enterLabel, null, null, null, 1f, KeyAction.ENTER,
                false, true, enterLabel.length() > 1 ? 12f : 21f, 8f));
        rows.add(r4);

        // Five operator keys plus a smaller 符号 key share the first column
        // across all four rows. The smaller 符号 key makes room for =.
        extraKeys.add(new Key("+", null, null, "+", 1f, KeyAction.INSERT_TEXT,
                false, true, 19f, 6f));
        extraKeys.add(new Key("-", null, null, "-", 1f, KeyAction.INSERT_TEXT,
                false, true, 19f, 6f));
        extraKeys.add(new Key("×", null, null, "×", 1f, KeyAction.INSERT_TEXT,
                false, true, 19f, 6f));
        extraKeys.add(new Key("/", null, null, "/", 1f, KeyAction.INSERT_TEXT,
                false, true, 19f, 6f));
        extraKeys.add(new Key("=", null, null, "=", 1f, KeyAction.EQUALS,
                false, true, 19f, 6f));
        extraKeys.add(new Key("符号", null, null, null, 1f, KeyAction.OPEN_SYMBOL,
                false, true, 15f, 5f));
    }

    private Key numberKey(String digit) {
        return new Key(digit, null, null, digit, 1f, KeyAction.INSERT_TEXT,
                false, false, 22f, 8f);
    }

    private float rowHeightDp() {
        return page == Page.SYMBOL ? 41f : 46f;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (width == 0) width = Math.round(320 * getResources().getDisplayMetrics().density);
        float density = getResources().getDisplayMetrics().density;
        int desired = Math.round((rows.isEmpty() ? 4 : rows.size()) * rowHeightDp()
                * heightScale * density + 4 * density * heightScale);
        setMeasuredDimension(width, desired);
    }

    /** Same height onMeasure() will request; used to size keyboard-sized overlays. */
    public int desiredHeightPx() {
        float density = getResources().getDisplayMetrics().density;
        return Math.round((rows.isEmpty() ? 4 : rows.size()) * rowHeightDp()
                * heightScale * density + 4 * density * heightScale);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateBackgroundShader();
        layoutRects();
    }

    private void layoutRects() {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0 || rows.isEmpty()) return;
        float density = getResources().getDisplayMetrics().density;
        float hPad = 1.5f * density;
        float hGap = 2f * density;
        float vPad = 2 * density;
        float vGap = 4 * density;
        float rowHeight = (height - 2 * vPad) / rows.size();
        float available = width - 2 * hPad;
        boolean landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        boolean split = landscape && (page == Page.CN_QWERTY || page == Page.EN_QWERTY
                || page == Page.T9 || page == Page.FOURTEEN || page == Page.WUBI
                || page == Page.CANGJIE)
                && rows.size() >= 3;
        float splitGap = Math.max(dp(18f), width * 0.045f);
        float halfWidth = (available - splitGap) / 2f;
        // Shrink each side cluster toward its outer edge so more keys stay
        // within thumb reach; the central gap is intentionally wider.
        float groupWidth = halfWidth * 0.70f;
        float y = vPad;
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            Row row = rows.get(rowIndex);
            if (!split || rowIndex == rows.size() - 1 || row.keys.size() <= 1) {
                layoutRowGroup(row, 0, row.keys.size(), hPad, available,
                        y, rowHeight, hGap, vGap, width, height);
            } else {
                int splitIndex = splitIndex(row);
                layoutRowGroup(row, 0, splitIndex, hPad, groupWidth,
                        y, rowHeight, hGap, vGap, width, height);
                layoutRowGroup(row, splitIndex, row.keys.size(),
                        hPad + available - groupWidth, groupWidth,
                        y, rowHeight, hGap, vGap, width, height);
            }
            y += rowHeight;
        }
        if (!extraKeys.isEmpty() && rows.size() >= 3) {
            RectF base = rows.get(0).keys.get(0).rect;
            float top = rows.get(0).keys.get(0).rect.top;
            int lastExtraRow = page == Page.NUMBER && rows.size() >= 4 ? 3 : 2;
            float bottom = rows.get(lastExtraRow).keys.get(0).rect.bottom;
            float left = base.left;
            float right = base.right;
            float slot = (bottom - top) / extraKeys.size();
            for (int i = 0; i < extraKeys.size(); i++) {
                Key k = extraKeys.get(i);
                float slotTop = top + i * slot;
                float slotBottom = slotTop + slot;
                k.rect.set(left, slotTop + dp(1.2f), right, slotBottom - dp(1.2f));
                k.hitRect.set(left - hGap / 2, slotTop, right + hGap / 2, slotBottom);
                clampHit(k.hitRect, width, height);
            }
        }
    }

    private int splitIndex(Row row) {
        float total = row.weightSum;
        float bestDiff = Float.MAX_VALUE;
        int best = row.keys.size() / 2;
        float left = 0f;
        for (int i = 1; i < row.keys.size(); i++) {
            left += row.keys.get(i - 1).weight;
            float diff = Math.abs(left - (total - left));
            if (diff < bestDiff) {
                bestDiff = diff;
                best = i;
            }
        }
        if (best <= 0) best = 1;
        if (best >= row.keys.size()) best = row.keys.size() - 1;
        return best;
    }

    private void layoutRowGroup(Row row, int from, int to, float startX, float width,
                                float y, float rowHeight, float hGap, float vGap,
                                int viewWidth, int viewHeight) {
        int count = to - from;
        if (count <= 0) return;
        float weightSum = 0f;
        for (int i = from; i < to; i++) weightSum += row.keys.get(i).weight;
        float usable = width - hGap * Math.max(0, count - 1);
        float x = startX;
        for (int i = from; i < to; i++) {
            Key k = row.keys.get(i);
            float w = usable * k.weight / Math.max(0.0001f, weightSum);
            k.rect.set(x, y + vGap / 2, x + w, y + rowHeight - vGap / 2);
            k.hitRect.set(k.rect);
            k.hitRect.inset(-hGap / 2, -vGap / 2);
            clampHit(k.hitRect, viewWidth, viewHeight);
            x += w + hGap;
        }
    }

    private static void clampHit(RectF r, int width, int height) {
        if (r.left < 0) r.left = 0;
        if (r.top < 0) r.top = 0;
        if (r.right > width) r.right = width;
        if (r.bottom > height) r.bottom = height;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawPaint(bgPaint);
        float density = getResources().getDisplayMetrics().density;
        float scaledDensity = getResources().getDisplayMetrics().scaledDensity;
        float radius = 8 * density * heightScale;
        boolean mergedMorse = page == Page.MORSE && rows.size() >= 4;
        for (int r = 0; r < rows.size(); r++) {
            if (mergedMorse && r < 3) continue;
            for (Key k : rows.get(r).keys) {
                drawKey(canvas, k, density, scaledDensity, radius);
            }
        }
        if (mergedMorse) {
            drawMorseBigKeys(canvas, density, scaledDensity, radius);
        }
        for (Key k : extraKeys) {
            drawKey(canvas, k, density, scaledDensity, radius);
        }
        if (popupOpen) {
            drawPopup(canvas, density, scaledDensity);
        }
    }

    private void drawKey(Canvas canvas, Key k, float density, float scaledDensity, float radius) {
        if (k.action == null) return;
        int color;
        if (k.pressed) {
            color = palette.pressedKeyBg;
        } else if (k.action == KeyAction.ENTER) {
            color = palette.accent;
        } else if (k.function) {
            color = k.action == KeyAction.SHIFT && shiftState != 0
                    ? palette.pressedKeyBg : palette.functionKeyBg;
        } else {
            color = palette.keyBg;
        }
        keyPaint.setStyle(Paint.Style.FILL);
        keyPaint.setColor(color);
        canvas.drawRoundRect(k.rect, radius, radius, keyPaint);
        if ((palette.keyStroke >>> 24) != 0) {
            keyPaint.setStyle(Paint.Style.STROKE);
            keyPaint.setStrokeWidth(Math.max(1f, density * 1.1f));
            keyPaint.setColor(palette.keyStroke);
            canvas.drawRoundRect(k.rect, radius, radius, keyPaint);
            keyPaint.setStyle(Paint.Style.FILL);
        }

        // The microphone is a watermark behind the spacebar label; the label
        // is deliberately painted afterwards so "空格" stays on the top layer.
        if (k.action == KeyAction.SPACE) {
            drawMic(canvas, k, density);
        }

        if (k.label == null || k.label.isEmpty()) return;
        float cx = k.rect.centerX();
        float cy = k.rect.centerY();
        boolean hasSub = k.subLabel != null && !k.subLabel.isEmpty();
        float labelY = hasSub ? cy - 4 * density * heightScale : cy;
        textPaint.setTextSize(k.labelSp * scaledDensity * heightScale);
        if (k.action == KeyAction.ENTER) {
            textPaint.setColor(palette.chipActiveText);
        } else if (k.action == KeyAction.SHIFT && shiftState != 0) {
            textPaint.setColor(palette.accent);
        } else {
            textPaint.setColor(palette.text);
        }
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textOffset = (fm.ascent + fm.descent) / 2;
        if (k.action == KeyAction.TOGGLE_LANGUAGE && "中/英".equals(k.label)) {
            String[] parts = {"中", "/", "英"};
            Typeface normal = Typeface.create("sans-serif-medium", Typeface.NORMAL);
            Typeface bold = Typeface.create("sans-serif", Typeface.BOLD);
            int active = page == Page.MORSE
                    ? (morseChinese ? 0 : 2) : (english ? 2 : 0);
            float width = 0f;
            for (int i = 0; i < parts.length; i++) {
                textPaint.setTypeface(i == active ? bold : normal);
                width += textPaint.measureText(parts[i]);
            }
            float x = cx - width / 2f;
            textPaint.setTextAlign(Paint.Align.LEFT);
            for (int i = 0; i < parts.length; i++) {
                textPaint.setTypeface(i == active ? bold : normal);
                textPaint.setColor(i == active ? palette.accent : palette.text);
                canvas.drawText(parts[i], x, labelY - textOffset, textPaint);
                x += textPaint.measureText(parts[i]);
            }
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(normal);
            textPaint.setColor(palette.text);
        } else {
            canvas.drawText(k.label, cx, labelY - textOffset, textPaint);
        }
        if (hasSub) {
            subPaint.setTextSize(k.subSp * scaledDensity * heightScale);
            subPaint.setColor(k.action == KeyAction.SHIFT && shiftState == 2
                    ? palette.accent : palette.subText);
            Paint.FontMetrics sfm = subPaint.getFontMetrics();
            float sy = k.rect.centerY() + 11 * density * heightScale
                    - (sfm.ascent + sfm.descent) / 2;
            canvas.drawText(k.subLabel, cx, sy, subPaint);
        }
        if (k.hint != null && !k.hint.isEmpty()) {
            hintPaint.setTextSize(9f * scaledDensity * heightScale);
            float pad = 5 * density;
            float hy = k.rect.top + 12 * density * heightScale;
            if (k.action == KeyAction.LETTER || k.action == KeyAction.PUNCTUATION) {
                // The XiaoAi-style QWERTY reference centers the number/symbol
                // hint above each letter.
                hintPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(k.hint, cx, hy, hintPaint);
            } else {
                hintPaint.setTextAlign(Paint.Align.RIGHT);
                canvas.drawText(k.hint, k.rect.right - pad, hy, hintPaint);
            }
        }
    }

    private void drawMorseBigKeys(Canvas canvas, float density,
                                  float scaledDensity, float radius) {
        if (rows.size() < 3) return;
        Row first = rows.get(0);
        Row last = rows.get(2);
        if (first.keys.size() < 2 || last.keys.size() < 2) return;
        RectF left = new RectF(first.keys.get(0).rect);
        left.top = first.keys.get(0).rect.top;
        left.bottom = last.keys.get(0).rect.bottom;
        RectF right = new RectF(first.keys.get(1).rect);
        right.top = first.keys.get(1).rect.top;
        right.bottom = last.keys.get(1).rect.bottom;
        boolean leftPressed = false;
        boolean rightPressed = false;
        for (int r = 0; r < 3; r++) {
            Row row = rows.get(r);
            if (row.keys.size() >= 2) {
                leftPressed |= row.keys.get(0).pressed;
                rightPressed |= row.keys.get(1).pressed;
            }
        }
        drawMorseBigKey(canvas, left, true, leftPressed, density,
                scaledDensity, radius);
        drawMorseBigKey(canvas, right, false, rightPressed, density,
                scaledDensity, radius);
    }

    private void drawMorseBigKey(Canvas canvas, RectF rect, boolean dot,
                                 boolean pressed, float density, float scaledDensity,
                                 float radius) {
        keyPaint.setStyle(Paint.Style.FILL);
        keyPaint.setColor(pressed ? palette.pressedKeyBg : palette.keyBg);
        canvas.drawRoundRect(rect, radius, radius, keyPaint);
        if ((palette.keyStroke >>> 24) != 0) {
            keyPaint.setStyle(Paint.Style.STROKE);
            keyPaint.setStrokeWidth(Math.max(1f, density * 1.1f));
            keyPaint.setColor(palette.keyStroke);
            canvas.drawRoundRect(rect, radius, radius, keyPaint);
            keyPaint.setStyle(Paint.Style.FILL);
        }
        float cx = rect.centerX();
        float cy = rect.centerY() - 9f * density * heightScale;
        keyPaint.setColor(pressed ? palette.accent : palette.text);
        if (dot) {
            float r = Math.min(20f * density * heightScale,
                    Math.min(rect.width(), rect.height()) * 0.16f);
            canvas.drawCircle(cx, cy, r, keyPaint);
        } else {
            float dashW = Math.min(rect.width() * 0.44f, 112f * density * heightScale);
            float dashH = 15f * density * heightScale;
            canvas.drawRoundRect(new RectF(cx - dashW / 2f, cy - dashH / 2f,
                    cx + dashW / 2f, cy + dashH / 2f), dashH / 2f, dashH / 2f, keyPaint);
        }
        subPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        subPaint.setTextAlign(Paint.Align.CENTER);
        subPaint.setColor(palette.subText);
        subPaint.setTextSize(13f * scaledDensity * heightScale);
        Paint.FontMetrics fm = subPaint.getFontMetrics();
        float sy = cy + 40f * density * heightScale - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(dot ? "点 · 短" : "横 · 长", cx, sy, subPaint);
    }

    private void drawMic(Canvas canvas, Key k, float density) {
        float s = Math.min(20f * density * heightScale, k.rect.height() * 0.36f);
        float cx = k.rect.centerX();
        float cy = k.rect.centerY();
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setColor(palette.hintText);
        iconPaint.setAlpha(125);
        iconPaint.setStrokeWidth(Math.max(1.2f * density, 1.6f * density * heightScale));
        RectF capsule = new RectF(cx - s * 0.22f, cy - s * 0.50f,
                cx + s * 0.22f, cy + s * 0.10f);
        canvas.drawRoundRect(capsule, s * 0.22f, s * 0.22f, iconPaint);
        RectF cradle = new RectF(cx - s * 0.42f, cy - s * 0.14f,
                cx + s * 0.42f, cy + s * 0.30f);
        canvas.drawArc(cradle, 0f, 180f, false, iconPaint);
        canvas.drawLine(cx, cy + s * 0.30f, cx, cy + s * 0.44f, iconPaint);
        canvas.drawLine(cx - s * 0.26f, cy + s * 0.44f,
                cx + s * 0.26f, cy + s * 0.44f, iconPaint);
    }

    private void drawPopup(Canvas canvas, float density, float scaledDensity) {
        float scale = heightScale;
        float panelRadius = 11f * density * scale;
        float cellRadius = 8f * density * scale;
        keyPaint.setStyle(Paint.Style.FILL);
        keyPaint.setColor(palette.panelBg);
        canvas.drawRoundRect(popupPanel, panelRadius, panelRadius, keyPaint);
        keyPaint.setStyle(Paint.Style.STROKE);
        keyPaint.setStrokeWidth(Math.max(1f, density * 1.2f));
        keyPaint.setColor(palette.divider);
        canvas.drawRoundRect(popupPanel, panelRadius, panelRadius, keyPaint);
        float titleHeight = 11f * density * scale;
        subPaint.setTextSize(9f * scaledDensity * scale);
        subPaint.setColor(palette.subText);
        Paint.FontMetrics titleFm = subPaint.getFontMetrics();
        float titleY = popupPanel.top + 4f * density * scale + titleHeight / 2f
                - (titleFm.ascent + titleFm.descent) / 2f;
        canvas.drawText("左右滑动选择", popupPanel.centerX(), titleY, subPaint);
        for (int i = 0; i < popupCount; i++) {
            RectF r = popupRects[i];
            boolean selected = i == popupIndex;
            keyPaint.setStyle(Paint.Style.FILL);
            keyPaint.setColor(selected ? palette.accent : palette.keyBg);
            canvas.drawRoundRect(r, cellRadius, cellRadius, keyPaint);
            if (!selected && (palette.keyStroke >>> 24) != 0) {
                keyPaint.setStyle(Paint.Style.STROKE);
                keyPaint.setStrokeWidth(Math.max(1f, density));
                keyPaint.setColor(palette.keyStroke);
                canvas.drawRoundRect(r, cellRadius, cellRadius, keyPaint);
            }
            float cx = r.centerX();
            float cy = r.centerY();
            String value = popupValues[i] == null ? "" : popupValues[i];
            textPaint.setTextSize(20f * scaledDensity * scale);
            textPaint.setColor(selected ? palette.chipActiveText : palette.text);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float valueY = cy - 6f * density * scale - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(value, cx, valueY, textPaint);
            subPaint.setTextSize(8.5f * scaledDensity * scale);
            subPaint.setColor(selected ? palette.chipActiveText : palette.subText);
            Paint.FontMetrics sfm = subPaint.getFontMetrics();
            float captionY = cy + 11f * density * scale - (sfm.ascent + sfm.descent) / 2f;
            canvas.drawText(popupCaptions[i], cx, captionY, subPaint);
        }
    }

    private void openLetterPopup(Key k) {
        if (k == null || k.payload == null || k.payload.isEmpty()) return;
        popupValues[0] = k.payload.toUpperCase(Locale.ROOT);
        popupValues[1] = k.hint == null ? "" : k.hint;
        popupValues[2] = k.payload.toLowerCase(Locale.ROOT);
        popupCaptions[0] = "大写";
        popupCaptions[1] = "符号";
        popupCaptions[2] = "小写";
        popupCount = 3;
        popupIndex = 1;
        popupOpen = true;
        k.pressed = false;
        computePopupRects(k);
        popupIndex = selectionForPopup(lastTouchX, k);
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        invalidate();
    }

    private void openPunctuationPopup(Key k) {
        if (k == null || k.payload == null || k.payload.isEmpty()) return;
        if (k.choices != null && k.choices.length > 0) {
            popupCount = Math.min(k.choices.length, popupValues.length);
            for (int i = 0; i < popupCount; i++) {
                popupValues[i] = k.choices[i];
                popupCaptions[i] = "";
            }
            popupIndex = Math.min(1, popupCount - 1);
        } else {
            popupValues[0] = k.payload;
            popupValues[1] = k.hint == null ? "" : k.hint;
            popupValues[2] = null;
            popupCaptions[0] = "";
            popupCaptions[1] = "";
            popupCaptions[2] = "";
            popupCount = 2;
            popupIndex = 1;
        }
        popupOpen = true;
        k.pressed = false;
        computePopupRects(k);
        popupIndex = selectionForPopup(lastTouchX, k);
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        invalidate();
    }

    private void computePopupRects(Key k) {
        float density = getResources().getDisplayMetrics().density;
        float scale = heightScale;
        float pad = 4f * density * scale;
        float gap = 3f * density * scale;
        float cellW = 52f * density * scale;
        float cellH = 44f * density * scale;
        float totalW = pad * 2 + cellW * popupCount + gap * (popupCount - 1);
        float titleHeight = 11f * density * scale;
        float titleGap = 2f * density * scale;
        float totalH = pad * 2 + titleHeight + titleGap + cellH;
        float x = k.rect.centerX() - totalW / 2f;
        float minX = density;
        float maxX = getWidth() - density - totalW;
        if (x < minX) x = minX;
        if (x > maxX) x = maxX;
        float y = k.rect.top - 4f * density * scale - totalH;
        if (y < density) y = k.rect.bottom + 4f * density * scale;
        if (y + totalH > getHeight() - density) y = getHeight() - density - totalH;
        if (y < density) y = density;
        popupPanel.set(x, y, x + totalW, y + totalH);
        float cellsTop = y + pad + titleHeight + titleGap;
        for (int i = 0; i < popupCount; i++) {
            float left = x + pad + i * (cellW + gap);
            popupRects[i].set(left, cellsTop, left + cellW, cellsTop + cellH);
        }
    }

    private int selectionForPopup(float fingerX, Key k) {
        float density = getResources().getDisplayMetrics().density;
        float threshold = Math.max(8f * density,
                Math.min(24f * density * heightScale, k.rect.width() * 0.42f));
        if (popupCount > 3) threshold *= 0.75f;
        float dx = fingerX - downX;
        if (popupCount <= 2) {
            return dx < -threshold ? 0 : 1;
        }
        int steps = (int) Math.floor(Math.abs(dx) / threshold);
        if (dx < 0) {
            return Math.max(0, 1 - steps);
        }
        return Math.min(popupCount - 1, 1 + steps);
    }

    private void closePopup() {
        if (popupOpen) {
            popupOpen = false;
            popupIndex = 1;
            invalidate();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                closePopup();
                Key k = findKey(event.getX(), event.getY());
                if (k == null) return false;
                activeKey = k;
                downX = event.getX();
                downY = event.getY();
                lastTouchX = downX;
                lastTouchY = downY;
                longPressFired = false;
                repeatFired = false;
                backspaceClearTriggered = false;
                hideGestureTriggered = false;
                k.pressed = true;
                invalidate();
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                if (k.repeatable || k.action == KeyAction.SPACE
                        || (k.action == KeyAction.LETTER
                        && k.hint != null && !k.hint.isEmpty())
                        || (k.action == KeyAction.PUNCTUATION
                        && k.hint != null && !k.hint.isEmpty())) {
                    handler.postDelayed(longPressRunnable, 420);
                }
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                if (popupOpen && activeKey != null) {
                    int newIndex = selectionForPopup(lastTouchX, activeKey);
                    if (newIndex != popupIndex) {
                        popupIndex = newIndex;
                        invalidate();
                    }
                    return true;
                }
                if (activeKey == null) return true;
                if (activeKey.action == KeyAction.SPACE && longPressFired) {
                    if (callbacks != null) callbacks.onVoiceMove(lastTouchX, lastTouchY);
                    return true;
                }
                if (hideGestureTriggered) return true;
                // Any key can be swiped downward to hide the keyboard. Space
                // long-press is exempt above because it is the voice gesture.
                {
                    float density = getResources().getDisplayMetrics().density;
                    float down = lastTouchY - downY;
                    float dx = lastTouchX - downX;
                    float threshold = Math.max(28f * density, 20f * density * heightScale);
                    if (down > threshold && down > Math.abs(dx) * 1.2f) {
                        hideGestureTriggered = true;
                        clearTimers();
                        activeKey.pressed = false;
                        invalidate();
                        if (Prefs.isSwipeDownHideEnabled(getContext())) {
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                            if (callbacks != null) callbacks.onHideKeyboard();
                        }
                        return true;
                    }
                }
                if (activeKey.action == KeyAction.BACKSPACE
                        && (longPressFired || repeatFired)
                        && !backspaceClearTriggered) {
                    float density = getResources().getDisplayMetrics().density;
                    float up = downY - lastTouchY;
                    float dx = lastTouchX - downX;
                    float threshold = Math.max(28f * density, 20f * density * heightScale);
                    if (up > threshold && up > Math.abs(dx) * 1.2f) {
                        if (!Prefs.isDeleteSwipeUpEnabled(getContext())) return true;
                        backspaceClearTriggered = true;
                        clearTimers();
                        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        if (callbacks != null) callbacks.onDeleteAllBeforeCursor();
                        return true;
                    }
                }
                if (!longPressFired && !repeatFired) {
                    float dx = lastTouchX - downX;
                    float dy = lastTouchY - downY;
                    float slop = 30 * getResources().getDisplayMetrics().density;
                    if (dx * dx + dy * dy > slop * slop) {
                        // Too far for a long press, but keep the key active so
                        // a sloppy tap still yields the originally pressed key.
                        clearTimers();
                    }
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                Key k = activeKey;
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                if (popupOpen) {
                    String value = popupIndex >= 0 && popupIndex < popupCount
                            ? popupValues[popupIndex] : null;
                    closePopup();
                    clearTimers();
                    if (k != null) k.pressed = false;
                    activeKey = null;
                    longPressFired = false;
                    repeatFired = false;
                    backspaceClearTriggered = false;
                    invalidate();
                    if (value != null) dispatchText(value);
                    return true;
                }
                if (k == null) return false;
                boolean voiceActive = k.action == KeyAction.SPACE && longPressFired;
                boolean fired = longPressFired || repeatFired;
                boolean hideTriggered = hideGestureTriggered;
                clearTimers();
                k.pressed = false;
                activeKey = null;
                longPressFired = false;
                repeatFired = false;
                backspaceClearTriggered = false;
                hideGestureTriggered = false;
                invalidate();
                if (voiceActive) {
                    if (callbacks != null) callbacks.onVoiceEnd(lastTouchX, lastTouchY);
                } else if (!fired && !hideTriggered) {
                    dispatch(k);
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL: {
                boolean voiceActive = activeKey != null
                        && activeKey.action == KeyAction.SPACE && longPressFired;
                clearTimers();
                closePopup();
                longPressFired = false;
                repeatFired = false;
                backspaceClearTriggered = false;
                hideGestureTriggered = false;
                if (activeKey != null) {
                    activeKey.pressed = false;
                    activeKey = null;
                    invalidate();
                }
                if (voiceActive && callbacks != null) callbacks.onVoiceCancel();
                return true;
            }
            default:
                return super.onTouchEvent(event);
        }
    }

    private void clearTimers() {
        handler.removeCallbacks(longPressRunnable);
    }

    @Override
    protected void onDetachedFromWindow() {
        clearTimers();
        closePopup();
        super.onDetachedFromWindow();
    }

    private Key findKey(float x, float y) {
        for (Row row : rows) {
            for (Key k : row.keys) {
                if (k.action != null && k.hitRect.contains(x, y)) return k;
            }
        }
        for (Key k : extraKeys) {
            if (k.action != null && k.hitRect.contains(x, y)) {
                return k;
            }
        }
        return null;
    }

    private void dispatch(Key k) {
        if (callbacks == null) return;
        KeyAction action = k.action;
        if (action == null) return;
        switch (action) {
            case LETTER:
                if (k.payload != null && !k.payload.isEmpty()) callbacks.onLetter(k.payload.charAt(0));
                break;
            case T9_DIGIT:
                try {
                    callbacks.onT9Digit(Integer.parseInt(k.payload));
                } catch (RuntimeException ignored) {
                }
                break;
            case SHIFT:
                callbacks.onShift();
                break;
            case BACKSPACE:
                callbacks.onBackspace();
                break;
            case SPACE:
                callbacks.onSpace();
                break;
            case ENTER:
                callbacks.onEnter();
                break;
            case PUNCTUATION:
                callbacks.onPunctuation(k.payload);
                break;
            case INSERT_TEXT:
                dispatchText(k.payload);
                break;
            case EQUALS:
                callbacks.onEquals();
                break;
            case OPEN_SYMBOL:
                callbacks.onOpenSymbols();
                break;
            case OPEN_NUMBER:
                callbacks.onOpenNumbers();
                break;
            case TOGGLE_LANGUAGE:
                callbacks.onToggleLanguage();
                break;
            case OPEN_HANDWRITING:
                callbacks.onOpenHandwriting();
                break;
            case OPEN_CN_QWERTY:
                callbacks.onOpenCnQwerty();
                break;
            case OPEN_CN_T9:
                callbacks.onOpenCnT9();
                break;
            case BACK:
                callbacks.onBack();
                break;
            case SYMBOL_MORE:
                callbacks.onSymbolMore();
                break;
            case SWITCH_IME:
                callbacks.onSwitchInputMode();
                break;
            case CLEAR_COMPOSITION:
                callbacks.onClearComposition();
                break;
            default:
                break;
        }
    }

    private void dispatchText(String text) {
        if (callbacks != null && text != null && !text.isEmpty()) {
            callbacks.onInsertText(text);
        }
    }
}
