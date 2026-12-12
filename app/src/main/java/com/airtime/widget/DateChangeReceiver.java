package com.airtime.widget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Refreshes the date and weekday text when the system day or time zone changes. */
public class DateChangeReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        WidgetRenderer.updateAll(context);
    }
}
