package com.airtime.widget;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

/**
 * A full page of choices, used in place of a dropdown: the title in the header
 * and one row per option with a check at the end of the chosen one.
 */
public class OptionActivity extends AppCompatActivity {

    static final String EXTRA_TITLE = "com.airtime.widget.extra.TITLE";
    static final String EXTRA_LABELS = "com.airtime.widget.extra.LABELS";
    static final String EXTRA_SELECTED = "com.airtime.widget.extra.SELECTED";
    /** Optional {@link Font} index per row, to show a sample in that face. */
    static final String EXTRA_FONT_IDS = "com.airtime.widget.extra.FONT_IDS";

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(AppLanguage.wrap(newBase));
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResult(Activity.RESULT_CANCELED);
        setContentView(R.layout.activity_option);
        Edge.setup(this);
        Edge.pad(findViewById(R.id.option_header), true, false, false);
        Edge.pad(findViewById(R.id.option_list), false, true, false);

        String title = getIntent().getStringExtra(EXTRA_TITLE);
        String[] labels = getIntent().getStringArrayExtra(EXTRA_LABELS);
        int selected = getIntent().getIntExtra(EXTRA_SELECTED, 0);
        int[] fontIds = getIntent().getIntArrayExtra(EXTRA_FONT_IDS);

        TextView titleView = findViewById(R.id.option_title);
        titleView.setText(title == null ? "" : title);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        LinearLayout list = findViewById(R.id.option_list);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; labels != null && i < labels.length; i++) {
            View row = inflater.inflate(R.layout.item_option, list, false);
            TextView label = row.findViewById(R.id.option_label);
            label.setText(labels[i]);
            if (fontIds != null && i < fontIds.length) {
                TextView sample = row.findViewById(R.id.option_sample);
                sample.setText(R.string.font_sample);
                sample.setTypeface(Font.of(fontIds[i]).typeface(this));
                sample.setVisibility(View.VISIBLE);
            }
            OptionCheckView check = row.findViewById(R.id.option_check);
            check.setChecked(i == selected);
            row.findViewById(R.id.option_divider)
                    .setVisibility(i == labels.length - 1 ? View.GONE : View.VISIBLE);

            final int index = i;
            row.setOnClickListener(v -> {
                Intent result = new Intent();
                result.putExtra(EXTRA_SELECTED, index);
                setResult(Activity.RESULT_OK, result);
                finish();
            });
            list.addView(row);
        }
    }
}
