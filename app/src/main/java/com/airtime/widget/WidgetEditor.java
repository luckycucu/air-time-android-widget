package com.airtime.widget;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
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
 * the three faces, the display switches and the custom colours.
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
            0xFFFFB020,
            0xFFFF6B6B
    };

    private static final int[] TEXT_COLOR_PRESETS = {
            0xFFFFFFFF,
            0xFF0A1526,
            0xFF1668FF,
            0xFF8FD8FF,
            0xFFFFB020,
            0xFFFF6B6B
    };

    /** The colour rows share the card width with their title above them. */
    private static final float COLOR_DOT_DP = 34f;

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
    private TextView valueLanguage;
    private TextView valueFont;
    private TextView valueInterfaceLanguage;
    private TextView valueDatePosition;
    private TextView valueDateFormat;
    private TextView autoChip;
    private TextView customChip;
    private MaterialSwitch swH24;
    private MaterialSwitch swSeconds;
    private MaterialSwitch swDate;
    private MaterialSwitch swWeekday;
    private MaterialButton pinButton;
    private TextView pinHint;

    private ActivityResultLauncher<Intent> optionLauncher;
    private IntConsumer pendingOption;
    private StylePagerAdapter adapter;
    private final List<View> dots = new ArrayList<>();
    private final List<TextView> tabs = new ArrayList<>();
    private final List<ColorSwatch> swatches = new ArrayList<>();
    private final List<ColorRow> colorRows = new ArrayList<>();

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
        valueLanguage = root.findViewById(R.id.value_language);
        valueFont = root.findViewById(R.id.value_font);
        valueInterfaceLanguage = root.findViewById(R.id.value_interface_language);
        valueDatePosition = root.findViewById(R.id.value_date_position);
        valueDateFormat = root.findViewById(R.id.value_date_format);
        swH24 = root.findViewById(R.id.sw_h24);
        swSeconds = root.findViewById(R.id.sw_seconds);
        swDate = root.findViewById(R.id.sw_date);
        swWeekday = root.findViewById(R.id.sw_weekday);
        pinButton = root.findViewById(R.id.btn_pin);
        pinHint = root.findViewById(R.id.pin_hint);

        int studioVisibility = studio ? View.VISIBLE : View.GONE;
        pinButton.setVisibility(studioVisibility);
        pinHint.setVisibility(studioVisibility);

        registerOptionLauncher();
        buildStyleTabs();
        buildDots();
        buildOptions();
        buildBackgroundRow();
        buildColorRows();
        wire();

        binding = true;
        swH24.setChecked(config.h24);
        swSeconds.setChecked(config.seconds);
        swDate.setChecked(config.showDate);
        swWeekday.setChecked(config.showWeekday);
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
        refreshOptionValues();
        updateBackgroundSelection();
        for (ColorRow row : colorRows) {
            row.refresh();
        }
    }

    private void updateBackgroundSelection() {
        autoChip.setSelected(config.bgColor == WidgetConfig.COLOR_AUTO);
        for (ColorSwatch swatch : swatches) {
            swatch.view.setDotSelected(config.bgColor == swatch.color);
        }
        customChip.setSelected(isCustomColor());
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

    /**
     * The option rows open a full page of choices, so a long list such as the
     * twelve fonts stays readable instead of opening a tall dropdown.
     */
    private void buildOptions() {
        Font[] fonts = Font.values();
        String[] fontLabels = new String[fonts.length];
        for (int i = 0; i < fonts.length; i++) {
            fontLabels[i] = activity.getString(fonts[i].label);
        }
        bindOptionRow(R.id.row_date_language, R.string.opt_date_language, new String[]{
                        activity.getString(R.string.lang_zh), activity.getString(R.string.lang_en)},
                () -> config.language, value -> {
                    if (config.language != value) {
                        config.language = value;
                        changed();
                    }
                });
        int[] fontIds = new int[fonts.length];
        for (int i = 0; i < fonts.length; i++) {
            fontIds[i] = i;
        }
        bindOptionRow(R.id.row_font, R.string.opt_font, fontLabels,
                () -> config.font, value -> {
                    if (config.font != value) {
                        config.font = value;
                        changed();
                    }
                }, fontIds);
        bindOptionRow(R.id.row_interface_language, R.string.opt_interface_language,
                new String[]{
                        activity.getString(R.string.lang_follow_system),
                        activity.getString(R.string.lang_zh_simplified),
                        activity.getString(R.string.lang_en)},
                () -> AppLanguage.getChoice(activity), value -> {
                    if (AppLanguage.getChoice(activity) != value) {
                        AppLanguage.setChoice(activity, value);
                        if (AppLanguage.isEnglish(activity) && config.language != WidgetConfig.LANG_EN) {
                            config.language = WidgetConfig.LANG_EN;
                            changed();
                        }
                        activity.recreate();
                    }
                });
        bindOptionRow(R.id.row_date_position, R.string.opt_date_position, new String[]{
                        activity.getString(R.string.date_pos_top),
                        activity.getString(R.string.date_pos_bottom)},
                () -> config.datePosition, value -> {
                    if (config.datePosition != value) {
                        config.datePosition = value;
                        changed();
                    }
                });
        bindOptionRow(R.id.row_date_format, R.string.opt_date_format, new String[]{
                        activity.getString(R.string.fmt_ymd), activity.getString(R.string.fmt_md),
                        activity.getString(R.string.fmt_dmy), activity.getString(R.string.fmt_dm)},
                () -> config.dateFormat, value -> {
                    if (config.dateFormat != value) {
                        config.dateFormat = value;
                        changed();
                    }
                });
    }

    private void bindOptionRow(int rowId, int titleRes, String[] labels, IntSupplier selected,
                               IntConsumer apply) {
        bindOptionRow(rowId, titleRes, labels, selected, apply, null);
    }

    private void bindOptionRow(int rowId, int titleRes, String[] labels, IntSupplier selected,
                               IntConsumer apply, int[] fontIds) {
        root.findViewById(rowId).setOnClickListener(
                v -> openOptions(titleRes, labels, selected.getAsInt(), apply, fontIds));
    }

    private void registerOptionLauncher() {
        if (!(activity instanceof ComponentActivity)) {
            return;
        }
        optionLauncher = ((ComponentActivity) activity).registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    IntConsumer apply = pendingOption;
                    pendingOption = null;
                    if (apply == null || result.getResultCode() != Activity.RESULT_OK
                            || result.getData() == null) {
                        return;
                    }
                    int selected = result.getData().getIntExtra(OptionActivity.EXTRA_SELECTED, -1);
                    if (selected >= 0) {
                        apply.accept(selected);
                    }
                });
    }

    private void openOptions(int titleRes, String[] labels, int selected, IntConsumer apply,
                             int[] fontIds) {
        if (optionLauncher == null) {
            return;
        }
        pendingOption = apply;
        Intent intent = new Intent(activity, OptionActivity.class);
        intent.putExtra(OptionActivity.EXTRA_TITLE, activity.getString(titleRes));
        intent.putExtra(OptionActivity.EXTRA_LABELS, labels);
        intent.putExtra(OptionActivity.EXTRA_SELECTED, selected);
        if (fontIds != null) {
            intent.putExtra(OptionActivity.EXTRA_FONT_IDS, fontIds);
        }
        optionLauncher.launch(intent);
    }

    private void refreshOptionValues() {
        valueLanguage.setText(activity.getString(config.language == WidgetConfig.LANG_EN
                ? R.string.lang_en : R.string.lang_zh));
        valueFont.setText(activity.getString(Font.of(config.font).label));
        valueInterfaceLanguage.setText(activity.getString(
                AppLanguage.labelRes(AppLanguage.getChoice(activity))));
        valueDatePosition.setText(activity.getString(
                config.datePosition == WidgetConfig.DATE_TOP
                        ? R.string.date_pos_top : R.string.date_pos_bottom));
        valueDateFormat.setText(activity.getString(dateFormatLabel(config.dateFormat)));
    }

    private static int dateFormatLabel(int format) {
        switch (format) {
            case WidgetConfig.FORMAT_YMD:
                return R.string.fmt_ymd;
            case WidgetConfig.FORMAT_DMY:
                return R.string.fmt_dmy;
            case WidgetConfig.FORMAT_DM:
                return R.string.fmt_dm;
            default:
                return R.string.fmt_md;
        }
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
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(COLOR_DOT_DP),
                    dp(COLOR_DOT_DP));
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

    private void buildColorRows() {
        colorRows.clear();
        addColorRow(R.id.color_hour_row, R.string.color_hour_dialog_title,
                () -> config.hourColor, color -> config.hourColor = color);
        addColorRow(R.id.color_minute_row, R.string.color_minute_dialog_title,
                () -> config.minuteColor, color -> config.minuteColor = color);
        addColorRow(R.id.color_colon_row, R.string.color_colon_dialog_title,
                () -> config.colonColor, color -> config.colonColor = color);
        addColorRow(R.id.color_date_row, R.string.color_date_dialog_title,
                () -> config.dateColor, color -> config.dateColor = color);
        addColorRow(R.id.color_weekday_row, R.string.color_weekday_dialog_title,
                () -> config.weekdayColor, color -> config.weekdayColor = color);
        addColorRow(R.id.color_seconds_row, R.string.color_seconds_dialog_title,
                () -> config.secondsColor, color -> config.secondsColor = color);
    }

    private void addColorRow(int rowId, int dialogTitle, IntSupplier current, IntConsumer apply) {
        colorRows.add(new ColorRow(root.findViewById(rowId), dialogTitle, COLOR_DOT_DP, current,
                color -> {
                    if (current.getAsInt() != color) {
                        apply.accept(color);
                        changed();
                    }
                }));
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

            for (int color : TEXT_COLOR_PRESETS) {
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
            customChip.setSelected(value != WidgetConfig.COLOR_AUTO && !isTextPreset(value));
        }

        private boolean isTextPreset(int color) {
            for (int preset : TEXT_COLOR_PRESETS) {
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
        final int[] picked = {initial | 0xFF000000};

        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24f), dp(8f), dp(24f), dp(4f));

        TextView title = new TextView(activity);
        title.setText(titleRes);
        title.setGravity(Gravity.CENTER);
        title.setTextSize(20f);
        title.setTypeface(ResourcesCompat.getFont(activity, R.font.outfit_medium));
        title.setTextColor(activity.getColor(R.color.ink));
        title.setIncludeFontPadding(false);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.bottomMargin = dp(20f);
        content.addView(title, titleParams);

        LinearLayout top = new LinearLayout(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setOrientation(LinearLayout.HORIZONTAL);

        View preview = new View(activity);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(picked[0]);
        preview.setBackground(circle);
        top.addView(preview, new LinearLayout.LayoutParams(dp(52f), dp(52f)));

        final EditText hex = new EditText(activity);
        hex.setSingleLine(true);
        hex.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        hex.setTypeface(Typeface.MONOSPACE);
        hex.setTextSize(16f);
        hex.setTextColor(activity.getColor(R.color.ink));
        hex.setHint(R.string.color_hex_hint);
        hex.setHintTextColor(activity.getColor(R.color.muted));
        hex.setBackgroundResource(R.drawable.bg_field);
        hex.setPadding(dp(14f), 0, dp(14f), 0);
        LinearLayout.LayoutParams hexParams = new LinearLayout.LayoutParams(0, dp(48f), 1f);
        hexParams.setMarginStart(dp(16f));
        top.addView(hex, hexParams);
        content.addView(top);

        final ColorPanelView panel = new ColorPanelView(activity);
        panel.setColor(picked[0]);
        LinearLayout.LayoutParams panelParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(220f));
        panelParams.topMargin = dp(16f);
        content.addView(panel, panelParams);

        final boolean[] syncing = {false};
        final Runnable showColor = () -> {
            circle.setColor(picked[0]);
            String text = formatHex(picked[0]);
            if (text.contentEquals(hex.getText())) {
                return;
            }
            syncing[0] = true;
            hex.setText(text);
            hex.setSelection(text.length());
            syncing[0] = false;
        };

        panel.setOnColorChangeListener(color -> {
            picked[0] = color;
            showColor.run();
        });
        hex.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (syncing[0]) {
                    return;
                }
                Integer parsed = parseHex(s.toString());
                if (parsed == null) {
                    return;
                }
                picked[0] = parsed;
                circle.setColor(parsed);
                syncing[0] = true;
                panel.setColor(parsed);
                syncing[0] = false;
            }
        });
        showColor.run();

        new MaterialAlertDialogBuilder(activity)
                .setView(content)
                .setNegativeButton(R.string.action_cancel, null)
                .setNeutralButton(R.string.bg_reset,
                        (dialog, which) -> onApply.accept(WidgetConfig.COLOR_AUTO))
                .setPositiveButton(R.string.action_apply,
                        (dialog, which) -> onApply.accept(picked[0]))
                .show();
    }

    private static String formatHex(int color) {
        return String.format(Locale.US, "#%06X", color & 0xFFFFFF);
    }

    /** Reads #RGB or #RRGGBB; returns null while the field is still incomplete. */
    private static Integer parseHex(String text) {
        String value = text == null ? "" : text.trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        }
        if (value.length() == 3) {
            StringBuilder expanded = new StringBuilder(6);
            for (int i = 0; i < 3; i++) {
                expanded.append(value.charAt(i)).append(value.charAt(i));
            }
            value = expanded.toString();
        }
        if (value.length() != 6) {
            return null;
        }
        try {
            return 0xFF000000 | Integer.parseInt(value, 16);
        } catch (NumberFormatException e) {
            return null;
        }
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
                    width, height, false);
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
