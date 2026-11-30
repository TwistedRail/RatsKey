package com.ratskey.keyboard;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.text.TextUtils;

/** The search toolbar owns only display and explicit result selection. */
final class PickerSearchBar extends LinearLayout {
    private final KeyboardPalette palette;
    private final TextView query;
    private final LinearLayout results;
    private final HorizontalScrollView scroll;
    PickerSearchBar(Context context, KeyboardPalette palette, String hint, Runnable close) {
        super(context); this.palette = palette;
        setGravity(Gravity.CENTER_VERTICAL); setBackground(GradientPaint.background(palette.deck,palette.deckGradient));
        setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        ImageButton keyboard = new ImageButton(context);
        keyboard.setImageResource(R.drawable.km_picker_keyboard);
        keyboard.setColorFilter(palette.accent); keyboard.setBackgroundTintList(null); keyboard.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        keyboard.setContentDescription("Cancel search and return to keyboard");
        keyboard.setOnClickListener(v -> close.run());
        addView(keyboard, new LayoutParams(dp(42), -1));
        query = new TextView(context);
        query.setTextSize(14); query.setSingleLine(true); query.setGravity(Gravity.CENTER_VERTICAL);
        query.setEllipsize(TextUtils.TruncateAt.START); query.setTextColor(palette.text);
        query.setHintTextColor(palette.accent); query.setHint(hint);
        addView(query, new LayoutParams(dp(96), -1));
        scroll = new HorizontalScrollView(context); scroll.setHorizontalScrollBarEnabled(false);
        results = new LinearLayout(context); results.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(results); addView(scroll, new LayoutParams(0, -1, 1));
    }
    void query(String text) { query.setText(text); }
    void clearResults() { results.removeAllViews(); scroll.scrollTo(0, 0); }
    TextView result(String glyph, String description, Runnable select) {
        TextView tile = new TextView(getContext()); tile.setText(glyph); tile.setTextColor(palette.text);
        tile.setTextSize(24); tile.setGravity(Gravity.CENTER); tile.setContentDescription(description);
        tile.setOnClickListener(v -> select.run()); results.addView(tile, new LayoutParams(dp(42), -1));
        return tile;
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
