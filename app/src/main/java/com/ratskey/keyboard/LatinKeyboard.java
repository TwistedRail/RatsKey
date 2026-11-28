package com.ratskey.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.inputmethodservice.Keyboard;

/* JADX INFO: loaded from: classes.dex */
public class LatinKeyboard extends Keyboard {
    private static final String PREFERENCES_HEIGHT_LANDSCAPE = "height_landscape";
    private static final String PREFERENCES_HEIGHT_PORTRAIT = "height_portrait";
    private static final String PREFERENCES_SETTINGS = "settings";
    private static int height_portrait = 0;
    private static int height_landscape = 0;
    private static float[] height = {1.0f, 0.9f, 0.833f};

    private boolean arabicLetterLayout;

    boolean isArabicLetterLayout() { return arabicLetterLayout; }

    public LatinKeyboard(Context context, int xmlLayoutResId) {
        super(context, xmlLayoutResId);
        arabicLetterLayout = xmlLayoutResId == R.xml.kbd_qwerty_ar;
    }

    public LatinKeyboard(Context context, int xmlLayoutResId, int modeId) {
        super(context, xmlLayoutResId, modeId);
    }

    public LatinKeyboard(Context context, int layoutTemplateResId, CharSequence characters, int columns, int horizontalPadding) {
        super(context, layoutTemplateResId, characters, columns, horizontalPadding);
    }

    @Override // android.inputmethodservice.Keyboard
    protected Keyboard.Row createRowFromXml(Resources res, XmlResourceParser parser) {
        Keyboard.Row row = super.createRowFromXml(res, parser);
        row.defaultHeight = Dimens.correctHeight(res, row.defaultHeight);
        row.defaultHeight = (int) (row.defaultHeight * getHeight(res));
        return row;
    }

    public float getHeight(Resources res) {
        boolean portrait = res.getBoolean(R.bool.portrait);
        return portrait ? height[height_portrait] : height[height_landscape];
    }

    public static void toggleHeight(Context ctx) {
        boolean portrait = ctx.getResources().getBoolean(R.bool.portrait);
        String key = portrait ? PREFERENCES_HEIGHT_PORTRAIT : PREFERENCES_HEIGHT_LANDSCAPE;
        SharedPreferences preferences = ctx.getSharedPreferences(PREFERENCES_SETTINGS, 0);
        int index = (preferences.getInt(key, 0) + 1) % height.length;
        preferences.edit().putInt(key, index).commit();
        if (portrait) {
            height_portrait = index;
        } else {
            height_landscape = index;
        }
    }

    public static void loadHeightPreferences(Context ctx) {
        SharedPreferences preferences = ctx.getSharedPreferences(PREFERENCES_SETTINGS, 0);
        height_portrait = preferences.getInt(PREFERENCES_HEIGHT_PORTRAIT, 0);
        height_landscape = preferences.getInt(PREFERENCES_HEIGHT_LANDSCAPE, 0);
    }
}
