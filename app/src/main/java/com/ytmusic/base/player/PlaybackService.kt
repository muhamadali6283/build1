package com.ytmusic.base.player

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.ytmusic.base.MainActivity
import com.ytmusic.base.YtMusicApp
import com.ytmusic.base.core.model.Song
import com.ytmusic.base.data.innertube.InnerTubeClientProfile

/**
 * Foreground Media3 MediaSessionService powering background playback,
 * lock-screen/notification controls, audio focus handling, and lazy stream URL resolution.
 */
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val container = (application as YtMusicApp).container
        val streamResolver = container.streamResolver

        val upstreamFactory = OkHttpDataSource.Factory(container.streamHttpClient)
        // Intercept custom `ytmusic://<videoId>` URIs and resolve direct audio URLs only when ExoPlayer reads them.
        val resolvingFactory = ResolvingDataSource.Factory(upstreamFactory) { dataSpec: DataSpec ->
            val uri = dataSpec.uri
            if (uri.scheme == YT_MUSIC_SCHEME) {
                val videoId = uri.host ?: uri.pathSegments.firstOrNull().orEmpty()
                val streamInfo = streamResolver.resolveBlocking(videoId)
                dataSpec.buildUpon()
                    .setUri(Uri.parse(streamInfo.url))
                    .setKey(videoId)
                    // User-Agent harus sama dengan client yang membuat URL, kalau beda bisa 403.
                    .setHttpRequestHeaders(
                        mapOf("User-Agent" to InnerTubeClientProfile.values()
                            .first { it.clientName == streamInfo.clientName }.userAgent)
                    )
                    .build()
            } else {
                dataSpec
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(resolvingFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0 || currentPlayer.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        const val YT_MUSIC_SCHEME = "ytmusic"
        private const val EXTRA_ARTIST_ID = "artist_id"
        private const val EXTRA_ALBUM_ID = "album_id"
        private const val EXTRA_DURATION_TEXT = "duration_text"
        private const val EXTRA_DURATION_SEC = "duration_sec"
        private const val EXTRA_THUMB_URL = "thumb_url"

        fun Song.toMediaItem(): MediaItem {
            val extras = Bundle().apply {
                artistId?.let { putString(EXTRA_ARTIST_ID, it) }
                albumId?.let { putString(EXTRA_ALBUM_ID, it) }
                durationText?.let { putString(EXTRA_DURATION_TEXT, it) }
                durationSeconds?.let { putLong(EXTRA_DURATION_SEC, it) }
                thumbnailUrl?.let { putString(EXTRA_THUMB_URL, it) }
            }
            val metadata = MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(thumbnailUrl?.let(Uri::parse))
                .setExtras(extras)
                .build()

            return MediaItem.Builder()
                .setMediaId(id)
                .setUri(Uri.parse("$YT_MUSIC_SCHEME://$id"))
                .setMediaMetadata(metadata)
                .build()
        }

        fun MediaItem.toSong(): Song {
            val meta = mediaMetadata
            val extras = meta.extras
            return Song(
                id = mediaId,
                title = meta.title?.toString().orEmpty().ifBlank { "Tanpa Judul" },
                artist = meta.artist?.toString().orEmpty().ifBlank { "YouTube Music" },
                artistId = extras?.getString(EXTRA_ARTIST_ID),
                album = meta.albumTitle?.toString(),
                albumId = extras?.getString(EXTRA_ALBUM_ID),
                durationText = extras?.getString(EXTRA_DURATION_TEXT),
                durationSeconds = extras?.takeIf { it.containsKey(EXTRA_DURATION_SEC) }?.getLong(EXTRA_DURATION_SEC),
                thumbnailUrl = extras?.getString(EXTRA_THUMB_URL) ?: meta.artworkUri?.toString()
            )
        }
    }
}
