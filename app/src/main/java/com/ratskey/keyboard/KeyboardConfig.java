package com.ratskey.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.content.res.XmlResourceParser;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.xmlpull.v1.XmlPullParserException;

/* JADX INFO: loaded from: classes.dex */
public class KeyboardConfig {
    private static final String PREFERENCES_ACTIVE_LANGUAGES = "active_languages";
    private static final String PREFERENCES_CURRENT_LANGUAGE = "current_language";
    private static final String RECENT_LANGUAGES = "recent_languages";
    public String abc;
    public int alpha;
    public boolean capitalization;
    public String code;
    public int dictionary;
    public String encoding;
    public String font;
    public String go;
    public String label;
    public boolean latin;
    public int length;
    public String name;
    public String next;
    public int offset;
    public int qwerty;
    public boolean rtl;
    public String send;
    public int size;
    public Map<Character, String> prefix = new HashMap();
    public Map<Character, Boolean> nonletter = new HashMap();
    public byte[] map = null;

    protected KeyboardConfig(String name) {
        this.name = name;
    }

    public static List<String> getKeyboards(Context ctx) {
        List<String> keyboards = new ArrayList<>();
        Resources r = ctx.getResources();
        TypedArray kbs = r.obtainTypedArray(R.array.keyboards);
        for (int index = 0; kbs.hasValue(index); index++) {
            String kb = kbs.getString(index);
            if (kb.equals("null")) {
                break;
            }
            keyboards.add(kb);
        }
        kbs.recycle();
        return keyboards;
    }

    public static List<String> getEnabledKeyboards(Context ctx) {
        List<String> keyboards0 = getKeyboards(ctx);
        List<String> keyboards = new ArrayList<>();
        for (String kb : keyboards0) {
            if (isKeyboardEnabled(ctx, kb)) {
                keyboards.add(kb);
            }
        }
        return keyboards;
    }

    public static String getDefaultKeyboard(Context ctx) {
        return ctx.getResources().getString(R.string.default_keyboard);
    }

    static boolean isKeyboardEnabled(Context ctx, String name) {
        if (name.equals(getDefaultKeyboard(ctx))) {
            return true;
        }
        SharedPreferences preferences = ctx.getSharedPreferences(PREFERENCES_ACTIVE_LANGUAGES, 0);
        if ("keyboard_ar".equals(name) && preferences.contains("keyboard_he")) {
            boolean enabled = preferences.getBoolean(name, preferences.getBoolean("keyboard_he", false));
            preferences.edit().putBoolean(name, enabled).remove("keyboard_he").apply();
            return enabled;
        }
        return preferences.getBoolean(name, false);
    }

    static void setKeyboardEnabled(Context ctx, String name, boolean enabled) {
        SharedPreferences preferences = ctx.getSharedPreferences(PREFERENCES_ACTIVE_LANGUAGES, 0);
        preferences.edit().putBoolean(name, enabled).commit();
    }

    static void setCurrentKeyboard(Context ctx, String name) {
        SharedPreferences preferences = ctx.getSharedPreferences(PREFERENCES_CURRENT_LANGUAGE, 0);
        String previous = preferences.getString(PREFERENCES_CURRENT_LANGUAGE, getDefaultKeyboard(ctx));
        List<String> recent = new ArrayList<>();
        recent.add(name);
        if (!previous.equals(name) && getKeyboards(ctx).contains(previous)) recent.add(previous);
        for (String entry : preferences.getString(RECENT_LANGUAGES, "").split(",")) {
            if (!entry.isEmpty() && !recent.contains(entry)) recent.add(entry);
        }
        preferences.edit().putString(PREFERENCES_CURRENT_LANGUAGE, name)
                .putString(RECENT_LANGUAGES, android.text.TextUtils.join(",", recent)).apply();
    }

