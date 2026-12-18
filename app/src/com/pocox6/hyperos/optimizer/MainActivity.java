package com.pocox6.hyperos.optimizer;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.LruCache;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private FrameLayout rootLayout;
    private WebView webView;
    private volatile String pendingOpenTab = "";
    private final ExecutorService rootExecutor = Executors.newSingleThreadExecutor();
    private final ExecutorService netExecutor = Executors.newCachedThreadPool();
    private final LruCache<String, byte[]> appIconCache = new LruCache<>(300);

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getIntent() != null) {
            String t = getIntent().getStringExtra("open_tab");
            if (t != null && !t.isEmpty()) pendingOpenTab = t;
        }
        OtaCheckJobService.schedule(this);
        if (Build.VERSION.SDK_INT >= 33 && OtaCheckJobService.isEnabled(this)
                && !OtaCheckJobService.hasNotificationPermission(this)) {
            SharedPreferences osp = getSharedPreferences(OtaCheckJobService.PREFS_OTA, MODE_PRIVATE);
            if (!osp.getBoolean("notif_asked", false)) {
                osp.edit().putBoolean("notif_asked", true).apply();
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1001);
            }
        }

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

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request != null ? request.getUrl() : null;
                if (uri != null
                        && "https".equalsIgnoreCase(uri.getScheme())
                        && "appicon.poco.local".equalsIgnoreCase(uri.getHost())) {
                    String pkg = uri.getLastPathSegment();
                    byte[] png = (pkg != null && !pkg.isEmpty()) ? getAppIconPng(pkg) : null;
                    if (png != null && png.length > 0) {
                        Map<String, String> headers = new HashMap<>();
                        headers.put("Access-Control-Allow-Origin", "*");
                        headers.put("Cache-Control", "max-age=3600");
                        return new WebResourceResponse(
                                "image/png", null, 200, "OK", headers, new ByteArrayInputStream(png)
                        );
                    }
                    return new WebResourceResponse(
                            "text/plain", "UTF-8", 404, "Not Found", null, new ByteArrayInputStream(new byte[0])
                    );
                }
                return super.shouldInterceptRequest(view, request);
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

    private byte[] getAppIconPng(String pkg) {
        synchronized (appIconCache) {
            byte[] cached = appIconCache.get(pkg);
            if (cached != null) return cached;
        }
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES);
            Drawable d = pm.getApplicationIcon(ai);
            if (d == null) return null;
            int size = 96;
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            d.setBounds(0, 0, size, size);
            d.draw(canvas);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.PNG, 90, baos);
            bmp.recycle();
            byte[] bytes = baos.toByteArray();
            synchronized (appIconCache) {
                appIconCache.put(pkg, bytes);
            }
            return bytes;
        } catch (Throwable ignored) {
            return null;
        }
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
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null) {
            String t = intent.getStringExtra("open_tab");
            if (t != null && !t.isEmpty()) {
                pendingOpenTab = t;
                if (webView != null) {
                    final String jsCall = "window.__openTab && window.__openTab(" + JSONObject.quote(t) + ");";
                    runOnUiThread(() -> webView.evaluateJavascript(jsCall, null));
                }
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1001) {
            boolean granted = grantResults != null && grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                OtaCheckJobService.schedule(this);
            }
            if (webView != null) {
                final String jsCall = "window.__onOtaPermResult && window.__onOtaPermResult(" + granted + ");";
                runOnUiThread(() -> webView.evaluateJavascript(jsCall, null));
            }
        }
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
        netExecutor.shutdownNow();
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }

    private void deliverResult(final String callbackId, final JSONObject result) {
        final String jsCall = "window.__onNativeResult && window.__onNativeResult("
                + JSONObject.quote(callbackId) + "," + result.toString() + ");";
        runOnUiThread(() -> {
            if (webView != null) {
                webView.evaluateJavascript(jsCall, null);
            }
        });
    }

    private HttpURLConnection openHttpFollowRedirects(String urlStr) throws Exception {
        String current = urlStr;
        for (int i = 0; i < 5; i++) {
            HttpURLConnection conn = (HttpURLConnection) new URL(current).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(20000);
            conn.setRequestProperty("User-Agent", "PocoX6Optimizer/3.0");
            conn.setRequestProperty("Cache-Control", "no-cache");
            int code = conn.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_TEMP
                    || code == HttpURLConnection.HTTP_MOVED_PERM
                    || code == HttpURLConnection.HTTP_SEE_OTHER
                    || code == 307 || code == 308) {
                String loc = conn.getHeaderField("Location");
                conn.disconnect();
                if (loc == null || loc.isEmpty()) {
                    throw new Exception("Redirect without Location");
                }
                current = new URL(new URL(current), loc).toString();
                continue;
            }
            return conn;
        }
        throw new Exception("Too many redirects");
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
        public boolean copyToClipboard(final String text) {
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm == null) return false;
                cm.setPrimaryClip(ClipData.newPlainText("PocoX6Optimizer", text != null ? text : ""));
                return true;
            } catch (Throwable ignored) {
                return false;
            }
        }

        @JavascriptInterface
        public String getInitialTab() {
            String t = pendingOpenTab;
            pendingOpenTab = "";
            return t != null ? t : "";
        }

        @JavascriptInterface
        public void syncInstalledModuleCode(int modCode) {
            OtaCheckJobService.syncInstalledModuleCode(MainActivity.this, modCode);
        }

        @JavascriptInterface
        public String getOtaNotifyPrefs() {
            OtaCheckJobService.schedule(MainActivity.this);
            JSONObject obj = new JSONObject();
            try {
                obj.put("enabled", OtaCheckJobService.isEnabled(MainActivity.this));
                obj.put("hasPermission", OtaCheckJobService.hasNotificationPermission(MainActivity.this));
                obj.put("scheduled", OtaCheckJobService.isJobScheduled(MainActivity.this));
                obj.put("error", OtaCheckJobService.lastScheduleError);
            } catch (Exception ignored) {}
            return obj.toString();
        }

        @JavascriptInterface
        public boolean testOtaNotification() {
            if (!OtaCheckJobService.hasNotificationPermission(MainActivity.this)) return false;
            OtaCheckJobService.showUpdateNotification(MainActivity.this, "v3.0 (тест)", 300);
            return true;
        }

        @JavascriptInterface
        public boolean setOtaNotifyEnabled(boolean enabled) {
            OtaCheckJobService.setEnabled(MainActivity.this, enabled);
            if (enabled && Build.VERSION.SDK_INT >= 33 && !OtaCheckJobService.hasNotificationPermission(MainActivity.this)) {
                runOnUiThread(() -> requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1001));
                return false;
            }
            return true;
        }

        @JavascriptInterface
        public String getDeviceSummary() {
            JSONObject obj = new JSONObject();
            try {
                obj.put("model", Build.MODEL);
                obj.put("device", Build.DEVICE);
                obj.put("sdk", Build.VERSION.SDK_INT);
                PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
                long vCode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ? pi.getLongVersionCode() : pi.versionCode;
                obj.put("appVersion", pi.versionName);
                obj.put("appVersionCode", vCode);
            } catch (Exception ignored) {}
            return obj.toString();
        }

        @JavascriptInterface
        public void fetchUrl(final String callbackId, final String urlStr) {
            netExecutor.submit(() -> {
                JSONObject result = new JSONObject();
                HttpURLConnection conn = null;
                try {
                    conn = openHttpFollowRedirects(urlStr);
                    int code = conn.getResponseCode();
                    InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    if (is != null) {
                        byte[] buf = new byte[4096];
                        int n;
                        while ((n = is.read(buf)) != -1) {
                            baos.write(buf, 0, n);
                        }
                        is.close();
                    }
                    String body = new String(baos.toByteArray(), StandardCharsets.UTF_8);
                    result.put("ok", code >= 200 && code < 300);
                    result.put("code", code);
                    result.put("out", body);
                    result.put("body", body);
                    result.put("err", code >= 400 ? ("HTTP " + code) : "");
                } catch (Exception e) {
                    try {
                        result.put("ok", false);
                        result.put("code", -1);
                        result.put("body", "");
                        result.put("err", e.getMessage() != null ? e.getMessage() : "Network error");
                    } catch (Exception ignored) {}
                } finally {
                    if (conn != null) conn.disconnect();
                }
                deliverResult(callbackId, result);
            });
        }

        @JavascriptInterface
        public void downloadAndInstallOta(final String callbackId, final String zipUrl) {
            netExecutor.submit(() -> {
                JSONObject result = new JSONObject();
                File otaFile = new File(getCacheDir(), "pocox6_ota.zip");
                HttpURLConnection conn = null;
                try {
                    conn = openHttpFollowRedirects(zipUrl);
                    int code = conn.getResponseCode();
                    if (code < 200 || code >= 300) {
                        throw new Exception("HTTP " + code);
                    }
                    try (InputStream is = conn.getInputStream();
                         FileOutputStream fos = new FileOutputStream(otaFile)) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = is.read(buf)) != -1) {
                            fos.write(buf, 0, n);
                        }
                    }
                    if (!otaFile.exists() || otaFile.length() < 8192) {
                        throw new Exception("Файл OTA повреждён или слишком мал");
                    }
                    try (InputStream check = new java.io.FileInputStream(otaFile)) {
                        int b0 = check.read();
                        int b1 = check.read();
                        if (b0 != 'P' || b1 != 'K') {
                            throw new Exception("Скачанный файл не является ZIP-архивом");
                        }
                    }
                } catch (Exception e) {
                    if (otaFile.exists()) otaFile.delete();
                    try {
                        result.put("ok", false);
                        result.put("code", -1);
                        result.put("out", "");
                        result.put("err", e.getMessage() != null ? e.getMessage() : "Ошибка загрузки OTA");
                    } catch (Exception ignored) {}
                    deliverResult(callbackId, result);
                    return;
                } finally {
                    if (conn != null) conn.disconnect();
                }

                final String zipPath = otaFile.getAbsolutePath();
                rootExecutor.submit(() -> {
                    JSONObject installRes = new JSONObject();
                    Process process = null;
                    try {
                        String cmd = ""
                                + "export PATH=\"/data/adb/ksu/bin:/data/adb/ap/bin:/data/adb/magisk:/debug_ramdisk:/sbin:$PATH\"\n"
                                + "mkdir -p /data/adb/poco_x6_smooth_state\n"
                                + "touch /data/adb/poco_x6_smooth_state/skip_live_apk_install\n"
                                + "SRC_ZIP=\"" + zipPath + "\"\n"
                                + "ZIP=\"/data/local/tmp/pocox6_ota.zip\"\n"
                                + "if ! cp -f \"$SRC_ZIP\" \"$ZIP\" 2>&1; then\n"
                                + "  echo \"Не удалось скопировать архив в /data/local/tmp\"\n"
                                + "  rm -f /data/adb/poco_x6_smooth_state/skip_live_apk_install\n"
                                + "  exit 1\n"
                                + "fi\n"
                                + "chmod 0644 \"$ZIP\" 2>/dev/null || true\n"
                                + "RC=127\n"
                                + "run_try() {\n"
                                + "  echo \"> $1\"\n"
                                + "  eval \"$2\" 2>&1\n"
                                + "  r=$?\n"
                                + "  echo \"[exit=$r]\"\n"
                                + "  return $r\n"
                                + "}\n"
                                + "if [ -d /data/adb/ksu ] && command -v ksud >/dev/null 2>&1; then\n"
                                + "  run_try \"ksud module install\" \"ksud module install \\\"$ZIP\\\"\"; RC=$?\n"
                                + "elif [ -x /data/adb/ksu/bin/ksud ]; then\n"
                                + "  run_try \"/data/adb/ksu/bin/ksud module install\" \"/data/adb/ksu/bin/ksud module install \\\"$ZIP\\\"\"; RC=$?\n"
                                + "fi\n"
                                + "if [ \"$RC\" -ne 0 ]; then\n"
                                + "  if [ -d /data/adb/ap ] && command -v apd >/dev/null 2>&1; then\n"
                                + "    run_try \"apd module install\" \"apd module install \\\"$ZIP\\\"\"; RC=$?\n"
                                + "  elif [ -x /data/adb/ap/bin/apd ]; then\n"
                                + "    run_try \"/data/adb/ap/bin/apd module install\" \"/data/adb/ap/bin/apd module install \\\"$ZIP\\\"\"; RC=$?\n"
                                + "  fi\n"
                                + "fi\n"
                                + "if [ \"$RC\" -ne 0 ]; then\n"
                                + "  if command -v magisk >/dev/null 2>&1; then\n"
                                + "    run_try \"magisk --install-module\" \"magisk --install-module \\\"$ZIP\\\"\"; RC=$?\n"
                                + "  elif [ -x /data/adb/magisk/magisk ]; then\n"
                                + "    run_try \"/data/adb/magisk/magisk --install-module\" \"/data/adb/magisk/magisk --install-module \\\"$ZIP\\\"\"; RC=$?\n"
                                + "  elif [ -x /data/adb/magisk/magisk64 ]; then\n"
                                + "    run_try \"/data/adb/magisk/magisk64 --install-module\" \"/data/adb/magisk/magisk64 --install-module \\\"$ZIP\\\"\"; RC=$?\n"
                                + "  fi\n"
                                + "fi\n"
                                + "if [ \"$RC\" -ne 0 ]; then\n"
                                + "  cp -f \"$ZIP\" /sdcard/Download/poco-x6-hyperos3-smooth-ota.zip 2>/dev/null || true\n"
                                + "  echo \"Автопрошивка не удалась (код $RC). Архив сохранён в Загрузки: /sdcard/Download/poco-x6-hyperos3-smooth-ota.zip\"\n"
                                + "  echo \"__OTA_SAVED=/sdcard/Download/poco-x6-hyperos3-smooth-ota.zip\"\n"
                                + "  RC=2\n"
                                + "else\n"
                                + "  echo \"__OTA_INSTALLED=1\"\n"
                                + "fi\n"
                                + "rm -f \"$ZIP\" /data/adb/poco_x6_smooth_state/skip_live_apk_install\n"
                                + "exit $RC\n";

                        process = new ProcessBuilder("su", "-c", "sh").redirectErrorStream(true).start();
                        OutputStreamWriter stdin = new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8);
                        stdin.write(cmd);
                        stdin.flush();
                        stdin.close();

                        StringBuilder stdout = new StringBuilder();
                        BufferedReader outReader = new BufferedReader(
                                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
                        String line;
                        while ((line = outReader.readLine()) != null) {
                            stdout.append(line).append('\n');
                        }
                        int exitCode = process.waitFor();
                        installRes.put("ok", exitCode == 0);
                        installRes.put("code", exitCode);
                        installRes.put("out", stdout.toString().trim());
                        installRes.put("err", "");
                    } catch (Exception e) {
                        try {
                            installRes.put("ok", false);
                            installRes.put("code", -1);
                            installRes.put("out", "");
                            installRes.put("err", e.getMessage() != null ? e.getMessage() : "OTA install error");
                        } catch (Exception ignored) {}
                    } finally {
                        if (process != null) process.destroy();
                        if (otaFile.exists()) otaFile.delete();
                    }
                    deliverResult(callbackId, installRes);
                });
            });
        }

        @JavascriptInterface
        @SuppressWarnings("deprecation")
        public void getAppLabels(final String callbackId) {
            netExecutor.submit(() -> {
                JSONObject result = new JSONObject();
                JSONObject labels = new JSONObject();
                JSONArray games = new JSONArray();
                try {
                    PackageManager pm = getPackageManager();
                    List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.MATCH_UNINSTALLED_PACKAGES);
                    for (ApplicationInfo ai : apps) {
                        if (ai == null || ai.packageName == null) continue;
                        CharSequence lbl = pm.getApplicationLabel(ai);
                        if (lbl != null) {
                            String name = lbl.toString().trim();
                            if (!name.isEmpty()) {
                                labels.put(ai.packageName, name);
                            }
                        }
                        boolean isGame = (ai.flags & ApplicationInfo.FLAG_IS_GAME) != 0;
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && ai.category == ApplicationInfo.CATEGORY_GAME) {
                            isGame = true;
                        }
                        if (isGame) {
                            games.put(ai.packageName);
                        }
                    }
                    result.put("ok", true);
                    result.put("labels", labels);
                    result.put("games", games);
                } catch (Throwable e) {
                    try {
                        result.put("ok", false);
                        result.put("labels", labels);
                        result.put("games", games);
                    } catch (Exception ignored) {}
                }
                deliverResult(callbackId, result);
            });
        }

        @JavascriptInterface
        @SuppressWarnings("deprecation")
        public String getXposedPrefs() {
            JSONObject obj = new JSONObject();
            boolean xposedActive = false;
            SharedPreferences sp;
            try {
                sp = getSharedPreferences("xposed_prefs", Context.MODE_WORLD_READABLE);
                xposedActive = true;
            } catch (Throwable ignored) {
                sp = getSharedPreferences("xposed_prefs", Context.MODE_PRIVATE);
            }
            try {
                if (!sp.contains("folme_speed")) {
                    sp.edit()
                            .putBoolean("folme_zero_delay", true)
                            .putString("folme_speed", "2.0")
                            .putString("folder_speed", "same")
                            .putBoolean("recents_fast_swipe", true)
                            .putInt("recents_hold_ms", 40)
                            .commit();
                }
                obj.put("xposedActive", xposedActive);
                obj.put("folme_zero_delay", sp.getBoolean("folme_zero_delay", true));
                obj.put("folme_speed", sp.getString("folme_speed", "2.0"));
                obj.put("folder_speed", sp.getString("folder_speed", "same"));
                obj.put("recents_fast_swipe", sp.getBoolean("recents_fast_swipe", true));
                obj.put("recents_hold_ms", sp.getInt("recents_hold_ms", 40));
            } catch (Exception ignored) {}
            return obj.toString();
        }

        @JavascriptInterface
        @SuppressWarnings("deprecation")
        public boolean setXposedPrefs(final String jsonStr) {
            try {
                JSONObject obj = new JSONObject(jsonStr);
                SharedPreferences sp;
                try {
                    sp = getSharedPreferences("xposed_prefs", Context.MODE_WORLD_READABLE);
                } catch (Throwable ignored) {
                    sp = getSharedPreferences("xposed_prefs", Context.MODE_PRIVATE);
                }
                SharedPreferences.Editor ed = sp.edit();
                if (obj.has("folme_zero_delay")) {
                    ed.putBoolean("folme_zero_delay", obj.optBoolean("folme_zero_delay", true));
                }
                if (obj.has("folme_speed")) {
                    ed.putString("folme_speed", obj.optString("folme_speed", "2.0"));
                }
                if (obj.has("folder_speed")) {
                    ed.putString("folder_speed", obj.optString("folder_speed", "same"));
                }
                if (obj.has("recents_fast_swipe")) {
                    ed.putBoolean("recents_fast_swipe", obj.optBoolean("recents_fast_swipe", true));
                }
                if (obj.has("recents_hold_ms")) {
                    ed.putInt("recents_hold_ms", obj.optInt("recents_hold_ms", 40));
                }
                return ed.commit();
            } catch (Throwable ignored) {
                return false;
            }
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

                deliverResult(callbackId, result);
            });
        }
    }
}
