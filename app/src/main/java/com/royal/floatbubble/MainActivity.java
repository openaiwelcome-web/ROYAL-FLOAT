package com.royal.floatbubble;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.Manifest;

import java.io.File;
import java.util.Arrays;

public class MainActivity extends Activity {

    private GridLayout galleryGrid;
    private static final int REQ_SCREEN_CAPTURE = 500;

    private void startReminder() {
        Intent i = new Intent(this, ReminderService.class);
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        } catch (Exception ignored) {}
    }

    private void startScreenCapture() {
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        if (mpm == null) return;
        Intent captureIntent = mpm.createScreenCaptureIntent();
        startActivityForResult(captureIntent, REQ_SCREEN_CAPTURE);
    }

    private void startEverything() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 30);
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
            startActivity(i);
            return;
        }

        Intent floating = new Intent(this, FloatingService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(floating); else startService(floating);
        startReminder();
        startScreenCapture();
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setBackgroundColor(Color.rgb(15, 23, 42));
        root.setPadding(20, 20, 20, 20);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, 20);

        TextView profile = new TextView(this);
        profile.setText("MR");
        profile.setTextColor(Color.WHITE);
        profile.setTextSize(32);
        profile.setGravity(Gravity.CENTER);
        profile.setWidth(120);
        profile.setHeight(120);
        profile.setBackgroundColor(Color.rgb(30, 41, 59));

        TextView title = new TextView(this);
        title.setText("MrCP");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setPadding(20, 0, 0, 0);

        header.addView(profile);
        header.addView(title);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        galleryGrid = new GridLayout(this);
        galleryGrid.setColumnCount(2);
        galleryGrid.setPadding(0, 0, 0, 0);

        scrollView.addView(galleryGrid);

        root.addView(header);
        root.addView(scrollView);

        setContentView(root);

        loadScreenshots();
        startEverything();
    }

    private void loadScreenshots() {
        galleryGrid.removeAllViews();
        File dir = new File(getFilesDir(), "screenshots");
        if (!dir.exists()) return;
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) return;

        Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int imageSize = (screenWidth - 60) / 2;

        for (File f : files) {
            ImageView iv = new ImageView(this);
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (bmp == null) continue;
            iv.setImageBitmap(bmp);

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = imageSize;
            lp.height = imageSize;
            lp.setMargins(8, 8, 8, 8);
            iv.setLayoutParams(lp);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);

            iv.setOnClickListener(v -> showFullImage(f));

            galleryGrid.addView(iv);
        }
    }

    private void showFullImage(File file) {
        ImageView iv = new ImageView(this);
        Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath());
        if (bmp != null) iv.setImageBitmap(bmp);
        iv.setBackgroundColor(Color.BLACK);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setOnClickListener(v -> {
            // بازگشت به گالری
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
        setContentView(iv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadScreenshots();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SCREEN_CAPTURE && resultCode == RESULT_OK && data != null) {
            Intent svc = new Intent(this, ScreenCaptureService.class);
            svc.putExtra("resultCode", resultCode);
            svc.putExtra("data", data);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc); else startService(svc);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        startEverything();
    }
}
