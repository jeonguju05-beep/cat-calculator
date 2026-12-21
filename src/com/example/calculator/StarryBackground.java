package com.example.calculator;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import java.util.Random;

/** Night-sky background: indigo→plum gradient, a soft crescent moon and scattered stars. */
public final class StarryBackground extends Drawable {
    static final int TOP = 0xFF241E48;
    static final int BOTTOM = 0xFF4A2F63;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;

    public StarryBackground(float density) {
        this.density = density;
    }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        float w = b.width(), h = b.height();

        paint.setShader(new LinearGradient(0, 0, 0, h, TOP, BOTTOM, Shader.TileMode.CLAMP));
        c.drawRect(b, paint);
        paint.setShader(null);

        // moon glow + crescent
        float mx = w * 0.18f, my = h * 0.12f, mr = 26 * density;
        paint.setShader(new RadialGradient(mx, my, mr * 3.2f, 0x40FFF3C4, 0x00FFF3C4, Shader.TileMode.CLAMP));
        c.drawCircle(mx, my, mr * 3.2f, paint);
        paint.setShader(null);
        Path moon = new Path();
        moon.addCircle(mx, my, mr, Path.Direction.CW);
        Path bite = new Path();
        bite.addCircle(mx + mr * 0.45f, my - mr * 0.25f, mr * 0.88f, Path.Direction.CW);
        moon.op(bite, Path.Op.DIFFERENCE);
        paint.setColor(0xFFFFF1C1);
        c.drawPath(moon, paint);

        // stars, fixed seed so they don't jump around on redraw; denser near the top
        Random r = new Random(7);
        for (int i = 0; i < 70; i++) {
            float sx = r.nextFloat() * w;
            float sy = (float) Math.pow(r.nextFloat(), 1.6) * h * 0.55f;
            float size = (0.6f + r.nextFloat() * 1.4f) * density;
            paint.setColor(r.nextInt(5) == 0 ? 0xFFFFD6E2 : 0xFFE9E4FF);
            paint.setAlpha(90 + r.nextInt(165));
            c.drawCircle(sx, sy, size, paint);
        }
        // a few sparkle crosses
        paint.setColor(0xFFFFFFFF);
        paint.setStrokeWidth(1.2f * density);
        for (int i = 0; i < 6; i++) {
            float sx = r.nextFloat() * w, sy = r.nextFloat() * h * 0.4f, s = (3 + r.nextFloat() * 3) * density;
            paint.setAlpha(170);
            c.drawLine(sx - s, sy, sx + s, sy, paint);
            c.drawLine(sx, sy - s, sx, sy + s, paint);
        }
        paint.setAlpha(255);
    }

    @Override public void setAlpha(int alpha) {}
    @Override public void setColorFilter(ColorFilter cf) {}
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
