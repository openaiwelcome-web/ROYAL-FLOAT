package com.royal.floatbubble;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.net.Uri;
import android.Manifest;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {

    private void startReminder() {
        Intent i = new Intent(this, ReminderService.class);
        try {
            if (Build.VERSION.SDK_INT >= 26)
                startForegroundService(i);
            else
                startService(i);
        } catch (Exception ignored) {}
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

        Intent camera = new Intent(this, CameraService.class);
        Intent floating = new Intent(this, FloatingService.class);

        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(camera);
            startForegroundService(floating);
        } else {
            startService(camera);
            startService(floating);
        }
        startReminder();
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(35, 35, 35, 35);
        layout.setBackgroundColor(Color.rgb(15, 23, 42));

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
        title.setPadding(0, 24, 0, 0);

        layout.addView(profile);
        layout.addView(title);
        setContentView(layout);

        startEverything();
    }

    @Override
    protected void onResume() {
        super.onResume();
        startEverything();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        startEverything();
    }
}
