package com.ratskey.keyboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.RectF;
import android.inputmethodservice.Keyboard;
import android.inputmethodservice.KeyboardView;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/* JADX INFO: loaded from: classes.dex */
public class LatinKeyboardView extends KeyboardView {
    private Rect mClip;
    private int[] mColors;
    private WeakReference<Context> mContext;
    private int[] dotSweepLabels;
    private int dotSweepSelection = 46;
    boolean isDotSweepDrawn() { return mDotSweepDraw; }
    void setDotSweepLabels(int[] values) { dotSweepLabels = values; dotSweepSelection = values[5]; invalidate(); }
    void setDotSweepSelection(int code) { dotSweepSelection = code; invalidate(); }
    private Bitmap mDotSweepBitmap;
    private boolean mDotSweepDraw;
    private int mDotSweepId;
    private Paint mPaint1;
    private long mPointerDown;
    private int mPointerId;
    private Map<Integer, Integer> mPointerIds;
    private ArrayList<ArrayList<Float>> mPointers;
    private boolean mShowTraces;
    private int mTipKeyCode;
    private Bitmap mTipMarkerBitmap;
    private boolean mTipMarkerDraw;
    private LinearLayout mTipView;
    private Set<Integer> mTracedIndexes;
    private boolean mUpdateKeys;

