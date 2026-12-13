package org.rabochaya.projects;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.content.res.TypedArray;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.preference.CheckBoxPreference;
import android.preference.Preference;
import android.preference.PreferenceCategory;
import android.preference.PreferenceGroup;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import android.text.SpannableString;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AbsListView;
import android.widget.CheckedTextView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toolbar;

/** Map settings with a full-list entry and the existing canvas shortcut. */
public final class CanvasPreferences extends PreferenceFragment {
    static final String TAG = "category_canvas";

    private static final String OVERVIEW = "overview";
    private static final int SURFACE = 0xff232d1d;
    private static final int HEADER = 0xff20291b;
    private int previousStatusColor, previousNavigationColor;
    private boolean overviewBarsApplied;

    static CanvasPreferences create(boolean overview) {
        CanvasPreferences fragment = new CanvasPreferences();
        Bundle arguments = new Bundle();
        arguments.putBoolean(OVERVIEW, overview);
        fragment.setArguments(arguments);
        return fragment;
    }

    private boolean overview() {
        return getArguments() != null && getArguments().getBoolean(OVERVIEW);
    }

    private int layout(String name) {
        return getResources().getIdentifier(name, "layout", getActivity().getPackageName());
    }

    private void addOverview(LocalMapActivity activity) {
        PreferenceCategory units = category(activity, "units", "Единицы", -20);
        for (SettingUnit unit : SettingUnit.values()) {
            Preference row = new Preference(activity);
            row.setKey(unit.key());
            row.setTitle(unit.title);
            row.setPersistent(false);
            units.addPreference(row);
        }
        refreshUnits();
        PreferenceCategory general = category(activity, "general", "Общее", -10);
        for (int index : new int[]{0, 1, 4, 2, 3}) {
            String[] labels = LocalMapActivity.MAP_SCREEN_LABELS[index];
            CheckBoxPreference row = new CheckBoxPreference(activity);
            row.setKey("technical_" + index);
            row.setPersistent(false);
            row.setTitle(labels[0]);
            row.setSummary(labels[1]);
            row.setChecked(activity.screenOption(index));
            row.setOnPreferenceChangeListener((preference, value) -> {
                activity.setScreenOption(index, (Boolean) value);
                return true;
            });
            general.addPreference(row);
        }
        styleRows(getPreferenceScreen());
    }

    private PreferenceCategory category(LocalMapActivity activity, String key, String title, int order) {
        PreferenceCategory category = new PreferenceCategory(activity);
        category.setKey(key);
        category.setTitle(title);
        category.setOrder(order);
        getPreferenceScreen().addPreference(category);
        return category;
    }

    private void styleRows(PreferenceGroup group) {
        for (int index = 0; index < group.getPreferenceCount(); index++) {
            Preference row = group.getPreference(index);
            if (row instanceof PreferenceCategory) {
                row.setLayoutResource(layout("rk_settings_category"));
                styleRows((PreferenceCategory) row);
            } else {
                row.setLayoutResource(layout("rk_settings_row"));
                if (row instanceof CheckBoxPreference)
                    row.setWidgetLayoutResource(layout("rk_settings_checkbox"));
            }
        }
    }

