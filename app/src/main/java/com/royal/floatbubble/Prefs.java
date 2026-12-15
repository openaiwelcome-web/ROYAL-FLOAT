package com.royal.floatbubble;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static final String NAME = "mrcp";
    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }
    public static void setCode(Context c, String code) {
        sp(c).edit().putString("code", code).apply();
    }
    public static String getCode(Context c) {
        return sp(c).getString("code", "");
    }
    public static void clear(Context c) {
        sp(c).edit().clear().apply();
    }
    public static String getSession(Context c) {
        return sp(c).getString("session_id", "");
    }
    public static void setSession(Context c, String id) {
        sp(c).edit().putString("session_id", id).apply();
    }
}
