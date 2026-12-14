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
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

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
                        }
                        return true;
                    }
                });
            }

            windowManager.addView(overlayView, createLayoutParams());
            isOverlayAdded = true;
        } catch (Exception ignored) {}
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
