package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONObject;

import java.io.IOException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Manages OTA in-app update checks, changelog display, and seamless APK downloading
 * for Glass TV Home directly on Android TV.
 */
public final class AppUpdateManager {
    private static final String TAG = "AppUpdateManager";
    private static final String VERSION_URL = "https://raw.githubusercontent.com/muhaafidz/glass-tv-home/main/release/version.json";
    private static final String PREFS_NAME = "update_prefs";
    private static final String KEY_LAST_CHECK = "last_check_timestamp";
    public static final String KEY_AUTO_UPDATE = "pref_auto_update";
    public static final String KEY_AUTO_UPDATE_TIME = "pref_auto_update_time";
    public static final String DEFAULT_AUTO_UPDATE_TIME = "03:30 AM";

    public static final String KEY_UPDATE_AVAILABLE = "update_available";
    public static final String KEY_NEW_VERSION_NAME = "new_version_name";
    public static final String KEY_NEW_VERSION_CODE = "new_version_code";
    public static final String KEY_NEW_CHANGELOG = "new_changelog";
    public static final String KEY_NEW_APK_URL = "new_apk_url";
    public static final String KEY_SKIPPED_VERSION_CODE = "skipped_version_code";

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    private AppUpdateManager() {
    }

    public static boolean isUpdateAvailable(Context context) {
        if (context == null) return false;
        SharedPreferences sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return sp.getBoolean(KEY_UPDATE_AVAILABLE, false);
    }

    public static String getNewVersionName(Context context) {
        if (context == null) return "";
        SharedPreferences sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return sp.getString(KEY_NEW_VERSION_NAME, "");
    }

    public static String getNewChangelog(Context context) {
        if (context == null) return "";
        SharedPreferences sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return sp.getString(KEY_NEW_CHANGELOG, "");
    }

    public static String getNewApkUrl(Context context) {
        if (context == null) return "";
        SharedPreferences sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return sp.getString(KEY_NEW_APK_URL, "");
    }

    public static void skipUpdate(Context context, int versionCode) {
        if (context == null) return;
        SharedPreferences sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        sp.edit().putInt(KEY_SKIPPED_VERSION_CODE, versionCode).apply();
    }

    public static void clearUpdateBadge(Context context) {
        if (context == null) return;
        SharedPreferences sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        sp.edit()
                .putBoolean(KEY_UPDATE_AVAILABLE, false)
                .remove(KEY_NEW_VERSION_NAME)
                .remove(KEY_NEW_VERSION_CODE)
                .remove(KEY_NEW_CHANGELOG)
                .remove(KEY_NEW_APK_URL)
                .apply();
    }

    public static boolean isAutoUpdateEnabled(Context context) {
        if (context == null) return true;
        SharedPreferences sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return sp.getBoolean(KEY_AUTO_UPDATE, true); // default ON
    }

    public static void setAutoUpdateEnabled(Context context, boolean enabled) {
        if (context == null) return;
        SharedPreferences sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        sp.edit().putBoolean(KEY_AUTO_UPDATE, enabled).apply();
    }

    public static String getAutoUpdateTime(Context context) {
        if (context == null) return DEFAULT_AUTO_UPDATE_TIME;
        SharedPreferences sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return sp.getString(KEY_AUTO_UPDATE_TIME, DEFAULT_AUTO_UPDATE_TIME);
    }

