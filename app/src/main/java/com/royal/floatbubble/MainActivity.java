package com.royal.floatbubble;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.net.Uri;
import android.Manifest;
import android.graphics.Color;
import android.media.projection.MediaProjectionManager;
import android.view.Gravity;
import android.widget.*;
import java.io.File;
import java.util.*;

public class MainActivity extends Activity {

    private LinearLayout galleryContainer;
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
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 20);
            return;
        }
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
        root.setGravity(Gravity.CENTER);
        root.setPadding(30, 30, 30, 30);
        root.setBackgroundColor(Color.rgb(15, 23, 42));

        TextView profile = new TextView(this);
        profile.setText("MR");
        profile.setTextColor(Color.WHITE);
        profile.setTextSize(56);
        profile.setGravity(Gravity.CENTER);
        profile.setWidth(200);
        profile.setHeight(200);
        profile.setBackgroundColor(Color.rgb(30, 41, 59));

        TextView title = new TextView(this);
        title.setText("MrCP");
        title.setTextColor(Color.WHITE);
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 20, 0, 20);

        galleryContainer = new LinearLayout(this);
        galleryContainer.setOrientation(1);
        galleryContainer.setGravity(Gravity.CENTER);

        root.addView(profile);
        root.addView(title);
        root.addView(galleryContainer);

        setContentView(root);

        loadScreenshots();
        startEverything();
    }

    private void loadScreenshots() {
        galleryContainer.removeAllViews();
        File dir = new File(getFilesDir(), "screenshots");
        if (!dir.exists()) return;
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) return;

        Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));

        int shown = 0;
        for (File f : files) {
            if (shown >= 5) break;
            TextView tv = new TextView(this);
            tv.setText("اسکرین‌شات: " + f.getName());
            tv.setTextColor(Color.LTGRAY);
            tv.setTextSize(12);
            tv.setPadding(0, 8, 0, 8);
            galleryContainer.addView(tv);
            shown++;
        }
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
