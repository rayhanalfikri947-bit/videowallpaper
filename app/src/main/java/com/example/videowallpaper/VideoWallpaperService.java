package com.example.videowallpaper;

import android.media.MediaPlayer;
import android.service.wallpaper.WallpaperService;
import android.util.Log;
import android.view.SurfaceHolder;

import java.io.File;

public class VideoWallpaperService extends WallpaperService {
    @Override
    public Engine onCreateEngine() {
        return new VideoEngine();
    }

    private class VideoEngine extends Engine {
        private MediaPlayer player;
        private long loadedVersion;

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            super.onSurfaceChanged(holder, format, w, h);
            start();
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            if (!visible) {
                if (player != null) player.pause();
            } else if (player == null || video().lastModified() != loadedVersion) {
                start();
            } else {
                player.start();
            }
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            release();
            super.onSurfaceDestroyed(holder);
        }

        @Override
        public void onDestroy() {
            release();
            super.onDestroy();
        }

        private File video() {
            return new File(getFilesDir(), "video");
        }

        private void start() {
            release();
            File file = video();
            if (!file.exists() || !getSurfaceHolder().getSurface().isValid()) return;
            try {
                player = new MediaPlayer();
                // setSurface, bukan setDisplay: setDisplay crash di WallpaperService
                player.setSurface(getSurfaceHolder().getSurface());
                player.setDataSource(file.getAbsolutePath());
                player.setLooping(true);
                player.setVolume(0f, 0f);
                player.prepare();
                player.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING);
                loadedVersion = file.lastModified();
                if (isVisible()) player.start();
            } catch (Exception e) {
                Log.e("VideoWallpaper", "Gagal memutar video", e);
                release();
            }
        }

        private void release() {
            if (player != null) {
                player.release();
                player = null;
            }
        }
    }
}
