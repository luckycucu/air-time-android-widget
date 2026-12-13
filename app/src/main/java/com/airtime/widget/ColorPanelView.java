package com.airtime.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/**
 * The colour picker panel: a saturation / brightness square with a hue strip
 * underneath. The dialog pairs it with a hex field, so a colour can be picked
 * by eye or typed exactly.
 */
final class ColorPanelView extends View {

    interface OnColorChange {
        void onColorChange(int color);
    }

    private static final int[] HUE_COLORS = {
            0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF,
            0xFF0000FF, 0xFFFF00FF, 0xFFFF0000
    };

    private static final int MODE_NONE = 0;
    private static final int MODE_SQUARE = 1;
    private static final int MODE_HUE = 2;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF square = new RectF();
    private final RectF hueBar = new RectF();
    private final Path clip = new Path();
    private final float density;
    private final float gap;
    private final float hueHeight;
    private final float ringRadius;
    private final float corner;

    private final float[] hsv = {0f, 0f, 1f};
    private int mode = MODE_NONE;
    private OnColorChange listener;

    ColorPanelView(Context context) {
        this(context, null);
    }

    ColorPanelView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = context.getResources().getDisplayMetrics().density;
        gap = 12f * density;
        hueHeight = 22f * density;
        ringRadius = 8f * density;
        corner = 12f * density;
        ring.setStyle(Paint.Style.STROKE);
    }

    void setOnColorChangeListener(OnColorChange listener) {
        this.listener = listener;
    }

    /** Sets the shown colour; unlike a touch, this does not notify the listener. */
    void setColor(int color) {
        Color.colorToHSV(color, hsv);
        invalidate();
    }

    int color() {
        return Color.HSVToColor(hsv);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        // The panel spans the dialog's content edge to edge, so its left and
        // right sides line up with the preview circle above and the hex field.
        float padY = ringRadius + 2f * density;
        float width = getWidth();
        float hueTop = getHeight() - padY - hueHeight;
        square.set(0f, padY, width, hueTop - gap);

        clip.reset();
        clip.addRoundRect(square, corner, corner, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);

        fill.setShader(new LinearGradient(square.left, square.top, square.right, square.top,
                Color.HSVToColor(new float[]{hsv[0], 0f, 1f}),
                Color.HSVToColor(new float[]{hsv[0], 1f, 1f}), Shader.TileMode.CLAMP));
        canvas.drawRect(square, fill);
        fill.setShader(new LinearGradient(square.left, square.top, square.left, square.bottom,
                Color.TRANSPARENT, 0xFF000000, Shader.TileMode.CLAMP));
        canvas.drawRect(square, fill);
        canvas.restore();
        fill.setShader(null);

        hueBar.set(0f, hueTop, width, hueTop + hueHeight);
        fill.setShader(new LinearGradient(hueBar.left, 0f, hueBar.right, 0f,
                HUE_COLORS, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(hueBar, hueHeight / 2f, hueHeight / 2f, fill);
        fill.setShader(null);

        drawCursor(canvas, clampCursorX(square.left + hsv[1] * square.width()),
                clampCursorY(square.top + (1f - hsv[2]) * square.height()), ringRadius);
        drawCursor(canvas, clampCursorX(hueBar.left + hsv[0] / 360f * hueBar.width()),
                hueBar.centerY(), Math.min(ringRadius, hueHeight / 2f));
    }

    /** Keeps the whole cursor ring inside the panel at its left and right edges. */
    private float clampCursorX(float x) {
        return Math.max(ringRadius, Math.min(getWidth() - ringRadius, x));
    }

    private float clampCursorY(float y) {
        return Math.max(square.top + ringRadius,
                Math.min(square.bottom - ringRadius, y));
    }

    private void drawCursor(Canvas canvas, float x, float y, float radius) {
        ring.setStrokeWidth(4f * density);
        ring.setColor(0x59000000);
        canvas.drawCircle(x, y, radius, ring);
        ring.setStrokeWidth(2f * density);
        ring.setColor(Color.WHITE);
        canvas.drawCircle(x, y, radius, ring);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (square.contains(x, y)) {
                    mode = MODE_SQUARE;
                    updateSquare(x, y);
                    return true;
                }
                if (hueBar.contains(x, y)) {
                    mode = MODE_HUE;
                    updateHue(x);
                    return true;
                }
                return false;
            case MotionEvent.ACTION_MOVE:
                if (mode == MODE_SQUARE) {
                    updateSquare(x, y);
                    return true;
                }
                if (mode == MODE_HUE) {
                    updateHue(x);
                    return true;
                }
                return false;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                boolean handled = mode != MODE_NONE;
                mode = MODE_NONE;
                return handled;
            default:
                return false;
        }
    }

    private void updateSquare(float x, float y) {
        hsv[1] = clamp01((x - square.left) / square.width());
        hsv[2] = 1f - clamp01((y - square.top) / square.height());
        notifyChanged();
    }

    private void updateHue(float x) {
        hsv[0] = clamp01((x - hueBar.left) / hueBar.width()) * 360f;
        notifyChanged();
    }

    private void notifyChanged() {
        invalidate();
        if (listener != null) {
            listener.onColorChange(color());
        }
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
