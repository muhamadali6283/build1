package com.ytmusic.base.ui.screens.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ytmusic.base.core.model.MediaItemSummary
import com.ytmusic.base.core.model.SearchFilter
import com.ytmusic.base.core.model.Song
import com.ytmusic.base.data.innertube.YtMusicRepository
import com.ytmusic.base.data.local.LibraryRepository
import com.ytmusic.base.ui.components.ArtworkImage
import com.ytmusic.base.ui.components.ErrorState
import com.ytmusic.base.ui.components.LoadingState
import com.ytmusic.base.ui.components.SongRow
import com.ytmusic.base.ui.theme.AccentPrimary
import com.ytmusic.base.ui.theme.SurfaceVariantDark
import com.ytmusic.base.ui.theme.TextPrimary
import com.ytmusic.base.ui.theme.TextSecondary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val activeFilter: SearchFilter = SearchFilter.ALL,
    val suggestions: List<String> = emptyList(),
    val results: List<MediaItemSummary> = emptyList(),
    val isLoading: Boolean = false,
    val hasSearched: Boolean = false,
    val error: String? = null
)

class SearchViewModel(
    private val ytMusicRepository: YtMusicRepository,
    private val libraryRepository: LibraryRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    val searchHistory: StateFlow<List<String>> = libraryRepository.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var suggestionJob: Job? = null

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery, hasSearched = false, error = null) }
        suggestionJob?.cancel()
        if (newQuery.isBlank()) {
            _uiState.update { it.copy(suggestions = emptyList(), results = emptyList()) }
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(280L)
            ytMusicRepository.getSearchSuggestions(newQuery)
                .onSuccess { list -> _uiState.update { it.copy(suggestions = list) } }
        }
    }

    fun selectFilter(filter: SearchFilter) {
        _uiState.update { it.copy(activeFilter = filter) }
        val q = _uiState.value.query
        if (q.isNotBlank() && _uiState.value.hasSearched) {
            performSearch(q, filter)
        }
    }

    fun submitSearch(overrideQuery: String? = null) {
        val q = (overrideQuery ?: _uiState.value.query).trim()
        if (q.isBlank()) return
        _uiState.update { it.copy(query = q, suggestions = emptyList()) }
        performSearch(q, _uiState.value.activeFilter)
    }

    private fun performSearch(query: String, filter: SearchFilter) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, hasSearched = true, error = null) }
            libraryRepository.recordSearch(query)
            ytMusicRepository.search(query = query, filter = filter)
                .onSuccess { res ->
                    _uiState.update { it.copy(isLoading = false, results = res.items) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isLoading = false, error = err.message ?: "Gagal mencari di YT Music")
                    }
                }
        }
    }

    fun clearQuery() {
        suggestionJob?.cancel()
        _uiState.update { SearchUiState(activeFilter = it.activeFilter) }
    }

    fun deleteHistoryItem(query: String) {
        viewModelScope.launch { libraryRepository.deleteSearch(query) }
    }

    fun clearHistory() {
        viewModelScope.launch { libraryRepository.clearSearchHistory() }
    }
}

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    currentSongId: String?,
    favoriteIds: Set<String>,
    onPlaySong: (Song) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onOpenDetail: (browseId: String, title: String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.searchHistory.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Cari",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 8.dp)
        )

        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            placeholder = { Text("Lagu, artis, album, playlist...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = viewModel::clearQuery) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hapus")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceVariantDark,
                unfocusedContainerColor = SurfaceVariantDark,
                focusedBorderColor = AccentPrimary,
                unfocusedBorderColor = SurfaceVariantDark
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchFilter.entries) { filter ->
                FilterChip(
                    selected = state.activeFilter == filter,
                    onClick = { viewModel.selectFilter(filter) },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentPrimary,
                        selectedLabelColor = TextPrimary,
                        containerColor = SurfaceVariantDark
                    )
                )
            }
        }

        when {
            state.isLoading -> LoadingState()
            state.error != null -> ErrorState(message = state.error.orEmpty(), onRetry = { viewModel.submitSearch() })
            !state.hasSearched && state.query.isNotBlank() && state.suggestions.isNotEmpty() -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.suggestions) { suggestion ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.submitSearch(suggestion) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Search, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(suggestion, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            !state.hasSearched -> {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (history.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Riwayat Pencarian", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = viewModel::clearHistory) {
                                    Text("Hapus semua", color = AccentPrimary)
                                }
                            }
                        }
                        items(history) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.submitSearch(item) }
                                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.History, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(item, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                IconButton(onClick = { viewModel.deleteHistoryItem(item) }) {
                                    Icon(Icons.Rounded.Close, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            state.results.isEmpty() -> ErrorState(
                message = "Tidak ada hasil untuk \"${state.query}\"",
                onRetry = { viewModel.submitSearch() }
            )
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(state.results, key = { "${it::class.simpleName}_${it.id}" }) { item ->
                        when (item) {
                            is MediaItemSummary.SongItem -> SongRow(
                                song = item.song,
                                isCurrent = item.song.id == currentSongId,
                                isFavorite = item.song.id in favoriteIds,
                                onClick = { onPlaySong(item.song) },
                                onToggleFavorite = { onToggleFavorite(item.song) },
                                onPlayNext = { onPlayNext(item.song) },
                                onAddToQueue = { onAddToQueue(item.song) },
                                onAddToPlaylist = { onAddToPlaylist(item.song) }
                            )
                            is MediaItemSummary.AlbumItem,
                            is MediaItemSummary.ArtistItem,
                            is MediaItemSummary.PlaylistItem -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenDetail(item.id, item.title) }
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ArtworkImage(
                                        url = item.thumbnailUrl,
                                        contentDescription = item.title,
                                        shape = if (item is MediaItemSummary.ArtistItem) CircleShape else RoundedCornerShape(8.dp),
                                        modifier = Modifier.size(52.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
