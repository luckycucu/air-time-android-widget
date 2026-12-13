package com.airtime.widget;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.provider.AlarmClock;

import java.util.List;

/**
 * Finds what a tap on the widget should open. The alarm page is preferred; a
 * vendor clock that keeps it private still gets opened on its own screen.
 *
 * <p>Domestic systems replace the AOSP clock and do not all honour
 * {@link AlarmClock#ACTION_SHOW_ALARMS}: some answer it from an activity that
 * cannot be started by other apps, others ignore it and only react to
 * {@link AlarmClock#ACTION_SET_ALARM}. Every candidate is therefore checked
 * before use, and a package that answers nothing falls back to its launcher
 * entry.
 */
final class ClockTarget {

    /** Clocks that may hide the alarm page: only the app itself can be opened. */
    private static final String[] CLOCK_PACKAGES = {
            "com.coloros.alarmclock",           // ColorOS, OPPO and realme
            "com.oplus.alarmclock",             // ColorOS on newer OPPO and OnePlus
            "com.oneplus.deskclock",            // OxygenOS
            "com.vivo.deskclock",               // OriginOS
            "com.bbk.deskclock",                // Funtouch OS
            "com.huawei.deskclock",             // EMUI and HarmonyOS
            "com.hihonor.deskclock",            // MagicOS
            "com.meizu.flyme.alarmclock",       // Flyme
            "com.miui.clock",                   // MIUI and HyperOS
            "com.android.deskclock",            // AOSP, and several vendor builds
            "com.google.android.deskclock",
            "com.samsung.android.app.clockpackage",
            "com.sec.android.app.clockpackage",
    };

    private ClockTarget() {
    }

    /**
     * The intent a tap should start, or null when this device exposes no clock
     * at all. It is explicit so the widget does not depend on a second lookup
     * when the home screen sends the click.
     */
    static Intent tapIntent(Context context) {
        Intent alarms = alarmPage(context);
        return alarms != null ? alarms : clockApp(context);
    }

    /** The alarm list of the clock app, or null when no app exposes one. */
    static Intent alarmPage(Context context) {
        ActivityInfo activity = bestHandler(context,
                new Intent(AlarmClock.ACTION_SHOW_ALARMS));
        if (activity == null) {
            return null;
        }
        return new Intent(AlarmClock.ACTION_SHOW_ALARMS)
                .setComponent(new ComponentName(activity.packageName, activity.name));
    }

    /** The clock app's own screen, for clocks whose alarm page stays private. */
    static Intent clockApp(Context context) {
        PackageManager pm = context.getPackageManager();
        // Any app that answers "set an alarm" is a clock, so its launcher entry
        // leads to the right place even when the alarm page is not exported.
        // Only the package is used here and the handler itself is never
        // started, so a permission guard on it does not matter.
        Intent probe = new Intent(AlarmClock.ACTION_SET_ALARM);
        Intent launch = launchIntentOf(context, pm, resolveActivity(pm, probe));
        if (launch == null) {
            List<ResolveInfo> handlers =
                    pm.queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY);
            for (ResolveInfo info : handlers) {
                launch = launchIntentOf(context, pm, info);
                if (launch != null) {
                    break;
                }
            }
        }
        if (launch != null) {
            return launch;
        }
        for (String pkg : CLOCK_PACKAGES) {
            launch = pm.getLaunchIntentForPackage(pkg);
            if (launch != null) {
                return launch;
            }
        }
        return null;
    }

    private static Intent launchIntentOf(Context context, PackageManager pm, ResolveInfo info) {
        if (info == null || info.activityInfo == null || info.activityInfo.packageName == null
                || context.getPackageName().equals(info.activityInfo.packageName)) {
            return null;
        }
        return pm.getLaunchIntentForPackage(info.activityInfo.packageName);
    }

    /**
     * The activity the system would pick for the alarm page, if it can be
     * started from here. A handler that is visible but not exported, or that is
     * gated behind a signature permission, would fail at click time, so it is
     * skipped.
     */
    private static ActivityInfo bestHandler(Context context, Intent probe) {
        PackageManager pm = context.getPackageManager();
        ResolveInfo preferred = resolveActivity(pm, probe);
        if (preferred != null && startable(context, preferred.activityInfo)) {
            return preferred.activityInfo;
        }
        List<ResolveInfo> handlers =
                pm.queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY);
        for (ResolveInfo info : handlers) {
            if (startable(context, info.activityInfo)) {
                return info.activityInfo;
            }
        }
        return null;
    }

    private static boolean startable(Context context, ActivityInfo activity) {
        if (activity == null
                || !activity.exported
                || context.getPackageName().equals(activity.packageName)) {
            return false;
        }
        // A guarded handler only fails when the guard is not one we already pass.
        return activity.permission == null
                || context.checkSelfPermission(activity.permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressWarnings("deprecation")
    private static ResolveInfo resolveActivity(PackageManager pm, Intent intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return pm.resolveActivity(intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY));
        }
        return pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
    }
}
