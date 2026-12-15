package com.royal.floatbubble;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;

public class LeaderboardActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0F172A"));
        root.setPadding(30, 30, 30, 30);

        TextView title = new TextView(this);
        title.setText("لیدربورد");
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 20);
        root.addView(title);

        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);
        root.addView(sv);
        setContentView(root);

        Api.get("dino_get_leaderboard", json -> runOnUiThread(() -> {
            if (json == null || json.optJSONArray("data") == null) {
                TextView err = new TextView(this);
                err.setText("خطا در دریافت اطلاعات");
                err.setTextColor(Color.RED);
                list.addView(err);
                return;
            }
            JSONArray arr = json.optJSONArray("data");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject r = arr.optJSONObject(i);
                if (r == null) continue;
                TextView tv = new TextView(this);
                tv.setText((i + 1) + ". " + r.optString("display_name", "کاربر")
                    + "  —  " + r.optInt("score", 0));
                tv.setTextColor(Color.WHITE);
                tv.setTextSize(16);
                tv.setPadding(10, 10, 10, 10);
                list.addView(tv);
            }
        }));
    }
}
