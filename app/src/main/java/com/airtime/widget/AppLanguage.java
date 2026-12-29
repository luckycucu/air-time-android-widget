package com.airtime.widget;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;

import java.util.Locale;

/**
 * The language of the app's own interface. It is separate from the date
 * language each widget carries: the interface defaults to the system locale,
 * using Simplified Chinese when the system is in Simplified Chinese and
 * English for every other locale.
 */
final class AppLanguage {

    static final int FOLLOW_SYSTEM = 0;
    static final int ZH = 1;
    static final int EN = 2;

    private static final String PREFS = "airtime_ui";
    private static final String KEY = "interface_language";

    private AppLanguage() {
    }

    static int getChoice(Context context) {
        int value = prefs(context).getInt(KEY, FOLLOW_SYSTEM);
        return value >= FOLLOW_SYSTEM && value <= EN ? value : FOLLOW_SYSTEM;
    }

    static void setChoice(Context context, int choice) {
        prefs(context).edit().putInt(KEY, choice).apply();
    }

    static int labelRes(int choice) {
        switch (choice) {
            case ZH:
                return R.string.lang_zh_simplified;
            case EN:
                return R.string.lang_en;
            default:
                return R.string.lang_follow_system;
        }
    }

    static Locale resolve(Context context) {
        int choice = getChoice(context);
        if (choice == ZH) {
            return Locale.SIMPLIFIED_CHINESE;
        }
        if (choice == EN) {
            return Locale.ENGLISH;
        }
        return isSimplifiedChinese(systemLocale()) ? Locale.SIMPLIFIED_CHINESE : Locale.ENGLISH;
    }

    static boolean isEnglish(Context context) {
        return "en".equals(resolve(context).getLanguage());
    }

    private static Locale systemLocale() {
        Configuration config = Resources.getSystem().getConfiguration();
        if (config.getLocales().isEmpty()) {
            return Locale.getDefault();
        }
        return config.getLocales().get(0);
    }

    private static boolean isSimplifiedChinese(Locale locale) {
        if (!"zh".equals(locale.getLanguage())) {
            return false;
        }
        String script = locale.getScript();
        if (!script.isEmpty()) {
            return "Hans".equals(script);
        }
        String country = locale.getCountry();
        return !"TW".equals(country) && !"HK".equals(country) && !"MO".equals(country);
    }

    /** Wraps an activity's base context so its resources use the chosen locale. */
    static Context wrap(Context base) {
        Locale locale = resolve(base);
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);
        return base.createConfigurationContext(config);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
