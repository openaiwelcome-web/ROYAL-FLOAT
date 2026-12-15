package com.royal.floatbubble;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;

public class WalletActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#0F172A"));

        TextView title = new TextView(this);
        title.setText("کیف پول");
        title.setTextColor(Color.WHITE);
        title.setTextSize(26);
        root.addView(title);

        TextView count = new TextView(this);
        count.setText("0");
        count.setTextColor(Color.parseColor("#60A5FA"));
        count.setTextSize(48);
        root.addView(count);

        setContentView(root);

        Api.get("dino_login_info?code=" + Prefs.getCode(this), null);
    }
}
