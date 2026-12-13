package com.airtime.widget;

import android.appwidget.AppWidgetManager;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private WidgetEditor editor;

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
            pinWidget(style.providerKind);
        });
    }

    private void pinWidget(WidgetKind kind) {
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        if (manager.isRequestPinAppWidgetSupported()) {
            manager.requestPinAppWidget(
                    new android.content.ComponentName(this, kind.provider), null, null);
        } else {
            Toast.makeText(this, R.string.pin_unsupported, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onDestroy() {
        editor.release();
        super.onDestroy();
    }
}
