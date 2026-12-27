package com.ytmusic.base.ui.screens.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ytmusic.base.core.model.DetailPageData
import com.ytmusic.base.core.model.MediaItemSummary
import com.ytmusic.base.core.model.Song
import com.ytmusic.base.data.innertube.YtMusicRepository
import com.ytmusic.base.data.local.LibraryRepository
import com.ytmusic.base.ui.components.ArtworkImage
import com.ytmusic.base.ui.components.ErrorState
import com.ytmusic.base.ui.components.LoadingState
import com.ytmusic.base.ui.components.MediaCard
import com.ytmusic.base.ui.components.SectionHeader
import com.ytmusic.base.ui.components.SongRow
import com.ytmusic.base.ui.theme.AccentPrimary
import com.ytmusic.base.ui.theme.TextSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailUiState(
    val isLoading: Boolean = true,
    val data: DetailPageData? = null,
    val error: String? = null,
    val isLocalPlaylist: Boolean = false,
    val localPlaylistId: Long? = null
)

class DetailViewModel(
    private val ytMusicRepository: YtMusicRepository,
    private val libraryRepository: LibraryRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    fun loadOnline(browseId: String, fallbackTitle: String) {
        viewModelScope.launch {
            _uiState.update { DetailUiState(isLoading = true) }
            ytMusicRepository.getDetailPage(browseId)
                .onSuccess { detail ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            data = detail.copy(title = detail.title.ifBlank { fallbackTitle })
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isLoading = false, error = err.message ?: "Gagal memuat detail")
                    }
                }
        }
    }

    fun loadLocalPlaylist(playlistId: Long) {
        viewModelScope.launch {
            combine(
                libraryRepository.observePlaylist(playlistId),
                libraryRepository.observePlaylistSongs(playlistId)
            ) { playlist, songs ->
                playlist to songs
            }.collect { (playlist, songs) ->
                if (playlist == null) {
                    _uiState.update { DetailUiState(isLoading = false, error = "Playlist tidak ditemukan") }
                } else {
                    _uiState.update {
                        DetailUiState(
                            isLoading = false,
                            isLocalPlaylist = true,
                            localPlaylistId = playlistId,
                            data = DetailPageData(
                                id = "local_$playlistId",
                                title = playlist.name,
                                subtitle = "Playlist Lokal • ${songs.size} lagu",
                                description = playlist.description.ifBlank { null },
                                thumbnailUrl = songs.firstOrNull()?.thumbnailUrl,
                                tracks = songs
                            )
                        )
                    }
                }
            }
        }
    }

    fun removeFromLocalPlaylist(songId: String) {
        val pid = _uiState.value.localPlaylistId ?: return
        viewModelScope.launch { libraryRepository.removeSongFromPlaylist(pid, songId) }
    }

    fun deleteLocalPlaylist(onDeleted: () -> Unit) {
        val pid = _uiState.value.localPlaylistId ?: return
        viewModelScope.launch {
            libraryRepository.deletePlaylist(pid)
            onDeleted()
        }
    }
}

@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    browseId: String?,
    fallbackTitle: String,
    localPlaylistId: Long?,
    currentSongId: String?,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onPlaySongs: (songs: List<Song>, startSong: Song) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onOpenDetail: (browseId: String, title: String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(browseId, localPlaylistId) {
        when {
            localPlaylistId != null -> viewModel.loadLocalPlaylist(localPlaylistId)
            browseId != null -> viewModel.loadOnline(browseId, fallbackTitle)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
            }
            Text(
                text = state.data?.title ?: fallbackTitle,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (state.isLocalPlaylist) {
                IconButton(onClick = { viewModel.deleteLocalPlaylist(onBack) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus playlist", tint = AccentPrimary)
                }
            }
        }

        when {
            state.isLoading -> LoadingState()
            state.error != null -> ErrorState(
                message = state.error.orEmpty(),
                onRetry = {
                    if (localPlaylistId != null) viewModel.loadLocalPlaylist(localPlaylistId)
                    else if (browseId != null) viewModel.loadOnline(browseId, fallbackTitle)
                }
            )
            state.data != null -> {
                val data = state.data!!
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ArtworkImage(
                                url = data.thumbnailUrl,
                                contentDescription = data.title,
                                shape = if (data.isArtist) CircleShape else RoundedCornerShape(16.dp),
                                modifier = Modifier.size(180.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = data.title,
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (data.subtitle.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = data.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            if (data.tracks.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Button(
                                        onClick = { onPlaySongs(data.tracks, data.tracks.first()) },
                                        colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary)
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Putar Semua")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val shuffled = data.tracks.shuffled()
                                            onPlaySongs(shuffled, shuffled.first())
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Shuffle, null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Acak")
                                    }
                                }
                            }
                        }
                    }

                    items(data.tracks, key = { it.id }) { song ->
                        SongRow(
                            song = song,
                            isCurrent = song.id == currentSongId,
                            isFavorite = song.id in favoriteIds,
                            onClick = { onPlaySongs(data.tracks, song) },
                            onToggleFavorite = { onToggleFavorite(song) },
                            onPlayNext = { onPlayNext(song) },
                            onAddToQueue = { onAddToQueue(song) },
                            onAddToPlaylist = { onAddToPlaylist(song) },
                            onRemove = if (state.isLocalPlaylist) {
                                { viewModel.removeFromLocalPlaylist(song.id) }
                            } else null
                        )
                    }

                    items(data.sections, key = { it.title }) { section ->
                        Spacer(modifier = Modifier.height(12.dp))
                        SectionHeader(title = section.title)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(section.items, key = { "${it::class.simpleName}_${it.id}" }) { item ->
                                MediaCard(
                                    item = item,
                                    onClick = {
                                        when (item) {
                                            is MediaItemSummary.SongItem -> onPlaySongs(listOf(item.song), item.song)
                                            else -> onOpenDetail(item.id, item.title)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
