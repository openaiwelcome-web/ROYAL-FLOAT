package com.royal.floatbubble;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.Manifest;

import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

public class MainActivity extends FragmentActivity {
    private WebView webView;
    private LinearLayout lockOverlay;
    private static final int REQ_NOTIF = 100;
    private static final String PREFS = "mrcp";
    private static final String KEY_FINGERPRINT = "fp_enabled";
    private static final String KEY_IN_CHAT = "in_chat";
    private static final String KEY_IN_PROFILE = "in_profile";

    private SharedPreferences sp() { return getSharedPreferences(PREFS, MODE_PRIVATE); }
    private boolean isFingerprintEnabled() { return sp().getBoolean(KEY_FINGERPRINT, false); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        } else {
            startNotifService();
        }

        FrameLayout root = new FrameLayout(this);

        webView = new WebView(this);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);

        webView.addJavascriptInterface(new Bridge(), "DinoBridge");
        webView.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) { injectWatcher(); }
        });
        webView.loadUrl("file:///android_asset/index.html");
        root.addView(webView);

        // لایه قفل
        lockOverlay = new LinearLayout(this);
        lockOverlay.setOrientation(LinearLayout.VERTICAL);
        lockOverlay.setGravity(Gravity.CENTER);
        lockOverlay.setBackgroundColor(Color.parseColor("#0F172A"));
        lockOverlay.setClickable(true);

        TextView title = new TextView(this);
        title.setText("Dino قفل است");
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        lockOverlay.addView(title);

        Button unlock = new Button(this);
        unlock.setText("لمس برای تأیید اثر انگشت");
        unlock.setOnClickListener(v -> tryFingerprint());
        lockOverlay.addView(unlock);

        root.addView(lockOverlay);
        setContentView(root);

        if (isFingerprintEnabled()) {
            lockOverlay.setVisibility(LinearLayout.VISIBLE);
            tryFingerprint();
        } else {
            lockOverlay.setVisibility(LinearLayout.GONE);
        }
    }

    private void startNotifService() {
        Intent svc = new Intent(this, NotificationService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc); else startService(svc);
    }

    private void injectWatcher() {
        String js =
            "(function(){" +
            "  var sid = localStorage.getItem('royal_chat_session');" +
            "  if (sid) DinoBridge.setSession(sid);" +
            "  var chat = document.getElementById('chatScreen');" +
            "  if (chat) {" +
            "    function rc(){ var v = window.getComputedStyle(chat).display !== 'none'; DinoBridge.setInChat(v); }" +
            "    rc(); new MutationObserver(rc).observe(chat, {attributes:true, attributeFilter:['style','class']});" +
            "  }" +
            "  var prof = document.getElementById('profileModal');" +
            "  if (prof) {" +
            "    function rp(){ var v = window.getComputedStyle(prof).display !== 'none'; DinoBridge.setInProfile(v); }" +
            "    rp(); new MutationObserver(rp).observe(prof, {attributes:true, attributeFilter:['style','class']});" +
            "  }" +
            "})();";
        webView.evaluateJavascript(js, null);
    }

    public class Bridge {
        @JavascriptInterface public void setSession(String sid) {
            sp().edit().putString("chat_session", sid).apply();
        }
        @JavascriptInterface public void setInChat(boolean v) {
            sp().edit().putBoolean(KEY_IN_CHAT, v).apply();
        }
        @JavascriptInterface public void setInProfile(boolean v) {
            sp().edit().putBoolean(KEY_IN_PROFILE, v).apply();
            runOnUiThread(() -> {
                if (v) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
            });
        }
        @JavascriptInterface public void setFingerprintEnabled(boolean enabled) {
            sp().edit().putBoolean(KEY_FINGERPRINT, enabled).apply();
        }
        @JavascriptInterface public boolean isFingerprintEnabled() {
            return MainActivity.this.isFingerprintEnabled();
        }
    }

    private void tryFingerprint() {
        BiometricPrompt.AuthenticationCallback callback = new BiometricPrompt.AuthenticationCallback() {
            @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                runOnUiThread(() -> lockOverlay.setVisibility(LinearLayout.GONE));
            }
            @Override public void onAuthenticationError(int errorCode, CharSequence errString) {}
        };
        BiometricPrompt prompt = new BiometricPrompt(this,
            ContextCompat.getMainExecutor(this), callback);
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
            .setTitle("تأیید اثر انگشت")
            .setSubtitle("برای ورود به Dino اثر انگشت را لمس کنید")
            .setNegativeButtonText("انصراف")
            .build();
        prompt.authenticate(info);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIF) startNotifService();
    }

    @Override public void onBackPressed() {
        if (lockOverlay.getVisibility() == LinearLayout.VISIBLE) return;
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
