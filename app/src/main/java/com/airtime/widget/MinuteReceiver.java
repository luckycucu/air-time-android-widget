package com.airtime.widget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Redraws the drawn faces on the minute, then arms the next tick. */
public class MinuteReceiver extends BroadcastReceiver {

    static final String ACTION_TICK = "com.airtime.widget.action.TICK";

    @Override
    public void onReceive(Context context, Intent intent) {
        WidgetRenderer.updateTicking(context);
        MinuteAlarm.sync(context);
    }
}
