package com.royal.floatbubble;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;

public class ProfileActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#0F172A"));
        root.setPadding(40, 40, 40, 40);

        TextView label = new TextView(this);
        label.setText("کد حساب:");
        label.setTextColor(Color.WHITE);
        root.addView(label);

        TextView code = new TextView(this);
        code.setText(Prefs.getCode(this));
        code.setTextColor(Color.parseColor("#60A5FA"));
        code.setTextSize(20);
        code.setGravity(Gravity.CENTER);
        code.setPadding(0, 20, 0, 40);
        root.addView(code);

        setContentView(root);
    }
}
