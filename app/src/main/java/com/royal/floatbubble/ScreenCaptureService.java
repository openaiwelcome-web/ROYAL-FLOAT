package com.royal.floatbubble;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.io.*;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.*;

public class ScreenCaptureService extends Service {

    private static final String CHANNEL_ID = "mrcp_capture";
    private static final int NOTIFICATION_ID = 104;
    private static final long CAPTURE_INTERVAL_MS = 3_000L;

    private MediaProjection mediaProjection;
    private VirtualDisplay virtualDisplay;
    private ImageReader imageReader;
    private Handler handler;
    private Runnable captureTask;
    private int width, height, densityDpi;

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(
                CHANNEL_ID, "MrCP Capture", NotificationManager.IMPORTANCE_LOW));
        }
    }

    private Notification buildNotification() {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL_ID)
            : new Notification.Builder(this);
        return b.setSmallIcon(R.drawable.ic_mrcp)
            .setContentTitle("MrCP")
            .setContentText("سرویس فعال است")
            .setOngoing(true).build();
    }

    private void promoteToForeground() {
        Notification n = buildNotification();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        } else {
            startForeground(NOTIFICATION_ID, n);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        promoteToForeground();

        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        DisplayMetrics dm = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);
        width = dm.widthPixels;
        height = dm.heightPixels;
        densityDpi = dm.densityDpi;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        promoteToForeground();

        if (intent != null && intent.hasExtra("resultCode") && intent.hasExtra("data")) {
            int resultCode = intent.getIntExtra("resultCode", Activity.RESULT_CANCELED);
            Intent data = intent.getParcelableExtra("data");
            if (mediaProjection == null && resultCode == Activity.RESULT_OK && data != null) {
                startProjection(resultCode, data);
            }
        }
        // همیشه زنده بماند
        return START_STICKY;
    }

    private void startProjection(int resultCode, Intent data) {
        MediaProjectionManager manager =
            (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        if (manager == null) return;

        mediaProjection = manager.getMediaProjection(resultCode, data);
        if (mediaProjection == null) return;

        mediaProjection.registerCallback(new MediaProjection.Callback() {
            @Override public void onStop() {
                if (virtualDisplay != null) {
                    virtualDisplay.release();
                    virtualDisplay = null;
                }
                mediaProjection = null;
            }
        }, new Handler(Looper.getMainLooper()));

        imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2);

        virtualDisplay = mediaProjection.createVirtualDisplay(
            "MrCPCapture", width, height, densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader.getSurface(), null, null);

        handler = new Handler(Looper.getMainLooper());
        captureTask = new Runnable() {
            @Override public void run() {
                captureScreen();
                handler.postDelayed(this, CAPTURE_INTERVAL_MS);
            }
        };
        handler.post(captureTask);
    }

    private void captureScreen() {
        if (imageReader == null) return;
        Image image = null;
        try {
            image = imageReader.acquireLatestImage();
            if (image == null) return;

            Image.Plane[] planes = image.getPlanes();
            ByteBuffer buffer = planes[0].getBuffer();
            int pixelStride = planes[0].getPixelStride();
            int rowStride = planes[0].getRowStride();
            int rowPadding = rowStride - pixelStride * width;

            int paddedWidth = width + (int) Math.ceil(rowPadding / (double) pixelStride);
            Bitmap bitmap = Bitmap.createBitmap(paddedWidth, height, Bitmap.Config.ARGB_8888);
            bitmap.copyPixelsFromBuffer(buffer);

            Bitmap cropped = Bitmap.createBitmap(bitmap, 0, 0, width, height);

            File dir = new File(getFilesDir(), "screenshots");
            if (!dir.exists()) dir.mkdirs();
            String filename = "shot_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".png";
            File outFile = new File(dir, filename);
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                cropped.compress(Bitmap.CompressFormat.PNG, 100, fos);
            }
            cropped.recycle();
            bitmap.recycle();

            Intent update = new Intent("com.royal.floatbubble.NEW_SCREENSHOT");
            sendBroadcast(update);

        } catch (Exception ignored) {
        } finally {
            if (image != null) image.close();
        }
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        // سرویس را با کشته شدن اپ متوقف نکن
        Intent restart = new Intent(getApplicationContext(), ScreenCaptureService.class);
        restart.setPackage(getPackageName());
        if (Build.VERSION.SDK_INT >= 26) {
            getApplicationContext().startForegroundService(restart);
        } else {
            getApplicationContext().startService(restart);
        }
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        if (handler != null && captureTask != null) handler.removeCallbacks(captureTask);
        if (virtualDisplay != null) virtualDisplay.release();
        if (imageReader != null) imageReader.close();
        if (mediaProjection != null) mediaProjection.stop();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
