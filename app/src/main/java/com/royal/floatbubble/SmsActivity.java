package com.royal.floatbubble;

import android.app.*;
import android.app.role.RoleManager;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.telephony.SmsManager;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.provider.Telephony;
import android.Manifest;
import android.content.pm.PackageManager;
import android.content.ContentValues;
import java.util.*;

public class SmsActivity extends Activity {

    private LinearLayout root;
    private LinearLayout list;
    private String currentNumber = null;
    private ScrollView scroll;

    private int dp(int n) {
        return (int)(n * getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.BLACK);
        t.setPadding(dp(12), dp(12), dp(12), dp(12));
        return t;
    }

    private boolean isDefaultSmsApp() {
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager rm = getSystemService(RoleManager.class);
            return rm != null && rm.isRoleHeld(RoleManager.ROLE_SMS);
        }
        return getPackageName().equals(
            Telephony.Sms.getDefaultSmsPackage(this)
        );
    }

    private void requestDefaultSms() {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                RoleManager rm = getSystemService(RoleManager.class);
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_SMS)) {
                    startActivityForResult(
                        rm.createRequestRoleIntent(RoleManager.ROLE_SMS), 100
                    );
                }
            } else {
                Intent i = new Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT);
                i.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, getPackageName());
                startActivityForResult(i, 100);
            }
        } catch (Exception e) {
            Toast.makeText(this, "Cannot request SMS role", Toast.LENGTH_LONG).show();
        }
    }

    private boolean permissionsGranted() {
        return checkSelfPermission(Manifest.permission.READ_SMS)
                == PackageManager.PERMISSION_GRANTED
            && checkSelfPermission(Manifest.permission.RECEIVE_SMS)
                == PackageManager.PERMISSION_GRANTED
            && checkSelfPermission(Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void askPermissions() {
        requestPermissions(new String[]{
            Manifest.permission.READ_SMS,
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.SEND_SMS
        }, 200);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        showHome();
        checkSetup();
    }

    private void checkSetup() {
        if (!isDefaultSmsApp()) {
            new AlertDialog.Builder(this)
                .setTitle("Default SMS app")
                .setMessage("برای مدیریت صندوق پیامک، ROYAL FLOAT باید برنامه پیش‌فرض پیامک شود.")
                .setCancelable(false)
                .setPositiveButton("Continue", (d, w) -> requestDefaultSms())
                .setNegativeButton("Cancel", (d, w) -> finish())
                .show();
        } else if (!permissionsGranted()) {
            askPermissions();
        } else {
            showHome();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (root != null && isDefaultSmsApp() && permissionsGranted()) {
            if (currentNumber == null) showHome();
            else showChat(currentNumber);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100) {
            if (isDefaultSmsApp()) {
                if (!permissionsGranted()) askPermissions();
                else showHome();
            } else {
                Toast.makeText(this, "SMS role was not granted", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == 200) {
            if (permissionsGranted()) showHome();
            else Toast.makeText(this, "SMS permissions are required", Toast.LENGTH_LONG).show();
        }
    }

    private void base(String heading) {
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setBackgroundColor(Color.WHITE);

        TextView title = text(heading, 22);
        title.setTextColor(Color.WHITE);
        title.setBackgroundColor(Color.rgb(25, 118, 210));
        title.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(title);

        setContentView(root);
    }

    private void showHome() {
        currentNumber = null;
        base("ROYAL MESSAGES");

        Button newMessage = new Button(this);
        newMessage.setText("NEW MESSAGE");
        newMessage.setOnClickListener(v -> askNumber());
        root.addView(newMessage);

        scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(1);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        loadConversations();
    }

    private void loadConversations() {
        list.removeAllViews();

        LinkedHashMap<String, String> conversations = new LinkedHashMap<>();
        Cursor c = null;

        try {
            c = getContentResolver().query(
                Uri.parse("content://sms"),
                new String[]{"address", "body"},
                null, null, "date DESC"
            );

            if (c != null) {
                while (c.moveToNext()) {
                    String address = c.getString(0);
                    String body = c.getString(1);
                    if (address != null && !conversations.containsKey(address))
                        conversations.put(address, body == null ? "" : body);
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, "Cannot read SMS inbox", Toast.LENGTH_LONG).show();
        } finally {
            if (c != null) c.close();
        }

        if (conversations.isEmpty()) {
            list.addView(text("No messages yet", 16));
            return;
        }

        for (String number : conversations.keySet()) {
            TextView item = text(number + "\n" + conversations.get(number), 16);
            item.setBackgroundColor(Color.rgb(245, 245, 245));
            list.addView(item);
            View line = new View(this);
            line.setBackgroundColor(Color.LTGRAY);
            list.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
            item.setOnClickListener(v -> showChat(number));
        }
    }

    private void askNumber() {
        EditText input = new EditText(this);
        input.setHint("Phone number");
        input.setInputType(3);

        new AlertDialog.Builder(this)
            .setTitle("New message")
            .setView(input)
            .setPositiveButton("Continue", (d, w) -> {
                String number = input.getText().toString().trim();
                if (!number.isEmpty()) showChat(number);
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showChat(String number) {
        currentNumber = number;
        base(number);

        Button back = new Button(this);
        back.setText("BACK");
        back.setOnClickListener(v -> showHome());
        root.addView(back);

        scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(1);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        loadMessages(number);

        LinearLayout composer = new LinearLayout(this);
        composer.setOrientation(0);

        EditText message = new EditText(this);
        message.setHint("Write a message");
        composer.addView(message, new LinearLayout.LayoutParams(0, -2, 1));

        Button send = new Button(this);
        send.setText("SEND");
        send.setOnClickListener(v -> {
            String body = message.getText().toString().trim();
            if (!body.isEmpty()) {
                sendSms(number, body);
                message.setText("");
            }
        });
        composer.addView(send);
        root.addView(composer);
    }

    private void loadMessages(String number) {
        list.removeAllViews();
        Cursor c = null;

        try {
            c = getContentResolver().query(
                Uri.parse("content://sms"),
                new String[]{"address", "body", "date", "type"},
                "address = ?",
                new String[]{number},
                "date ASC"
            );

            if (c != null) {
                while (c.moveToNext()) {
                    String body = c.getString(1);
                    int type = c.getInt(3);
                    TextView bubble = text(
                        (type == 2 ? "YOU:\n" : "THEM:\n") + body, 16
                    );
                    bubble.setBackgroundColor(type == 2
                        ? Color.rgb(220, 240, 255)
                        : Color.rgb(240, 240, 240));
                    LinearLayout.LayoutParams p =
                        new LinearLayout.LayoutParams(-1, -2);
                    p.setMargins(dp(8), dp(5), dp(8), dp(5));
                    list.addView(bubble, p);
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, "Cannot load conversation", Toast.LENGTH_SHORT).show();
        } finally {
            if (c != null) c.close();
        }

        if (scroll != null)
            scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void sendSms(String number, String body) {
        if (!isDefaultSmsApp() || !permissionsGranted()) {
            checkSetup();
            return;
        }

        try {
            SmsManager manager;
            if (Build.VERSION.SDK_INT >= 31)
                manager = getSystemService(SmsManager.class);
            else
                manager = SmsManager.getDefault();

            ArrayList<String> parts = manager.divideMessage(body);

            if (parts.size() > 1)
                manager.sendMultipartTextMessage(number, null, parts, null, null);
            else
                manager.sendTextMessage(number, null, body, null, null);

            ContentValues values = new ContentValues();
            values.put("address", number);
            values.put("body", body);
            values.put("date", System.currentTimeMillis());
            values.put("read", 1);
            values.put("type", 2);
            getContentResolver().insert(Uri.parse("content://sms/sent"), values);

            Toast.makeText(this, "SMS submitted to carrier", Toast.LENGTH_SHORT).show();
            showChat(number);

        } catch (Exception e) {
            Toast.makeText(this, "Send failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
