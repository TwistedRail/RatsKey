package com.ratskey.keyboard;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import java.io.IOException;
import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import org.xmlpull.v1.XmlPullParserException;

public class LanguageSelector extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SettingsScreen screen = new SettingsScreen(this, R.string.settings_languages, true);
        screen.scrollBody();
        screen.section(0);
        List<KeyboardConfig> languages = new ArrayList<>();
        try {
            for (String name : KeyboardConfig.getKeyboards(this)) {
                languages.add(KeyboardConfig.getKeyboard(this, name));
            }
        } catch (IOException | XmlPullParserException e) {
            throw new IllegalStateException("Invalid packaged language", e);
        }
        Collator collator = Collator.getInstance();
        java.util.Collections.sort(languages, (a, b) -> collator.compare(a.label, b.label));
        String required = KeyboardConfig.getDefaultKeyboard(this);
        for (KeyboardConfig language : languages) {
            boolean defaultLanguage = language.name.equals(required);
            screen.toggle(View.generateViewId(), language.label, defaultLanguage ? getText(R.string.settings_default_language) : null,
                    KeyboardConfig.isKeyboardEnabled(this, language.name), !defaultLanguage,
                    (button, selected) -> KeyboardConfig.setKeyboardEnabled(this, language.name, selected));
        }
    }
}
