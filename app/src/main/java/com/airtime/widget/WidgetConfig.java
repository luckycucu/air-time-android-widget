package com.airtime.widget;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Per widget settings, falling back to the settings chosen in the app. */
public final class WidgetConfig {

    public static final int TONE_AUTO = 0;
    public static final int TONE_LIGHT = 1;
    public static final int TONE_DARK = 2;

    public static final int LANG_ZH = 0;
    public static final int LANG_EN = 1;

    public static final int DATE_TOP = 0;
    public static final int DATE_BOTTOM = 1;

    public static final int FORMAT_YMD = 0;
    public static final int FORMAT_MD = 1;
    public static final int FORMAT_DMY = 2;
    public static final int FORMAT_DM = 3;

    /** Use the background that belongs to the selected style. */
    public static final int COLOR_AUTO = Integer.MIN_VALUE;

    private static final String PREFS = "airtime";
    private static final String STUDIO = "studio.";
    private static final String SCHEMA = "schema";
    private static final int SCHEMA_VERSION = 4;

    public int style = Style.LIGHT.ordinal();
    public int font = Font.SYSTEM.ordinal();
    public int language = LANG_ZH;
    public boolean h24 = true;
    public boolean seconds = false;
    public boolean showDate = true;
    public boolean showWeekday = true;
    public boolean duo = false;
    public int hourColor = COLOR_AUTO;
    public int minuteColor = COLOR_AUTO;
    public int colonColor = COLOR_AUTO;
    public int dateColor = COLOR_AUTO;
    public int weekdayColor = COLOR_AUTO;
    public int secondsColor = COLOR_AUTO;
    public int datePosition = DATE_BOTTOM;
    public int dateFormat = FORMAT_MD;
    public int tone = TONE_AUTO;
    public int bgColor = COLOR_AUTO;

    public int resolveBackground() {
        return bgColor == COLOR_AUTO ? Style.of(style).background : bgColor;
    }

    public boolean isLightText() {
        return isLightText(Style.of(style));
    }

    public boolean isLightText(Style style) {
        int resolved = tone;
        if (resolved == TONE_AUTO) {
            int background = bgColor == COLOR_AUTO ? style.background : bgColor;
            if (Color.alpha(background) < 40) {
                resolved = TONE_LIGHT;
            } else {
                resolved = Color.luminance(background) < 0.5f ? TONE_LIGHT : TONE_DARK;
            }
        }
        return resolved == TONE_LIGHT;
    }

    public String dateText() {
        boolean english = language == LANG_EN;
        String pattern;
        Locale locale = english ? Locale.US : Locale.SIMPLIFIED_CHINESE;
        switch (dateFormat) {
            case FORMAT_MD:
                pattern = english ? "MM/dd" : "M月d日";
                break;
            case FORMAT_DMY:
                pattern = "d MMMM yyyy";
                locale = Locale.US;
                break;
            case FORMAT_DM:
                pattern = "d MMMM";
                locale = Locale.US;
                break;
            default:
                pattern = english ? "yyyy/MM/dd" : "yyyy年M月d日";
                break;
        }
        return new SimpleDateFormat(pattern, locale).format(new Date());
    }

    public String weekdayText() {
        Locale locale = language == LANG_EN ? Locale.US : Locale.SIMPLIFIED_CHINESE;
        return new SimpleDateFormat("EEEE", locale).format(new Date());
    }

    public void writeState(Bundle outState) {
        outState.putInt("style", style);
        outState.putInt("font", font);
        outState.putInt("language", language);
        outState.putBoolean("h24", h24);
        outState.putBoolean("seconds", seconds);
        outState.putBoolean("showDate", showDate);
        outState.putBoolean("showWeekday", showWeekday);
        outState.putBoolean("duo", duo);
        outState.putInt("hourColor", hourColor);
        outState.putInt("minuteColor", minuteColor);
        outState.putInt("colonColor", colonColor);
        outState.putInt("dateColor", dateColor);
        outState.putInt("weekdayColor", weekdayColor);
        outState.putInt("secondsColor", secondsColor);
        outState.putInt("datePosition", datePosition);
        outState.putInt("dateFormat", dateFormat);
        outState.putInt("tone", tone);
        outState.putInt("bgColor", bgColor);
    }

