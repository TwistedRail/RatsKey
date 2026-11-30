package com.ratskey.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

final class KeyboardPalette {
    static final String CUSTOM = "theme_custom";
    final int deck, key, text, accent, outline, pressed, modifier;
    final ThemeGradient deckGradient, keyGradient, modifierGradient;

    KeyboardPalette(int deck, int key, int text, int accent, int outline, int pressed, int modifier) {
        this(deck,key,text,accent,outline,pressed,modifier,ThemeGradient.solid(deck),ThemeGradient.solid(key),ThemeGradient.solid(modifier));
    }

    KeyboardPalette(int deck, int key, int text, int accent, int outline, int pressed, int modifier,
                    ThemeGradient deckGradient, ThemeGradient keyGradient, ThemeGradient modifierGradient) {
        this.deckGradient=deckGradient; this.keyGradient=keyGradient; this.modifierGradient=modifierGradient;
        this.deck = deck;
        this.key = key;
        this.text = text;
        this.accent = accent;
        this.outline = outline;
        this.pressed = pressed;
        this.modifier = modifier;
    }

    boolean sameColors(KeyboardPalette other) {
        if (this == other) return true;
        return other != null && deck == other.deck && key == other.key && text == other.text &&
                accent == other.accent && outline == other.outline && pressed == other.pressed && modifier == other.modifier
                && deckGradient.equals(other.deckGradient) && keyGradient.equals(other.keyGradient) && modifierGradient.equals(other.modifierGradient);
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
        String theme=ThemeConfig.getCurrentTheme(c);
        return CUSTOM.equals(theme) ? saved(c) : ThemeProfileStore.builtIn(theme,graphite(c));
    }

    static KeyboardPalette saved(Context c) {
        SharedPreferences p = c.getSharedPreferences(ThemeConfig.PREFERENCES_CURRENT_THEME, 0);
        return read(p, "", graphite(c));
    }

    static KeyboardPalette read(SharedPreferences p, String prefix, KeyboardPalette defaults) {
        if (!p.contains(prefix + "palette_key")) return defaults;
        int key = p.getInt(prefix + "palette_key", defaults.key);
        int accent = p.getInt(prefix + "palette_accent", defaults.accent);
        int deck = p.getInt(prefix + "palette_deck", defaults.deck);
        int modifier = p.getInt(prefix + "palette_modifier", blend(key, accent, .18f));
        return new KeyboardPalette(deck, key, p.getInt(prefix + "palette_text", defaults.text),
                accent, p.getInt(prefix + "palette_outline", key), p.getInt(prefix + "palette_pressed", blend(key, accent, .55f)),
                modifier, ThemeGradient.decode(p.getString(prefix + "gradient_deck", null),deck),
                ThemeGradient.decode(p.getString(prefix + "gradient_key", null),key),
                ThemeGradient.decode(p.getString(prefix + "gradient_modifier", null),modifier));
    }

    void write(SharedPreferences.Editor edit, String prefix) {
        edit.putInt(prefix + "palette_deck", deck).putInt(prefix + "palette_key", key).putInt(prefix + "palette_text", text)
                .putInt(prefix + "palette_accent", accent).putInt(prefix + "palette_outline", outline)
                .putInt(prefix + "palette_pressed", pressed).putInt(prefix + "palette_modifier", modifier)
                .putString(prefix + "gradient_deck",deckGradient.encode()).putString(prefix + "gradient_key",keyGradient.encode())
                .putString(prefix + "gradient_modifier",modifierGradient.encode());
    }

    void save(Context c) {
        SharedPreferences.Editor edit = c.getSharedPreferences(ThemeConfig.PREFERENCES_CURRENT_THEME, 0).edit();
        write(edit, ""); edit.putString(ThemeConfig.PREFERENCES_CURRENT_THEME, CUSTOM).apply();
    }

    static int blend(int from, int to, float amount) {
        int r=(from>>>16)&255,g=(from>>>8)&255,b=from&255;
        return 0xff000000|Math.round(r+amount*(((to>>>16)&255)-r))<<16
                |Math.round(g+amount*(((to>>>8)&255)-g))<<8|Math.round(b+amount*((to&255)-b));
    }
}
