package com.mario.party;
import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.media.SoundPool;
import android.media.AudioAttributes;
import android.content.res.AssetFileDescriptor;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebChromeClient;
import android.webkit.ValueCallback;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> fileCb;
    private SoundPool pool;
    private int sndBoomId;
    private boolean boomReady;
    private static final String HOME = "file:///android_asset/index.html";
    public class Bridge {
        @JavascriptInterface public void playSound(final String name) {
            if (!"boom".equals(name)) return;
            runOnUiThread(() -> {
                if (pool != null && boomReady) pool.play(sndBoomId, 1f, 1f, 1, 0, 1f);
            });
        }
        @JavascriptInterface public void setOrientation(final String o) {
            runOnUiThread(() -> setRequestedOrientation(
                "landscape".equals(o) ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                                      : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
        }
    }
    /* Lock layout size: ignore system display-size / font-size settings. */
    @Override protected void attachBaseContext(Context base) {
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.fontScale = 1f;
        int w = Math.min(base.getResources().getDisplayMetrics().widthPixels,
                         base.getResources().getDisplayMetrics().heightPixels);
        if (w > 0) cfg.densityDpi = Math.round(w * 160f / 470f);
        super.attachBaseContext(base.createConfigurationContext(cfg));
    }
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        getWindow().setNavigationBarColor(android.graphics.Color.TRANSPARENT);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setTextZoom(100);
        /* Force a 470 CSS-px layout width whatever the system display size. */
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        float cssW = Math.min(dm.widthPixels, dm.heightPixels) / dm.density;
        web.setInitialScale(Math.round(cssW / 470f * 100f));
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        web.addJavascriptInterface(new Bridge(), "Android");
        // The JavaScript bridge is only for this bundled, offline page.
        s.setAllowFileAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return !HOME.equals(r.getUrl().toString());
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("image/*");
                try { startActivityForResult(Intent.createChooser(i, "Choose image"), 1001); }
                catch (Exception e) { fileCb = null; cb.onReceiveValue(null); return true; }
                return true;
            }
        });
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        setContentView(web);
        hideBars();
        pool = new SoundPool.Builder().setMaxStreams(4)
            .setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        pool.setOnLoadCompleteListener((p, id, status) -> {
            if (id == sndBoomId && status == 0) boomReady = true;
        });
        try (AssetFileDescriptor a2 = getAssets().openFd("boom.wav")) {
            sndBoomId = pool.load(a2, 1);
        } catch (Exception e) {
            android.util.Log.w("PartyGame", "Unable to load boom.wav", e);
        }
        web.loadUrl(HOME);
    }
    private void hideBars() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) hideBars(); }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 1001 && fileCb != null) {
            Uri[] r = null;
            if (res == RESULT_OK && data != null && data.getData() != null)
                r = new Uri[]{data.getData()};
            fileCb.onReceiveValue(r);
            fileCb = null;
        }
    }
    @Override protected void onPause() { super.onPause(); if (web != null) web.onPause(); }
    @Override protected void onResume() { super.onResume(); if (web != null) web.onResume(); }
    @Override public void onBackPressed() {
        if (web == null) { finish(); return; }
        web.evaluateJavascript("(window.__back&&window.__back())?'1':'0'", v -> {
            if (web == null || (v != null && v.contains("1"))) return;
            String u = web.getUrl();
            if (u != null && !u.endsWith("/index.html")) {
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                web.loadUrl(HOME);
            } else finish();
        });
    }
}
