package com.smartexpense.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import androidx.core.content.FileProvider;
import androidx.appcompat.app.AlertDialog;
import com.smartexpense.BuildConfig;
import com.smartexpense.R;
import com.smartexpense.utils.NotificationUtils;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.Executors;

/** Checks the latest public GitHub release and verifies its APK before opening Android's installer. */
public final class UpdateManager {
    private static final String RELEASE_API = "https://api.github.com/repos/nilesh9552/SmartExpense/releases/latest";
    private static final String PREFS = "smart_expense_updates";
    private static final String LAST_CHECK = "last_check";
    private static final String INSTALLER_OPEN = "installer_open";
    private static final String NOTIFIED_VERSION_CODE = "notified_version_code";
    public static final String EXTRA_FORCE_CHECK = "com.smartexpense.EXTRA_FORCE_UPDATE_CHECK";
    private static final long CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000;

    private UpdateManager() { }

    public static void checkInBackground(Context context) {
        checkInBackground(context, false);
    }

    public static void checkInBackground(Context context, boolean force) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return;
        Context app = context.getApplicationContext();
        long last = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(LAST_CHECK, 0);
        if (!force && System.currentTimeMillis() - last < CHECK_INTERVAL_MS) return;
        Executors.newSingleThreadExecutor().execute(() -> {
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(LAST_CHECK, System.currentTimeMillis()).apply();
            try {
                JSONObject release = fetchJson(RELEASE_API);
                JSONObject metadata = null;
                for (int i = 0; i < release.getJSONArray("assets").length(); i++) {
                    JSONObject asset = release.getJSONArray("assets").getJSONObject(i);
                    if ("update.json".equals(asset.getString("name"))) metadata = fetchJson(asset.getString("browser_download_url"));
                }
                if (metadata == null || !app.getPackageName().equals(metadata.optString("packageName"))) return;
                long remoteCode = metadata.optLong("versionCode", 0);
                long localCode = Build.VERSION.SDK_INT >= 28 ? app.getPackageManager().getPackageInfo(app.getPackageName(), 0).getLongVersionCode()
                        : app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionCode;
                if (remoteCode <= localCode) return;
                JSONObject finalMetadata = metadata;
                if (context instanceof Activity) ((Activity) context).runOnUiThread(() -> downloadAndInstall((Activity) context, finalMetadata));
            } catch (Exception ignored) { }
        });
    }

    public static void checkForUpdateNotification(Context context) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return;
        try {
            JSONObject release = fetchJson(RELEASE_API);
            JSONObject metadata = null;
            for (int i = 0; i < release.getJSONArray("assets").length(); i++) {
                JSONObject asset = release.getJSONArray("assets").getJSONObject(i);
                if ("update.json".equals(asset.getString("name"))) metadata = fetchJson(asset.getString("browser_download_url"));
            }
            if (metadata == null || !context.getPackageName().equals(metadata.optString("packageName"))) return;
            long remoteCode = metadata.optLong("versionCode", 0);
            long localCode = Build.VERSION.SDK_INT >= 28
                    ? context.getPackageManager().getPackageInfo(context.getPackageName(), 0).getLongVersionCode()
                    : context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionCode;
            android.content.SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (remoteCode > localCode && remoteCode > prefs.getLong(NOTIFIED_VERSION_CODE, 0)
                    && NotificationUtils.notifyUpdateAvailable(context, metadata.optString("versionName", "new version"))) {
                prefs.edit().putLong(NOTIFIED_VERSION_CODE, remoteCode).apply();
            }
        } catch (Exception ignored) { }
    }

    public static void resumePendingInstall(Activity activity) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return;
        File apk = new File(activity.getCacheDir(), "SmartExpense-update.apk");
        android.content.SharedPreferences prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (prefs.getBoolean(INSTALLER_OPEN, false)) {
            prefs.edit().putBoolean(INSTALLER_OPEN, false).apply();
            apk.delete();
            return;
        }
        if (apk.isFile() && canRequestPackageInstalls(activity)) {
            openInstaller(activity, apk);
        }
    }

    private static boolean canRequestPackageInstalls(Context context) {
        if (Build.VERSION.SDK_INT < 26) return true;
        try {
            return context.getPackageManager().canRequestPackageInstalls();
        } catch (SecurityException e) {
            return false;
        }
    }

    private static JSONObject fetchJson(String address) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        try (InputStream in = connection.getInputStream(); java.util.Scanner scanner = new java.util.Scanner(in, "UTF-8").useDelimiter("\\A")) {
            return new JSONObject(scanner.hasNext() ? scanner.next() : "{}");
        } finally { connection.disconnect(); }
    }

    private static void downloadAndInstall(Activity activity, JSONObject metadata) {
        Executors.newSingleThreadExecutor().execute(() -> {
            File apk = new File(activity.getCacheDir(), "SmartExpense-update.apk");
            try {
                String assetUrl = null;
                JSONObject release = fetchJson(RELEASE_API);
                for (int i = 0; i < release.getJSONArray("assets").length(); i++) {
                    JSONObject asset = release.getJSONArray("assets").getJSONObject(i);
                    if (metadata.optString("apkAsset", "SmartExpense.apk").equals(asset.getString("name"))) assetUrl = asset.getString("browser_download_url");
                }
                if (assetUrl == null) throw new IllegalStateException("APK release asset missing");
                HttpURLConnection connection = (HttpURLConnection) new URL(assetUrl).openConnection();
                connection.setConnectTimeout(15000); connection.setReadTimeout(30000);
                try (InputStream in = connection.getInputStream(); FileOutputStream out = new FileOutputStream(apk)) {
                    byte[] buffer = new byte[8192]; int count;
                    while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                } finally { connection.disconnect(); }
                if (!sha256(apk).equalsIgnoreCase(metadata.getString("sha256"))) throw new SecurityException("APK checksum mismatch");
                activity.runOnUiThread(() -> openInstaller(activity, apk));
            } catch (Exception e) {
                apk.delete();
                activity.runOnUiThread(() -> {
                    if (!activity.isFinishing() && !activity.isDestroyed()) {
                        new AlertDialog.Builder(activity).setMessage(R.string.update_failed).setPositiveButton(R.string.dialog_close, null).show();
                    }
                });
            }
        });
    }

    private static String sha256(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new java.io.FileInputStream(file)) {
            byte[] buffer = new byte[8192]; int count;
            while ((count = in.read(buffer)) != -1) digest.update(buffer, 0, count);
        }
        StringBuilder result = new StringBuilder();
        for (byte b : digest.digest()) result.append(String.format(Locale.ROOT, "%02x", b));
        return result.toString();
    }

    private static void openInstaller(Activity activity, File apk) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        if (!canRequestPackageInstalls(activity)) {
            new AlertDialog.Builder(activity).setMessage(R.string.update_allow_install)
                    .setPositiveButton(R.string.update_open_settings, (dialog, which) -> activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:" + activity.getPackageName())))).setNegativeButton(R.string.update_later, null).show();
            return;
        }
        Uri uri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".fileprovider", apk);
        Intent intent = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(INSTALLER_OPEN, true).apply();
        activity.startActivity(intent);
    }
}
