package com.techgenius.tvoslauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Small deterministic Canvas effects. No bitmaps, shaders, threads, or per-frame allocations. */
public final class LiveWallpaperEffectsView extends View {
    private static final int PARTICLES = 30;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private String mode = "off";
    private boolean running;

    public LiveWallpaperEffectsView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        setWillNotDraw(false);
    }

    public void setMode(String value) {
        mode = value == null ? "off" : value;
        setVisibility("off".equals(mode) ? GONE : VISIBLE);
        invalidate();
    }

    public void start() {
        if ("off".equals(mode)) return;
        running = true;
        postInvalidateOnAnimation();
    }

    public void stop() {
        running = false;
        removeCallbacks(invalidateRunnable);
    }

    private final Runnable invalidateRunnable = new Runnable() {
        @Override public void run() {
            if (running && getVisibility() == VISIBLE) {
                invalidate();
                postDelayed(this, 66L); // cap at ~15 fps on 1–2 GB TV boxes
            }
        }
    };

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        drawFrame(canvas, getWidth(), getHeight(), mode, android.os.SystemClock.uptimeMillis());
        if (running) postDelayed(invalidateRunnable, 66L);
    }

    static void drawFrame(Canvas c, int w, int h, String mode, long now) {
        if (w <= 0 || h <= 0 || mode == null || "off".equals(mode)) return;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float t = (now % 60000L) / 1000f;
        if ("rain".equals(mode)) {
            p.setColor(0x668CCBEE);
            p.setStrokeWidth(Math.max(1f, w / 1100f));
            for (int i = 0; i < PARTICLES; i++) {
                float x = ((i * 97f + t * (90 + (i % 4) * 17)) % (w + 80)) - 40;
                float y = ((i * 173f + t * (250 + (i % 3) * 35)) % (h + 80)) - 40;
                c.drawLine(x, y, x - w * .006f, y + h * .035f, p);
            }
        } else if ("snow".equals(mode)) {
            p.setColor(0xBFFFFFFF);
            for (int i = 0; i < PARTICLES; i++) {
                float x = (float)(((i * 131f + Math.sin(t * .45f + i) * 24f + w) % w));
                float y = (i * 79f + t * (15 + i % 5) * 5f) % h;
                c.drawCircle(x, y, Math.max(1.5f, w / 520f + (i % 3)), p);
            }
        } else if ("fog".equals(mode)) {
            p.setColor(0x16DDEEFF);
            float drift = (float)Math.sin(t * .12f) * w * .12f;
            c.drawOval(new RectF(-w * .2f + drift, h * .22f, w * .72f + drift, h * .72f), p);
            c.drawOval(new RectF(w * .35f - drift, h * .42f, w * 1.25f - drift, h * .9f), p);
        } else if ("aurora".equals(mode)) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(18f, w * .035f));
            p.setColor(0x2639E6B1);
            for (int band = 0; band < 3; band++) {
                path.reset();
                float phase = t * .22f + band * 1.7f;
                path.moveTo(-w * .05f, h * (.24f + band * .09f));
                for (int x = 0; x <= 8; x++) {
                    float xx = w * x / 8f;
                    float yy = h * (.26f + band * .09f)
                            + (float)Math.sin(phase + x * .7f) * h * .08f;
                    path.lineTo(xx, yy);
                }
                c.drawPath(path, p);
            }
        } else if ("embers".equals(mode)) {
            p.setColor(0x99FFB35C);
            for (int i = 0; i < 22; i++) {
                float x = (i * 113f + (float)Math.sin(t + i) * 18f) % w;
                float y = h - ((i * 61f + t * (12 + i % 4) * 8f) % h);
                c.drawCircle(x, y, Math.max(1.5f, w / 650f), p);
            }
        }
    }
}