    public LatinKeyboardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.mDotSweepDraw = false;
        this.mTipMarkerDraw = true;
        this.mTipKeyCode = 0;
        this.mTipView = null;
        this.mClip = null;
        this.mPointerId = -1;
        this.mColors = new int[]{-3137504, -10461008, -14626784, -3092448, -6250336};
        this.mPointerIds = new HashMap();
        this.mPointers = new ArrayList<>();
        this.mTracedIndexes = new HashSet();
        this.mShowTraces = true;
        this.mUpdateKeys = true;
        this.mContext = new WeakReference<>(context);
        createPaints();
    }

    public LatinKeyboardView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        this.mDotSweepDraw = false;
        this.mTipMarkerDraw = true;
        this.mTipKeyCode = 0;
        this.mTipView = null;
        this.mClip = null;
        this.mPointerId = -1;
        this.mColors = new int[]{-3137504, -10461008, -14626784, -3092448, -6250336};
        this.mPointerIds = new HashMap();
        this.mPointers = new ArrayList<>();
        this.mTracedIndexes = new HashSet();
        this.mShowTraces = true;
        this.mUpdateKeys = true;
        this.mContext = new WeakReference<>(context);
        createPaints();
    }

    private void createPaints() {
        this.mPaint1 = new Paint();
        this.mPaint1.setAntiAlias(true);
        this.mPaint1.setStrokeWidth(3.0f);
        this.mPaint1.setStyle(Paint.Style.STROKE);
        this.mPaint1.setAlpha(170);
    }

    private int arabicHintColor;

    void cancelHeldKey(long downTime, float x, float y) {
        MotionEvent cancel = MotionEvent.obtain(downTime, android.os.SystemClock.uptimeMillis(),
                MotionEvent.ACTION_CANCEL, x, y, 0);
        super.onTouchEvent(cancel);
        cancel.recycle();
        mPointerId = -1;
        clearTraces();
    }

    @Override
    public void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawKeyboardOverlays(canvas);
    }

    protected final void drawKeyboardOverlays(Canvas canvas) {
        if (getKeyboard() instanceof LatinKeyboard && ((LatinKeyboard) getKeyboard()).isArabicLetterLayout()) {
            ArabicAlternates.drawHints(canvas, getKeyboard(), arabicHintColor, getResources().getDisplayMetrics().density);
        }
        for (int j = 0; j < this.mPointers.size(); j++) {
            boolean done = !this.mPointerIds.containsValue(Integer.valueOf(j));
            boolean traced = this.mTracedIndexes.contains(Integer.valueOf(j));
            if (this.mShowTraces || !done) {
                ArrayList<Float> points = this.mPointers.get(j);
                float[] points0 = new float[points.size()];
                for (int i = 0; i < points.size(); i++) {
                    points0[i] = points.get(i).floatValue();
                }
                this.mPaint1.setColor(this.mColors[j % this.mColors.length]);
                if (traced) {
                    canvas.drawCircle(points0[0], points0[1], 2.0f, this.mPaint1);
                    canvas.drawLines(points0, this.mPaint1);
                    canvas.drawCircle(points0[points0.length - 2], points0[points0.length - 1], 2.0f, this.mPaint1);
                }
                if (!done) {
                    canvas.drawCircle(points0[points0.length - 2], points0[points0.length - 1], 2.0f, this.mPaint1);
                    canvas.drawCircle(points0[points0.length - 2], points0[points0.length - 1], 55.0f, this.mPaint1);
                }
            }
        }
        if (this.mClip == null || this.mClip.right == 0) {
            this.mClip = canvas.getClipBounds();
        }
        if (this.mTipView != null) {
            drawTip(canvas);
        }
        if (this.mDotSweepDraw) {
            drawDotSweep(canvas);
        }
    }

    @Override // android.inputmethodservice.KeyboardView
    public void setKeyboard(Keyboard keyboard) {
        super.setKeyboard(keyboard);
        arabicHintColor = KeyboardPalette.active(getContext()).text;
        this.mClip = null;
    }

    public void toggleMarker() {
        this.mTipMarkerDraw = !this.mTipMarkerDraw;
        invalidate();
    }

    public void setDrawTip(LinearLayout tip, int keyCode) {
        this.mTipKeyCode = keyCode;
        this.mTipView = tip;
        invalidate();
    }

    public void setDrawDotSweep(int id) {
        boolean draw = id >= 0;
        if (this.mDotSweepId != id && draw) {
            this.mDotSweepId = id;
            this.mDotSweepBitmap = null;
        }
        if (this.mDotSweepDraw != draw) {
            this.mDotSweepDraw = draw;
            invalidate();
        }
    }

    private void drawTip(Canvas canvas) {
        if (this.mTipMarkerBitmap == null) {
            Context context = Utils.getContext(this.mContext);
            if (context != null) {
                this.mTipMarkerBitmap = BitmapFactory.decodeResource(context.getResources(), R.drawable.marker);
            } else {
                return;
            }
        }
        int cw = this.mClip.right > 0 ? this.mClip.right : canvas.getWidth();
        int ch = this.mClip.bottom > 0 ? this.mClip.bottom : canvas.getHeight();
        int width = Math.min((cw * 2) / 3, 400);
        this.mTipView.setLayoutParams(new LinearLayout.LayoutParams(width, -2));
        this.mTipView.measure(View.MeasureSpec.makeMeasureSpec(this.mTipView.getLayoutParams().width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(this.mTipView.getLayoutParams().height, View.MeasureSpec.UNSPECIFIED));
        this.mTipView.layout(0, 0, this.mTipView.getMeasuredWidth(), this.mTipView.getMeasuredHeight());
        float l = ((cw - this.mTipView.getMeasuredWidth()) / 2) + this.mClip.left;
        float t = ((ch - this.mTipView.getMeasuredHeight()) / 3) + this.mClip.top;
        float r = l + this.mTipView.getMeasuredWidth();
        float b = t + this.mTipView.getMeasuredHeight();
        canvas.save();
        canvas.clipRect(l, t, r, b);
        canvas.translate(l, t);
        this.mTipView.draw(canvas);
        canvas.restore();
        if (this.mTipMarkerDraw) {
            int width2 = cw / 10;
            int height = ch / 4;
            int width3 = Math.min(width2, height);
            Keyboard.Key key = getKey(this.mTipKeyCode);
            if (key != null) {
                float left = key.x + ((key.width - width3) / 2);
                float right = key.x + ((key.width + width3) / 2);
                float top = key.y + ((key.height - width3) / 2);
                float bottom = key.y + ((key.height + width3) / 2);
                RectF dst = new RectF(left, top, right, bottom);
                Paint paint = new Paint();
                paint.setFilterBitmap(true);
                canvas.drawBitmap(this.mTipMarkerBitmap, (Rect) null, dst, paint);
            }
        }
    }

    private Keyboard.Key getKey(int code) {
        Keyboard keyboard = getKeyboard();
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key.codes.length > 0 && key.codes[0] == code) {
                return key;
            }
        }
        return null;
    }

    private void drawDotSweep(Canvas canvas) {
        if (dotSweepLabels == null) return;
        Keyboard.Key period = null;
        for (Keyboard.Key key : getKeyboard().getKeys()) {
            if (key.codes != null && key.codes.length > 0 && key.codes[0] == 46) { period = key; break; }
        }
        if (period == null) return;
        float density = getResources().getDisplayMetrics().density;
        float radius = Math.min(62 * density, Math.min(getWidth(), getHeight()) / 3f);
        float cell = radius * .28f;
        float cx = Math.max(radius + cell, Math.min(getWidth() - radius - cell, period.x + period.width / 2f));
        float cy = Math.max(radius + cell, Math.min(getHeight() - cell, period.y + period.height / 2f));
        KeyboardPalette palette = KeyboardPalette.active(getContext());
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i = 0; i < dotSweepLabels.length; i++) {
            double a = Math.PI + i * Math.PI / 4;
            float x = i == 5 ? cx : cx + radius * (float)Math.cos(a);
            float y = i == 5 ? cy : cy + radius * (float)Math.sin(a);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(dotSweepLabels[i] == dotSweepSelection ? palette.pressed : palette.modifier);
            canvas.drawCircle(x, y, cell, paint);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(density); paint.setColor(palette.outline);
            canvas.drawCircle(x, y, cell, paint);
            paint.setStyle(Paint.Style.FILL); paint.setColor(palette.text); paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(cell * 1.35f);
            canvas.drawText(new String(Character.toChars(dotSweepLabels[i])), x, y - (paint.ascent()+paint.descent())/2, paint);
        }
    }

    private void tracePointer(int index, float x, float y) {
        ArrayList<Float> points = this.mPointers.get(index);
        PointF p = Utils.correctPoint(x, y, getKeyboard());
        float x0 = p.x;
        float y0 = p.y;
        if (points.size() >= 4) {
            x0 = points.get(points.size() - 2).floatValue();
            y0 = points.get(points.size() - 1).floatValue();
            points.add(Float.valueOf(x0));
            points.add(Float.valueOf(y0));
        }
        points.add(Float.valueOf(p.x));
        points.add(Float.valueOf(p.y));
        int l = (int) Math.min(x0, p.x);
        int r = (int) Math.max(x0, p.x);
        int t = (int) Math.min(y0, p.y);
        int b = (int) Math.max(y0, p.y);
        invalidate(l - 1, t - 1, r + 1, b + 1);
    }

    private void invalidatePoint(int index, int radius) {
        ArrayList<Float> points = this.mPointers.get(index);
        if (points.size() >= 2) {
            int x = (int) points.get(points.size() - 2).floatValue();
            int y = (int) points.get(points.size() - 1).floatValue();
            invalidate(x - radius, y - radius, x + radius, y + radius);
        }
    }

    @Override // android.inputmethodservice.KeyboardView, android.view.View
    public boolean onTouchEvent(MotionEvent me) {
        int index;
        trackPointers(me);
        switch (me.getActionMasked()) {
            case 0:
                this.mPointerId = me.getPointerId(0);
                this.mPointerDown = me.getEventTime();
                return super.onTouchEvent(me);
            case 1:
                if (this.mPointerId != me.getPointerId(0)) {
                    return true;
                }
                this.mPointerId = -1;
                return super.onTouchEvent(me);
            case 2:
                if (!this.mUpdateKeys || (index = Utils.getPointerIndex(me, this.mPointerId)) < 0) {
                    return true;
                }
                return modifyOnTouchEvent(me, index, 2, this.mPointerDown);
            case 3:
                int index2 = Utils.getPointerIndex(me, this.mPointerId);
                if (index2 != me.getActionIndex()) {
                    return true;
                }
                this.mPointerId = -1;
                return modifyOnTouchEvent(me, index2, 3, this.mPointerDown);
            case 4:
            default:
                return true;
            case 5:
                int index3 = Utils.getPointerIndex(me, this.mPointerId);
                if (index3 >= 0) {
                    modifyOnTouchEvent(me, index3, 1, this.mPointerDown);
                }
                int index4 = me.getActionIndex();
                this.mPointerId = me.getPointerId(index4);
                this.mPointerDown = me.getEventTime();
                return modifyOnTouchEvent(me, index4, 0, this.mPointerDown);
            case 6:
                int index5 = Utils.getPointerIndex(me, this.mPointerId);
                if (index5 != me.getActionIndex()) {
                    return true;
                }
                this.mPointerId = -1;
                return modifyOnTouchEvent(me, index5, 1, this.mPointerDown);
        }
    }

    private void trackPointers(MotionEvent me) {
        int aindex = me.getActionIndex();
        int action = me.getActionMasked();
        if (action == 0 || action == 5) {
            int id = me.getPointerId(aindex);
            this.mPointers.add(new ArrayList<>());
            this.mPointerIds.put(Integer.valueOf(id), Integer.valueOf(this.mPointers.size() - 1));
            int code = Utils.getModifierCode(getKeyboard(), me.getX(aindex), me.getY(aindex));
            if (code == -1000000 && this.mShowTraces) {
                this.mTracedIndexes.add(Integer.valueOf(this.mPointers.size() - 1));
            }
        }
        for (int j = 0; j < me.getPointerCount(); j++) {
            int id2 = me.getPointerId(j);
            if (this.mPointerIds.containsKey(Integer.valueOf(id2))) {
                int index = this.mPointerIds.get(Integer.valueOf(id2)).intValue();
                invalidatePoint(index, 60);
                for (int i = 0; i < me.getHistorySize(); i++) {
                    tracePointer(index, me.getHistoricalX(j, i), me.getHistoricalY(j, i));
                }
                tracePointer(index, me.getX(j), me.getY(j));
                invalidatePoint(index, 60);
            }
        }
        if (action == 1 || action == 6 || action == 3) {
            int id3 = me.getPointerId(aindex);
            if (this.mPointerIds.containsKey(Integer.valueOf(id3))) {
                int index2 = this.mPointerIds.get(Integer.valueOf(id3)).intValue();
                int code2 = Utils.getModifierCode(getKeyboard(), me.getX(aindex), me.getY(aindex));
                if (code2 == -1000000 && this.mShowTraces && !this.mTracedIndexes.contains(Integer.valueOf(index2))) {
                    this.mTracedIndexes.add(Integer.valueOf(index2));
                    ArrayList<Float> points = this.mPointers.get(index2);
                    while (points.size() > 2) {
                        points.remove(0);
                    }
                }
                this.mPointerIds.remove(Integer.valueOf(id3));
                invalidate();
            }
        }
    }

    public boolean modifyOnTouchEvent(MotionEvent me, int index, int action, long pointerDown) {
        MotionEvent vme = MotionEvent.obtain(pointerDown, me.getEventTime(), action, me.getX(index), me.getY(index), me.getMetaState());
        boolean res = super.onTouchEvent(vme);
        vme.recycle();
        return res;
    }

    public void showTraces(boolean show) {
        this.mShowTraces = show;
    }

    public void updateKeys(boolean update) {
        this.mUpdateKeys = update;
    }

    @Override // android.inputmethodservice.KeyboardView
    public void closing() {
        super.closing();
        clearTraces();
    }

    public void clearTraces() {
        this.mTracedIndexes.clear();
        this.mPointerIds.clear();
        this.mPointers.clear();
        invalidate();
    }
}
