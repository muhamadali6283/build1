package com.alvyron.tools;

import android.app.Activity;
import android.app.Dialog;
import android.app.PendingIntent;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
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

    /** Ambil ujung log job yang gagal. Token tidak diteruskan ke server penyimpanan. */
    @JavascriptInterface public void logs(String token, String url) {
        if (!url.startsWith("https://api.github.com/")) return;
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setInstanceFollowRedirects(false);
                c.setRequestProperty("Authorization", "Bearer " + token);
                String next = c.getHeaderField("Location");
                if (next == null) throw new IOException("kode " + c.getResponseCode());
                java.util.ArrayDeque<String> tail = new java.util.ArrayDeque<>();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(new URL(next).openStream(), "UTF-8"))) {
                    for (String line; (line = r.readLine()) != null; ) {
                        tail.add(line);
                        if (tail.size() > 300) tail.removeFirst();
                    }
                }
                js("bldLog(" + JSONObject.quote(String.join("\n", tail)) + ")");
            } catch (Exception e) {
                js("bldLog(" + JSONObject.quote("Log tidak bisa diambil: " + e.getMessage()) + ")");
            }
        }).start();
    }

    @JavascriptInterface public void setTheme(String t) {
        a.getSharedPreferences("alv_ui", Context.MODE_PRIVATE).edit().putString("theme", t).apply();
    }

    @JavascriptInterface public void popup() {
        a.runOnUiThread(() -> {
            if (a.isFinishing() || !apk.exists()) return;
            String t = a.getSharedPreferences("alv_ui", Context.MODE_PRIVATE).getString("theme", "liquid");
            boolean light = "light".equals(t), liquid = "liquid".equals(t);
            int bg = light ? 0xFFFFFFFF : liquid ? 0xD91C1C1E : 0xFF111111;
            int ink = light ? 0xFF141414 : 0xFFF4F4F4;
            int line = light ? 0xFFDCDCD6 : liquid ? 0x33FFFFFF : 0xFF333333;
            int accent = light ? 0xFF0A0A0A : liquid ? 0xFFFFD60A : 0xFFFFFFFF;
            int onAccent = light ? 0xFFFFFFFF : 0xFF111111;
            int soft = light ? 0xFFF3F3F0 : liquid ? 0x1FFFFFFF : 0xFF1C1C1C;

            Dialog dlg = new Dialog(a);
            dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(22), dp(22), dp(22), dp(14));
            box.setBackground(shape(bg, line, liquid ? 30 : 12));
            box.addView(label("Build selesai", 20, ink));
            box.addView(label("APK sudah siap.", 14, ink));
            box.addView(button(dlg, "Instal", accent, onAccent, line, liquid, this::install));
            box.addView(button(dlg, "Simpan", soft, ink, line, liquid, this::save));
            box.addView(button(dlg, "Batal", soft, ink, line, liquid, null));
            dlg.setContentView(box);

            Window w = dlg.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                if (liquid && Build.VERSION.SDK_INT >= 31) {
                    w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                    WindowManager.LayoutParams lp = w.getAttributes();
                    lp.setBlurBehindRadius(dp(20));
                    w.setAttributes(lp);
                }
            }
            dlg.show();
            if (w != null) w.setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.86f),
                    WindowManager.LayoutParams.WRAP_CONTENT);
        });
    }

    private int dp(int v) {
        return Math.round(v * a.getResources().getDisplayMetrics().density);
    }

    private GradientDrawable shape(int fill, int stroke, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setStroke(dp(1), stroke);
        g.setCornerRadius(dp(radius));
        return g;
    }

    private TextView label(String text, int size, int color) {
        TextView v = new TextView(a);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, 0, 0, dp(8));
        return v;
    }

    private TextView button(Dialog dlg, String text, int fill, int color, int line, boolean liquid, Runnable run) {
        TextView v = label(text, 15, color);
        v.setPadding(0, dp(13), 0, dp(13));
        v.setBackground(shape(fill, line, liquid ? 999 : 8));
        v.setClickable(true);
        v.setFocusable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(8), 0, 0);
        v.setLayoutParams(lp);
        v.setOnClickListener(x -> {
            dlg.dismiss();
            if (run != null) run.run();
        });
        return v;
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

    /** Versi APK yang terpasang (versionName di app/build.gradle). */
    @JavascriptInterface public String appVersion() {
        try {
            return a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }
}
