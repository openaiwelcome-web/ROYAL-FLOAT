package com.royal.floatbubble;

import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.Color;
import android.content.pm.ServiceInfo;

public class ReminderService extends Service {

    private static final String SERVICE_CHANNEL = "royal_reminder_service";
    private static final String ALERT_CHANNEL = "royal_reminder_alert";
    private static final int SERVICE_ID = 101;
    private static final int ALERT_ID = 102;

    private Handler handler;
    private Runnable reminderTask;

    private void createChannels() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);

            NotificationChannel serviceChannel = new NotificationChannel(
                SERVICE_CHANNEL,
                "Reminder Service",
                NotificationManager.IMPORTANCE_LOW
            );
            serviceChannel.setDescription("Keeps reminders running");

            NotificationChannel alertChannel = new NotificationChannel(
                ALERT_CHANNEL,
                "ROYAL FLOAT Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            );
            alertChannel.setDescription("Periodic app reminders");
            alertChannel.enableVibration(true);

            nm.createNotificationChannel(serviceChannel);
            nm.createNotificationChannel(alertChannel);
        }
    }

    private Notification serviceNotification() {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, SERVICE_CHANNEL)
            : new Notification.Builder(this);

        return b
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("ROYAL FLOAT")
            .setContentText("Reminder service is active")
            .setOngoing(true)
            .build();
    }

    private void showReminder() {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, ALERT_CHANNEL)
            : new Notification.Builder(this);

        Notification n = b
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("ROYAL FLOAT")
            .setContentText("به اپلیکیشن سر بزن")
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setDefaults(Notification.DEFAULT_SOUND | Notification.DEFAULT_VIBRATE)
            .build();

        NotificationManager nm =
            (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        nm.notify(ALERT_ID, n);
    }

    private void startReminderLoop() {
        handler = new Handler(Looper.getMainLooper());

        reminderTask = new Runnable() {
            @Override
            public void run() {
                showReminder();
                handler.postDelayed(this, 10_000);
            }
        };

        handler.post(reminderTask);
    }

    @Override
    public void onCreate() {
        super.onCreate();

        createChannels();

        Notification notification = serviceNotification();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                SERVICE_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            );
        } else {
            startForeground(SERVICE_ID, notification);
        }

        startReminderLoop();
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
        if (handler != null && reminderTask != null)
            handler.removeCallbacks(reminderTask);

        super.onDestroy();
    }

    @Override
    public android.os.IBinder onBind(Intent intent) {
        return null;
    }
}
