package com.cici.dola;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {

    /** DeepSeek 对话接口（AI 问答服务入口） */
    private static final String AI_ENDPOINT = "https://api.deepseek.com/chat/completions";
    private static final String AI_KEY = "YOUR_DEEPSEEK_API_KEY";

    private WebView webView;
    private String pendingMode = null;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(0xFFFFFFFF);
            getWindow().setNavigationBarColor(0xFFFFFFFF);
        }
        if (Build.VERSION.SDK_INT >= 23) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        webView = new WebView(this);
        webView.setBackgroundColor(0xFFFFFFFF);
        setContentView(webView);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setLoadWithOverviewMode(false);
        s.setUseWideViewPort(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setTextZoom(100);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setMediaPlaybackRequiresUserGesture(true);
        if (Build.VERSION.SDK_INT >= 21) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        }

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
                    return false;
                }
                return true;
            }
        });
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new Bridge(), "CiciNative");
        webView.loadUrl("file:///android_asset/index.html");
    }

    public class Bridge {

        /** 打开系统浏览器（Google / Apple 登录） */
        @JavascriptInterface
        public void openUrl(final String url, final String mode) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (mode != null) {
                        pendingMode = mode;
                    }
                    try {
                        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i);
                    } catch (Exception e) {
                        pendingMode = null;
                        js("window.onBrowserReturn && window.onBrowserReturn('" + mode + "')");
                    }
                }
            });
        }

        /** AI 问答：原生发起请求，规避 WebView 的跨域限制 */
        @JavascriptInterface
        public void chat(final String body, final String cbId) {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    int status = 0;
                    String text = "";
                    HttpURLConnection conn = null;
                    try {
                        URL url = new URL(AI_ENDPOINT);
                        conn = (HttpURLConnection) url.openConnection();
                        conn.setRequestMethod("POST");
                        conn.setConnectTimeout(15000);
                        conn.setReadTimeout(60000);
                        conn.setDoOutput(true);
                        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                        conn.setRequestProperty("Accept", "application/json");
                        conn.setRequestProperty("Authorization", "Bearer " + AI_KEY);
                        conn.setRequestProperty("User-Agent", "Cici-Android/1.3");

                        OutputStream os = conn.getOutputStream();
                        os.write(body.getBytes("UTF-8"));
                        os.flush();
                        os.close();

                        status = conn.getResponseCode();
                        InputStream is = (status >= 200 && status < 400)
                                ? conn.getInputStream()
                                : conn.getErrorStream();
                        text = readAll(is);
                    } catch (Exception e) {
                        status = 0;
                        text = "";
                    } finally {
                        if (conn != null) {
                            conn.disconnect();
                        }
                    }

                    final int st = status;
                    String encoded = "";
                    try {
                        encoded = Base64.encodeToString(text.getBytes("UTF-8"), Base64.NO_WRAP);
                    } catch (Exception ignored) {
                    }
                    final String fb64 = encoded;
                    js("window.onNativeChat && window.onNativeChat('" + cbId + "', " + st + ", '" + fb64 + "')");
                }
            }).start();
        }

        @JavascriptInterface
        public void toast(final String msg) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();
                }
            });
        }

        @JavascriptInterface
        public void exitApp() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    moveTaskToBack(true);
                }
            });
        }
    }

    private static String readAll(InputStream in) {
        if (in == null) {
            return "";
        }
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            in.close();
            return new String(out.toByteArray(), "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    private void js(final String code) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (webView != null) {
                    webView.evaluateJavascript(code, null);
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pendingMode != null) {
            final String mode = pendingMode;
            pendingMode = null;
            if (webView != null) {
                webView.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        js("window.onBrowserReturn && window.onBrowserReturn('" + mode + "')");
                    }
                }, 350);
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (webView == null) {
            super.onBackPressed();
            return;
        }
        webView.evaluateJavascript(
                "(function(){try{return (window.onNativeBack && window.onNativeBack())?'1':'0';}catch(e){return '1';}})()",
                new android.webkit.ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String value) {
                        if (value != null && value.contains("1")) {
                            moveTaskToBack(true);
                        }
                    }
                });
    }
}