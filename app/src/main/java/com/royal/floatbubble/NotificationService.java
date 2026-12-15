package com.royal.floatbubble;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

public class NotificationService extends Service {

    private static final String CHANNEL_ID = "mrcp_chat";
    private static final int FOREGROUND_ID = 500;
    private static final String API = "https://mr-royalshop.com/api.php?action=get_public_msgs";
    private Handler handler;
    private Runnable pollTask;
    private String lastSeenId = "";

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "Chat Messages", NotificationManager.IMPORTANCE_HIGH);
            ch.enableVibration(true);
            ch.setDescription("پیام‌های چت MrCP");
            nm.createNotificationChannel(ch);
        }
    }

    @Override public void onCreate() {
        super.onCreate();
        createChannel();

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL_ID)
            : new Notification.Builder(this);
        Notification n = b.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("MrCP")
            .setContentText("در حال گوش دادن به پیام‌ها...")
            .setOngoing(true)
            .build();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(FOREGROUND_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(FOREGROUND_ID, n);
        }

        handler = new Handler(Looper.getMainLooper());
        pollTask = new Runnable() {
            @Override public void run() {
                pollMessages();
                handler.postDelayed(this, 2000);
            }
        };
        handler.postDelayed(pollTask, 2000);
    }

    private void pollMessages() {
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(API).openConnection();
                c.setConnectTimeout(3000);
                c.setReadTimeout(3000);
                if (c.getResponseCode() != 200) return;
                BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
                r.close();

                JSONObject root = new JSONObject(sb.toString());
                if (!root.optBoolean("success")) return;
                JSONArray arr = root.optJSONArray("data");
                if (arr == null) return;

                // پیام‌ها را از آخر به اول بررسی کن تا آخرین پیام را پیدا کنی
                String newestId = lastSeenId;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject m = arr.optJSONObject(i);
                    if (m == null) continue;
                    if (m.optInt("is_deleted", 0) == 1) continue;
                    String id = m.optString("id", "");
                    if (id.isEmpty()) continue;
                    if (id.equals(lastSeenId)) continue;
                    if (newestId.isEmpty() || id.compareTo(newestId) > 0) {
                        newestId = id;
                        String sender = m.optString("display_name", "کاربر");
                        String content = m.optString("content", "");
                        if (!content.isEmpty()) {
                            showChatNotification(sender, content);
                        }
                    }
                }
                if (!newestId.isEmpty()) lastSeenId = newestId;
            } catch (Exception ignored) {}
        }).start();
    }

    private void showChatNotification(String sender, String message) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, flags);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL_ID)
            : new Notification.Builder(this);
        Notification n = b.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(sender)
            .setContentText(message)
            .setStyle(new Notification.BigTextStyle().bigText(message))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setDefaults(Notification.DEFAULT_ALL)
            .build();
        nm.notify((int) System.currentTimeMillis(), n);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
