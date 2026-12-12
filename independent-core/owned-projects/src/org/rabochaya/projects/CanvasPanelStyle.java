package org.rabochaya.projects;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

/** v26.1 infobox size and background preferences. */
public final class CanvasPanelStyle {
    public static final String SIZE_MODE = "map_panel_size_mode";
    public static final String BACKGROUND_ARGB = "map_panel_background_argb";
    public static final int DEFAULT_BACKGROUND = 0xf2232d1d;
    private static final int[] SIZES = {9, 11, 13, 15, 18};
    private static final String[] LABELS = {
        "Очень мелкий", "Мелкий", "Средний", "Крупный", "Очень крупный"
    };

    private CanvasPanelStyle() {}

    public static int sizeMode(SharedPreferences preferences) {
        if (preferences.contains(SIZE_MODE)) {
            int mode = preferences.getInt(SIZE_MODE, 3);
            return mode >= 1 && mode <= 5 ? mode : 3;
        }
        if (preferences.contains("map_panel_size")) {
            return 2 + Math.max(0, Math.min(2, preferences.getInt("map_panel_size", 0)));
        }
        return 3;
    }

    public static int textSize(SharedPreferences preferences) {
        return SIZES[sizeMode(preferences) - 1];
    }

    /** Caller supplies the existing theme color so all three legacy themes survive migration. */
    public static int backgroundColor(SharedPreferences preferences, int legacyThemeColor) {
        if (preferences.contains(BACKGROUND_ARGB)) {
            return preferences.getInt(BACKGROUND_ARGB, DEFAULT_BACKGROUND);
        }
        if (preferences.contains("map_panel_color")) return legacyThemeColor;
        return DEFAULT_BACKGROUND;
    }

    public static void setSizeMode(SharedPreferences preferences, int mode) {
        if (mode < 1 || mode > 5) throw new IllegalArgumentException("size mode");
        preferences.edit().putInt(SIZE_MODE, mode).apply();
    }

    /** Exact 32-bit color storage for the original chooser callback, including opacity. */
    public static void setBackgroundColor(SharedPreferences preferences, int color) {
        preferences.edit().putInt(BACKGROUND_ARGB, color).apply();
    }

    public static void reset(SharedPreferences preferences, int resolvedDefaultBackground) {
        // The reference reset explicitly writes dih.a, rather than removing the color value.
        preferences.edit().putInt(SIZE_MODE, 3)
                .putInt(BACKGROUND_ARGB, resolvedDefaultBackground).apply();
    }

    /** Each selection is persisted immediately; closing does not roll back changes. */
    public static AlertDialog createDialog(Context context, SharedPreferences preferences,
                                           int defaultBackground, int currentBackground,
                                           Runnable onChanged, Runnable chooseColor) {
        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        int inset = Math.round(16 * context.getResources().getDisplayMetrics().density);
        form.setPadding(inset, 0, inset, 0);
        TextView heading = new TextView(context);
        heading.setText("Размер");
        form.addView(heading);
        RadioGroup choices = new RadioGroup(context);
        for (int index = 0; index < SIZES.length; index++) {
            RadioButton row = new RadioButton(context);
            row.setId(context.getResources().getIdentifier("canvas_panel_mode_" + (index + 1),
                    "id", context.getPackageName()));
            row.setText(LABELS[index]);
            row.setTag(index + 1);
            choices.addView(row);
            if (index + 1 == sizeMode(preferences)) choices.check(row.getId());
        }
        choices.setOnCheckedChangeListener((group, checked) -> {
            RadioButton row = (RadioButton) group.findViewById(checked);
            if (row == null) return;
            setSizeMode(preferences, (Integer) row.getTag());
            onChanged.run();
        });
        form.addView(choices);
        TextView options = new TextView(context);
        options.setText("Опции");
        form.addView(options);
        android.widget.Button color = new android.widget.Button(context);
        color.setText("Цвет");
        color.setTag("panel_color_preview");
        updateColorPreview(color, currentBackground);
        color.setOnClickListener(view -> chooseColor.run());
        form.addView(color);
        android.widget.ScrollView viewport = new android.widget.ScrollView(context);
        viewport.addView(form);
        return new AlertDialog.Builder(context).setTitle("Стиль статус-панелей").setView(viewport)
                .setNeutralButton("Сбросить", (ignored, which) -> {
                    reset(preferences, defaultBackground);
                    onChanged.run();
                }).create();
    }

    public static void updateColorPreview(android.widget.TextView row, int color) {
        android.graphics.drawable.ColorDrawable preview = new android.graphics.drawable.ColorDrawable(color);
        int side = Math.round(24 * row.getResources().getDisplayMetrics().density);
        preview.setBounds(0, 0, side, side);
        row.setCompoundDrawables(preview, null, null, null);
    }
}
