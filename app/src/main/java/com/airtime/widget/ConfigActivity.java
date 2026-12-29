package com.airtime.widget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

/** Configuration screen shown when a widget is added or edited. */
public class ConfigActivity extends AppCompatActivity {

    private int widgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private WidgetEditor editor;
    private WidgetKind kind = WidgetKind.WIDE;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(AppLanguage.wrap(newBase));
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResult(RESULT_CANCELED);

        widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID);
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        setContentView(R.layout.activity_config);
        Edge.setup(this);
        Edge.pad(findViewById(R.id.header), true, false, false);
        Edge.pad(findViewById(R.id.bottom_bar), false, true, true);

        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        kind = WidgetKind.WIDE;
        AppWidgetProviderInfo info = manager.getAppWidgetInfo(widgetId);
        if (info != null) {
            kind = WidgetKind.fromProvider(info.provider.getClassName());
        }

        WidgetConfig config = savedInstanceState != null && savedInstanceState.containsKey("style")
                ? WidgetConfig.readState(savedInstanceState)
                : WidgetConfig.load(this, widgetId);
        editor = new WidgetEditor(this, findViewById(R.id.editor), config, widgetId);
        editor.bind();

        findViewById(R.id.btn_close).setOnClickListener(v -> finish());
        findViewById(R.id.btn_cancel).setOnClickListener(v -> finish());
        findViewById(R.id.btn_save).setOnClickListener(v -> save());
    }

    private void save() {
        editor.config().save(this, widgetId);
        WidgetRenderer.update(this, widgetId, kind);

        Intent result = new Intent();
        result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        setResult(RESULT_OK, result);
        finish();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (editor != null) {
            editor.config().writeState(outState);
        }
    }

    @Override
    protected void onDestroy() {
        if (editor != null) {
            editor.release();
        }
        super.onDestroy();
    }
}
