package com.alvyron.tools;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Unduh hasil build, lalu tawarkan Instal / Simpan / Batal. */
public class BuildBridge {
    static final int SAVE_REQUEST = 7302;
    private static final String ACTION = "com.alvyron.tools.INSTALL_STATUS";
    private final Activity a;
    private final WebView web;
    private final File apk;

    BuildBridge(Activity activity, WebView webView) {
        a = activity;
        web = webView;
        apk = new File(a.getCacheDir(), "hasil-build.apk");
        BroadcastReceiver r = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -1);
                if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                    Intent confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
                    if (confirm != null) a.startActivity(confirm);
                } else if (status != PackageInstaller.STATUS_SUCCESS && status != PackageInstaller.STATUS_FAILURE_ABORTED) {
                    toast("Gagal instal: " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
                } else if (status == PackageInstaller.STATUS_SUCCESS) {
                    toast("Aplikasi terpasang.");
                }
            }
        };
        IntentFilter f = new IntentFilter(ACTION);
        if (Build.VERSION.SDK_INT >= 33) a.getApplicationContext().registerReceiver(r, f, Context.RECEIVER_NOT_EXPORTED);
        else a.getApplicationContext().registerReceiver(r, f);
    }

    @JavascriptInterface public void download(String token, String url) {
        if (!url.startsWith("https://api.github.com/")) return;
        new Thread(() -> {
            File zip = new File(a.getCacheDir(), "hasil-build.zip");
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setInstanceFollowRedirects(false);
                c.setRequestProperty("Authorization", "Bearer " + token);
                String next = c.getHeaderField("Location");
                if (next == null) throw new IOException("Server menolak unduhan (" + c.getResponseCode() + ")");
                // Alamat penyimpanan tidak boleh menerima token
                HttpURLConnection d = (HttpURLConnection) new URL(next).openConnection();
                long total = d.getContentLength();
                try (InputStream in = d.getInputStream(); OutputStream out = new FileOutputStream(zip)) {
                    byte[] buf = new byte[65536];
                    long done = 0;
                    int n, last = -1;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        int pct = total > 0 ? (int) (done * 100 / total) : 0;
                        if (pct != last) { last = pct; js("bldDownload(" + pct + ")"); }
                    }
                }
                boolean found = false;
                try (ZipInputStream z = new ZipInputStream(new FileInputStream(zip))) {
                    ZipEntry e;
                    while (!found && (e = z.getNextEntry()) != null) {
                        if (!e.getName().endsWith(".apk")) continue;
                        try (OutputStream out = new FileOutputStream(apk)) { copy(z, out); }
                        found = true;
                    }
                }
                if (!found) throw new IOException("APK tidak ada di hasil build");
                js("bldReady()");
                popup();
            } catch (Exception e) {
                js("bldError(" + JSONObject.quote("Gagal mengunduh APK: " + e.getMessage()) + ")");
            } finally {
                zip.delete();
            }
        }).start();
    }

    @JavascriptInterface public void popup() {
        a.runOnUiThread(() -> {
            if (a.isFinishing() || !apk.exists()) return;
            new AlertDialog.Builder(a, R.style.AlertDialogTheme)
                    .setTitle("Build selesai")
                    .setMessage("APK sudah siap.")
                    .setPositiveButton("Instal", (d, w) -> install())
                    .setNeutralButton("Simpan", (d, w) -> save())
                    .setNegativeButton("Batal", null)
                    .show();
        });
    }

    private void install() {
        if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
            toast("Izinkan pemasangan, lalu kembali dan tekan Instal lagi.");
            a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + a.getPackageName())));
            return;
        }
        new Thread(() -> {
            try {
                PackageInstaller pi = a.getPackageManager().getPackageInstaller();
                int id = pi.createSession(new PackageInstaller.SessionParams(
                        PackageInstaller.SessionParams.MODE_FULL_INSTALL));
                try (PackageInstaller.Session s = pi.openSession(id)) {
                    try (InputStream in = new FileInputStream(apk);
                         OutputStream out = s.openWrite("base.apk", 0, apk.length())) {
                        copy(in, out);
                        s.fsync(out);
                    }
                    int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                    if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
                    PendingIntent p = PendingIntent.getBroadcast(a, id,
                            new Intent(ACTION).setPackage(a.getPackageName()), flags);
                    s.commit(p.getIntentSender());
                }
            } catch (Exception e) {
                toast("Gagal instal: " + e.getMessage());
            }
        }).start();
    }

    /** Buka aplikasi File supaya pengguna memilih tempat simpan. */
    private void save() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/vnd.android.package-archive")
                .putExtra(Intent.EXTRA_TITLE, "build-" + System.currentTimeMillis() + ".apk");
        try {
            a.startActivityForResult(i, SAVE_REQUEST);
        } catch (ActivityNotFoundException e) {
            toast("Aplikasi File tidak ditemukan.");
        }
    }

    void onSaveResult(int resultCode, Intent data) {
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            popup(); // batal memilih tempat: tampilkan pilihan lagi
            return;
        }
        Uri dst = data.getData();
        new Thread(() -> {
            try (InputStream in = new FileInputStream(apk);
                 OutputStream out = a.getContentResolver().openOutputStream(dst)) {
                copy(in, out);
                toast("APK tersimpan.");
            } catch (Exception e) {
                toast("Gagal menyimpan: " + e.getMessage());
            }
        }).start();
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
    }

    private void js(String code) {
        a.runOnUiThread(() -> web.evaluateJavascript(code, null));
    }

    private void toast(String msg) {
        a.runOnUiThread(() -> Toast.makeText(a, msg, Toast.LENGTH_LONG).show());
    }

    /** POST ke xAI lewat native supaya tidak terblokir CORS WebView. */
    @JavascriptInterface public void grok(String id, String key, String body) {
        new Thread(() -> {
            int status = 0;
            String text;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL("https://api.x.ai/v1/chat/completions").openConnection();
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(30000);
                c.setReadTimeout(300000);
                c.setDoOutput(true);
                c.setRequestProperty("Authorization", "Bearer " + key);
                c.setRequestProperty("Content-Type", "application/json");
                try (OutputStream out = c.getOutputStream()) { out.write(body.getBytes("UTF-8")); }
                status = c.getResponseCode();
                InputStream in = status < 400 ? c.getInputStream() : c.getErrorStream();
                ByteArrayOutputStream buf = new ByteArrayOutputStream();
                if (in != null) try (InputStream i = in) { copy(i, buf); }
                text = buf.toString("UTF-8");
            } catch (Exception e) {
                text = String.valueOf(e.getMessage());
            }
            js("aiGrokDone(" + JSONObject.quote(id) + "," + status + "," + JSONObject.quote(text) + ")");
        }).start();
    }

    /** Versi APK yang terpasang (versionName di app/build.gradle). */
    @JavascriptInterface public String appVersion() {
        try {
            return a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }
}
