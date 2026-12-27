# Live Wallpaper Engine

The launcher includes an optional live wallpaper layer for Android TV (API 23+). It is designed for low-memory TV boxes and does not add Gradle or third-party runtime dependencies.

## Launcher wallpaper modes

Open **Settings → Appearance & Scenes → Live Wallpaper**:

- **Off**: keep the existing static wallpaper and Night Scenes unchanged.
- **Video wallpaper**: choose a local MP4 from internal storage or a USB drive. The video loops silently behind the launcher UI.
- **Rain, Snow, Fog, Aurora, Embers**: lightweight Canvas effects layered over the existing wallpaper.

The video is decoded by Android's platform MediaPlayer using a TextureView surface. It is muted, loops, and is released when the launcher pauses or the surface is destroyed. If the selected video cannot be opened, the launcher falls back to the existing static wallpaper.

On Night Scenes, the animated layer is drawn beneath the existing clock and foreground UI. Scene shade gradients and glass rendering remain active.

## Android system wallpaper

Choose **Preview Android live wallpaper** from the same settings section to open the Android live wallpaper preview for tvOS Live Wallpaper. The service supports both the selected local video and the animated effects. Some Android TV firmware builds omit the system live-wallpaper picker or disable live wallpapers; on those devices, use the launcher's integrated wallpaper mode.

## Performance notes

- Effects are capped at approximately 12–15 frames per second.
- Particle counts are fixed and small; drawing uses Canvas primitives rather than full-screen animated bitmaps.
- No animation callbacks run while the launcher or system wallpaper is hidden.
- The video decoder is released on launcher pause and when the wallpaper surface is destroyed.
- Prefer 720p H.264 MP4 for 1 GB RAM boxes. 1080p may work when the device's hardware decoder supports it; 4K video is not recommended.
- Live wallpaper is opt-in. The default remains **Off**, preserving the launcher's existing idle behavior and memory use.

## Troubleshooting

- If a USB video disappears after unplugging the drive, reconnect the drive and choose the video again.
- If a vendor file picker cannot grant persistent access, keep the selected USB drive connected.
- If a video has no image or playback fails, select another MP4 encoded with H.264/AAC (audio is muted).
- If the Android system preview is unavailable, the TV firmware likely does not expose the live wallpaper chooser. The in-launcher mode remains available.