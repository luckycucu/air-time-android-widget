package com.airtime.widget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;

/** Shared provider behaviour for the three widget entries. */
public abstract class AirTimeWidgetProvider extends AppWidgetProvider {

    protected abstract WidgetKind kind();

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            // Give every new widget its own snapshot so later studio changes
            // do not silently rewrite widgets already on the home screen.
            if (!WidgetConfig.exists(context, id)) {
                WidgetConfig.loadStudio(context).save(context, id);
            }
            WidgetRenderer.update(context, id, kind());
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager appWidgetManager,
                                          int appWidgetId, Bundle newOptions) {
        WidgetRenderer.update(context, appWidgetId, kind());
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            WidgetConfig.forget(context, id);
        }
        MinuteAlarm.sync(context);
    }

    @Override
    public void onDisabled(Context context) {
        MinuteAlarm.sync(context);
    }
}
