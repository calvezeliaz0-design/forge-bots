package com.twin.forge;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {
    private WebView web;

    private static String jsStr(String s) {
        if (s == null) return "null";
        StringBuilder b = new StringBuilder();
        b.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c == '\n') b.append("\\n");
            else if (c == '\r') b.append("\\r");
            else if (c < 32) b.append(' ');
            else b.append(c);
        }
        b.append('"');
        return b.toString();
    }

    private static String get(String url, String token) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setRequestProperty("Authorization", "Bot " + token);
            c.setRequestProperty("User-Agent", "Forge/1.0 (Android)");
            c.setConnectTimeout(12000);
            c.setReadTimeout(12000);
            int code = c.getResponseCode();
            InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            if (code < 200 || code >= 300) return null;
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    public class Bridge {
        @JavascriptInterface
        public void check(final String token, final String cb) {
            new Thread(new Runnable() {
                public void run() {
                    String out;
                    try {
                        String me = get("https://discord.com/api/v10/users/@me", token);
                        if (me == null) {
                            out = "{\"ok\":false}";
                        } else {
                            JSONObject o = new JSONObject(me);
                            String user = o.optString("username", "bot");
                            int guilds = 0;
                            String g = get("https://discord.com/api/v10/users/@me/guilds", token);
                            if (g != null) {
                                JSONArray arr = new JSONArray(g);
                                guilds = arr.length();
                            }
                            JSONObject res = new JSONObject();
                            res.put("ok", true);
                            res.put("username", user);
                            res.put("guilds", guilds);
                            out = res.toString();
                        }
                    } catch (Exception e) {
                        out = "{\"ok\":false}";
                    }
                    final String payload = "window.__botResult(" + jsStr(cb) + "," + jsStr(out) + ")";
                    runOnUiThread(new Runnable() {
                        public void run() {
                            if (web != null) web.evaluateJavascript(payload, null);
                        }
                    });
                }
            }).start();
        }

        @JavascriptInterface
        public void setActive(int n) {
            if (n > 0) BotService.start(MainActivity.this, n);
            else BotService.stop(MainActivity.this);
        }

        @JavascriptInterface
        public void battery() {
            try {
                Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                i.setData(Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Exception e) {
            }
        }

        @JavascriptInterface
        public void test() {
            BotService.notify(MainActivity.this, "Forge", "Voila a quoi ressemble une alerte Forge.");
        }
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(0xFF0A0D14);
        getWindow().setNavigationBarColor(0xFF0A0D14);

        BotService.channel(this);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setSupportZoom(false);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        web.setBackgroundColor(0xFF0A0D14);
        web.setWebViewClient(new WebViewClient());
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.addJavascriptInterface(new Bridge(), "AndroidBot");
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);

        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}
