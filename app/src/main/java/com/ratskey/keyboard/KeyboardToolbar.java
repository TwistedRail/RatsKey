package com.ratskey.keyboard;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;

/** Independent editing controls above the gesture surface. */
final class KeyboardToolbar extends LinearLayout {
    interface Actions {
        void onOpenPicker();
        void onCopy();
        void onPaste();
    }

    private final KeyboardPalette palette;

    KeyboardToolbar(Context context, Actions actions) {
        super(context);
        palette = KeyboardPalette.active(context);
        setLayoutDirection(getResources().getConfiguration().getLayoutDirection());
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setBackground(GradientPaint.background(palette.deck,palette.deckGradient));
        addTool(R.string.km_tools_emoji, R.drawable.km_tools_emoji, actions::onOpenPicker);
        addTool(R.string.km_tools_copy, R.drawable.km_tools_copy, actions::onCopy);
        addTool(R.string.km_tools_paste, R.drawable.km_tools_paste, actions::onPaste);
    }

    private void addTool(int title, int icon, Runnable action) {
        String label = getResources().getString(title);
        // At large font sizes use the icon affordance with its full accessible name.
        float availableDp = getResources().getConfiguration().screenWidthDp;
        float fontScale = getResources().getConfiguration().fontScale;
        View control;
        if (availableDp > 0 && availableDp / fontScale < 300) {
            control = iconButton(icon, label);
        } else {
            Button button = new Button(getContext());
            button.setText(label);
            button.setTextColor(palette.text);
            button.setTextSize(14);
            button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            button.setAllCaps(false);
            button.setSingleLine();
            button.setEllipsize(TextUtils.TruncateAt.END);
            Drawable glyph = getContext().getDrawable(icon).mutate();
            glyph.setTint(palette.accent);
            button.setCompoundDrawablesRelativeWithIntrinsicBounds(glyph, null, null, null);
            button.setCompoundDrawablePadding(dp(4));
            button.setGravity(Gravity.CENTER);
            decorate(button);
            button.setPaddingRelative(dp(10), 0, dp(8), 0);
            control = button;
        }
        control.setOnClickListener(v -> action.run());
        addView(control, new LayoutParams(0, dp(48), 1f));
    }

    private ImageButton iconButton(int icon, String label) {
        ImageButton button = new ImageButton(getContext());
        button.setImageResource(icon);
        button.setColorFilter(palette.accent);
        button.setContentDescription(label);
        if (Build.VERSION.SDK_INT >= 26) button.setTooltipText(label);
        decorate(button);
        return button;
    }

    private void decorate(View view) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xffffffff);
        mask.setCornerRadius(dp(10));
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(palette.pressed), null, mask));
        view.setMinimumHeight(0);
        view.setMinimumWidth(0);
        view.setPadding(0, 0, 0, 0);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
