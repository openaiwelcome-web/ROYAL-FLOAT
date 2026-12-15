package com.royal.floatbubble;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.Manifest;

public class MainActivity extends Activity {
    private WebView webView;
    private static final int REQ_NOTIF = 100;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        } else {
            startNotifService();
        }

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
            @Override public void onPageFinished(WebView view, String url) { injectSessionWatcher(); }
        });
        webView.loadUrl("file:///android_asset/index.html");

        FrameLayout root = new FrameLayout(this);
        root.addView(webView);
        setContentView(root);
    }

    private void startNotifService() {
        Intent svc = new Intent(this, NotificationService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc); else startService(svc);
    }

    private void injectSessionWatcher() {
        String js =
            "(function(){" +
            "  var sid = localStorage.getItem('royal_chat_session');" +
            "  if (sid) DinoBridge.setSession(sid);" +
            "  var chat = document.getElementById('chatScreen');" +
            "  if (!chat) return;" +
            "  function report(){" +
            "    var visible = window.getComputedStyle(chat).display !== 'none';" +
            "    DinoBridge.setInChat(visible);" +
            "  }" +
            "  report();" +
            "  var obs = new MutationObserver(report);" +
            "  obs.observe(chat, { attributes: true, attributeFilter: ['style','class'] });" +
            "})();";
        webView.evaluateJavascript(js, null);
    }

    public class Bridge {
        @JavascriptInterface public void setSession(String sid) {
            getSharedPreferences("mrcp", MODE_PRIVATE).edit().putString("chat_session", sid).apply();
        }
        @JavascriptInterface public void setInChat(boolean inChat) {
            getSharedPreferences("mrcp", MODE_PRIVATE).edit().putBoolean("in_chat", inChat).apply();
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIF) startNotifService();
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
