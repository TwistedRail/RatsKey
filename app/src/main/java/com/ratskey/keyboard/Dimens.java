package com.ratskey.keyboard;

import android.content.Context;
import android.content.res.Resources;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.WindowManager;

/* JADX INFO: loaded from: classes.dex */
public class Dimens {
    private static int NUMBER_OF_ROWS = 4;
    private static float MIN_INCH_HEIGHT_PORTRAIT = 1.45f;
    private static float MIN_INCH_HEIGHT_LANDSCAPE = 1.14f;
    private static float MAX_RATIO_HEIGHT_PORTRAIT = 0.45f;
    private static float MAX_RATIO_HEIGHT_LANDSCAPE = 0.53f;
    private static int portrait_min = 0;
    private static int portrait_max = 0;
    private static int landscape_min = 0;
    private static int landscape_max = 0;

    public static void calc(Context ctx) {
        Display display;
        WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
        if (wm != null && (display = wm.getDefaultDisplay()) != null) {
            DisplayMetrics outMetrics = new DisplayMetrics();
            display.getMetrics(outMetrics);
            float dpi = (outMetrics.xdpi + outMetrics.ydpi) / 2.0f;
            int portrait_height = Math.max(outMetrics.heightPixels, outMetrics.widthPixels);
            portrait_max = (int) ((portrait_height * MAX_RATIO_HEIGHT_PORTRAIT) / NUMBER_OF_ROWS);
            portrait_min = (int) ((MIN_INCH_HEIGHT_PORTRAIT * dpi) / NUMBER_OF_ROWS);
            int landscape_height = Math.min(outMetrics.heightPixels, outMetrics.widthPixels);
            landscape_max = (int) ((landscape_height * MAX_RATIO_HEIGHT_LANDSCAPE) / NUMBER_OF_ROWS);
            landscape_min = (int) ((MIN_INCH_HEIGHT_LANDSCAPE * dpi) / NUMBER_OF_ROWS);
        }
    }

    public static int correctHeight(Resources res, int height) {
        if (portrait_max != 0 && landscape_max != 0) {
            boolean portrait = res.getBoolean(R.bool.portrait);
            if (portrait) {
                return Math.min(Math.max(height, portrait_min), portrait_max);
            }
            return Math.min(Math.max(height, landscape_min), landscape_max);
        }
        return height;
    }
}
