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
import android.content.Intent;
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
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(0x00000000);
        getWindow().setNavigationBarColor(0x00000000);
        if (android.os.Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams attrs = getWindow().getAttributes();
            attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(attrs);
        }
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setTextZoom(100);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(false);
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
        web.setBackgroundColor(0xff080b0d);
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
        // Keep system bars outside the WebView's content area, including cutouts.
        getWindow().getDecorView().setSystemUiVisibility(0);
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
