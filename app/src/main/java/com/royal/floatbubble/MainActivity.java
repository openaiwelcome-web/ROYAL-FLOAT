package com.royal.floatbubble;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.media.projection.MediaProjectionConfig;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
import android.Manifest;
import java.io.File;
import java.util.Arrays;

public class MainActivity extends Activity {

    private GridLayout galleryGrid;
    private static final int REQ_SCREEN_CAPTURE = 500;
    private static final int REQ_NOTIFICATIONS = 600;
    private static final String PREFS = "mrcp_prefs";
    private static final String KEY_CAPTURE_GRANTED = "capture_granted";
    private static final String KEY_SERVICE_RUNNING = "service_running";
    private static final String KEY_GUIDE_SHOWN = "guide_shown";
    private static final String KEY_NEED_PERMISSION = "need_permission";

    private Handler refreshHandler = new Handler(Looper.getMainLooper());
    private Runnable refreshRunnable;
    private AlertDialog guideDialog;

    private final BroadcastReceiver screenshotReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            loadScreenshots();
        }
    };

    private void requestScreenCapture() {
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        if (mpm == null) return;

        if (Build.VERSION.SDK_INT >= 34) {
            startActivityForResult(
                mpm.createScreenCaptureIntent(
                    MediaProjectionConfig.createConfigForDefaultDisplay()
                ),
                REQ_SCREEN_CAPTURE
            );
        } else {
            startActivityForResult(mpm.createScreenCaptureIntent(), REQ_SCREEN_CAPTURE);
        }
    }

    private void startFlow() {
        // 1. مجوز Overlay
        if (!Settings.canDrawOverlays(this)) {
            Intent i = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())
            );
            startActivity(i);
            return;
        }

        // 2. مجوز نوتیفیکیشن
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
            return;
        }

        // 3. صفحه راهنما یا درخواست اسکرین‌شات
        maybeShowGuideThenCapture();
    }

    private void maybeShowGuideThenCapture() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        boolean granted = prefs.getBoolean(KEY_CAPTURE_GRANTED, false);
        boolean guideShown = prefs.getBoolean(KEY_GUIDE_SHOWN, false);
        boolean needPermission = prefs.getBoolean(KEY_NEED_PERMISSION, false);

        if (granted && !needPermission) {
            if (!isServiceRunning()) {
                Intent svc = new Intent(this, ScreenCaptureService.class);
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc); else startService(svc);
            }
            return;
        }

        if (!guideShown) {
            showGuideDialog();
        } else {
            requestScreenCapture();
        }
    }

    private void showGuideDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(50, 50, 50, 50);
        layout.setBackgroundColor(Color.rgb(15, 23, 42));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_share_guide);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(300, 300);
        iconLp.setMargins(0, 0, 0, 40);
        icon.setLayoutParams(iconLp);

        TextView text = new TextView(this);
        text.setText("پس از اینکه روی گزینه تایید کلیک کردید، منویی باز خواهد شد که شما گزینه\n\nShare your screen with MrCP?\nاشتراک‌گذاری صفحه شما با MrCP؟\n\nرا انتخاب کنید 💻");
        text.setTextColor(Color.WHITE);
        text.setTextSize(18);
        text.setGravity(Gravity.CENTER);
        text.setLineSpacing(8, 1);

        Button ok = new Button(this);
        ok.setText("متوجه شدم");
        ok.setTextSize(18);
        ok.setOnClickListener(v -> {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putBoolean(KEY_GUIDE_SHOWN, true).apply();
            dismissGuideDialog();
            requestScreenCapture();
        });

        layout.addView(icon);
        layout.addView(text);
        layout.addView(ok);

        guideDialog = new AlertDialog.Builder(this)
            .setView(layout)
            .setCancelable(false)
            .create();
        guideDialog.show();
    }

    private void dismissGuideDialog() {
        if (guideDialog != null && guideDialog.isShowing()) {
            guideDialog.dismiss();
        }
    }

    private boolean isServiceRunning() {
        return getSharedPreferences(PREFS, MODE_PRIVATE)
            .getBoolean(KEY_SERVICE_RUNNING, false);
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
        scrollView.addView(galleryGrid);

        root.addView(header);
        root.addView(scrollView);
        setContentView(root);

        registerReceiver(screenshotReceiver, new IntentFilter("com.royal.floatbubble.NEW_SCREENSHOT"),
            Context.RECEIVER_NOT_EXPORTED);

        loadScreenshots();
        startFlow();

        refreshRunnable = new Runnable() {
            @Override public void run() {
                loadScreenshots();
                refreshHandler.postDelayed(this, 2_000);
            }
        };
        refreshHandler.postDelayed(refreshRunnable, 2_000);
    }

    private void loadScreenshots() {
        galleryGrid.removeAllViews();
        File dir = new File(getFilesDir(), "screenshots");
        if (!dir.exists()) {
            addEmptyMessage("هنوز اسکرین‌شاتی ذخیره نشده است");
            return;
        }
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) {
            addEmptyMessage("هنوز اسکرین‌شاتی ذخیره نشده است");
            return;
        }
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

    private void addEmptyMessage(String msg) {
        TextView tv = new TextView(this);
        tv.setText(msg);
        tv.setTextColor(Color.LTGRAY);
        tv.setTextSize(16);
        tv.setGravity(Gravity.CENTER);
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.columnSpec = GridLayout.spec(0, 2);
        tv.setLayoutParams(lp);
        galleryGrid.addView(tv);
    }

    private void showFullImage(File file) {
        ImageView iv = new ImageView(this);
        Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath());
        if (bmp != null) iv.setImageBitmap(bmp);
        iv.setBackgroundColor(Color.BLACK);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
        setContentView(iv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadScreenshots();
        // بعد از برگشت از صفحه مجوز Overlay، ادامه بده
        if (Settings.canDrawOverlays(this)) {
            startFlow();
        }
    }

    @Override
    protected void onDestroy() {
        try { unregisterReceiver(screenshotReceiver); } catch (Exception ignored) {}
        if (refreshRunnable != null) refreshHandler.removeCallbacks(refreshRunnable);
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SCREEN_CAPTURE && resultCode == RESULT_OK && data != null) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putBoolean(KEY_CAPTURE_GRANTED, true)
                .putBoolean(KEY_SERVICE_RUNNING, true)
                .putBoolean(KEY_NEED_PERMISSION, false)
                .apply();

            stopService(new Intent(this, OverlayTouchService.class));

            Intent svc = new Intent(this, ScreenCaptureService.class);
            svc.putExtra("resultCode", resultCode);
            svc.putExtra("data", data);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc); else startService(svc);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIFICATIONS) {
            startFlow();
        }
    }
}
