package com.ratskey.keyboard;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import java.util.List;

public class SetupHelper extends Activity {
    private SettingsScreen screen;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        screen = new SettingsScreen(this, R.string.ratskey_app_name, false);
        screen.scrollBody();
        render();
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && screen != null) render();
    }

    private void render() {
        boolean enabled = isInputMethodEnabled();
        boolean selected = isInputMethodSelected();
        screen.body.removeAllViews();
        screen.section(R.string.settings_setup_group);
        screen.row(getText(R.string.settings_setup_enable), getText(enabled ? R.string.setup_enabled : R.string.setup_enable),
                null, () -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))).setId(R.id.itemEnableRatsKey);
        screen.row(getText(R.string.settings_setup_select), getText(selected ? R.string.setup_selected : R.string.setup_select),
                null, enabled ? () -> getSystemService(InputMethodManager.class).showInputMethodPicker() : null).setId(R.id.itemSelectRatsKey);
        screen.section(R.string.settings_appearance_group);
        screen.row(getText(R.string.settings_setup_settings), null, null,
                () -> startActivity(new Intent(this, MainSettings.class))).setId(R.id.open_keyboard_settings);
        if (selected) screen.row(getText(R.string.settings_setup_finish), null, null, this::finish);
    }

    public boolean isInputMethodEnabled() {
        List<InputMethodInfo> iml;
        InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (im == null || (iml = im.getEnabledInputMethodList()) == null || iml.size() == 0) {
            return false;
        }
        for (InputMethodInfo imi : iml) {
            if (imi != null && imi.getComponent() != null && imi.getComponent().getPackageName() != null && imi.getComponent().getPackageName().equals(getPackageName())) {
                return true;
            }
        }
        return false;
    }

    public boolean isInputMethodSelected() {
        ComponentName defaultInputMethod;
        String id = Settings.Secure.getString(getContentResolver(), "default_input_method");
        if (id == null || id.length() == 0 || (defaultInputMethod = ComponentName.unflattenFromString(id)) == null) {
            return false;
        }
        return getPackageName().equals(defaultInputMethod.getPackageName());
    }
}