    public static void setAutoUpdateTime(Context context, String time) {
        if (context == null) return;
        SharedPreferences sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_AUTO_UPDATE_TIME, time != null ? time : DEFAULT_AUTO_UPDATE_TIME).apply();
    }

    public static void checkAutoUpdateIfDue(Activity activity) {
        if (activity == null || !isAutoUpdateEnabled(activity)) return;
        SharedPreferences sp = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        long lastCheck = sp.getLong(KEY_LAST_CHECK, 0);
        if (UpdatePolicy.due(System.currentTimeMillis(), lastCheck, sp.getLong("attempt", 0))) {
            checkForUpdates(activity, false);
        }
    }

    public interface CheckCallback {
        void onResult(boolean hasUpdate, String newVersionName, String changelog, String apkUrl);
    }

    /**
     * Checks for updates. If manualCheck is true, shows feedback toasts even when up-to-date.
     */
    private static final java.util.concurrent.atomic.AtomicBoolean checking =
            new java.util.concurrent.atomic.AtomicBoolean();

    public static void checkForUpdates(Activity activity, boolean manualCheck) {
        if (activity == null || activity.isFinishing()) return;

        if (!checking.compareAndSet(false, true)) return;
        activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putLong("attempt", System.currentTimeMillis()).apply();
        if (manualCheck) {
            Toast.makeText(activity, "🔄 Menyemak kemas kini terkini...", Toast.LENGTH_SHORT).show();
        }

        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                conn = open(VERSION_URL);
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                try (InputStream in = conn.getInputStream()) {
                    byte[] buffer = new byte[4096];
                    int n;
                    while ((n = in.read(buffer)) != -1) {
                        if (data.size() + n > 65536) throw new IOException("Metadata too large");
                        data.write(buffer, 0, n);
                    }
                }
                JSONObject json = new JSONObject(data.toString("UTF-8"));
                int remoteVersionCode = json.optInt("versionCode", 0);
                String remoteVersionName = json.optString("versionName", "");
                String apkUrl = json.optString("apkUrl", "");
                if (remoteVersionCode <= 0 || !UpdatePolicy.allowedUrl(apkUrl)) throw new IOException("Invalid release");
                String changelog = json.optString("changelog", "Penambahbaikan prestasi dan kestabilan.");

                PackageManager pm = activity.getPackageManager();
                PackageInfo pInfo = pm.getPackageInfo(activity.getPackageName(), 0);
                int currentVersionCode = pInfo.versionCode;
                String currentVersionName = pInfo.versionName;

                // Save timestamp
                SharedPreferences sp = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                sp.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply();

                mainHandler.post(() -> {
                    if (activity.isFinishing() || activity.isDestroyed()) return;

                    if (remoteVersionCode > currentVersionCode) {
                        sp.edit()
                                .putBoolean(KEY_UPDATE_AVAILABLE, true)
                                .putString(KEY_NEW_VERSION_NAME, remoteVersionName)
                                .putInt(KEY_NEW_VERSION_CODE, remoteVersionCode)
                                .putString(KEY_NEW_CHANGELOG, changelog)
                                .putString(KEY_NEW_APK_URL, apkUrl)
                                .apply();

                        if (activity instanceof MainActivity) {
                            ((MainActivity) activity).updateSettingsBadge();
                        }

                        int skippedCode = sp.getInt(KEY_SKIPPED_VERSION_CODE, 0);
                        if (manualCheck || (activity.hasWindowFocus() && skippedCode < remoteVersionCode)) {
                            showUpdateDialog(activity, remoteVersionName, currentVersionName, changelog, apkUrl, remoteVersionCode);
                        }
                    } else {
                        clearUpdateBadge(activity);
                        if (activity instanceof MainActivity) {
                            ((MainActivity) activity).updateSettingsBadge();
                        }
                        if (manualCheck) {
                            Toast.makeText(activity, "✅ Glass TV Home sudah di versi terkini (v" + currentVersionName + ")!", Toast.LENGTH_LONG).show();
                        }
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Error checking updates: " + e.getMessage());
                if (manualCheck) {
                    mainHandler.post(() -> Toast.makeText(activity, "❌ Ralat menyemak kemas kini. Sila pastikan Wi-Fi bersambung.", Toast.LENGTH_SHORT).show());
                }
            } finally {
                if (conn != null) conn.disconnect();
                checking.set(false);
            }
        });
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(15000);
        connection.setUseCaches(false);
        try {
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) throw new IOException("Unexpected status");
            return connection;
        } catch (IOException e) {
            connection.disconnect();
            throw e;
        }
    }

    private static void showUpdateDialog(Activity activity, String newVersionName, String currentVersionName, String changelog, String apkUrl, int remoteVersionCode) {
        if (activity == null || activity.isFinishing()) return;
        SoundEffects.playSelect();

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, R.style.Theme_TvHome_GlassDialog);
        builder.setTitle("🚀 Kemas Kini Baharu Ditemui (v" + newVersionName + ")");

        String message = "Versi Semasa: v" + currentVersionName + "\n"
                + "Versi Terkini: v" + newVersionName + "\n\n"
                + "📋 Nota Pembaharuan:\n" + changelog + "\n\n"
                + "Adakah anda ingin mengemas kini sekarang?";
        builder.setMessage(message);

        builder.setPositiveButton("⚡ Kemas Kini Sekarang", (dialog, which) -> {
            SoundEffects.playSelect();
            dialog.dismiss();
            downloadAndInstallApk(activity, remoteVersionCode, newVersionName);
        });

        builder.setNegativeButton("⏭️ Langkau / Nanti Sahaja", (dialog, which) -> {
            SoundEffects.playSelect();
            skipUpdate(activity, remoteVersionCode);
            dialog.dismiss();
            Toast.makeText(activity, "Kemas kini ditangguhkan. Ikon titik merah 🔴 kekal di butang Tetapan.", Toast.LENGTH_SHORT).show();
        });

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    @SuppressWarnings("deprecation")
    private static void downloadAndInstallApk(Activity activity, int expectedVersion, String versionName) {
        // Check install permission on Android 8.0+ (Oreo, API 26+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!activity.getPackageManager().canRequestPackageInstalls()) {
                AlertDialog.Builder permDialog = new AlertDialog.Builder(activity, R.style.Theme_TvHome_GlassDialog);
                permDialog.setTitle("⚠️ Kebenaran Pemasangan Diperlukan");
                permDialog.setMessage("Sila aktifkan 'Allow from this source' untuk membenarkan Glass TV Home memasang kemas kini automatik.");
                permDialog.setPositiveButton("Buka Tetapan", (d, w) -> {
                    try {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + activity.getPackageName()));
                        activity.startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(activity, "Buka Tetapan > Keselamatan > Install Unknown Apps", Toast.LENGTH_LONG).show();
                    }
                });
                permDialog.setNegativeButton("Batal", (d, w) -> d.dismiss());
                permDialog.show();
                return;
            }
        }

        ProgressDialog progressDialog = new ProgressDialog(activity, R.style.Theme_TvHome_GlassDialog);
        progressDialog.setTitle("📥 Memuat Turun Kemas Kini (v" + versionName + ")");
        progressDialog.setMessage("Sedang memuat turun fail pemasangan...");
        progressDialog.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        progressDialog.setIndeterminate(false);
        progressDialog.setMax(100);
        progressDialog.setProgress(0);
        progressDialog.setCancelable(false);
        progressDialog.show();

        executor.execute(() -> {
            HttpURLConnection conn = null;
            File pending = null;
            try {
                File dir = new File(activity.getCacheDir(), "updates");
                if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Storage unavailable");
                pending = File.createTempFile("launcher-", ".part", dir);
                conn = open(UpdatePolicy.APK);
                long length = conn.getContentLengthLong();
                if (length > UpdatePolicy.MAX_BYTES) throw new IOException("APK too large");
                int total = 0;
                try (InputStream in = conn.getInputStream(); FileOutputStream out = new FileOutputStream(pending)) {
                    byte[] buffer = new byte[32768];
                    int n, last = -1;
                    while ((n = in.read(buffer)) != -1) {
                        total += n;
                        if (total > UpdatePolicy.MAX_BYTES) throw new IOException("APK too large");
                        out.write(buffer, 0, n);
                        int percent = length > 0 ? (int) (total * 100L / length) : 0;
                        if (percent > last) {
                            last = percent;
                            mainHandler.post(() -> progressDialog.setProgress(percent));
                        }
                    }
                }
                if (total == 0 || (length >= 0 && total != length)) throw new IOException("Incomplete APK");
                verify(activity, pending, expectedVersion);
                File apkFile = new File(dir, "launcher.apk");
                if (!pending.renameTo(apkFile)) throw new IOException("Storage unavailable");
                mainHandler.post(() -> {
                    if (activity.isDestroyed() || activity.isFinishing()) return;
                    progressDialog.dismiss();
                    installApk(activity, apkFile);
                });
            } catch (Exception e) {
                Log.e(TAG, "Update rejected", e);
                mainHandler.post(() -> {
                    if (activity.isDestroyed() || activity.isFinishing()) return;
                    progressDialog.dismiss();
                    Toast.makeText(activity, "Muat turun atau pengesahan APK gagal.", Toast.LENGTH_LONG).show();
                });
            } finally {
                if (pending != null) pending.delete();
                if (conn != null) conn.disconnect();
            }
        });
    }

    @SuppressWarnings("deprecation")
    private static void verify(Activity activity, File file, int expected) throws Exception {
        PackageManager pm = activity.getPackageManager();
        boolean modern = Build.VERSION.SDK_INT >= 28;
        int flags = modern ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        PackageInfo app = pm.getPackageInfo(activity.getPackageName(), flags);
        PackageInfo apk = pm.getPackageArchiveInfo(file.getAbsolutePath(), flags);
        if (apk == null || !UpdatePolicy.accepts(app.packageName, apk.packageName,
                modern ? app.getLongVersionCode() : app.versionCode,
                modern ? apk.getLongVersionCode() : apk.versionCode, expected,
                modern ? app.signingInfo.getApkContentsSigners() : app.signatures,
                modern ? apk.signingInfo.getApkContentsSigners() : apk.signatures)) {
            throw new SecurityException("Invalid launcher update");
        }
    }

    private static void installApk(Activity activity, File apkFile) {
        if (!apkFile.exists()) {
            Toast.makeText(activity, "Fail APK kemas kini tidak dijumpai.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Uri apkUri = FileProvider.getUriForFile(activity, activity.getPackageName() + ".fileprovider", apkFile);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            activity.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Install error: " + e.getMessage());
            Toast.makeText(activity, "❌ Gagal memulakan pemasangan: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
