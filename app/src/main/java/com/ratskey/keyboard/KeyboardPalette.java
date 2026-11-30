package com.ratskey.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

final class KeyboardPalette {
    static final String CUSTOM = "theme_custom";
    final int deck, key, text, accent, outline, pressed, modifier;

    KeyboardPalette(int deck, int key, int text, int accent, int outline, int pressed, int modifier) {
        this.deck = deck;
        this.key = key;
        this.text = text;
        this.accent = accent;
        this.outline = outline;
        this.pressed = pressed;
        this.modifier = modifier;
    }

    boolean sameColors(KeyboardPalette other) {
        return other != null && deck == other.deck && key == other.key && text == other.text &&
                accent == other.accent && outline == other.outline && pressed == other.pressed && modifier == other.modifier;
    }

    int[] colors() {
        return new int[]{deck, key, text, accent, outline, pressed, modifier};
    }

    static KeyboardPalette graphite(Context c) {
        return new KeyboardPalette(c.getColor(R.color.graphite_deck), c.getColor(R.color.graphite_key),
                c.getColor(R.color.graphite_label), c.getColor(R.color.graphite_accent),
                0xff454952, 0xff475a77, 0xff434650);
    }

    static KeyboardPalette active(Context c) {
        return CUSTOM.equals(ThemeConfig.getCurrentTheme(c)) ? saved(c) : graphite(c);
    }

    static KeyboardPalette saved(Context c) {
        SharedPreferences p = c.getSharedPreferences(ThemeConfig.PREFERENCES_CURRENT_THEME, 0);
        return read(p, "", graphite(c));
    }

    static KeyboardPalette read(SharedPreferences p, String prefix, KeyboardPalette defaults) {
        if (!p.contains(prefix + "palette_key")) return defaults;
        int key = p.getInt(prefix + "palette_key", defaults.key);
        int accent = p.getInt(prefix + "palette_accent", defaults.accent);
        return new KeyboardPalette(p.getInt(prefix + "palette_deck", defaults.deck), key, p.getInt(prefix + "palette_text", defaults.text),
                accent, p.getInt(prefix + "palette_outline", key), p.getInt(prefix + "palette_pressed", blend(key, accent, .55f)),
                p.getInt(prefix + "palette_modifier", blend(key, accent, .18f)));
    }

    void write(SharedPreferences.Editor edit, String prefix) {
        edit.putInt(prefix + "palette_deck", deck).putInt(prefix + "palette_key", key).putInt(prefix + "palette_text", text)
                .putInt(prefix + "palette_accent", accent).putInt(prefix + "palette_outline", outline)
                .putInt(prefix + "palette_pressed", pressed).putInt(prefix + "palette_modifier", modifier);
    }

    void save(Context c) {
        SharedPreferences.Editor edit = c.getSharedPreferences(ThemeConfig.PREFERENCES_CURRENT_THEME, 0).edit();
        write(edit, ""); edit.putString(ThemeConfig.PREFERENCES_CURRENT_THEME, CUSTOM).apply();
    }

    static int blend(int from, int to, float amount) {
        return Color.rgb(Math.round(Color.red(from) + amount * (Color.red(to) - Color.red(from))),
                Math.round(Color.green(from) + amount * (Color.green(to) - Color.green(from))),
                Math.round(Color.blue(from) + amount * (Color.blue(to) - Color.blue(from))));
    }
}
