package com.igor.jarvis;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

import java.util.Random;

/** Lightweight falling-snow overlay for the Christmas edition. */
public class SnowView extends View {
    private static final int FLAKES = 90;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private final float[] x = new float[FLAKES];
    private final float[] y = new float[FLAKES];
    private final float[] radius = new float[FLAKES];
    private final float[] speed = new float[FLAKES];
    private final float[] phase = new float[FLAKES];
    private boolean initialized = false;
    private boolean snowing = true;

    public SnowView(Context context) {
        super(context);
        setClickable(false);
        setFocusable(false);
        setContentDescription("Neve de Natal caindo");
    }

    public void setSnowing(boolean on) {
        snowing = on;
        setVisibility(on ? VISIBLE : GONE);
        if (on) invalidate();
    }

    private void initFlakes(int width, int height) {
        for (int i = 0; i < FLAKES; i++) {
            x[i] = random.nextFloat() * width;
            y[i] = random.nextFloat() * height;
            radius[i] = 2f + random.nextFloat() * 5f;
            speed[i] = 1.2f + random.nextFloat() * 2.6f;
            phase[i] = random.nextFloat() * (float) (Math.PI * 2);
        }
        initialized = true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!snowing || getWidth() == 0 || getHeight() == 0) return;
        if (!initialized) initFlakes(getWidth(), getHeight());
        long now = System.currentTimeMillis();
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < FLAKES; i++) {
            y[i] += speed[i];
            float sway = (float) Math.sin(now / 700.0 + phase[i]) * 14f;
            if (y[i] - radius[i] > getHeight()) {
                y[i] = -radius[i];
                x[i] = random.nextFloat() * getWidth();
            }
            int alpha = 120 + (i % 5) * 28;
            paint.setColor(Color.argb(alpha, 255, 255, 255));
            canvas.drawCircle(x[i] + sway, y[i], radius[i], paint);
        }
        postInvalidateDelayed(50);
    }
}
