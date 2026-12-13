package com.airtime.widget;

import android.content.Context;
import android.graphics.Typeface;

import androidx.annotation.FontRes;
import androidx.annotation.StringRes;
import androidx.core.content.res.ResourcesCompat;

/**
 * The selectable digit typefaces.
 *
 * <p>Only the system face can travel as text: the home screen inflates the
 * widget's RemoteViews with a restricted context, where {@code TextView} skips
 * {@code android:fontFamily} font resources, so a face from the app is drawn by
 * {@link BitmapClock} instead.
 */
public enum Font {
    SYSTEM(R.string.font_system, 0),
    OUTFIT(R.string.font_outfit, R.font.outfit_light),
    NUNITO(R.string.font_nunito, R.font.nunito_black),
    BARLOW(R.string.font_barlow, R.font.barlow_thin),
    RUBIK(R.string.font_rubik, R.font.rubik_bold),
    SPACE(R.string.font_space, R.font.spacegrotesk_bold),
    BAHIANA(R.string.font_bahiana, R.font.bahiana_regular),
    JETBRAINS(R.string.font_jetbrains, R.font.jetbrains_mono_bold),
    E1234(R.string.font_e1234, R.font.e1234_regular),
    MCFRIES(R.string.font_mcfries, R.font.mcdonalds_fries),
    MONOTON(R.string.font_monoton, R.font.monoton),
    NABLA(R.string.font_nabla, R.font.nabla),
    BASKERVVILLE(R.string.font_baskervville, R.font.baskervville),
    BIG_SNOW(R.string.font_big_snow, R.font.big_snow),
    CHAPPA(R.string.font_chappa, R.font.chappa),
    FULBO(R.string.font_fulbo, R.font.fulbo),
    MASEGO(R.string.font_masego, R.font.masego),
    MONTREAU(R.string.font_montreau, R.font.montreau),
    ONE_DAY(R.string.font_one_day, R.font.one_day),
    PIXOPEDIA(R.string.font_pixopedia, R.font.pixopedia),
    PULSAR(R.string.font_pulsar, R.font.pulsar),
    SORIA(R.string.font_soria, R.font.soria),
    SUNDAY(R.string.font_sunday, R.font.sunday),
    THIS_JULY(R.string.font_this_july, R.font.this_july);

    @StringRes
    public final int label;
    @FontRes
    public final int fontRes;

    Font(@StringRes int label, @FontRes int fontRes) {
        this.label = label;
        this.fontRes = fontRes;
    }

    /** The face the platform draws itself, as text that ticks for free. */
    public boolean isSystem() {
        return fontRes == 0;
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
