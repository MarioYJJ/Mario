package com.mario.teleprompter;
import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Environment;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Locale;
public class MainActivity extends Activity {
    private WebView web;
    private WindowManager wm;
    private FrameLayout floatView;
    private LinearLayout floatInner;
    private TextView floatText;
    private float floatSize = 30f;
    private int floatAlpha = 80;
    private GradientDrawable floatBg;
    private boolean floatLocked = false;
    private WindowManager.LayoutParams floatLp;
    private String pendingText = "";
    private ValueCallback<Uri[]> fileCallback;
    public class Bridge {
        @JavascriptInterface public void startFloat(final String text, final int alpha, final int font) {
            runOnUiThread(new Runnable(){ public void run(){
                pendingText = text == null ? "" : text;
                floatAlpha = Math.max(40, Math.min(100, alpha));
                if (font > 0) floatSize = font;
                floatLocked = false;
                if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(MainActivity.this)) {
                    Toast.makeText(MainActivity.this, "请允许悬浮窗权限", Toast.LENGTH_LONG).show();
                    Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                    return;
                }
                showFloat(pendingText);
            }});
        }
        @JavascriptInterface public void setAlpha(final int alpha) {
            runOnUiThread(new Runnable(){ public void run(){
                floatAlpha = Math.max(40, Math.min(100, alpha));
                if (floatView != null && floatLp != null && wm != null) {
                    floatLp.alpha = floatAlpha / 100f;
                    if (floatBg != null) floatBg.setColor(
                        Color.argb(40 + floatAlpha * 18 / 10, 8, 12, 24));
                    wm.updateViewLayout(floatView, floatLp);
                }
            }});
        }
    }


    private void jsCall(String js) {
        runOnUiThread(new Runnable(){ public void run(){
            if (web != null) web.evaluateJavascript(js, null);
        }});
    }

    /* ---------- 6 rehearsal recording ---------- */
    private MediaRecorder recorder;
    private MediaPlayer player;
    public class RecBridge {
        @JavascriptInterface public void start() {
            runOnUiThread(new Runnable(){ public void run(){ startRec(); }});
        }
        @JavascriptInterface public void stop() {
            runOnUiThread(new Runnable(){ public void run(){ stopRec(); }});
        }
        @JavascriptInterface public void play() {
            runOnUiThread(new Runnable(){ public void run(){ playRec(); }});
        }
        @JavascriptInterface public void stopPlay() {
            runOnUiThread(new Runnable(){ public void run(){ stopPlayRec(); }});
        }
    }
    private File recFile() { return new File(getFilesDir(), "rehearsal.m4a"); }
    private void startRec() {
        if (recorder != null) return;
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1003);
            return;
        }
        stopPlayRec();
        try {
            recorder = new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioSamplingRate(44100);
            recorder.setAudioEncodingBitRate(128000);
            recorder.setOutputFile(recFile().getAbsolutePath());
            recorder.prepare();
            recorder.start();
            jsCall("window.__recState && window.__recState('recording')");
        } catch (Exception e) {
            if (recorder != null) { try { recorder.release(); } catch (Exception ignored) {} recorder = null; }
            jsCall("window.__recState && window.__recState('error:none')");
        }
    }
    private void stopRec() {
        if (recorder == null) return;
        boolean ok = true;
        try { recorder.stop(); } catch (Exception e) { ok = false; }
        finally { recorder.release(); recorder = null; }
        if (!ok) recFile().delete();
        jsCall("window.__recState && window.__recState('" + (ok ? "recorded" : "error:none") + "')");
    }
    private void playRec() {
        if (recorder != null) return;
        if (!recFile().exists()) {
            jsCall("window.__recState && window.__recState('error:none')");
            return;
        }
        stopPlayRec();
        try {
            player = new MediaPlayer();
            player.setDataSource(recFile().getAbsolutePath());
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener(){
                public void onCompletion(MediaPlayer mp){ stopPlayRec(); }
            });
            player.prepare();
            player.start();
            jsCall("window.__recState && window.__recState('playing')");
        } catch (Exception e) {
            stopPlayRec();
            jsCall("window.__recState && window.__recState('error:none')");
        }
    }
    private void stopPlayRec() {
        if (player != null) {
            try { player.stop(); } catch (Exception e) {}
            player.release();
            player = null;
            jsCall("window.__recState && window.__recState('stopped')");
        }
    }
    @Override public void onRequestPermissionsResult(int requestCode,
            String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != 1003) return;
        if (grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) startRec();
        else jsCall("window.__recState && window.__recState('error:permission')");
    }

    private void showFloat(String text) {
        removeFloat();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        floatView = new FrameLayout(this);
        floatInner = new LinearLayout(this);
        floatInner.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = floatBg = new GradientDrawable();
        bg.setColor(Color.argb(40 + floatAlpha * 18 / 10, 8, 12, 24));
        bg.setCornerRadius(36f);
        bg.setStroke(2, Color.argb(120, 180, 220, 255));
        floatInner.setBackground(bg);
        floatInner.setPadding(36, 22, 36, 22);
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.END);
        String[] labels = {"A-", "A+", "锁定", "关闭"};
        for (int k = 0; k < labels.length; k++) {
            final int idx = k;
            Button b = new Button(this);
            b.setText(labels[k]);
            b.setTextColor(Color.WHITE);
            b.setBackgroundColor(Color.TRANSPARENT);
            b.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){
                if (idx == 0 || idx == 1) {
                    floatSize = idx == 0 ? Math.max(14f, floatSize - 2f)
                                         : Math.min(110f, floatSize + 2f);
                    floatText.setTextSize(floatSize);
                    if (web != null) web.evaluateJavascript(
                        "window.__floatFont && window.__floatFont(" + (int) floatSize + ")", null);
                }
                else if (idx == 2) {
                    floatLocked = !floatLocked;
                    ((Button) v).setText(floatLocked ? "解锁" : "锁定");
                    Toast.makeText(MainActivity.this,
                        floatLocked ? "已锁定，不会误触拖动" : "已解锁", Toast.LENGTH_SHORT).show();
                }
                else removeFloat();
            }});
            bar.addView(b);
        }
        floatInner.addView(bar);
        ScrollView sv = new ScrollView(this);
        sv.setOnTouchListener(new View.OnTouchListener(){
            public boolean onTouch(View v, MotionEvent e){ return floatLocked; }
        });
        floatText = new TextView(this);
        floatText.setText(text.length() == 0 ? "先在提词器里粘贴稿子" : text);
        floatText.setTextColor(Color.WHITE);
        floatText.setTextSize(floatSize);
        floatText.setLineSpacing(0, 1.45f);
        sv.addView(floatText);
        floatInner.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        floatView.addView(floatInner, new FrameLayout.LayoutParams(-1, -1));
        int type = Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;
        final WindowManager.LayoutParams lp = floatLp = new WindowManager.LayoutParams(
            (int)(getResources().getDisplayMetrics().widthPixels * 0.92),
            (int)(getResources().getDisplayMetrics().heightPixels * 0.42),
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT);
        lp.alpha = floatAlpha / 100f;
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.x = (getResources().getDisplayMetrics().widthPixels - lp.width) / 2;
        lp.y = 140;
        bar.setOnTouchListener(new View.OnTouchListener(){
            float sx, sy; int ox, oy;
            public boolean onTouch(View v, MotionEvent e){
                if (floatLocked) return true;
                if (e.getAction() == MotionEvent.ACTION_DOWN) { sx = e.getRawX(); sy = e.getRawY(); ox = lp.x; oy = lp.y; return true; }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    lp.x = ox + (int)(e.getRawX() - sx);
                    lp.y = oy + (int)(e.getRawY() - sy);
                    wm.updateViewLayout(floatView, lp); return true;
                }
                return false;
            }
        });

        // drag edges / corners to resize freely
        final int EDGE = 44;
        int[][] zones = {
            {Gravity.LEFT, EDGE, -1}, {Gravity.RIGHT, EDGE, -1},
            {Gravity.BOTTOM, -1, EDGE},
            {Gravity.BOTTOM | Gravity.LEFT, EDGE * 2, EDGE * 2},
            {Gravity.BOTTOM | Gravity.RIGHT, EDGE * 2, EDGE * 2}
        };
        for (int z = 0; z < zones.length; z++) {
            final int grav = zones[z][0];
            View handle = new View(this);
            FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(zones[z][1], zones[z][2], grav);
            handle.setLayoutParams(hp);
            handle.setOnTouchListener(new View.OnTouchListener(){
                float sx, sy; int ow, oh, ox;
                public boolean onTouch(View v, MotionEvent e){
                    if (floatLocked) return true;
                    int sw = getResources().getDisplayMetrics().widthPixels;
                    int sh = getResources().getDisplayMetrics().heightPixels;
                    if (e.getAction() == MotionEvent.ACTION_DOWN) {
                        sx = e.getRawX(); sy = e.getRawY();
                        ow = lp.width; oh = lp.height; ox = lp.x;
                        return true;
                    }
                    if (e.getAction() == MotionEvent.ACTION_MOVE) {
                        int dx = (int)(e.getRawX() - sx);
                        int dy = (int)(e.getRawY() - sy);
                        if ((grav & Gravity.RIGHT) == Gravity.RIGHT) {
                            lp.width = Math.max((int)(sw*0.4), Math.min(sw - lp.x, ow + dx));
                        }
                        if ((grav & Gravity.LEFT) == Gravity.LEFT) {
                            int nw = Math.max((int)(sw*0.4), Math.min(ox + ow, ow - dx));
                            lp.x = ox + (ow - nw);
                            lp.width = nw;
                        }
                        if ((grav & Gravity.BOTTOM) == Gravity.BOTTOM) {
                            lp.height = Math.max((int)(sh*0.15), Math.min((int)(sh*0.9), oh + dy));
                        }
                        wm.updateViewLayout(floatView, lp);
                        return true;
                    }
                    return false;
                }
            });
            floatView.addView(handle);
        }
        wm.addView(floatView, lp);
        Toast.makeText(this, "悬浮提词已开启，可切到相机使用", Toast.LENGTH_SHORT).show();
    }
    private void resizeFloat(float f) {
        if (floatView == null || floatLp == null || wm == null) return;
        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;
        floatLp.width = Math.max((int)(sw*0.45), Math.min(sw, (int)(floatLp.width * f)));
        floatLp.height = Math.max((int)(sh*0.18), Math.min((int)(sh*0.85), (int)(floatLp.height * f)));
        wm.updateViewLayout(floatView, floatLp);
    }
    private void removeFloat() {
        if (floatView != null && wm != null) {
            try { wm.removeView(floatView); } catch (Exception ignored) {}
        }
        floatView = null;
        floatText = null;
        floatInner = null;
        floatBg = null;
        floatLp = null;
    }
    /* Lock layout size: ignore system display-size / font-size settings,
       always lay out as a 470dp-wide phone. */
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
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        if (Build.VERSION.SDK_INT >= 28) {
            getWindow().getAttributes().layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        hideSystemBars();
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setTextZoom(100);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, android.webkit.WebResourceRequest request) {
                return !request.isForMainFrame() || !"file:///android_asset/index.html".equals(request.getUrl().toString());
            }
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                    FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                String[] types = params.getAcceptTypes();
                if (types != null && types.length > 0 && types[0].length() > 0) {
                    i.setType(types[0]);
                    if (types.length > 1) i.putExtra(Intent.EXTRA_MIME_TYPES, types);
                } else i.setType("*/*");
                try { startActivityForResult(i, 1001); }
                catch (Exception e) { fileCallback = null; return false; }
                return true;
            }
        });
        web.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        web.addJavascriptInterface(new Bridge(), "AndroidFloat");
        web.addJavascriptInterface(new ThemeBridge(), "AndroidTheme");
        web.addJavascriptInterface(new RecBridge(), "AndroidRec");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }
    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }
    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }
    @Override protected void onResume() {
        super.onResume();
        if (pendingText.length() > 0 && floatView == null
            && (Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this))) {
            // wait for user to tap again to avoid surprise popups
        }
    }
    @Override protected void onDestroy() {
        if (recorder != null) {
            try { recorder.stop(); } catch (Exception ignored) {}
            try { recorder.release(); } catch (Exception ignored) {}
            recorder = null;
        }
        if (player != null) { try { player.release(); } catch (Exception ignored) {} player = null; }
        removeFloat();
        if (fileCallback != null) { fileCallback.onReceiveValue(null); fileCallback = null; }
        if (web != null) {
            web.removeJavascriptInterface("AndroidFloat");
            web.removeJavascriptInterface("AndroidRec");
            web.removeJavascriptInterface("AndroidTheme");
            android.view.ViewParent parent = web.getParent();
            if (parent instanceof android.view.ViewGroup) ((android.view.ViewGroup) parent).removeView(web);
            web.destroy(); web = null;
        }
        super.onDestroy();
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1001 && fileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                result = new Uri[]{ data.getData() };
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }
    @Override public void onBackPressed() {
        if (web == null) { super.onBackPressed(); return; }
        web.evaluateJavascript(
            "(window.__marioBack && window.__marioBack()) ? 'handled' : 'exit'",
            new ValueCallback<String>() {
                @Override public void onReceiveValue(String value) {
                    if (value == null || !value.contains("handled")) finish();
                }
            });
    }
    public class ThemeBridge {
        @JavascriptInterface public boolean isDark() {
            int mode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            return mode == Configuration.UI_MODE_NIGHT_YES;
        }
    }

}
