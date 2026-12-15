package com.royal.floatbubble;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;

public class ChatActivity extends Activity {
    private LinearLayout messagesLayout;
    private ScrollView scrollView;
    private EditText input;
    private Handler handler = new Handler(Looper.getMainLooper());
    private Set<String> shown = new HashSet<>();
    private String sessionId;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        sessionId = Prefs.getSession(this);
        if (sessionId.isEmpty()) {
            sessionId = "sess_" + System.currentTimeMillis();
            Prefs.setSession(this, sessionId);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0F172A"));

        scrollView = new ScrollView(this);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        messagesLayout = new LinearLayout(this);
        messagesLayout.setOrientation(LinearLayout.VERTICAL);
        messagesLayout.setPadding(20, 20, 20, 20);
        scrollView.addView(messagesLayout);
        root.addView(scrollView);

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setPadding(10, 10, 10, 10);
        input = new EditText(this);
        input.setHint("پیام...");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.GRAY);
        input.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        inputRow.addView(input);

        Button send = new Button(this);
        send.setText("ارسال");
        send.setOnClickListener(v -> sendMessage());
        inputRow.addView(send);
        root.addView(inputRow);

        setContentView(root);

        loadMessages();
        handler.postDelayed(pollRunnable, 2000);
    }

    private Runnable pollRunnable = new Runnable() {
        @Override public void run() {
            loadMessages();
            handler.postDelayed(this, 2000);
        }
    };

    private void loadMessages() {
        Api.get("get_public_msgs", json -> runOnUiThread(() -> {
            if (json == null || !json.optBoolean("success")) return;
            JSONArray arr = json.optJSONArray("data");
            if (arr == null) return;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject m = arr.optJSONObject(i);
                if (m == null) continue;
                if (m.optInt("is_deleted", 0) == 1) continue;
                String id = m.optString("id", "");
                if (id.isEmpty() || shown.contains(id)) continue;
                shown.add(id);
                addBubble(m.optString("content", ""), m.optString("display_name", "کاربر"),
                        m.optString("session_id", "").equals(sessionId));
            }
        }));
    }

    private void addBubble(String text, String sender, boolean isMine) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, 8, 0, 8);
        row.setGravity(isMine ? Gravity.END : Gravity.START);

        TextView s = new TextView(this);
        s.setText(isMine ? "" : sender);
        s.setTextColor(Color.LTGRAY);
        s.setTextSize(12);
        row.addView(s);

        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setPadding(20, 12, 20, 12);
        tv.setBackgroundColor(isMine ? Color.parseColor("#444444") : Color.parseColor("#079b68"));
        row.addView(tv);

        messagesLayout.addView(row);
        scrollView.post(() -> scrollView.fullScroll(ScrollView.FOCUS_DOWN));
    }

    private void sendMessage() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        input.setText("");
        JSONObject body = new JSONObject();
        try {
            body.put("content", text);
            body.put("session_id", sessionId);
            body.put("sender", "user");
            body.put("display_name", "من");
            body.put("user_id", JSONObject.NULL);
        } catch (Exception ignored) {}
        Api.post("send_public_msg", body, json -> runOnUiThread(() -> {
            if (json != null && json.optBoolean("success")) {
                loadMessages();
            }
        }));
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(pollRunnable);
        super.onDestroy();
    }
}
