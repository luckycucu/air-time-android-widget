package com.airtime.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** A colour dot: flat fill, a slash when transparent, a hairline when near white, a check when selected. */
final class ColorDotView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path check = new Path();
    private final float density;

    private int dotColor = Color.TRANSPARENT;
    private boolean selected;

    ColorDotView(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeWidth(2f * density);
    }

    void setDotColor(int color) {
        dotColor = color;
        invalidate();
    }

    void setDotSelected(boolean value) {
        selected = value;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(getWidth(), getHeight()) / 2f - 3f * density;

        if (Color.alpha(dotColor) == 0) {
            paint.setColor(getContext().getColor(R.color.surface_alt));
            canvas.drawCircle(cx, cy, radius, paint);
            linePaint.setColor(getContext().getColor(R.color.muted));
            canvas.drawLine(cx - radius * 0.42f, cy + radius * 0.42f,
                    cx + radius * 0.42f, cy - radius * 0.42f, linePaint);
        } else {
            paint.setColor(dotColor);
            canvas.drawCircle(cx, cy, radius, paint);
            if (Color.luminance(dotColor) > 0.9f) {
                linePaint.setColor(0x38000000);
                canvas.drawCircle(cx, cy, radius, linePaint);
            }
        }

        if (selected) {
            boolean darkFill = Color.alpha(dotColor) != 0
                    && Color.luminance(dotColor) < 0.55f;
            linePaint.setColor(darkFill ? Color.WHITE : getContext().getColor(R.color.ink));
            check.reset();
            check.moveTo(cx - radius * 0.34f, cy + radius * 0.02f);
            check.lineTo(cx - radius * 0.08f, cy + radius * 0.28f);
            check.lineTo(cx + radius * 0.36f, cy - radius * 0.26f);
            canvas.drawPath(check, linePaint);
        }
    }
}
