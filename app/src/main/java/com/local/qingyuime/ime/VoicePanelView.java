package com.local.qingyuime.ime;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import com.local.qingyuime.UiPalette;

/** Visual layer shown while the spacebar is held for voice input. */
public final class VoicePanelView extends View {
    public static final int ACTION_NONE = 0;
    public static final int ACTION_CANCEL = 1;
    public static final int ACTION_TRANSLATE = 2;
    public static final int ACTION_NEWLINE = 3;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    // The action row sits higher than before.  In particular the bottom edge
    // of the hit band no longer reaches the area where the finger usually
    // rests after a long-press of the space bar, so releasing without sliding
    // up does not accidentally trigger 翻译.
    private static final float ACTION_MIN_Y = 0.18f;
    private static final float ACTION_MAX_Y = 0.58f;
    private static final float ACTION_CENTER_Y = 0.29f;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private UiPalette palette = UiPalette.DARK;
    private float heightScale = 1f;
    private int selectedAction = ACTION_NONE;
    private int phase;
    private boolean animating;

    private final Runnable animator = new Runnable() {
        @Override
        public void run() {
            if (!animating) return;
            phase++;
            invalidate();
            handler.postDelayed(this, 70);
        }
    };

    public VoicePanelView(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setWillNotDraw(false);
        fillPaint.setStyle(Paint.Style.FILL);
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeCap(Paint.Cap.ROUND);
        iconPaint.setStrokeJoin(Paint.Join.ROUND);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    }

    public void setPalette(UiPalette palette) {
        if (palette == null) return;
        this.palette = palette;
        invalidate();
    }

    public void setHeightScale(float scale) {
        heightScale = Math.max(0.5f, scale);
        invalidate();
    }

    public void setSelectedAction(int action) {
        if (selectedAction == action) return;
        selectedAction = action;
        invalidate();
    }

    public void setPlainState() {
        selectedAction = ACTION_NONE;
        invalidate();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private float sp(float v) {
        return v * getResources().getDisplayMetrics().scaledDensity;
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE) startAnimation();
        else stopAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopAnimation();
        super.onDetachedFromWindow();
    }

    private void startAnimation() {
        if (animating) return;
        animating = true;
        handler.post(animator);
    }

    private void stopAnimation() {
        animating = false;
        handler.removeCallbacks(animator);
    }

    /**
     * Search only the raised action row.  The larger empty area below it is
     * deliberately inert so a normal hold-and-release on the space bar won't
     * be interpreted as 翻译.
     */
    public int actionAt(float x, float y) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return ACTION_NONE;
        if (y < h * ACTION_MIN_Y || y > h * ACTION_MAX_Y) return ACTION_NONE;
        if (x < w / 3f) return ACTION_CANCEL;
        if (x < w * 2f / 3f) return ACTION_TRANSLATE;
        return ACTION_NEWLINE;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(palette.panelBg);
        canvas.drawRect(0, 0, w, h, fillPaint);

        textPaint.setColor(palette.subText);
        textPaint.setTextSize(sp(14f) * heightScale);
        textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        // Instruction sits at the bottom, below the waveform.
        canvas.drawText("松手结束", w / 2f,
                h * 0.93f - (fm.ascent + fm.descent) / 2f, textPaint);

        float radius = Math.min(w * 0.10f, h * 0.16f);
        float cy = h * ACTION_CENTER_Y;
        float[] cxs = {w * 0.23f, w * 0.5f, w * 0.77f};
        String[] labels = {"取消", "翻译", "换行"};
        int[] actions = {ACTION_CANCEL, ACTION_TRANSLATE, ACTION_NEWLINE};
        for (int i = 0; i < 3; i++) {
            boolean selected = selectedAction == actions[i];
            fillPaint.setColor(selected ? palette.accent : palette.keyBg);
            canvas.drawCircle(cxs[i], cy, radius, fillPaint);
            if (!selected) {
                iconPaint.setStyle(Paint.Style.STROKE);
                iconPaint.setColor(palette.divider);
                iconPaint.setStrokeWidth(Math.max(dp(1f), dp(1.2f * heightScale)));
                canvas.drawCircle(cxs[i], cy, radius, iconPaint);
            }
            drawActionIcon(canvas, i, cxs[i], cy, radius, selected);
            textPaint.setColor(selected ? palette.accent : palette.text);
            textPaint.setTextSize(sp(17f) * heightScale);
            textPaint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            fm = textPaint.getFontMetrics();
            canvas.drawText(labels[i], cxs[i],
                    cy + radius + dp(16f * heightScale)
                            - (fm.ascent + fm.descent) / 2f, textPaint);
        }

