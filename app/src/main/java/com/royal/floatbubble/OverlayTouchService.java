package com.royal.floatbubble;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.FrameLayout;
import android.widget.TextView;

public class OverlayTouchService extends Service {

    private static final String CHANNEL_ID = "mrcp_overlay";
    private static final int NOTIFICATION_ID = 105;

    private WindowManager windowManager;
    private FrameLayout ballView;
    private boolean added = false;

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(
                CHANNEL_ID, "MrCP Floating Ball", NotificationManager.IMPORTANCE_LOW));
        }
    }

    private Notification buildNotification() {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL_ID)
            : new Notification.Builder(this);
        return b.setSmallIcon(R.drawable.ic_mrcp)
            .setContentTitle("MrCP")
            .setContentText("دکمه شناور فعال است")
            .setOngoing(true).build();
    }

    private void promoteToForeground() {
        Notification n = buildNotification();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, n);
        } else {
            startForeground(NOTIFICATION_ID, n);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        promoteToForeground();

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        ballView = new FrameLayout(this);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Color.parseColor("#1E293B"));
        circle.setStroke(4, Color.parseColor("#60A5FA"));
        ballView.setBackground(circle);

        TextView tv = new TextView(this);
        tv.setText("MR");
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(18);
        tv.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams tvLp = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        );
        tv.setLayoutParams(tvLp);
        ballView.addView(tv);

        ballView.setOnTouchListener(new View.OnTouchListener() {
            private float downX, downY;
            private boolean moved = false;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        downY = event.getRawY();
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - downX;
                        float dy = event.getRawY() - downY;
                        if (Math.abs(dx) > 10 || Math.abs(dy) > 10) {
                            moved = true;
                            WindowManager.LayoutParams lp = (WindowManager.LayoutParams) ballView.getLayoutParams();
                            lp.x = (int) (lp.x + dx);
                            lp.y = (int) (lp.y + dy);
                            downX = event.getRawX();
                            downY = event.getRawY();
                            try { windowManager.updateViewLayout(ballView, lp); } catch (Exception ignored) {}
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) openApp();
                        return true;
                }
                return false;
            }
        });

        addBall();
    }

    private void addBall() {
        if (added || windowManager == null) return;
        try {
            int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

            int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;

            int size = (int) (60 * getResources().getDisplayMetrics().density);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                size, size, type, flags, PixelFormat.TRANSLUCENT
            );
            lp.gravity = Gravity.TOP | Gravity.END;
            lp.x = 20;
            lp.y = 200;

            windowManager.addView(ballView, lp);
            added = true;
        } catch (Exception ignored) {}
    }

    private void removeBall() {
        if (!added || windowManager == null || ballView == null) return;
        try { windowManager.removeView(ballView); } catch (Exception ignored) {}
        added = false;
    }

    private void openApp() {
        removeBall();
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(i);
        stopSelf();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        removeBall();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
