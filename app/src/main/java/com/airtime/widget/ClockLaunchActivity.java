package com.airtime.widget;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.provider.AlarmClock;

/**
 * Invisible trampoline: a tap on the widget lands here, and this opens the
 * system clock app (alarm list first, plain clock app as a fallback).
 */
public class ClockLaunchActivity extends Activity {

    private static final String[] CLOCK_PACKAGES = {
            "com.google.android.deskclock",
            "com.android.deskclock",
            "com.samsung.android.app.clockpackage",
            "com.sec.android.app.clockpackage",
            "com.miui.clock"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        launchAlarms();
        finish();
        overridePendingTransition(0, 0);
    }

    private void launchAlarms() {
        Intent alarms = new Intent(AlarmClock.ACTION_SHOW_ALARMS);
        alarms.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (tryStart(alarms)) {
            return;
        }
        for (String pkg : CLOCK_PACKAGES) {
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if (tryStart(launch)) {
                    return;
                }
            }
        }
    }

    private boolean tryStart(Intent intent) {
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }
}
