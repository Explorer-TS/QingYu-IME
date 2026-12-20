package com.local.qingyuime.ime;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

import com.local.qingyuime.UiPalette;

/**
 * Small horizontal trackpad in the bottom utility bar. Sliding moves the
 * pinyin caret (while composing) or the host text cursor one character at a
 * time. Holding at either edge auto-repeats until release.
 */
public final class CursorPadView extends View {
    public interface OnMoveListener {
        void onMove(int direction);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private OnMoveListener listener;
    private UiPalette palette = UiPalette.DARK;
    private float heightScale = 1f;
    private boolean active;
    private float lastX;
    private int edgeDirection;
    private float stepPx;

    private final Runnable repeatRunnable = new Runnable() {
        @Override
        public void run() {
            if (!active || edgeDirection == 0) return;
            if (listener != null) listener.onMove(edgeDirection);
            handler.postDelayed(this, 46);
        }
    };

    public CursorPadView(Context context) {
        super(context);
        setClickable(true);
        setFocusable(false);
        setWillNotDraw(false);
        setContentDescription("左右滑动移动光标");
        paint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setOnMoveListener(OnMoveListener listener) {
        this.listener = listener;
    }

    public void setPalette(UiPalette palette) {
        if (palette == null) return;
        this.palette = palette;
        invalidate();
    }

    public void setHeightScale(float scale) {
        heightScale = Math.max(0.5f, scale);
        requestLayout();
        invalidate();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = resolveSize(Math.round(dp(120f)), widthMeasureSpec);
        int height = resolveSize(Math.round(dp(36f * heightScale)), heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float cx = w / 2f;
        float cy = h / 2f;
        float pad = dp(3f);
        float radius = dp(6f);
        paint.setColor(palette.chipBg);
        canvas.drawRoundRect(new RectF(pad, dp(3f), w - pad, h - dp(3f)),
                radius, radius, paint);

        float left = dp(16f);
        float right = w - dp(16f);
        strokePaint.setColor(palette.subText);
        strokePaint.setStrokeWidth(Math.max(dp(1.4f), dp(1.7f * heightScale)));
        canvas.drawLine(left + dp(5f), cy, right - dp(5f), cy, strokePaint);
        float chevron = dp(4.5f);
        canvas.drawLine(left + chevron, cy - chevron, left, cy, strokePaint);
        canvas.drawLine(left, cy, left + chevron, cy + chevron, strokePaint);
        canvas.drawLine(right - chevron, cy - chevron, right, cy, strokePaint);
        canvas.drawLine(right, cy, right - chevron, cy + chevron, strokePaint);
        paint.setColor(palette.subText);
        canvas.drawCircle(cx, cy, dp(3f), paint);
    }

    private int edgeAt(float x) {
        float edge = getWidth() * 0.24f;
        if (x <= edge) return -1;
        if (x >= getWidth() - edge) return 1;
        return 0;
    }

    private void updateEdge(float x) {
        int dir = edgeAt(x);
        if (dir == edgeDirection) return;
        edgeDirection = dir;
        handler.removeCallbacks(repeatRunnable);
        if (dir != 0) handler.postDelayed(repeatRunnable, 140);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                active = true;
                lastX = event.getX();
                stepPx = Math.max(dp(6f), dp(8f * heightScale));
                edgeDirection = 0;
                handler.removeCallbacks(repeatRunnable);
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!active) return false;
                float x = event.getX();
                float dx = x - lastX;
                int guard = 0;
                while (dx >= stepPx && guard++ < 24) {
                    if (listener != null) listener.onMove(1);
                    lastX += stepPx;
                    dx = x - lastX;
                }
                guard = 0;
                while (dx <= -stepPx && guard++ < 24) {
                    if (listener != null) listener.onMove(-1);
                    lastX -= stepPx;
                    dx = x - lastX;
                }
                updateEdge(x);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                active = false;
                edgeDirection = 0;
                handler.removeCallbacks(repeatRunnable);
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        active = false;
        handler.removeCallbacks(repeatRunnable);
        super.onDetachedFromWindow();
    }
}
