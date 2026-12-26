package io.github.fatfudosys.lanting;

import android.annotation.TargetApi;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Display;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Collections;

public final class MainActivity extends Activity {
    /** Google 保留給 App 內建網頁用的網域，不會真的連出去；固定網址讓練字紀錄可以一直保存。 */
    private static final String HOST = "appassets.androidplatform.net";
    private static final int PICK = 1;

    private PenWebView web;
    private GravityFeed gravity;
    private FileSaver files;
    private ValueCallback<Uri[]> picking;
    private boolean immersive = true, resumed;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        files = new FileSaver(this);
        fastDisplay();
        load();
        if (Build.VERSION.SDK_INT >= 33) Back.on(this);
    }

    /** Android 13 起的返回方式（以 Android 16 為目標後，舊的 onBackPressed 不再被呼叫）。 */
    @TargetApi(33)
    private static final class Back {
        static void on(final MainActivity a) {
            a.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, new OnBackInvokedCallback() {
                @Override public void onBackInvoked() { a.back(); }
            });
        }
    }

    private void load() {
        web = new PenWebView(this);
        web.setBackgroundColor(getColor(R.color.paper));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);   // 匯入字帖圖片用
        s.setGeolocationEnabled(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setTextZoom(100);   // 版面以網頁為準，不受系統字級影響
        web.addJavascriptInterface(new Bridge(), "LTApp");
        web.setWebViewClient(new Client());
        web.setWebChromeClient(new Chrome());
        web.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                v.setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, 0, r - l, b - t)));   // 寫到邊緣時不要變成返回手勢
            }
        });
        gravity = new GravityFeed(this, web.pen);
        setContentView(web, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        web.loadUrl("https://" + HOST + "/index.html");
        bars();
        if (resumed) gravity.start();
    }

    /** 用這個解析度下最高的更新率。 */
    private void fastDisplay() {
        Display d = getWindowManager().getDefaultDisplay();
        Display.Mode now = d.getMode(), best = now;
        for (Display.Mode m : d.getSupportedModes())
            if (m.getPhysicalWidth() == now.getPhysicalWidth() && m.getPhysicalHeight() == now.getPhysicalHeight() && m.getRefreshRate() > best.getRefreshRate()) best = m;
        WindowManager.LayoutParams p = getWindow().getAttributes();
        p.preferredDisplayModeId = best.getModeId();
        getWindow().setAttributes(p);
    }

    @SuppressWarnings("deprecation")
    private void bars() {
        View v = getWindow().getDecorView();
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController c = v.getWindowInsetsController();
            if (c == null) return;
            c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            if (immersive) c.hide(WindowInsets.Type.systemBars()); else c.show(WindowInsets.Type.systemBars());
        } else {
            int f = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (immersive) f |= View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
            v.setSystemUiVisibility(f);
        }
    }

    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) bars(); }

    @Override protected void onResume() { super.onResume(); resumed = true; web.onResume(); gravity.start(); }

    @Override protected void onPause() { resumed = false; gravity.stop(); web.onPause(); super.onPause(); }

    @Override protected void onDestroy() {
        files.abortAll();
        ((ViewGroup) web.getParent()).removeView(web);
        web.destroy();
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() { back(); }

    /** 先讓網頁關掉開著的選單或回上一層；沒有可關的才離開。 */
    private void back() {
        web.evaluateJavascript("window.__appBack?__appBack():false", new ValueCallback<String>() {
            @Override public void onReceiveValue(String v) { if (!"true".equals(v)) moveTaskToBack(true); }
        });
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code != PICK || picking == null) return;
        Uri[] u = null;
        if (result == RESULT_OK && data != null) {
            ClipData c = data.getClipData();
            if (c != null && c.getItemCount() > 0) {
                u = new Uri[c.getItemCount()];
                for (int i = 0; i < u.length; i++) u[i] = c.getItemAt(i).getUri();
            } else if (data.getData() != null) u = new Uri[]{data.getData()};
        }
        picking.onReceiveValue(u);
        picking = null;
    }

    private final class Client extends WebViewClient {
        /** 只提供 App 裡的網頁，其他網址一律沒有內容。 */
        @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
            Uri u = r.getUrl();
            String s = u.getScheme();
            if (!"https".equals(s) && !"http".equals(s)) return null;   // blob:、data: 由網頁自己處理
            if (HOST.equals(u.getHost()) && "/index.html".equals(u.getPath()))
                try { return new WebResourceResponse("text/html", "utf-8", getAssets().open("index.html")); }
                catch (IOException e) { /* 往下回 404 */ }
            return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", Collections.<String, String>emptyMap(), new ByteArrayInputStream(new byte[0]));
        }

        @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }

        @Override public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) { if (v == web) web.pen.setReady(false); }

        /** 網頁程序被系統收回（記憶體不足）時重開，練字紀錄都已經存檔。 */
        @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
            if (v != web) return true;
            gravity.stop();
            files.abortAll();
            if (picking != null) { picking.onReceiveValue(null); picking = null; }
            ((ViewGroup) web.getParent()).removeView(web);
            web.destroy();
            load();
            return true;
        }
    }

    private final class Chrome extends WebChromeClient {
        @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
            if (picking != null) picking.onReceiveValue(null);
            picking = cb;
            Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
                    .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
            try { startActivityForResult(i, PICK); return true; }
            catch (ActivityNotFoundException e) { picking = null; return false; }
        }
    }

    /** 給網頁用的功能；都在背景執行緒被呼叫。 */
    private final class Bridge {
        private final PenWebView owner = web;

        @JavascriptInterface public void ready() {
            runOnUiThread(new Runnable() {
                @Override public void run() { if (owner == web) { owner.pen.setReady(true); gravity.resend(); } }
            });
        }

        @JavascriptInterface public void immersive(final boolean on) {
            runOnUiThread(new Runnable() { @Override public void run() { immersive = on; bars(); } });
        }

        @JavascriptInterface public int fileBegin(String name, String mime) {
            int id = files.begin(name, mime);
            if (id < 0) say("無法存檔，請確認儲存空間足夠");
            return id;
        }

        @JavascriptInterface public boolean fileChunk(int id, String b64) { return files.chunk(id, b64); }

        /** mode：0 存檔、1 存檔後分享、-1 放棄。 */
        @JavascriptInterface public boolean fileEnd(int id, final int mode) {
            final FileSaver.Item it = files.end(id, mode >= 0);
            if (it == null) { say("存檔失敗，請確認儲存空間足夠"); return false; }
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    if (mode == 1) share(it);
                }
            });
            if (mode != 1) say("已存到「" + (it.image ? "圖片" : "下載") + "／" + FileSaver.DIR + "」");
            return true;
        }

        private void say(final String t) {
            runOnUiThread(new Runnable() { @Override public void run() { Toast.makeText(MainActivity.this, t, Toast.LENGTH_LONG).show(); } });
        }
    }

    private void share(FileSaver.Item it) {
        Intent i = new Intent(Intent.ACTION_SEND).setType(it.mime).putExtra(Intent.EXTRA_STREAM, it.uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.setClipData(ClipData.newRawUri(null, it.uri));
        try { startActivity(Intent.createChooser(i, null)); }
        catch (ActivityNotFoundException e) { Toast.makeText(this, "沒有可以分享的 App", Toast.LENGTH_SHORT).show(); }
    }
}
