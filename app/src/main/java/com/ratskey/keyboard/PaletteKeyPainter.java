package com.ratskey.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.inputmethodservice.Keyboard;
import java.util.Locale;
import java.util.WeakHashMap;

/** Shared painting for the custom keyboard and its live settings preview. */
final class PaletteKeyPainter {
    private final WeakHashMap<Drawable, Drawable> tintedIcons = new WeakHashMap<>();
    private final Rect savedBounds = new Rect();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density, keyText, labelText;

    PaletteKeyPainter(Context c) {
        density = c.getResources().getDisplayMetrics().density;
        keyText = c.getResources().getDimension(R.dimen.graphite_key_text);
        labelText = c.getResources().getDimension(R.dimen.graphite_key_label);
        paint.setTextAlign(Paint.Align.CENTER);
    }

    void draw(Canvas canvas, Keyboard keyboard, KeyboardPalette palette) {
        canvas.drawColor(palette.deck);
        if (keyboard == null) return;
        for (Keyboard.Key k : keyboard.getKeys()) {
            if (canvas.quickReject(k.x, k.y, k.x + k.width, k.y + k.height, Canvas.EdgeType.AA)) continue;
            int code = k.codes != null && k.codes.length != 0 ? k.codes[0] : 0;
            boolean function = k.modifier || code < 0 || code == 10 || code == 32;
            int fill = k.pressed || k.on ? palette.pressed : function ? palette.modifier : palette.key;
            float l = k.x + 2 * density, r = k.x + k.width - 2 * density;
            float t = k.y + 3 * density, b = k.y + k.height - 3 * density;
            float radius = 7 * density;
            float edge = Math.max(1f, .65f * density);
            paint.setColor(palette.outline);
            canvas.drawRoundRect(l, t, r, b, radius, radius, paint);
            paint.setColor(fill);
            canvas.drawRoundRect(l + edge, t + edge, r - edge, b - edge, radius - edge, radius - edge, paint);
            float cx = k.x + k.width / 2f, cy = k.y + k.height / 2f;
            if (k.label != null && k.label.length() > 0) {
                String label = k.label.toString();
                if (keyboard.isShifted() && label.length() < 3 && Character.isLowerCase(label.charAt(0))) {
                    label = label.toUpperCase(Locale.getDefault());
                }
                boolean shortCaption = label.length() > 1 && k.codes != null && k.codes.length < 2;
                paint.setTypeface(shortCaption ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                paint.setTextSize(shortCaption ? labelText : keyText);
                paint.setColor(palette.text);
                canvas.drawText(label, cx, cy - (paint.ascent() + paint.descent()) / 2, paint);
            } else if (k.icon != null) {
                Drawable icon = tintedIcons.get(k.icon);
                if (icon == null && k.icon.getConstantState() != null) {
                    icon = k.icon.getConstantState().newDrawable().mutate();
                    tintedIcons.put(k.icon, icon);
                }
                // Packaged key icons are cloneable. Keep any custom drawable untouched.
                Drawable face = icon == null ? k.icon : icon;
                if (icon != null) face.setTint(palette.text);
                int w = k.icon.getIntrinsicWidth(), h = k.icon.getIntrinsicHeight();
                int left = Math.round(cx - w / 2f), top = Math.round(cy - h / 2f);
                face.copyBounds(savedBounds);
                face.setBounds(left, top, left + w, top + h);
                face.draw(canvas);
                face.setBounds(savedBounds);
            }
        }
    }
}
