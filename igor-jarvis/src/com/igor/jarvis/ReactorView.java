package com.igor.jarvis;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.RectF;
import android.view.View;

/** Animated arc-reactor style HUD circle. Modes: 0 idle, 1 listening, 2 thinking, 3 speaking. */
public class ReactorView extends View {
    public static final int MODE_IDLE = 0;
    public static final int MODE_LISTENING = 1;
    public static final int MODE_THINKING = 2;
    public static final int MODE_SPEAKING = 3;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int mode = MODE_IDLE;
    private boolean combatMode = false;
    private boolean christmasMode = false;

    public void setCombatMode(boolean combat) {
        combatMode = combat;
        invalidate();
    }

    public void setChristmasMode(boolean christmas) {
        christmasMode = christmas;
        invalidate();
    }

    public ReactorView(Context context) {
        super(context);
        setContentDescription("Reator do Jarvis. Toque para falar.");
    }

    public void setMode(int newMode) {
        mode = newMode;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float base = Math.min(getWidth(), getHeight()) / 2f;
        long now = System.currentTimeMillis();
        double t = now / 1000.0;

        float pulse;
        int coreColor;
        switch (mode) {
            case MODE_LISTENING:
                pulse = 1f + 0.05f * (float) Math.sin(t * 7);
                coreColor = Color.rgb(120, 255, 190);
                break;
            case MODE_THINKING:
                pulse = 1f + 0.03f * (float) Math.sin(t * 11);
                coreColor = Color.rgb(255, 205, 90);
                break;
            case MODE_SPEAKING:
                pulse = 1f + 0.06f * (float) Math.abs(Math.sin(t * 6));
                coreColor = Color.rgb(140, 235, 255);
                break;
            default:
                pulse = 1f + 0.02f * (float) Math.sin(t * 2.2);
                coreColor = Color.rgb(90, 220, 255);
                break;
        }
        if (combatMode && mode == MODE_IDLE) {
            pulse = 1f + 0.04f * (float) Math.sin(t * 4.5);
            coreColor = Color.rgb(255, 170, 40);
        } else if (christmasMode && mode == MODE_IDLE) {
            coreColor = Color.rgb(255, 205, 80);
        }
        int accentR = combatMode ? 255 : (christmasMode ? 60 : 53);
        int accentG = combatMode ? 70 : (christmasMode ? 220 : 224);
        int accentB = combatMode ? 40 : (christmasMode ? 110 : 255);

        // Liquid Glass disc behind the reactor
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(
                cx - base * 0.35f, cy - base * 0.45f, base * 1.35f,
                combatMode
                        ? new int[]{Color.argb(95, 255, 220, 170), Color.argb(42, 255, 90, 40),
                                Color.argb(20, 160, 20, 20)}
                        : christmasMode
                        ? new int[]{Color.argb(95, 255, 240, 200), Color.argb(42, 40, 180, 90),
                                Color.argb(22, 10, 90, 45)}
                        : new int[]{Color.argb(95, 200, 245, 255), Color.argb(38, 90, 180, 255),
                                Color.argb(18, 40, 110, 220)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, base * 0.99f * pulse, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(Color.argb(170, 220, 250, 255));
        paint.setStrokeWidth(2.5f * base / 160f);
        canvas.drawCircle(cx, cy, base * 0.99f * pulse, paint);
        // Specular highlight, like light on curved glass
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(85, 255, 255, 255));
        canvas.save();
        canvas.rotate(-28, cx - base * 0.38f, cy - base * 0.58f);
        canvas.drawOval(new RectF(cx - base * 0.72f, cy - base * 0.70f,
                cx - base * 0.05f, cy - base * 0.47f), paint);
        canvas.restore();

        // Outer rings
        paint.setStyle(Paint.Style.STROKE);
        float[] ringRadii = {0.97f, 0.86f, 0.70f};
        float[] ringWidths = {3f, 7f, 3f};
        int[] ringAlpha = {110, 200, 140};
        for (int i = 0; i < ringRadii.length; i++) {
            paint.setColor(Color.argb(ringAlpha[i], accentR, accentG, accentB));
            paint.setStrokeWidth(ringWidths[i] * base / 160f);
            float r = base * ringRadii[i] * pulse;
            canvas.drawCircle(cx, cy, r, paint);
        }

        // Tick marks
        paint.setColor(Color.argb(170, accentR, accentG, accentB));
        paint.setStrokeWidth(3f * base / 160f);
        double rotation = (mode == MODE_THINKING) ? t * 60 : t * 8;
        for (int i = 0; i < 36; i++) {
            double ang = Math.toRadians(i * 10 + rotation);
            float r1 = base * 0.89f * pulse;
            float r2 = base * ((i % 3 == 0) ? 0.97f : 0.93f) * pulse;
            canvas.drawLine(
                    cx + r1 * (float) Math.cos(ang), cy + r1 * (float) Math.sin(ang),
                    cx + r2 * (float) Math.cos(ang), cy + r2 * (float) Math.sin(ang), paint);
        }

        // Christmas wreath with blinking lights around the reactor
        if (christmasMode) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(Color.argb(200, 24, 140, 70));
            paint.setStrokeWidth(13f * base / 160f);
            canvas.drawCircle(cx, cy, base * 0.925f * pulse, paint);
            int[][] bulbColors = {
                    {255, 60, 60}, {60, 230, 120}, {255, 200, 60}, {90, 180, 255}};
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 24; i++) {
                double ang = Math.toRadians(i * 15 + t * 10);
                float r = base * 0.925f * pulse;
                float bx = cx + r * (float) Math.cos(ang);
                float by = cy + r * (float) Math.sin(ang);
                int[] c = bulbColors[i % bulbColors.length];
                boolean lit = ((int) (t * 2) + i) % 2 == 0;
                if (lit) {
                    paint.setColor(Color.argb(70, c[0], c[1], c[2]));
                    canvas.drawCircle(bx, by, base * 0.055f, paint);
                }
                paint.setColor(Color.argb(lit ? 255 : 130, c[0], c[1], c[2]));
                canvas.drawCircle(bx, by, base * 0.030f, paint);
                paint.setColor(Color.argb(lit ? 230 : 90, 255, 255, 255));
                canvas.drawCircle(bx - base * 0.010f, by - base * 0.010f, base * 0.010f, paint);
            }
        }