    public static WidgetConfig readState(Bundle state) {
        WidgetConfig c = new WidgetConfig();
        if (state == null || !state.containsKey("style")) {
            return c;
        }
        c.style = state.getInt("style", c.style);
        c.font = state.getInt("font", c.font);
        c.language = state.getInt("language", c.language);
        c.h24 = state.getBoolean("h24", c.h24);
        c.seconds = state.getBoolean("seconds", c.seconds);
        c.showDate = state.getBoolean("showDate", c.showDate);
        c.showWeekday = state.getBoolean("showWeekday", c.showWeekday);
        c.duo = state.getBoolean("duo", c.duo);
        c.hourColor = state.getInt("hourColor", c.hourColor);
        c.minuteColor = state.getInt("minuteColor", c.minuteColor);
        c.colonColor = state.getInt("colonColor", c.colonColor);
        c.dateColor = state.getInt("dateColor", c.dateColor);
        c.weekdayColor = state.getInt("weekdayColor", c.weekdayColor);
        c.secondsColor = state.getInt("secondsColor", c.secondsColor);
        c.datePosition = state.getInt("datePosition", c.datePosition);
        c.dateFormat = state.getInt("dateFormat", c.dateFormat);
        c.tone = state.getInt("tone", c.tone);
        c.bgColor = state.getInt("bgColor", c.bgColor);
        return c;
    }

    public WidgetConfig copy() {
        WidgetConfig c = new WidgetConfig();
        c.style = style;
        c.font = font;
        c.language = language;
        c.h24 = h24;
        c.seconds = seconds;
        c.showDate = showDate;
        c.showWeekday = showWeekday;
        c.duo = duo;
        c.hourColor = hourColor;
        c.minuteColor = minuteColor;
        c.colonColor = colonColor;
        c.dateColor = dateColor;
        c.weekdayColor = weekdayColor;
        c.secondsColor = secondsColor;
        c.datePosition = datePosition;
        c.dateFormat = dateFormat;
        c.tone = tone;
        c.bgColor = bgColor;
        return c;
    }

    public static WidgetConfig load(Context context, int widgetId) {
        migrate(context);
        SharedPreferences p = prefs(context);
        String prefix = "w" + widgetId + ".";
        if (!p.contains(prefix + "style")) {
            return loadStudio(context);
        }
        return read(p, prefix, defaultLanguage(context));
    }

    private static int defaultLanguage(Context context) {
        return AppLanguage.isEnglish(context) ? LANG_EN : LANG_ZH;
    }

    /** Whether this widget already has its own copied settings. */
    public static boolean exists(Context context, int widgetId) {
        return prefs(context).contains("w" + widgetId + ".style");
    }

    public static WidgetConfig loadStudio(Context context) {
        migrate(context);
        return read(prefs(context), STUDIO, defaultLanguage(context));
    }

    public void save(Context context, int widgetId) {
        write(prefs(context).edit(), "w" + widgetId + ".").apply();
    }

    public void saveStudio(Context context) {
        write(prefs(context).edit(), STUDIO).apply();
    }

