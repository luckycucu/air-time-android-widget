package com.airtime.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/**
 * The circle at the end of an option row: a quiet ring when the option is not
 * chosen, a filled accent disc with a check when it is.
 */
public final class OptionCheckView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path check = new Path();
    private final float density;

    private boolean checked;

    public OptionCheckView(Context context) {
        this(context, null);
    }

    public OptionCheckView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = context.getResources().getDisplayMetrics().density;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f * density);
        checkPaint.setStyle(Paint.Style.STROKE);
        checkPaint.setStrokeCap(Paint.Cap.ROUND);
        checkPaint.setStrokeJoin(Paint.Join.ROUND);
        checkPaint.setStrokeWidth(2f * density);
    }

    void setChecked(boolean value) {
        if (checked != value) {
            checked = value;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(getWidth(), getHeight()) / 2f - 1.5f * density;

        if (!checked) {
            paint.setColor(getContext().getColor(R.color.muted));
            paint.setAlpha(110);
            canvas.drawCircle(cx, cy, radius, paint);
            return;
        }

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(getContext().getColor(R.color.accent));
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setStyle(Paint.Style.STROKE);

        check.reset();
        check.moveTo(cx - radius * 0.38f, cy + radius * 0.02f);
        check.lineTo(cx - radius * 0.1f, cy + radius * 0.3f);
        check.lineTo(cx + radius * 0.4f, cy - radius * 0.3f);
        checkPaint.setColor(getContext().getColor(R.color.accent_ink));
        canvas.drawPath(check, checkPaint);
    }
}
