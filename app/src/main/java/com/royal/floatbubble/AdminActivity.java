package com.royal.floatbubble;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.*;
import android.widget.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;

public class AdminActivity extends Activity {

    private static final String API = "https://mr-royalshop.com/mrcp.php";
    private GridLayout galleryGrid;
    private Handler handler = new Handler(Looper.getMainLooper());
    private Runnable pollRunnable;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(15, 23, 42));
        root.setPadding(20, 20, 20, 20);

        Button captureBtn = new Button(this);
        captureBtn.setText("عکس بگیر");
        captureBtn.setTextSize(20);
        captureBtn.setOnClickListener(v -> triggerCapture());
        root.addView(captureBtn);

        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        galleryGrid = new GridLayout(this);
        galleryGrid.setColumnCount(2);
        sv.addView(galleryGrid);
        root.addView(sv);

        setContentView(root);

        pollRunnable = new Runnable() {
            @Override public void run() {
                loadScreenshots();
                handler.postDelayed(this, 3000);
            }
        };
        handler.post(pollRunnable);
    }

    private void triggerCapture() {
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection)
                    new URL(API + "?action=trigger").openConnection();
                conn.setRequestMethod("POST");
                conn.getResponseCode();
            } catch (Exception ignored) {}
        }).start();
    }

    private void loadScreenshots() {
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection)
                    new URL(API + "?action=list").openConnection();
                conn.setConnectTimeout(3000);
                conn.setReadTimeout(3000);
                if (conn.getResponseCode() == 200) {
                    BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                    r.close();

                    JSONArray arr = new JSONArray(sb.toString());
                    List<String> urls = new ArrayList<>();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.getJSONObject(i);
                        urls.add(o.getString("url"));
                    }

                    List<Bitmap> bitmaps = new ArrayList<>();
                    for (int i = 0; i < Math.min(10, urls.size()); i++) {
                        try {
                            InputStream in = new URL(urls.get(i)).openStream();
                            Bitmap bmp = BitmapFactory.decodeStream(in);
                            in.close();
                            if (bmp != null) bitmaps.add(bmp);
                        } catch (Exception ignored) {}
                    }

                    handler.post(() -> updateGallery(bitmaps));
                }
            } catch (Exception ignored) {}
        }).start();
    }

    private void updateGallery(List<Bitmap> bitmaps) {
        galleryGrid.removeAllViews();
        int sw = getResources().getDisplayMetrics().widthPixels;
        int size = (sw - 60) / 2;
        for (Bitmap bmp : bitmaps) {
            ImageView iv = new ImageView(this);
            iv.setImageBitmap(bmp);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = size;
            lp.height = size;
            lp.setMargins(8, 8, 8, 8);
            iv.setLayoutParams(lp);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            galleryGrid.addView(iv);
        }
    }

    @Override protected void onDestroy() {
        if (pollRunnable != null) handler.removeCallbacks(pollRunnable);
        super.onDestroy();
    }
}