    static String previousEnabledKeyboard(Context ctx, String current) {
        List<String> enabled = getEnabledKeyboards(ctx);
        enabled.remove(current);
        SharedPreferences prefs = ctx.getSharedPreferences(PREFERENCES_CURRENT_LANGUAGE, Context.MODE_PRIVATE);
        for (String entry : prefs.getString(RECENT_LANGUAGES, "").split(",")) {
            if (enabled.contains(entry)) return entry;
        }
        return enabled.isEmpty() ? null : enabled.get(0);
    }

    static String getCurrentKeyboard(Context ctx) {
        String defaultKeyboard = getDefaultKeyboard(ctx);
        SharedPreferences preferences = ctx.getSharedPreferences(PREFERENCES_CURRENT_LANGUAGE, 0);
        String current = preferences.getString(PREFERENCES_CURRENT_LANGUAGE, defaultKeyboard);
        if ("keyboard_he".equals(current)) {
            current = "keyboard_ar";
            preferences.edit().putString(PREFERENCES_CURRENT_LANGUAGE, current).apply();
        }
        return (getKeyboards(ctx).contains(current) && isKeyboardEnabled(ctx, current)) ? current : defaultKeyboard;
    }

    public static KeyboardConfig getKeyboard(Context ctx, String name) throws XmlPullParserException, IOException {
        KeyboardConfig config = new KeyboardConfig(name);
        Resources r = ctx.getResources();
        int id = r.getIdentifier(name, "xml", ctx.getPackageName());
        XmlResourceParser xrp = r.getXml(id);
        while (xrp.getEventType() != 1) {
            if (xrp.getEventType() == 2) {
                String s = xrp.getName();
                if (s.equals("qwerty")) {
                    config.qwerty = xrp.getAttributeResourceValue(null, "id", 0);
                } else if (s.equals("alpha")) {
                    config.alpha = xrp.getAttributeResourceValue(null, "id", 0);
                } else if (s.equals("dictionary")) {
                    config.dictionary = xrp.getAttributeResourceValue(null, "id", 0);
                } else if (s.equals("keyboard")) {
                    config.encoding = xrp.getAttributeValue(null, "encoding");
                    config.font = xrp.getAttributeValue(null, "font");
                    config.label = xrp.getAttributeValue(null, "label");
                    config.code = xrp.getAttributeValue(null, "code");
                    config.length = xrp.getAttributeIntValue(null, "length", 0);
                    config.size = xrp.getAttributeIntValue(null, "size", 0);
                    config.rtl = xrp.getAttributeBooleanValue(null, "rtl", false);
                    config.latin = xrp.getAttributeBooleanValue(null, "latin", true);
                    config.capitalization = xrp.getAttributeBooleanValue(null, "capitalization", true);
                } else if (s.equals("labels")) {
                    config.go = xrp.getAttributeValue(null, "go");
                    config.next = xrp.getAttributeValue(null, "next");
                    config.send = xrp.getAttributeValue(null, "send");
                    config.abc = xrp.getAttributeValue(null, "abc");
                } else if (s.equals("prefix")) {
                    char match = xrp.getAttributeValue(null, "match").toCharArray()[0];
                    String output = xrp.getAttributeValue(null, "output");
                    config.prefix.put(Character.valueOf(match), output);
                } else if (s.equals("nonletter")) {
                    char symbol = xrp.getAttributeValue(null, "symbol").toCharArray()[0];
                    Boolean end = Boolean.valueOf(xrp.getAttributeBooleanValue(null, "end", false));
                    config.nonletter.put(Character.valueOf(symbol), end);
                } else if (s.equals("map")) {
                    config.offset = xrp.getAttributeIntValue(null, "offset", 0);
                    String chars = xrp.getAttributeValue(null, "chars");
                    config.map = new byte[chars.length()];
                    for (int i = 0; i < chars.length(); i++) {
                        char token = chars.charAt(i);
                        config.map[i] = token == '_' ? 0 : (byte) token;
                    }
                }
            } else if (xrp.getEventType() == 3 || xrp.getEventType() == 4) {
            }
            xrp.next();
        }
        xrp.close();
        return config;
    }
}
