package com.alvyron.tools;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.Base64;
import android.view.WindowManager;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;
import java.util.zip.*;

/** Build APK native: unggah ZIP ke GitHub, jalankan Actions, unduh hasilnya. */
public class BuildActivity extends Activity {
    private static final int PICK_ZIP = 7401;
    private EditText token, repo;
    private CheckBox release;
    private Button start;
    private TextView log;
    private Uri zip;
    private BuildBridge bridge;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout box = Ui.page(this, "Build APK");
        token = field(box, "Token GitHub");
        token.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        repo = field(box, "Repository (nama-akun/nama-repo)");
        repo.setText(getPreferences(MODE_PRIVATE).getString("repo", ""));
        Ui.button(box, "Pilih ZIP proyek Android", () -> startActivityForResult(
                new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), PICK_ZIP));
        release = new CheckBox(this);
        release.setText("Release (tanpa centang = Debug)");
        box.addView(release);
        start = Ui.button(box, "Upload & Build", this::begin);
        Ui.button(box, "Instal / Simpan hasil", () -> bridge.popup());
        log = new TextView(this);
        log.setTextIsSelectable(true);
        box.addView(log);
        bridge = new BuildBridge(this);
        bridge.listener = event -> {
            say(event.startsWith("bldDownload") ? "Mengunduh: " + event.replaceAll("\\D", "") + "%"
                    : event.startsWith("bldReady") ? "APK siap." : event);
            if (!event.startsWith("bldDownload")) done();
        };
    }

    private EditText field(LinearLayout box, String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        box.addView(e);
        return e;
    }

    private void say(String s) {
        runOnUiThread(() -> log.append(s + "\n"));
    }

    private void done() {
        runOnUiThread(() -> {
            start.setEnabled(true);
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        });
    }

    private void begin() {
        String t = token.getText().toString().trim(), r = repo.getText().toString().trim();
        if (t.isEmpty() || !r.matches("[\\w.-]+/[\\w.-]+") || zip == null) {
            log.setText("Isi token, repository, dan pilih ZIP dulu.\n");
            return;
        }
        getPreferences(MODE_PRIVATE).edit().putString("repo", r).apply();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        start.setEnabled(false);
        log.setText("");
        String type = release.isChecked() ? "release" : "debug";
        new Thread(() -> {
            try {
                build(t, "https://api.github.com/repos/" + r, type);
            } catch (Exception e) {
                say("Gagal: " + e.getMessage());
                done();
            }
        }).start();
    }

    private String call(String t, String method, String url, JSONObject body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod(method);
        c.setRequestProperty("Authorization", "Bearer " + t);
        c.setRequestProperty("Accept", "application/vnd.github+json");
        if (body != null) {
            c.setDoOutput(true);
            try (OutputStream o = c.getOutputStream()) { o.write(body.toString().getBytes("UTF-8")); }
        }
        int code = c.getResponseCode();
        InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
        String text = in == null ? "" : new String(read(in), "UTF-8");
        if (code >= 400) throw new IOException(code + " " + text);
        return text;
    }

    private JSONObject api(String t, String method, String url, JSONObject body) throws Exception {
        return new JSONObject(call(t, method, url, body));
    }

    private static byte[] read(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        return out.toByteArray();
    }

    private static JSONObject json(Object... kv) throws JSONException {
        JSONObject o = new JSONObject();
        for (int i = 0; i < kv.length; i += 2) o.put((String) kv[i], kv[i + 1]);
        return o;
    }

    private static boolean skip(String p) {
        return p.matches("(.*/)?(\\.git|\\.github|\\.gradle|node_modules|__MACOSX)/.*")
                || p.matches("([^/]+/)?build/.*") || p.matches("(.*/)?local\\.properties");
    }

    private void build(String t, String base, String type) throws Exception {
        String main = api(t, "GET", base, null).getString("default_branch");

        // Cari folder akar proyek (settings.gradle paling dangkal)
        String root = null;
        try (ZipInputStream z = new ZipInputStream(getContentResolver().openInputStream(zip))) {
            ZipEntry e;
            while ((e = z.getNextEntry()) != null) {
                String n = e.getName();
                if (!n.matches("(.*/)?settings\\.gradle(\\.kts)?")) continue;
                String dir = n.substring(0, n.lastIndexOf('/') + 1);
                if (root == null || dir.length() < root.length()) root = dir;
            }
        }
        if (root == null) throw new IOException("ZIP harus berisi proyek Android (settings.gradle).");

        JSONArray tree = new JSONArray();
        try (ZipInputStream z = new ZipInputStream(getContentResolver().openInputStream(zip))) {
            ZipEntry e;
            while ((e = z.getNextEntry()) != null) {
                if (e.isDirectory() || !e.getName().startsWith(root)) continue;
                String path = e.getName().substring(root.length());
                if (skip(path)) continue;
                String data = Base64.encodeToString(read(z), Base64.NO_WRAP);
                String sha = api(t, "POST", base + "/git/blobs",
                        json("content", data, "encoding", "base64")).getString("sha");
                tree.put(json("path", path, "mode", "100644", "type", "blob", "sha", sha));
                if (tree.length() % 5 == 1) say("Mengunggah file ke-" + tree.length());
            }
        }

        String treeSha = api(t, "POST", base + "/git/trees", json("tree", tree)).getString("sha");
        String commit = api(t, "POST", base + "/git/commits",
                json("message", "ALVYRON build", "tree", treeSha, "parents", new JSONArray())).getString("sha");
        String branch = "alvyron-build-" + System.currentTimeMillis();
        api(t, "POST", base + "/git/refs", json("ref", "refs/heads/" + branch, "sha", commit));

        // Pasang atau perbarui workflow
        String file = base + "/contents/.github/workflows/build-apk.yml";
        String yml;
        try (InputStream in = getAssets().open("build-apk.yml")) {
            yml = Base64.encodeToString(read(in), Base64.NO_WRAP);
        }
        JSONObject put = json("message", "Workflow ALVYRON", "content", yml, "branch", main);
        String old = "";
        try {
            JSONObject cur = api(t, "GET", file + "?ref=" + Uri.encode(main), null);
            old = cur.getString("content").replaceAll("\\s", "");
            put.put("sha", cur.getString("sha"));
        } catch (IOException e) {
            if (!e.getMessage().startsWith("404")) throw e;
        }
        if (!old.equals(yml)) api(t, "PUT", file, put);

        String wf = base + "/actions/workflows/build-apk.yml";
        for (int i = 1; ; i++) {
            try {
                call(t, "POST", wf + "/dispatches", json("ref", main,
                        "inputs", json("build_branch", branch, "build_type", type)));
                break;
            } catch (IOException e) {
                if (i >= 6) throw e;
                Thread.sleep(5000);
            }
        }

        say("Build berjalan di GitHub...");
        long deadline = System.currentTimeMillis() + 35 * 60 * 1000;
        while (System.currentTimeMillis() < deadline) {
            Thread.sleep(8000);
            JSONArray runs = api(t, "GET", wf + "/runs?event=workflow_dispatch&per_page=20", null)
                    .getJSONArray("workflow_runs");
            for (int i = 0; i < runs.length(); i++) {
                JSONObject run = runs.getJSONObject(i);
                if (!run.optString("display_title").equals("ALVYRON " + branch)
                        || !run.optString("status").equals("completed")) continue;
                if (!run.optString("conclusion").equals("success"))
                    throw new IOException("Build gagal: " + run.getString("html_url"));
                JSONArray files = api(t, "GET", base + "/actions/runs/" + run.getLong("id") + "/artifacts", null)
                        .getJSONArray("artifacts");
                bridge.download(t, files.getJSONObject(0).getString("archive_download_url"));
                return;
            }
        }
        throw new IOException("Waktu tunggu habis. Cek tab Actions di GitHub.");
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == BuildBridge.SAVE_REQUEST) bridge.onSaveResult(result, data);
        else if (request == PICK_ZIP && result == RESULT_OK && data != null) {
            zip = data.getData();
            say("ZIP dipilih.");
        }
    }

    @Override protected void onDestroy() {
        bridge.close();
        super.onDestroy();
    }
}
