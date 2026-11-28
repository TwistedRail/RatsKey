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
        KeyboardPalette defaults = graphite(c);
        if (!p.contains("palette_key")) return defaults;
        int key = p.getInt("palette_key", defaults.key);
        int accent = p.getInt("palette_accent", defaults.accent);
        // v1 themes used an invisible edge and two blends; retain their appearance until edited.
        return new KeyboardPalette(p.getInt("palette_deck", defaults.deck), key, p.getInt("palette_text", defaults.text),
                accent, p.getInt("palette_outline", key), p.getInt("palette_pressed", blend(key, accent, .55f)),
                p.getInt("palette_modifier", blend(key, accent, .18f)));
    }

    void save(Context c) {
        c.getSharedPreferences(ThemeConfig.PREFERENCES_CURRENT_THEME, 0).edit()
                .putInt("palette_deck", deck).putInt("palette_key", key)
                .putInt("palette_text", text).putInt("palette_accent", accent)
                .putInt("palette_outline", outline).putInt("palette_pressed", pressed).putInt("palette_modifier", modifier)
                .putString(ThemeConfig.PREFERENCES_CURRENT_THEME, CUSTOM).apply();
    }

    static int blend(int from, int to, float amount) {
        return Color.rgb(Math.round(Color.red(from) + amount * (Color.red(to) - Color.red(from))),
                Math.round(Color.green(from) + amount * (Color.green(to) - Color.green(from))),
                Math.round(Color.blue(from) + amount * (Color.blue(to) - Color.blue(from))));
    }
}
