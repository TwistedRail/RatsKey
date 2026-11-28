package com.ratskey.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.content.res.XmlResourceParser;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.xmlpull.v1.XmlPullParserException;

/* JADX INFO: loaded from: classes.dex */
public class ThemeConfig {
    private static final String DEFAULT_THEME = "theme_graphite";
    static final String PREFERENCES_CURRENT_THEME = "current_theme";
    public String code;
    public int dotsweep;
    public int drawable;
    public String label;
    public int layout;
    public String name;

    protected ThemeConfig(String name) {
        this.name = name;
    }

    public static List<String> getThemes(Context ctx) {
        List<String> themes = new ArrayList<>();
        Resources r = ctx.getResources();
        TypedArray tms = r.obtainTypedArray(R.array.themes);
        for (int index = 0; tms.hasValue(index); index++) {
            String theme = tms.getString(index);
            if (theme.equals("null")) {
                break;
            }
            themes.add(theme);
        }
        tms.recycle();
        return themes;
    }

    static void setCurrentTheme(Context ctx, String name) {
        SharedPreferences preferences = ctx.getSharedPreferences(PREFERENCES_CURRENT_THEME, 0);
        preferences.edit().putString(PREFERENCES_CURRENT_THEME, name).commit();
    }

    static String getCurrentTheme(Context ctx) {
        SharedPreferences preferences = ctx.getSharedPreferences(PREFERENCES_CURRENT_THEME, 0);
        String current = preferences.getString(PREFERENCES_CURRENT_THEME, DEFAULT_THEME);
        List<String> themes = getThemes(ctx);
        if (themes.indexOf(current) == -1) {
            return DEFAULT_THEME;
        }
        return current;
    }

    public static ThemeConfig getTheme(Context ctx, String name) throws XmlPullParserException, IOException {
        ThemeConfig config = new ThemeConfig(name);
        Resources r = ctx.getResources();
        int id = r.getIdentifier(name, "xml", ctx.getPackageName());
        XmlResourceParser xrp = r.getXml(id);
        while (xrp.getEventType() != 1) {
            if (xrp.getEventType() == 2) {
                String s = xrp.getName();
                if (s.equals("layout")) {
                    config.layout = xrp.getAttributeResourceValue(null, "id", 0);
                } else if (s.equals("drawable")) {
                    config.drawable = xrp.getAttributeResourceValue(null, "id", 0);
                } else if (s.equals("dotsweep")) {
                    config.dotsweep = xrp.getAttributeResourceValue(null, "id", 0);
                } else if (s.equals("theme")) {
                    config.label = xrp.getAttributeValue(null, "label");
                    config.code = xrp.getAttributeValue(null, "code");
                }
            } else if (xrp.getEventType() == 3 || xrp.getEventType() == 4) {
            }
            xrp.next();
        }
        xrp.close();
        return config;
    }
}
