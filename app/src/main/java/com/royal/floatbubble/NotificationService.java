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
import java.util.*;

public class NotificationService extends Service {

    private static final String CHANNEL_ID = "mrcp_chat";
    private static final String SILENT_CHANNEL = "mrcp_silent";
    private static final int FOREGROUND_ID = 500;
    private static final String API = "https://mr-royalshop.com/api.php?action=get_public_msgs";

    private Handler handler;
    private Runnable pollTask;
    private boolean firstPollDone = false;
    private Set<String> seenIds = new HashSet<>();

    private void createChannels() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            NotificationChannel chat = new NotificationChannel(
                CHANNEL_ID, "Chat Messages", NotificationManager.IMPORTANCE_HIGH);
            chat.enableVibration(true);
            nm.createNotificationChannel(chat);

            NotificationChannel silent = new NotificationChannel(
                SILENT_CHANNEL, "Service", NotificationManager.IMPORTANCE_MIN);
            silent.setShowBadge(false);
            silent.setSound(null, null);
            silent.enableVibration(false);
            nm.createNotificationChannel(silent);
        }
    }

    @Override public void onCreate() {
        super.onCreate();
        createChannels();

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, SILENT_CHANNEL)
            : new Notification.Builder(this);
        Notification n = b.setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("").setContentText("")
            .setPriority(Notification.PRIORITY_MIN)
            .setOngoing(true).build();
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
                c.setConnectTimeout(3000); c.setReadTimeout(3000);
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

                List<JSONObject> messages = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject m = arr.optJSONObject(i);
                    if (m == null) continue;
                    if (m.optInt("is_deleted", 0) == 1) continue;
                    messages.add(m);
                }

                if (!firstPollDone) {
                    for (JSONObject m : messages) {
                        String id = m.optString("id", "");
                        if (!id.isEmpty()) seenIds.add(id);
                    }
                    firstPollDone = true;
                    return;
                }

                SharedPreferences sp = getSharedPreferences("mrcp", MODE_PRIVATE);
                String mySession = sp.getString("chat_session", "");
                boolean inChat = sp.getBoolean("in_chat", false);

                for (JSONObject m : messages) {
                    String id = m.optString("id", "");
                    if (id.isEmpty() || seenIds.contains(id)) continue;
                    seenIds.add(id);

                    String msgSession = m.optString("session_id", "");
                    if (!mySession.isEmpty() && msgSession.equals(mySession)) continue;
                    if (inChat) continue;

                    String sender = m.optString("display_name", "کاربر");
                    String content = m.optString("content", "");
                    if (!content.isEmpty()) showChatNotification(sender, content);
                }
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
        Notification n = b.setSmallIcon(R.drawable.ic_notif)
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
