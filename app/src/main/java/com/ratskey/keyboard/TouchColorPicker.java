package com.ratskey.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** HSV stays independent of RGB so dragging through black or white preserves the chosen hue. */
final class TouchColorPicker extends LinearLayout {
    interface Listener { void onColor(int color); }
    private final float[] hsv = new float[3];
    private final Listener listener;
    private final Plane plane;
    private final SeekBar[] sliders = new SeekBar[3];
    private final TextView[] labels = new TextView[3];
    private final int[] names = {R.string.theme_color_hue_label, R.string.theme_color_sat_label, R.string.theme_color_value_label};
    private boolean updating;

    TouchColorPicker(SettingsScreen screen, int color, Listener listener) {
        super(screen.activity);
        this.listener = listener;
        setOrientation(VERTICAL);
        setPadding(screen.dp(12), screen.dp(12), screen.dp(12), screen.dp(4));
        plane = new Plane(getContext());
        plane.setId(R.id.theme_color_plane);
        // Each dimension has an equivalent individually labeled, keyboard-accessible native slider below.
        plane.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(plane, new LayoutParams(-1, screen.dp(112)));
        int[] ids = {R.id.theme_color_hue, R.id.theme_color_saturation, R.id.theme_color_brightness};
        for (int i = 0; i < sliders.length; i++) {
            final int index = i;
            TextView label = screen.text("", 14, SettingsScreen.INK);
            label.setLabelFor(ids[i]);
            label.setPadding(screen.dp(4), screen.dp(4), 0, 0);
            labels[i] = label;
            addView(label);
            SeekBar slider = new SeekBar(getContext());
            slider.setId(ids[i]);
            slider.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            slider.setSaveEnabled(false);
            slider.setMax(i == 0 ? 359 : 100);
            slider.setKeyProgressIncrement(1);
            slider.setContentDescription(getResources().getString(names[i]));
            slider.setBackground(null);
            slider.setSplitTrack(false);
            if (i == 0) {
                GradientDrawable rainbow = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[]{Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED});
                rainbow.setCornerRadius(screen.dp(8));
                slider.setProgressTintList(null);
                slider.setProgressBackgroundTintList(null);
                slider.setProgressDrawable(rainbow);
            }
            sliders[i] = slider;
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onStartTrackingTouch(SeekBar bar) {}
                public void onStopTrackingTouch(SeekBar bar) {}
                public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                    if (!fromUser || updating) return;
                    hsv[index] = index == 0 ? progress : progress / 100f;
                    update(true);
                }
            });
            addView(slider, new LayoutParams(-1, screen.dp(48)));
        }
        setColor(color);
    }

    void setColor(int color) {
        Color.colorToHSV(color, hsv);
        update(false);
    }

    float[] values() { return hsv.clone(); }

    void restore(float[] values) {
        if (values == null || values.length != 3) return;
        System.arraycopy(values, 0, hsv, 0, 3);
        update(false);
    }

    private void update(boolean publish) {
        updating = true;
        for (int i = 0; i < sliders.length; i++) {
            int value = Math.round(i == 0 ? hsv[0] : hsv[i] * 100);
            String display = i == 0 ? value + "°" : value + "%";
            labels[i].setText(getResources().getString(names[i]) + "   " + display);
            sliders[i].setProgress(value);
            if (Build.VERSION.SDK_INT >= 30) sliders[i].setStateDescription(display);
        }
        updating = false;
        plane.invalidate();
        if (publish) listener.onColor(Color.HSVToColor(hsv));
    }

    private final class Plane extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path();
        private Shader saturation, brightness;
        private float cachedHue = Float.NaN;
        private final float dp;

        Plane(Context c) {
            super(c);
            dp = c.getResources().getDisplayMetrics().density;
            setClickable(true);
        }

        @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            if (w <= 0 || h <= 0) return;
            cachedHue = Float.NaN;
            brightness = new LinearGradient(0, 0, 0, h, Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP);
            clip.reset();
            clip.addRoundRect(0, 0, w, h, 8 * dp, 8 * dp, Path.Direction.CW);
        }

        @Override protected void onDraw(Canvas c) {
            if (Float.compare(cachedHue, hsv[0]) != 0) {
                int hue = Color.HSVToColor(new float[]{hsv[0], 1, 1});
                saturation = new LinearGradient(0, 0, getWidth(), 0, Color.WHITE, hue, Shader.TileMode.CLAMP);
                cachedHue = hsv[0];
            }
            c.save();
            c.clipPath(clip);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            paint.setShader(saturation);
            c.drawRect(0, 0, getWidth(), getHeight(), paint);
            paint.setShader(brightness);
            c.drawRect(0, 0, getWidth(), getHeight(), paint);
            paint.setShader(null);
            float x = hsv[1] * getWidth(), y = (1 - hsv[2]) * getHeight();
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3 * dp);
            paint.setColor(Color.BLACK);
            c.drawCircle(x, y, 8 * dp, paint);
            paint.setStrokeWidth(1.5f * dp);
            paint.setColor(Color.WHITE);
            c.drawCircle(x, y, 8 * dp, paint);
            c.restore();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    break;
                case MotionEvent.ACTION_MOVE:
                    break;
                case MotionEvent.ACTION_UP:
                    getParent().requestDisallowInterceptTouchEvent(false);
                    performClick();
                    break;
                case MotionEvent.ACTION_CANCEL:
                    getParent().requestDisallowInterceptTouchEvent(false);
                    return true;
                default:
                    return false;
            }
            hsv[1] = Math.max(0, Math.min(1, e.getX() / Math.max(1, getWidth())));
            hsv[2] = 1 - Math.max(0, Math.min(1, e.getY() / Math.max(1, getHeight())));
            update(true);
            return true;
        }

        @Override public boolean performClick() {
            super.performClick();
            return true;
        }
    }
}
