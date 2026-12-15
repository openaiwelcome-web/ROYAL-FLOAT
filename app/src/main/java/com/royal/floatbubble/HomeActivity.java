package com.royal.floatbubble;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;

public class HomeActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0F172A"));
        root.setPadding(30, 30, 30, 30);

        TextView title = new TextView(this);
        title.setText("MrCP");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 40);
        root.addView(title);

        Button play = new Button(this);
        play.setText("بازی دایناسور");
        play.setTextSize(20);
        play.setOnClickListener(v -> startActivity(new Intent(this, GameActivity.class)));
        root.addView(play);

        Button chat = new Button(this);
        chat.setText("چت عمومی");
        chat.setTextSize(20);
        chat.setOnClickListener(v -> startActivity(new Intent(this, ChatActivity.class)));
        root.addView(chat);

        Button leaderboard = new Button(this);
        leaderboard.setText("لیدربورد");
        leaderboard.setTextSize(20);
        leaderboard.setOnClickListener(v -> startActivity(new Intent(this, LeaderboardActivity.class)));
        root.addView(leaderboard);

        Button wallet = new Button(this);
        wallet.setText("کیف پول");
        wallet.setTextSize(20);
        wallet.setOnClickListener(v -> startActivity(new Intent(this, WalletActivity.class)));
        root.addView(wallet);

        Button profile = new Button(this);
        profile.setText("پروفایل");
        profile.setTextSize(20);
        profile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        root.addView(profile);

        Button logout = new Button(this);
        logout.setText("خروج");
        logout.setTextSize(20);
        logout.setOnClickListener(v -> {
            Prefs.clear(this);
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
        root.addView(logout);

        setContentView(root);
    }
}
