package com.royal.floatbubble;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.Manifest;

import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.webkit.WebViewAssetLoader;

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

        final WebViewAssetLoader assetLoader = new WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
            .build();

        webView.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                return assetLoader.shouldInterceptRequest(url);
            }
            @Override public void onPageFinished(WebView view, String url) {
                injectWatcher();
            }
        });

        webView.addJavascriptInterface(new Bridge(), "DinoBridge");
        webView.loadUrl("https://appassets.androidplatform.net/assets/index.html");
        root.addView(webView);

        lockOverlay = buildLockOverlay();
        root.addView(lockOverlay);
        setContentView(root);

        if (isFingerprintEnabled()) {
            lockOverlay.setVisibility(View.VISIBLE);
            tryFingerprint();
        } else {
            lockOverlay.setVisibility(View.GONE);
        }
    }

    private LinearLayout buildLockOverlay() {
        LinearLayout overlay = new LinearLayout(this);
        overlay.setOrientation(LinearLayout.VERTICAL);
        overlay.setGravity(Gravity.CENTER);
        overlay.setBackgroundColor(Color.parseColor("#0B1220"));
        overlay.setClickable(true);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.fingers);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setAdjustViewBounds(true);
        icon.setColorFilter(null);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(160, 160);
        icon.setLayoutParams(iconLp);
        overlay.addView(icon);

        TextView title = new TextView(this);
        title.setText("DINO LOCKED");
        title.setTextColor(Color.WHITE);
        title.setTextSize(26);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 40, 0, 10);
        overlay.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Authenticate with your fingerprint\nto continue");
        sub.setTextColor(Color.parseColor("#94A3B8"));
        sub.setTextSize(14);
        sub.setGravity(Gravity.CENTER);
        sub.setLineSpacing(6, 1);
        sub.setPadding(0, 0, 0, 40);
        overlay.addView(sub);

        Button unlock = new Button(this);
        unlock.setText("UNLOCK");
        unlock.setTextColor(Color.WHITE);
        unlock.setBackgroundColor(Color.parseColor("#2563EB"));
        unlock.setTextSize(16);
        unlock.setAllCaps(true);
        unlock.setPadding(60, 30, 60, 30);
        unlock.setOnClickListener(v -> tryFingerprint());
        overlay.addView(unlock);

        return overlay;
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
                runOnUiThread(() -> lockOverlay.setVisibility(View.GONE));
            }
            @Override public void onAuthenticationError(int errorCode, CharSequence errString) {}
        };
        BiometricPrompt prompt = new BiometricPrompt(this,
            ContextCompat.getMainExecutor(this), callback);
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
            .setTitle("Fingerprint Authentication")
            .setSubtitle("Touch the sensor to unlock Dino")
            .setNegativeButtonText("Cancel")
            .build();
        prompt.authenticate(info);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIF) startNotifService();
    }

    @Override public void onBackPressed() {
        if (lockOverlay.getVisibility() == View.VISIBLE) return;
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