        // Rotating arc segments
        paint.setColor(combatMode ? Color.argb(235, 255, 200, 80)
                : christmasMode ? Color.argb(235, 255, 215, 110)
                : Color.argb(235, 160, 240, 255));
        paint.setStrokeWidth(11f * base / 160f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        float arcR = base * 0.60f * pulse;
        RectF arcRect = new RectF(cx - arcR, cy - arcR, cx + arcR, cy + arcR);
        float start = (float) ((t * (mode == MODE_THINKING ? 140 : 35)) % 360);
        for (int i = 0; i < 6; i++) {
            canvas.drawArc(arcRect, start + i * 60 + 6, 38, false, paint);
        }
        paint.setStrokeCap(Paint.Cap.BUTT);

        // Core
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(70, accentR, accentG, accentB));
        canvas.drawCircle(cx, cy, base * 0.50f * pulse, paint);
        paint.setColor(coreColor);
        canvas.drawCircle(cx, cy, base * 0.38f * pulse, paint);
        paint.setColor(combatMode || christmasMode ? Color.rgb(255, 240, 205)
                : Color.rgb(215, 248, 255));
        canvas.drawCircle(cx, cy, base * 0.27f * pulse, paint);
        paint.setColor(Color.WHITE);
        canvas.drawCircle(cx, cy, base * 0.17f * pulse, paint);

        postInvalidateDelayed(50);
    }
}
