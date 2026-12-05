package com.velaslamour.launcher;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Pantalla de inicio de Velas L'amour. Muestra el diseño (assets/index.html) en pantalla completa
 * y lo conecta con el celular a través de {@link Bridge}.
 */
public class MainActivity extends Activity {

    protected WebView web;
    protected Bridge bridge;
    private BroadcastReceiver packages;

    /** La pantalla de bloqueo reutiliza esta clase y responde true. */
    protected boolean lockMode() {
        return false;
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window w = getWindow();
        w.setStatusBarColor(0xFFFCE9F6);
        w.setNavigationBarColor(0xFFC955AD);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        web = new WebView(this);
        web.setBackgroundColor(0xFFFCE9F6);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(false);
        s.setAllowUniversalAccessFromFileURLs(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setTextZoom(100);

        bridge = new Bridge(this, web);
        web.addJavascriptInterface(bridge, "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if ("file".equals(u.getScheme())) {
                    return false;
                }
                bridge.openUrl(u.toString());
                return true;
            }
        });
        web.loadUrl("file:///android_asset/index.html" + (lockMode() ? "#lock" : ""));

        if (!lockMode()) {
            packages = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    bridge.loadApps();
                }
            };
            IntentFilter f = new IntentFilter();
            f.addAction(Intent.ACTION_PACKAGE_ADDED);
            f.addAction(Intent.ACTION_PACKAGE_REMOVED);
            f.addAction(Intent.ACTION_PACKAGE_CHANGED);
            f.addAction(Intent.ACTION_PACKAGE_REPLACED);
            f.addDataScheme("package");
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(packages, f, Context.RECEIVER_EXPORTED);
            } else {
                registerReceiver(packages, f);
            }
            if (Bridge.lockServiceEnabled(this)) {
                LockService.start(this);
            }
        }
    }

    protected void js(String code) {
        if (web != null) {
            web.evaluateJavascript(code, null);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // Tocar "Inicio" estando ya en el launcher: volver a la pantalla principal.
        js("window.goHome&&goHome()");
    }

    @Override
    protected void onResume() {
        super.onResume();
        js("window.onResumeApp&&onResumeApp()");
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        // Un launcher nunca se cierra con "Atrás": la página decide qué cerrar.
        js("window.onBack&&onBack()");
    }

    @Override
    protected void onDestroy() {
        if (packages != null) {
            try {
                unregisterReceiver(packages);
            } catch (Exception ignored) {
            }
        }
        if (web != null) {
            web.removeJavascriptInterface("Android");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
