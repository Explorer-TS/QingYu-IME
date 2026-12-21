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

import com.local.qingyuime.UiPalette;

import java.util.ArrayList;
import java.util.List;

/**
 * Themed writing pad. The visual stroke width and the
 * model stroke width are deliberately different, matching the
 * Handwritten demo so the NCNN model sees familiar stroke thickness.
 */
public final class HandwritingView extends View {
    private static final int RENDER_TARGET_WIDTH = 360;
    private static final float DISPLAY_STROKE_RATIO = 0.017f;
    private static final float RENDER_STROKE_RATIO = 0.044f;
    // Keep the total clearance time at one second: a very short pause lets
    // the next stroke continue the same character, then the ink fades and
    // thins out.
    private static final long AUTO_CLEAR_MS = 200L;
    private static final long AUTO_CLEAR_FADE_MS = 800L;
    private static final String[] CONTROL_LABELS = {"清空", "空格", "删除", "换行"};

    private final List<Path> strokes = new ArrayList<>();
    private final Paint displayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint renderPaint = new Paint();
    private final Paint padPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint buttonPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint buttonTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final RectF padRect = new RectF();
    private final RectF controlRect = new RectF();
    private final RectF[] buttonRects = {new RectF(), new RectF(), new RectF(), new RectF()};
    private final Path current = new Path();

    private InputCallbacks callbacks;
    private Path activePath;
    private float lastX;
    private float lastY;
    private int controlDown = -1;
    private int controlPressed = -1;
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
        setPalette(palette);
    }

    public void setPalette(UiPalette palette) {
        if (palette == null) return;
        this.palette = palette;
        displayPaint.setColor(palette.padInk);
        padPaint.setColor(palette.padBg);
        buttonPaint.setColor(palette.functionKeyBg);
        buttonTextPaint.setColor(palette.text);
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

    public void clearInk() {
        cancelAutoClear();
        cancelInkFade();
        inkAlpha = 1f;
        strokes.clear();
        activePath = null;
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
                activePath = null;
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
        float controlHeight = dp(40f * heightScale);
        controlRect.set(margin, h - margin - controlHeight, w - margin, h - margin);
        padRect.set(margin, margin, w - margin, controlRect.top - dp(6f));

        Paint.Cap cap = displayPaint.getStrokeCap();
        displayPaint.setStrokeWidth(Math.max(dp(2f), padRect.width() * DISPLAY_STROKE_RATIO));
        displayPaint.setStrokeCap(cap);
        renderPaint.setStrokeWidth(Math.max(dp(2f), padRect.width() * RENDER_STROKE_RATIO));

        float gap = dp(4f);
        float bw = (controlRect.width() - gap * 3) / 4f;
        for (int i = 0; i < 4; i++) {
            buttonRects[i].set(controlRect.left + i * (bw + gap), controlRect.top,
                    controlRect.left + i * (bw + gap) + bw, controlRect.bottom);
        }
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

        buttonTextPaint.setTextSize(12f * getResources().getDisplayMetrics().scaledDensity
                * heightScale);
        for (int i = 0; i < 4; i++) {
            buttonPaint.setColor(i == controlPressed
                    ? palette.pressedKeyBg : palette.functionKeyBg);
            canvas.drawRoundRect(buttonRects[i], dp(8f), dp(8f), buttonPaint);
            Paint.FontMetrics fm = buttonTextPaint.getFontMetrics();
            canvas.drawText(CONTROL_LABELS[i], buttonRects[i].centerX(),
                    buttonRects[i].centerY() - (fm.ascent + fm.descent) / 2f,
                    buttonTextPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        float x = ev.getX();
        float y = ev.getY();
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                cancelAutoClear();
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
                    invalidate();
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    return true;
                }
                if (!padRect.contains(x, y)) return false;
                activePath = new Path();
                activePath.moveTo(x, y);
                strokes.add(activePath);
                lastX = x;
                lastY = y;
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (controlDown >= 0) {
                    if (findControl(x, y) != controlDown) controlPressed = -1;
                    else controlPressed = controlDown;
                    invalidate();
                    return true;
                }
                if (activePath != null) {
                    int n = ev.getHistorySize();
                    for (int i = 0; i < n; i++) {
                        activePath.lineTo(ev.getHistoricalX(i), ev.getHistoricalY(i));
                    }
                    activePath.lineTo(x, y);
                    lastX = x;
                    lastY = y;
                    invalidate();
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                if (controlDown >= 0) {
                    int button = controlDown;
                    controlDown = -1;
                    controlPressed = -1;
                    invalidate();
                    if (findControl(x, y) == button) handleControl(button);
                    if (strokes.isEmpty()) cancelAutoClear();
                    else scheduleAutoClear();
                    return true;
                }
                if (activePath != null) {
                    activePath.lineTo(lastX, lastY);
                    activePath = null;
                    invalidate();
                    emitInk();
                    scheduleAutoClear();
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL: {
                controlDown = -1;
                controlPressed = -1;
                activePath = null;
                invalidate();
                scheduleAutoClear();
                return true;
            }
            default:
                return super.onTouchEvent(ev);
        }
    }

    private int findControl(float x, float y) {
        for (int i = 0; i < 4; i++) {
            if (buttonRects[i].contains(x, y)) return i;
        }
        return -1;
    }

    private void handleControl(int i) {
        if (callbacks == null) return;
        switch (i) {
            case 0: // clear
                strokes.clear();
                activePath = null;
                invalidate();
                callbacks.onHandwritingEmpty();
                break;
            case 1: // space / choose top candidate
                callbacks.onHandwritingSpace();
                break;
            case 2: // undo last stroke, or delete host text when empty
                if (!strokes.isEmpty()) {
                    strokes.remove(strokes.size() - 1);
                    activePath = null;
                    invalidate();
                    if (strokes.isEmpty()) callbacks.onHandwritingEmpty();
                    else emitInk();
                } else {
                    callbacks.onHandwritingDeleteText();
                }
                break;
            case 3: // enter
                callbacks.onHandwritingEnter();
                break;
            default:
                break;
        }
    }

    /** Renders ink into the model's 360px-wide white/black image and sends gray bytes. */
    private void emitInk() {
        if (callbacks == null) return;
        if (strokes.isEmpty()) {
            callbacks.onHandwritingEmpty();
            return;
        }
        int targetW = RENDER_TARGET_WIDTH;
        int targetH = Math.max(1, Math.round(targetW * padRect.height() / Math.max(1f, padRect.width())));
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
        callbacks.onHandwritingStroke(gray, targetW, targetH);
    }
}
