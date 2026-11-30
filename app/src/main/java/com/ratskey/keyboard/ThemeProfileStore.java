package com.ratskey.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** Profiles live independently; only an explicitly activated profile is mirrored to the IME palette. */
final class ThemeProfileStore {
    static final String EXTRA_PROFILE = "profile_id";
    private static final String IDS = "profile_ids", ACTIVE = "active_profile";
    private final KeyboardPalette fallback;
    private final SharedPreferences prefs;
    ThemeProfileStore(Context context) {
        this(context.getSharedPreferences(ThemeConfig.PREFERENCES_CURRENT_THEME, 0), KeyboardPalette.graphite(context));
    }
    ThemeProfileStore(SharedPreferences prefs, KeyboardPalette fallback) {
        this.prefs=prefs; this.fallback=fallback;
        if (!prefs.contains(IDS)) migrate();
    }
    private String currentTheme() { return prefs.getString(ThemeConfig.PREFERENCES_CURRENT_THEME,"theme_graphite"); }
    private String field(String id, String key) { return "profile." + id + "." + key; }
    List<String> ids() {
        String value = prefs.getString(IDS, "");
        return value.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(value.split(",")));
    }
    String activeId() { return KeyboardPalette.CUSTOM.equals(currentTheme()) ? prefs.getString(ACTIVE, "") : ""; }
    String name(String id) { return prefs.getString(field(id, "name"), "Custom theme"); }
    KeyboardPalette palette(String id) { return KeyboardPalette.read(prefs, field(id, ""), fallback); }
    KeyboardPalette original(String id) { return KeyboardPalette.read(prefs, field(id, "original."), fallback); }
    String activeLabel() { String id = activeId(); return ids().contains(id) ? name(id) : null; }
    private void migrate() {
        KeyboardPalette old = KeyboardPalette.read(prefs,"",fallback);
        boolean legacyCustom = KeyboardPalette.CUSTOM.equals(currentTheme());
        SharedPreferences.Editor edit = prefs.edit();
        List<String> values = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            String id = UUID.randomUUID().toString(); values.add(id);
            KeyboardPalette palette = i == 0 ? old : i == 1 ? builtIn("theme_ice_cream") : builtIn("theme_purple");
            edit.putString(field(id, "name"), i == 0 && prefs.contains("palette_key") ? "My custom theme" : "Custom " + (i + 1));
            palette.write(edit, field(id, "")); palette.write(edit, field(id, "original."));
        }
        edit.putString(IDS, join(values));
        if (legacyCustom) edit.putString(ACTIVE, values.get(0));
        edit.apply();
    }
    private static String join(List<String> values) {
        StringBuilder result=new StringBuilder(); for(String id:values){if(result.length()>0)result.append(',');result.append(id);} return result.toString();
    }
    String create(String name, KeyboardPalette palette) {
        String id = UUID.randomUUID().toString(); List<String> list = ids(); list.add(id);
        SharedPreferences.Editor edit = prefs.edit().putString(IDS, join(list)).putString(field(id, "name"), name);
        palette.write(edit, field(id, "")); palette.write(edit, field(id, "original.")); edit.apply();
        return id;
    }
    String duplicate(String id) { return create(name(id) + " copy", palette(id)); }
    void rename(String id, String name) { if (ids().contains(id)) prefs.edit().putString(field(id, "name"), name).apply(); }
    void save(String id, KeyboardPalette palette) {
        if (!ids().contains(id)) return;
        SharedPreferences.Editor edit = prefs.edit(); palette.write(edit, field(id, ""));
        if (activeId().equals(id)) palette.write(edit, "");
        edit.apply();
    }
    void activate(String id) {
        if (!ids().contains(id)) return;
        SharedPreferences.Editor edit = prefs.edit().putString(ACTIVE, id)
                .putString(ThemeConfig.PREFERENCES_CURRENT_THEME, KeyboardPalette.CUSTOM);
        palette(id).write(edit, ""); edit.apply();
    }
    void delete(String id) {
        List<String> list = ids(); if (!list.remove(id)) return;
        SharedPreferences.Editor edit = prefs.edit().putString(IDS, join(list));
        for (String key : prefs.getAll().keySet()) if (key.startsWith(field(id, ""))) edit.remove(key);
        if (id.equals(activeId())) edit.remove(ACTIVE).putString(ThemeConfig.PREFERENCES_CURRENT_THEME, "theme_graphite");
        edit.apply();
    }
    KeyboardPalette builtIn(String theme) { return builtIn(theme,fallback); }
    static KeyboardPalette builtIn(String theme, KeyboardPalette fallback) {
        switch (theme) {
            case "theme_classic": return new KeyboardPalette(0xff242424, 0xff494949, 0xffffffff, 0xffc9c9c9, 0xff666666, 0xff777777, 0xff333333);
            case "theme_ice_cream": return new KeyboardPalette(0xfff1c7b9, 0xff966e75, 0xffffffff, 0xffffe6ce, 0xffb08a91, 0xffc98091, 0xff795b67);
            case "theme_awareness": return new KeyboardPalette(0xff2c242a, 0xff66515c, 0xffffffff, 0xfff6a8c5, 0xff947680, 0xff9a637c, 0xff52434e);
            case "theme_purple": return new KeyboardPalette(0xff382738, 0xff64475d, 0xffffedf7, 0xffe5a9d0, 0xff86667e, 0xff815777, 0xff513c50);
            default: return fallback;
        }
    }
}
