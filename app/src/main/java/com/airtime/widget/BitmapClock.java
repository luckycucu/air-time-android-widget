package com.airtime.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.LruCache;

/**
 * Draws the time the way a TextClock would, but into an alpha mask bitmap.
 *
 * <p>The home screen inflates the widget's RemoteViews in its own process with
 * a restricted context, and a restricted context makes {@code TextView} skip
 * {@code android:fontFamily} font resources: every app face silently fell back
 * to the system one on the home screen. Nothing in RemoteViews can carry a
 * {@link Typeface} or a drawable across that process boundary, so the digits
 * are drawn here and travel as bitmaps.
 *
 * <p>The mask is one byte per pixel and carries no colour: the host tints it
 * with {@code ImageView.setImageTintList}, so a single bitmap serves the plain,
 * the two tone and the custom colour settings.
 */
final class BitmapClock {

    /** Masks are small; the cache only saves redrawing the same digits. */
    private static final int CACHE_BYTES = 4 * 1024 * 1024;

    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(CACHE_BYTES) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private BitmapClock() {
    }

    static String hour(boolean h24, int hourOfDay) {
        if (h24) {
            return hourOfDay < 10 ? "0" + hourOfDay : String.valueOf(hourOfDay);
        }
        int hour = hourOfDay % 12;
        return String.valueOf(hour == 0 ? 12 : hour);
    }

    static String twoDigits(int value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    /**
     * Paints {@code text} as an alpha mask sized like a single line TextView
     * with {@code includeFontPadding} off, so the drawn digits sit on the same
     * baseline and take the same room as the TextClock they replace.
     *
     * <p>Digits are laid out in equal cells, the widest digit the face has,
     * and each one is centred in its cell: the tabular figures the system face
     * already has. Without that, a face whose {@code 0} is much wider than its
     * {@code 1} (Monoton's is twice as wide) would draw a narrow time inside a
     * row measured for {@code 00:00}, leaving margins on both sides that the
     * system face never shows. Equal cells also keep the row the same width as
     * the minutes change, so the clock does not breathe.
     */
    static Bitmap text(Context context, Font font, String text, float sizePx,
                       float letterSpacing, float scaleX) {
        int density = context.getResources().getDisplayMetrics().densityDpi;
        String key = font.ordinal() + ":" + Math.round(sizePx * 10f) + ":"
                + Float.floatToIntBits(letterSpacing) + ":" + Math.round(scaleX * 1000f)
                + ":" + density + ":" + text;
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(font.typeface(context));
        paint.setTextSize(sizePx);
        paint.setTextScaleX(scaleX);
        paint.setLetterSpacing(letterSpacing);
        paint.setColor(0xFFFFFFFF);

        boolean digits = isDigits(text);
        float cell = 0f;
        if (digits) {
            for (char digit = '0'; digit <= '9'; digit++) {
                cell = Math.max(cell, paint.measureText(String.valueOf(digit)));
            }
        }

        Paint.FontMetrics metrics = paint.getFontMetrics();
        int width = Math.max(1, (int) Math.ceil(digits
                ? cell * text.length() : paint.measureText(text)));
        int height = Math.max(1, (int) Math.ceil(metrics.descent - metrics.ascent));

        Bitmap drawing = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(drawing);
        // drawText ignores the paint's letter spacing, so advance by hand: that
        // is the spacing a TextView puts between the digits.
        float x = 0f;
        float baseline = -metrics.ascent;
        for (int i = 0; i < text.length(); ) {
            int codePoint = text.codePointAt(i);
            int step = Character.charCount(codePoint);
            String glyph = text.substring(i, i + step);
            float glyphWidth = paint.measureText(glyph);
            if (digits) {
                canvas.drawText(glyph, x + (cell - glyphWidth) / 2f, baseline, paint);
                x += cell;
            } else {
                canvas.drawText(glyph, x, baseline, paint);
                x += glyphWidth;
            }
            i += step;
        }

        Bitmap mask = drawing.extractAlpha();
        drawing.recycle();
        mask.setDensity(density);
        CACHE.put(key, mask);
        return mask;
    }

    private static boolean isDigits(String text) {
        if (text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) < '0' || text.charAt(i) > '9') {
                return false;
            }
        }
        return true;
    }
}
