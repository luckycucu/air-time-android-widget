package com.airtime.widget;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/**
 * Last-resort trampoline. The widget normally points its click straight at the
 * clock app, because domestic systems such as ColorOS block one app from
 * opening another and surface the requesting app instead. This activity is only
 * used when no clock could be found while the widget was drawn; it looks again
 * in case one was installed since, and says so when there is really none.
 */
public class ClockLaunchActivity extends Activity {

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(AppLanguage.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!openClock()) {
            Toast.makeText(this, R.string.clock_missing, Toast.LENGTH_SHORT).show();
        }
        finish();
        overridePendingTransition(0, 0);
    }

    private boolean openClock() {
        Intent intent = ClockTarget.tapIntent(this);
        if (intent == null) {
            return false;
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }
}
