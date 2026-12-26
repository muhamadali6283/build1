package com.alvyron.tools;
import androidx.fragment.app.FragmentActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import java.util.concurrent.Executor;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.Manifest;
import android.app.DownloadManager;
import android.content.Context;
import android.os.Environment;
import android.os.Build;
import android.webkit.JavascriptInterface;
import android.webkit.DownloadListener;
import android.webkit.URLUtil;
import android.widget.Toast;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.database.Cursor;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.ValueCallback;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.app.Activity;
import androidx.webkit.WebViewAssetLoader;

public class MainActivity extends FragmentActivity {
    private BuildBridge buildBridge;
    private static final String APP_URL = "https://appassets.androidplatform.net/assets/index.html";
    /** Batas waktu keluar aplikasi. Jika kembali SEBELUM batas ini, halaman TIDAK dimuat ulang. */
    private static final long RELOAD_AFTER_MS = 10 * 60 * 1000L; // 10 menit (ubah ke 5 * 60 * 1000L untuk 5 menit)

    private WebView webView;
    private WebViewAssetLoader assetLoader;
    private long leftAt = 0; // waktu (elapsedRealtime) saat aplikasi ditinggalkan
    private ValueCallback<Uri[]> filePathCallback;
    private static final int FILE_CHOOSER_REQUEST = 4107;
    private BroadcastReceiver musicReceiver;
    private BroadcastReceiver downloadReceiver;
    private final java.util.Set<Long> myDownloads = java.util.Collections.synchronizedSet(new java.util.HashSet<Long>());
    /** Pemilih file native untuk fitur Fake/Maker (foto/video dari Galeri + audio dari file). */
    private static final int PICK_REQUEST = 4108;
    private File workDir; // cache/alvyron: picks/ (file pilihan), out/ (hasil dari API)
    private String pendingPickId;
    private String pendingPickKind;

