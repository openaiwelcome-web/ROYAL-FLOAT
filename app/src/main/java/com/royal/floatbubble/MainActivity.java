package com.royal.floatbubble;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import android.view.Gravity;
import android.widget.*;
import java.io.File;
import java.util.Arrays;

public class MainActivity extends Activity {

    private GridLayout galleryGrid;
    private static final int REQ_SCREEN_CAPTURE = 500;
    private Handler refreshHandler = new Handler(Looper.getMainLooper());
    private Runnable refreshRunnable;

    private final BroadcastReceiver screenshotReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            loadScreenshots();
        }
    };

    private void startScreenCapture() {
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        if (mpm == null) return;
        startActivityForResult(mpm.createScreenCaptureIntent(), REQ_SCREEN_CAPTURE);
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
        startScreenCapture();

        // رفرش هر ۲ ثانیه برای اطمینان از نمایش عکس‌های جدید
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
            Intent svc = new Intent(this, ScreenCaptureService.class);
            svc.putExtra("resultCode", resultCode);
            svc.putExtra("data", data);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc); else startService(svc);
        }
    }
}
