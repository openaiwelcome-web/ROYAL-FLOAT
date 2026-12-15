package com.royal.floatbubble;

import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

public class Api {
    public static final String BASE = "https://mr-royalshop.com/api.php";

    public interface Callback {
        void onResult(JSONObject json);
    }

    public static void get(String action, Callback cb) {
        new Thread(() -> {
            JSONObject result = null;
            try {
                URL url = new URL(BASE + "?action=" + action);
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(5000);
                c.setReadTimeout(5000);
                if (c.getResponseCode() == 200) {
                    BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                    r.close();
                    result = new JSONObject(sb.toString());
                }
            } catch (Exception ignored) {}
            cb.onResult(result);
        }).start();
    }

    public static void post(String action, JSONObject body, Callback cb) {
        new Thread(() -> {
            JSONObject result = null;
            try {
                URL url = new URL(BASE + "?action=" + action);
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setConnectTimeout(5000);
                c.setReadTimeout(5000);
                c.setRequestProperty("Content-Type", "application/json");
                if (body != null) {
                    c.getOutputStream().write(body.toString().getBytes("UTF-8"));
                    c.getOutputStream().close();
                }
                if (c.getResponseCode() == 200) {
                    BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                    r.close();
                    result = new JSONObject(sb.toString());
                }
            } catch (Exception ignored) {}
            cb.onResult(result);
        }).start();
    }
}
