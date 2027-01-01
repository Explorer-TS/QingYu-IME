package com.local.qingyuime.ime;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import com.local.qingyuime.Prefs;
import com.local.qingyuime.UiPalette;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Reference-style symbol picker: four categories on the left, a lock button
 * for continuous symbol input and 返回 below it. The 4-column grid scrolls
 * vertically through each category (5 rows are visible at a time).
 */
public final class SymbolPanelView extends View {
    private static final String USAGE_PREFS = "qingyu_symbol_usage";
    private static final String USAGE_PREFIX = "u:";
    private static final String[] CATEGORY_NAMES = {"常用", "中文", "英文", "网络"};
    private static final String[][] SYMBOLS = {
            {"，", "。", "…", "（", "）", "“", "”", "@", "#", "/", ".com", "~", ":", ";", "-", "%", "¥", "'", "、", "！", "？", "‘", "’", "《", "》", "【", "】", "〈", "〉", "「", "」", "『", "』", "《", "》", "—", "……", "·", "～", "$", "&", "*", "+", "=", "_", "|", "\\", "<", ">", "^", "©", "®", "™", "°", "±", "×", "÷", "√", "∞", "≈", "≠", "≤", "≥", "→", "←", "↑", "↓", "•", "○", "●", "◇", "◆", "□", "■", "△", "▲", "☆", "★", "♪", "♫", "☎", "✈", "♀", "♂", "§", "¶", "†", "‡", "‰", "′", "″"},
            {"，", "。", "？", "！", "、", "；", "：", "…", "（", "）", "《", "》", "【", "】", "“", "”", "‘", "’", "—", "·", "〔", "〕", "〈", "〉", "「", "」", "『", "』", "（", "）", "【", "】", "《", "》", "，", "。", "：", "；", "？", "！", "……", "～～", "——", "·", "、", "〃", "々", "〇", "　"},
            {"!", "?", ".", ",", ":", ";", "\"", "'", "(", ")", "[", "]", "{", "}", "<", ">", "/", "\\", "@", "#", "$", "%", "^", "&", "*", "_", "-", "+", "=", "|", "~", "`", "©", "®", "™", "§", "°", "±", "×", "÷", "¥", "€", "£", "¢", "·", "•", "…", "–", "—", "“", "”", "‘", "’"},
            {"@", ".com", ".cn", ".net", ".org", ".gov", ".edu", "www.", "http://", "https://", "ftp://", ".cc", ".tv", ".me", ".io", ".top", ".xyz", ".club", ".site", ".online", ".shop", ".info", ".biz", ".vip", ".work", ".ink", ".art", ".app", ".dev", ".ai", ".co", ".hk", ".tw", ".jp", ".kr", ".uk", ".de", ".fr", ".ru", "qq.com", "gmail.com", "163.com", "126.com", "outlook.com", "foxmail.com", ".com.cn", ".net.cn", ".org.cn", ".gov.cn", ".edu.cn", "+86", "mailto:", "tel:", "www.", "http://", "https://"},
    };

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF railRect = new RectF();
    private final RectF gridRect = new RectF();
    private final RectF tabsRect = new RectF();
    private final RectF numRect = new RectF();
    private final RectF backRect = new RectF();
    private final RectF[] categoryRects = {new RectF(), new RectF(), new RectF(), new RectF()};
    private final Path clipPath = new Path();
    private final Map<String, Integer> usageCounts = new HashMap<>();
    private final String[][] orderedSymbols = new String[SYMBOLS.length][];

    private InputCallbacks callbacks;
    private UiPalette palette = UiPalette.LIGHT;
    private float heightScale = 1f;
    private int category = 0;
    private int pressedSymbol = -1;
    private int pressedCategory = -1;
    private int pressedRailAction = 0; // 1 = 123, 2 = back
    private float downX;
    private float downY;
    private float downScroll;
    private float scrollY;
    private float maxScroll;
    private float cellWidth;
    private float cellHeight;
    private boolean scrolling;
    private boolean swiping;
    private SharedPreferences usagePrefs;

