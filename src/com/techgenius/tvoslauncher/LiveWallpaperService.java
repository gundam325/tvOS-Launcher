package com.techgenius.tvoslauncher;

import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Canvas;

/** System-selectable wallpaper: local looping video or low-power animated Canvas effects. */
public final class LiveWallpaperService extends WallpaperService {
    @Override public Engine onCreateEngine() { return new EffectsEngine(); }

    private final class EffectsEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private boolean visible;
        private MediaPlayer player;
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
            if (!visible) {
                releaseVideo();
            } else if (isVideoMode()) {
                startVideo();
            } else {
                handler.post(frame);
            }
        }

        @Override public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            if (visible) {
                if (isVideoMode()) startVideo();
                else draw();
            }
        }

        private boolean isVideoMode() {
            return "video".equals(getSharedPreferences("live_wallpaper", MODE_PRIVATE)
                    .getString("mode", "off"));
        }

        private void startVideo() {
            if (!visible || player != null) return;
            String raw = getSharedPreferences("live_wallpaper", MODE_PRIVATE)
                    .getString("video_uri", null);
            if (raw == null || raw.isEmpty()) {
                handler.post(frame);
                return;
            }
            try {
                MediaPlayer mp = new MediaPlayer();
                player = mp;
                mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
                mp.setVolume(0f, 0f);
                mp.setLooping(true);
                mp.setDisplay(getSurfaceHolder());
                mp.setDataSource(LiveWallpaperService.this, Uri.parse(raw));
                mp.setOnPreparedListener(p -> {
                    if (player == p && visible) {
                        try { p.start(); } catch (IllegalStateException ignored) {}
                    }
                });
                mp.setOnErrorListener((p, what, extra) -> {
                    releaseVideo();
                    if (visible) handler.post(frame);
                    return true;
                });
                mp.prepareAsync();
            } catch (Throwable ignored) {
                releaseVideo();
                if (visible) handler.post(frame);
            }
        }

        private void releaseVideo() {
            MediaPlayer old = player;
            player = null;
            if (old != null) {
                try { old.setOnPreparedListener(null); old.setOnErrorListener(null); old.stop(); } catch (Throwable ignored) {}
                try { old.release(); } catch (Throwable ignored) {}
            }
        }

        @Override public void onSurfaceDestroyed(SurfaceHolder holder) {
            releaseVideo();
            super.onSurfaceDestroyed(holder);
        }

        private void draw() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas == null) return;
                canvas.drawColor(0xFF07101D);
                android.content.SharedPreferences prefs = getSharedPreferences("live_wallpaper", MODE_PRIVATE);
                String mode = prefs.getString("mode", "off");
                if ("video".equals(mode) || "off".equals(mode)) {
                    mode = prefs.getString("system_effect", "aurora");
                }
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
            releaseVideo();
            super.onDestroy();
        }
    }
}
