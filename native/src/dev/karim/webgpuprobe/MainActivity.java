package dev.karim.webgpuprobe;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.webkit.WebViewAssetLoader;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import java.io.ByteArrayInputStream;
import java.util.Collections;
import org.json.JSONObject;

// A probe, not an app: it opens one local page that asks the WebView for WebGPU and prints what it
// gets. No network permission, no storage, no bridge that writes anything except the clipboard.
public final class MainActivity extends Activity {
    private static final String HOST = WebViewAssetLoader.DEFAULT_DOMAIN;
    private static final String HOME = "https://" + HOST + "/assets/index.html";
    private WebView web;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(18, 16, 15));
        getWindow().setNavigationBarColor(Color.rgb(18, 16, 15));
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(18, 16, 15));
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setGeolocationEnabled(false);
        s.setSupportMultipleWindows(false);
        s.setSupportZoom(false);
        s.setTextZoom(100);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return !r.getUrl().toString().startsWith("https://" + HOST + "/assets/");
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                Uri url = r.getUrl();
                if ("https".equals(url.getScheme()) && HOST.equals(url.getHost()) && url.getPath() != null
                        && url.getPath().startsWith("/assets/")) {
                    WebResourceResponse asset = loader.shouldInterceptRequest(url);
                    if (asset != null) return asset;
                }
                return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found",
                        Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
            }
        });
        web.addJavascriptInterface(new Probe(), "AndroidProbe");
        setContentView(web);
        web.loadUrl(HOME);
    }

    @Override protected void onDestroy() {
        if (web != null) {
            web.removeJavascriptInterface("AndroidProbe");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    private static boolean feature(String name) {
        try {
            return WebViewFeature.isFeatureSupported(name);
        } catch (Exception e) {
            return false;
        }
    }

    // What the phone and its WebView are, as plain values for the page to print.
    private final class Probe {
        @JavascriptInterface public String info() {
            JSONObject o = new JSONObject();
            try {
                o.put("model", Build.MODEL == null ? "" : Build.MODEL);
                o.put("manufacturer", Build.MANUFACTURER == null ? "" : Build.MANUFACTURER);
                o.put("device", Build.DEVICE == null ? "" : Build.DEVICE);
                o.put("android", Build.VERSION.RELEASE == null ? "" : Build.VERSION.RELEASE);
                o.put("sdk", Build.VERSION.SDK_INT);
                PackageInfo p = null;
                try { p = WebViewCompat.getCurrentWebViewPackage(MainActivity.this); } catch (Exception ignored) { }
                o.put("webviewPackage", p == null || p.packageName == null ? "" : p.packageName);
                o.put("webviewVersion", p == null || p.versionName == null ? "" : p.versionName);
                o.put("dawn", feature("WEBGPU"));
                o.put("graphicsToggle", feature("WEB_GRAPHICS_ENABLED"));
            } catch (Exception e) {
                try { o.put("error", String.valueOf(e)); } catch (Exception ignored) { }
            }
            return o.toString();
        }

        @JavascriptInterface public String copy(String text) {
            if (text == null || text.length() > 20000) return "ERR";
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm == null) return "ERR";
                cm.setPrimaryClip(ClipData.newPlainText("فحص WebGPU", text));
                return "OK";
            } catch (Exception e) {
                return "ERR";
            }
        }
    }
}