    public SymbolPanelView(Context context) {
        super(context);
        setWillNotDraw(false);
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dp(1f));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        usagePrefs = context.getSharedPreferences(USAGE_PREFS, Context.MODE_PRIVATE);
        loadUsageCounts();
        rebuildOrderedSymbols();
    }

    public void setInputCallbacks(InputCallbacks callbacks) {
        this.callbacks = callbacks;
    }

    public void setPalette(UiPalette palette) {
        if (palette == null) return;
        this.palette = palette;
        invalidate();
    }

    public void setHeightScale(float scale) {
        this.heightScale = Math.max(0.5f, scale);
        requestLayout();
        invalidate();
    }

    private void loadUsageCounts() {
        Map<String, ?> saved = usagePrefs.getAll();
        for (Map.Entry<String, ?> entry : saved.entrySet()) {
            String key = entry.getKey();
            if (key == null || !key.startsWith(USAGE_PREFIX)) continue;
            Object value = entry.getValue();
            if (value instanceof Number) {
                usageCounts.put(key.substring(USAGE_PREFIX.length()),
                        ((Number) value).intValue());
            }
        }
    }

    private int usageCount(String symbol) {
        Integer count = usageCounts.get(symbol);
        return count == null ? 0 : count;
    }

    /** Deduplicate each category, then stable-sort by usage count (descending). */
    private void rebuildOrderedSymbols() {
        for (int c = 0; c < SYMBOLS.length; c++) {
            LinkedHashSet<String> unique = new LinkedHashSet<>();
            Collections.addAll(unique, SYMBOLS[c]);
            List<String> sorted = new ArrayList<>(unique);
            Collections.sort(sorted, (a, b) -> Integer.compare(
                    usageCount(b), usageCount(a)));
            orderedSymbols[c] = sorted.toArray(new String[0]);
        }
    }

    private void recordSymbolUsage(String symbol) {
        if (symbol == null || symbol.isEmpty()) return;
        int count = usageCount(symbol) + 1;
        if (count > 100000) count = 100000;
        usageCounts.put(symbol, count);
        usagePrefs.edit().putInt(USAGE_PREFIX + symbol, count).apply();
        rebuildOrderedSymbols();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (width == 0) width = Math.round(320 * getResources().getDisplayMetrics().density);
        setMeasuredDimension(width, Math.round(dp(KeyboardView.STANDARD_HEIGHT_DP * heightScale)));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float margin = dp(4f);
        float gap = dp(4f);
        float railWidth = Math.max(dp(56f), w * 0.165f);
        railRect.set(margin, margin, margin + railWidth, h - margin);
        gridRect.set(railRect.right + gap, margin, w - margin, h - margin);

        float pillGap = dp(4f * heightScale);
        float pillHeight = Math.max(dp(28f * heightScale), railRect.height() * 0.12f);
        float tabsHeight = railRect.height() - 2 * pillHeight - 2 * pillGap;
        tabsRect.set(railRect.left, railRect.top, railRect.right, railRect.top + tabsHeight);
        float tabHeight = tabsHeight / 4f;
        for (int i = 0; i < 4; i++) {
            categoryRects[i].set(tabsRect.left, tabsRect.top + i * tabHeight,
                    tabsRect.right, tabsRect.top + (i + 1) * tabHeight);
        }
        numRect.set(railRect.left, tabsRect.bottom + pillGap, railRect.right,
                tabsRect.bottom + pillGap + pillHeight);
        backRect.set(railRect.left, numRect.bottom + pillGap, railRect.right,
                numRect.bottom + pillGap + pillHeight);

        cellWidth = gridRect.width() / 4f;
        cellHeight = gridRect.height() / 5f;
        updateMaxScroll();
    }

    private void updateMaxScroll() {
        int rows = (orderedSymbols[category].length + 3) / 4;
        float contentHeight = rows * cellHeight;
        maxScroll = Math.max(0f, contentHeight - gridRect.height());
        if (scrollY > maxScroll) scrollY = maxScroll;
        if (scrollY < 0f) scrollY = 0f;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(palette.keyboardBg);
        float scale = heightScale;
        float radius = dp(11f * scale);

        // Left rail: category tabs, lock, 返回.
        fillPaint.setColor(palette.railBg);
        canvas.drawRoundRect(tabsRect, radius, radius, fillPaint);
        clipPath.reset();
        clipPath.addRoundRect(tabsRect, radius, radius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clipPath);
        fillPaint.setColor(palette.railActiveBg);
        canvas.drawRect(categoryRects[category], fillPaint);
        canvas.restore();
        labelPaint.setColor(palette.text);
        labelPaint.setTextSize(16f * getResources().getDisplayMetrics().scaledDensity * scale);
        for (int i = 0; i < 4; i++) {
            drawCenteredText(canvas, CATEGORY_NAMES[i], categoryRects[i], labelPaint);
        }

        fillPaint.setColor(palette.railBg);
        canvas.drawRoundRect(numRect, radius, radius, fillPaint);
        canvas.drawRoundRect(backRect, radius, radius, fillPaint);
        labelPaint.setTextSize(14f * getResources().getDisplayMetrics().scaledDensity * scale);
        drawCenteredText(canvas, "123", numRect, labelPaint);
        drawCenteredText(canvas, "返回", backRect, labelPaint);

        // 4x5 scrolling symbol grid.
        fillPaint.setColor(palette.keyBg);
        canvas.drawRoundRect(gridRect, radius, radius, fillPaint);
        if ((palette.keyStroke >>> 24) != 0) {
            strokePaint.setColor(palette.keyStroke);
            strokePaint.setStrokeWidth(Math.max(1f, dp(1f)));
            canvas.drawRoundRect(gridRect, radius, radius, strokePaint);
        }
        clipPath.reset();
        clipPath.addRoundRect(gridRect, radius, radius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clipPath);
        strokePaint.setColor(palette.divider);
        strokePaint.setStrokeWidth(Math.max(1f, dp(1f)));
        for (int col = 1; col < 4; col++) {
            float x = gridRect.left + col * cellWidth;
            canvas.drawLine(x, gridRect.top, x, gridRect.bottom, strokePaint);
        }
        String[] symbols = orderedSymbols[category];
        int rows = (symbols.length + 3) / 4;
        float top = gridRect.top - scrollY;
        for (int row = 0; row <= rows; row++) {
            float y = top + row * cellHeight;
            if (y >= gridRect.top && y <= gridRect.bottom) {
                canvas.drawLine(gridRect.left, y, gridRect.right, y, strokePaint);
            }
        }
        float sd = getResources().getDisplayMetrics().scaledDensity;
        for (int i = 0; i < symbols.length; i++) {
            int row = i / 4;
            int col = i % 4;
            float x = gridRect.left + col * cellWidth;
            float y = top + row * cellHeight;
            if (y + cellHeight <= gridRect.top || y >= gridRect.bottom) continue;
            if (i == pressedSymbol && !scrolling && !swiping) {
                fillPaint.setColor(palette.pressedKeyBg);
                fillPaint.setAlpha(110);
                float inset = dp(4f);
                canvas.drawRoundRect(new RectF(x + inset, y + inset,
                        x + cellWidth - inset, y + cellHeight - inset),
                        dp(8f * scale), dp(8f * scale), fillPaint);
                fillPaint.setAlpha(255);
            }
            String s = symbols[i];
            textPaint.setColor(palette.text);
            textPaint.setTextSize((s.length() > 1 ? 15f : 20f) * sd * scale);
            drawCenteredText(canvas, s, new RectF(x, y, x + cellWidth, y + cellHeight), textPaint);
        }
        canvas.restore();
    }

    private void drawCenteredText(Canvas canvas, String text, RectF rect, Paint paint) {
        Paint.FontMetrics fm = paint.getFontMetrics();
        float y = rect.centerY() - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(text, rect.centerX(), y, paint);
    }

    private int symbolAt(float x, float y) {
        String[] symbols = orderedSymbols[category];
        float localY = y - gridRect.top + scrollY;
        int row = (int) Math.floor(localY / cellHeight);
        int col = (int) Math.floor((x - gridRect.left) / cellWidth);
        if (row < 0 || row >= (symbols.length + 3) / 4) return -1;
        if (col < 0 || col >= 4) return -1;
        int index = row * 4 + col;
        return index < symbols.length ? index : -1;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                clearPressed();
                if (gridRect.contains(x, y)) {
                    int index = symbolAt(x, y);
                    if (index >= 0) {
                        pressedSymbol = index;
                        downX = x;
                        downY = y;
                        downScroll = scrollY;
                        scrolling = false;
                        swiping = false;
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        invalidate();
                    }
                    return true;
                }
                for (int i = 0; i < 4; i++) {
                    if (categoryRects[i].contains(x, y)) {
                        pressedCategory = i;
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        return true;
                    }
                }
                if (numRect.contains(x, y)) {
                    pressedRailAction = 1;
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    return true;
                }
                if (backRect.contains(x, y)) {
                    pressedRailAction = 2;
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    return true;
                }
                return false;
            case MotionEvent.ACTION_MOVE:
                if (pressedSymbol >= 0) {
                    float dx = x - downX;
                    float dy = y - downY;
                    float hideThreshold = Math.max(dp(28f * heightScale),
                            dp(20f * heightScale));
                    if (!scrolling && !swiping && dy > hideThreshold
                            && dy > Math.abs(dx) * 1.2f && downScroll <= 0.5f) {
                        clearPressed();
                        if (Prefs.isSwipeDownHideEnabled(getContext())) {
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                            if (callbacks != null) callbacks.onHideKeyboard();
                        }
                        return true;
                    }
                    if (!scrolling && !swiping) {
                        float swipeThreshold = Math.max(dp(26f * heightScale),
                                gridRect.width() * 0.07f);
                        if (Math.abs(dx) > swipeThreshold && Math.abs(dx) > Math.abs(dy)) {
                            swiping = true;
                            pressedSymbol = -1;
                            changeCategory(category + (dx < 0 ? 1 : -1));
                            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                            return true;
                        }
                        if (Math.abs(dy) > dp(10f) && Math.abs(dy) > Math.abs(dx)
                                && maxScroll > 0f) {
                            scrolling = true;
                        }
                    }
                    if (scrolling) {
                        scrollY = Math.max(0f, Math.min(maxScroll, downScroll - dy));
                        invalidate();
                    }
                    return true;
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (pressedSymbol >= 0) {
                    int index = pressedSymbol;
                    boolean wasScrolling = scrolling;
                    boolean wasSwiping = swiping;
                    clearPressed();
                    if (!wasScrolling && !wasSwiping && index >= 0) {
                        String[] symbols = orderedSymbols[category];
                        if (index < symbols.length) {
                            String symbol = symbols[index];
                            recordSymbolUsage(symbol);
                            if (callbacks != null) {
                                callbacks.onInsertText(symbol);
                                callbacks.onBack();
                            }
                        }
                    }
                    return true;
                }
                if (pressedCategory >= 0) {
                    int tab = pressedCategory;
                    pressedCategory = -1;
                    if (categoryRects[tab].contains(x, y)) {
                        changeCategory(tab);
                    }
                    return true;
                }
                if (pressedRailAction != 0) {
                    int action = pressedRailAction;
                    pressedRailAction = 0;
                    if (action == 1 && numRect.contains(x, y) && callbacks != null) {
                        callbacks.onOpenNumbers();
                    } else if (action == 2 && backRect.contains(x, y) && callbacks != null) {
                        callbacks.onBack();
                    }
                    return true;
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                clearPressed();
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    private void clearPressed() {
        pressedSymbol = -1;
        pressedCategory = -1;
        pressedRailAction = 0;
        swiping = false;
        scrolling = false;
        invalidate();
    }

    private void changeCategory(int newCategory) {
        int n = CATEGORY_NAMES.length;
        int normalized = ((newCategory % n) + n) % n;
        if (normalized != category) {
            category = normalized;
            scrollY = 0f;
            updateMaxScroll();
            invalidate();
        } else {
            scrollY = 0f;
            updateMaxScroll();
            invalidate();
        }
    }
}
