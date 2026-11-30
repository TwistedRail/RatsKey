package com.ratskey.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Non-interactive overlay; selection remains owned by the original keyboard pointer. */
final class RadialChoiceView extends View {
    private final String[] choices;
    private final RadialSelection ring;
    private final KeyboardPalette palette;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float cellRadius;
    private int selected = -1;
    RadialChoiceView(Context context, String[] choices, RadialSelection ring, float radius) {
        super(context); this.choices = choices; this.ring = ring;
        palette = KeyboardPalette.active(context);
        cellRadius = radius * .31f;
    }
    void highlight(int index) { selected = index; invalidate(); }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        for (int i = 0; i < choices.length; i++) {
            float x = ring.x(i), y = ring.y(i);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(i == selected ? palette.pressed : palette.modifier);
            canvas.drawCircle(x, y, cellRadius, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f);
            paint.setColor(palette.outline);
            canvas.drawCircle(x, y, cellRadius, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(palette.text);
            paint.setTextSize(cellRadius * 1.15f);
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(choices[i], x, y - (paint.ascent() + paint.descent()) / 2, paint);
        }
    }
}
