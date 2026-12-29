package com.airtime.widget;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.RemoteViews;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private WidgetEditor editor;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(AppLanguage.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Edge.setup(this);
        Edge.pad(findViewById(R.id.scroll), true, true, true);

        WidgetConfig config = WidgetConfig.loadStudio(this);
        editor = new WidgetEditor(this, findViewById(R.id.editor), config, -1);
        editor.bind();

        findViewById(R.id.btn_pin).setOnClickListener(v -> {
            Style style = Style.of(editor.config().style);
            pinWidget(style, editor.config());
        });
    }

    private void pinWidget(Style style, WidgetConfig config) {
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        if (!manager.isRequestPinAppWidgetSupported()) {
            Toast.makeText(this, R.string.pin_unsupported, Toast.LENGTH_LONG).show();
            return;
        }
        WidgetKind kind = style.providerKind;
        Bundle extras = new Bundle();
        // The launcher otherwise shows the static previewLayout: the default
        // system face in white. A RemoteViews built from the live config lets
        // the pin sheet show the same face, font and colours as the header.
        extras.putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW,
                pinPreview(config, kind));
        manager.requestPinAppWidget(new ComponentName(this, kind.provider), extras, null);
    }

    private RemoteViews pinPreview(WidgetConfig config, WidgetKind kind) {
        float density = getResources().getDisplayMetrics().density;
        int width = Math.round(kind.fallbackWidth * density);
        int height = Math.round(kind.fallbackHeight * density);
        WidgetConfig preview = config.copy();
        // The widget itself floats on the wallpaper, but the studio header shows
        // it on the navy card; paint the same card here so the pin sheet matches
        // the header instead of the launcher's plain white preview cell.
        if (Color.alpha(preview.resolveBackground()) == 0) {
            preview.bgColor = getColor(R.color.hero_bg);
        }
        return WidgetRenderer.build(this, preview, kind, width, height, false);
    }

    @Override
    protected void onDestroy() {
        editor.release();
        super.onDestroy();
    }
}
