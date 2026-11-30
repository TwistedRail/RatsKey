package com.ratskey.keyboard;

import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.Keyboard;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

/** The original pointer remains with the keyboard while a non-touchable overlay previews the selection. */
final class ArabicKeyPopup {
    interface Listener {
        void onHold(int pointerId, long downTime, float x, float y);
        void onChoose(String text);
    }

    private final LatinKeyboardView anchor;
    private final Listener listener;
    private final int slop;
    private final Runnable show = this::showChoices;
    private String[] choices;
    private Keyboard.Key pressedKey;
    private int pointerId, selected, anchorSlot, cellWidth, popupLeft, popupTop;
    private long downTime;
    private float downX, downY;
    private PopupWindow window;
    private LinearLayout strip;
    private boolean consume, radial;
    private RadialSelection ring;
    private RadialChoiceView radialView;

    ArabicKeyPopup(LatinKeyboardView anchor, Listener listener) {
        this.anchor = anchor;
        this.listener = listener;
        slop = ViewConfiguration.get(anchor.getContext()).getScaledTouchSlop();
    }

    boolean touch(MotionEvent e, boolean enabled, boolean punctuationEnabled) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            cancel();
            if (enabled || punctuationEnabled) {
                downX = e.getX();
                downY = e.getY();
                Keyboard keyboard = anchor.getKeyboard();
                pressedKey = Utils.point2Key(keyboard, Utils.correctPoint((int) downX, (int) downY, keyboard));
                int code = pressedKey == null ? 0 : pressedKey.codes[0];
                radial = punctuationEnabled && ((!enabled && code == '.') || (enabled && code == '،'));
                if (radial) {
                    choices = enabled ? new String[]{"،", ".", "؟", "!", "'", "\"", ":", "؛", "-"}
                            : new String[]{".", ",", "?", "!", "'", "\"", ":", ";", "-"};
                } else choices = enabled && pressedKey != null ? ArabicAlternates.choices(code) : null;
                if (choices != null) {
                    downTime = e.getDownTime();
                    pointerId = e.getPointerId(0);
                    anchor.postDelayed(show, ViewConfiguration.getLongPressTimeout());
                }
            }
            return false;
        }
        if (consume) {
            if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN) {
                dismiss();
            } else if (window != null && (action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP)) {
                updateSelection(e.getX(), e.getY());
                if (action == MotionEvent.ACTION_UP && selected >= 0) {
                    String value = choices[radial ? selected : indexForSlot(selected)];
                    cancel();
                    listener.onChoose(value);
                    return true;
                }
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) cancel();
            return true;
        }
        if (choices != null && (action != MotionEvent.ACTION_MOVE || moved(e))) cancel();
        return false;
    }

    private boolean moved(MotionEvent e) {
        for (int i = 0; i < e.getHistorySize(); i++) {
            if (Math.hypot(e.getHistoricalX(i) - downX, e.getHistoricalY(i) - downY) > slop) return true;
        }
        return Math.hypot(e.getX() - downX, e.getY() - downY) > slop;
    }

    private int dp(float value) {
        return Math.round(value * anchor.getResources().getDisplayMetrics().density);
    }

    private int indexForSlot(int slot) {
        // Keep the default under the finger and extend toward the roomier side.
        int direction = anchorSlot * 2 < choices.length ? 1 : -1;
        return (choices.length + direction * (slot - anchorSlot)) % choices.length;
    }

    private void showChoices() {
        if (choices == null || !anchor.isAttachedToWindow()) return;
        consume = true;
        listener.onHold(pointerId, downTime, downX, downY);
        int[] location = new int[2];
        anchor.getLocationInWindow(location);
        if (radial) {
            float radius = Math.min(dp(78), Math.min(anchor.getWidth(), anchor.getHeight()) / 2.8f);
            float margin = radius * 1.35f;
            float cx = Math.max(margin, Math.min(anchor.getWidth() - margin, downX));
            float cy = Math.max(margin, Math.min(anchor.getHeight() - margin, downY));
            ring = new RadialSelection(cx, cy, radius, choices.length);
            radialView = new RadialChoiceView(anchor.getContext(), choices, ring, radius);
            window = new PopupWindow(radialView, anchor.getWidth(), anchor.getHeight(), false);
            window.setTouchable(false);
            window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            window.showAtLocation(anchor, Gravity.TOP | Gravity.LEFT, location[0], location[1]);
            updateSelection(downX, downY);
            return;
        }
        int inset = dp(3);
        cellWidth = Math.min(dp(47), (anchor.getWidth() - 2 * inset) / choices.length);
        int width = cellWidth * choices.length;
        int height = dp(54);
        int keyCenter = pressedKey.x + pressedKey.width / 2;
        popupLeft = Math.max(inset, Math.min(anchor.getWidth() - width - inset, keyCenter - width / 2));
        anchorSlot = Math.max(0, Math.min(choices.length - 1, (keyCenter - popupLeft) / cellWidth));
        popupTop = pressedKey.y - height - dp(3);
        strip = new LinearLayout(anchor.getContext());
        strip.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        KeyboardPalette colors = KeyboardPalette.active(anchor.getContext());
        GradientDrawable background = new GradientDrawable();
        background.setColor(colors.modifier);
        background.setCornerRadius(dp(9));
        background.setStroke(dp(1), colors.outline);
        strip.setBackground(background);
        for (int i = 0; i < choices.length; i++) {
            TextView item = new TextView(anchor.getContext());
            item.setText(ArabicAlternates.label(choices[indexForSlot(i)]));
            item.setGravity(Gravity.CENTER);
            item.setTextColor(colors.text);
            item.setTextSize(22);
            strip.addView(item, cellWidth, height);
        }
        selected = -1;
        window = new PopupWindow(strip, width, height, false);
        window.setTouchable(false);
        window.setElevation(dp(5));
        window.showAtLocation(anchor, Gravity.TOP | Gravity.LEFT, location[0] + popupLeft, location[1] + popupTop);
        updateSelection(downX, downY);
    }

    private void updateSelection(float x, float y) {
        if (radial) {
            boolean original = Math.hypot(x - downX, y - downY) <= slop;
            selected = original ? 0 : ring.select(x, y);
            radialView.highlight(selected);
            return;
        }
        int next = (int) ((x - popupLeft) / cellWidth);
        int margin = dp(18);
        boolean inOriginalKey = x >= pressedKey.x && x < pressedKey.x + pressedKey.width
                && y >= pressedKey.y && y < pressedKey.y + pressedKey.height;
        if (inOriginalKey) next = anchorSlot;
        else if (x < popupLeft - margin || x > popupLeft + cellWidth * choices.length + margin
                || y < popupTop - margin || y > downY + dp(40)) next = -1;
        else next = Math.max(0, Math.min(choices.length - 1, next));
        if (next == selected) return;
        if (selected >= 0) strip.getChildAt(selected).setBackground(null);
        selected = next;
        if (next >= 0) {
            GradientDrawable highlight = new GradientDrawable();
            highlight.setCornerRadius(dp(8));
            highlight.setColor(KeyboardPalette.active(anchor.getContext()).pressed);
            strip.getChildAt(next).setBackground(highlight);
        }
    }

    private void dismiss() {
        if (window != null) window.dismiss();
        window = null;
        strip = null;
        radialView = null;
        ring = null;
    }

    void cancel() {
        anchor.removeCallbacks(show);
        dismiss();
        choices = null;
        pressedKey = null;
        consume = false;
        radial = false;
    }
}