    private void refreshUnits() {
        LocalMapActivity activity = (LocalMapActivity) getActivity();
        for (SettingUnit unit : SettingUnit.values()) {
            Preference row = findPreference(unit.key());
            if (row != null) row.setSummary(unit.summary(activity));
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LocalMapActivity activity = (LocalMapActivity) getActivity();
        addPreferencesFromResource(getResources().getIdentifier(
                "rk_canvas_preferences", "xml", activity.getPackageName()));
        bindGesture("Canvas_Multi_Zoom", "zoom_pinch");
        bindGesture("Canvas_Multi_Rotate", "rotate_map_touch");
        bindGesture("Canvas_Multi_Pitch", "map_pitch");
        if (overview()) addOverview(activity);
    }

    private void bindGesture(String referenceKey, String localKey) {
        LocalMapActivity activity = (LocalMapActivity) getActivity();
        CheckBoxPreference preference = (CheckBoxPreference) findPreference(referenceKey);
        preference.setChecked(activity.getPreferences(0).getBoolean(localKey, true));
        preference.setOnPreferenceChangeListener((row, value) -> {
            activity.applyCanvasGesture(localKey, (Boolean) value);
            return true;
        });
    }

    @Override public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        LocalMapActivity activity = (LocalMapActivity) getActivity();
        LinearLayout screen = new LinearLayout(activity);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setBackgroundColor(overview() ? SURFACE : 0xfffafafa);
        Toolbar toolbar = new Toolbar(activity);
        toolbar.setTitle("Настройки");
        if (overview()) {
            toolbar.setBackgroundColor(HEADER);
            toolbar.setTitleTextColor(0xffedf1e8);
            TextView close = new TextView(activity);
            close.setText("×");
            close.setTextSize(25);
            close.setTextColor(0xffd66b55);
            close.setGravity(Gravity.CENTER);
            close.setContentDescription("Закрыть настройки");
            close.setOnClickListener(v -> activity.onBackPressed());
            toolbar.addView(close,new Toolbar.LayoutParams(WorkspaceUi.dp(activity,48),
                WorkspaceUi.dp(activity,48),Gravity.RIGHT|Gravity.CENTER_VERTICAL));
        } else {
            TypedArray navigation = activity.obtainStyledAttributes(new int[]{android.R.attr.homeAsUpIndicator});
            toolbar.setNavigationIcon(navigation.getDrawable(0));
            navigation.recycle();
            toolbar.setNavigationContentDescription("Назад");
            toolbar.setNavigationOnClickListener(v -> activity.onBackPressed());
        }
        screen.addView(toolbar, new LinearLayout.LayoutParams(-1, -2));
        screen.addView(super.onCreateView(inflater, screen, state), new LinearLayout.LayoutParams(-1, 0, 1));
        return screen;
    }