    @SuppressLint("SetJavaScriptEnabled")
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] { Manifest.permission.POST_NOTIFICATIONS }, 7316);
        }
        if (Build.VERSION.SDK_INT < 29 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] { Manifest.permission.WRITE_EXTERNAL_STORAGE }, 7317);
        }
        getWindow().setStatusBarColor(Color.rgb(5, 7, 13));
        getWindow().setNavigationBarColor(Color.rgb(5, 7, 13));
        getWindow().getDecorView().setSystemUiVisibility(0);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(10, 10, 10));
        webView = new WebView(this);
        root.addView(webView, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);

        workDir = new File(getCacheDir(), "alvyron");
        new File(workDir, "picks").mkdirs();
        new File(workDir, "out").mkdirs();
        cleanWorkDir();

        assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .addPathHandler("/files/", new WebViewAssetLoader.InternalStoragePathHandler(this, workDir))
                .build();

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);

        webView.setBackgroundColor(Color.rgb(10, 10, 10));
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, android.os.Message resultMsg) {
                final WebView temp = new WebView(MainActivity.this);
                temp.setWebViewClient(new WebViewClient() {
                    private boolean done = false;
                    private void go(String url) {
                        if (done || url == null || url.equals("about:blank")) return;
                        done = true;
                        openExternal(Uri.parse(url));
                        new android.os.Handler(android.os.Looper.getMainLooper()).post(temp::destroy);
                    }
                    @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { go(r.getUrl().toString()); return true; }
                    @Override public void onPageStarted(WebView v, String url, android.graphics.Bitmap f) { go(url); }
                });
                WebView.WebViewTransport t = (WebView.WebViewTransport) resultMsg.obj;
                t.setWebView(temp);
                resultMsg.sendToTarget();
                return true;
            }
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                    FileChooserParams params) {
                if (filePathCallback != null) filePathCallback.onReceiveValue(null);
                filePathCallback = callback;
                Intent intent;
                try {
                    intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    java.util.ArrayList<String> types = new java.util.ArrayList<>();
                    String[] accept = params == null ? null : params.getAcceptTypes();
                    if (accept != null) {
                        for (String a : accept) {
                            if (a == null) continue;
                            for (String part : a.split(",")) {
                                String t = part.trim();
                                if (t.contains("/")) types.add(t);
                            }
                        }
                    }
                    if (types.isEmpty()) types.add("image/*");
                    intent.setType(types.size() == 1 ? types.get(0) : "*/*");
                    if (types.size() > 1) intent.putExtra(Intent.EXTRA_MIME_TYPES, types.toArray(new String[0]));
                    intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, false);
                    startActivityForResult(Intent.createChooser(intent, "Pilih file dari Gallery / Album"), FILE_CHOOSER_REQUEST);
                    return true;
                } catch (Exception e) {
                    filePathCallback = null;
                    Toast.makeText(MainActivity.this, "Tidak dapat membuka Gallery.", Toast.LENGTH_LONG).show();
                    return false;
                }
            }
        });
        webView.addJavascriptInterface(new DownloadBridge(this), "AndroidDownloader");
        webView.addJavascriptInterface(new MusicBridge(this), "AndroidMusic");
        webView.addJavascriptInterface(new PickBridge(), "AndroidPicker");
        musicReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                String action = intent.getStringExtra("action");
                if (webView != null && action != null) {
                    long pos = intent.getLongExtra("pos", -1);
                    String js = "window.__alvyronNativeMusicAction && window.__alvyronNativeMusicAction(" + JSONObject.quote(action) + "," + pos + ")";
                    webView.evaluateJavascript(js, null);
                }
            }
        };
        IntentFilter musicFilter = new IntentFilter(MusicForegroundService.ACTION_FROM_NOTIFICATION);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(musicReceiver, musicFilter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(musicReceiver, musicFilter);
        downloadReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
                if (id < 0 || !myDownloads.remove(id)) return;
                DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                try (Cursor c = dm.query(new DownloadManager.Query().setFilterById(id))) {
                    if (c != null && c.moveToFirst()) {
                        int status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                        int reason = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                        if (status == DownloadManager.STATUS_SUCCESSFUL) {
                            Toast.makeText(MainActivity.this, "Download selesai. Cek folder Download.", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(MainActivity.this, "Download gagal: " + describeDownloadError(reason), Toast.LENGTH_LONG).show();
                        }
                    }
                } catch (Exception ignored) {}
            }
        };
        IntentFilter downloadFilter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(downloadReceiver, downloadFilter, Context.RECEIVER_EXPORTED);
        else registerReceiver(downloadReceiver, downloadFilter);
        webView.addJavascriptInterface(new HttpBridge(), "AndroidHttp");
        webView.addJavascriptInterface(new DlBridge(), "AndroidDl");
        webView.addJavascriptInterface(new ClipBridge(), "AndroidClip");
        buildBridge = new BuildBridge(this, webView);
        webView.addJavascriptInterface(buildBridge, "AndroidBuild");
        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) -> {
            enqueueDownload(url, URLUtil.guessFileName(url, contentDisposition, mimeType), mimeType);
        });
        webView.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                syncMusicNotification(2500);
            }
            @Override public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();
                if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) {
                    String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase();
                    if (host.equals("appassets.androidplatform.net")) return false;
                    try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); } catch (Exception ignored) {}
                    return true;
                }
                return true;
            }
        });
        webView.loadUrl(APP_URL);

    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == BuildBridge.SAVE_REQUEST) { if (buildBridge != null) buildBridge.onSaveResult(resultCode, data); return; }
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_REQUEST) { handlePickResult(resultCode, data); return; }
        if (requestCode == FILE_CHOOSER_REQUEST) {
            if (filePathCallback != null) {
                Uri[] results = null;
                if (resultCode == RESULT_OK && data != null) {
                    Uri uri = data.getData();
                    if (uri != null) results = new Uri[] { uri };
                    else if (data.getClipData() != null && data.getClipData().getItemCount() > 0) {
                        results = new Uri[] { data.getClipData().getItemAt(0).getUri() };
                    }
                }
                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
            }
        }
    }

    private void openExternal(Uri uri) {
        try {
            String s = uri.getScheme();
            if (s != null && (s.equalsIgnoreCase("http") || s.equalsIgnoreCase("https"))) {
                startActivity(new Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
        } catch (Exception ignored) {}
    }

    private void enqueueDownload(String url, String fileName, String mimeType) {
        try {
            Uri uri = Uri.parse(url);
            String scheme = uri.getScheme();
            if (scheme == null || !(scheme.equalsIgnoreCase("https") || scheme.equalsIgnoreCase("http"))) {
                Toast.makeText(this, "Link download tidak valid.", Toast.LENGTH_LONG).show();
                return;
            }
            DownloadManager.Request request = new DownloadManager.Request(uri);
            request.setTitle(fileName == null ? "ALVYRON download" : fileName);
            request.setDescription("Mengunduh file dari ALVYRON TOOLS...");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.addRequestHeader("User-Agent", "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36");
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(true);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, uniqueDownloadName(fileName));
            if (mimeType != null && !mimeType.isEmpty()) request.setMimeType(mimeType);
            DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            myDownloads.add(manager.enqueue(request));
            Toast.makeText(this, "Download dimulai. Cek notifikasi dan folder Download.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Gagal memulai download: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /** Nama file aman: dibatasi panjangnya dan tidak menimpa file lama (hindari ERROR_FILE_ALREADY_EXISTS). */
    private String uniqueDownloadName(String fileName) {
        String n = (fileName == null || fileName.trim().isEmpty()) ? "alvyron-download" : fileName.replaceAll("[\\/:*?\"<>|]", "_").trim();
        int dot = n.lastIndexOf('.');
        String base = dot > 0 ? n.substring(0, dot) : n;
        String ext = dot > 0 ? n.substring(dot) : "";
        if (ext.length() > 8) { base = n; ext = ""; }
        if (base.length() > 90) base = base.substring(0, 90);
        File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File f = new File(dir, base + ext);
        int i = 1;
        while (f.exists() && i < 100) { f = new File(dir, base + " (" + i + ")" + ext); i++; }
        return f.getName();
    }

    private static String describeDownloadError(int reason) {
        if (reason >= 100 && reason < 600) return "server membalas HTTP " + reason + " (link kedaluwarsa atau ditolak, ambil ulang link lalu coba lagi)";
        switch (reason) {
            case 1001: return "gagal menulis file ke penyimpanan";
            case 1002: return "respons server tidak dikenali";
            case 1004: return "data terputus saat mengunduh, coba lagi";
            case 1005: return "terlalu banyak pengalihan link, ambil ulang link";
            case 1006: return "ruang penyimpanan tidak cukup";
            case 1007: return "penyimpanan tidak ditemukan";
            case 1008: return "download tidak bisa dilanjutkan, coba lagi";
            case 1009: return "file dengan nama sama sudah ada";
            default: return "kesalahan tidak diketahui (kode " + reason + ")";
        }
    }


    /* ===== Download manager sendiri: progres, jeda, lanjut, batal ===== */
    private final java.util.LinkedHashMap<String, Dl> dls = new java.util.LinkedHashMap<>();
    private int dlSeq = 0;

    private static class Dl {
        final String id, url, name;
        volatile String state = "running"; // running, paused, saving, done, failed, canceled
        volatile long done = 0, total = -1;
        volatile String err = "";
        volatile boolean stop = false;
        volatile HttpURLConnection conn;
        Thread th;
        File part;
        Dl(String id, String url, String name) { this.id = id; this.url = url; this.name = name; }
    }

    private void runDl(final Dl d) {
        d.stop = false; d.state = "running"; d.err = "";
        d.th = new Thread(() -> {
            HttpURLConnection c = null;
            try {
                d.part.getParentFile().mkdirs();
                long have = d.part.exists() ? d.part.length() : 0;
                String cur = d.url;
                int code = 0;
                for (int hop = 0; hop < 6; hop++) {
                    c = (HttpURLConnection) new URL(cur).openConnection();
                    d.conn = c;
                    c.setInstanceFollowRedirects(false);
                    c.setConnectTimeout(30000);
                    c.setReadTimeout(60000);
                    c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36");
                    c.setRequestProperty("Accept", "*/*");
                    if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");
                    code = c.getResponseCode();
                    if (code >= 300 && code < 400) {
                        String loc = c.getHeaderField("Location");
                        c.disconnect();
                        if (loc == null) throw new java.io.IOException("pengalihan tanpa tujuan");
                        cur = new URL(new URL(cur), loc).toString();
                        continue;
                    }
                    break;
                }
                if (code >= 300 && code < 400) throw new java.io.IOException("terlalu banyak pengalihan, ambil ulang link");
                if (code == 416 && have > 0) {
                    d.total = have; d.done = have; // sudah lengkap
                } else {
                    if (code >= 400) throw new java.io.IOException("server membalas HTTP " + code + " (link kedaluwarsa atau ditolak, ambil ulang link)");
                    boolean resumed = code == 206 && have > 0;
                    if (!resumed) have = 0;
                    long len = -1;
                    String cr = c.getHeaderField("Content-Range");
                    if (cr != null && cr.contains("/")) { try { len = Long.parseLong(cr.substring(cr.indexOf('/') + 1).trim()); } catch (Exception ignored) {} }
                    if (len < 0) {
                        String cl = c.getHeaderField("Content-Length");
                        if (cl != null) { try { long l = Long.parseLong(cl.trim()); len = resumed ? have + l : l; } catch (Exception ignored) {} }
                    }
                    d.total = len; d.done = have;
                    try (InputStream in = c.getInputStream(); FileOutputStream os = new FileOutputStream(d.part, resumed)) {
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            os.write(buf, 0, n);
                            d.done += n;
                            if (d.stop) break;
                        }
                    }
                    if (d.stop) return;
                    if (d.total > 0 && d.done < d.total) throw new java.io.IOException("data terputus (" + d.done + "/" + d.total + " byte), tekan Lanjut");
                }
                d.state = "saving";
                saveDlToDownloads(d);
                d.part.delete();
                d.state = "done";
            } catch (Exception e) {
                if (d.stop) return;
                d.state = "failed";
                d.err = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            } finally {
                if (c != null) c.disconnect();
            }
        });
        d.th.start();
    }

    private void saveDlToDownloads(Dl d) throws Exception {
        String name = uniqueDownloadName(d.name);
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot + 1).toLowerCase(java.util.Locale.ROOT) : "";
        String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        if (mime == null) mime = "application/octet-stream";
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            Uri dst = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (dst == null) throw new java.io.IOException("tidak bisa membuat file di folder Download");
            try (OutputStream os = getContentResolver().openOutputStream(dst); InputStream in = new FileInputStream(d.part)) {
                if (os == null) throw new java.io.IOException("tidak bisa menulis file");
                copyStream(in, os);
            }
        } else {
            File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            dir.mkdirs();
            try (OutputStream os = new FileOutputStream(new File(dir, name)); InputStream in = new FileInputStream(d.part)) {
                copyStream(in, os);
            }
        }
    }

    private class DlBridge {
        @JavascriptInterface public String start(String url, String fileName) {
            try {
                Uri u = Uri.parse(url);
                String sc = u.getScheme();
                if (sc == null || !(sc.equalsIgnoreCase("https") || sc.equalsIgnoreCase("http"))) {
                    runOnUiThread(() -> Toast.makeText(MainActivity.this, "Link download tidak valid.", Toast.LENGTH_LONG).show());
                    return "";
                }
                String name = (fileName == null || fileName.trim().isEmpty()) ? "alvyron-download" : fileName.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
                final Dl d;
                synchronized (dls) {
                    d = new Dl("d" + (++dlSeq) + "_" + System.currentTimeMillis(), url, name);
                    d.part = new File(workDir, "dl/" + d.id + ".part");
                    dls.put(d.id, d);
                }
                runDl(d);
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Download dimulai. Pantau di Downloader > Hasil Download.", Toast.LENGTH_LONG).show());
                return d.id;
            } catch (Exception e) { return ""; }
        }
        private Dl find(String id) { synchronized (dls) { return dls.get(id); } }
        @JavascriptInterface public void pause(String id) {
            Dl d = find(id);
            if (d == null || !"running".equals(d.state)) return;
            d.stop = true; d.state = "paused";
            HttpURLConnection c = d.conn;
            if (c != null) new Thread(() -> { try { c.disconnect(); } catch (Exception ignored) {} }).start();
        }
        @JavascriptInterface public void resume(String id) {
            final Dl d = find(id);
            if (d == null || !("paused".equals(d.state) || "failed".equals(d.state))) return;
            d.state = "running"; d.err = "";
            new Thread(() -> {
                try { if (d.th != null) d.th.join(4000); } catch (InterruptedException ignored) {}
                runDl(d);
            }).start();
        }
        @JavascriptInterface public void cancel(String id) {
            final Dl d = find(id);
            if (d == null || "done".equals(d.state) || "canceled".equals(d.state)) return;
            d.stop = true; d.state = "canceled";
            final HttpURLConnection c = d.conn;
            new Thread(() -> {
                try { if (c != null) c.disconnect(); } catch (Exception ignored) {}
                try { if (d.th != null) d.th.join(4000); } catch (InterruptedException ignored) {}
                if (d.part != null) d.part.delete();
            }).start();
        }
        @JavascriptInterface public void remove(String id) {
            Dl d = find(id);
            if (d == null || "running".equals(d.state) || "saving".equals(d.state)) return;
            synchronized (dls) { dls.remove(id); }
            if (d.part != null) d.part.delete();
        }
        @JavascriptInterface public String list() {
            org.json.JSONArray arr = new org.json.JSONArray();
            synchronized (dls) {
                for (Dl d : dls.values()) {
                    try {
                        arr.put(new JSONObject().put("id", d.id).put("name", d.name).put("state", d.state)
                            .put("done", d.done).put("total", d.total).put("err", d.err));
                    } catch (Exception ignored) {}
                }
            }
            return arr.toString();
        }
    }

    private class DownloadBridge {
        private final MainActivity activity;
        DownloadBridge(MainActivity activity) { this.activity = activity; }
        @JavascriptInterface public void download(String url, String fileName) {
            activity.runOnUiThread(() -> activity.enqueueDownload(url, fileName, null));
        }
        /** Simpan file hasil (di cache/alvyron/out) ke folder Download. */
        @JavascriptInterface public void saveLocal(String relPath, String fileName) {
            final String rel = relPath, name = fileName;
            new Thread(() -> activity.saveWorkFileToDownloads(rel, name)).start();
        }

        /* Hasil blob: tidak bisa diunduh DownloadManager, jadi dikirim dari halaman per potongan base64. */
        @JavascriptInterface public String beginFile() {
            File dir = new File(workDir, "out");
            dir.mkdirs();
            return "b" + System.nanoTime();
        }
        @JavascriptInterface public boolean appendFile(String id, String b64) {
            File f = resolveWork("out/" + id + ".tmp");
            if (f == null) return false;
            try (OutputStream os = new FileOutputStream(f, true)) {
                os.write(android.util.Base64.decode(b64, android.util.Base64.DEFAULT));
                return true;
            } catch (Exception e) { return false; }
        }
        @JavascriptInterface public void finishFile(String id, String fileName) {
            final String safeId = id == null ? "" : id.replaceAll("[^A-Za-z0-9]", ""), name = fileName;
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Download dimulai. Cek folder Download.", Toast.LENGTH_SHORT).show());
            new Thread(() -> {
                String rel = "out/" + safeId + ".tmp";
                boolean ok = activity.saveWorkFileToDownloads(rel, name);
                File f = resolveWork(rel);
                if (f != null) f.delete();
                final String js = "window.__saveDone&&window.__saveDone(" + JSONObject.quote(safeId) + "," + ok + ")";
                runOnUiThread(() -> { if (webView != null) webView.evaluateJavascript(js, null); });
            }).start();
        }
    }

    /** Pemilih foto/video (Galeri, Album, Foto) dan file audio. File disalin ke cache lalu dipakai untuk upload native. */
    private class PickBridge {
        @JavascriptInterface public void pick(String kind, String callbackId) {
            final String id = callbackId == null ? "" : callbackId.replaceAll("[^A-Za-z0-9_]", "");
            final String k = "audio".equals(kind) ? "audio" : "media";
            runOnUiThread(() -> {
                try {
                    if (pendingPickId != null) sendPickResult(pendingPickId, "{\"ok\":false,\"cancelled\":true}");
                    pendingPickId = id;
                    pendingPickKind = k;
                    Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    if ("audio".equals(k)) {
                        intent.setType("audio/*");
                    } else {
                        intent.setType("*/*");
                        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[] { "image/*", "video/*" });
                    }
                    intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, false);
                    startActivityForResult(Intent.createChooser(intent,
                            "audio".equals(k) ? "Pilih file audio" : "Pilih foto / video dari Galeri / Album"), PICK_REQUEST);
                } catch (Exception e) {
                    pendingPickId = null;
                    pendingPickKind = null;
                    sendPickResult(id, errJson("Tidak dapat membuka pemilih file."));
                }
            });
        }
    }

    private void sendPickResult(String id, String json) {
        final String js = "window.__nativePickDone&&window.__nativePickDone(" + JSONObject.quote(id) + "," + JSONObject.quote(json) + ")";
        runOnUiThread(() -> { if (webView != null) webView.evaluateJavascript(js, null); });
    }

    private static String errJson(String msg) {
        try { return new JSONObject().put("ok", false).put("error", msg).toString(); }
        catch (Exception e) { return "{\"ok\":false}"; }
    }

    private void handlePickResult(int resultCode, Intent data) {
        final String id = pendingPickId;
        final String kind = pendingPickKind == null ? "media" : pendingPickKind;
        pendingPickId = null;
        pendingPickKind = null;
        if (id == null) return;
        Uri uri = null;
        if (resultCode == RESULT_OK && data != null) {
            if (data.getData() != null) uri = data.getData();
            else if (data.getClipData() != null && data.getClipData().getItemCount() > 0) uri = data.getClipData().getItemAt(0).getUri();
        }
        if (uri == null) { sendPickResult(id, "{\"ok\":false,\"cancelled\":true}"); return; }
        final Uri src = uri;
        new Thread(() -> sendPickResult(id, copyPicked(src, kind))).start();
    }

    /** Salin file pilihan ke cache/alvyron/picks, validasi jenis & ukuran, kembalikan JSON info file. */
    private String copyPicked(Uri uri, String kind) {
        try {
            ContentResolver cr = getContentResolver();
            String name = null;
            long size = -1;
            try (Cursor c = cr.query(uri, new String[] { OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE }, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    int ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME), si = c.getColumnIndex(OpenableColumns.SIZE);
                    if (ni >= 0 && !c.isNull(ni)) name = c.getString(ni);
                    if (si >= 0 && !c.isNull(si)) size = c.getLong(si);
                }
            } catch (Exception ignored) {}
            String mime = cr.getType(uri);
            if (mime == null) mime = "";
            String ext = "";
            int dot = name == null ? -1 : name.lastIndexOf('.');
            if (dot >= 0 && dot < name.length() - 1) ext = name.substring(dot + 1).toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", "");
            if (ext.isEmpty() || ext.length() > 5) {
                String g = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
                ext = g == null ? "" : g.replaceAll("[^a-z0-9]", "");
                if (ext.isEmpty()) ext = "bin";
            }
            if (mime.isEmpty() || "application/octet-stream".equals(mime)) {
                String g = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
                if (g != null) mime = g;
                else if (mime.isEmpty()) mime = "application/octet-stream";
            }
            boolean isAudio = mime.startsWith("audio/") || ext.matches("mp3|m4a|aac|wav|ogg|opus|flac|amr");
            boolean isVisual = mime.startsWith("image/") || mime.startsWith("video/");
            if ("audio".equals(kind) && !isAudio) return errJson("File harus berformat audio (mp3, m4a, wav, dll).");
            if (!"audio".equals(kind) && !isVisual) return errJson("Pilih file foto atau video.");
            final long max = "audio".equals(kind) ? 50L * 1024 * 1024 : 150L * 1024 * 1024;
            if (size > max) return errJson("Ukuran file terlalu besar (maks " + (max / 1048576) + " MB).");
            File dir = new File(workDir, "picks");
            dir.mkdirs();
            String fileName = "p" + System.currentTimeMillis() + ("audio".equals(kind) ? "_a." : "_m.") + ext;
            File out = new File(dir, fileName);
            long total = 0;
            try (InputStream in = cr.openInputStream(uri); OutputStream os = new FileOutputStream(out)) {
                if (in == null) throw new java.io.IOException("tidak bisa membuka file");
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > max) throw new java.io.IOException("ukuran file terlalu besar");
                    os.write(buf, 0, n);
                }
            } catch (Exception e) {
                out.delete();
                return errJson("Gagal membaca file: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
            }
            if (!"audio".equals(kind) && mime.startsWith("image/") && !mime.equals("image/gif")) {
                File ds = downscaleImage(out, 1920); // foto kamera 5-10 MB -> ~0,3-0,6 MB agar upload cepat
                if (ds != null) { out.delete(); out = ds; fileName = ds.getName(); total = ds.length(); mime = "image/jpeg"; }
            }
            return new JSONObject().put("ok", true).put("path", "picks/" + fileName)
                    .put("name", name == null ? fileName : name).put("size", total).put("mime", mime).toString();
        } catch (Exception e) {
            return errJson("Gagal memilih file.");
        }
    }

    /** Kecilkan foto (sisi terpanjang maks maxSide, JPEG, orientasi EXIF dipertahankan). Null jika sudah kecil/gagal. */
    private File downscaleImage(File src, int maxSide) {
        try {
            android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            android.graphics.BitmapFactory.decodeFile(src.getPath(), o);
            if (o.outWidth <= 0 || o.outHeight <= 0) return null;
            int longest = Math.max(o.outWidth, o.outHeight);
            if (longest <= maxSide && src.length() < 1500000L) return null;
            int sample = 1;
            while (longest / (sample * 2) >= maxSide) sample *= 2;
            android.graphics.BitmapFactory.Options d = new android.graphics.BitmapFactory.Options();
            d.inSampleSize = sample;
            android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeFile(src.getPath(), d);
            if (bmp == null) return null;
            int rot = 0;
            try {
                int ori = new android.media.ExifInterface(src.getPath()).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1);
                rot = ori == 6 ? 90 : ori == 3 ? 180 : ori == 8 ? 270 : 0;
            } catch (Exception ignored) {}
            float k = Math.min(1f, (float) maxSide / Math.max(bmp.getWidth(), bmp.getHeight()));
            android.graphics.Matrix m = new android.graphics.Matrix();
            m.postScale(k, k);
            if (rot != 0) m.postRotate(rot);
            android.graphics.Bitmap scaled = android.graphics.Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
            android.graphics.Bitmap flat = android.graphics.Bitmap.createBitmap(scaled.getWidth(), scaled.getHeight(), android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas cv = new android.graphics.Canvas(flat);
            cv.drawColor(Color.WHITE);
            cv.drawBitmap(scaled, 0, 0, null);
            File dst = new File(src.getParentFile(), src.getName().replaceAll("\\.[^.]*$", "") + "_s.jpg");
            try (FileOutputStream os = new FileOutputStream(dst)) { flat.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, os); }
            if (scaled != bmp) bmp.recycle();
            scaled.recycle();
            flat.recycle();
            return dst.length() > 0 ? dst : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Baca respons: JSON/teks dikembalikan apa adanya, file biner disimpan ke cache/alvyron/out dan dikembalikan sebagai "__FILE__{json}". */
    private String readResponseOrFile(HttpURLConnection c, int status) throws Exception {
        String ct = c.getContentType();
        ct = ct == null ? "" : ct.toLowerCase(java.util.Locale.ROOT).split(";")[0].trim();
        if (status < 400 && !(ct.contains("json") || ct.startsWith("text/"))) {
            String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(ct);
            if (ext == null || ext.isEmpty()) ext = ct.startsWith("audio/") ? "mp3" : ct.startsWith("video/") ? "mp4" : "jpg";
            File outDir = new File(workDir, "out");
            outDir.mkdirs();
            String fn = "r" + System.currentTimeMillis() + "." + ext;
            File outFile = new File(outDir, fn);
            long total = 0;
            final long max = 300L * 1024 * 1024;
            try (InputStream in = c.getInputStream(); OutputStream os = new FileOutputStream(outFile)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > max) throw new java.io.IOException("hasil terlalu besar");
                    os.write(buf, 0, n);
                }
            } catch (Exception e) {
                outFile.delete();
                throw e;
            }
            return "__FILE__" + new JSONObject().put("file", "out/" + fn).put("type", ct.isEmpty() ? "image/jpeg" : ct).put("size", total).toString();
        }
        return readAll(status >= 400 ? c.getErrorStream() : c.getInputStream());
    }

    /** Ubah path relatif (mis. "picks/x.jpg") menjadi File, hanya jika masih di dalam cache/alvyron. */
    private File resolveWork(String rel) {
        try {
            if (rel == null || rel.isEmpty() || workDir == null) return null;
            File base = workDir.getCanonicalFile();
            File f = new File(base, rel).getCanonicalFile();
            return f.getPath().startsWith(base.getPath() + File.separator) ? f : null;
        } catch (Exception e) { return null; }
    }

    private void cleanWorkDir() {
        final File base = workDir;
        new Thread(() -> {
            for (String sub : new String[] { "picks", "out" }) {
                File[] files = new File(base, sub).listFiles();
                if (files != null) for (File f : files) f.delete();
            }
        }).start();
    }

    private boolean saveWorkFileToDownloads(String rel, String fileName) {
        try {
            File src = resolveWork(rel);
            if (src == null || !src.isFile()) throw new java.io.IOException("file hasil tidak ditemukan");
            String name = (fileName == null || fileName.trim().isEmpty()) ? src.getName() : fileName.replaceAll("[\\/:*?\"<>|]", "_");
            int dot = name.lastIndexOf('.');
            String ext = dot >= 0 ? name.substring(dot + 1).toLowerCase(java.util.Locale.ROOT) : "";
            String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
            if (mime == null) mime = "application/octet-stream";
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri dst = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (dst == null) throw new java.io.IOException("tidak bisa membuat file di folder Download");
                try (OutputStream os = getContentResolver().openOutputStream(dst); InputStream in = new FileInputStream(src)) {
                    if (os == null) throw new java.io.IOException("tidak bisa menulis file");
                    copyStream(in, os);
                }
            } else {
                File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                dir.mkdirs();
                try (OutputStream os = new FileOutputStream(new File(dir, name)); InputStream in = new FileInputStream(src)) {
                    copyStream(in, os);
                }
            }
            final String shown = name;
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Download selesai. Tersimpan di folder Download: " + shown, Toast.LENGTH_LONG).show());
            return true;
        } catch (Exception e) {
            final String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Gagal menyimpan: " + msg, Toast.LENGTH_LONG).show());
            return false;
        }
    }

    private interface Progress { void add(int n); }

    private static void copyStream(InputStream in, OutputStream os) throws java.io.IOException { copyStream(in, os, null); }

    private static void copyStream(InputStream in, OutputStream os, Progress p) throws java.io.IOException {
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) { os.write(buf, 0, n); if (p != null) p.add(n); }
    }

    private static void writeFilePart(OutputStream os, String boundary, String field, File f, Progress prog) throws java.io.IOException {
        String name = f.getName().replaceAll("[^A-Za-z0-9._-]", "_");
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot + 1).toLowerCase(java.util.Locale.ROOT) : "";
        String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        if (mime == null) mime = "application/octet-stream";
        os.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + field + "\"; filename=\"" + name + "\"\r\nContent-Type: " + mime + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        try (InputStream in = new FileInputStream(f)) { copyStream(in, os, prog); }
        os.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    /** Tempel/salin lewat clipboard native: navigator.clipboard sering ditolak di WebView. */
    private class ClipBridge {
        @JavascriptInterface public String paste() {
            final String[] out = { "" };
            final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
            runOnUiThread(() -> {
                try {
                    android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null && cm.hasPrimaryClip()) {
                        android.content.ClipData d = cm.getPrimaryClip();
                        if (d != null && d.getItemCount() > 0) {
                            CharSequence t = d.getItemAt(0).coerceToText(MainActivity.this);
                            if (t != null) out[0] = t.toString();
                        }
                    }
                } catch (Exception ignored) {}
                latch.countDown();
            });
            try { latch.await(1500, java.util.concurrent.TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}
            return out[0];
        }
        @JavascriptInterface public boolean copy(final String text) {
            final boolean[] ok = { false };
            final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
            runOnUiThread(() -> {
                try {
                    android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) { cm.setPrimaryClip(android.content.ClipData.newPlainText("ALVYRON", text == null ? "" : text)); ok[0] = true; }
                } catch (Exception ignored) {}
                latch.countDown();
            });
            try { latch.await(1500, java.util.concurrent.TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}
            return ok[0];
        }
    }

    private class MusicBridge {
        private final Context context;
        MusicBridge(Context context) { this.context = context; }
        /** Perbarui notifikasi sesuai lagu yang sedang aktif (musik latar Home atau YT Play). */
        @JavascriptInterface public void update(boolean playing, String title, String artist) {
            Intent i = new Intent(context, MusicForegroundService.class).setAction(MusicForegroundService.ACTION_UPDATE)
                    .putExtra("playing", playing).putExtra("title", title).putExtra("artist", artist);
            try {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i); else context.startService(i);
            } catch (Exception ignored) {}
        }
        /** Simpan gambar cover (URL atau data URL) yang akan dipakai notifikasi; panggil sebelum updateFull. */
        @JavascriptInterface public void setArt(String key, String src) {
            MusicForegroundService.pendingArtKey = key == null ? "" : key;
            MusicForegroundService.pendingArtSrc = src == null ? "" : src;
        }
        /** Perbarui notifikasi lengkap: judul, artis, album, cover, durasi, dan posisi (ms). */
        @JavascriptInterface public void updateFull(boolean playing, String title, String artist, String album, String artKey, long durationMs, long positionMs) {
            Intent i = new Intent(context, MusicForegroundService.class).setAction(MusicForegroundService.ACTION_UPDATE)
                    .putExtra("playing", playing).putExtra("title", title).putExtra("artist", artist)
                    .putExtra("album", album).putExtra("artKey", artKey)
                    .putExtra("duration", durationMs).putExtra("position", positionMs);
            try {
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i); else context.startService(i);
            } catch (Exception ignored) {}
        }
        /** Hilangkan notifikasi (mis. fitur dimatikan di Pengaturan). */
        @JavascriptInterface public void stop() {
            try { context.stopService(new Intent(context, MusicForegroundService.class)); } catch (Exception ignored) {}
        }
    }

    /** Request API lewat native (HttpURLConnection) supaya tidak kena blokir CORS WebView. */
    private class HttpBridge {
        @JavascriptInterface public void get(String url, String callbackId) {
            final String id = callbackId == null ? "" : callbackId.replaceAll("[^A-Za-z0-9_]", "");
            new Thread(() -> {
                int status = 0;
                String body;
                HttpURLConnection c = null;
                try {
                    Uri u = Uri.parse(url);
                    String host = u.getHost() == null ? "" : u.getHost().toLowerCase(java.util.Locale.ROOT);
                    if (!"https".equalsIgnoreCase(u.getScheme()) || !(host.equals("api.izzxd.my.id") || host.equals("api.nexadev.my.id") || host.equals("api.nexray.eu.cc") || host.equals("www.tikwm.com"))) {
                        throw new java.io.IOException("host tidak diizinkan");
                    }
                    c = (HttpURLConnection) new URL(url).openConnection();
                    c.setRequestMethod("GET");
                    c.setConnectTimeout(30000);
                    c.setReadTimeout(180000);
                    c.setRequestProperty("Accept", "application/json, text/plain, */*");
                    c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36");
                    status = c.getResponseCode();
                    InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
                    body = readAll(in);
                } catch (SocketTimeoutException e) {
                    status = 0; body = "timeout";
                } catch (Exception e) {
                    status = 0; body = "error: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage());
                } finally {
                    if (c != null) c.disconnect();
                }
                final String js = "window.__nativeHttpDone&&window.__nativeHttpDone(" + JSONObject.quote(id) + "," + status + "," + JSONObject.quote(body) + ")";
                runOnUiThread(() -> { if (webView != null) webView.evaluateJavascript(js, null); });
            }).start();
        }

        @JavascriptInterface public void getWithHeaders(String url, String headerName, String headerValue, String callbackId) {
            final String id = callbackId == null ? "" : callbackId.replaceAll("[^A-Za-z0-9_]", "");
            new Thread(() -> {
                int status = 0;
                String body;
                HttpURLConnection c = null;
                try {
                    Uri u = Uri.parse(url);
                    String host = u.getHost() == null ? "" : u.getHost().toLowerCase(java.util.Locale.ROOT);
                    if (!"https".equalsIgnoreCase(u.getScheme()) || !host.equals("api.theresav.eu")) {
                        throw new java.io.IOException("host tidak diizinkan");
                    }
                    if (!"x-apikey".equalsIgnoreCase(headerName) || headerValue == null || headerValue.length() > 128) {
                        throw new java.io.IOException("header tidak diizinkan");
                    }
                    c = (HttpURLConnection) new URL(url).openConnection();
                    c.setRequestMethod("GET");
                    c.setConnectTimeout(30000);
                    c.setReadTimeout(180000);
                    c.setRequestProperty("Accept", "application/json, text/plain, */*");
                    c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36");
                    c.setRequestProperty("x-apikey", headerValue);
                    status = c.getResponseCode();
                    InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
                    body = readAll(in);
                } catch (SocketTimeoutException e) {
                    status = 0; body = "timeout";
                } catch (Exception e) {
                    status = 0; body = "error: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage());
                } finally {
                    if (c != null) c.disconnect();
                }
                final String js = "window.__nativeHttpDone&&window.__nativeHttpDone(" + JSONObject.quote(id) + "," + status + "," + JSONObject.quote(body) + ")";
                runOnUiThread(() -> { if (webView != null) webView.evaluateJavascript(js, null); });
            }).start();
        }

        /** GET ke API maker; balasan gambar/video biner disimpan ke cache (bebas CORS), JSON dikembalikan apa adanya. */
        @JavascriptInterface public void getFile(String url, String callbackId) {
            final String id = callbackId == null ? "" : callbackId.replaceAll("[^A-Za-z0-9_]", "");
            new Thread(() -> {
                int status = 0;
                String body;
                HttpURLConnection c = null;
                try {
                    Uri u = Uri.parse(url);
                    String host = u.getHost() == null ? "" : u.getHost().toLowerCase(java.util.Locale.ROOT);
                    if (!"https".equalsIgnoreCase(u.getScheme()) || !(host.equals("api.nexray.eu.cc") || host.equals("api.izzxd.my.id") || host.equals("api.nexadev.my.id"))) {
                        throw new java.io.IOException("host tidak diizinkan");
                    }
                    c = (HttpURLConnection) new URL(url).openConnection();
                    c.setRequestMethod("GET");
                    c.setConnectTimeout(20000);
                    c.setReadTimeout(120000);
                    c.setRequestProperty("Accept", "image/*, application/json, */*");
                    c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36");
                    status = c.getResponseCode();
                    body = readResponseOrFile(c, status);
                } catch (SocketTimeoutException e) {
                    status = 0; body = "timeout";
                } catch (Exception e) {
                    status = 0; body = "error: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage());
                } finally {
                    if (c != null) c.disconnect();
                }
                final String js = "window.__nativeHttpDone&&window.__nativeHttpDone(" + JSONObject.quote(id) + "," + status + "," + JSONObject.quote(body) + ")";
                runOnUiThread(() -> { if (webView != null) webView.evaluateJavascript(js, null); });
            }).start();
        }

        /**
         * POST multipart (field "media" + "audio") ke API maker izzxd. File dibaca dari cache (hasil PickBridge),
         * di-stream tanpa base64. Jika API membalas file biner (video/audio/gambar), hasil disimpan ke cache/alvyron/out
         * dan body dikembalikan sebagai "__FILE__{json}"; jika JSON/teks, body dikembalikan apa adanya.
         */
        @JavascriptInterface public void postFiles(String url, String mediaPath, String audioPath, String callbackId) {
            final String id = callbackId == null ? "" : callbackId.replaceAll("[^A-Za-z0-9_]", "");
            new Thread(() -> {
                int status = 0;
                String body;
                HttpURLConnection c = null;
                try {
                    Uri u = Uri.parse(url);
                    String host = u.getHost() == null ? "" : u.getHost().toLowerCase(java.util.Locale.ROOT);
                    if (!"https".equalsIgnoreCase(u.getScheme()) || !host.equals("api.izzxd.my.id")) {
                        throw new java.io.IOException("host tidak diizinkan");
                    }
                    File media = resolveWork(mediaPath), audio = resolveWork(audioPath);
                    if (media == null || audio == null || !media.isFile() || !audio.isFile()) {
                        throw new java.io.IOException("file tidak ditemukan, pilih ulang foto/video dan audio");
                    }
                    runOnUiThread(() -> MainActivity.this.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON));
                    String boundary = "----alvyron" + System.currentTimeMillis();
                    c = (HttpURLConnection) new URL(url).openConnection();
                    c.setRequestMethod("POST");
                    c.setDoOutput(true);
                    c.setConnectTimeout(30000);
                    c.setReadTimeout(900000);
                    c.setChunkedStreamingMode(65536);
                    c.setRequestProperty("Accept", "application/json, video/*, audio/*, image/*, */*");
                    c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36");
                    c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                    final long total = media.length() + audio.length();
                    final long[] st = { 0, -1 };
                    Progress prog = n -> {
                        st[0] += n;
                        long pct = total > 0 ? st[0] * 100 / total : 0;
                        if (pct >= st[1] + 2 || st[0] >= total) {
                            st[1] = pct;
                            final long w = st[0];
                            final String pjs = "window.__nativeProgress&&window.__nativeProgress(" + JSONObject.quote(id) + "," + w + "," + total + ")";
                            runOnUiThread(() -> { if (webView != null) webView.evaluateJavascript(pjs, null); });
                        }
                    };
                    try (OutputStream os = c.getOutputStream()) {
                        writeFilePart(os, boundary, "media", media, prog);
                        writeFilePart(os, boundary, "audio", audio, prog);
                        os.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
                    }
                    status = c.getResponseCode();
                    String ct = c.getContentType();
                    ct = ct == null ? "" : ct.toLowerCase(java.util.Locale.ROOT).split(";")[0].trim();
                    if (status < 400 && !(ct.contains("json") || ct.startsWith("text/"))) {
                        String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(ct);
                        if (ext == null || ext.isEmpty()) ext = ct.startsWith("audio/") ? "mp3" : ct.startsWith("image/") ? "jpg" : "mp4";
                        File outDir = new File(workDir, "out");
                        outDir.mkdirs();
                        String fn = "r" + System.currentTimeMillis() + "." + ext;
                        File outFile = new File(outDir, fn);
                        long saved = 0;
                        final long max = 300L * 1024 * 1024;
                        try (InputStream in = c.getInputStream(); OutputStream os = new FileOutputStream(outFile)) {
                            byte[] buf = new byte[65536];
                            int n;
                            while ((n = in.read(buf)) > 0) {
                                saved += n;
                                if (saved > max) throw new java.io.IOException("hasil terlalu besar");
                                os.write(buf, 0, n);
                            }
                        } catch (Exception e) {
                            outFile.delete();
                            throw e;
                        }
                        body = "__FILE__" + new JSONObject().put("file", "out/" + fn).put("type", ct.isEmpty() ? "video/mp4" : ct).put("size", saved).toString();
                    } else {
                        InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
                        body = readAll(in);
                    }
                } catch (SocketTimeoutException e) {
                    status = 0; body = "timeout";
                } catch (Exception e) {
                    status = 0; body = "error: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage());
                } finally {
                    if (c != null) c.disconnect();
                    runOnUiThread(() -> MainActivity.this.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON));
                }
                final String js = "window.__nativeHttpDone&&window.__nativeHttpDone(" + JSONObject.quote(id) + "," + status + "," + JSONObject.quote(body) + ")";
                runOnUiThread(() -> { if (webView != null) webView.evaluateJavascript(js, null); });
            }).start();
        }

        /** Unggah foto (base64 JPEG) ke layanan hosting gambar agar punya URL publik untuk API maker. */
        private volatile int uploadOffset = 0;
        /** Geser urutan layanan hosting foto (dipakai saat API tidak bisa mengambil foto dari host sebelumnya). */
        @JavascriptInterface public void setUploadOffset(int n) { uploadOffset = Math.max(0, n); }

        @JavascriptInterface public void upload(String b64, String fileName, String mime, String callbackId) {
            final String id = callbackId == null ? "" : callbackId.replaceAll("[^A-Za-z0-9_]", "");
            new Thread(() -> {
                int status = 0;
                String body = "";
                try {
                    byte[] data = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
                    if (data.length == 0 || data.length > 8 * 1024 * 1024) throw new java.io.IOException("ukuran foto tidak valid");
                    String name = (fileName == null || fileName.isEmpty()) ? "photo.jpg" : fileName.replaceAll("[^A-Za-z0-9._-]", "_");
                    String type = (mime == null || mime.isEmpty()) ? "image/jpeg" : mime;
                    String[][] hosts = {
                        { "https://catbox.moe/user/api.php", "fileToUpload", "reqtype=fileupload" },
                        { "https://litterbox.catbox.moe/resources/internals/api.php", "fileToUpload", "reqtype=fileupload&time=72h" },
                        { "https://uguu.se/upload?output=text", "files[]", "" },
                        { "https://tmpfiles.org/api/v1/upload", "file", "" }
                    };
                    String lastErr = "upload gagal";
                    for (int hk = 0; hk < hosts.length; hk++) {
                        String[] h = hosts[(hk + uploadOffset) % hosts.length];
                        try {
                            String res = postMultipart(h[0], h[1], h[2], name, type, data).trim();
                            if (res.startsWith("{")) { // tmpfiles.org membalas JSON; ubah ke link unduh langsung
                                java.util.regex.Matcher mt = java.util.regex.Pattern.compile("\"url\"\\s*:\\s*\"([^\"]+)\"").matcher(res);
                                if (mt.find()) res = mt.group(1).replace("\\/", "/").replace("http://", "https://").replace("tmpfiles.org/", "tmpfiles.org/dl/");
                            }
                            if (res.startsWith("https://")) { status = 200; body = res.split("\\s+")[0]; break; }
                            lastErr = "respons tidak valid";
                        } catch (Exception e) {
                            lastErr = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage());
                        }
                    }
                    if (status != 200) { status = 0; body = "error: " + lastErr; }
                } catch (Exception e) {
                    status = 0; body = "error: " + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " - " + e.getMessage());
                }
                final int st = status; final String js = "window.__nativeHttpDone&&window.__nativeHttpDone(" + JSONObject.quote(id) + "," + st + "," + JSONObject.quote(body) + ")";
                runOnUiThread(() -> { if (webView != null) webView.evaluateJavascript(js, null); });
            }).start();
        }
    }

    private static String postMultipart(String endpoint, String fileField, String extraQuery, String fileName, String mime, byte[] data) throws java.io.IOException {
        String boundary = "----alvyron" + System.currentTimeMillis();
        HttpURLConnection c = (HttpURLConnection) new URL(endpoint).openConnection();
        try {
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setConnectTimeout(12000);
            c.setReadTimeout(40000);
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36");
            c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            try (java.io.OutputStream os = c.getOutputStream()) {
                String crlf = "\r\n";
                if (extraQuery != null && !extraQuery.isEmpty()) {
                    for (String kv : extraQuery.split("&")) {
                        String[] p = kv.split("=", 2);
                        os.write(("--" + boundary + crlf + "Content-Disposition: form-data; name=\"" + p[0] + "\"" + crlf + crlf + (p.length > 1 ? p[1] : "") + crlf).getBytes(StandardCharsets.UTF_8));
                    }
                }
                os.write(("--" + boundary + crlf + "Content-Disposition: form-data; name=\"" + fileField + "\"; filename=\"" + fileName + "\"" + crlf + "Content-Type: " + mime + crlf + crlf).getBytes(StandardCharsets.UTF_8));
                os.write(data);
                os.write((crlf + "--" + boundary + "--" + crlf).getBytes(StandardCharsets.UTF_8));
            }
            int code = c.getResponseCode();
            String res = readAll(code >= 400 ? c.getErrorStream() : c.getInputStream());
            if (code >= 400) throw new java.io.IOException("HTTP " + code);
            return res;
        } finally {
            c.disconnect();
        }
    }

    private static String readAll(InputStream in) throws java.io.IOException {
        if (in == null) return "";
        try (InputStream is = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n, total = 0;
            while ((n = is.read(buf)) > 0 && total < 2_000_000) { out.write(buf, 0, n); total += n; }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    // ---- Jaga halaman tetap hidup saat keluar-masuk aplikasi ----
    @Override protected void onStop() {
        super.onStop();
        leftAt = SystemClock.elapsedRealtime();
    }

    @Override protected void onStart() {
        super.onStart();
        if (leftAt > 0 && webView != null) {
            long away = SystemClock.elapsedRealtime() - leftAt;
            if (away > RELOAD_AFTER_MS) {
                // Terlalu lama ditinggal -> muat ulang dari awal
                webView.loadUrl(APP_URL);
                webView.clearHistory();
            }
            // Kurang dari batas -> tidak ada yang dilakukan, halaman tetap seperti terakhir dilihat
        }
        leftAt = 0;
        syncMusicNotification(300);
    }

    /** Kirim ulang status musik ke notifikasi (mis. setelah aplikasi dibuka lagi). */
    private void syncMusicNotification(long delayMs) {
        if (webView == null) return;
        webView.postDelayed(() -> {
            if (webView != null) webView.evaluateJavascript("window.__mediaReport&&window.__mediaReport(true)", null);
        }, delayMs);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 7316) syncMusicNotification(300);
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            // Jangan finish() supaya halaman tidak hilang; cukup kirim aplikasi ke latar belakang
            moveTaskToBack(true);
        }
    }

    @Override protected void onDestroy() {
        if (!isChangingConfigurations()) {
            try { stopService(new Intent(this, MusicForegroundService.class)); } catch (Exception ignored) {}
        }
        if (downloadReceiver != null) { try { unregisterReceiver(downloadReceiver); } catch (Exception ignored) {} downloadReceiver = null; }
        if (musicReceiver != null) { try { unregisterReceiver(musicReceiver); } catch (Exception ignored) {} musicReceiver = null; }
        if (webView != null) { webView.stopLoading(); webView.destroy(); webView = null; }
        super.onDestroy();
    }

    public boolean isBiometricAvailable() {
        BiometricManager bm = BiometricManager.from(this);
        int can = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.BIOMETRIC_WEAK);
        return can == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void promptOwnerBiometric() {
        runOnUiThread(() -> {
            if (!isBiometricAvailable()) {
                if (webView != null) {
                    webView.evaluateJavascript("window.__onOwnerBiometricResult && window.__onOwnerBiometricResult(false, 'Sidik jari tidak tersedia di perangkat ini.');", null);
                }
                return;
            }
            Executor executor = ContextCompat.getMainExecutor(this);
            BiometricPrompt prompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                    if (webView != null) {
                        webView.evaluateJavascript("window.__onOwnerBiometricResult && window.__onOwnerBiometricResult(true, 'OK');", null);
                    }
                }
                @Override
                public void onAuthenticationError(int errorCode, CharSequence errString) {
                    String msg = errString != null ? errString.toString().replace("'", "\\'") : "Autentikasi dibatalkan.";
                    if (webView != null) {
                        webView.evaluateJavascript("window.__onOwnerBiometricResult && window.__onOwnerBiometricResult(false, '" + msg + "');", null);
                    }
                }
                @Override
                public void onAuthenticationFailed() {
                    if (webView != null) {
                        webView.evaluateJavascript("window.__onOwnerBiometricResult && window.__onOwnerBiometricResult(false, 'Sidik jari tidak cocok.');", null);
                    }
                }
            });
            BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Verifikasi Owner")
                .setSubtitle("Gunakan sidik jari untuk membuka pengaturan token build")
                .setNegativeButtonText("Pakai PIN")
                .build();
            prompt.authenticate(info);
        });
    }

}
