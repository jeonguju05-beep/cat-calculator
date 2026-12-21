package com.example.calculator;

import android.animation.TimeAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.Layout;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A small white cat that lives on top of the result number: it wanders along the digits,
 * sits, blinks, swishes its tail, chases newly typed digits, naps when left alone and
 * purrs when tapped. Drawn entirely with Canvas. Touches that miss the cat fall through.
 */
public final class CatView extends View {
    private enum State { WALK, SIT, SLEEP, JUMP, HAPPY }

    private static final int WHITE = 0xFFFFFFFF;
    private static final int OUTLINE = 0xFFB9B9C8;
    private static final int PINK = 0xFFFF9EB5;
    private static final int EYE = 0xFF2B2B33;
    private static final int COLLAR = 0xFFFF6B8B;
    private static final int BELL = 0xFFFFD34D;

    private static final String[] IDLE_LINES = {"냥", "미야~", "냐앙", "숫자 맛있다냥", "계산 끝냥?", "꾹꾹…", "냥냥"};
    private static final String[] PET_LINES = {"골골골…", "냥~♥", "더 쓰다듬어라냥", "미야옹~"};

    private final Random random = new Random();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final float dp;

    private TextView stage;
    private final int[] stageLoc = new int[2], selfLoc = new int[2];
    private float stageLeft, stageRight, stageTop;
    private boolean hasStage;

    private TimeAnimator ticker;
    private State state = State.SIT;
    private float stateTime, sitDuration = 2f;
    private float x = -1, facing = 1, targetX, speed;
    private float walkPhase, tailPhase, idleTime;
    private float blinkTimer = 3f, blinkLeft;
    private float puffLeft;

    // jump
    private float jumpFromX, jumpToX, jumpHeight, jumpDuration, jumpOffset;
    private int jumpsLeft;
    private State afterJump = State.SIT;

    private boolean chaseRight;
    private String bubble;
    private float bubbleLeft;

    private final List<float[]> hearts = new ArrayList<>(); // x, y, age
    private final List<float[]> zs = new ArrayList<>();     // x, y, age
    private float zTimer;

    public CatView(Context context) {
        super(context);
        dp = getResources().getDisplayMetrics().density;
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        setContentDescription("cat");
    }

    /** The cat walks along the glyphs of this TextView. */
    public void setStage(TextView view) {
        stage = view;
    }

    // ------------------------------------------------------------------ events

    /** Any calculator key was pressed. */
    public void onKeyPressed() {
        idleTime = 0;
        if (state == State.SLEEP) {
            say("냥?!");
            puffLeft = 0.6f;
            jump(x, 34, 0.45f, 1, State.SIT);
            return;
        }
        chaseRight = true;
    }

    /** A special result: hop around happily. */
    public void celebrate() {
        idleTime = 0;
        say(random.nextBoolean() ? "냥냥! 🎉" : "야옹~!!");
        for (int i = 0; i < 6; i++) addHeart();
        jump(x, 40, 0.45f, 3, State.SIT);
    }

    /** Divide by zero and friends: the cat gets a fright. */
    public void startle() {
        idleTime = 0;
        say("냥?! 💦");
        puffLeft = 1.2f;
        jump(x, 60, 0.55f, 1, State.SIT);
    }

    public void start() {
        if (ticker != null) return;
        ticker = new TimeAnimator();
        ticker.setTimeListener((a, total, delta) -> {
            update(Math.min(delta, 50) / 1000f);
            invalidate();
        });
        ticker.start();
    }

    public void stop() {
        if (ticker != null) ticker.cancel();
        ticker = null;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        start();
    }

