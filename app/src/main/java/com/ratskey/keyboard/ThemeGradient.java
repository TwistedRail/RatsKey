package com.ratskey.keyboard;

import java.util.Arrays;

/** Immutable, independently stored appearance settings for one paint surface. */
final class ThemeGradient {
    static final int SOLID = 0, LINEAR = 1, RADIAL = 2;
    final int mode, angle, centerX, centerY, radius;
    final boolean continuous;
    final int[] colors, positions;
    ThemeGradient(int mode, boolean continuous, int angle, int centerX, int centerY, int radius, int[] colors, int[] positions) {
        this.mode = Math.max(0, Math.min(2, mode)); this.continuous = continuous;
        this.angle = ((angle % 360) + 360) % 360;
        this.centerX = clamp(centerX, 0, 100); this.centerY = clamp(centerY, 0, 100); this.radius = clamp(radius, 10, 150);
        if (colors.length < 2 || colors.length > 12 || colors.length != positions.length) throw new IllegalArgumentException("Invalid color stops");
        this.colors = colors.clone(); this.positions = positions.clone();
        this.positions[0] = 0; this.positions[positions.length - 1] = 100;
        for (int i = 1; i < positions.length - 1; i++) this.positions[i] = clamp(this.positions[i], this.positions[i-1], 100);
    }
    static ThemeGradient solid(int color) { return new ThemeGradient(SOLID, false, 90, 50, 50, 75, new int[]{color, color}, new int[]{0,100}); }
    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
    ThemeGradient mode(int value) { return new ThemeGradient(value, continuous, angle, centerX, centerY, radius, colors, positions); }
    ThemeGradient continuous(boolean value) { return new ThemeGradient(mode, value, angle, centerX, centerY, radius, colors, positions); }
    ThemeGradient geometry(int a, int x, int y, int r) { return new ThemeGradient(mode, continuous, a, x, y, r, colors, positions); }
    ThemeGradient color(int index, int value) { int[] copy = colors.clone(); copy[index] = value; return new ThemeGradient(mode, continuous, angle, centerX, centerY, radius, copy, positions); }
    ThemeGradient position(int index, int value) {
        if (index == 0 || index == positions.length-1) return this;
        int[] copy = positions.clone(); copy[index] = clamp(value, copy[index-1], copy[index+1]);
        return new ThemeGradient(mode, continuous, angle, centerX, centerY, radius, colors, copy);
    }
    ThemeGradient add() {
        if (colors.length >= 12) return this;
        int[] c = Arrays.copyOf(colors, colors.length+1), p = Arrays.copyOf(positions, positions.length+1);
        c[c.length-1] = c[c.length-2]; c[c.length-2] = c[c.length-3];
        p[p.length-2] = (positions[positions.length-2] + 100)/2; p[p.length-1] = 100;
        return new ThemeGradient(mode, continuous, angle, centerX, centerY, radius, c, p);
    }
    ThemeGradient remove(int index) {
        if (colors.length <= 2) return this;
        int[] c = new int[colors.length-1], p = new int[c.length];
        for (int i=0,j=0;i<colors.length;i++) if(i!=index) { c[j]=colors[i]; p[j++]=positions[i]; }
        return new ThemeGradient(mode, continuous, angle, centerX, centerY, radius, c, p);
    }
    ThemeGradient reverse() {
        int[] c = new int[colors.length], p = new int[c.length];
        for (int i=0;i<c.length;i++) { c[i]=colors[c.length-1-i]; p[i]=100-positions[c.length-1-i]; }
        return new ThemeGradient(mode, continuous, angle, centerX, centerY, radius, c, p);
    }
    String encode() {
        StringBuilder s = new StringBuilder().append(mode).append(',').append(continuous?1:0).append(',').append(angle).append(',').append(centerX).append(',').append(centerY).append(',').append(radius);
        for(int i=0;i<colors.length;i++) s.append(',').append(colors[i]).append(',').append(positions[i]);
        return s.toString();
    }
    static ThemeGradient decode(String value, int fallback) {
        if (value == null || value.isEmpty()) return solid(fallback);
        try {
            String[] v=value.split(","); if(v.length<10 || (v.length-6)%2!=0) return solid(fallback);
            int[] c=new int[(v.length-6)/2],p=new int[c.length];
            for(int i=0;i<c.length;i++){c[i]=Integer.parseInt(v[6+2*i]);p[i]=Integer.parseInt(v[7+2*i]);}
            return new ThemeGradient(Integer.parseInt(v[0]),"1".equals(v[1]),Integer.parseInt(v[2]),Integer.parseInt(v[3]),Integer.parseInt(v[4]),Integer.parseInt(v[5]),c,p);
        } catch (RuntimeException e) { return solid(fallback); }
    }
    @Override public boolean equals(Object other) {
        if(this==other)return true;
        if(!(other instanceof ThemeGradient))return false;
        ThemeGradient g=(ThemeGradient)other;
        return mode==g.mode && continuous==g.continuous && angle==g.angle && centerX==g.centerX && centerY==g.centerY && radius==g.radius
                && Arrays.equals(colors,g.colors) && Arrays.equals(positions,g.positions);
    }
    @Override public int hashCode() { return encode().hashCode(); }
}
