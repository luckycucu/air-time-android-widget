package com.airtime.widget;

import android.content.Context;
import android.graphics.Typeface;

import androidx.annotation.FontRes;
import androidx.annotation.LayoutRes;
import androidx.annotation.StringRes;
import androidx.core.content.res.ResourcesCompat;

/**
 * The selectable digit typefaces. RemoteViews cannot change a typeface at
 * runtime, so each font also owns a nested clock block layout with the family
 * baked in.
 */
public enum Font {
    SYSTEM(R.string.font_system, 0, R.layout.clock_block_system),
    OUTFIT(R.string.font_outfit, R.font.outfit_light, R.layout.clock_block_outfit),
    NUNITO(R.string.font_nunito, R.font.nunito_black, R.layout.clock_block_nunito),
    BARLOW(R.string.font_barlow, R.font.barlow_thin, R.layout.clock_block_barlow),
    RUBIK(R.string.font_rubik, R.font.rubik_bold, R.layout.clock_block_rubik),
    SPACE(R.string.font_space, R.font.spacegrotesk_bold, R.layout.clock_block_space),
    BAHIANA(R.string.font_bahiana, R.font.bahiana_regular, R.layout.clock_block_bahiana),
    JETBRAINS(R.string.font_jetbrains, R.font.jetbrains_mono_bold, R.layout.clock_block_jetbrains),
    E1234(R.string.font_e1234, R.font.e1234_regular, R.layout.clock_block_e1234),
    MCFRIES(R.string.font_mcfries, R.font.mcdonalds_fries, R.layout.clock_block_mcdonalds),
    MONOTON(R.string.font_monoton, R.font.monoton, R.layout.clock_block_monoton),
    NABLA(R.string.font_nabla, R.font.nabla, R.layout.clock_block_nabla);

    @StringRes
    public final int label;
    @FontRes
    public final int fontRes;
    @LayoutRes
    public final int blockLayout;

    Font(@StringRes int label, @FontRes int fontRes, @LayoutRes int blockLayout) {
        this.label = label;
        this.fontRes = fontRes;
        this.blockLayout = blockLayout;
    }

    public Typeface typeface(Context context) {
        if (fontRes == 0) {
            return Typeface.create("sans-serif-medium", Typeface.NORMAL);
        }
        Typeface typeface = ResourcesCompat.getFont(context, fontRes);
        return typeface == null ? Typeface.SANS_SERIF : typeface;
    }

    public static Font of(int index) {
        Font[] all = values();
        return index >= 0 && index < all.length ? all[index] : SYSTEM;
    }
}
