package com.example.videowallpaper;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class MainActivity extends Activity {
    private static final int PICK_VIDEO = 1;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setFitsSystemWindows(true);

        root.addView(button("1. Pilih video", v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("video/*");
            startActivityForResult(i, PICK_VIDEO);
        }));
        root.addView(button("2. Pasang sebagai wallpaper", v -> apply()));
        setContentView(root);
    }

    private Button button(String text, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(listener);
        return b;
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_VIDEO || result != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        toast("Menyalin video...");
        new Thread(() -> {
            File temp = new File(getFilesDir(), "video.tmp");
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                Files.copy(in, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
                Files.move(temp.toPath(), new File(getFilesDir(), "video").toPath(),
                        StandardCopyOption.REPLACE_EXISTING);
                runOnUiThread(() -> toast("Video siap"));
            } catch (Exception e) {
                runOnUiThread(() -> toast("Gagal menyalin video"));
            }
        }).start();
    }

    private void apply() {
        if (!new File(getFilesDir(), "video").exists()) {
            toast("Pilih video dulu");
            return;
        }
        // Jalur 1: langsung ke pratinjau wallpaper aplikasi ini
        Intent direct = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
        direct.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                new ComponentName(this, VideoWallpaperService.class));
        if (tryStart(direct)) return;

        // Jalur 2: daftar live wallpaper bawaan HP
        if (tryStart(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))) {
            toast("Pilih Video Wallpaper di daftar");
            return;
        }

        // Jalur 3: menu wallpaper umum
        if (tryStart(new Intent(Intent.ACTION_SET_WALLPAPER))) {
            toast("Cari menu Live Wallpaper, lalu pilih Video Wallpaper");
            return;
        }

        boolean feature = getPackageManager()
                .hasSystemFeature(PackageManager.FEATURE_LIVE_WALLPAPER);
        new AlertDialog.Builder(this)
                .setTitle("Tidak bisa membuka pemasang wallpaper")
                .setMessage("Screenshot pesan ini.\n\nHP: " + Build.MANUFACTURER + " " + Build.MODEL
                        + "\nAndroid: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"
                        + "\nDukungan live wallpaper: " + (feature ? "ada" : "tidak ada"))
                .setPositiveButton("OK", null)
                .show();
    }

    private boolean tryStart(Intent intent) {
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
