package com.techgenius.tvoslauncher;

import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

/** System-selectable low-cost animated wallpaper. The engine draws only while visible. */
public final class LiveWallpaperService extends WallpaperService {
    @Override public Engine onCreateEngine() { return new EffectsEngine(); }

    private final class EffectsEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Paint base = new Paint();
        private boolean visible;
        private final Runnable frame = new Runnable() {
            @Override public void run() {
                if (!visible) return;
                draw();
                handler.postDelayed(this, 80L); // ~12.5 fps; no idle animation when hidden
            }
        };

        @Override public void onVisibilityChanged(boolean isVisible) {
            visible = isVisible;
            handler.removeCallbacks(frame);
            if (visible) handler.post(frame);
        }

        @Override public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            if (visible) draw();
        }

        private void draw() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas == null) return;
                canvas.drawColor(0xFF07101D);
                String mode = getSharedPreferences("live_wallpaper", MODE_PRIVATE)
                        .getString("system_effect", "aurora");
                LiveWallpaperEffectsView.drawFrame(canvas, canvas.getWidth(), canvas.getHeight(),
                        mode, android.os.SystemClock.uptimeMillis());
            } catch (Throwable ignored) {
            } finally {
                if (canvas != null) {
                    try { holder.unlockCanvasAndPost(canvas); } catch (Throwable ignored) {}
                }
            }
        }

        @Override public void onDestroy() {
            visible = false;
            handler.removeCallbacksAndMessages(null);
            super.onDestroy();
        }
    }
}
