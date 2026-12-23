package com.local.qingyuime.ime;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import com.local.qingyuime.UiPalette;

/** Offline emoji grid with the same vertical scrolling feel as the symbol panel. */
public final class EmojiPanelView extends View {
    private static final String[] EMOJIS = {
            "😀","😃","😄","😁","😆","😅","😂","🤣",
            "😊","😇","🙂","🙃","😉","😌","😍","🥰",
            "😘","😗","😙","😚","😋","😛","😝","😜",
            "🤪","🤨","🧐","🤓","😎","🤩","🥳","😏",
            "😒","😞","😔","😟","😕","🙁","☹️","😣",
            "😖","😫","😩","🥺","😢","😭","😤","😠",
            "😡","🤬","🤯","😳","🥵","🥶","😱","😨",
            "👍","👎","👌","✌️","🤞","❤️","💔","🔥"
    };
    private static final int COLS = 6;
    private static final int VISIBLE_ROWS = 5;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF gridRect = new RectF();
    private final RectF backRect = new RectF();
    private final RectF deleteRect = new RectF();

    private InputCallbacks callbacks;
    private UiPalette palette = UiPalette.LIGHT;
    private float heightScale = 1f;
    private float cellWidth;
    private float cellHeight;
    private float scrollY;
    private float maxScroll;
    private float downY;
    private float downScroll;
    private int pressedIndex = -1;
    private int pressedAction = 0; // 1 = back, 2 = delete
    private boolean scrolling;

    public EmojiPanelView(Context context) {
        super(context);
        setWillNotDraw(false);
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dp(1f));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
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
        float actionHeight = dp(30f * heightScale);
        float actionInset = dp(6f);
        float bottom = h - margin;
        float half = (w - 2 * margin - gap) / 2f;
        backRect.set(margin + actionInset, bottom - actionHeight,
                margin + half - actionInset, bottom);
        deleteRect.set(margin + half + gap + actionInset, bottom - actionHeight,
                w - margin - actionInset, bottom);
        gridRect.set(margin, margin, w - margin, backRect.top - gap);
        cellWidth = gridRect.width() / COLS;
        cellHeight = gridRect.height() / VISIBLE_ROWS;
        updateMaxScroll();
    }

    private void updateMaxScroll() {
        int rows = (EMOJIS.length + COLS - 1) / COLS;
        float contentHeight = rows * cellHeight;
        maxScroll = Math.max(0f, contentHeight - gridRect.height());
        if (scrollY > maxScroll) scrollY = maxScroll;
        if (scrollY < 0f) scrollY = 0f;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(palette.keyboardBg);
        float radius = dp(10f * heightScale);
        fillPaint.setColor(palette.keyBg);
        canvas.drawRoundRect(gridRect, radius, radius, fillPaint);
        if ((palette.keyStroke >>> 24) != 0) {
            strokePaint.setColor(palette.keyStroke);
            canvas.drawRoundRect(gridRect, radius, radius, strokePaint);
        }
        int rows = (EMOJIS.length + COLS - 1) / COLS;
        float density = getResources().getDisplayMetrics().scaledDensity;
        textPaint.setTextSize(21f * density * heightScale);
        textPaint.setColor(palette.text);
        float top = gridRect.top - scrollY;
        for (int i = 0; i < EMOJIS.length; i++) {
            int row = i / COLS;
            int col = i % COLS;
            float x = gridRect.left + col * cellWidth;
            float y = top + row * cellHeight;
            if (y + cellHeight <= gridRect.top || y >= gridRect.bottom) continue;
            if (i == pressedIndex && !scrolling) {
                fillPaint.setColor(palette.pressedKeyBg);
                fillPaint.setAlpha(130);
                float inset = dp(4f);
                canvas.drawRoundRect(new RectF(x + inset, y + inset,
                        x + cellWidth - inset, y + cellHeight - inset),
                        dp(8f * heightScale), dp(8f * heightScale), fillPaint);
                fillPaint.setAlpha(255);
            }
            RectF cell = new RectF(x, y, x + cellWidth, y + cellHeight);
            drawCentered(canvas, EMOJIS[i], cell, textPaint);
        }

        fillPaint.setColor(palette.railBg);
        canvas.drawRoundRect(backRect, radius, radius, fillPaint);
        canvas.drawRoundRect(deleteRect, radius, radius, fillPaint);
        if (pressedAction == 1 || pressedAction == 2) {
            fillPaint.setColor(palette.pressedKeyBg);
            fillPaint.setAlpha(130);
            canvas.drawRoundRect(pressedAction == 1 ? backRect : deleteRect,
                    radius, radius, fillPaint);
            fillPaint.setAlpha(255);
        }
        labelPaint.setColor(palette.text);
        labelPaint.setTextSize(13f * density * heightScale);
        drawCentered(canvas, "返回", backRect, labelPaint);
        drawCentered(canvas, "删除", deleteRect, labelPaint);
    }

    private void drawCentered(Canvas canvas, String text, RectF rect, Paint paint) {
        Paint.FontMetrics fm = paint.getFontMetrics();
        float y = rect.centerY() - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(text, rect.centerX(), y, paint);
    }

    private int emojiAt(float x, float y) {
        float localY = y - gridRect.top + scrollY;
        int row = (int) Math.floor(localY / cellHeight);
        int col = (int) Math.floor((x - gridRect.left) / cellWidth);
        if (row < 0 || col < 0 || col >= COLS) return -1;
        int index = row * COLS + col;
        return index < EMOJIS.length ? index : -1;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                clearPressed();
                if (gridRect.contains(x, y)) {
                    int index = emojiAt(x, y);
                    if (index >= 0) {
                        pressedIndex = index;
                        downY = y;
                        downScroll = scrollY;
                        scrolling = false;
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        invalidate();
                    }
                    return true;
                }
                if (backRect.contains(x, y)) {
                    pressedAction = 1;
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    invalidate();
                    return true;
                }
                if (deleteRect.contains(x, y)) {
                    pressedAction = 2;
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    invalidate();
                    return true;
                }
                return false;
            case MotionEvent.ACTION_MOVE:
                if (pressedIndex >= 0) {
                    float dy = y - downY;
                    if (Math.abs(dy) > dp(10f) && maxScroll > 0f) {
                        scrolling = true;
                        scrollY = Math.max(0f, Math.min(maxScroll, downScroll - dy));
                        invalidate();
                    }
                    return true;
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (pressedIndex >= 0) {
                    int index = pressedIndex;
                    boolean wasScrolling = scrolling;
                    clearPressed();
                    if (!wasScrolling && index >= 0 && index < EMOJIS.length) {
                        if (callbacks != null) callbacks.onInsertText(EMOJIS[index]);
                    }
                    return true;
                }
                if (pressedAction != 0) {
                    int action = pressedAction;
                    pressedAction = 0;
                    if (action == 1 && backRect.contains(x, y) && callbacks != null) {
                        callbacks.onBack();
                    } else if (action == 2 && deleteRect.contains(x, y) && callbacks != null) {
                        callbacks.onBackspace();
                    }
                    invalidate();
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
        pressedIndex = -1;
        pressedAction = 0;
        scrolling = false;
        invalidate();
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
