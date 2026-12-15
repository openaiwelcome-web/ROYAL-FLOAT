package com.royal.floatbubble;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.view.Gravity;
import android.Manifest;

public class MainActivity extends Activity {
    private WebView webView;
    private static final int REQ_NOTIF = 100;
    private LinearLayout lockOverlay;
    private static final String PREFS = "mrcp";
    private static final String KEY_FINGERPRINT = "fp_enabled";
    private static final String KEY_IN_CHAT = "in_chat";
    private static final String KEY_IN_PROFILE = "in_profile";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);

        // مجوز نوتیف
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        } else {
            startNotifService();
        }

        // ریشه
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

        // لایه قفل اثر انگشت
        lockOverlay = new LinearLayout(this);
        lockOverlay.setOrientation(LinearLayout.VERTICAL);
        lockOverlay.setGravity(Gravity.CENTER);
        lockOverlay.setBackgroundColor(Color.parseColor("#0F172A"));
        lockOverlay.setVisibility(LinearLayout.GONE);
        lockOverlay.setClickable(true);

        TextView lockTitle = new TextView(this);
        lockTitle.setText("قفل اثر انگشت");
        lockTitle.setTextColor(Color.WHITE);
        lockTitle.setTextSize(22);
        lockOverlay.addView(lockTitle);

        Button unlockBtn = new Button(this);
        unlockBtn.setText("لمس برای تأیید اثر انگشت");
        unlockBtn.setOnClickListener(v -> tryFingerprint());
        lockOverlay.addView(unlockBtn);

        root.addView(lockOverlay);

        setContentView(root);

        // اگر قفل روشن است، قبل از ورود نمایش بده
        if (isFingerprintEnabled()) {
            showLock();
        }
    }

    private SharedPreferences sp() { return getSharedPreferences(PREFS, MODE_PRIVATE); }
    private boolean isFingerprintEnabled() { return sp().getBoolean(KEY_FINGERPRINT, false); }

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
            "    function reportChat(){" +
            "      var visible = window.getComputedStyle(chat).display !== 'none';" +
            "      DinoBridge.setInChat(visible);" +
            "    }" +
            "    reportChat();" +
            "    new MutationObserver(reportChat).observe(chat, {attributes:true, attributeFilter:['style','class']});" +
            "  }" +
            "  var prof = document.getElementById('profileModal');" +
            "  if (prof) {" +
            "    function reportProf(){" +
            "      var visible = window.getComputedStyle(prof).display !== 'none';" +
            "      DinoBridge.setInProfile(visible);" +
            "    }" +
            "    reportProf();" +
            "    new MutationObserver(reportProf).observe(prof, {attributes:true, attributeFilter:['style','class']});" +
            "  }" +
            "})();";
        webView.evaluateJavascript(js, null);
    }

    public class Bridge {
        @JavascriptInterface public void setSession(String sid) {
            sp().edit().putString("chat_session", sid).apply();
        }
        @JavascriptInterface public void setInChat(boolean inChat) {
            sp().edit().putBoolean(KEY_IN_CHAT, inChat).apply();
        }
        @JavascriptInterface public void setInProfile(boolean inProfile) {
            sp().edit().putBoolean(KEY_IN_PROFILE, inProfile).apply();
            runOnUiThread(() -> {
                if (inProfile) {
                    // فعال کردن FLAG_SECURE فقط در پروفایل
                    getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
                } else {
                    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
                }
            });
        }
        @JavascriptInterface public void setFingerprintEnabled(boolean enabled) {
            sp().edit().putBoolean(KEY_FINGERPRINT, enabled).apply();
        }
        @JavascriptInterface public boolean isFingerprintEnabled() {
            return MainActivity.this.isFingerprintEnabled();
        }
    }

    private void showLock() {
        lockOverlay.setVisibility(LinearLayout.VISIBLE);
        tryFingerprint();
    }

    private void hideLock() {
        lockOverlay.setVisibility(LinearLayout.GONE);
    }

    private void tryFingerprint() {
        // برای سادگی، از BiometricPrompt استفاده می‌کنیم اگر API >= 28
        if (Build.VERSION.SDK_INT >= 28) {
            androidx.biometric.BiometricPrompt.AuthenticationCallback callback =
                new androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                    @Override public void onAuthenticationSucceeded(androidx.biometric.BiometricPrompt.AuthenticationResult result) {
                        runOnUiThread(() -> hideLock());
                    }
                    @Override public void onAuthenticationError(int errorCode, CharSequence errString) {
                        runOnUiThread(() -> { /* بماند روی قفل */ });
                    }
                };
            androidx.biometric.BiometricPrompt prompt =
                new androidx.biometric.BiometricPrompt(this,
                    androidx.core.content.ContextCompat.getMainExecutor(this), callback);
            androidx.biometric.BiometricPrompt.PromptInfo info =
                new androidx.biometric.BiometricPrompt.PromptInfo.Builder()
                    .setTitle("تأیید اثر انگشت")
                    .setSubtitle("برای ورود به Dino اثر انگشت را لمس کنید")
                    .setNegativeButtonText("انصراف")
                    .build();
            prompt.authenticate(info);
        } else {
            // بدون BiometricPrompt، فعلاً اجازه ورود بده
            hideLock();
        }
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
