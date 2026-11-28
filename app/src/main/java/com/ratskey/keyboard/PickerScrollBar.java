package com.ratskey.keyboard;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.AbsListView;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.SeekBar;

/** A physical right-hand sibling of the scrollable list, so its entire hit area belongs to the thumb. */
final class PickerScrollBar extends View implements AbsListView.OnScrollListener {
    static View beside(AbsListView list, KeyboardPalette palette) {
        LinearLayout row = new LinearLayout(list.getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        // Keep the scrollbar physically right in RTL without changing the grid's reading order.
        row.setLayoutDirection(LAYOUT_DIRECTION_LTR);
        list.setLayoutDirection(list.getResources().getConfiguration().getLayoutDirection());
        list.setFastScrollEnabled(false);
        list.setVerticalScrollBarEnabled(false);
        row.addView(list, new LinearLayout.LayoutParams(0, -1, 1f));
        PickerScrollBar bar = new PickerScrollBar(list, palette);
        row.addView(bar, new LinearLayout.LayoutParams(bar.dp(48), -1));
        list.setOnScrollListener(bar);
        return row;
    }

    private final AbsListView list;
    private final KeyboardPalette palette;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int margin;
    private float grabOffset;
    private int pointer = MotionEvent.INVALID_POINTER_ID;

    private PickerScrollBar(AbsListView list, KeyboardPalette palette) {
        super(list.getContext());
        this.list = list;
        this.palette = palette;
        this.margin = dp(5);
        setContentDescription(getResources().getString(R.string.picker_scroll_position));
        setFocusable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    private int columns() {
        return list instanceof GridView ? Math.max(1, ((GridView) list).getNumColumns()) : 1;
    }

    private int rows() {
        int cols = columns();
        return (list.getCount() + cols - 1) / cols;
    }

    private int gap() {
        return list instanceof GridView ? ((GridView) list).getVerticalSpacing() : ((ListView) list).getDividerHeight();
    }

    private int pitch() {
        View first = list.getChildAt(0);
        return first == null ? 1 : Math.max(1, first.getHeight() + gap());
    }

    private float visibleRows() {
        return (float) (list.getHeight() - list.getPaddingTop() - list.getPaddingBottom() + gap()) / pitch();
    }

    private boolean scrollable() {
        return list.canScrollList(-1) || list.canScrollList(1);
    }

    private float fraction() {
        if (!list.canScrollList(-1)) return 0f;
        if (!list.canScrollList(1)) return 1f;
        View first = list.getChildAt(0);
        float topRow = list.getFirstVisiblePosition() / columns()
                + (float) (list.getPaddingTop() - first.getTop()) / pitch();
        return clamp(topRow / Math.max(1f, rows() - visibleRows()));
    }

    private float trackHeight() { return Math.max(0, getHeight() - 2 * margin); }

    private float thumbHeight() {
        float track = trackHeight();
        if (!scrollable()) return track;
        return Math.min(track, Math.max(dp(28), track * visibleRows() / Math.max(1, rows())));
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float radius = dp(2);
        paint.setColor(KeyboardPalette.blend(palette.deck, palette.text, .36f));
        canvas.drawRoundRect(cx - radius, margin, cx + radius, margin + trackHeight(), radius, radius, paint);
        float thumb = thumbHeight();
        float top = margin + fraction() * (trackHeight() - thumb);
        float half = isPressed() || isFocused() ? dp(6) : dp(4);
        paint.setColor(scrollable() ? palette.accent : KeyboardPalette.blend(palette.deck, palette.text, .5f));
        canvas.drawRoundRect(cx - half, top, cx + half, top + thumb, half, half, paint);
    }

    private void seek(float progress) {
        if (!scrollable()) return;
        float f = clamp(progress);
        int last = list.getCount() - 1;
        int row = Math.round(f * Math.max(0f, rows() - visibleRows()));
        // Selecting the last item lets GridView pin its partially filled last row to the bottom.
        list.setSelection(f == 1f ? last : Math.min(last, row * columns()));
        invalidate();
    }

    private void seekAt(float y) {
        float travel = trackHeight() - thumbHeight();
        if (travel > 0) seek((y - margin - grabOffset) / travel);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pointer = event.getPointerId(0);
                float thumb = thumbHeight();
                float inside = event.getY() - margin - fraction() * (trackHeight() - thumb);
                grabOffset = inside >= 0 && inside <= thumb ? inside : thumb / 2f;
                setPressed(true);
                getParent().requestDisallowInterceptTouchEvent(true);
                seekAt(event.getY());
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                int i = event.findPointerIndex(pointer);
                if (i >= 0) seekAt(event.getY(i));
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                if (event.getPointerId(event.getActionIndex()) != pointer) return true;
                // End this drag when its initiating finger lifts.
                break;
            case MotionEvent.ACTION_UP:
                if (pointer != MotionEvent.INVALID_POINTER_ID) {
                    seekAt(event.getY());
                    performClick();
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                break;
            default:
                return true;
        }
        pointer = MotionEvent.INVALID_POINTER_ID;
        setPressed(false);
        getParent().requestDisallowInterceptTouchEvent(false);
        invalidate();
        return true;
    }

    @Override public boolean performClick() { super.performClick(); return true; }

    private boolean page(boolean forward) {
        if (!list.canScrollList(forward ? 1 : -1)) return false;
        float page = Math.max(1f, visibleRows() - 1f) / Math.max(1f, rows() - visibleRows());
        seek(fraction() + (forward ? page : -page));
        return true;
    }

    @Override public boolean onKeyDown(int key, KeyEvent event) {
        switch (key) {
            case KeyEvent.KEYCODE_DPAD_DOWN: case KeyEvent.KEYCODE_PAGE_DOWN: return page(true);
            case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_PAGE_UP: return page(false);
            case KeyEvent.KEYCODE_MOVE_HOME: seek(0f); return true;
            case KeyEvent.KEYCODE_MOVE_END: seek(1f); return true;
            default: return super.onKeyDown(key, event);
        }
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo node) {
        super.onInitializeAccessibilityNodeInfo(node);
        node.setClassName(SeekBar.class.getName());
        node.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_PERCENT, 0f, 1f, fraction()));
        node.setScrollable(scrollable());
        if (list.canScrollList(1)) node.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        if (list.canScrollList(-1)) node.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
        if (Build.VERSION.SDK_INT >= 24 && scrollable()) node.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS);
    }

    @Override public boolean performAccessibilityAction(int action, Bundle args) {
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) return page(true);
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) return page(false);
        if (Build.VERSION.SDK_INT >= 24 && action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId()
                && args != null && args.containsKey(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE) && scrollable()) {
            float value = args.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE);
            if (Float.isNaN(value)) return false;
            seek(value);
            return true;
        }
        return super.performAccessibilityAction(action, args);
    }

    @Override public void onScroll(AbsListView view, int first, int visible, int total) { invalidate(); }
    @Override public void onScrollStateChanged(AbsListView view, int state) { invalidate(); }
    private float clamp(float value) { return Math.max(0f, Math.min(1f, value)); }
    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
