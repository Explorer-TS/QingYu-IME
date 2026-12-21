package com.local.qingyuime.ime;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import com.local.qingyuime.UiPalette;

/** A bottom-corner utility key with a Canvas-drawn monochrome icon. */
public final class UtilityKeyView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private UtilityAction action = UtilityAction.COPY;
    private UiPalette palette = UiPalette.DARK;
    private float heightScale = 1f;
    private float iconScale = 1f;

    public UtilityKeyView(Context context) {
        super(context);
        setClickable(true);
        setFocusable(true);
        setWillNotDraw(false);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        setContentDescription(action.label);
    }

    public void setAction(UtilityAction action) {
        if (action == null) return;
        this.action = action;
        setContentDescription(action.label);
        invalidate();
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

    public void setIconScale(float scale) {
        this.iconScale = Math.max(0.4f, scale);
        invalidate();
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = resolveSize(Math.round(dp(64f * heightScale)), widthMeasureSpec);
        int height = resolveSize(Math.round(dp(36f * heightScale)), heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (isPressed()) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(palette.pressedKeyBg);
            float inset = dp(4f);
            RectF bg = new RectF(inset, inset, getWidth() - inset, getHeight() - inset);
            float r = dp(10f);
            canvas.drawRoundRect(bg, r, r, paint);
            paint.setStyle(Paint.Style.STROKE);
        }

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float s = Math.min(dp(24f * heightScale * iconScale),
                Math.min(getWidth() * 0.58f, getHeight() * 0.62f));
        float stroke = Math.max(dp(1.6f), dp(2.1f * heightScale));
        paint.setColor(palette.icon);
        paint.setStrokeWidth(stroke);
        textPaint.setColor(palette.icon);
        textPaint.setTextSize(s * 0.82f);

        switch (action) {
            case SWITCH_IME:
                drawSwitch(canvas, cx, cy, s);
                break;
            case COPY:
                drawCopy(canvas, cx, cy, s);
                break;
            case PASTE:
                drawClipboard(canvas, cx, cy, s, true);
                break;
            case CLIPBOARD:
                drawClipboard(canvas, cx, cy, s, false);
                break;
            case HANDWRITING:
                drawTextIcon(canvas, "手", cx, cy);
                break;
            case CN_QWERTY:
                drawTextIcon(canvas, "26", cx, cy);
                break;
            case CN_T9:
                drawTextIcon(canvas, "九", cx, cy);
                break;
            case CN_FOURTEEN:
                drawTextIcon(canvas, "14", cx, cy);
                break;
            case CN_WUBI:
                drawTextIcon(canvas, "五", cx, cy);
                break;
            case EMOJI:
                drawTextIcon(canvas, "😀", cx, cy);
                break;
            case FLOATING:
                drawTextIcon(canvas, "浮", cx, cy);
                break;
            case UNDO:
                drawUndo(canvas, cx, cy, s);
                break;
            case HIDE_KEYBOARD:
                drawHide(canvas, cx, cy, s);
                break;
            case TRANSLATE:
                drawTranslate(canvas, cx, cy, s);
                break;
            case SETTINGS:
                drawSettings(canvas, cx, cy, s);
                break;
            case NONE:
                break;
            default:
                drawCopy(canvas, cx, cy, s);
                break;
        }
    }

    private void drawTextIcon(Canvas canvas, String text, float cx, float cy) {
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        canvas.drawText(text, cx, cy - (fm.ascent + fm.descent) / 2f, textPaint);
    }

    private void drawSwitch(Canvas canvas, float cx, float cy, float s) {
        float half = s * 0.44f;
        float yOff = s * 0.22f;
        canvas.drawLine(cx - half, cy - yOff, cx + half * 0.9f, cy - yOff, paint);
        arrowHead(canvas, cx + half * 0.9f, cy - yOff, 1f, 0f, s);
        canvas.drawLine(cx + half, cy + yOff, cx - half * 0.9f, cy + yOff, paint);
        arrowHead(canvas, cx - half * 0.9f, cy + yOff, -1f, 0f, s);
    }

    private void drawCopy(Canvas canvas, float cx, float cy, float s) {
        float r = s * 0.1f;
        RectF back = new RectF(cx - s * 0.42f, cy - s * 0.42f,
                cx + s * 0.22f, cy + s * 0.22f);
        RectF front = new RectF(cx - s * 0.18f, cy - s * 0.18f,
                cx + s * 0.44f, cy + s * 0.44f);
        canvas.drawRoundRect(back, r, r, paint);
        canvas.drawRoundRect(front, r, r, paint);
    }

    private void drawClipboard(Canvas canvas, float cx, float cy, float s, boolean paste) {
        float r = s * 0.1f;
        RectF body = new RectF(cx - s * 0.36f, cy - s * 0.36f,
                cx + s * 0.36f, cy + s * 0.48f);
        canvas.drawRoundRect(body, r, r, paint);
        RectF clip = new RectF(cx - s * 0.17f, cy - s * 0.5f,
                cx + s * 0.17f, cy - s * 0.28f);
        canvas.drawRoundRect(clip, r, r, paint);
        if (paste) {
            canvas.drawLine(cx, cy - s * 0.08f, cx, cy + s * 0.22f, paint);
            arrowHead(canvas, cx, cy + s * 0.22f, 0f, 1f, s);
        } else {
            canvas.drawLine(cx - s * 0.18f, cy - s * 0.02f,
                    cx + s * 0.18f, cy - s * 0.02f, paint);
            canvas.drawLine(cx - s * 0.18f, cy + s * 0.18f,
                    cx + s * 0.18f, cy + s * 0.18f, paint);
        }
    }

    private void drawHide(Canvas canvas, float cx, float cy, float s) {
        canvas.drawLine(cx - s * 0.34f, cy - s * 0.12f,
                cx, cy + s * 0.22f, paint);
        canvas.drawLine(cx, cy + s * 0.22f,
                cx + s * 0.34f, cy - s * 0.12f, paint);
        canvas.drawLine(cx - s * 0.34f, cy + s * 0.42f,
                cx + s * 0.34f, cy + s * 0.42f, paint);
    }

    private void drawUndo(Canvas canvas, float cx, float cy, float s) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(palette.icon);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        Path path = new Path();
        path.moveTo(cx + s * 0.28f, cy + s * 0.30f);
        path.cubicTo(cx + s * 0.42f, cy - s * 0.28f,
                cx + s * 0.02f, cy - s * 0.48f, cx - s * 0.26f, cy - s * 0.28f);
        canvas.drawPath(path, paint);
        canvas.drawLine(cx - s * 0.26f, cy - s * 0.28f,
                cx - s * 0.06f, cy - s * 0.46f, paint);
        canvas.drawLine(cx - s * 0.26f, cy - s * 0.28f,
                cx - s * 0.06f, cy - s * 0.10f, paint);
    }

    private void drawTranslate(Canvas canvas, float cx, float cy, float s) {
        textPaint.setTextSize(s * 0.46f);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float baseline = cy - (fm.ascent + fm.descent) / 2f;
        canvas.drawText("文", cx - s * 0.20f, baseline, textPaint);
        canvas.drawText("A", cx + s * 0.22f, baseline, textPaint);
    }

    private void drawSettings(Canvas canvas, float cx, float cy, float s) {
        Path gear = new Path();
        int teeth = 8;
        for (int i = 0; i < teeth * 2; i++) {
            double angle = Math.PI * 2.0 * i / (teeth * 2);
            float radius = s * ((i & 1) == 0 ? 0.45f : 0.34f);
            float x = cx + (float) Math.cos(angle) * radius;
            float y = cy + (float) Math.sin(angle) * radius;
            if (i == 0) gear.moveTo(x, y);
            else gear.lineTo(x, y);
        }
        gear.close();
        canvas.drawPath(gear, paint);
        canvas.drawCircle(cx, cy, s * 0.17f, paint);
    }

    private void arrowHead(Canvas canvas, float x, float y, float dx, float dy, float s) {
        float bx = -dx;
        float by = -dy;
        float angle = 0.55f;
        float cs = (float) Math.cos(angle);
        float sn = (float) Math.sin(angle);
        float len = s * 0.24f;
        float x1 = bx * cs - by * sn;
        float y1 = bx * sn + by * cs;
        float x2 = bx * cs + by * sn;
        float y2 = -bx * sn + by * cs;
        canvas.drawLine(x, y, x + x1 * len, y + y1 * len, paint);
        canvas.drawLine(x, y, x + x2 * len, y + y2 * len, paint);
    }
}