    @Override
    protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!hasStage) return false;
        boolean onCat = Math.abs(e.getX() - x) < 34 * dp
                && e.getY() > stageTop - jumpOffset - 66 * dp && e.getY() < stageTop + 10 * dp;
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) return onCat;
        if (e.getActionMasked() == MotionEvent.ACTION_UP && onCat) {
            pet();
            performClick();
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void pet() {
        idleTime = 0;
        if (state == State.SLEEP) say("…냥? 졸려");
        else say(PET_LINES[random.nextInt(PET_LINES.length)]);
        for (int i = 0; i < 4; i++) addHeart();
        if (state != State.JUMP) setState(State.HAPPY);
    }

    // ------------------------------------------------------------------ simulation

    private boolean readStage() {
        if (stage == null) return false;
        Layout l = stage.getLayout();
        if (l == null || stage.getText().length() == 0) return false;
        stage.getLocationInWindow(stageLoc);
        getLocationInWindow(selfLoc);
        float ox = stageLoc[0] - selfLoc[0] + stage.getTotalPaddingLeft();
        float oy = stageLoc[1] - selfLoc[1] + stage.getTotalPaddingTop();
        stageLeft = ox + l.getLineLeft(0);
        stageRight = ox + l.getLineRight(0);
        stageTop = oy + l.getLineBaseline(0) - stage.getTextSize() * 0.70f;
        return true;
    }

    private float minX() {
        return Math.min(stageLeft + 22 * dp, centerOfStage());
    }

    private float maxX() {
        return Math.max(stageRight - 22 * dp, centerOfStage());
    }

    private float centerOfStage() {
        return (stageLeft + stageRight) / 2f;
    }

    private void update(float dt) {
        hasStage = readStage();
        if (!hasStage) return;
        if (x < 0) {
            x = maxX();
            facing = -1;
        }

        stateTime += dt;
        idleTime += dt;
        tailPhase += dt * (state == State.WALK ? 7f : state == State.SLEEP ? 1f : 2.6f);
        puffLeft = Math.max(0, puffLeft - dt);
        if (bubble != null && (bubbleLeft -= dt) <= 0) bubble = null;

        blinkTimer -= dt;
        if (blinkTimer <= 0) {
            blinkLeft = 0.14f;
            blinkTimer = 2f + random.nextFloat() * 4f;
        }
        blinkLeft = Math.max(0, blinkLeft - dt);

        if (chaseRight && state != State.JUMP) {
            chaseRight = false;
            float target = maxX();
            if (Math.abs(target - x) > 6 * dp) jump(target, 26, 0.38f, 1, State.SIT);
        }

        switch (state) {
            case WALK: {
                float dir = Math.signum(targetX - x);
                facing = dir == 0 ? facing : dir;
                x += dir * speed * dt;
                walkPhase += dt * 10f;
                if ((dir > 0 && x >= targetX) || (dir < 0 && x <= targetX) || dir == 0) {
                    x = targetX;
                    setState(State.SIT);
                }
                break;
            }
            case SIT:
                if (idleTime > 12f) {
                    setState(State.SLEEP);
                    say("졸려… 💤");
                } else if (stateTime > sitDuration) {
                    wander();
                }
                break;
            case HAPPY:
                if (stateTime > 1.6f) setState(State.SIT);
                break;
            case SLEEP:
                zTimer -= dt;
                if (zTimer <= 0) {
                    zTimer = 1.1f;
                    zs.add(new float[]{x + facing * 16 * dp, stageTop - 30 * dp, 0});
                }
                break;
            case JUMP: {
                float t = Math.min(1f, stateTime / jumpDuration);
                x = jumpFromX + (jumpToX - jumpFromX) * t;
                jumpOffset = (float) Math.sin(Math.PI * t) * jumpHeight;
                if (t >= 1f) {
                    jumpOffset = 0;
                    if (--jumpsLeft > 0) {
                        jumpFromX = x;
                        stateTime = 0;
                    } else {
                        setState(afterJump);
                    }
                }
                break;
            }
        }

        // The number shrank under the cat (backspace, AC): hop back onto it.
        if (state != State.JUMP && (x < minX() - 2 * dp || x > maxX() + 2 * dp)) {
            jump(Math.max(minX(), Math.min(maxX(), x)), 22, 0.35f, 1, State.SIT);
        }

        for (int i = hearts.size() - 1; i >= 0; i--) {
            float[] h = hearts.get(i);
            h[2] += dt;
            h[1] -= 40 * dp * dt;
            if (h[2] > 1.4f) hearts.remove(i);
        }
        for (int i = zs.size() - 1; i >= 0; i--) {
            float[] z = zs.get(i);
            z[2] += dt;
            z[0] += 10 * dp * dt;
            z[1] -= 18 * dp * dt;
            if (z[2] > 2.2f) zs.remove(i);
        }
    }

    private void wander() {
        float lo = minX(), hi = maxX();
        if (hi - lo < 16 * dp) {
            // Not much room on a short number: turn around, maybe say something.
            facing = -facing;
            if (random.nextFloat() < 0.3f) say(IDLE_LINES[random.nextInt(IDLE_LINES.length)]);
            setState(State.SIT);
            return;
        }
        if (random.nextFloat() < 0.2f) {
            // A playful hop to somewhere else on the number.
            jump(lo + random.nextFloat() * (hi - lo), 30, 0.5f, 1, State.SIT);
            return;
        }
        targetX = lo + random.nextFloat() * (hi - lo);
        speed = (28 + random.nextFloat() * 22) * dp;
        setState(State.WALK);
    }

    private void jump(float toX, float heightDp, float duration, int times, State after) {
        jumpFromX = x;
        jumpToX = toX;
        if (Math.abs(toX - x) > 1) facing = Math.signum(toX - x);
        jumpHeight = heightDp * dp;
        jumpDuration = duration;
        jumpsLeft = times;
        afterJump = after;
        setState(State.JUMP);
    }

    private void setState(State s) {
        if (s == State.SIT) {
            sitDuration = 1.5f + random.nextFloat() * 3f;
            if (state == State.WALK && random.nextFloat() < 0.25f) {
                say(IDLE_LINES[random.nextInt(IDLE_LINES.length)]);
            }
        }
        if (s != State.SLEEP) zs.clear();
        state = s;
        stateTime = 0;
    }

    private void say(String line) {
        bubble = line;
        bubbleLeft = 1.8f;
    }

    private void addHeart() {
        hearts.add(new float[]{
                x + (random.nextBoolean() ? 1 : -1) * (24 + random.nextFloat() * 22) * dp,
                stageTop - 12 * dp - random.nextFloat() * 30 * dp,
                -random.nextFloat() * 0.4f});
    }

    // ------------------------------------------------------------------ drawing

    @Override
    protected void onDraw(Canvas c) {
        if (!hasStage || x < 0) return;
        float footY = stageTop + 3 * dp - jumpOffset;

        c.save();
        c.translate(x, footY);
        float puff = puffLeft > 0 ? 1.12f : 1f;
        c.scale(facing * dp * puff, dp * puff);
        if (state == State.SLEEP) drawSleeping(c);
        else drawCat(c);
        c.restore();

        drawParticles(c);
        if (bubble != null) drawBubble(c, x, footY - 66 * dp);
    }

    /** Cat in local units (≈dp), origin at the feet, facing +x. */
    private void drawCat(Canvas c) {
        boolean walking = state == State.WALK;
        boolean airborne = state == State.JUMP;
        float sw = 1.6f;
        float bob = walking ? (float) Math.abs(Math.sin(walkPhase)) * 1.5f : 0;

        // tail
        float sway = (float) Math.sin(tailPhase) * 7f;
        path.reset();
        path.moveTo(-15, -12 - bob);
        path.cubicTo(-30, -14, -30 + sway * 0.4f, -32, -22 + sway, -42);
        stroke.setStrokeWidth(7.5f + sw);
        stroke.setColor(OUTLINE);
        c.drawPath(path, stroke);
        stroke.setStrokeWidth(7.5f);
        stroke.setColor(WHITE);
        c.drawPath(path, stroke);

        if (walking || airborne) {
            // legs
            float a = walking ? (float) Math.sin(walkPhase) * 3f : 0;
            float tuck = airborne ? 3f : 0;
            drawLeg(c, -11, Math.max(0, a) + tuck);
            drawLeg(c, 9, Math.max(0, -a) + tuck);
            drawLeg(c, -5, Math.max(0, -a) + tuck);
            drawLeg(c, 14, Math.max(0, a) + tuck);
            // body
            rect.set(-19, -27 - bob, 19, -5 - bob);
        } else {
            rect.set(-15, -30, 13, -2);
        }
        drawBlob(c, rect, sw);

        if (!(walking || airborne)) {
            // front paws (sitting); kneads while happy
            float knead = state == State.HAPPY ? (float) Math.abs(Math.sin(stateTime * 12)) * 2.5f : 0;
            rect.set(1, -5 - knead, 10, 1 - knead);
            drawBlob(c, rect, sw);
            rect.set(8, -5, 17, 1);
            drawBlob(c, rect, sw);
        }

        float hx = walking || airborne ? 14 : 7;
        float hy = (walking || airborne ? -33 : -40) - bob;
        if (state == State.HAPPY) hy += (float) Math.sin(stateTime * 8) * 1.2f;
        drawHead(c, hx, hy, sw, false);
    }

    private void drawSleeping(Canvas c) {
        float sw = 1.6f;
        float breathe = (float) Math.sin(tailPhase * 2) * 0.8f;
        // tail wrapped around the front
        path.reset();
        path.moveTo(-18, -6);
        path.cubicTo(-26, 2, 10, 4, 22, -1);
        stroke.setStrokeWidth(7f + sw);
        stroke.setColor(OUTLINE);
        c.drawPath(path, stroke);
        stroke.setStrokeWidth(7f);
        stroke.setColor(WHITE);
        c.drawPath(path, stroke);

        rect.set(-22, -18 - breathe, 18, 0);
        drawBlob(c, rect, sw);
        drawHead(c, 13, -15, sw, true);
    }

    private void drawLeg(Canvas c, float lx, float lift) {
        rect.set(lx - 3.2f, -10 - lift, lx + 3.2f, 0 - lift);
        fill.setColor(WHITE);
        c.drawRoundRect(rect, 3, 3, fill);
        stroke.setStrokeWidth(1.6f);
        stroke.setColor(OUTLINE);
        c.drawRoundRect(rect, 3, 3, stroke);
    }

    private void drawBlob(Canvas c, RectF r, float sw) {
        fill.setColor(WHITE);
        c.drawOval(r, fill);
        stroke.setStrokeWidth(sw);
        stroke.setColor(OUTLINE);
        c.drawOval(r, stroke);
    }

    private void drawHead(Canvas c, float hx, float hy, float sw, boolean asleep) {
        float r = asleep ? 13 : 15.5f;
        // ears
        for (int side = -1; side <= 1; side += 2) {
            float perk = state == State.JUMP && puffLeft > 0 ? 3 : 0;
            path.reset();
            path.moveTo(hx + side * (r - 1), hy - 3);
            path.lineTo(hx + side * (r - 4), hy - r - 7 - perk);
            path.lineTo(hx + side * 2, hy - r + 2);
            path.close();
            fill.setColor(WHITE);
            c.drawPath(path, fill);
            stroke.setStrokeWidth(sw);
            stroke.setColor(OUTLINE);
            c.drawPath(path, stroke);
            path.reset();
            path.moveTo(hx + side * (r - 3.5f), hy - 5);
            path.lineTo(hx + side * (r - 5), hy - r - 2 - perk);
            path.lineTo(hx + side * 5, hy - r + 3);
            path.close();
            fill.setColor(PINK);
            c.drawPath(path, fill);
        }
        // head
        fill.setColor(WHITE);
        c.drawCircle(hx, hy, r, fill);
        stroke.setStrokeWidth(sw);
        stroke.setColor(OUTLINE);
        c.drawCircle(hx, hy, r, stroke);

        // collar + bell
        if (!asleep) {
            stroke.setStrokeWidth(2.6f);
            stroke.setColor(COLLAR);
            c.drawArc(hx - 10, hy + r - 8, hx + 10, hy + r + 1, 30, 120, false, stroke);
            fill.setColor(BELL);
            c.drawCircle(hx, hy + r + 1.5f, 2.6f, fill);
        }

        // blush
        fill.setColor(PINK);
        fill.setAlpha(120);
        c.drawOval(hx - 13, hy + 2, hx - 6, hy + 6.5f, fill);
        c.drawOval(hx + 6, hy + 2, hx + 13, hy + 6.5f, fill);
        fill.setAlpha(255);

        // eyes
        float ey = hy - 1;
        stroke.setColor(EYE);
        stroke.setStrokeWidth(1.6f);
        if (asleep || blinkLeft > 0) {
            c.drawArc(hx - 9, ey - 1.5f, hx - 3, ey + 2.5f, 20, 140, false, stroke);
            c.drawArc(hx + 3, ey - 1.5f, hx + 9, ey + 2.5f, 20, 140, false, stroke);
        } else if (state == State.HAPPY) {
            c.drawArc(hx - 9, ey - 1, hx - 3, ey + 4, 200, 140, false, stroke);
            c.drawArc(hx + 3, ey - 1, hx + 9, ey + 4, 200, 140, false, stroke);
        } else {
            float big = puffLeft > 0 ? 1.3f : 1f;
            fill.setColor(EYE);
            c.drawOval(hx - 6 - 2.4f * big, ey - 3.2f * big, hx - 6 + 2.4f * big, ey + 3.2f * big, fill);
            c.drawOval(hx + 6 - 2.4f * big, ey - 3.2f * big, hx + 6 + 2.4f * big, ey + 3.2f * big, fill);
            fill.setColor(WHITE);
            c.drawCircle(hx - 5.2f, ey - 1.3f, 1.1f, fill);
            c.drawCircle(hx + 6.8f, ey - 1.3f, 1.1f, fill);
        }

        // nose + ω mouth
        path.reset();
        path.moveTo(hx - 1.6f, hy + 3.2f);
        path.lineTo(hx + 1.6f, hy + 3.2f);
        path.lineTo(hx, hy + 5f);
        path.close();
        fill.setColor(PINK);
        c.drawPath(path, fill);
        stroke.setStrokeWidth(1.2f);
        stroke.setColor(EYE);
        c.drawArc(hx - 3.4f, hy + 3.5f, hx, hy + 7.5f, 0, 180, false, stroke);
        c.drawArc(hx, hy + 3.5f, hx + 3.4f, hy + 7.5f, 0, 180, false, stroke);

        // whiskers
        stroke.setColor(OUTLINE);
        stroke.setStrokeWidth(0.9f);
        for (int side = -1; side <= 1; side += 2) {
            c.drawLine(hx + side * 9, hy + 4, hx + side * 20, hy + 2, stroke);
            c.drawLine(hx + side * 9, hy + 6, hx + side * 20, hy + 7, stroke);
        }
    }

    private void drawParticles(Canvas c) {
        text.setTextSize(18 * dp);
        text.setColor(PINK);
        for (float[] h : hearts) {
            if (h[2] < 0) continue;
            fill.setColor(PINK);
            fill.setAlpha((int) (255 * Math.max(0, 1 - h[2] / 1.4f)));
            drawHeart(c, h[0], h[1], 9 * dp);
        }
        text.setColor(0xFFB9C4FF);
        for (float[] z : zs) {
            text.setTextSize((11 + z[2] * 6) * dp);
            text.setAlpha((int) (255 * Math.max(0, 1 - z[2] / 2.2f)));
            c.drawText("z", z[0], z[1], text);
        }
        text.setAlpha(255);
    }

    private void drawHeart(Canvas c, float hx, float hy, float s) {
        path.reset();
        path.moveTo(hx, hy + s * 0.85f);
        path.cubicTo(hx - s * 1.3f, hy, hx - s * 0.9f, hy - s * 1.1f, hx, hy - s * 0.4f);
        path.cubicTo(hx + s * 0.9f, hy - s * 1.1f, hx + s * 1.3f, hy, hx, hy + s * 0.85f);
        path.close();
        c.drawPath(path, fill);
        fill.setAlpha(255);
    }

    private void drawBubble(Canvas c, float cx, float bottom) {
        text.setTextSize(15 * dp);
        text.setColor(0xFF2B2B33);
        float w = text.measureText(bubble) + 20 * dp;
        float h = 28 * dp;
        float left = Math.max(4 * dp, Math.min(getWidth() - w - 4 * dp, cx - w / 2));
        float alpha = Math.min(1f, bubbleLeft / 0.3f);
        fill.setColor(WHITE);
        fill.setAlpha((int) (240 * alpha));
        rect.set(left, bottom - h, left + w, bottom);
        c.drawRoundRect(rect, 14 * dp, 14 * dp, fill);
        path.reset();
        float tx = Math.max(left + 14 * dp, Math.min(left + w - 14 * dp, cx));
        path.moveTo(tx - 6 * dp, bottom - 1);
        path.lineTo(tx + 6 * dp, bottom - 1);
        path.lineTo(tx, bottom + 7 * dp);
        path.close();
        c.drawPath(path, fill);
        fill.setAlpha(255);
        text.setAlpha((int) (255 * alpha));
        c.drawText(bubble, left + w / 2, bottom - h / 2 + 5.5f * dp, text);
        text.setAlpha(255);
    }
}
