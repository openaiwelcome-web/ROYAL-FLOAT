package com.royal.floatbubble;

import android.app.*;
import android.content.*;
import android.os.*;
import org.json.JSONArray;
import org.json.JSONObject;

public class NotificationService extends Service {
    private static final String CH = "mrcp_chat";
    private static final int NOTIF_ID = 500;
    private Handler handler;
    private String lastSeenId = "";
    private String mySession = "";

    @Override public void onCreate() {
        super.onCreate();
        mySession = Prefs.getSession(this);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            NotificationChannel ch = new NotificationChannel(CH, "Chat Messages", NotificationManager.IMPORTANCE_HIGH);
            ch.enableVibration(true);
            nm.createNotificationChannel(ch);
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CH) : new Notification.Builder(this);
        Notification n = b.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("MrCP")
            .setContentText("در حال گوش دادن به پیام‌ها...")
            .setOngoing(true).build();
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(NOTIF_ID, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        else
            startForeground(NOTIF_ID, n);

        handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(pollTask, 2000);
    }

    private Runnable pollTask = new Runnable() {
        @Override public void run() {
            Api.get("get_public_msgs", json -> {
                if (json == null) { handler.postDelayed(this, 2000); return; }
                if (json.optBoolean("success")) {
                    JSONArray arr = json.optJSONArray("data");
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject m = arr.optJSONObject(i);
                            if (m == null) continue;
                            if (m.optInt("is_deleted", 0) == 1) continue;
                            String id = m.optString("id", "");
                            if (id.isEmpty() || id.equals(lastSeenId)) continue;
                            if (m.optString("session_id", "").equals(mySession)) continue;
                            showNotif(m.optString("display_name", "کاربر"),
                                      m.optString("content", ""));
                            lastSeenId = id;
                        }
                    }
                }
                handler.postDelayed(this, 2000);
            });
        }
    };

    private void showNotif(String sender, String message) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Intent open = new Intent(this, ChatActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, flags);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CH) : new Notification.Builder(this);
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

    @Override public int onStartCommand(Intent i, int f, int s) { return START_STICKY; }
    @Override public IBinder onBind(Intent i) { return null; }
}
