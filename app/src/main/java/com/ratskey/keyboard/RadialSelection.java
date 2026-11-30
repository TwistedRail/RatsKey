package com.ratskey.keyboard;

/** Geometry for a center choice and evenly spaced radial alternatives. */
final class RadialSelection {
    private final float cx, cy, radius;
    private final int count;
    RadialSelection(float cx, float cy, float radius, int count) {
        this.cx = cx; this.cy = cy; this.radius = radius; this.count = count;
    }
    float x(int index) { return index == 0 ? cx : cx + radius * (float) Math.cos(angle(index)); }
    float y(int index) { return index == 0 ? cy : cy + radius * (float) Math.sin(angle(index)); }
    private double angle(int index) { return -Math.PI / 2 + 2 * Math.PI * (index - 1) / (count - 1); }
    int select(float x, float y) {
        double distance = Math.hypot(x - cx, y - cy);
        if (distance < radius * .35) return 0;
        if (distance > radius * 1.55) return -1;
        int best = 1;
        double nearest = Double.MAX_VALUE;
        for (int i = 1; i < count; i++) {
            double d = Math.hypot(x - x(i), y - y(i));
            if (d < nearest) { nearest = d; best = i; }
        }
        return best;
    }
}
