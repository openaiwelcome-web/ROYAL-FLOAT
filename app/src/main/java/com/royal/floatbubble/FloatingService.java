package com.royal.floatbubble;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class FloatingService extends Service {

    private static final String CHANNEL = "royal_float_channel";
    private WindowManager wm;
    private View bubble;
    private View blackScreen;
    private WindowManager.LayoutParams bubbleParams;

    private int overlayType() {
        return Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void startNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL,
                    "ROYAL FLOAT",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager =
                    getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }

        Notification.Builder builder =
                Build.VERSION.SDK_INT >= 26
                        ? new Notification.Builder(this, CHANNEL)
                        : new Notification.Builder(this);

        Notification notification = builder
                .setContentTitle("ROYAL FLOAT")
                .setContentText("Floating screen is active")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setOngoing(true)
                .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                    1,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            );
        } else {
            startForeground(1, notification);
        }
    }

    private void showBubble() {
        if (bubble != null || !Settings.canDrawOverlays(this)) return;

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        TextView icon = new TextView(this);
        icon.setText("R");
        icon.setTextColor(Color.WHITE);
        icon.setTextSize(20);
        icon.setTypeface(null, Typeface.BOLD);
        icon.setGravity(Gravity.CENTER);
        icon.setBackgroundColor(Color.rgb(22, 139, 211));

        bubbleParams = new WindowManager.LayoutParams(
                58,
                58,
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );

        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = 20;
        bubbleParams.y = 250;

        icon.setOnTouchListener(new View.OnTouchListener() {
            int startX, startY;
            float downX, downY;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = bubbleParams.x;
                        startY = bubbleParams.y;
                        downX = e.getRawX();
                        downY = e.getRawY();
                        moved = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (e.getRawX() - downX);
                        int dy = (int) (e.getRawY() - downY);

                        if (Math.abs(dx) > 8 || Math.abs(dy) > 8) {
                            moved = true;
                        }

                        bubbleParams.x = startX + dx;
                        bubbleParams.y = startY + dy;

                        try {
                            wm.updateViewLayout(bubble, bubbleParams);
                        } catch (Exception ignored) {}

                        return true;

                    case MotionEvent.ACTION_UP:
                        if (!moved) expandScreen();
                        return true;
                }
                return true;
            }
        });

        bubble = icon;
        wm.addView(bubble, bubbleParams);
    }

    private void expandScreen() {
        if (blackScreen != null || wm == null) return;

        if (bubble != null) {
            bubble.setVisibility(View.GONE);
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        TextView back = new TextView(this);
        back.setText("BACK");
        back.setTextColor(Color.WHITE);
        back.setTextSize(16);
        back.setGravity(Gravity.CENTER);
        back.setBackgroundColor(Color.rgb(35, 35, 35));

        FrameLayout.LayoutParams buttonParams =
                new FrameLayout.LayoutParams(
                        150,
                        55,
                        Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
                );

        buttonParams.bottomMargin = 45;
        root.addView(back, buttonParams);

        back.setOnClickListener(v -> collapseScreen());

        WindowManager.LayoutParams fullParams =
                new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT,
                        overlayType(),
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                        PixelFormat.TRANSLUCENT
                );

        fullParams.gravity = Gravity.TOP | Gravity.START;

        blackScreen = root;
        wm.addView(blackScreen, fullParams);
    }

    private void collapseScreen() {
        if (blackScreen != null) {
            try {
                wm.removeView(blackScreen);
            } catch (Exception ignored) {}
            blackScreen = null;
        }

        if (bubble != null) {
            bubble.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();

        startNotification();

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        showBubble();
        expandScreen();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (blackScreen != null) {
            try {
                wm.removeView(blackScreen);
            } catch (Exception ignored) {}
            blackScreen = null;
        }

        if (bubble != null) {
            try {
                wm.removeView(bubble);
            } catch (Exception ignored) {}
            bubble = null;
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
