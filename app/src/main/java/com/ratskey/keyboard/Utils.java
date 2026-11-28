package com.ratskey.keyboard;

import android.app.Activity;
import android.content.Context;
import android.graphics.Point;
import android.graphics.PointF;
import android.inputmethodservice.Keyboard;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.RelativeLayout;
import java.lang.ref.WeakReference;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public class Utils {
    public static final int NO_CODE = -1000000;

    public static <T> T getLast(List<T> list) {
        if (list.size() == 0) {
            return null;
        }
        return list.get(list.size() - 1);
    }

    public static int countTrueValues(boolean[] table) {
        int n = 0;
        for (boolean f : table) {
            if (f) {
                n++;
            }
        }
        return n;
    }

    public static char[] compact(char[] array, int length) {
        if (length != array.length) {
            char[] compact = new char[length];
            System.arraycopy(array, 0, compact, 0, length);
            return compact;
        }
        return array;
    }

    public static byte[] compact(byte[] array, int length) {
        if (length != array.length) {
            byte[] compact = new byte[length];
            System.arraycopy(array, 0, compact, 0, length);
            return compact;
        }
        return array;
    }

    public static int[] compact(int[] array, int length) {
        if (length != array.length) {
            int[] compact = new int[length];
            System.arraycopy(array, 0, compact, 0, length);
            return compact;
        }
        return array;
    }

    public static PointF correctPoint(float x, float y, Keyboard keyboard) {
        Keyboard.Key key = keyboard.getKeys().get(0);
        PointF p0 = new PointF(x, y);
        p0.y -= key.height / 5;
        p0.y = Math.max(0.0f, Math.min(keyboard.getHeight() - 1, p0.y));
        return p0;
    }

    public static Point correctPoint(int x, int y, Keyboard keyboard) {
        Keyboard.Key key = keyboard.getKeys().get(0);
        Point p0 = new Point(x, y);
        p0.y -= key.height / 5;
        p0.y = Math.max(0, p0.y);
        return p0;
    }

    public static String getword(char[] str, int start, int end) {
        String word = new String();
        for (int start2 = start; start2 < end; start2++) {
            word = String.valueOf(word) + str[start2];
        }
        return word;
    }

    public static Keyboard.Key point2Key(Keyboard keyboard, Point p) {
        for (Keyboard.Key key : keyboard.getKeys()) {
            if (key.isInside(p.x, p.y)) {
                return key;
            }
        }
        Keyboard.Key k0 = null;
        float distance = 1.0E9f;
        for (Keyboard.Key key2 : keyboard.getKeys()) {
            int dx = (key2.x + (key2.width / 2)) - p.x;
            int dy = (key2.y + (key2.height / 2)) - p.y;
            float d = (dx * dx) + (dy * dy);
            if (d < distance) {
                distance = d;
                k0 = key2;
            }
        }
        return k0;
    }

    public static int getModifierCode(Keyboard keyboard, float x, float y) {
        Point xy = correctPoint((int) x, (int) y, keyboard);
        Keyboard.Key key = point2Key(keyboard, xy);
        if (key == null || !key.modifier) {
            return -1000000;
        }
        return key.codes[0];
    }

    public int[] createNormalTable(Keyboard keyboard) {
        int[] table = new int[65536];
        for (int i = 0; i < table.length; i++) {
            table[i] = 0;
        }
        List<Keyboard.Key> keys = keyboard.getKeys();
        for (Keyboard.Key key : keys) {
            if (key.codes.length > 0) {
                int to = key.codes[0];
                for (int j = 1; j < key.codes.length; j++) {
                    int from = key.codes[j];
                    table[from] = to;
                }
            }
        }
        return table;
    }

    public static float distance(Point p0, Point p1) {
        int dx = p1.x - p0.x;
        int dy = p1.y - p0.y;
        return (float) Math.sqrt((dx * dx) + (dy * dy));
    }

    public static float distanceFromKey(Keyboard.Key k, Point a, Point b) {
        float max = Math.max(k.width, k.height);
        float normal = ((max - k.width) / 3.0f) + k.width;
        PointF a0 = new PointF(a.x / normal, a.y / k.height);
        PointF b0 = new PointF(b.x / normal, b.y / k.height);
        PointF k0 = new PointF((k.x + (k.width / 2.0f)) / normal, (k.y + (k.height / 2.0f)) / k.height);
        return distance2Line(a0, b0, k0);
    }

    public static float distance2Line(PointF A, PointF B, PointF P) {
        double nlen = Math.sqrt(((B.x - A.x) * (B.x - A.x)) + ((B.y - A.y) * (B.y - A.y)));
        return (float) (((double) Math.abs(((P.x - A.x) * (B.y - A.y)) - ((P.y - A.y) * (B.x - A.x)))) / nlen);
    }

    public static float angle(Point p0, Point p1) {
        double dx = p1.x - p0.x;
        double dy = p1.y - p0.y;
        if (dx == 0.0d) {
            dx = 1.0E-4d;
        }
        double a = Math.atan(Math.abs(dy / dx));
        if (dx < 0.0d) {
            a = 3.141592653589793d - a;
        }
        if (dy < 0.0d) {
            a = 6.283185307179586d - a;
        }
        return (float) a;
    }

    public static int getPointerIndex(MotionEvent me, int pointerId) {
        for (int i = 0; i < me.getPointerCount(); i++) {
            if (me.getPointerId(i) == pointerId) {
                return i;
            }
        }
        return -1;
    }

    public static void bindCheckBoxedItem(Activity a, int id, final String name, final String key, boolean default_) {
        final WeakReference<Activity> weakActivity = new WeakReference<>(a);
        CheckBox cb = null;
        final RelativeLayout item = (RelativeLayout) a.findViewById(id);
        for (int index = 0; index < item.getChildCount(); index++) {
            View v = item.getChildAt(index);
            if (v instanceof CheckBox) {
                cb = (CheckBox) v;
                cb.setOnTouchListener(new View.OnTouchListener() { // from class: com.ratskey.keyboard.Utils.1
                    @Override // android.view.View.OnTouchListener
                    public boolean onTouch(View v2, MotionEvent event) {
                        item.onTouchEvent(event);
                        return true;
                    }
                });
                boolean checked = a.getSharedPreferences(name, 0).getBoolean(key, default_);
                cb.setChecked(checked);
                break;
            }
        }
        if (cb != null) {
            final CheckBox cb0 = cb;
            item.setOnClickListener(new View.OnClickListener() { // from class: com.ratskey.keyboard.Utils.2
                @Override // android.view.View.OnClickListener
                public void onClick(View v2) {
                    Activity a2 = Utils.getActivity(weakActivity);
                    if (a2 != null) {
                        boolean checked2 = !cb0.isChecked();
                        cb0.setChecked(checked2);
                        a2.getSharedPreferences(name, 0).edit().putBoolean(key, checked2).commit();
                    }
                }
            });
        }
    }

    public static void setEnabled(View view, boolean enabled) {
        view.setEnabled(enabled);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int idx = 0; idx < group.getChildCount(); idx++) {
                setEnabled(group.getChildAt(idx), enabled);
            }
        }
    }

    public static char flipRtlSymbols(char c) {
        switch (c) {
            case '(':
                return ')';
            case ')':
                return '(';
            case '<':
                return '>';
            case '>':
                return '<';
            case '[':
                return ']';
            case ']':
                return '[';
            case '{':
                return '}';
            case '}':
                return '{';
            case 171:
                return (char) 187;
            case 187:
                return (char) 171;
            default:
                return c;
        }
    }

    static Activity getActivity(WeakReference<Activity> weakActivity) {
        if (weakActivity == null) {
            return null;
        }
        return weakActivity.get();
    }

    static Context getContext(WeakReference<Context> weakContext) {
        if (weakContext == null) {
            return null;
        }
        return weakContext.get();
    }

    static void unbindDrawables(View view) {
        if (view != null) {
            if (view.getBackground() != null) {
                view.getBackground().setCallback(null);
            }
            if (view instanceof ViewGroup) {
                for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                    unbindDrawables(((ViewGroup) view).getChildAt(i));
                }
                ((ViewGroup) view).removeAllViews();
            }
        }
    }
}
