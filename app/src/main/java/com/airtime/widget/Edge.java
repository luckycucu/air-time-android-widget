package com.airtime.widget;

import android.app.Activity;
import android.content.res.Configuration;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/** Edge to edge helpers for the two screens. */
final class Edge {

    private Edge() {
    }

    static void setup(Activity activity) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(
                activity.getWindow(), activity.getWindow().getDecorView());
        boolean night = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        controller.setAppearanceLightStatusBars(!night);
        controller.setAppearanceLightNavigationBars(!night);
    }

    /** Adds the system bar inset to the view's own padding. */
    static void pad(View view, boolean top, boolean bottom, boolean keyboard) {
        final int left = view.getPaddingLeft();
        final int topPad = view.getPaddingTop();
        final int right = view.getPaddingRight();
        final int bottomPad = view.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int extraTop = top ? bars.top : 0;
            int extraBottom = bottom ? bars.bottom : 0;
            if (keyboard) {
                extraBottom = Math.max(extraBottom,
                        insets.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            }
            v.setPadding(left, topPad + extraTop, right, bottomPad + extraBottom);
            return insets;
        });
    }
}
