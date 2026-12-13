package com.airtime.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.TextView;

import java.util.Calendar;

/**
 * Builds the widget views in one of two ways. The system face is a TextClock:
 * it ticks by itself, so the widget costs no battery while idle. A face from
 * the app is drawn into bitmaps and refreshed once a minute by
 * {@link MinuteAlarm}, because the home screen inflates RemoteViews with a
 * restricted context that drops {@code android:fontFamily} font resources, see
 * {@link BitmapClock}. The date and weekday outside the clock are refreshed by
 * the daily system date broadcast (and the widget's daily update period).
 */
public final class WidgetRenderer {

    private static final int REQUEST_CLOCK = 7001;
    /** Keep the background bitmap well below the binder transaction limit. */
    private static final int MAX_BG_SIDE = 384;
    private static final float SECONDS_OF_TIME = 0.24f;
    /** Must match @dimen/seconds_width in the clock block layouts. */
    private static final float SECONDS_MIN_DP = 24f;
    /** How far the giant face squeezes its digits before it shrinks them instead. */
    private static final float MIN_SQUEEZE = 0.3f;
    /** Padding the date row keeps on the side facing the clock. */
    private static final float DATE_ROW_GAP_DP = 3f;

    private WidgetRenderer() {
    }

    public static void update(Context context, int widgetId, WidgetKind fallback) {
        apply(context, widgetId, fallback);
        MinuteAlarm.sync(context);
    }

    /** Refresh every widget, used when the date, time or time zone changes. */
    public static void updateAll(Context context) {
        for (WidgetKind kind : WidgetKind.values()) {
            for (int id : widgetIds(context, kind)) {
                apply(context, id, kind);
            }
        }
        MinuteAlarm.sync(context);
    }

    /** The minute tick: redraws the drawn faces and leaves the TextClocks alone. */
    public static void updateTicking(Context context) {
        for (WidgetKind kind : WidgetKind.values()) {
            for (int id : widgetIds(context, kind)) {
                if (!Font.of(WidgetConfig.load(context, id).font).isSystem()) {
                    apply(context, id, kind);
                }
            }
        }
    }

