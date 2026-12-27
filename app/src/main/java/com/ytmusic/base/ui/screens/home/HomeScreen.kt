package com.ytmusic.base.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.ytmusic.base.core.model.HomeSection
import com.ytmusic.base.core.model.MediaItemSummary
import com.ytmusic.base.core.model.MoodChip
import com.ytmusic.base.core.model.Song
import com.ytmusic.base.data.innertube.YtMusicRepository
import com.ytmusic.base.ui.components.ErrorState
import com.ytmusic.base.ui.components.LoadingState
import com.ytmusic.base.ui.components.MediaCard
import com.ytmusic.base.ui.components.SectionHeader
import com.ytmusic.base.ui.theme.AccentPrimary
import com.ytmusic.base.ui.theme.SurfaceVariantDark
import com.ytmusic.base.ui.theme.TextPrimary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val showingCharts: Boolean = false,
    val selectedChipParams: String? = null,
    val chips: List<MoodChip> = emptyList(),
    val sections: List<HomeSection> = emptyList(),
    val error: String? = null
)

class HomeViewModel(
    private val repository: YtMusicRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadHome()
    }

    fun loadHome(params: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, showingCharts = false, selectedChipParams = params) }
            repository.getHomeFeed(params = params)
                .onSuccess { feed ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            chips = if (feed.chips.isNotEmpty()) feed.chips else it.chips,
                            sections = feed.sections
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isLoading = false, error = err.message ?: "Gagal memuat beranda YT Music")
                    }
                }
        }
    }

    fun loadCharts() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, showingCharts = true, selectedChipParams = null) }
            repository.getCharts()
                .onSuccess { feed ->
                    _uiState.update { it.copy(isLoading = false, sections = feed.sections) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isLoading = false, error = err.message ?: "Gagal memuat tangga lagu")
                    }
                }
        }
    }

    fun refresh() {
        val current = _uiState.value
        if (current.showingCharts) loadCharts() else loadHome(current.selectedChipParams)
    }
}

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onPlaySong: (Song) -> Unit,
    onOpenDetail: (browseId: String, title: String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (state.showingCharts) "Tangga Lagu" else "Beranda",
                style = MaterialTheme.typography.headlineLarge
            )
            IconButton(onClick = viewModel::refresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Muat ulang")
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = !state.showingCharts && state.selectedChipParams == null,
                    onClick = { viewModel.loadHome(null) },
                    label = { Text("Untukmu") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentPrimary,
                        selectedLabelColor = TextPrimary,
                        containerColor = SurfaceVariantDark
                    )
                )
            }
            item {
                FilterChip(
                    selected = state.showingCharts,
                    onClick = viewModel::loadCharts,
                    label = { Text("Charts") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentPrimary,
                        selectedLabelColor = TextPrimary,
                        containerColor = SurfaceVariantDark
                    )
                )
            }
            items(state.chips) { chip ->
                FilterChip(
                    selected = !state.showingCharts && state.selectedChipParams == chip.params,
                    onClick = { viewModel.loadHome(chip.params) },
                    label = { Text(chip.title) },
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
            state.error != null -> ErrorState(message = state.error.orEmpty(), onRetry = viewModel::refresh)
            state.sections.isEmpty() -> ErrorState(message = "Belum ada rekomendasi ditemukan.", onRetry = viewModel::refresh)
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(state.sections, key = { it.title }) { section ->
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
                                            is MediaItemSummary.SongItem -> onPlaySong(item.song)
                                            is MediaItemSummary.AlbumItem -> onOpenDetail(item.id, item.title)
                                            is MediaItemSummary.ArtistItem -> onOpenDetail(item.id, item.title)
                                            is MediaItemSummary.PlaylistItem -> onOpenDetail(item.id, item.title)
                                        }
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }
            }
        }
    }
}
