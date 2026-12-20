package com.local.qingyuime.ime;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import com.local.qingyuime.UiPalette;

/**
 * Symbol panel modelled after the reference screenshot: category tabs on the
 * left, a flat 4x5 punctuation grid on the right. Categories can be changed
 * either by tapping a tab or by swiping the grid horizontally; there is no
 * "show more" (更多) button.
 */
public final class SymbolPanelView extends View {
    private static final String[] CATEGORY_NAMES = {"常用", "中文", "英文", "网络"};
    private static final String[][] SYMBOLS = {
            {"!", "?", ".", "—",
                    "】", "【", "”", "+",
                    "=", "[", "]", "/",
                    "、", "《", "》", "·",
                    "，", "。", "…", "（"},
            {"，", "。", "？", "！", "、", "；", "：", "…",
                    "（", "）", "《", "》", "【", "】", "“", "”",
                    "‘", "’", "—", "·"},
            {"!", "?", ".", ",", ":", ";", "\"", "'",
                    "(", ")", "[", "]", "{", "}", "<", ">",
                    "/", "\\", "@", "#"},
            {"@", "#", "￥", "%", "&", "*", "~", "^",
                    "_", "-", "+", "=", "/", "\\", "|", ":",
                    "…", "(", ")", "【"}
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
    private final RectF[] cells = new RectF[20];
    private final Path clipPath = new Path();

    private InputCallbacks callbacks;
    private UiPalette palette = UiPalette.LIGHT;
    private float heightScale = 1f;
    private int category = 0;
    private int pressedCell = -1;
    private int pressedCategory = -1;
    private int pressedRailAction = 0; // 1 = 123, 2 = 返回
    private float downX;
    private float downY;
    private boolean swiping;

    public SymbolPanelView(Context context) {
        super(context);
        setWillNotDraw(false);
        for (int i = 0; i < cells.length; i++) cells[i] = new RectF();
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dp(1f));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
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

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (width == 0) width = Math.round(320 * getResources().getDisplayMetrics().density);
        // 54dp candidate strip + 188dp keys = this height, so the keyboard
        // window does not jump when the candidate strip is hidden for symbols.
        setMeasuredDimension(width, Math.round(dp(242f * heightScale)));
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

        float cw = gridRect.width() / 4f;
        float ch = gridRect.height() / 5f;
        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 4; col++) {
                int i = row * 4 + col;
                cells[i].set(gridRect.left + col * cw, gridRect.top + row * ch,
                        gridRect.left + (col + 1) * cw, gridRect.top + (row + 1) * ch);
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(palette.keyboardBg);
        float scale = heightScale;
        float radius = dp(11f * scale);

        // Left rail: four category tabs in one rounded group.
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

        // The lock slot from the reference is used for a handy 123 shortcut.
        fillPaint.setColor(palette.railBg);
        canvas.drawRoundRect(numRect, radius, radius, fillPaint);
        canvas.drawRoundRect(backRect, radius, radius, fillPaint);
        labelPaint.setTextSize(14f * getResources().getDisplayMetrics().scaledDensity * scale);
        drawCenteredText(canvas, "123", numRect, labelPaint);
        drawCenteredText(canvas, "返回", backRect, labelPaint);

        // Flat symbol grid: one rounded panel with thin internal dividers.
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
        float cellW = gridRect.width() / 4f;
        float cellH = gridRect.height() / 5f;
        for (int col = 1; col < 4; col++) {
            float x = gridRect.left + col * cellW;
            canvas.drawLine(x, gridRect.top, x, gridRect.bottom, strokePaint);
        }
        for (int row = 1; row < 5; row++) {
            float y = gridRect.top + row * cellH;
            canvas.drawLine(gridRect.left, y, gridRect.right, y, strokePaint);
        }
        if (pressedCell >= 0 && !swiping) {
            fillPaint.setColor(palette.pressedKeyBg);
            fillPaint.setAlpha(110);
            RectF r = cells[pressedCell];
            float inset = dp(4f);
            canvas.drawRoundRect(new RectF(r.left + inset, r.top + inset,
                    r.right - inset, r.bottom - inset), dp(8f * scale), dp(8f * scale), fillPaint);
            fillPaint.setAlpha(255);
        }
        canvas.restore();

        String[] symbols = SYMBOLS[category];
        float sd = getResources().getDisplayMetrics().scaledDensity;
        for (int i = 0; i < cells.length; i++) {
            String s = i < symbols.length ? symbols[i] : "";
            textPaint.setColor(palette.text);
            textPaint.setTextSize((s.length() > 1 ? 15f : 20f) * sd * scale);
            drawCenteredText(canvas, s, cells[i], textPaint);
        }
    }

    private void drawCenteredText(Canvas canvas, String text, RectF rect, Paint paint) {
        Paint.FontMetrics fm = paint.getFontMetrics();
        float y = rect.centerY() - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(text, rect.centerX(), y, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                clearPressed();
                if (gridRect.contains(x, y)) {
                    for (int i = 0; i < cells.length; i++) {
                        if (cells[i].contains(x, y)) {
                            pressedCell = i;
                            downX = x;
                            downY = y;
                            swiping = false;
                            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                            invalidate();
                            return true;
                        }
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
            }
            case MotionEvent.ACTION_MOVE: {
                if (pressedCell >= 0 && !swiping) {
                    float dx = x - downX;
                    float dy = y - downY;
                    // Swipe down on any symbol key hides the keyboard.
                    float hideThreshold = Math.max(dp(28f * heightScale),
                            dp(20f * heightScale));
                    if (dy > hideThreshold && dy > Math.abs(dx) * 1.2f) {
                        clearPressed();
                        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        if (callbacks != null) callbacks.onHideKeyboard();
                        return true;
                    }
                    float threshold = Math.max(dp(26f * heightScale), gridRect.width() * 0.07f);
                    if (Math.abs(dx) > threshold && Math.abs(dx) > Math.abs(dy)) {
                        swiping = true;
                        changeCategory(category + (dx < 0 ? 1 : -1));
                        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    }
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                if (pressedCell >= 0) {
                    int cell = pressedCell;
                    boolean wasSwiping = swiping;
                    clearPressed();
                    if (!wasSwiping && cell >= 0) {
                        String[] symbols = SYMBOLS[category];
                        if (cell < symbols.length && callbacks != null) {
                            callbacks.onInsertText(symbols[cell]);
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
            }
            case MotionEvent.ACTION_CANCEL: {
                clearPressed();
                return true;
            }
            default:
                return super.onTouchEvent(event);
        }
    }

    private void clearPressed() {
        pressedCell = -1;
        pressedCategory = -1;
        pressedRailAction = 0;
        swiping = false;
        invalidate();
    }

    private void changeCategory(int newCategory) {
        int n = CATEGORY_NAMES.length;
        int normalized = ((newCategory % n) + n) % n;
        if (normalized != category) {
            category = normalized;
            invalidate();
        }
    }
}
