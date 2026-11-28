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
public class LayoutConfig {
    public static final String DEFAULT_LAYOUT = "layout_default";
    private static final String PREFERENCES_KEYBOARD_LAYOUT = "keyboard_layout";
    public int alpha;
    public String code;
    public String label;
    public int layout;
    public String name;

    protected LayoutConfig(String name) {
        this.name = name;
    }

    public static List<String> getLayouts(Context ctx) {
        List<String> layouts = new ArrayList<>();
        Resources r = ctx.getResources();
        TypedArray tms = r.obtainTypedArray(R.array.layouts);
        for (int index = 0; tms.hasValue(index); index++) {
            String layout = tms.getString(index);
            if (layout.equals("null")) {
                break;
            }
            layouts.add(layout);
        }
        tms.recycle();
        return layouts;
    }

    static void setCurrentLayout(Context ctx, String name) {
        SharedPreferences preferences = ctx.getSharedPreferences(PREFERENCES_KEYBOARD_LAYOUT, 0);
        preferences.edit().putString(PREFERENCES_KEYBOARD_LAYOUT, name).commit();
    }

    static String getCurrentLayout(Context ctx) {
        SharedPreferences preferences = ctx.getSharedPreferences(PREFERENCES_KEYBOARD_LAYOUT, 0);
        String current = preferences.getString(PREFERENCES_KEYBOARD_LAYOUT, DEFAULT_LAYOUT);
        List<String> layouts = getLayouts(ctx);
        if (layouts.indexOf(current) == -1) {
            return DEFAULT_LAYOUT;
        }
        return current;
    }

    public static LayoutConfig getLayout(Context ctx, String name) throws XmlPullParserException, IOException {
        LayoutConfig config = new LayoutConfig(name);
        Resources r = ctx.getResources();
        int id = r.getIdentifier(name, "xml", ctx.getPackageName());
        XmlResourceParser xrp = r.getXml(id);
        while (xrp.getEventType() != 1) {
            if (xrp.getEventType() == 2) {
                String s = xrp.getName();
                if (s.equals("layout")) {
                    config.layout = xrp.getAttributeResourceValue(null, "id", 0);
                } else if (s.equals("alpha")) {
                    config.alpha = xrp.getAttributeResourceValue(null, "id", 0);
                } else if (s.equals("label")) {
                    int labelid = xrp.getAttributeResourceValue(null, "id", 0);
                    config.label = r.getString(labelid);
                } else if (s.equals("keyboardlayout")) {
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
