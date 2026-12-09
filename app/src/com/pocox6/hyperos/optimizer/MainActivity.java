package com.pocox6.hyperos.optimizer;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private FrameLayout rootLayout;
    private WebView webView;
    private final ExecutorService rootExecutor = Executors.newSingleThreadExecutor();

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int nightModeFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDark = (nightModeFlags == Configuration.UI_MODE_NIGHT_YES);
        int bgColor = isDark ? Color.BLACK : Color.parseColor("#F7F7F7");

        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(bgColor);
        rootLayout.setOnApplyWindowInsetsListener((v, windowInsets) -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets insets = windowInsets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()
                );
                v.setPadding(insets.left, insets.top, insets.right, insets.bottom);
                return WindowInsets.CONSUMED;
            } else {
                v.setPadding(
                        windowInsets.getSystemWindowInsetLeft(),
                        windowInsets.getSystemWindowInsetTop(),
                        windowInsets.getSystemWindowInsetRight(),
                        windowInsets.getSystemWindowInsetBottom()
                );
                return windowInsets.consumeSystemWindowInsets();
            }
        });

        webView = new WebView(this);
        webView.setBackgroundColor(bgColor);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setVerticalScrollBarEnabled(false);
        webView.setHorizontalScrollBarEnabled(false);
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (uri != null && !"file".equalsIgnoreCase(uri.getScheme())) {
                    openUriExternally(uri);
                    return true;
                }
                return false;
            }
        });
        webView.addJavascriptInterface(new RootBridge(), "AndroidBridge");

        rootLayout.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        setContentView(rootLayout);
        rootLayout.requestApplyInsets();
        applySystemBars(isDark);
        webView.loadUrl("file:///android_asset/index.html");
    }

    private void openUriExternally(Uri uri) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Throwable ignored) {}
    }

    private void applySystemBars(boolean isDark) {
        try {
            int bgColor = isDark ? Color.BLACK : Color.parseColor("#F7F7F7");
            if (rootLayout != null) rootLayout.setBackgroundColor(bgColor);
            if (webView != null) webView.setBackgroundColor(bgColor);

            Window window = getWindow();
            if (window == null) return;
            View decor = window.getDecorView();
            if (decor == null) return;

            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(bgColor);
            window.setNavigationBarColor(bgColor);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.setNavigationBarContrastEnforced(false);
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowInsetsController controller = decor.getWindowInsetsController();
                if (controller != null) {
                    int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    controller.setSystemBarsAppearance(isDark ? 0 : mask, mask);
                }
            } else {
                int flags = decor.getSystemUiVisibility();
                if (isDark) {
                    flags &= ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
                } else {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
                decor.setSystemUiVisibility(flags);
            }
        } catch (Throwable ignored) {}
    }

    @Override
    public void onBackPressed() {
        if (webView != null) {
            webView.evaluateJavascript("window.handleBack && window.handleBack()", res -> {
                if ("false".equals(res)) {
                    finish();
                }
            });
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        rootExecutor.shutdownNow();
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }

    public class RootBridge {
        @JavascriptInterface
        public void setThemeBars(final boolean isDark) {
            runOnUiThread(() -> applySystemBars(isDark));
        }

        @JavascriptInterface
        public void openUrl(final String url) {
            runOnUiThread(() -> {
                try {
                    openUriExternally(Uri.parse(url));
                } catch (Throwable ignored) {}
            });
        }

        @JavascriptInterface
        public String getDeviceSummary() {
            JSONObject obj = new JSONObject();
            try {
                obj.put("model", Build.MODEL);
                obj.put("device", Build.DEVICE);
                obj.put("sdk", Build.VERSION.SDK_INT);
            } catch (Exception ignored) {}
            return obj.toString();
        }

        @JavascriptInterface
        public void execRoot(final String callbackId, final String command) {
            rootExecutor.submit(() -> {
                JSONObject result = new JSONObject();
                Process process = null;
                try {
                    process = new ProcessBuilder("su", "-c", "sh").redirectErrorStream(false).start();
                    OutputStreamWriter stdin = new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8);
                    stdin.write(command);
                    stdin.write("\nexit\n");
                    stdin.flush();
                    stdin.close();

                    StringBuilder stdout = new StringBuilder();
                    StringBuilder stderr = new StringBuilder();

                    BufferedReader outReader = new BufferedReader(
                            new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
                    BufferedReader errReader = new BufferedReader(
                            new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8));

                    String line;
                    while ((line = outReader.readLine()) != null) {
                        stdout.append(line).append('\n');
                    }
                    while ((line = errReader.readLine()) != null) {
                        stderr.append(line).append('\n');
                    }

                    int exitCode = process.waitFor();
                    result.put("ok", exitCode == 0);
                    result.put("code", exitCode);
                    result.put("out", stdout.toString().trim());
                    result.put("err", stderr.toString().trim());
                } catch (Exception e) {
                    try {
                        result.put("ok", false);
                        result.put("code", -1);
                        result.put("out", "");
                        result.put("err", e.getMessage() != null ? e.getMessage() : "Root error");
                    } catch (Exception ignored) {}
                } finally {
                    if (process != null) {
                        process.destroy();
                    }
                }

                final String jsCall = "window.__onNativeResult && window.__onNativeResult("
                        + JSONObject.quote(callbackId) + "," + result.toString() + ");";
                runOnUiThread(() -> {
                    if (webView != null) {
                        webView.evaluateJavascript(jsCall, null);
                    }
                });
            });
        }
    }
}
