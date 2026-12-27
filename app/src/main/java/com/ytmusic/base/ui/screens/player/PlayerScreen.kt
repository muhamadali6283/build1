package com.ytmusic.base.ui.screens.player

import androidx.compose.foundation.layout.systemBarsPadding
import com.ytmusic.base.ui.theme.aurora
import com.ytmusic.base.ui.theme.glass
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ytmusic.base.core.model.PlaybackUiState
import com.ytmusic.base.core.model.RepeatModeState
import com.ytmusic.base.core.model.Song
import com.ytmusic.base.core.util.Formatters
import com.ytmusic.base.player.LyricsUiState
import com.ytmusic.base.ui.components.ArtworkImage
import com.ytmusic.base.ui.theme.AccentPrimary
import com.ytmusic.base.ui.theme.BgDark
import com.ytmusic.base.ui.theme.SurfaceElevatedDark
import com.ytmusic.base.ui.theme.SurfaceVariantDark
import com.ytmusic.base.ui.theme.TextPrimary
import com.ytmusic.base.ui.theme.TextSecondary

@Composable
fun PlayerScreen(
    state: PlaybackUiState,
    lyricsState: LyricsUiState,
    isFavorite: Boolean,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onQueueItemClick: (Int) -> Unit,
    onQueueItemRemove: (Int) -> Unit,
    onLoadRadio: () -> Unit
) {
    val song = state.currentSong ?: return
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Artwork, 1 = Lyrics, 2 = Queue

    Box(
        modifier = Modifier
            .fillMaxSize()
            .aurora()
    ) {
        // Sampul lagu yang diburamkan sebagai latar (blur baru didukung Android 12+).
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            coil.compose.AsyncImage(
                model = song.thumbnailUrl,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                alpha = 0.4f,
                modifier = Modifier.matchParentSize().blur(60.dp)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .glass(RoundedCornerShape(28.dp))
                .padding(12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onCollapse) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Tutup player", modifier = Modifier.size(30.dp))
                }
                Text(
                    text = when (activeTab) {
                        1 -> "Lirik"
                        2 -> "Antrean (${state.queue.size})"
                        else -> "Sedang Diputar"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                IconButton(onClick = { onAddToPlaylist(song) }) {
                    Icon(Icons.Rounded.PlaylistAdd, contentDescription = "Tambahkan ke playlist")
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Surface(
                    color = AccentPrimary.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Text(
                        text = state.errorMessage,
                        color = AccentPrimary,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Middle content area: Artwork / Lyrics / Queue
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when (activeTab) {
                    0 -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ArtworkImage(
                                url = Formatters.upgradeThumbnail(song.thumbnailUrl, 720),
                                contentDescription = song.title,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth(0.86f)
                                    .aspectRatio(1f)
                            )
                        }
                    }
                    1 -> LyricsView(
                        lyricsState = lyricsState,
                        positionMs = state.positionMs,
                        onSeekTo = onSeekTo
                    )
                    2 -> QueueView(
                        queue = state.queue,
                        currentIndex = state.currentIndex,
                        onItemClick = onQueueItemClick,
                        onItemRemove = onQueueItemRemove,
                        onLoadRadio = onLoadRadio
                    )
                }
            }

            // Track info + Favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { onToggleFavorite(song) }) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorit",
                        tint = if (isFavorite) AccentPrimary else TextSecondary
                    )
                }
            }

            // Seek bar
            val safeDuration = state.durationMs.coerceAtLeast(1L)
            Slider(
                value = (state.positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                onValueChange = { fraction -> onSeekTo((fraction * safeDuration).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = AccentPrimary,
                    activeTrackColor = AccentPrimary,
                    inactiveTrackColor = SurfaceVariantDark
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(Formatters.formatDurationMs(state.positionMs), style = MaterialTheme.typography.bodySmall)
                Text(Formatters.formatDurationMs(state.durationMs), style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Primary playback controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "Acak",
                        tint = if (state.shuffleEnabled) AccentPrimary else TextSecondary
                    )
                }
                IconButton(onClick = onSkipPrevious, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Sebelumnya", modifier = Modifier.size(34.dp))
                }
                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = AccentPrimary,
                    modifier = Modifier.size(66.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                color = TextPrimary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(26.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Putar / Jeda",
                                tint = TextPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
                IconButton(onClick = onSkipNext, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Berikutnya", modifier = Modifier.size(34.dp))
                }
                IconButton(onClick = onCycleRepeat) {
                    val icon = if (state.repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                    Icon(
                        icon,
                        contentDescription = "Ulangi",
                        tint = if (state.repeatMode != RepeatModeState.OFF) AccentPrimary else TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom mode switcher (Cover / Lirik / Antrean)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TextButton(onClick = { activeTab = 1 }) {
                    Icon(
                        Icons.Rounded.Lyrics,
                        null,
                        tint = if (activeTab == 1) AccentPrimary else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lirik", color = if (activeTab == 1) AccentPrimary else TextSecondary)
                }
                TextButton(onClick = { activeTab = 0 }) {
                    Text("Cover", color = if (activeTab == 0) AccentPrimary else TextSecondary)
                }
                TextButton(onClick = { activeTab = 2 }) {
                    Icon(
                        Icons.Rounded.QueueMusic,
                        null,
                        tint = if (activeTab == 2) AccentPrimary else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Antrean", color = if (activeTab == 2) AccentPrimary else TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun LyricsView(
    lyricsState: LyricsUiState,
    positionMs: Long,
    onSeekTo: (Long) -> Unit
) {
    when (lyricsState) {
        LyricsUiState.Idle, LyricsUiState.Loading -> CircularProgressIndicator(color = AccentPrimary)
        LyricsUiState.Empty -> Text(
            text = "Lirik belum tersedia untuk lagu ini.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        is LyricsUiState.Loaded -> {
            val data = lyricsState.data
            val activeIndex = if (data.isSynced) {
                data.lines.indexOfLast { (it.timeMs ?: Long.MAX_VALUE) <= positionMs }.coerceAtLeast(0)
            } else -1
            val listState = rememberLazyListState()

            LaunchedEffect(activeIndex) {
                if (activeIndex >= 0) {
                    listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                }
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(vertical = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(data.lines) { idx, line ->
                    val isActive = data.isSynced && idx == activeIndex
                    Text(
                        text = line.text.ifBlank { "♪" },
                        fontSize = if (isActive) 22.sp else 17.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isActive -> TextPrimary
                            data.isSynced -> TextSecondary.copy(alpha = 0.65f)
                            else -> TextPrimary.copy(alpha = 0.9f)
                        },
                        lineHeight = 30.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = line.timeMs != null) { line.timeMs?.let(onSeekTo) }
                            .padding(vertical = 8.dp, horizontal = 8.dp)
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Sumber: ${data.source}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueView(
    queue: List<Song>,
    currentIndex: Int,
    onItemClick: (Int) -> Unit,
    onItemRemove: (Int) -> Unit,
    onLoadRadio: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Berikutnya (Up Next)", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onLoadRadio) {
                Icon(Icons.Rounded.Radio, null, tint = AccentPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Muat Radio", color = AccentPrimary)
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(queue, key = { idx, s -> "${idx}_${s.id}" }) { idx, item ->
                val isCurrent = idx == currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isCurrent) SurfaceVariantDark else BgDark.copy(alpha = 0f))
                        .clickable { onItemClick(idx) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkImage(
                        url = item.thumbnailUrl,
                        contentDescription = item.title,
                        modifier = Modifier.size(46.dp),
                        shape = RoundedCornerShape(8.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isCurrent) AccentPrimary else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.artist,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!isCurrent) {
                        IconButton(onClick = { onItemRemove(idx) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