    @Override public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        if (!overview()) return;
        ListView list = (ListView) view.findViewById(android.R.id.list);
        list.setBackgroundColor(SURFACE);
        list.setDivider(new ColorDrawable(0xff303a28));
        list.setDividerHeight(WorkspaceUi.dp(getActivity(), 1));
    }

    @Override public void onStart() {
        super.onStart();
        LocalMapActivity activity = (LocalMapActivity) getActivity();
        if (overview() && !overviewBarsApplied) {
            previousStatusColor = activity.getWindow().getStatusBarColor();
            previousNavigationColor = activity.getWindow().getNavigationBarColor();
            activity.getWindow().setStatusBarColor(HEADER);
            activity.getWindow().setNavigationBarColor(HEADER);
            overviewBarsApplied = true;
        }
        activity.setCanvasPreferencesVisible(true);
    }

    @Override public void onDestroyView() {
        LocalMapActivity activity = (LocalMapActivity) getActivity();
        if (overviewBarsApplied) {
            activity.getWindow().setStatusBarColor(previousStatusColor);
            activity.getWindow().setNavigationBarColor(previousNavigationColor);
            overviewBarsApplied = false;
        }
        activity.setCanvasPreferencesVisible(false);
        super.onDestroyView();
    }

    @Override public boolean onPreferenceTreeClick(PreferenceScreen screen, Preference preference) {
        if (preference instanceof CheckBoxPreference) return super.onPreferenceTreeClick(screen, preference);
        if (getChildFragmentManager().findFragmentByTag("editor") == null) {
            Bundle arguments = new Bundle();
            arguments.putString("key", preference.getKey());
            Editor editor = new Editor();
            editor.setArguments(arguments);
            editor.show(getChildFragmentManager(), "editor");
        }
        return true;
    }

    private enum SettingUnit {
        PRIMARY("Формат местоположения"),
        SECONDARY("Доп. формат местоположения"),
        DISTANCE("Формат расстояния",
            "Метры и километры (м, км). Высота в метрах.",
            "Метры и километры (м, км). Высота в футах (фт).",
            "Футы и сухопутные мили (фт, ми). Высота в футах.",
            "Футы и сухопутные мили (фт, ми). Высота в метрах.",
            "Сухопутные мили (ми) с дробной частью. Высота в футах.",
            "Метры, километры и морские мили (м, км, мор. ми). Высота в метрах."),
        AREA("Формат площади",
            "Квадратные метры (м²) и квадратные километры (км²).",
            "Гектары (га). 1 га = 10 000 м².",
            "Квадратные футы (фт²) и квадратные мили (ми²).",
            "Акры (акр). 1 акр ≈ 4 047 м²."),
        BEARING("Азимут",
            "Градусы (°). Полный круг — 360°.",
            "Грады (gon). Полный круг — 400 gon.",
            "Тысячные (тыс.). Полный круг — 6 400 делений.",
            "Угол в градусах от севера или юга к востоку или западу. Например, С 45° В."),
        SLOPE("Уклон",
            "Перепад высоты в процентах (%) от горизонтального расстояния.",
            "Угол подъёма или спуска к горизонту в градусах (°).",
            "Отношение горизонтального пути к перепаду высоты, например 10:1."),
        PRESSURE("Давление",
            "Показания в гПа. 1 гПа = 1 мбар.",
            "Миллиметры ртутного столба (мм рт. ст.).",
            "Дюймы ртутного столба (дюйм рт. ст.)."),
        NORTH("Направление на север",
            "От направления на географический Северный полюс.",
            "От севера по сетке UTM. За её пределами — от истинного севера.",
            "От направления, которое показывает магнитная стрелка.");

        final String title;
        final String[] descriptions;
        SettingUnit(String title,String... descriptions) {
            this.title=title;
            this.descriptions=descriptions;
        }
        String key() { return "unit_" + name(); }

        boolean coordinates() {return this==PRIMARY||this==SECONDARY;}

        String summary(LocalMapActivity activity) {
            int current=selection(activity);
            String[] normal=choices();
            return current<normal.length?normal[current]:CoordinateSettings.locationName(activity,
                this==SECONDARY?current-1:current);
        }

        String[] choices() {
            switch (this) {
                case PRIMARY: return CoordinateSettings.locationFormatNames();
                case SECONDARY:
                    String[] formats = CoordinateSettings.locationFormatNames();
                    String[] withNone = new String[formats.length + 1];
                    withNone[0] = "Нет";
                    System.arraycopy(formats,0,withNone,1,formats.length);
                    return withNone;
                case DISTANCE: return DisplayUnits.DISTANCE;
                case AREA: return DisplayUnits.AREA;
                case BEARING: return DisplayUnits.BEARING;
                case SLOPE: return DisplayUnits.SLOPE;
                case PRESSURE: return BarometerDialog.UNITS;
                case NORTH: return new String[]{NorthReference.NAMES[1],NorthReference.NAMES[2],NorthReference.NAMES[0]};
                default: throw new AssertionError(this);
            }
        }

        int selection(LocalMapActivity activity) {
            switch (this) {
                case PRIMARY: return CoordinateSettings.primary(activity);
                case SECONDARY: return CoordinateSettings.prefs(activity).getBoolean("show_secondary",true)
                    ? CoordinateSettings.secondary(activity) + 1 : 0;
                case DISTANCE: return DisplayUnits.distanceMode(activity);
                case AREA: return DisplayUnits.areaMode(activity);
                case BEARING: return DisplayUnits.bearingMode(activity);
                case SLOPE: return DisplayUnits.slopeMode(activity);
                case PRESSURE: return BarometerDialog.selectedUnit(activity);
                case NORTH: return (DisplayUnits.northMode(activity) + 2) % 3;
                default: throw new AssertionError(this);
            }
        }

        void update(LocalMapActivity activity, int index) {
            switch (this) {
                case PRIMARY:
                    CoordinateSettings.prefs(activity).edit().putInt("primary",index).apply();
                    break;
                case SECONDARY:
                    SharedPreferences.Editor editor = CoordinateSettings.prefs(activity).edit();
                    editor.putBoolean("show_secondary",index != 0);
                    if (index != 0) editor.putInt("secondary",index - 1);
                    editor.apply();
                    break;
                case PRESSURE:
                    BarometerDialog.preferences(activity).edit().putInt("unit",index).apply();
                    break;
                default:
                    int value = this == NORTH ? (index + 1) % 3 : index;
                    DisplayUnits.prefs(activity).edit()
                        .putInt(name().toLowerCase(java.util.Locale.ROOT),value).apply();
            }
            activity.refreshSettingsUnits();
        }
    }

    public static final class Editor extends DialogFragment {
        @Override public Dialog onCreateDialog(Bundle state) {
            LocalMapActivity activity = (LocalMapActivity) getActivity();
            String key = getArguments().getString("key");
            if (key.startsWith("unit_")) {
                SettingUnit unit = SettingUnit.valueOf(key.substring("unit_".length()));
                if(unit.coordinates())return coordinateDialog(activity,unit);
                AlertDialog.Builder builder=WorkspaceUi.recordedSettingsBuilder(activity);
                ArrayAdapter<String> rows=new ArrayAdapter<String>(builder.getContext(),
                    android.R.layout.select_dialog_singlechoice,unit.choices()) {
                    @Override public View getView(int position,View convert,ViewGroup parent) {
                        CheckedTextView row=(CheckedTextView)convert;
                        if(row==null){
                            row=new CheckedTextView(getContext());
                            row.setLayoutParams(new AbsListView.LayoutParams(-1,-2));
                            row.setCheckMarkDrawable(android.R.drawable.btn_radio);
                            row.setTextColor(0xffebeee3);
                            row.setTextSize(16);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setMinHeight(WorkspaceUi.dp(activity,52));
                            int edge=WorkspaceUi.dp(activity,16),vertical=WorkspaceUi.dp(activity,8);
                            row.setPaddingRelative(edge,vertical,edge,vertical);
                            row.setTypeface(WorkspaceUi.font(activity));
                        }
                        String name=getItem(position);
                        SpannableString text=new SpannableString(name+"\n"+unit.descriptions[position]);
                        text.setSpan(new RelativeSizeSpan(.86f),name.length()+1,text.length(),0);
                        row.setText(text);
                        return row;
                    }
                };
                return WorkspaceUi.recordedSettingsDialog(activity,builder
                    .setTitle(unit.title)
                    .setSingleChoiceItems(rows,unit.selection(activity),(dialog,index)->{
                        unit.update(activity,index);
                        ((CanvasPreferences)getParentFragment()).refreshUnits();
                        dialog.dismiss();
                    }).setNegativeButton("Отмена",null));
            }
            if ("Map_Box_TxtSize".equals(key)) {
                return CanvasPanelStyle.createDialog(activity, activity.getPreferences(0),
                        activity.panelDefaultBackground(), activity.panelBackgroundColor(),
                        activity::mapPanelStyleChanged, this::chooseColor);
            }
            return activity.canvasEditor(key);
        }

        private Dialog coordinateDialog(LocalMapActivity activity,SettingUnit unit) {
            CanvasPreferences parent=(CanvasPreferences)getParentFragment();
            String[] standard=unit.choices();
            int selection=unit.selection(activity);
            boolean custom=selection>=standard.length;
            String[] items=java.util.Arrays.copyOf(standard,standard.length+(custom?2:1));
            if(custom)items[standard.length]=unit.summary(activity);
            items[items.length-1]=CoordinatePicker.MORE;
            return WorkspaceUi.recordedSettingsDialog(activity,WorkspaceUi.recordedSettingsBuilder(activity)
                .setTitle(unit.title).setSingleChoiceItems(items,custom?standard.length:selection,(dialog,index)->{
                    dialog.dismiss();
                    if(index==items.length-1)CoordinatePicker.open(activity,code->{
                        unit.update(activity,unit==SettingUnit.SECONDARY?code+1:code);
                        if(parent.isAdded())parent.refreshUnits();
                    });
                    else if(index<standard.length) {
                        unit.update(activity,index);
                        parent.refreshUnits();
                    }
                }).setNegativeButton("Отмена",null));
        }

        private void chooseColor() {
            if (getChildFragmentManager().findFragmentByTag("color") != null) return;
            LocalMapActivity activity = (LocalMapActivity) getActivity();
            ColorEditor editor = new ColorEditor();
            Bundle arguments = new Bundle();
            arguments.putInt("initial", activity.panelBackgroundColor());
            editor.setArguments(arguments);
            editor.show(getChildFragmentManager(), "color");
        }

        void refreshColorPreview() {
            if (getDialog() == null) return;
            android.widget.TextView row = (android.widget.TextView) getDialog().getWindow().getDecorView()
                    .findViewWithTag("panel_color_preview");
            if (row != null) CanvasPanelStyle.updateColorPreview(row,
                    ((LocalMapActivity) getActivity()).panelBackgroundColor());
        }

        @Override public void onStart() {
            super.onStart();
            AlertDialog dialog = (AlertDialog) getDialog();
            WorkspaceUi.applyFont(getActivity(), dialog.getWindow().getDecorView());
        }
    }
    public static final class ColorEditor extends DialogFragment {
        @Override public Dialog onCreateDialog(Bundle state) {
            LocalMapActivity activity = (LocalMapActivity) getActivity();
            return CanvasColorChooser.createDialog(activity, getArguments().getInt("initial"),
                    activity.panelDefaultBackground(), color -> {
                        CanvasPanelStyle.setBackgroundColor(activity.getPreferences(0), color);
                        activity.mapPanelStyleChanged();
                        ((Editor) getParentFragment()).refreshColorPreview();
                    });
        }

        @Override public void onStart() {
            super.onStart();
            WorkspaceUi.applyFont(getActivity(), getDialog().getWindow().getDecorView());
        }
    }

}
