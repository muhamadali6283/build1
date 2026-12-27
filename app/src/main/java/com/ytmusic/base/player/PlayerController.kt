package com.ytmusic.base.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.ytmusic.base.core.model.LyricsData
import com.ytmusic.base.core.model.PlaybackUiState
import com.ytmusic.base.core.model.RepeatModeState
import com.ytmusic.base.core.model.Song
import com.ytmusic.base.data.innertube.YtMusicRepository
import com.ytmusic.base.data.local.LibraryRepository
import com.ytmusic.base.player.PlaybackService.Companion.toMediaItem
import com.ytmusic.base.player.PlaybackService.Companion.toSong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * UI-friendly controller wrapping Media3's MediaController.
 * Exposes reactive [uiState] and [lyricsState], manages queue mutations,
 * records playback history, and auto-loads Up Next / Radio suggestions.
 */
class PlayerController(
    private val context: Context,
    private val ytMusicRepository: YtMusicRepository,
    private val libraryRepository: LibraryRepository,
    private val streamResolver: StreamResolver
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var lyricsJob: Job? = null
    private var radioJob: Job? = null
    private var lastLoadedLyricsSongId: String? = null
    private var lastLyricsBrowseId: String? = null
    private var retriedSongId: String? = null

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    private val _lyrics = MutableStateFlow<LyricsUiState>(LyricsUiState.Idle)
    val lyrics: StateFlow<LyricsUiState> = _lyrics.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val song = mediaItem?.toSong() ?: return
            scope.launch { libraryRepository.recordPlay(song) }
            loadLyricsIfNeeded(song)
        }

        override fun onPlayerError(error: PlaybackException) {
            val currentId = controller?.currentMediaItem?.mediaId
            if (currentId != null) {
                streamResolver.invalidate(currentId)
            }
            // URL kedaluwarsa/ditolak: ambil URL baru dan coba sekali lagi.
            if (currentId != null && currentId != retriedSongId) {
                retriedSongId = currentId
                controller?.prepare()
                return
            }
            _uiState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Gagal memutar lagu ini (${error.errorCodeName}). Coba lagi."
                )
            }
        }
    }

    fun connect() {
        if (controller != null) return
        scope.launch {
            runCatching {
                val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
                MediaController.Builder(context, token).buildAsync().await()
            }.onSuccess { mediaController ->
                controller = mediaController
                mediaController.addListener(listener)
                syncFromPlayer(mediaController)
                startProgressLoop()
            }
        }
    }

    fun disconnect() {
        progressJob?.cancel()
        controller?.removeListener(listener)
        controller?.release()
        controller = null
    }

    fun playSong(song: Song, queue: List<Song>? = null, startRadioIfSingle: Boolean = true) {
        val player = controller ?: return
        val effectiveQueue = if (!queue.isNullOrEmpty()) queue else listOf(song)
        val startIndex = effectiveQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)

        retriedSongId = null
        _uiState.update { it.copy(errorMessage = null) }
        player.setMediaItems(effectiveQueue.map { it.toMediaItem() }, startIndex, 0L)
        player.prepare()
        player.play()

        scope.launch { libraryRepository.recordPlay(song) }
        loadLyricsIfNeeded(song, force = true)

        if (startRadioIfSingle && effectiveQueue.size == 1) {
            fetchAndAppendRadio(song.id)
        }
    }

    fun addToQueue(song: Song) {
        val player = controller ?: return
        if (player.mediaItemCount == 0) {
            playSong(song)
        } else {
            player.addMediaItem(song.toMediaItem())
            syncFromPlayer(player)
        }
    }

    fun playNext(song: Song) {
        val player = controller ?: return
        if (player.mediaItemCount == 0) {
            playSong(song)
        } else {
            val insertAt = (player.currentMediaItemIndex + 1).coerceAtMost(player.mediaItemCount)
            player.addMediaItem(insertAt, song.toMediaItem())
            syncFromPlayer(player)
        }
    }

    fun removeFromQueue(index: Int) {
        val player = controller ?: return
        if (index in 0 until player.mediaItemCount) {
            player.removeMediaItem(index)
            syncFromPlayer(player)
        }
    }

    fun skipToQueueIndex(index: Int) {
        val player = controller ?: return
        if (index in 0 until player.mediaItemCount) {
            player.seekToDefaultPosition(index)
            player.play()
        }
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
        }
    }

    fun skipNext() {
        controller?.let { if (it.hasNextMediaItem()) it.seekToNextMediaItem() }
    }

    fun skipPrevious() {
        controller?.let {
            if (it.currentPosition > 3_000L || !it.hasPreviousMediaItem()) {
                it.seekTo(0L)
            } else {
                it.seekToPreviousMediaItem()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        _uiState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cycleRepeatMode() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun refreshLyrics() {
        val current = _uiState.value.currentSong ?: return
        loadLyricsIfNeeded(current, force = true)
    }

    fun loadRadioForCurrent() {
        val current = _uiState.value.currentSong ?: return
        fetchAndAppendRadio(current.id)
    }

    private fun fetchAndAppendRadio(videoId: String) {
        radioJob?.cancel()
        radioJob = scope.launch {
            ytMusicRepository.getWatchNext(videoId).onSuccess { watchNext ->
                lastLyricsBrowseId = watchNext.lyricsBrowseId
                val player = controller ?: return@onSuccess
                val existingIds = (0 until player.mediaItemCount)
                    .map { player.getMediaItemAt(it).mediaId }
                    .toSet()
                val newSongs = watchNext.songs.filterNot { it.id in existingIds }
                if (newSongs.isNotEmpty()) {
                    player.addMediaItems(newSongs.map { it.toMediaItem() })
                    syncFromPlayer(player)
                }
            }
        }
    }

    private fun loadLyricsIfNeeded(song: Song, force: Boolean = false) {
        if (!force && song.id == lastLoadedLyricsSongId) return
        lastLoadedLyricsSongId = song.id
        lyricsJob?.cancel()
        _lyrics.value = LyricsUiState.Loading
        lyricsJob = scope.launch {
            ytMusicRepository.getLyrics(song, lyricsBrowseId = lastLyricsBrowseId)
                .onSuccess { data ->
                    _lyrics.value = if (data != null && data.lines.isNotEmpty()) {
                        LyricsUiState.Loaded(data)
                    } else {
                        LyricsUiState.Empty
                    }
                }
                .onFailure {
                    _lyrics.value = LyricsUiState.Empty
                }
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = controller
                if (player != null) {
                    _uiState.update {
                        it.copy(
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                            durationMs = player.duration.coerceAtLeast(0L)
                        )
                    }
                }
                delay(400L)
            }
        }
    }

    private fun syncFromPlayer(player: Player) {
        val queue = (0 until player.mediaItemCount).map { idx -> player.getMediaItemAt(idx).toSong() }
        val currentIdx = player.currentMediaItemIndex.takeIf { it in queue.indices } ?: -1
        val currentSong = queue.getOrNull(currentIdx)
        val repeat = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
            else -> RepeatModeState.OFF
        }
        _uiState.update {
            it.copy(
                currentSong = currentSong,
                queue = queue,
                currentIndex = currentIdx,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.coerceAtLeast(0L),
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = repeat
            )
        }
    }
}

sealed interface LyricsUiState {
    data object Idle : LyricsUiState
    data object Loading : LyricsUiState
    data object Empty : LyricsUiState
    data class Loaded(val data: LyricsData) : LyricsUiState
}
