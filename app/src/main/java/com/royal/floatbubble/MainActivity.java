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

    private Button toggleButton;
    private Button hideButton;
    private boolean running;
    private boolean startRequested = false;

    private void updateButton() {
        if (toggleButton != null)
            toggleButton.setText(running ? "STOP" : "START");
    }

    private void startReminder() {
        Intent i = new Intent(this, ReminderService.class);

        try {
            if (Build.VERSION.SDK_INT >= 26)
                startForegroundService(i);
            else
                startService(i);
        } catch (Exception e) {
            Toast.makeText(this, "Reminder could not start",
                Toast.LENGTH_LONG).show();
        }
    }

    private void requestReminderPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                new String[]{Manifest.permission.POST_NOTIFICATIONS}, 40
            );
        } else {
            startReminder();
        }
    }

    private void openHideSettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_SETTINGS);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open settings",
                Toast.LENGTH_SHORT).show();
        }
    }

    private void startEverything() {
        if (checkSelfPermission(Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[]{Manifest.permission.CAMERA}, 20
            );
            return;
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[]{Manifest.permission.POST_NOTIFICATIONS}, 30
            );
            return;
        }

        if (!Settings.canDrawOverlays(this)) {
            Intent i = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())
            );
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

        running = true;
        startRequested = false;
        updateButton();
    }

    private void stopEverything() {
        stopService(new Intent(this, CameraService.class));
        stopService(new Intent(this, FloatingService.class));

        running = false;
        startRequested = false;
        updateButton();
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        running = false;

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(35, 35, 35, 35);
        layout.setBackgroundColor(Color.rgb(17, 24, 39));

        TextView title = new TextView(this);
        title.setText("ROYAL FLOAT");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);

        toggleButton = new Button(this);
        toggleButton.setTextSize(18);
        updateButton();

        toggleButton.setOnClickListener(v -> {
            if (running) {
                stopEverything();
            } else {
                startRequested = true;
                startEverything();
            }
        });

        hideButton = new Button(this);
        hideButton.setText("HIDE APP");
        hideButton.setTextSize(16);
        hideButton.setOnClickListener(v -> openHideSettings());

        layout.addView(title);
        layout.addView(toggleButton);
        layout.addView(hideButton);

        setContentView(layout);

        requestReminderPermission();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (startRequested && Settings.canDrawOverlays(this))
            startEverything();
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode, String[] permissions, int[] results) {

        super.onRequestPermissionsResult(requestCode, permissions, results);

        if (requestCode == 40) {
            if (results.length > 0 &&
                results[0] == PackageManager.PERMISSION_GRANTED) {
                startReminder();
            } else {
                Toast.makeText(this,
                    "Notification permission is required",
                    Toast.LENGTH_LONG).show();
            }
            return;
        }

        if (results.length > 0 &&
            results[0] == PackageManager.PERMISSION_GRANTED) {
            startEverything();
        } else {
            startRequested = false;
        }
    }
}