    public static void forget(Context context, int widgetId) {
        SharedPreferences p = prefs(context);
        String prefix = "w" + widgetId + ".";
        SharedPreferences.Editor editor = p.edit();
        for (String key : p.getAll().keySet()) {
            if (key.startsWith(prefix)) {
                editor.remove(key);
            }
        }
        editor.apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /**
     * Upgrades saved face indexes: the old six faces became five, and paper and
     * duo were dropped. A widget that used the duo face keeps its accent minute
     * through the new two tone switch. Saved date settings that still hold the
     * old defaults follow the new ones.
     */
    private static void migrate(Context context) {
        SharedPreferences p = prefs(context);
        int version = p.getInt(SCHEMA, 0);
        if (version >= SCHEMA_VERSION) {
            return;
        }
        SharedPreferences.Editor editor = p.edit();
        for (String key : p.getAll().keySet()) {
            if (!key.equals(STUDIO + "style") && !(key.startsWith("w") && key.endsWith(".style"))) {
                continue;
            }
            int value = p.getInt(key, 0);
            if (version < 2) {
                value = value <= 1 ? value : value <= 3 ? 2 : value == 4 ? 3 : 0;
            }
            String prefix = key.substring(0, key.length() - "style".length());
            editor.putInt(key, value <= 1 ? 0 : value <= 3 ? 1 : 2);
            if (value == 3) {
                editor.putBoolean(prefix + "duo", true);
            }
        }
        if (version < 4) {
            for (String key : p.getAll().keySet()) {
                if (key.endsWith("dateFormat") && p.getInt(key, FORMAT_YMD) == FORMAT_YMD) {
                    editor.putInt(key, FORMAT_MD);
                } else if (key.endsWith("datePosition")
                        && p.getInt(key, DATE_TOP) == DATE_TOP) {
                    editor.putInt(key, DATE_BOTTOM);
                }
            }
        }
        editor.putInt(SCHEMA, SCHEMA_VERSION).apply();
    }

    private static WidgetConfig read(SharedPreferences p, String prefix, int defaultLanguage) {
        WidgetConfig c = new WidgetConfig();
        c.style = p.getInt(prefix + "style", c.style);
        c.font = p.getInt(prefix + "font", c.font);
        c.language = p.getInt(prefix + "language", defaultLanguage);
        c.h24 = p.getBoolean(prefix + "h24", c.h24);
        c.seconds = p.getBoolean(prefix + "seconds", c.seconds);
        c.showDate = p.getBoolean(prefix + "showDate", c.showDate);
        c.showWeekday = p.getBoolean(prefix + "showWeekday", c.showWeekday);
        c.duo = p.getBoolean(prefix + "duo", c.duo);
        c.hourColor = p.getInt(prefix + "hourColor", c.hourColor);
        c.minuteColor = p.getInt(prefix + "minuteColor", c.minuteColor);
        c.colonColor = p.getInt(prefix + "colonColor", c.colonColor);
        c.dateColor = p.getInt(prefix + "dateColor", c.dateColor);
        c.weekdayColor = p.getInt(prefix + "weekdayColor", c.weekdayColor);
        c.secondsColor = p.getInt(prefix + "secondsColor", c.secondsColor);
        c.datePosition = p.getInt(prefix + "datePosition", c.datePosition);
        c.dateFormat = p.getInt(prefix + "dateFormat", c.dateFormat);
        c.tone = p.getInt(prefix + "tone", c.tone);
        c.bgColor = p.getInt(prefix + "bgColor", c.bgColor);
        return c;
    }

    private SharedPreferences.Editor write(SharedPreferences.Editor editor, String prefix) {
        return editor
                .putInt(SCHEMA, SCHEMA_VERSION)
                .putInt(prefix + "style", style)
                .putInt(prefix + "font", font)
                .putInt(prefix + "language", language)
                .putBoolean(prefix + "h24", h24)
                .putBoolean(prefix + "seconds", seconds)
                .putBoolean(prefix + "showDate", showDate)
                .putBoolean(prefix + "showWeekday", showWeekday)
                .putBoolean(prefix + "duo", duo)
                .putInt(prefix + "hourColor", hourColor)
                .putInt(prefix + "minuteColor", minuteColor)
                .putInt(prefix + "colonColor", colonColor)
                .putInt(prefix + "dateColor", dateColor)
                .putInt(prefix + "weekdayColor", weekdayColor)
                .putInt(prefix + "secondsColor", secondsColor)
                .putInt(prefix + "datePosition", datePosition)
                .putInt(prefix + "dateFormat", dateFormat)
                .putInt(prefix + "tone", tone)
                .putInt(prefix + "bgColor", bgColor);
    }
}