        // Blue dotted waveform, similar to the reference voice panel.
        int dots = Math.max(20, Math.min(46, (int) (w / dp(11f))));
        float gap = w * 0.9f / dots;
        float startX = w * 0.05f;
        float waveY = h * 0.84f;
        for (int i = 0; i < dots; i++) {
            int level = (int) ((Math.sin((i + phase) * 0.75f) + 1f) * 1.5f);
            float r = dp(1.4f + level * 0.55f) * heightScale;
            fillPaint.setColor(palette.accent);
            canvas.drawCircle(startX + i * gap + gap / 2f, waveY, r, fillPaint);
        }
    }

    private void drawActionIcon(Canvas canvas, int index, float cx, float cy,
                                float radius, boolean selected) {
        float s = radius * 0.95f;
        int color = selected ? palette.chipActiveText : palette.text;
        iconPaint.setColor(color);
        textPaint.setColor(color);
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeWidth(Math.max(dp(1.5f), dp(2f * heightScale)));
        if (index == 0) {
            // Curved cancel/undo arrow. Put the arrowhead exactly on the arc
            // start point and orient it along the arc's tangent, so the two
            // pieces no longer look shifted relative to each other.
            float r = s * 0.38f;
            float startDeg = 200f;
            // The 200°..360° arc occupies the upper half of its own circle.
            // Drop its centre by half a radius so the visible arrow is centred
            // in the round button.
            float arcCy = cy + r * 0.5f;
            canvas.drawArc(new RectF(cx - r, arcCy - r, cx + r, arcCy + r),
                    startDeg, 160f, false, iconPaint);
            double startRad = Math.toRadians(startDeg);
            float startX = cx + (float) (r * Math.cos(startRad));
            float startY = arcCy + (float) (r * Math.sin(startRad));
            float tangentX = (float) -Math.sin(startRad);
            float tangentY = (float) Math.cos(startRad);
            float arrowLen = s * 0.24f;
            float halfWidth = s * 0.13f;
            float baseX = startX + tangentX * arrowLen;
            float baseY = startY + tangentY * arrowLen;
            float normalX = -tangentY * halfWidth;
            float normalY = tangentX * halfWidth;
            canvas.drawLine(startX, startY, baseX + normalX, baseY + normalY, iconPaint);
            canvas.drawLine(startX, startY, baseX - normalX, baseY - normalY, iconPaint);
        } else if (index == 1) {
            textPaint.setStyle(Paint.Style.FILL);
            textPaint.setTextSize(s * 0.47f);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float baseline = cy - (fm.ascent + fm.descent) / 2f;
            canvas.drawText("文", cx - s * 0.20f, baseline, textPaint);
            canvas.drawText("A", cx + s * 0.22f, baseline, textPaint);
        } else {
            // Bent return arrow.
            float r = s * 0.40f;
            canvas.drawLine(cx + r * 0.65f, cy - r, cx + r * 0.65f, cy + r * 0.2f,
                    iconPaint);
            canvas.drawLine(cx + r * 0.65f, cy + r * 0.2f, cx - r * 0.65f,
                    cy + r * 0.2f, iconPaint);
            canvas.drawLine(cx - r * 0.65f, cy + r * 0.2f, cx - r * 0.2f,
                    cy - r * 0.25f, iconPaint);
            canvas.drawLine(cx - r * 0.65f, cy + r * 0.2f, cx - r * 0.2f,
                    cy + r * 0.65f, iconPaint);
        }
    }
}
