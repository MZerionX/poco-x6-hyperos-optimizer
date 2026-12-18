package com.pocox6.hyperos.optimizer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OtaCheckJobService extends JobService {

    public static final int JOB_ID = 3001;
    public static final int NOTIF_ID = 3002;
    public static final String CHANNEL_ID = "ota_updates";
    public static final String PREFS_OTA = "ota_prefs";
    public static final String OTA_JSON_URL =
            "https://raw.githubusercontent.com/MZerionX/poco-x6-hyperos-optimizer/main/update.json";

    private static final long CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L; // 6 hours
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public static boolean isEnabled(Context ctx) {
        return ctx.getSharedPreferences(PREFS_OTA, MODE_PRIVATE)
                .getBoolean("ota_notify_enabled", true);
    }

    public static void setEnabled(Context ctx, boolean enabled) {
        ctx.getSharedPreferences(PREFS_OTA, MODE_PRIVATE)
                .edit()
                .putBoolean("ota_notify_enabled", enabled)
                .apply();
        if (enabled) {
            schedule(ctx);
        } else {
            cancel(ctx);
        }
    }

    public static void syncInstalledModuleCode(Context ctx, int modCode) {
        if (modCode > 0) {
            ctx.getSharedPreferences(PREFS_OTA, MODE_PRIVATE)
                    .edit()
                    .putInt("installed_mod_code", modCode)
                    .apply();
        }
    }

    public static boolean hasNotificationPermission(Context ctx) {
        if (Build.VERSION.SDK_INT >= 33) {
            return ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    public static String lastScheduleError = "";

    public static boolean isJobScheduled(Context ctx) {
        try {
            JobScheduler js = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            return js != null && js.getPendingJob(JOB_ID) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void schedule(Context ctx) {
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREFS_OTA, MODE_PRIVATE);
            if (!sp.contains("ota_notify_enabled")) {
                sp.edit().putBoolean("ota_notify_enabled", true).apply();
            }
            if (!isEnabled(ctx)) return;
            JobScheduler js = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js == null) {
                lastScheduleError = "JobScheduler=null";
                return;
            }
            if (js.getPendingJob(JOB_ID) != null) {
                lastScheduleError = "";
                return;
            }

            int res = JobScheduler.RESULT_FAILURE;
            try {
                JobInfo.Builder b = new JobInfo.Builder(
                        JOB_ID,
                        new ComponentName(ctx, OtaCheckJobService.class)
                )
                        .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                        .setPersisted(true);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    b.setPeriodic(CHECK_INTERVAL_MS, 60L * 60L * 1000L);
                } else {
                    b.setPeriodic(CHECK_INTERVAL_MS);
                }
                res = js.schedule(b.build());
            } catch (Throwable t1) {
                lastScheduleError = "persisted: " + t1.getClass().getSimpleName() + ": " + t1.getMessage();
            }

            if (res != JobScheduler.RESULT_SUCCESS) {
                JobInfo.Builder b2 = new JobInfo.Builder(
                        JOB_ID,
                        new ComponentName(ctx, OtaCheckJobService.class)
                ).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    b2.setPeriodic(CHECK_INTERVAL_MS, 60L * 60L * 1000L);
                } else {
                    b2.setPeriodic(CHECK_INTERVAL_MS);
                }
                res = js.schedule(b2.build());
                if (res == JobScheduler.RESULT_SUCCESS) {
                    lastScheduleError = "";
                } else if (lastScheduleError.isEmpty()) {
                    lastScheduleError = "RESULT_FAILURE";
                }
            } else {
                lastScheduleError = "";
            }
        } catch (Throwable t) {
            lastScheduleError = t.getClass().getSimpleName() + ": " + t.getMessage();
        }
    }

    public static void cancel(Context ctx) {
        try {
            JobScheduler js = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js != null) js.cancel(JOB_ID);
        } catch (Throwable ignored) {}
    }

    @Override
    public boolean onStartJob(final JobParameters params) {
        if (!isEnabled(this) || !hasNotificationPermission(this)) {
            jobFinished(params, false);
            return false;
        }
        executor.submit(() -> {
            boolean needsReschedule = false;
            try {
                checkAndNotify(this);
            } catch (Throwable ignored) {
                needsReschedule = true;
            } finally {
                jobFinished(params, needsReschedule);
            }
        });
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private static void checkAndNotify(Context ctx) throws Exception {
        String jsonStr = fetchText(OTA_JSON_URL + "?t=" + System.currentTimeMillis());
        if (jsonStr == null || jsonStr.isEmpty()) return;

        JSONObject data = new JSONObject(jsonStr);
        int remoteCode = data.optInt("versionCode", 0);
        String remoteVer = data.optString("version", "v" + remoteCode);
        String zipUrl = data.optString("zipUrl", "");
        if (remoteCode <= 0 || zipUrl.isEmpty()) return;

        long appCode = 0;
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            appCode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                    ? pi.getLongVersionCode()
                    : pi.versionCode;
        } catch (Throwable ignored) {}

        SharedPreferences sp = ctx.getSharedPreferences(PREFS_OTA, MODE_PRIVATE);
        int modCode = sp.getInt("installed_mod_code", 0);
        long localCode = (modCode > 0 && modCode < appCode) ? modCode : (appCode > 0 ? appCode : modCode);
        if (localCode <= 0) localCode = 300;

        int lastNotified = sp.getInt("last_notified_code", 0);
        if (remoteCode > localCode && remoteCode > lastNotified) {
            showUpdateNotification(ctx, remoteVer, remoteCode);
            sp.edit().putInt("last_notified_code", remoteCode).apply();
        }
    }

    private static String fetchText(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "PocoX6Optimizer/3.0");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;
            BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return sb.toString().trim();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static void showUpdateNotification(Context ctx, String remoteVer, int remoteCode) {
        if (!hasNotificationPermission(ctx)) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID,
                    "Обновления модуля и приложения",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            ch.setDescription("Уведомления о выходе новых версий Poco X6 Optimizer");
            nm.createNotificationChannel(ch);
        }

        Intent intent = new Intent(ctx, MainActivity.class);
        intent.putExtra("open_tab", "about");
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getActivity(ctx, NOTIF_ID, intent, flags);

        Notification.Builder nb = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(ctx, CHANNEL_ID)
                : new Notification.Builder(ctx);

        nb.setSmallIcon(R.drawable.ic_ota_bolt)
                .setContentTitle("Доступно обновление Poco X6 Optimizer " + remoteVer)
                .setContentText("Нажмите, чтобы посмотреть изменения и установить по OTA (build " + remoteCode + ")")
                .setAutoCancel(true)
                .setContentIntent(pi);

        nm.notify(NOTIF_ID, nb.build());
    }
}
