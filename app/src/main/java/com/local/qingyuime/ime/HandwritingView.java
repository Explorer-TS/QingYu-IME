package com.local.qingyuime.ime;

import android.content.Context;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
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

/** Themed writing pad that can feed both the old image model and ochwpro. */
public final class HandwritingView extends View {
    private static final int RENDER_TARGET_WIDTH = 360;
    private static final float DISPLAY_STROKE_RATIO = 0.017f;
    private static final float RENDER_STROKE_RATIO = 0.044f;
    // Keep the total clearance time at one second: a very short pause lets
    // the next stroke continue the same character, then the ink fades and
    // thins out.
    private static final long AUTO_CLEAR_MS = 200L;
    private static final long AUTO_CLEAR_FADE_MS = 800L;
    private static final String[] PUNCT_LABELS = {"，", "。", "？", "！"};
    private static final String[] BOTTOM_LABELS = {"符号", "123", "空格", "中/英", "换行"};
    private static final int CONTROL_DELETE = 0;
    private static final int CONTROL_PUNCT_START = 1;
    private static final int CONTROL_BOTTOM_START = CONTROL_PUNCT_START + PUNCT_LABELS.length;
    private static final int CONTROL_SPACE = CONTROL_BOTTOM_START + 2;

    private final List<Path> strokes = new ArrayList<>();
    /** Point lists with the same order as {@link #strokes}. */
    private final List<List<float[]>> strokePoints = new ArrayList<>();
    private final Paint displayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint renderPaint = new Paint();
    private final Paint padPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint buttonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint buttonTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint micPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final RectF padRect = new RectF();
    private final RectF deleteRect = new RectF();
    private final RectF[] punctRects = {
            new RectF(), new RectF(), new RectF(), new RectF()
    };
    private final RectF[] bottomRects = {
            new RectF(), new RectF(), new RectF(), new RectF(), new RectF()
    };
    private final Path current = new Path();

    private InputCallbacks callbacks;
    private Path activePath;
    private List<float[]> activePoints;
    private float lastX;
    private float lastY;
    private int controlDown = -1;
    private int controlPressed = -1;
    private boolean voiceActive;
    private boolean deleteSwipeCleared;
    private boolean deleteRepeatFired;
    private float deleteDownY;
    private UiPalette palette = UiPalette.DARK;
    private float heightScale = 1f;
    private float inkAlpha = 1f;
    private ValueAnimator inkFade;
    private final Runnable autoClearRunnable = new Runnable() {
        @Override
        public void run() {
            startInkFade();
        }
    };
    private final Runnable deleteRepeatRunnable = new Runnable() {
        @Override
        public void run() {
            if (controlDown != CONTROL_DELETE || deleteSwipeCleared) return;
            if (controlPressed != CONTROL_DELETE) return;
            deleteRepeatFired = true;
            handleControl(CONTROL_DELETE);
            handler.postDelayed(this, 58);
        }
    };

    private final Runnable spaceLongPressRunnable = new Runnable() {
        @Override
        public void run() {
            if (controlDown != CONTROL_SPACE || callbacks == null) return;
            voiceActive = true;
            controlPressed = -1;
            invalidate();
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            callbacks.onVoiceStart();
        }
    };

    public HandwritingView(Context context) {
        super(context);
        setWillNotDraw(false);
        displayPaint.setStyle(Paint.Style.STROKE);
        displayPaint.setStrokeCap(Paint.Cap.ROUND);
        displayPaint.setStrokeJoin(Paint.Join.ROUND);

        renderPaint.setColor(Color.BLACK);
        renderPaint.setStyle(Paint.Style.STROKE);
        renderPaint.setAntiAlias(false);
        renderPaint.setStrokeCap(Paint.Cap.BUTT);
        renderPaint.setStrokeJoin(Paint.Join.ROUND);

        buttonTextPaint.setTextAlign(Paint.Align.CENTER);
        buttonTextPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        micPaint.setStyle(Paint.Style.STROKE);
        micPaint.setStrokeCap(Paint.Cap.ROUND);
        micPaint.setStrokeJoin(Paint.Join.ROUND);
        setPalette(palette);
    }

