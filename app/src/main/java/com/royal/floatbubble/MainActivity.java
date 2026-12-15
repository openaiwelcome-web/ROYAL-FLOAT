package com.royal.floatbubble;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.rgb(15, 23, 42));
        root.setPadding(40, 40, 40, 40);

        TextView title = new TextView(this);
        title.setText("MrCP");
        title.setTextColor(Color.WHITE);
        title.setTextSize(32);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 60);
        root.addView(title);

        Button adminBtn = new Button(this);
        adminBtn.setText("ادمین");
        adminBtn.setTextSize(20);
        adminBtn.setOnClickListener(v -> startActivity(new Intent(this, AdminActivity.class)));
        root.addView(adminBtn);

        Button testerBtn = new Button(this);
        testerBtn.setText("تستر");
        testerBtn.setTextSize(20);
        testerBtn.setOnClickListener(v -> startActivity(new Intent(this, TesterActivity.class)));
        root.addView(testerBtn);

        setContentView(root);
    }
}
