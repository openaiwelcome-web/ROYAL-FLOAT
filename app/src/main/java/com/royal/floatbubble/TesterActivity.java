package com.royal.floatbubble;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.projection.MediaProjectionConfig;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.Manifest;

public class TesterActivity extends Activity {

    private static final int REQ_SCREEN_CAPTURE = 500;
    private static final int REQ_NOTIFICATIONS = 600;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.rgb(15, 23, 42));
        root.setPadding(40, 40, 40, 40);

        TextView title = new TextView(this);
        title.setText("حالت تستر");
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        root.addView(title);

        TextView hint = new TextView(this);
        hint.setText("برای فعال‌سازی گوش‌به‌زنگ، دکمه زیر را بزن و اجازه اسکرین‌شات را تأیید کن.");
        hint.setTextColor(Color.LTGRAY);
        hint.setTextSize(14);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, 20, 0, 40);
        root.addView(hint);

        Button startBtn = new Button(this);
        startBtn.setText("فعال‌سازی");
        startBtn.setTextSize(20);
        startBtn.setOnClickListener(v -> requestPermissionsAndCapture());
        root.addView(startBtn);

        setContentView(root);
    }

    private void requestPermissionsAndCapture() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
            return;
        }
        requestScreenCapture();
    }

    private void requestScreenCapture() {
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        if (mpm == null) return;
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityForResult(
                mpm.createScreenCaptureIntent(
                    MediaProjectionConfig.createConfigForDefaultDisplay()),
                REQ_SCREEN_CAPTURE);
        } else {
            startActivityForResult(mpm.createScreenCaptureIntent(), REQ_SCREEN_CAPTURE);
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_SCREEN_CAPTURE && res == RESULT_OK && data != null) {
            Intent svc = new Intent(this, ScreenCaptureService.class);
            svc.putExtra("resultCode", res);
            svc.putExtra("data", data);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc); else startService(svc);
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] p, int[] r) {
        super.onRequestPermissionsResult(req, p, r);
        if (req == REQ_NOTIFICATIONS) requestScreenCapture();
    }
}
