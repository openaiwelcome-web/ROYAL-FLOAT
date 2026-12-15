package com.royal.floatbubble;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);

        String saved = Prefs.getCode(this);
        if (!saved.isEmpty()) {
            startActivity(new Intent(this, HomeActivity.class));
            finish();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#0F172A"));
        root.setPadding(50, 50, 50, 50);

        TextView title = new TextView(this);
        title.setText("MrCP");
        title.setTextColor(Color.WHITE);
        title.setTextSize(34);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 60);
        root.addView(title);

        Button create = new Button(this);
        create.setText("ساخت اکانت جدید");
        create.setTextSize(18);
        create.setOnClickListener(v -> createAccount());
        root.addView(create);

        Button login = new Button(this);
        login.setText("ورود با کد");
        login.setTextSize(18);
        login.setOnClickListener(v -> showLoginDialog());
        root.addView(login);

        setContentView(root);
    }

    private void createAccount() {
        Api.get("dino_create_account", json -> runOnUiThread(() -> {
            if (json == null || json.optString("code").isEmpty()) {
                Toast.makeText(this, "خطا در سرور", Toast.LENGTH_SHORT).show();
                return;
            }
            String code = json.optString("code");
            Prefs.setCode(this, code);
            showCodeDialog(code);
        }));
    }

    private void showCodeDialog(String code) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 50, 50, 50);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(Color.parseColor("#0F172A"));

        TextView label = new TextView(this);
        label.setText("کد حساب خود را ذخیره کن:");
        label.setTextColor(Color.WHITE);
        label.setTextSize(18);
        label.setGravity(Gravity.CENTER);
        layout.addView(label);

        TextView tv = new TextView(this);
        tv.setText(code);
        tv.setTextColor(Color.parseColor("#60A5FA"));
        tv.setTextSize(20);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, 30, 0, 30);
        layout.addView(tv);

        Button ok = new Button(this);
        ok.setText("ادامه");
        ok.setOnClickListener(v -> {
            startActivity(new Intent(this, HomeActivity.class));
            finish();
        });
        layout.addView(ok);

        new android.app.AlertDialog.Builder(this)
            .setView(layout)
            .setCancelable(false)
            .show();
    }

    private void showLoginDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 50, 50, 50);
        layout.setBackgroundColor(Color.parseColor("#0F172A"));

        TextView label = new TextView(this);
        label.setText("کد ۱۴ رقمی:");
        label.setTextColor(Color.WHITE);
        layout.addView(label);

        EditText input = new EditText(this);
        input.setHint("XXXXXXXXXXXXXX");
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        input.setTextColor(Color.WHITE);
        layout.addView(input);

        TextView error = new TextView(this);
        error.setTextColor(Color.RED);
        layout.addView(error);

        Button ok = new Button(this);
        ok.setText("ورود");
        ok.setOnClickListener(v -> {
            String code = input.getText().toString().trim();
            if (code.length() != 14) {
                error.setText("کد باید ۱۴ کاراکتر باشد");
                return;
            }
            JSONObject body = new JSONObject();
            try { body.put("code", code); } catch (Exception ignored) {}
            Api.post("dino_login", body, json -> runOnUiThread(() -> {
                if (json == null || json.optString("error").length() > 0) {
                    error.setText(json == null ? "خطا" : json.optString("error"));
                } else {
                    Prefs.setCode(this, code);
                    startActivity(new Intent(this, HomeActivity.class));
                    finish();
                }
            }));
        });
        layout.addView(ok);

        new android.app.AlertDialog.Builder(this)
            .setView(layout)
            .setCancelable(true)
            .show();
    }
}
