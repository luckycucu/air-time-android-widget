package com.airtime.widget;

import androidx.annotation.LayoutRes;
import androidx.annotation.StringRes;

/**
 * The three clock faces. They share one container layout: the renderer stacks
 * the label, the date row and the font specific clock block inside it, so the
 * date can sit above or below the time without a second layout per face.
 */
public enum Style {
    LIGHT(R.string.style_light, Category.INLINE, WidgetKind.WIDE, 0.015f, 2f / 3f),
    TWOLINE(R.string.style_twoline, Category.STACKED, WidgetKind.TALL, 0.04f, 1f / 3f),
    HUGE(R.string.style_huge, Category.INLINE, WidgetKind.LARGE, 0.01f, 2f / 3f);

    public enum Category {
        INLINE, STACKED
    }

    @StringRes
    public final int label;
    @LayoutRes
    public final int layout = R.layout.widget_style;
    public final Category category;
    /** The launcher entry used when this face is added from the studio. */
    public final WidgetKind providerKind;
    public final float letterSpacing;
    /** Share of the natural date to time gap this face removes. */
    public final float dateTighten;
    /** Every face floats on the wallpaper by default. */
    public final int background = 0x00000000;

    Style(@StringRes int label, Category category, WidgetKind providerKind,
          float letterSpacing, float dateTighten) {
        this.label = label;
        this.category = category;
        this.providerKind = providerKind;
        this.letterSpacing = letterSpacing;
        this.dateTighten = dateTighten;
    }

    public boolean isStacked() {
        return category == Category.STACKED;
    }

    public static Style of(int index) {
        Style[] all = values();
        return index >= 0 && index < all.length ? all[index] : LIGHT;
    }
}
