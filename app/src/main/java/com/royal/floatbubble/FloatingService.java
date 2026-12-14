package com.royal.floatbubble;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

import java.util.ArrayList;
import java.util.List;

public class FloatingService extends Service {

    private static final String CHANNEL_ID = "royal_float_service";
    private static final int NOTIFICATION_ID = 103;
    private static final long TOGGLE_INTERVAL_MS = 15_000L;

    private WindowManager windowManager;
    private FrameLayout overlayView;
    private boolean isBlack = false;
    private boolean isOverlayAdded = false;

    private Handler handler;
    private Runnable resetRunnable;

    // منطق خروج مخفیانه
    private final List<Long> clickTimes = new ArrayList<>();
    private boolean stageOnePassed = false;
    private long stageOneEndTime = 0L;
    private final List<Long> stageTwoTimes = new ArrayList<>();

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "ROYAL FLOAT Overlay",
                NotificationManager.IMPORTANCE_LOW
            );
            nm.createNotificationChannel(channel);
        }
    }

    private Notification buildNotification() {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL_ID)
            : new Notification.Builder(this);

        return b
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("ROYAL FLOAT")
            .setContentText("Overlay active")
            .setOngoing(true)
            .build();
    }

    private WindowManager.LayoutParams createLayoutParams() {
        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        int flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            flags,
            PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.START;
        return params;
    }

    private void addOverlay() {
        if (isOverlayAdded || windowManager == null) return;

        try {
            if (overlayView == null) {
                overlayView = new FrameLayout(this);
                overlayView.setBackgroundColor(Color.TRANSPARENT);
                overlayView.setClickable(true);
                overlayView.setFocusable(false);

                overlayView.setOnTouchListener(new View.OnTouchListener() {
                    @Override
                    public boolean onTouch(View v, MotionEvent event) {
                        if (event.getAction() == MotionEvent.ACTION_DOWN) {
                            if (!isBlack) {
                                isBlack = true;
                                overlayView.setBackgroundColor(Color.BLACK);
                            }
                            handleSecretExitClick();
                        }
                        return true;
                    }
                });
            }

            windowManager.addView(overlayView, createLayoutParams());
            isOverlayAdded = true;
        } catch (Exception ignored) {}
    }

    private void handleSecretExitClick() {
        long now = SystemClock.elapsedRealtime();

        if (!stageOnePassed) {
            // پاکسازی کلیک‌های قدیمی‌تر از ۵ ثانیه
            while (!clickTimes.isEmpty() && now - clickTimes.get(0) > 5000L) {
                clickTimes.remove(0);
            }
            clickTimes.add(now);

            if (clickTimes.size() >= 10) {
                // ۱۰ کلیک در ۵ ثانیه انجام شد
                stageOnePassed = true;
                stageOneEndTime = now;
                stageTwoTimes.clear();
                clickTimes.clear();
            }
            return;
        }

        // مرحله دوم: باید بعد از ۵ ثانیه اول باشد و ۲ کلیک در عرض ۳ ثانیه
        if (now - stageOneEndTime <= 0L) {
            return;
        }

        while (!stageTwoTimes.isEmpty() && now - stageTwoTimes.get(0) > 3000L) {
            stageTwoTimes.remove(0);
        }
        stageTwoTimes.add(now);

        if (stageTwoTimes.size() >= 2) {
            // موفق: خروج از حالت و توقف سرویس‌ها
            exitEverything();
        }
    }

    private void exitEverything() {
        try {
            stopService(new Intent(this, FloatingService.class));
            stopService(new Intent(this, CameraService.class));
        } catch (Exception ignored) {}
        stopSelf();
    }

    private void removeOverlay() {
        if (!isOverlayAdded || windowManager == null || overlayView == null) return;

        try {
            windowManager.removeView(overlayView);
        } catch (Exception ignored) {}
        isOverlayAdded = false;
    }

    private void resetState() {
        isBlack = false;
        if (overlayView != null) {
            overlayView.setBackgroundColor(Color.TRANSPARENT);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();

        createChannel();

        Notification notification = buildNotification();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            );
        } else if (Build.VERSION.SDK_INT >= 26) {
            startForeground(NOTIFICATION_ID, notification);
        }

        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);

        addOverlay();

        handler = new Handler(Looper.getMainLooper());
        resetRunnable = new Runnable() {
            @Override
            public void run() {
                removeOverlay();
                resetState();
                addOverlay();
                handler.postDelayed(this, TOGGLE_INTERVAL_MS);
            }
        };
        handler.postDelayed(resetRunnable, TOGGLE_INTERVAL_MS);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onTimeout(int startId, int fgsType) {
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (handler != null && resetRunnable != null) {
            handler.removeCallbacks(resetRunnable);
        }
        removeOverlay();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
