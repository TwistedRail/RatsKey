package com.ratskey.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.util.AttributeSet;

public final class CustomKeyboardView extends LatinKeyboardView implements SharedPreferences.OnSharedPreferenceChangeListener {
    private final PaletteKeyPainter painter;
    private KeyboardPalette palette;

    public CustomKeyboardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        painter = new PaletteKeyPainter(context);
        palette = KeyboardPalette.saved(context);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getContext().getSharedPreferences(ThemeConfig.PREFERENCES_CURRENT_THEME, 0)
                .registerOnSharedPreferenceChangeListener(this);
        palette = KeyboardPalette.saved(getContext());
    }

    @Override public void onDetachedFromWindow() {
        getContext().getSharedPreferences(ThemeConfig.PREFERENCES_CURRENT_THEME, 0)
                .unregisterOnSharedPreferenceChangeListener(this);
        super.onDetachedFromWindow();
    }

    @Override public void onSharedPreferenceChanged(SharedPreferences prefs, String key) {
        palette = KeyboardPalette.saved(getContext());
        invalidate();
    }

    @Override public void invalidateKey(int index) {
        // Framework KeyboardView eagerly redraws its private bitmap here. This view paints directly.
        if (getKeyboard() == null || index < 0 || index >= getKeyboard().getKeys().size()) return;
        android.inputmethodservice.Keyboard.Key key = getKeyboard().getKeys().get(index);
        invalidate(key.x, key.y, key.x + key.width, key.y + key.height);
    }

    @Override public void onDraw(Canvas canvas) {
        painter.draw(canvas, getKeyboard(), palette);
        drawKeyboardOverlays(canvas);
    }
}
