package com.alvyron.tools;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Base64;
import androidx.core.app.NotificationCompat;
import androidx.media.app.NotificationCompat.MediaStyle;
import android.support.v4.media.MediaMetadataCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class MusicForegroundService extends Service {
    public static final String ACTION_PLAY = "com.alvyron.tools.MUSIC_PLAY";
    public static final String ACTION_PAUSE = "com.alvyron.tools.MUSIC_PAUSE";
    public static final String ACTION_TOGGLE = "com.alvyron.tools.MUSIC_TOGGLE";
    /** Dari JavaScript: perbarui status, judul, album, cover, durasi, dan posisi lagu yang sedang aktif. */
    public static final String ACTION_UPDATE = "com.alvyron.tools.MUSIC_UPDATE";
    /** Dari tombol X di notifikasi: jeda musik di halaman lalu hilangkan notifikasi. */
    public static final String ACTION_CLOSE = "com.alvyron.tools.MUSIC_CLOSE";
    /** Dari seekbar notifikasi: geser posisi lagu di halaman. */
    public static final String ACTION_SEEK = "com.alvyron.tools.MUSIC_SEEK";
    public static final String ACTION_FROM_NOTIFICATION = "com.alvyron.tools.MUSIC_NOTIFICATION_ACTION";
    private static final String CHANNEL = "alvyron_music_playback";
    private static final int NOTIFICATION_ID = 7315;

    /** Diisi MusicBridge.setArt() sebelum ACTION_UPDATE dikirim: URL gambar atau data:image/...;base64. */
    static volatile String pendingArtKey = "";
    static volatile String pendingArtSrc = "";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private MediaSessionCompat session;
    private boolean playing = false;
    private String title = "ALVYRON TOOLS";
    private String artist = "Musik";
    private String album = "";
    private String artKey = "";
    private Bitmap art;
    private Bitmap fallbackArt;
    private long durationMs = 0;
    private long basePos = 0;
    private long baseTime = 0;

    /** Untuk Android 12 ke bawah: perbarui bar progres notifikasi tiap detik supaya terus berjalan. */
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (playing && durationMs > 0 && Build.VERSION.SDK_INT < 33) {
                notifyNow();
                handler.postDelayed(this, 1000);
            }
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        session = new MediaSessionCompat(this, "ALVYRONMusic");
        session.setFlags(MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS | MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS);
        session.setCallback(new MediaSessionCompat.Callback() {
            @Override public void onPlay() { sendAction(ACTION_PLAY); }
            @Override public void onPause() { sendAction(ACTION_PAUSE); }
            @Override public void onStop() { sendAction(ACTION_PAUSE); }
            @Override public void onSeekTo(long pos) {
                basePos = Math.max(0, pos);
                baseTime = SystemClock.elapsedRealtime();
                broadcastToPage(ACTION_SEEK, basePos);
                updateSession();
                notifyNow();
                scheduleTick();
            }
        });
        session.setActive(true);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (action == null) { stopSelf(); return START_NOT_STICKY; }

        if (ACTION_UPDATE.equals(action)) {
            playing = intent.getBooleanExtra("playing", false);
            String t = intent.getStringExtra("title");
            String a = intent.getStringExtra("artist");
            String al = intent.getStringExtra("album");
            if (t != null && !t.isEmpty()) title = t;
            if (a != null && !a.isEmpty()) artist = a;
            album = al == null ? "" : al;
            durationMs = Math.max(0, intent.getLongExtra("duration", 0));
            basePos = Math.max(0, intent.getLongExtra("position", 0));
            baseTime = SystemClock.elapsedRealtime();
            String k = intent.getStringExtra("artKey");
            if (k == null) k = "";
            if (!k.equals(artKey)) { artKey = k; art = null; loadArt(k); }
        } else if (ACTION_PLAY.equals(action)) { rebase(); playing = true; }
        else if (ACTION_PAUSE.equals(action)) { rebase(); playing = false; }
        else if (ACTION_TOGGLE.equals(action)) { rebase(); playing = !playing; }

        // Wajib dipanggil cepat setelah startForegroundService().
        startForeground(NOTIFICATION_ID, buildNotification());

        if (ACTION_CLOSE.equals(action)) {
            broadcastToPage(ACTION_PAUSE, -1);
            shutdown();
            return START_NOT_STICKY;
        }
        if (ACTION_PLAY.equals(action) || ACTION_PAUSE.equals(action) || ACTION_TOGGLE.equals(action)) {
            broadcastToPage(playing ? ACTION_PLAY : ACTION_PAUSE, -1);
        }
        updateSession();
        if (!playing) {
            // Saat dijeda notifikasi tetap ada tapi bisa digeser/dihapus.
            stopForeground(false);
        }
        notifyNow();
        scheduleTick();
        return START_NOT_STICKY;
    }

    private long currentPos() {
        long p = basePos;
        if (playing) p += SystemClock.elapsedRealtime() - baseTime;
        if (durationMs > 0) p = Math.min(p, durationMs);
        return Math.max(0, p);
    }

    /** Simpan posisi saat ini sebagai titik acuan sebelum status play/pause berubah. */
    private void rebase() {
        basePos = currentPos();
        baseTime = SystemClock.elapsedRealtime();
    }

    private void scheduleTick() {
        handler.removeCallbacks(ticker);
        if (playing && durationMs > 0 && Build.VERSION.SDK_INT < 33) handler.postDelayed(ticker, 1000);
    }

    private void notifyNow() {
        try { ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(NOTIFICATION_ID, buildNotification()); }
        catch (Exception ignored) {}
    }

    private void broadcastToPage(String action, long pos) {
        Intent broadcast = new Intent(ACTION_FROM_NOTIFICATION);
        broadcast.setPackage(getPackageName());
        broadcast.putExtra("action", action);
        broadcast.putExtra("pos", pos);
        sendBroadcast(broadcast);
    }

    private void sendAction(String action) {
        rebase();
        playing = ACTION_PLAY.equals(action);
        broadcastToPage(action, -1);
        updateSession();
        notifyNow();
        scheduleTick();
    }

    private void shutdown() {
        handler.removeCallbacks(ticker);
        stopForeground(true);
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).cancel(NOTIFICATION_ID);
        stopSelf();
    }

    /** Ambil gambar cover (URL atau data URL) di thread terpisah, lalu pasang ke notifikasi. */
    private void loadArt(final String key) {
        final String src = pendingArtSrc;
        if (key.isEmpty() || !key.equals(pendingArtKey) || src == null || src.isEmpty()) return;
        new Thread(() -> {
            Bitmap bmp = null;
            try {
                byte[] data = null;
                if (src.startsWith("data:")) {
                    int comma = src.indexOf(',');
                    if (comma > 0) data = Base64.decode(src.substring(comma + 1), Base64.DEFAULT);
                } else if (src.startsWith("http")) {
                    HttpURLConnection con = (HttpURLConnection) new URL(src).openConnection();
                    con.setConnectTimeout(8000);
                    con.setReadTimeout(10000);
                    con.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
                    try (InputStream in = con.getInputStream()) {
                        ByteArrayOutputStream bos = new ByteArrayOutputStream();
                        byte[] buf = new byte[8192];
                        int n, total = 0;
                        while ((n = in.read(buf)) > 0 && total < 6_000_000) { bos.write(buf, 0, n); total += n; }
                        data = bos.toByteArray();
                    } finally { con.disconnect(); }
                }
                if (data != null && data.length > 0) {
                    Bitmap raw = BitmapFactory.decodeByteArray(data, 0, data.length);
                    if (raw != null) {
                        int max = 512, w = raw.getWidth(), h = raw.getHeight();
                        if (Math.max(w, h) > max) {
                            float s = (float) max / Math.max(w, h);
                            bmp = Bitmap.createScaledBitmap(raw, Math.max(1, Math.round(w * s)), Math.max(1, Math.round(h * s)), true);
                        } else bmp = raw;
                    }
                }
            } catch (Exception ignored) {}
            final Bitmap result = bmp;
            handler.post(() -> {
                if (result != null && key.equals(artKey)) {
                    art = result;
                    updateSession();
                    notifyNow();
                }
            });
        }).start();
    }

    /** Ikon aplikasi dipakai sebagai cover cadangan bila lagu tidak punya gambar. */
    private Bitmap fallback() {
        if (fallbackArt == null) {
            try {
                Drawable d = getPackageManager().getApplicationIcon(getPackageName());
                int s = 256;
                Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(b);
                d.setBounds(0, 0, s, s);
                d.draw(c);
                fallbackArt = b;
            } catch (Exception ignored) {}
        }
        return fallbackArt;
    }

    private void updateSession() {
        if (session == null) return;
        int state = playing ? PlaybackStateCompat.STATE_PLAYING : PlaybackStateCompat.STATE_PAUSED;
        long actions = PlaybackStateCompat.ACTION_PLAY | PlaybackStateCompat.ACTION_PAUSE | PlaybackStateCompat.ACTION_PLAY_PAUSE | PlaybackStateCompat.ACTION_SEEK_TO;
        long pos = durationMs > 0 ? currentPos() : PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN;
        session.setPlaybackState(new PlaybackStateCompat.Builder().setActions(actions)
                .setState(state, pos, playing ? 1f : 0f, SystemClock.elapsedRealtime()).build());
        MediaMetadataCompat.Builder mb = new MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
                .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, album);
        if (durationMs > 0) mb.putLong(MediaMetadataCompat.METADATA_KEY_DURATION, durationMs);
        Bitmap cover = art != null ? art : fallback();
        if (cover != null) {
            mb.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, cover);
            mb.putBitmap(MediaMetadataCompat.METADATA_KEY_ART, cover);
        }
        session.setMetadata(mb.build());
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent content = PendingIntent.getActivity(this, 1, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        PendingIntent toggle = actionPending(ACTION_TOGGLE, 3);
        PendingIntent close = actionPending(ACTION_CLOSE, 4);
        String status = playing ? "Sedang diputar" : "Dijeda";
        NotificationCompat.Builder b = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(playing ? android.R.drawable.ic_media_play : android.R.drawable.ic_media_pause)
                .setContentTitle(title)
                .setContentText(artist)
                .setSubText(album != null && !album.isEmpty() ? album + " • " + status : status)
                .setLargeIcon(art != null ? art : fallback())
                .setContentIntent(content).setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(true).setOngoing(playing)
                .addAction(playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play, playing ? "Pause" : "Play", toggle)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Tutup", close)
                .setStyle(new MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0, 1));
        // Android 13+ menampilkan seekbar dari MediaSession; versi lama memakai bar progres notifikasi.
        if (Build.VERSION.SDK_INT < 33 && durationMs > 0) {
            b.setProgress((int) (durationMs / 1000), (int) (currentPos() / 1000), false);
        }
        return b.build();
    }

    private PendingIntent actionPending(String action, int request) {
        Intent i = new Intent(this, MusicActionReceiver.class).setAction(action);
        return PendingIntent.getBroadcast(this, request, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(CHANNEL, "Pemutar Musik", NotificationManager.IMPORTANCE_LOW);
            c.setDescription("Kontrol musik ALVYRON TOOLS saat berjalan di latar belakang");
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }

    /** Aplikasi dihapus dari Recent/latar belakang: matikan notifikasi dan service. */
    @Override public void onTaskRemoved(Intent rootIntent) {
        shutdown();
        super.onTaskRemoved(rootIntent);
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(ticker);
        try { stopForeground(true); } catch (Exception ignored) {}
        try { ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).cancel(NOTIFICATION_ID); } catch (Exception ignored) {}
        if (session != null) { session.setActive(false); session.release(); session = null; }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
