package com.example.calculator;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.LinearInterpolator;

import java.util.Random;

/** Full-screen overlay that drops a burst of confetti. Ignores touches. */
public final class ConfettiView extends View {
    private static final int[] COLORS = {0xFFFF9EB5, 0xFFCBBDFF, 0xFFFFC59E, 0xFFA8E6CF, 0xFFFFF1C1, 0xFF9FD4FF};
    private static final int COUNT = 140;
    private static final long DURATION_MS = 2800;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private final float[] x = new float[COUNT], y = new float[COUNT];
    private final float[] vx = new float[COUNT], vy = new float[COUNT];
    private final float[] rot = new float[COUNT], vrot = new float[COUNT], size = new float[COUNT];
    private final int[] color = new int[COUNT];
    private ValueAnimator animator;
    private long lastFrame;
    private float alpha;

    public ConfettiView(Context context) {
        super(context);
        setWillNotDraw(false);
    }

    public void burst() {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < COUNT; i++) {
            x[i] = w / 2f + (random.nextFloat() - 0.5f) * w * 0.2f;
            y[i] = h * 0.3f;
            double angle = Math.toRadians(-90 + (random.nextFloat() - 0.5f) * 140);
            float speed = (500 + random.nextFloat() * 900) * density;
            vx[i] = (float) Math.cos(angle) * speed;
            vy[i] = (float) Math.sin(angle) * speed;
            rot[i] = random.nextFloat() * 360;
            vrot[i] = (random.nextFloat() - 0.5f) * 720;
            size[i] = (5 + random.nextFloat() * 6) * density;
            color[i] = COLORS[random.nextInt(COLORS.length)];
        }
        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(DURATION_MS);
        animator.setInterpolator(new LinearInterpolator());
        lastFrame = 0;
        animator.addUpdateListener(a -> {
            long now = a.getCurrentPlayTime();
            float dt = Math.min(0.05f, (now - lastFrame) / 1000f);
            lastFrame = now;
            float gravity = 1400 * density;
            for (int i = 0; i < COUNT; i++) {
                vy[i] += gravity * dt;
                vx[i] *= 0.99f;
                x[i] += vx[i] * dt;
                y[i] += vy[i] * dt;
                rot[i] += vrot[i] * dt;
            }
            float t = a.getAnimatedFraction();
            alpha = t < 0.7f ? 1f : 1f - (t - 0.7f) / 0.3f;
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (animator == null || !animator.isRunning()) return;
        for (int i = 0; i < COUNT; i++) {
            paint.setColor(color[i]);
            paint.setAlpha((int) (255 * alpha));
            canvas.save();
            canvas.rotate(rot[i], x[i], y[i]);
            canvas.drawRect(x[i] - size[i] / 2, y[i] - size[i] / 4, x[i] + size[i] / 2, y[i] + size[i] / 4, paint);
            canvas.restore();
        }
    }
}
