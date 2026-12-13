package com.airtime.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Keeps the drawn faces on the minute.
 *
 * <p>A system face is a TextClock and ticks for free, so the alarm is only kept
 * while at least one widget shows a face the app draws itself: those digits are
 * bitmaps, and nothing in the host redraws them. This is the price of the fonts
 * the platform refuses to inflate, see {@link BitmapClock}.
 */
final class MinuteAlarm {

    private static final int REQUEST_TICK = 7100;
    private static final long MINUTE_MS = 60_000L;

    private MinuteAlarm() {
    }

    /** Schedules the next minute when a widget needs it, drops it otherwise. */
    static void sync(Context context) {
        if (needsTick(context)) {
            schedule(context);
        } else {
            cancel(context);
        }
    }

    /** Whether any widget on the home screen draws its digits. */
    static boolean needsTick(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        for (WidgetKind kind : WidgetKind.values()) {
            ComponentName provider = new ComponentName(context, kind.provider);
            for (int id : manager.getAppWidgetIds(provider)) {
                if (!Font.of(WidgetConfig.load(context, id).font).isSystem()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void schedule(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (alarms == null) {
            return;
        }
        long now = System.currentTimeMillis();
        long next = now - now % MINUTE_MS + MINUTE_MS;
        PendingIntent tick = tickIntent(context);
        if (canBeExact(alarms)) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, tick);
        } else {
            // Without the exact alarm grant the minute can land late; the
            // widget still catches up on every unlock and system update.
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, tick);
        }
    }

    private static boolean canBeExact(AlarmManager alarms) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms();
    }

    private static void cancel(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (alarms != null) {
            alarms.cancel(tickIntent(context));
        }
    }

    private static PendingIntent tickIntent(Context context) {
        Intent intent = new Intent(context, MinuteReceiver.class)
                .setAction(MinuteReceiver.ACTION_TICK);
        return PendingIntent.getBroadcast(context, REQUEST_TICK, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
