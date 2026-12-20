package com.royal.floatbubble;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient.FileChooserParams;

import androidx.fragment.app.FragmentActivity;
import androidx.webkit.WebViewAssetLoader;

import java.io.OutputStream;
import java.io.InputStream;
import java.io.ByteArrayInputStream;

public class MainActivity extends FragmentActivity {

    private static final int FILE_PICKER = 101;
    private static final int SAVE_FILE = 102;

    private WebView webView;
    private ValueCallback<Uri[]> fileCallback;

    private String pendingData;
    private String pendingMime;
    private String pendingName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        );

        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );

        webView = new WebView(this);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        WebViewAssetLoader loader =
            new WebViewAssetLoader.Builder()
                .addPathHandler(
                    "/assets/",
                    new WebViewAssetLoader.AssetsPathHandler(this)
                )
                .build();

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(
                WebView view,
                WebResourceRequest request
            ) {
                return loader.shouldInterceptRequest(request.getUrl());
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(
                WebView view,
                ValueCallback<Uri[]> callback,
                FileChooserParams params
            ) {
                if (fileCallback != null) {
                    fileCallback.onReceiveValue(null);
                }

                fileCallback = callback;

                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");

                try {
                    startActivityForResult(intent, FILE_PICKER);
                } catch (Exception e) {
                    fileCallback = null;
                    callback.onReceiveValue(null);
                    return false;
                }

                return true;
            }
        });

        webView.addJavascriptInterface(
            new MeshoraBridge(),
            "MeshoraBridge"
        );

        setContentView(webView);

        webView.loadUrl(
            "https://appassets.androidplatform.net/assets/index.html"
        );
    }

    public class MeshoraBridge {

        @JavascriptInterface
        public void saveFile(
            String name,
            String mime,
            String data
        ) {
            runOnUiThread(() -> {
                if (pendingData != null) {
                    notifySave(false, "Another save is in progress");
                    return;
                }

                pendingName = name.replaceAll("[/\\\\]", "_");
                pendingMime = mime;
                pendingData = data;

                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType(
                    mime == null || mime.isEmpty()
                    ? "application/octet-stream"
                    : mime
                );
                intent.putExtra(
                    Intent.EXTRA_TITLE,
                    pendingName
                );

                try {
                    startActivityForResult(intent, SAVE_FILE);
                } catch (Exception e) {
                    clearPending();
                    notifySave(false, "Cannot open save dialog");
                }
            });
        }
    }

    private void clearPending() {
        pendingData = null;
        pendingMime = null;
        pendingName = null;
    }

    private void notifySave(boolean success, String message) {
        String safe = message
            .replace("\\", "\\\\")
            .replace("'", "\\'");

        if (webView != null) {
            webView.evaluateJavascript(
                "window.dispatchEvent(new CustomEvent('meshora-save-result'," +
                "{detail:{success:" + success +
                ",message:'" + safe + "'}}));",
                null
            );
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == FILE_PICKER) {
            if (fileCallback != null) {
                Uri[] result = null;

                if (resultCode == Activity.RESULT_OK && data != null) {
                    Uri uri = data.getData();
                    if (uri != null) {
                        result = new Uri[]{uri};
                    }
                }

                fileCallback.onReceiveValue(result);
                fileCallback = null;
            }
            return;
        }

        if (requestCode == SAVE_FILE) {
            if (resultCode != Activity.RESULT_OK ||
                data == null ||
                data.getData() == null) {
                clearPending();
                notifySave(false, "Save cancelled");
                return;
            }

            try {
                String encoded = pendingData;
                Uri destination = data.getData();

                int comma = encoded.indexOf(',');
                if (comma >= 0) {
                    encoded = encoded.substring(comma + 1);
                }

                byte[] bytes = Base64.decode(
                    encoded,
                    Base64.DEFAULT
                );

                try (OutputStream output =
                    getContentResolver().openOutputStream(destination)) {

                    if (output == null) {
                        throw new Exception("Cannot open destination");
                    }

                    output.write(bytes);
                    output.flush();
                }

                clearPending();
                notifySave(true, "File saved successfully");

            } catch (Exception e) {
                clearPending();
                notifySave(false, "File save failed");
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
