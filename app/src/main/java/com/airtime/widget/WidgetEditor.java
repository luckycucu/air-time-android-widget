package com.airtime.widget;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Binds the shared studio / widget configuration screen: a swipeable gallery of
 * the three faces, the display switches, the background colour and the text tone.
 */
public final class WidgetEditor {

    public interface OnChange {
        void onChange();
    }

    private static final int[] PRESET_COLORS = {
            Color.TRANSPARENT,
            0xFFFFFFFF,
            0xFF0B1220,
            0xFF1668FF,
            0xFF10233D,
            0xFFE7EDF6
    };

    private static final int[] DUO_PRESETS = {
            0xFFFFFFFF,
            0xFF0A1526,
            0xFF1668FF,
            0xFF8FD8FF,
            0xFFFFB020,
            0xFFFF6B6B
    };

    /** The duo colour rows share the card width with their title above them. */
    private static final float DUO_DOT_DP = 34f;

    private final Activity activity;
    private final View root;
    private final WidgetConfig config;
    private final boolean studio;
    private OnChange onChange;

    private FrameLayout previewShell;
    private ViewPager2 stylePager;
    private LinearLayout styleDots;
    private LinearLayout styleTabs;
    private LinearLayout bgRow;
    private TextView styleName;
    private TextView bgSummary;
    private Spinner spinnerLanguage;
    private Spinner spinnerFont;
    private Spinner spinnerDatePosition;
    private Spinner spinnerDateFormat;
    private TextView autoChip;
    private TextView customChip;
    private LinearLayout duoColors;
    private ColorRow hourRow;
    private ColorRow minuteRow;
    private MaterialSwitch swH24;
    private MaterialSwitch swSeconds;
    private MaterialSwitch swDuo;
    private MaterialSwitch swDate;
    private MaterialSwitch swWeekday;
    private EditText inputLabel;
    private TextView fontHint;
    private TextView toneAuto;
    private TextView toneLight;
    private TextView toneDark;
    private MaterialButton pinButton;
    private TextView pinHint;

    private StylePagerAdapter adapter;
    private final List<View> dots = new ArrayList<>();
    private final List<TextView> tabs = new ArrayList<>();
    private final List<ColorSwatch> swatches = new ArrayList<>();

    private boolean binding;
    private int lastPagerWidth;
    private int lastPagerHeight;

    /** A drawn face is a picture, so the preview has to redraw on the minute. */
    private final Handler minuteTicker = new Handler(Looper.getMainLooper());
    private final Runnable minuteRebind = new Runnable() {
        @Override
        public void run() {
            rebindPages();
            minuteTicker.postDelayed(this, millisToNextMinute());
        }
    };

    private static final class ColorSwatch {
        final ColorDotView view;
        final int color;

        ColorSwatch(ColorDotView view, int color) {
            this.view = view;
            this.color = color;
        }
    }

    public WidgetEditor(Activity activity, View root, WidgetConfig config, int widgetId) {
        this.activity = activity;
        this.root = root;
        this.config = config;
        this.studio = widgetId < 0;
    }

    public WidgetConfig config() {
        return config;
    }

    public void setOnChange(OnChange listener) {
        this.onChange = listener;
    }

