package com.itxinfei.wms.pda;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * 心飞 WMS PDA 的本地壳：H5 资源随 APK 打包，由 LocalServer 在 127.0.0.1 提供。
 * 这样既不依赖公网，也避开 file:// 下 ES Module 的 origin 限制。
 */
public class MainActivity extends Activity {

    private static final int PORT = 9180;
    private static final int REQ_CAMERA = 1001;

    private LocalServer server;
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.setStatusBarColor(Color.rgb(15, 23, 42));
        window.setNavigationBarColor(Color.rgb(15, 23, 42));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
        }

        try {
            server = new LocalServer(this, PORT);
            server.start();
        } catch (IOException first) {
            // 9180 被占用时退回随机端口，页面地址按实际端口生成。
            try {
                server = new LocalServer(this, 0);
                server.start();
            } catch (IOException second) {
                Toast.makeText(this, "本地资源服务启动失败：" + second.getMessage(), Toast.LENGTH_LONG).show();
                finish();
                return;
            }
        }

        webView = new WebView(this);
        configure(webView);
        setContentView(webView);
        webView.loadUrl("http://127.0.0.1:" + server.getPort() + "/");
    }

    private void configure(WebView view) {
        WebSettings settings = view.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setUserAgentString(settings.getUserAgentString() + " ItxinfeiWMS-PDA/1.0");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        final String scannerJs = readAsset("scanner.js");
        view.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView v, String url) {
                if (!scannerJs.isEmpty()) {
                    v.evaluateJavascript(scannerJs, null);
                    v.postDelayed(() -> v.evaluateJavascript(scannerJs, null), 1500);
                }
            }
        });
        view.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(android.webkit.ConsoleMessage message) {
                android.util.Log.i("ITXINFEI-WMS", "console: " + message.message());
                return true;
            }
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> request.grant(request.getResources()));
            }
        });
        view.setOnLongClickListener(v -> true);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.loadUrl("about:blank");
            webView.destroy();
            webView = null;
        }
        if (server != null) {
            server.stop();
            server = null;
        }
        super.onDestroy();
    }

    private String readAsset(String path) {
        try (InputStream in = getAssets().open(path);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), "UTF-8");
        } catch (IOException e) {
            return "";
        }
    }
}