    private static int[] widgetIds(Context context, WidgetKind kind) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        return manager.getAppWidgetIds(new ComponentName(context, kind.provider));
    }

    private static void apply(Context context, int widgetId, WidgetKind fallback) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        Bundle options = manager.getAppWidgetOptions(widgetId);
        // Launchers report the visible width as the minimum width and the
        // visible height as the maximum height of the current cell range.
        // Using min-height here makes the real widget noticeably smaller than
        // the in-app preview.
        int widthDp = options == null
                ? 0 : options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        int heightDp = options == null
                ? 0 : options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        if (widthDp <= 0) {
            widthDp = fallback.fallbackWidth;
        }
        if (heightDp <= 0) {
            heightDp = fallback.fallbackHeight;
        }
        WidgetConfig config = WidgetConfig.load(context, widgetId);
        float density = context.getResources().getDisplayMetrics().density;
        int widthPx = Math.round(widthDp * density);
        int heightPx = Math.round(heightDp * density);
        manager.updateAppWidget(widgetId,
                build(context, config, fallback, widthPx, heightPx));
    }

    public static RemoteViews build(Context context, WidgetConfig config, WidgetKind kind,
                                    int widthPx, int heightPx) {
        return build(context, config, kind, widthPx, heightPx, true);
    }

    /**
     * @param clickable whether tapping the widget opens the clock. The studio
     *                  and the pin sheet pass false: they show the widget as a
     *                  picture, so a tap there should do nothing.
     */
    public static RemoteViews build(Context context, WidgetConfig config, WidgetKind kind,
                                    int widthPx, int heightPx, boolean clickable) {
        Style style = Style.of(config.style);
        Font font = Font.of(config.font);
        String pkg = context.getPackageName();
        RemoteViews views = new RemoteViews(pkg, style.layout);

        float density = context.getResources().getDisplayMetrics().density;
        float scaled = context.getResources().getDisplayMetrics().scaledDensity;
        int widthDp = widthPx > 0 ? Math.round(widthPx / density) : kind.fallbackWidth;
        int heightDp = heightPx > 0 ? Math.round(heightPx / density) : kind.fallbackHeight;
        int actualWidth = widthPx > 0 ? widthPx : Math.round(widthDp * density);
        int actualHeight = heightPx > 0 ? heightPx : Math.round(heightDp * density);

        boolean light = config.isLightText(style);
        int primary = light ? 0xFFFFFFFF : 0xFF0A1526;
        int secondary = light ? 0xB8FFFFFF : 0x99101526;
        int tertiary = light ? 0x99FFFFFF : 0x99101526;
        int accent = light ? 0xFF8FD8FF : 0xFF1668FF;

        int hourColor = config.hourColor == WidgetConfig.COLOR_AUTO
                ? primary : config.hourColor;
        int minuteColor = config.minuteColor == WidgetConfig.COLOR_AUTO
                ? (config.duo ? accent : primary) : config.minuteColor;
        int colonColor = config.colonColor == WidgetConfig.COLOR_AUTO
                ? hourColor : config.colonColor;
        int dateColor = config.dateColor == WidgetConfig.COLOR_AUTO
                ? secondary : config.dateColor;
        int weekdayColor = config.weekdayColor == WidgetConfig.COLOR_AUTO
                ? tertiary : config.weekdayColor;
        int secondsColor = config.secondsColor == WidgetConfig.COLOR_AUTO
                ? secondary : config.secondsColor;

        float padDp = clamp(Math.min(widthDp, heightDp) * 0.04f, 4.5f, 11f);
        int pad = Math.round(padDp * density);
        views.setViewPadding(R.id.widget_content, pad, pad, pad, pad);

        float base = Math.min(widthDp, heightDp);
        float availW = Math.max(24f, widthDp - padDp * 2f);
        float dateSp = fitDateSize(context, config,
                clamp(base * 0.055f + 5f, 9.5f, 16f), availW);
        boolean dated = config.showDate || config.showWeekday;
        boolean dateAbove = config.datePosition == WidgetConfig.DATE_TOP;
        int gap = Math.round(DATE_ROW_GAP_DP * density);
        float dateReserve = dated ? dateSp * 1.35f + 3f : 0f;

        float slotH = Math.max(24f, heightDp - padDp * 2f - dateReserve - 2f);
        float[] fit = fitTime(context, style, font, config, availW, slotH, scaled);
        // Pulling the date towards the time frees room, so the clock is fitted
        // again with the tighter gap before the final padding is measured.
        for (int pass = 0; pass < 2; pass++) {
            float natural = naturalGap(context, font, fit[0], config, dateSp, dateAbove);
            slotH = Math.max(24f, heightDp - padDp * 2f - dateReserve
                    + style.dateTighten * natural - 2f);
            fit = fitTime(context, style, font, config, availW, slotH, scaled);
        }
        float timeSp = fit[0];
        float squeeze = fit[1];
        int tighten = Math.round(style.dateTighten
                * naturalGap(context, font, timeSp, config, dateSp, dateAbove) * density);

        RemoteViews dateRow = null;
        if (dated) {
            dateRow = new RemoteViews(pkg, R.layout.widget_row_date);
            dateRow.setTextViewText(R.id.widget_date, config.dateText());
            dateRow.setTextViewText(R.id.widget_weekday, config.weekdayText());
            dateRow.setTextColor(R.id.widget_date, dateColor);
            dateRow.setTextColor(R.id.widget_weekday, weekdayColor);
            dateRow.setTextColor(R.id.widget_dot, tertiary);
            dateRow.setTextViewTextSize(R.id.widget_date, TypedValue.COMPLEX_UNIT_SP, dateSp);
            dateRow.setTextViewTextSize(R.id.widget_weekday, TypedValue.COMPLEX_UNIT_SP,
                    Math.min(dateSp, Math.max(8f, dateSp - 0.5f)));
            dateRow.setViewVisibility(R.id.widget_date,
                    config.showDate ? View.VISIBLE : View.GONE);
            dateRow.setViewVisibility(R.id.widget_weekday,
                    config.showWeekday ? View.VISIBLE : View.GONE);
            dateRow.setViewVisibility(R.id.widget_dot,
                    config.showDate && config.showWeekday ? View.VISIBLE : View.GONE);
            dateRow.setViewPadding(R.id.widget_date_row, 0, dateAbove ? 0 : gap, 0,
                    dateAbove ? gap : 0);
        }

        boolean bitmapFace = !font.isSystem();
        RemoteViews block = new RemoteViews(pkg,
                bitmapFace ? R.layout.clock_block_bitmap : R.layout.clock_block_system);
        // The block is the tall element, so the date is pulled towards the
        // digits by shrinking the block instead of the date row.
        block.setViewPadding(R.id.clock_block, 0, dateAbove ? -tighten : 0, 0,
                dateAbove ? 0 : -tighten);
        float secondsSp = secondsSize(timeSp);
        int secondsVisibility = config.seconds ? View.VISIBLE : View.GONE;
        boolean stacked = style.isStacked();
        block.setViewVisibility(R.id.clock_inline, stacked ? View.GONE : View.VISIBLE);
        block.setViewVisibility(R.id.clock_stack, stacked ? View.VISIBLE : View.GONE);
        // The seconds stay a TextClock even on a drawn face: it ticks for free,
        // and one wake up per second would not be worth the drawn digits. A
        // TextClock has no text until it is attached, so give it the two digits
        // it is about to show: the row then measures the room it will need
        // before the first layout, instead of finding the text missing and
        // squeezing the seconds out of the widget.
        int secondsView = stacked ? R.id.widget_seconds_stack : R.id.widget_seconds;
        block.setTextColor(secondsView, secondsColor);
        block.setTextViewTextSize(secondsView, TypedValue.COMPLEX_UNIT_SP, secondsSp);
        block.setTextViewText(secondsView, "00");
        // The digits sit on the row's bottom by their font metrics, so a
        // seconds label bottom aligned like them would hang below the digits'
        // baseline, more so the taller the face. Slide it up onto that baseline;
        // a translation moves the drawing without touching the row's layout.
        block.setFloat(secondsView, "setTranslationY",
                -baselineLift(context, font, timeSp, secondsSp, scaled));
        block.setViewVisibility(secondsView, secondsVisibility);
        if (bitmapFace) {
            bindDrawnBlock(context, block, style, font, config, timeSp, scaled, squeeze,
                    hourColor, colonColor, minuteColor);
        } else if (stacked) {
            setClockFormat(block, R.id.widget_hour, config.h24 ? "HH" : "h");
            setClockFormat(block, R.id.widget_minute, "mm");
            block.setTextColor(R.id.widget_hour, hourColor);
            block.setTextColor(R.id.widget_minute, minuteColor);
            block.setTextViewTextSize(R.id.widget_hour, TypedValue.COMPLEX_UNIT_SP, timeSp);
            block.setTextViewTextSize(R.id.widget_minute, TypedValue.COMPLEX_UNIT_SP, timeSp);
            block.setFloat(R.id.widget_hour, "setLetterSpacing", style.letterSpacing);
            block.setFloat(R.id.widget_minute, "setLetterSpacing", style.letterSpacing);
            // The seconds widen the minute row; an invisible twin keeps the hour
            // row just as wide so the hour moves left with the minute.
            block.setTextViewTextSize(R.id.widget_hour_pad, TypedValue.COMPLEX_UNIT_SP,
                    secondsSp);
            block.setViewVisibility(R.id.widget_hour_pad,
                    config.seconds ? View.INVISIBLE : View.GONE);
        } else {
            setClockFormat(block, R.id.widget_time_hour, config.h24 ? "HH" : "h");
            setClockFormat(block, R.id.widget_time_minute, "mm");
            block.setTextColor(R.id.widget_time_hour, hourColor);
            block.setTextColor(R.id.widget_time_colon, colonColor);
            block.setTextColor(R.id.widget_time_minute, minuteColor);
            for (int id : new int[]{R.id.widget_time_hour, R.id.widget_time_colon,
                    R.id.widget_time_minute}) {
                block.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, timeSp);
                block.setFloat(id, "setLetterSpacing", style.letterSpacing);
                if (squeeze != 1f) {
                    block.setFloat(id, "setTextScaleX", squeeze);
                }
            }
        }

        boolean dateRowAbove = config.datePosition == WidgetConfig.DATE_TOP;
        // A host re-applies actions onto the live view when the layout id stays
        // the same, and addView would then stack a second copy of every row.
        views.removeAllViews(R.id.widget_content);
        if (dateRow != null && dateRowAbove) {
            views.addView(R.id.widget_content, dateRow);
        }
        views.addView(R.id.widget_content, block);
        if (dateRow != null && !dateRowAbove) {
            views.addView(R.id.widget_content, dateRow);
        }

        int background = config.resolveBackground();
        if (Color.alpha(background) == 0) {
            views.setViewVisibility(R.id.widget_bg, View.GONE);
        } else {
            views.setViewVisibility(R.id.widget_bg, View.VISIBLE);
            views.setImageViewBitmap(R.id.widget_bg,
                    backgroundBitmap(background, actualWidth, actualHeight));
        }

        if (clickable) {
            // Send the clock straight from the home screen. Going through an
            // activity of ours would be one app opening another, which ColorOS
            // and other domestic systems block by bringing the caller forward,
            // so the tap landed back in AirTime instead of the clock.
            Intent intent = ClockTarget.tapIntent(context);
            if (intent == null) {
                intent = new Intent(context, ClockLaunchActivity.class);
            } else {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            PendingIntent pending = PendingIntent.getActivity(context, REQUEST_CLOCK, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(R.id.widget_root, pending);
        }
        return views;
    }

    /** Shrinks the date row until date, dot and weekday fit on one line. */
    private static float fitDateSize(Context context, WidgetConfig config, float dateSp,
                                     float availW) {
        float density = context.getResources().getDisplayMetrics().density;
        float scaled = context.getResources().getDisplayMetrics().scaledDensity;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint.setTextSize(dateSp * scaled);

        float width = 0f;
        if (config.showDate) {
            paint.setLetterSpacing(0.05f);
            width += paint.measureText(config.dateText());
        }
        if (config.showDate && config.showWeekday) {
            paint.setLetterSpacing(0f);
            width += paint.measureText("·") + 12f * density;
        }
        if (config.showWeekday) {
            paint.setLetterSpacing(0.03f);
            width += paint.measureText(config.weekdayText());
        }

        float availPx = availW * density;
        if (width <= availPx || width <= 0f) {
            return dateSp;
        }
        return Math.max(8f, dateSp * availPx / width);
    }

    /**
     * Fits the clock to the available box using the real digit font metrics.
     * Returns the text size in sp and the horizontal squeeze to apply; only the
     * giant face squeezes, because it sizes by height and lets the digits go
     * tall and narrow to stay inside the width.
     */
    private static float[] fitTime(Context context, Style style, Font font,
                                   WidgetConfig config, float availW, float slotH,
                                   float scaled) {
        Typeface typeface = font.typeface(context);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(typeface);
        paint.setLetterSpacing(style.letterSpacing);
        paint.setTextSize(100f);

        String sample = style.isStacked() ? "00" : "00:00";
        float width100;
        if (font.isSystem()) {
            // The row is TextClocks, so the width TextView will lay out is
            // exactly what the paint measures for the sample.
            width100 = Math.max(1f, paint.measureText(sample));
        } else {
            // A drawn face puts every digit in the widest digit's cell (see
            // BitmapClock), so that cell row is the width it will occupy.
            float cell100 = 0f;
            for (char digit = '0'; digit <= '9'; digit++) {
                cell100 = Math.max(cell100, paint.measureText(String.valueOf(digit)));
            }
            width100 = Math.max(1f, style.isStacked()
                    ? cell100 * 2f : cell100 * 4f + paint.measureText(":"));
        }
        Paint.FontMetrics metrics = paint.getFontMetrics();
        float height100 = Math.max(1f, metrics.descent - metrics.ascent);

        float density = context.getResources().getDisplayMetrics().density;
        float widthPx = availW * density;
        float slotPx = slotH * density;

        float sizePx = 0f;
        float squeeze = 1f;
        float secondsPx = 0f;
        // The seconds size follows the clock size, so measure it and fit again.
        for (int pass = 0; pass < 2; pass++) {
            if (style == Style.HUGE) {
                float digitsPx = Math.max(1f, widthPx - secondsPx);
                sizePx = slotPx * 100f / height100;
                squeeze = Math.min(1f, digitsPx / (width100 * sizePx / 100f));
                if (squeeze < MIN_SQUEEZE) {
                    squeeze = MIN_SQUEEZE;
                    sizePx = Math.min(sizePx, digitsPx * 100f / (width100 * squeeze));
                }
            } else {
                float sizeForWidth = Math.max(1f, widthPx - secondsPx) * 100f / width100;
                float sizeForHeight = slotPx * 100f
                        / (height100 * (style.isStacked() ? 2f * 1.04f : 1.06f));
                sizePx = Math.min(sizeForWidth, sizeForHeight);
                squeeze = 1f;
            }
            sizePx = clamp(sizePx, 13f * scaled, 420f * scaled);
            // Drawn faces keep the seconds as a system TextClock, so reserve
            // the width the system face actually uses, not the app face's.
            Typeface secondsFace = font.isSystem() ? typeface : Font.SYSTEM.typeface(context);
            secondsPx = config.seconds
                    ? secondsWidth(secondsFace, sizePx / scaled, scaled, density) : 0f;
        }
        return new float[]{sizePx / scaled, squeeze};
    }

    /** Width of the seconds label and its start margin, never below its min width. */
    private static float secondsWidth(Typeface typeface, float timeSp, float scaled,
                                       float density) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(typeface);
        paint.setTextSize(secondsSize(timeSp) * scaled);
        return Math.max(paint.measureText("00"), SECONDS_MIN_DP * density) + 2f * density;
    }

    private static float secondsSize(float timeSp) {
        return clamp(timeSp * SECONDS_OF_TIME, 8f, 20f);
    }

    /** Distance the seconds slide up to sit on the digits' baseline. */
    private static int baselineLift(Context context, Font font, float timeSp, float secondsSp,
                                    float scaled) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(font.typeface(context));
        paint.setTextSize(timeSp * scaled);
        float clockDescent = paint.getFontMetrics().descent;
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint.setTextSize(secondsSp * scaled);
        float secondsDescent = paint.getFontMetrics().descent;
        return Math.max(0, Math.round(clockDescent - secondsDescent));
    }

    /**
     * Distance in dp between the digit ink and the date ink before any
     * tightening: the space the font leaves outside the ink plus the row gap.
     */
    private static float naturalGap(Context context, Font font, float timeSp,
                                    WidgetConfig config, float dateSp, boolean above) {
        float density = context.getResources().getDisplayMetrics().density;
        float[] clock = inkSpace(context, font.typeface(context), timeSp, "0");
        Typeface dateTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        String date = config.showDate ? config.dateText() : config.weekdayText();
        float[] dateSpace = inkSpace(context, dateTypeface, dateSp, date);
        float px = above ? dateSpace[1] + clock[0] : clock[1] + dateSpace[0];
        return DATE_ROW_GAP_DP + px / density;
    }

    /** Space in px above and below the ink of a sample, as TextView lays it out. */
    private static float[] inkSpace(Context context, Typeface typeface, float sizeSp,
                                    String sample) {
        TextView probe = new TextView(context);
        probe.setTypeface(typeface);
        probe.setIncludeFontPadding(false);
        probe.setSingleLine(true);
        probe.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        probe.setText(sample);
        probe.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));

        Rect bounds = new Rect();
        probe.getPaint().getTextBounds(sample, 0, sample.length(), bounds);
        int baseline = probe.getBaseline();
        return new float[]{baseline + bounds.top, probe.getMeasuredHeight() - baseline - bounds.bottom};
    }

    /**
     * Draws the digits of a face the platform cannot inflate, see
     * {@link BitmapClock}: this block has ImageViews where the system face has
     * TextClocks, and each one gets a tinted mask.
     */
    private static void bindDrawnBlock(Context context, RemoteViews block, Style style,
                                       Font font, WidgetConfig config, float timeSp,
                                       float scaled, float squeeze, int hourColor,
                                       int colonColor, int minuteColor) {
        Calendar now = Calendar.getInstance();
        String hour = BitmapClock.hour(config.h24, now.get(Calendar.HOUR_OF_DAY));
        String minute = BitmapClock.twoDigits(now.get(Calendar.MINUTE));
        float sizePx = timeSp * scaled;
        if (style.isStacked()) {
            draw(block, context, font, R.id.widget_hour, hour, sizePx, style.letterSpacing,
                    squeeze, hourColor);
            draw(block, context, font, R.id.widget_minute, minute, sizePx, style.letterSpacing,
                    squeeze, minuteColor);
            // The seconds widen the minute row; padding the hour row by the
            // same amount keeps the hour at the minute's left edge.
            float density = context.getResources().getDisplayMetrics().density;
            int pad = config.seconds
                    ? Math.round(secondsWidth(Font.SYSTEM.typeface(context), timeSp, scaled,
                            density))
                    : 0;
            block.setViewPadding(R.id.clock_hour_row, 0, 0, pad, 0);
        } else {
            draw(block, context, font, R.id.widget_time_hour, hour, sizePx, style.letterSpacing,
                    squeeze, hourColor);
            draw(block, context, font, R.id.widget_time_colon, ":", sizePx, style.letterSpacing,
                    squeeze, colonColor);
            draw(block, context, font, R.id.widget_time_minute, minute, sizePx,
                    style.letterSpacing, squeeze, minuteColor);
        }
    }

    private static void draw(RemoteViews views, Context context, Font font, int viewId,
                             String text, float sizePx, float letterSpacing, float scaleX,
                             int color) {
        views.setImageViewBitmap(viewId,
                BitmapClock.text(context, font, text, sizePx, letterSpacing, scaleX));
        views.setColorStateList(viewId, "setImageTintList", ColorStateList.valueOf(color));
    }

    private static void setClockFormat(RemoteViews views, int viewId, String format) {
        views.setCharSequence(viewId, "setFormat12Hour", format);
        views.setCharSequence(viewId, "setFormat24Hour", format);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(value, max));
    }

    private static Bitmap backgroundBitmap(int color, int widthPx, int heightPx) {
        int width = Math.max(1, widthPx);
        int height = Math.max(1, heightPx);
        int longest = Math.max(width, height);
        float factor = Math.min(1f, MAX_BG_SIDE / (float) Math.max(1, longest));
        int bitmapWidth = Math.max(1, Math.round(width * factor));
        int bitmapHeight = Math.max(1, Math.round(height * factor));

        Bitmap bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        float radius = Math.min(bitmapWidth, bitmapHeight) * 0.11f;
        canvas.drawRoundRect(0f, 0f, bitmapWidth, bitmapHeight, radius, radius, paint);
        return bitmap;
    }
}
