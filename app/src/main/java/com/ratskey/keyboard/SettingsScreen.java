package com.ratskey.keyboard;

import android.app.Activity;
import android.graphics.drawable.StateListDrawable;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;

import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Common insets, navigation and list styling for the keyboard's settings activities. */
final class SettingsScreen {
    static final int PAGE = 0xff13151a, SURFACE = 0xff24272e, INK = 0xfff7f8fb,
            SECONDARY = 0xffb9c0cf, ACCENT = 0xffa9c7ff;
    final Activity activity;
    final LinearLayout root;
    final LinearLayout body;
    private LinearLayout group;

    SettingsScreen(Activity activity, int title, boolean back) {
        this.activity = activity;
        root = column();
        root.setBackgroundColor(PAGE);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        activity.setContentView(root);
        LinearLayout bar = new LinearLayout(activity);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(back ? 4 : 20), dp(2), dp(16), dp(2));
        if (back) {
            ImageButton arrow = new ImageButton(activity);
            arrow.setImageResource(R.drawable.settings_back);
            arrow.setBackground(buttonSurface(PAGE, 24));
            arrow.setContentDescription(activity.getString(R.string.settings_back));
            arrow.setOnClickListener(v -> activity.finish());
            bar.addView(arrow, new LinearLayout.LayoutParams(dp(48), dp(48)));
        }
        TextView heading = text(activity.getText(title), 24, INK);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        bar.addView(heading);
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        body = column();
        body.setPadding(dp(16), 0, dp(16), dp(16));
    }

    void scrollBody() {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    LinearLayout column() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    int dp(int units) {
        return Math.round(activity.getResources().getDisplayMetrics().density * units);
    }

    TextView text(CharSequence value, int sp, int color) {
        TextView v = new TextView(activity);
        v.setText(value);
        v.setTextSize(sp);
        v.setTextColor(color);
        return v;
    }

    GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    StateListDrawable buttonSurface(int base, int radius) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, shape(KeyboardPalette.blend(base, INK, .12f), radius));
        GradientDrawable focused = shape(base, radius);
        focused.setStroke(dp(2), ACCENT);
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        states.addState(new int[0], shape(base, radius));
        return states;
    }

    void section(int name) {
        if (name != 0) {
            TextView heading = text(activity.getText(name), 14, ACCENT);
            heading.setPadding(dp(10), dp(16), dp(10), dp(6));
            heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            if (android.os.Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
            body.addView(heading);
        }
        group = column();
        group.setBackground(shape(SURFACE, 16));
        group.setClipToOutline(true);
        body.addView(group);
    }

    void addToGroup(View v) {
        group.addView(v);
    }

    LinearLayout row(CharSequence title, CharSequence summary, View trailing, Runnable action) {
        LinearLayout row = new LinearLayout(activity);
        row.setMinimumHeight(dp(56));
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(8), dp(12), dp(8));
        LinearLayout labels = column();
        labels.addView(text(title, 17, INK));
        if (summary != null && summary.length() != 0) labels.addView(text(summary, 14, SECONDARY));
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        if (trailing == null && action != null) {
            TextView arrow = text(activity.getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL
                    ? "‹" : "›", 25, SECONDARY);
            arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            trailing = arrow;
        }
        if (trailing != null) {
            if (trailing.getLayoutParams() == null) trailing.setLayoutParams(new LinearLayout.LayoutParams(-2, -2));
            row.addView(trailing);
        }
        if (action != null) {
            row.setBackground(buttonSurface(SURFACE, 8));
            row.setFocusable(true);
            row.setOnClickListener(v -> action.run());
        }
        group.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    void toggle(int id, CharSequence title, CharSequence summary, boolean selected,
                boolean enabled, android.widget.CompoundButton.OnCheckedChangeListener listener) {
        android.widget.Switch toggle = new android.widget.Switch(activity);
        toggle.setChecked(selected);
        toggle.setEnabled(enabled);
        toggle.setBackground(buttonSurface(SURFACE, 12));
        toggle.setContentDescription(title);
        toggle.setOnCheckedChangeListener(listener);
        // Only the switch is exposed to accessibility; the full row remains a tap target.
        LinearLayout row = row(title, summary, toggle, enabled ? toggle::toggle : null);
        row.setFocusable(false);
        row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.getChildAt(0).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        toggle.setContentDescription(summary == null ? title : title + ". " + summary);
        toggle.setId(id);
    }
}