    public void bind() {
        previewShell = root.findViewById(R.id.preview_shell);
        stylePager = root.findViewById(R.id.style_pager);
        styleDots = root.findViewById(R.id.style_dots);
        styleTabs = root.findViewById(R.id.style_tabs);
        bgRow = root.findViewById(R.id.bg_row);
        styleName = root.findViewById(R.id.style_name);
        bgSummary = root.findViewById(R.id.bg_summary);
        spinnerLanguage = root.findViewById(R.id.spinner_language);
        spinnerFont = root.findViewById(R.id.spinner_font);
        spinnerDatePosition = root.findViewById(R.id.spinner_date_position);
        spinnerDateFormat = root.findViewById(R.id.spinner_date_format);
        swH24 = root.findViewById(R.id.sw_h24);
        swSeconds = root.findViewById(R.id.sw_seconds);
        swDuo = root.findViewById(R.id.sw_duo);
        swDate = root.findViewById(R.id.sw_date);
        swWeekday = root.findViewById(R.id.sw_weekday);
        inputLabel = root.findViewById(R.id.input_label);
        fontHint = root.findViewById(R.id.font_hint);
        toneAuto = root.findViewById(R.id.tone_auto);
        toneLight = root.findViewById(R.id.tone_light);
        toneDark = root.findViewById(R.id.tone_dark);
        duoColors = root.findViewById(R.id.duo_colors);
        pinButton = root.findViewById(R.id.btn_pin);
        pinHint = root.findViewById(R.id.pin_hint);

        int studioVisibility = studio ? View.VISIBLE : View.GONE;
        pinButton.setVisibility(studioVisibility);
        pinHint.setVisibility(studioVisibility);

        buildStyleTabs();
        buildDots();
        buildSpinners();
        buildBackgroundRow();
        buildDuoColorRows();
        wire();

        binding = true;
        swH24.setChecked(config.h24);
        swSeconds.setChecked(config.seconds);
        swDuo.setChecked(config.duo);
        swDate.setChecked(config.showDate);
        swWeekday.setChecked(config.showWeekday);
        inputLabel.setText(config.label);
        inputLabel.setSelection(inputLabel.getText() == null ? 0 : inputLabel.getText().length());
        binding = false;

        updateHero();

        adapter = new StylePagerAdapter();
        stylePager.setAdapter(adapter);
        stylePager.setOffscreenPageLimit(2);
        stylePager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                if (!binding) {
                    selectStyle(position);
                }
            }
        });
        int current = Math.max(0, Math.min(config.style, Style.values().length - 1));
        stylePager.setCurrentItem(current, false);

        stylePager.post(this::rebindPages);
        stylePager.addOnLayoutChangeListener((v, left, top, right, bottom,
                                              oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = v.getWidth();
            int height = v.getHeight();
            if (width > 0 && height > 0
                    && (width != lastPagerWidth || height != lastPagerHeight)) {
                lastPagerWidth = width;
                lastPagerHeight = height;
                rebindPages();
            }
        });
        minuteTicker.postDelayed(minuteRebind, millisToNextMinute());
    }

    /** Stops the preview redraw; the host activity calls this when it goes away. */
    public void release() {
        minuteTicker.removeCallbacks(minuteRebind);
    }

    private static long millisToNextMinute() {
        return 60_500L - System.currentTimeMillis() % 60_000L;
    }

    private void wire() {
        swH24.setOnCheckedChangeListener((button, checked) -> {
            if (binding) {
                return;
            }
            config.h24 = checked;
            changed();
        });
        swSeconds.setOnCheckedChangeListener((button, checked) -> {
            if (binding) {
                return;
            }
            config.seconds = checked;
            changed();
        });
        swDuo.setOnCheckedChangeListener((button, checked) -> {
            if (binding) {
                return;
            }
            config.duo = checked;
            changed();
        });
        swDate.setOnCheckedChangeListener((button, checked) -> {
            if (binding) {
                return;
            }
            config.showDate = checked;
            changed();
        });
        swWeekday.setOnCheckedChangeListener((button, checked) -> {
            if (binding) {
                return;
            }
            config.showWeekday = checked;
            changed();
        });

        inputLabel.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (binding) {
                    return;
                }
                config.label = s.toString();
                changed();
            }
        });

        toneAuto.setOnClickListener(v -> setTone(WidgetConfig.TONE_AUTO));
        toneLight.setOnClickListener(v -> setTone(WidgetConfig.TONE_LIGHT));
        toneDark.setOnClickListener(v -> setTone(WidgetConfig.TONE_DARK));
    }

    private void selectStyle(int position) {
        if (position < 0 || position >= Style.values().length) {
            return;
        }
        if (config.style != position) {
            config.style = position;
            if (studio) {
                config.saveStudio(activity);
            }
            if (onChange != null) {
                onChange.onChange();
            }
        }
        updateHero();
    }

    private void setTone(int tone) {
        if (config.tone == tone) {
            return;
        }
        config.tone = tone;
        changed();
    }

    private void changed() {
        if (studio) {
            config.saveStudio(activity);
        }
        updateHero();
        rebindPages();
        if (onChange != null) {
            onChange.onChange();
        }
    }

    private void updateHero() {
        Style style = Style.of(config.style);
        styleName.setText(activity.getString(R.string.hero_style_size,
                activity.getString(style.label), style.providerKind.cells));

        for (int i = 0; i < dots.size(); i++) {
            View dot = dots.get(i);
            ViewGroup.LayoutParams params = dot.getLayoutParams();
            boolean active = i == config.style;
            params.width = dp(active ? 20f : 6f);
            params.height = dp(6f);
            dot.setLayoutParams(params);
            dot.setBackground(dotBackground(active));
        }
        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).setSelected(i == config.style);
        }
        updateToneSelection();
        updateBackgroundSelection();
        updateBackgroundSummary();
        fontHint.setVisibility(Font.of(config.font).isSystem() ? View.GONE : View.VISIBLE);
        duoColors.setVisibility(config.duo ? View.VISIBLE : View.GONE);
        hourRow.refresh();
        minuteRow.refresh();
    }

    private void updateToneSelection() {
        toneAuto.setSelected(config.tone == WidgetConfig.TONE_AUTO);
        toneLight.setSelected(config.tone == WidgetConfig.TONE_LIGHT);
        toneDark.setSelected(config.tone == WidgetConfig.TONE_DARK);
    }

    private void updateBackgroundSelection() {
        autoChip.setSelected(config.bgColor == WidgetConfig.COLOR_AUTO);
        for (ColorSwatch swatch : swatches) {
            swatch.view.setDotSelected(config.bgColor == swatch.color);
        }
        customChip.setSelected(isCustomColor());
    }

    private void updateBackgroundSummary() {
        int background = config.resolveBackground();
        if (config.bgColor == WidgetConfig.COLOR_AUTO) {
            bgSummary.setText(R.string.bg_summary_auto);
        } else if (Color.alpha(background) == 0) {
            bgSummary.setText(R.string.bg_summary_transparent);
        } else {
            String hex = String.format(Locale.US, "#%06X", background & 0xFFFFFF);
            bgSummary.setText(isCustomColor()
                    ? activity.getString(R.string.bg_custom) + " · " + hex
                    : hex);
        }
    }

    private boolean isCustomColor() {
        if (config.bgColor == WidgetConfig.COLOR_AUTO) {
            return false;
        }
        for (int preset : PRESET_COLORS) {
            if (preset == config.bgColor) {
                return false;
            }
        }
        return true;
    }

    private void buildStyleTabs() {
        styleTabs.removeAllViews();
        tabs.clear();
        Style[] styles = Style.values();
        for (int i = 0; i < styles.length; i++) {
            final int index = i;
            TextView tab = makeChip(activity.getString(styles[i].label));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMarginEnd(dp(6f));
            styleTabs.addView(tab, params);
            tab.setOnClickListener(v -> stylePager.setCurrentItem(index, true));
            tabs.add(tab);
        }
    }

    private void buildDots() {
        styleDots.removeAllViews();
        dots.clear();
        for (int i = 0; i < Style.values().length; i++) {
            View dot = new View(activity);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(6f), dp(6f));
            params.setMarginStart(dp(3f));
            params.setMarginEnd(dp(3f));
            dot.setLayoutParams(params);
            dot.setBackground(dotBackground(false));
            styleDots.addView(dot);
            dots.add(dot);
        }
    }

    private void buildSpinners() {
        Font[] fonts = Font.values();
        String[] fontLabels = new String[fonts.length];
        for (int i = 0; i < fonts.length; i++) {
            fontLabels[i] = activity.getString(fonts[i].label);
        }
        setupSpinner(spinnerLanguage, new String[]{
                        activity.getString(R.string.lang_zh), activity.getString(R.string.lang_en)},
                config.language, value -> {
                    if (config.language != value) {
                        config.language = value;
                        changed();
                    }
                });
        setupSpinner(spinnerFont, fontLabels, config.font, value -> {
            if (config.font != value) {
                config.font = value;
                changed();
            }
        });
        setupSpinner(spinnerDatePosition, new String[]{
                        activity.getString(R.string.date_pos_top),
                        activity.getString(R.string.date_pos_bottom)},
                config.datePosition, value -> {
                    if (config.datePosition != value) {
                        config.datePosition = value;
                        changed();
                    }
                });
        setupSpinner(spinnerDateFormat, new String[]{
                        activity.getString(R.string.fmt_ymd), activity.getString(R.string.fmt_md),
                        activity.getString(R.string.fmt_dmy), activity.getString(R.string.fmt_dm)},
                config.dateFormat, value -> {
                    if (config.dateFormat != value) {
                        config.dateFormat = value;
                        changed();
                    }
                });
    }

    private void setupSpinner(Spinner spinner, String[] labels, int selected,
                              IntConsumer onSelect) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(activity, R.layout.spinner_item, labels);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(selected, false);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!binding) {
                    onSelect.accept(position);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void buildBackgroundRow() {
        bgRow.removeAllViews();
        swatches.clear();

        autoChip = makeChip(activity.getString(R.string.bg_auto));
        LinearLayout.LayoutParams autoParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        autoParams.setMarginEnd(dp(6f));
        bgRow.addView(autoChip, autoParams);
        autoChip.setOnClickListener(v -> setBackground(WidgetConfig.COLOR_AUTO));

        for (int color : PRESET_COLORS) {
            ColorDotView dot = new ColorDotView(activity);
            dot.setDotColor(color);
            dot.setContentDescription(colorDescription(color));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(38f), dp(38f));
            params.setMarginEnd(dp(1f));
            dot.setLayoutParams(params);
            dot.setOnClickListener(v -> setBackground(color));
            bgRow.addView(dot);
            swatches.add(new ColorSwatch(dot, color));
        }

        customChip = makeChip(activity.getString(R.string.bg_custom));
        LinearLayout.LayoutParams customParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        customParams.setMarginStart(dp(4f));
        bgRow.addView(customChip, customParams);
        customChip.setOnClickListener(v -> openColorPicker());
    }

    private String colorDescription(int color) {
        if (Color.alpha(color) == 0) {
            return activity.getString(R.string.bg_transparent);
        }
        return String.format(Locale.US, "#%06X", color & 0xFFFFFF);
    }

    private void setBackground(int color) {
        if (config.bgColor == color) {
            return;
        }
        config.bgColor = color;
        changed();
    }

    private void buildDuoColorRows() {
        hourRow = new ColorRow(root.findViewById(R.id.duo_hour_row),
                R.string.duo_hour_dialog_title, DUO_DOT_DP, () -> config.hourColor, color -> {
                    if (config.hourColor != color) {
                        config.hourColor = color;
                        changed();
                    }
                });
        minuteRow = new ColorRow(root.findViewById(R.id.duo_minute_row),
                R.string.duo_minute_dialog_title, DUO_DOT_DP, () -> config.minuteColor, color -> {
                    if (config.minuteColor != color) {
                        config.minuteColor = color;
                        changed();
                    }
                });
    }

    /** A row of auto, preset and custom colours bound to one config field. */
    private final class ColorRow {
        private final List<ColorSwatch> dots = new ArrayList<>();
        private final TextView autoChip;
        private final TextView customChip;
        private final int dialogTitle;
        private final IntSupplier current;
        private final IntConsumer apply;

        ColorRow(LinearLayout row, int dialogTitle, float dotDp, IntSupplier current,
                 IntConsumer apply) {
            this.dialogTitle = dialogTitle;
            this.current = current;
            this.apply = apply;
            row.removeAllViews();

            autoChip = makeChip(activity.getString(R.string.bg_auto));
            LinearLayout.LayoutParams autoParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            autoParams.setMarginEnd(dp(6f));
            row.addView(autoChip, autoParams);
            autoChip.setOnClickListener(v -> apply.accept(WidgetConfig.COLOR_AUTO));

            for (int color : DUO_PRESETS) {
                ColorDotView dot = new ColorDotView(activity);
                dot.setDotColor(color);
                dot.setContentDescription(colorDescription(color));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(dotDp),
                        dp(dotDp));
                params.setMarginEnd(dp(1f));
                dot.setLayoutParams(params);
                dot.setOnClickListener(v -> apply.accept(color));
                row.addView(dot);
                dots.add(new ColorSwatch(dot, color));
            }

            customChip = makeChip(activity.getString(R.string.bg_custom));
            LinearLayout.LayoutParams customParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            customParams.setMarginStart(dp(4f));
            row.addView(customChip, customParams);
            customChip.setOnClickListener(
                    v -> openColorDialog(dialogTitle, current.getAsInt(), apply));
        }

        void refresh() {
            int value = current.getAsInt();
            autoChip.setSelected(value == WidgetConfig.COLOR_AUTO);
            for (ColorSwatch dot : dots) {
                dot.view.setDotSelected(value == dot.color);
            }
            customChip.setSelected(value != WidgetConfig.COLOR_AUTO && !isDuoPreset(value));
        }

        private boolean isDuoPreset(int color) {
            for (int preset : DUO_PRESETS) {
                if (preset == color) {
                    return true;
                }
            }
            return false;
        }
    }

    private TextView makeChip(String text) {
        TextView chip = new TextView(activity);
        chip.setText(text);
        chip.setTextSize(13f);
        chip.setTypeface(ResourcesCompat.getFont(activity, R.font.outfit_medium));
        chip.setTextColor(activity.getColorStateList(R.color.tab_text));
        chip.setBackgroundResource(R.drawable.bg_tab);
        chip.setGravity(Gravity.CENTER);
        chip.setIncludeFontPadding(false);
        chip.setPadding(dp(12f), dp(9f), dp(12f), dp(9f));
        chip.setClickable(true);
        chip.setFocusable(true);
        return chip;
    }

    private GradientDrawable dotBackground(boolean active) {
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(dp(3f));
        int color = activity.getColor(active ? R.color.accent_on_dark : R.color.hero_muted);
        if (!active) {
            color = Color.argb(110, Color.red(color), Color.green(color), Color.blue(color));
        }
        background.setColor(color);
        return background;
    }

    private void openColorPicker() {
        int initial = config.bgColor;
        if (initial == WidgetConfig.COLOR_AUTO || Color.alpha(initial) == 0) {
            Style style = Style.of(config.style);
            initial = Color.alpha(style.background) == 0
                    ? activity.getColor(R.color.accent) : style.background;
        }
        openColorDialog(R.string.bg_dialog_title, initial, color -> {
            config.bgColor = color;
            changed();
        });
    }

    private void openColorDialog(int titleRes, int initial, IntConsumer onApply) {
        if (initial == WidgetConfig.COLOR_AUTO) {
            initial = activity.getColor(R.color.accent);
        }
        float[] hsv = new float[3];
        Color.colorToHSV(initial, hsv);
        final int[] picked = {Color.HSVToColor(hsv)};

        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24f), dp(6f), dp(24f), 0);

        LinearLayout previewRow = new LinearLayout(activity);
        previewRow.setGravity(Gravity.CENTER_VERTICAL);
        previewRow.setOrientation(LinearLayout.HORIZONTAL);

        View preview = new View(activity);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(picked[0]);
        preview.setBackground(circle);
        previewRow.addView(preview, new LinearLayout.LayoutParams(dp(56f), dp(56f)));

        final TextView hex = new TextView(activity);
        hex.setTextSize(16f);
        hex.setTypeface(ResourcesCompat.getFont(activity, R.font.outfit_medium));
        hex.setTextColor(activity.getColor(R.color.ink));
        LinearLayout.LayoutParams hexParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        hexParams.setMarginStart(dp(16f));
        previewRow.addView(hex, hexParams);
        content.addView(previewRow);

        final SeekBar hue = addSlider(content, R.string.bg_hue, 360, Math.round(hsv[0]));
        final SeekBar saturation = addSlider(content, R.string.bg_saturation, 100,
                Math.round(hsv[1] * 100f));
        final SeekBar brightness = addSlider(content, R.string.bg_brightness, 100,
                Math.round(hsv[2] * 100f));

        final Runnable refresh = () -> {
            float[] live = {hue.getProgress(), saturation.getProgress() / 100f,
                    brightness.getProgress() / 100f};
            picked[0] = Color.HSVToColor(live);
            circle.setColor(picked[0]);
            hex.setText(String.format(Locale.US, "#%06X", picked[0] & 0xFFFFFF));
        };
        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                refresh.run();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        };
        hue.setOnSeekBarChangeListener(listener);
        saturation.setOnSeekBarChangeListener(listener);
        brightness.setOnSeekBarChangeListener(listener);
        refresh.run();

        new MaterialAlertDialogBuilder(activity)
                .setTitle(titleRes)
                .setView(content)
                .setNegativeButton(R.string.action_cancel, null)
                .setNeutralButton(R.string.bg_reset,
                        (dialog, which) -> onApply.accept(WidgetConfig.COLOR_AUTO))
                .setPositiveButton(R.string.action_apply,
                        (dialog, which) -> onApply.accept(picked[0]))
                .show();
    }

    private SeekBar addSlider(LinearLayout parent, int labelRes, int max, int progress) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(16f), 0, 0);

        TextView label = new TextView(activity);
        label.setText(labelRes);
        label.setTextSize(13f);
        label.setTextColor(activity.getColor(R.color.muted));
        row.addView(label, new LinearLayout.LayoutParams(dp(62f),
                LinearLayout.LayoutParams.WRAP_CONTENT));

        SeekBar bar = new SeekBar(activity);
        bar.setMax(max);
        bar.setProgress(progress);
        bar.setProgressTintList(ColorStateList.valueOf(activity.getColor(R.color.accent)));
        bar.setThumbTintList(ColorStateList.valueOf(activity.getColor(R.color.accent)));
        row.addView(bar, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        parent.addView(row);
        return bar;
    }

    private void rebindPages() {
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private int dp(float value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private static final class StylePageHolder extends RecyclerView.ViewHolder {
        final FrameLayout host;

        StylePageHolder(@NonNull FrameLayout page, @NonNull FrameLayout host) {
            super(page);
            this.host = host;
        }
    }

    private final class StylePagerAdapter extends RecyclerView.Adapter<StylePageHolder> {

        @NonNull
        @Override
        public StylePageHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            FrameLayout page = new FrameLayout(activity);
            page.setLayoutParams(new ViewPager2.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            page.setPadding(0, 0, 0, dp(68f));

            FrameLayout host = new FrameLayout(activity);
            host.setLayoutParams(new FrameLayout.LayoutParams(dp(160f), dp(160f), Gravity.CENTER));
            page.addView(host);
            return new StylePageHolder(page, host);
        }

        @Override
        public void onBindViewHolder(@NonNull StylePageHolder holder, int position) {
            Style style = Style.values()[position];
            int pagerWidth = stylePager.getWidth();
            int pagerHeight = stylePager.getHeight();
            if (pagerWidth <= 0) {
                pagerWidth = previewShell != null && previewShell.getWidth() > 0
                        ? previewShell.getWidth() : dp(340f);
            }
            if (pagerHeight <= 0) {
                pagerHeight = dp(360f);
            }

            int availableWidth = Math.max(dp(130f), pagerWidth - dp(48f));
            int availableHeight = Math.max(dp(120f), pagerHeight - dp(82f));
            WidgetKind previewKind = style.providerKind;
            float ratio = previewKind.fallbackWidth / (float) previewKind.fallbackHeight;
            int width = availableWidth;
            int height = Math.round(width / ratio);
            if (height > availableHeight) {
                height = availableHeight;
                width = Math.round(height * ratio);
            }
            width = Math.max(dp(100f), width);
            height = Math.max(dp(100f), height);

            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                    width, height, Gravity.CENTER);
            holder.host.setLayoutParams(params);

            WidgetConfig previewConfig = config.copy();
            previewConfig.style = style.ordinal();
            RemoteViews views = WidgetRenderer.build(activity, previewConfig, previewKind,
                    width, height);
            View preview = views.apply(activity.getApplicationContext(), holder.host);
            holder.host.removeAllViews();
            holder.host.addView(preview, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
        }

        @Override
        public void onViewRecycled(@NonNull StylePageHolder holder) {
            holder.host.removeAllViews();
            super.onViewRecycled(holder);
        }

        @Override
        public int getItemCount() {
            return Style.values().length;
        }
    }
}
