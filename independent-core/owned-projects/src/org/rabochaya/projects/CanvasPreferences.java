package org.rabochaya.projects;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.content.res.TypedArray;
import android.os.Bundle;
import android.preference.CheckBoxPreference;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toolbar;

/** The map settings shortcut opens the canvas category from the v26.1 preference tree. */
public final class CanvasPreferences extends PreferenceFragment {
    static final String TAG = "category_canvas";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LocalMapActivity activity = (LocalMapActivity) getActivity();
        addPreferencesFromResource(getResources().getIdentifier(
                "rk_canvas_preferences", "xml", activity.getPackageName()));
        bindGesture("Canvas_Multi_Zoom", "zoom_pinch");
        bindGesture("Canvas_Multi_Rotate", "rotate_map_touch");
        bindGesture("Canvas_Multi_Pitch", "map_pitch");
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
        screen.setBackgroundColor(0xfffafafa);
        Toolbar toolbar = new Toolbar(activity);
        toolbar.setTitle("Настройки");
        TypedArray navigation = activity.obtainStyledAttributes(new int[]{android.R.attr.homeAsUpIndicator});
        toolbar.setNavigationIcon(navigation.getDrawable(0));
        navigation.recycle();
        toolbar.setNavigationContentDescription("Назад");
        toolbar.setNavigationOnClickListener(v -> activity.onBackPressed());
        screen.addView(toolbar, new LinearLayout.LayoutParams(-1, -2));
        screen.addView(super.onCreateView(inflater, screen, state), new LinearLayout.LayoutParams(-1, 0, 1));
        return screen;
    }

    @Override public void onStart() {
        super.onStart();
        ((LocalMapActivity) getActivity()).setCanvasPreferencesVisible(true);
    }

    @Override public void onDestroyView() {
        ((LocalMapActivity) getActivity()).setCanvasPreferencesVisible(false);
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

    public static final class Editor extends DialogFragment {
        @Override public Dialog onCreateDialog(Bundle state) {
            LocalMapActivity activity = (LocalMapActivity) getActivity();
            if ("Map_Box_TxtSize".equals(getArguments().getString("key"))) {
                return CanvasPanelStyle.createDialog(activity, activity.getPreferences(0),
                        activity.panelDefaultBackground(), activity.panelBackgroundColor(),
                        activity::mapPanelStyleChanged, this::chooseColor);
            }
            return activity.canvasEditor(getArguments().getString("key"));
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
