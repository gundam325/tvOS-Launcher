package com.techgenius.tvoslauncher;

import android.content.Context;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;

/**
 * Low-memory local video wallpaper surface. The decoder exists only while the launcher is
 * foregrounded; audio is always muted and playback loops without a separate playback thread.
 */
public final class LiveWallpaperVideoView extends TextureView
        implements TextureView.SurfaceTextureListener {
    private Uri videoUri;
    private MediaPlayer player;
    private Surface surface;
    private boolean resumed;
    private boolean prepared;
    private Runnable playbackErrorListener;

    public LiveWallpaperVideoView(Context context) {
        super(context);
        setOpaque(true);
        setSurfaceTextureListener(this);
        setVisibility(View.GONE);
    }

    public void setOnPlaybackErrorListener(Runnable listener) { playbackErrorListener = listener; }

    private void notifyPlaybackError() {
        if (playbackErrorListener != null) playbackErrorListener.run();
    }

    public void setVideoUri(Uri uri) {
        if (uri == null ? videoUri == null : uri.equals(videoUri)) return;
        videoUri = uri;
        releasePlayer();
        if (resumed && isAvailable()) startPlayer();
    }

    public void resumePlayback() {
        resumed = true;
        if (videoUri != null && isAvailable() && player == null) startPlayer();
        else if (player != null && prepared) {
            try { player.start(); } catch (IllegalStateException ignored) {}
        }
    }

    public void pausePlayback() {
        resumed = false;
        if (player != null && prepared) {
            try { player.pause(); } catch (IllegalStateException ignored) {}
        }
    }

    public void release() {
        resumed = false;
        releasePlayer();
    }

    private void startPlayer() {
        if (!resumed || videoUri == null || !isAvailable() || player != null) return;
        try {
            surface = new Surface(getSurfaceTexture());
            MediaPlayer mp = new MediaPlayer();
            player = mp;
            mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
            mp.setVolume(0f, 0f);
            mp.setLooping(true);
            mp.setSurface(surface);
            mp.setDataSource(getContext(), videoUri);
            mp.setOnPreparedListener(p -> {
                if (player != p) return;
                prepared = true;
                try {
                    p.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING);
                    if (resumed) p.start();
                } catch (IllegalStateException ignored) {}
            });
            mp.setOnErrorListener((p, what, extra) -> {
                releasePlayer();
                setVisibility(View.GONE);
                notifyPlaybackError();
                return true;
            });
            mp.prepareAsync();
        } catch (Throwable error) {
            releasePlayer();
            setVisibility(View.GONE);
            notifyPlaybackError();
        }
    }

    private void releasePlayer() {
        prepared = false;
        MediaPlayer old = player;
        player = null;
        if (old != null) {
            try { old.setOnPreparedListener(null); old.setOnErrorListener(null); old.stop(); } catch (Throwable ignored) {}
            try { old.release(); } catch (Throwable ignored) {}
        }
        if (surface != null) {
            try { surface.release(); } catch (Throwable ignored) {}
            surface = null;
        }
    }

    @Override public void onSurfaceTextureAvailable(android.graphics.SurfaceTexture st, int width, int height) {
        if (resumed) startPlayer();
    }
    @Override public void onSurfaceTextureSizeChanged(android.graphics.SurfaceTexture st, int width, int height) {}
    @Override public boolean onSurfaceTextureDestroyed(android.graphics.SurfaceTexture st) {
        releasePlayer();
        return true;
    }
    @Override public void onSurfaceTextureUpdated(android.graphics.SurfaceTexture st) {}
}
