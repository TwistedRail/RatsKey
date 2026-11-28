package com.ratskey.keyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import java.io.IOException;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import org.xmlpull.v1.XmlPullParserException;

public class MainSettings extends Activity {
    private static final String PREFERENCES_AUTO_CAP = "auto_capitalize";
    private static final String PREFERENCES_AUTO_CORRECT = "auto_correct";
    private static final String PREFERENCES_AUTO_SPACE = "auto_space";
    private static final String PREFERENCES_BEEP = "beep";
    private static final String PREFERENCES_HIDE_CANDIDATES = "hide_candidates";
    private static final String PREFERENCES_SETTINGS = "settings";
    private static final String PREFERENCES_VIBRATE = "vibrate";
    public static final boolean isFullVersion = true;
    private static final Map<String, Boolean> cache = new HashMap<>();
    private SettingsScreen screen;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        screen = new SettingsScreen(this, R.string.settings_setup_settings, true);
        screen.scrollBody();
    }

    @Override protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        screen.body.removeAllViews();
        screen.section(R.string.settings_appearance_group);
        List<String> themes = ThemeConfig.getThemes(this);
        String[] themeLabels = labels(themes, true);
        String current = ThemeConfig.getCurrentTheme(this);
        screen.row(getText(R.string.settings_theme), themeLabels[themes.indexOf(current)], null,
                () -> choose(themes, themeLabels, current, true)).setId(R.id.itemSettingsThemes);
        screen.row(getText(R.string.theme_colors_title), null, null,
                () -> startActivity(new Intent(this, ThemeColorsActivity.class)));

        screen.section(R.string.settings_input_group);
        screen.row(getText(R.string.settings_languages),
                getString(R.string.settings_enabled_count, KeyboardConfig.getEnabledKeyboards(this).size()), null,
                () -> startActivity(new Intent(this, LanguageSelector.class))).setId(R.id.itemSettingsLanguages);
        List<String> layouts = LayoutConfig.getLayouts(this);
        String[] layoutLabels = labels(layouts, false);
        String layout = LayoutConfig.getCurrentLayout(this);
        screen.row(getText(R.string.settings_layout), layoutLabels[layouts.indexOf(layout)], null,
                () -> choose(layouts, layoutLabels, layout, false)).setId(R.id.itemSettingsLayout);

        screen.section(R.string.settings_typing_group);
        toggle(R.id.itemSettingsAutoSpace, R.string.settings_auto_space, R.string.settings_auto_space_desc, PREFERENCES_AUTO_SPACE, false);
        toggle(R.id.itemSettingsAutoCap, R.string.settings_auto_cap, R.string.settings_auto_cap_desc, PREFERENCES_AUTO_CAP, true);
        toggle(R.id.itemSettingsAutoCorrect, R.string.settings_auto_correct, R.string.settings_auto_correct_desc, PREFERENCES_AUTO_CORRECT, true);
        toggle(R.id.itemSettingsHideCandidates, R.string.settings_hide_candidates, R.string.settings_hide_candidates_desc, PREFERENCES_HIDE_CANDIDATES, false);
        screen.section(R.string.settings_feedback_group);
        toggle(R.id.itemSettingsBeep, R.string.settings_beep, null, PREFERENCES_BEEP, true);
        toggle(R.id.itemSettingsVibrate, R.string.settings_vibrate, null, PREFERENCES_VIBRATE, false);
    }

    private void toggle(int id, int label, Integer description, String key, boolean defaultValue) {
        screen.toggle(id, getText(label), description == null ? null : getText(description),
                getBoolean(this, key, defaultValue), true,
                (button, selected) -> {
                    getSharedPreferences(PREFERENCES_SETTINGS, 0).edit().putBoolean(key, selected).apply();
                    clearCache();
                });
    }

    private String[] labels(List<String> names, boolean theme) {
        String[] labels = new String[names.size()];
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            try {
                labels[i] = theme ? ThemeConfig.getTheme(this, name).label : LayoutConfig.getLayout(this, name).label;
            } catch (IOException | XmlPullParserException e) {
                labels[i] = name;
            }
        }
        return labels;
    }

    private void choose(List<String> names, String[] labels, String current, boolean theme) {
        new AlertDialog.Builder(this).setTitle(theme ? R.string.settings_theme : R.string.settings_layout)
                .setSingleChoiceItems(labels, names.indexOf(current), (dialog, i) -> {
                    if (theme) ThemeConfig.setCurrentTheme(this, names.get(i));
                    else LayoutConfig.setCurrentLayout(this, names.get(i));
                    dialog.dismiss();
                    render();
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    public static boolean getVibrate(Context c) {
        return getBoolean(c, PREFERENCES_VIBRATE, false);
    }

    public static boolean getBeep(Context c) {
        return getBoolean(c, PREFERENCES_BEEP, true);
    }

    public static boolean getAutoSpace(Context c) {
        return getBoolean(c, PREFERENCES_AUTO_SPACE, false);
    }

    public static boolean getAutoCap(Context c) {
        return getBoolean(c, PREFERENCES_AUTO_CAP, true);
    }

    public static boolean getAutoCorrect(Context c) {
        return getBoolean(c, PREFERENCES_AUTO_CORRECT, true);
    }

    public static boolean getHideCandidates(Context c) {
        return getBoolean(c, PREFERENCES_HIDE_CANDIDATES, false);
    }

    private static boolean getBoolean(Context c, String key, boolean defaultValue) {
        Boolean value = cache.get(key);
        if (value == null) {
            value = c.getSharedPreferences(PREFERENCES_SETTINGS, 0).getBoolean(key, defaultValue);
            cache.put(key, value);
        }
        return value;
    }

    public static void clearCache() {
        cache.clear();
    }
}
