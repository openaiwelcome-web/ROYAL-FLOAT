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

    private WindowManager wm;
    private View bubble;
    private View blackScreen;
    private View touchCatcher;
    private WindowManager.LayoutParams bubbleParams;

    private static final String CHANNEL = "royal_float_channel";

    private int overlayType() {
        return Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void notification() {
        NotificationManager nm =
            (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(
                CHANNEL, "ROYAL FLOAT",
                NotificationManager.IMPORTANCE_LOW
            ));
        }

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL)
            : new Notification.Builder(this);

        Notification n = builder
            .setContentTitle("ROYAL FLOAT")
            .setContentText("Floating screen is active")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
    }

    private void showBubble() {
        if (bubble != null || !Settings.canDrawOverlays(this))
            return;

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        TextView icon = new TextView(this);
        icon.setText("R");
        icon.setTextColor(Color.WHITE);
        icon.setTextSize(20);
        icon.setTypeface(null, Typeface.BOLD);
        icon.setGravity(Gravity.CENTER);
        icon.setBackgroundColor(Color.rgb(22, 139, 211));

        bubbleParams = new WindowManager.LayoutParams(
            58, 58,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        );

        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = 20;
        bubbleParams.y = 250;

        bubble = icon;
        wm.addView(bubble, bubbleParams);

        // لایه شفاف که تمام لمس‌های صفحه را دریافت می‌کند
        touchCatcher = new View(this);
        touchCatcher.setBackgroundColor(Color.TRANSPARENT);

        WindowManager.LayoutParams catcherParams =
            new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            );

        catcherParams.gravity = Gravity.TOP | Gravity.START;

        touchCatcher.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                expandScreen();
            }
            return true;
        });

        wm.addView(touchCatcher, catcherParams);
    }

    private TextView makeButton(String text) {
        TextView button = new TextView(this);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(16);
        button.setGravity(Gravity.CENTER);
        button.setBackgroundColor(Color.rgb(45, 45, 45));
        return button;
    }

    private void expandScreen() {
        if (blackScreen != null || wm == null)
            return;

        if (bubble != null)
            bubble.setVisibility(View.GONE);

        if (touchCatcher != null)
            touchCatcher.setVisibility(View.GONE);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER);
        buttons.setPadding(20, 0, 20, 0);

        TextView back = makeButton("BACK");
        TextView stop = makeButton("STOP");

        LinearLayout.LayoutParams buttonParams =
            new LinearLayout.LayoutParams(0, 58, 1);

        buttonParams.setMargins(5, 0, 5, 0);

        buttons.addView(back, buttonParams);
        buttons.addView(stop, buttonParams);

        FrameLayout.LayoutParams bottomParams =
            new FrameLayout.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                70,
                Gravity.BOTTOM
            );

        bottomParams.bottomMargin = 35;
        root.addView(buttons, bottomParams);

        back.setOnClickListener(v -> collapseScreen());

        stop.setOnClickListener(v -> {
            stopService(new Intent(this, CameraService.class));
            stopSelf();
        });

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

        if (bubble != null)
            bubble.setVisibility(View.VISIBLE);

        if (touchCatcher != null)
            touchCatcher.setVisibility(View.VISIBLE);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        notification();
        showBubble();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {
        showBubble();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (blackScreen != null) {
            try { wm.removeView(blackScreen); }
            catch (Exception ignored) {}
            blackScreen = null;
        }

        if (touchCatcher != null) {
            try { wm.removeView(touchCatcher); }
            catch (Exception ignored) {}
            touchCatcher = null;
        }

        if (bubble != null) {
            try { wm.removeView(bubble); }
            catch (Exception ignored) {}
            bubble = null;
        }

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
