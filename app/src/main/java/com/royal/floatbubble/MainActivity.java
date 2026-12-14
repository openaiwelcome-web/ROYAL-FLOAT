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

    private void startCamera() {
        if (checkSelfPermission(Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[]{Manifest.permission.CAMERA}, 20);
            return;
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[]{Manifest.permission.POST_NOTIFICATIONS}, 30);
            return;
        }

        Intent i = new Intent(this, CameraService.class);
        if (Build.VERSION.SDK_INT >= 26)
            startForegroundService(i);
        else
            startService(i);
    }

    private void startBubble() {
        if (!Settings.canDrawOverlays(this)) {
            Intent i = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
            startActivity(i);
            return;
        }

        Intent i = new Intent(this, FloatingService.class);
        if (Build.VERSION.SDK_INT >= 26)
            startForegroundService(i);
        else
            startService(i);
    }

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(35, 35, 35, 35);
        layout.setBackgroundColor(Color.rgb(17,24,39));

        TextView title = new TextView(this);
        title.setText("ROYAL FLOAT");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);

        Button bubble = new Button(this);
        bubble.setText("ACTIVATE FLOATING ICON");
        bubble.setOnClickListener(v -> startBubble());

        Button camera = new Button(this);
        camera.setText("START FRONT CAMERA");
        camera.setOnClickListener(v -> startCamera());


        Button black = new Button(this);
        black.setText("BLACK SCREEN");
        black.setOnClickListener(v -> {
            startActivity(new Intent(this, BlackScreenActivity.class));
        });

        Button stop = new Button(this);
        stop.setText("STOP CAMERA");
        stop.setOnClickListener(v -> {
            stopService(new Intent(this, CameraService.class));
        });

        layout.addView(title);
        layout.addView(bubble);
        layout.addView(camera);\n        layout.addView(black);
        layout.addView(stop);

        setContentView(layout);
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);

        if (requestCode == 20 && results.length > 0 &&
            results[0] == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        }

        if (requestCode == 30 && results.length > 0 &&
            results[0] == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        }
    }
}
