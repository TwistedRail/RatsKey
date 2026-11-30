package com.ratskey.keyboard;

import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Paint;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

final class GradientPaint {
    private GradientPaint() {}
    static Shader shader(ThemeGradient g, float l, float t, float r, float b) {
        if (g.mode==ThemeGradient.SOLID || r<=l || b<=t) return null;
        float[] positions=new float[g.positions.length];
        for(int i=0;i<positions.length;i++) positions[i]=g.positions[i]/100f;
        if (g.mode==ThemeGradient.RADIAL) {
            return new RadialGradient(l+(r-l)*g.centerX/100f,t+(b-t)*g.centerY/100f,
                    Math.max(1f,Math.max(r-l,b-t)*g.radius/100f),g.colors,positions,Shader.TileMode.CLAMP);
        }
        double radians=Math.toRadians(g.angle);
        float dx=(float)Math.cos(radians),dy=(float)Math.sin(radians),cx=(l+r)/2,cy=(t+b)/2;
        float extent=(Math.abs(dx)*(r-l)+Math.abs(dy)*(b-t))/2;
        return new LinearGradient(cx-dx*extent,cy-dy*extent,cx+dx*extent,cy+dy*extent,g.colors,positions,Shader.TileMode.CLAMP);
    }
    static Drawable background(int base, ThemeGradient gradient) {
        if (gradient.mode==ThemeGradient.SOLID) return new android.graphics.drawable.ColorDrawable(base);
        return new Drawable() {
            private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            private Shader shader;
            @Override protected void onBoundsChange(Rect bounds) { shader=shader(gradient,bounds.left,bounds.top,bounds.right,bounds.bottom); }
            @Override public void draw(Canvas canvas) { paint.setShader(null); paint.setColor(base); canvas.drawRect(getBounds(),paint); paint.setColor(0xffffffff); paint.setShader(shader); canvas.drawRect(getBounds(),paint); paint.setShader(null); }
            @Override public void setAlpha(int value) { paint.setAlpha(value); invalidateSelf(); }
            @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };
    }
}