    public void setPalette(UiPalette palette) {
        if (palette == null) return;
        this.palette = palette;
        displayPaint.setColor(palette.padInk);
        padPaint.setColor(palette.padBg);
        buttonPaint.setColor(palette.functionKeyBg);
        buttonTextPaint.setColor(palette.text);
        micPaint.setColor(palette.hintText);
        invalidate();
    }

    public void setHeightScale(float scale) {
        this.heightScale = Math.max(0.5f, scale);
        requestLayout();
        invalidate();
    }

    public void setInputCallbacks(InputCallbacks callbacks) {
        this.callbacks = callbacks;
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private void addActivePoint(float x, float y) {
        if (activePoints == null) return;
        List<float[]> points = activePoints;
        if (!points.isEmpty()) {
            float[] last = points.get(points.size() - 1);
            if (last[0] == x && last[1] == y) return;
        }
        points.add(new float[]{x, y});
    }

    public void clearInk() {
        cancelAutoClear();
        cancelInkFade();
        inkAlpha = 1f;
        strokes.clear();
        strokePoints.clear();
        activePath = null;
        activePoints = null;
        invalidate();
    }

    public boolean isEmpty() {
        return strokes.isEmpty();
    }

    private void scheduleAutoClear() {
        handler.removeCallbacks(autoClearRunnable);
        if (!strokes.isEmpty()) handler.postDelayed(autoClearRunnable, AUTO_CLEAR_MS);
    }

    private void cancelAutoClear() {
        handler.removeCallbacks(autoClearRunnable);
    }

    private void startInkFade() {
        if (strokes.isEmpty() || activePath != null || inkFade != null) return;
        inkFade = ValueAnimator.ofFloat(inkAlpha, 0f);
        inkFade.setDuration(AUTO_CLEAR_FADE_MS);
        inkFade.addUpdateListener(animation -> {
            inkAlpha = (float) animation.getAnimatedValue();
            invalidate();
        });
        inkFade.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (inkFade != animation) return;
                inkFade = null;
                strokes.clear();
                strokePoints.clear();
                activePath = null;
                activePoints = null;
                inkAlpha = 1f;
                invalidate();
            }
        });
        inkFade.start();
    }

    private void cancelInkFade() {
        ValueAnimator animator = inkFade;
        inkFade = null;
        if (animator != null) animator.cancel();
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelAutoClear();
        handler.removeCallbacks(spaceLongPressRunnable);
        handler.removeCallbacks(deleteRepeatRunnable);
        cancelInkFade();
        inkAlpha = 1f;
        super.onDetachedFromWindow();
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
        float margin = dp(6f);
        float gap = dp(4f);
        float bottomHeight = Math.max(dp(38f * heightScale), h * 0.20f);
        float bottomTop = h - margin - bottomHeight;
        float rightWidth = Math.max(dp(56f), w * 0.18f);
        float rightTop = margin;
        float rightBottom = bottomTop - gap;

        padRect.set(margin, margin, w - margin - rightWidth - gap, bottomTop - gap);
        deleteRect.set(padRect.right + gap, rightTop, w - margin,
                rightTop + Math.max(dp(28f * heightScale),
                        (rightBottom - rightTop) * 0.20f));
        float punctTop = deleteRect.bottom + gap;
        float punctHeight = Math.max(dp(14f * heightScale),
                (rightBottom - punctTop) / PUNCT_LABELS.length);
        for (int i = 0; i < PUNCT_LABELS.length; i++) {
            punctRects[i].set(padRect.right + gap, punctTop + i * punctHeight,
                    w - margin, punctTop + (i + 1) * punctHeight - gap * 0.5f);
        }

        float[] weights = {0.14f, 0.11f, 0.38f, 0.17f, 0.20f};
        float available = w - 2 * margin - gap * (BOTTOM_LABELS.length - 1);
        float x = margin;
        for (int i = 0; i < BOTTOM_LABELS.length; i++) {
            float bw = available * weights[i];
            bottomRects[i].set(x, bottomTop, x + bw, h - margin);
            x += bw + gap;
        }

        Paint.Cap cap = displayPaint.getStrokeCap();
        displayPaint.setStrokeWidth(Math.max(dp(2f), padRect.width() * DISPLAY_STROKE_RATIO));
        renderPaint.setStrokeWidth(Math.max(dp(2f), padRect.width() * RENDER_STROKE_RATIO));
        displayPaint.setStrokeCap(cap);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(palette.keyboardBg);
        float radius = dp(12f);
        canvas.drawRoundRect(padRect, radius, radius, padPaint);

        // Ink only; the pad deliberately has no guide lines or helper text.
        canvas.save();
        canvas.clipRect(padRect);

        int oldAlpha = displayPaint.getAlpha();
        displayPaint.setAlpha(Math.max(0, Math.min(255, Math.round(255f * inkAlpha))));
        float baseWidth = Math.max(dp(2f), padRect.width() * DISPLAY_STROKE_RATIO);
        displayPaint.setStrokeWidth(baseWidth * (0.35f + 0.65f * inkAlpha));
        for (Path path : strokes) {
            canvas.drawPath(path, displayPaint);
        }
        displayPaint.setAlpha(oldAlpha);
        canvas.restore();

        drawKey(canvas, deleteRect, "⌫", CONTROL_DELETE, 20f);
        for (int i = 0; i < punctRects.length; i++) {
            drawKey(canvas, punctRects[i], PUNCT_LABELS[i],
                    CONTROL_PUNCT_START + i, 16f);
        }
        for (int i = 0; i < bottomRects.length; i++) {
            drawKey(canvas, bottomRects[i], BOTTOM_LABELS[i],
                    CONTROL_BOTTOM_START + i, 13f);
        }
    }

    private void drawKey(Canvas canvas, RectF rect, String label, int id, float sizeSp) {
        if (rect.width() <= 0 || rect.height() <= 0) return;
        buttonPaint.setColor(id == controlPressed ? palette.pressedKeyBg
                : id == CONTROL_SPACE ? palette.keyBg : palette.functionKeyBg);
        canvas.drawRoundRect(rect, dp(8f), dp(8f), buttonPaint);
        if (id == CONTROL_SPACE) drawMic(canvas, rect);
        buttonTextPaint.setColor(palette.text);
        buttonTextPaint.setTextSize(sizeSp
                * getResources().getDisplayMetrics().scaledDensity * heightScale);
        Paint.FontMetrics fm = buttonTextPaint.getFontMetrics();
        canvas.drawText(label, rect.centerX(),
                rect.centerY() - (fm.ascent + fm.descent) / 2f, buttonTextPaint);
    }

    /** Same microphone watermark used by the 26-key spacebar. */
    private void drawMic(Canvas canvas, RectF rect) {
        float density = getResources().getDisplayMetrics().density;
        float s = Math.min(dp(20f * heightScale), rect.height() * 0.36f);
        float cx = rect.centerX();
        float cy = rect.centerY();
        micPaint.setStyle(Paint.Style.STROKE);
        micPaint.setColor(palette.hintText);
        micPaint.setAlpha(125);
        micPaint.setStrokeWidth(Math.max(1.2f * density, 1.6f * density * heightScale));
        RectF capsule = new RectF(cx - s * 0.22f, cy - s * 0.50f,
                cx + s * 0.22f, cy + s * 0.10f);
        canvas.drawRoundRect(capsule, s * 0.22f, s * 0.22f, micPaint);
        RectF cradle = new RectF(cx - s * 0.42f, cy - s * 0.14f,
                cx + s * 0.42f, cy + s * 0.30f);
        canvas.drawArc(cradle, 0f, 180f, false, micPaint);
        canvas.drawLine(cx, cy + s * 0.30f, cx, cy + s * 0.44f, micPaint);
        canvas.drawLine(cx - s * 0.26f, cy + s * 0.44f,
                cx + s * 0.26f, cy + s * 0.44f, micPaint);
        micPaint.setAlpha(255);
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        float x = ev.getX();
        float y = ev.getY();
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                cancelAutoClear();
                handler.removeCallbacks(spaceLongPressRunnable);
                int button = findControl(x, y);
                if (inkFade != null) {
                    // A new touch cancels the fade so another stroke can
                    // continue the same character. The ink is restored.
                    cancelInkFade();
                    inkAlpha = 1f;
                    invalidate();
                }
                if (button >= 0) {
                    controlDown = button;
                    controlPressed = button;
                    deleteSwipeCleared = false;
                    deleteRepeatFired = false;
                    if (button == CONTROL_DELETE) {
                        deleteDownY = y;
                        handler.postDelayed(deleteRepeatRunnable, 420);
                    }
                    if (button == CONTROL_SPACE) {
                        handler.postDelayed(spaceLongPressRunnable, 420);
                    }
                    invalidate();
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    return true;
                }
                if (!padRect.contains(x, y)) return false;
                activePath = new Path();
                activePath.moveTo(x, y);
                strokes.add(activePath);
                activePoints = new ArrayList<>();
                activePoints.add(new float[]{x, y});
                strokePoints.add(activePoints);
                lastX = x;
                lastY = y;
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (controlDown >= 0) {
                    if (controlDown == CONTROL_SPACE) {
                        if (voiceActive) {
                            if (callbacks != null) callbacks.onVoiceMove(x, y);
                            return true;
                        }
                        controlPressed = CONTROL_SPACE;
                        invalidate();
                        return true;
                    }
                    if (controlDown == CONTROL_DELETE && !deleteSwipeCleared
                            && y < deleteDownY - dp(24f)
                            && Prefs.isDeleteSwipeUpEnabled(getContext())) {
                        deleteSwipeCleared = true;
                        deleteRepeatFired = false;
                        controlPressed = -1;
                        handler.removeCallbacks(deleteRepeatRunnable);
                        invalidate();
                        if (!strokes.isEmpty()) {
                            strokes.clear();
                            strokePoints.clear();
                            activePath = null;
                            activePoints = null;
                            invalidate();
                            if (callbacks != null) callbacks.onHandwritingEmpty();
                        }
                        if (callbacks != null) callbacks.onDeleteAllBeforeCursor();
                        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        return true;
                    }
                    if (findControl(x, y) != controlDown) {
                        controlPressed = -1;
                        if (controlDown == CONTROL_DELETE) {
                            handler.removeCallbacks(deleteRepeatRunnable);
                        }
                    } else {
                        controlPressed = controlDown;
                    }
                    invalidate();
                    return true;
                }
                if (activePath != null) {
                    int n = ev.getHistorySize();
                    for (int i = 0; i < n; i++) {
                        activePath.lineTo(ev.getHistoricalX(i), ev.getHistoricalY(i));
                        addActivePoint(ev.getHistoricalX(i), ev.getHistoricalY(i));
                    }
                    activePath.lineTo(x, y);
                    addActivePoint(x, y);
                    lastX = x;
                    lastY = y;
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                if (controlDown >= 0) {
                    handler.removeCallbacks(deleteRepeatRunnable);
                    if (controlDown == CONTROL_SPACE) {
                        handler.removeCallbacks(spaceLongPressRunnable);
                        boolean wasVoice = voiceActive;
                        voiceActive = false;
                        controlDown = -1;
                        controlPressed = -1;
                        invalidate();
                        if (wasVoice) {
                            if (callbacks != null) callbacks.onVoiceEnd(x, y);
                        } else if (findControl(x, y) == CONTROL_SPACE) {
                            handleControl(CONTROL_SPACE);
                        }
                        if (strokes.isEmpty()) cancelAutoClear();
                        else scheduleAutoClear();
                        return true;
                    }
                    if (controlDown == CONTROL_DELETE && deleteSwipeCleared) {
                        controlDown = -1;
                        controlPressed = -1;
                        deleteSwipeCleared = false;
                        invalidate();
                        return true;
                    }
                    int button = controlDown;
                    boolean repeated = button == CONTROL_DELETE && deleteRepeatFired;
                    controlDown = -1;
                    controlPressed = -1;
                    deleteSwipeCleared = false;
                    deleteRepeatFired = false;
                    invalidate();
                    if (!repeated && findControl(x, y) == button) handleControl(button);
                    if (strokes.isEmpty()) cancelAutoClear();
                    else scheduleAutoClear();
                    return true;
                }
                if (activePath != null) {
                    activePath.lineTo(lastX, lastY);
                    activePath = null;
                    activePoints = null;
                    invalidate();
                    emitInk();
                    scheduleAutoClear();
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL: {
                handler.removeCallbacks(spaceLongPressRunnable);
                handler.removeCallbacks(deleteRepeatRunnable);
                if (voiceActive && callbacks != null) callbacks.onVoiceCancel();
                voiceActive = false;
                controlDown = -1;
                controlPressed = -1;
                deleteSwipeCleared = false;
                activePath = null;
                activePoints = null;
                invalidate();
                scheduleAutoClear();
                return true;
            }
            default:
                return super.onTouchEvent(ev);
        }
    }

    private int findControl(float x, float y) {
        if (deleteRect.contains(x, y)) return CONTROL_DELETE;
        for (int i = 0; i < punctRects.length; i++) {
            if (punctRects[i].contains(x, y)) return CONTROL_PUNCT_START + i;
        }
        for (int i = 0; i < bottomRects.length; i++) {
            if (bottomRects[i].contains(x, y)) return CONTROL_BOTTOM_START + i;
        }
        return -1;
    }

    private void handleControl(int i) {
        if (callbacks == null) return;
        if (i == CONTROL_DELETE) {
            if (!strokes.isEmpty()) {
                strokes.remove(strokes.size() - 1);
                if (!strokePoints.isEmpty()) strokePoints.remove(strokePoints.size() - 1);
                activePath = null;
                activePoints = null;
                invalidate();
                if (strokes.isEmpty()) callbacks.onHandwritingEmpty();
                else emitInk();
            } else {
                callbacks.onHandwritingDeleteText();
            }
            return;
        }
        if (i >= CONTROL_PUNCT_START && i < CONTROL_BOTTOM_START) {
            callbacks.onPunctuation(PUNCT_LABELS[i - CONTROL_PUNCT_START]);
            return;
        }
        if (i >= CONTROL_BOTTOM_START) {
            switch (i - CONTROL_BOTTOM_START) {
                case 0:
                    callbacks.onOpenSymbols();
                    break;
                case 1:
                    callbacks.onOpenNumbers();
                    break;
                case 2:
                    callbacks.onHandwritingSpace();
                    break;
                case 3:
                    callbacks.onToggleLanguage();
                    break;
                case 4:
                    callbacks.onHandwritingEnter();
                    break;
                default:
                    break;
            }
        }
    }

    /** Sends both trajectory points (ochwpro) and the old 360px grayscale image. */
    private void emitInk() {
        if (callbacks == null) return;
        if (strokes.isEmpty()) {
            callbacks.onHandwritingEmpty();
            return;
        }
        int total = 0;
        for (List<float[]> stroke : strokePoints) total += stroke.size();
        if (total == 0) {
            callbacks.onHandwritingEmpty();
            return;
        }
        float[] points = new float[total * 2];
        int[] counts = new int[strokePoints.size()];
        int offset = 0;
        for (int s = 0; s < strokePoints.size(); s++) {
            List<float[]> stroke = strokePoints.get(s);
            counts[s] = stroke.size();
            for (float[] p : stroke) {
                points[offset++] = p[0];
                points[offset++] = p[1];
            }
        }
        int targetW = RENDER_TARGET_WIDTH;
        int targetH = Math.max(1, Math.round(targetW * padRect.height()
                / Math.max(1f, padRect.width())));
        Bitmap bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bitmap);
        c.drawColor(Color.WHITE);
        float scale = targetW / padRect.width();
        c.save();
        c.translate(-padRect.left * scale, -padRect.top * scale);
        c.scale(scale, scale);
        for (Path path : strokes) {
            c.drawPath(path, renderPaint);
        }
        c.restore();
        int[] pixels = new int[targetW * targetH];
        bitmap.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH);
        bitmap.recycle();
        byte[] gray = new byte[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            int color = pixels[i];
            int r = (color >> 16) & 0xff;
            int g = (color >> 8) & 0xff;
            int b = color & 0xff;
            gray[i] = (byte) ((r * 30 + g * 59 + b * 11) / 100);
        }
        callbacks.onHandwritingStroke(points, counts, gray, targetW, targetH);
    }
}
