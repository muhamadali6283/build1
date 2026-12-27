package com.ytmusic.base.ui.navigation

import com.ytmusic.base.ui.theme.aurora
import com.ytmusic.base.ui.theme.glass
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ytmusic.base.AppContainer
import com.ytmusic.base.core.model.Song
import com.ytmusic.base.ui.components.AddToPlaylistDialog
import com.ytmusic.base.ui.components.MiniPlayer
import com.ytmusic.base.ui.screens.detail.DetailScreen
import com.ytmusic.base.ui.screens.detail.DetailViewModel
import com.ytmusic.base.ui.screens.home.HomeScreen
import com.ytmusic.base.ui.screens.home.HomeViewModel
import com.ytmusic.base.ui.screens.library.LibraryScreen
import com.ytmusic.base.ui.screens.library.LibraryViewModel
import com.ytmusic.base.ui.screens.player.PlayerScreen
import com.ytmusic.base.ui.screens.search.SearchScreen
import com.ytmusic.base.ui.screens.search.SearchViewModel
import com.ytmusic.base.ui.theme.AccentPrimary
import com.ytmusic.base.ui.theme.BgDark
import com.ytmusic.base.ui.theme.SurfaceDark
import com.ytmusic.base.ui.theme.SurfaceVariantDark
import com.ytmusic.base.ui.theme.TextPrimary
import com.ytmusic.base.ui.theme.TextSecondary
import kotlinx.coroutines.launch

private enum class TopTab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Beranda", Icons.Rounded.Home),
    SEARCH("search", "Cari", Icons.Rounded.Search),
    LIBRARY("library", "Koleksi", Icons.Rounded.LibraryMusic)
}

@Composable
fun AppRoot(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val playerState by container.playerController.uiState.collectAsStateWithLifecycle()
    val lyricsState by container.playerController.lyrics.collectAsStateWithLifecycle()
    val favoriteIds by container.libraryRepository.favoriteIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val localPlaylists by container.libraryRepository.playlists.collectAsStateWithLifecycle(initialValue = emptyList())

    var isPlayerExpanded by remember { mutableStateOf(false) }
    var songForPlaylistDialog by remember { mutableStateOf<Song?>(null) }
    val scope = rememberCoroutineScope()

    val toggleFavorite: (Song) -> Unit = { song ->
        scope.launch { container.libraryRepository.toggleFavorite(song) }
    }

    val openOnlineDetail: (String, String) -> Unit = { browseId, title ->
        navController.navigate("detail/${Uri.encode(browseId)}?title=${Uri.encode(title)}")
    }

    val openLocalPlaylist: (Long) -> Unit = { playlistId ->
        navController.navigate("local_playlist/$playlistId")
    }

    Box(modifier = Modifier.fillMaxSize().aurora()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = TextPrimary,
            bottomBar = {
                Column {
                    if (playerState.currentSong != null) {
                        MiniPlayer(
                            state = playerState,
                            onExpand = { isPlayerExpanded = true },
                            onTogglePlayPause = container.playerController::togglePlayPause,
                            onSkipNext = container.playerController::skipNext
                        )
                    }
                    NavigationBar(
                        containerColor = Color.Transparent,
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .glass(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    ) {
                        TopTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(TopTab.HOME.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AccentPrimary,
                                    selectedTextColor = AccentPrimary,
                                    indicatorColor = SurfaceVariantDark,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = TopTab.HOME.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable(TopTab.HOME.route) {
                    val vm: HomeViewModel = viewModel(
                        factory = simpleFactory { HomeViewModel(container.ytMusicRepository) }
                    )
                    HomeScreen(
                        viewModel = vm,
                        onPlaySong = { song -> container.playerController.playSong(song) },
                        onOpenDetail = openOnlineDetail
                    )
                }

                composable(TopTab.SEARCH.route) {
                    val vm: SearchViewModel = viewModel(
                        factory = simpleFactory {
                            SearchViewModel(container.ytMusicRepository, container.libraryRepository)
                        }
                    )
                    SearchScreen(
                        viewModel = vm,
                        currentSongId = playerState.currentSong?.id,
                        favoriteIds = favoriteIds,
                        onPlaySong = { song -> container.playerController.playSong(song) },
                        onToggleFavorite = toggleFavorite,
                        onPlayNext = container.playerController::playNext,
                        onAddToQueue = container.playerController::addToQueue,
                        onAddToPlaylist = { songForPlaylistDialog = it },
                        onOpenDetail = openOnlineDetail
                    )
                }

                composable(TopTab.LIBRARY.route) {
                    val vm: LibraryViewModel = viewModel(
                        factory = simpleFactory { LibraryViewModel(container.libraryRepository) }
                    )
                    LibraryScreen(
                        viewModel = vm,
                        currentSongId = playerState.currentSong?.id,
                        favoriteIds = favoriteIds,
                        onPlaySongs = { list, start -> container.playerController.playSong(start, list) },
                        onToggleFavorite = toggleFavorite,
                        onPlayNext = container.playerController::playNext,
                        onAddToQueue = container.playerController::addToQueue,
                        onAddToPlaylist = { songForPlaylistDialog = it },
                        onOpenLocalPlaylist = openLocalPlaylist
                    )
                }

                composable(
                    route = "detail/{browseId}?title={title}",
                    arguments = listOf(
                        navArgument("browseId") { type = NavType.StringType },
                        navArgument("title") { type = NavType.StringType; defaultValue = "" }
                    )
                ) { entry ->
                    val browseId = entry.arguments?.getString("browseId")
                    val title = entry.arguments?.getString("title").orEmpty()
                    val vm: DetailViewModel = viewModel(
                        factory = simpleFactory {
                            DetailViewModel(container.ytMusicRepository, container.libraryRepository)
                        }
                    )
                    DetailScreen(
                        viewModel = vm,
                        browseId = browseId,
                        fallbackTitle = title,
                        localPlaylistId = null,
                        currentSongId = playerState.currentSong?.id,
                        favoriteIds = favoriteIds,
                        onBack = { navController.popBackStack() },
                        onPlaySongs = { list, start -> container.playerController.playSong(start, list) },
                        onToggleFavorite = toggleFavorite,
                        onPlayNext = container.playerController::playNext,
                        onAddToQueue = container.playerController::addToQueue,
                        onAddToPlaylist = { songForPlaylistDialog = it },
                        onOpenDetail = openOnlineDetail
                    )
                }

                composable(
                    route = "local_playlist/{playlistId}",
                    arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
                ) { entry ->
                    val playlistId = entry.arguments?.getLong("playlistId")
                    val vm: DetailViewModel = viewModel(
                        factory = simpleFactory {
                            DetailViewModel(container.ytMusicRepository, container.libraryRepository)
                        }
                    )
                    DetailScreen(
                        viewModel = vm,
                        browseId = null,
                        fallbackTitle = "Playlist",
                        localPlaylistId = playlistId,
                        currentSongId = playerState.currentSong?.id,
                        favoriteIds = favoriteIds,
                        onBack = { navController.popBackStack() },
                        onPlaySongs = { list, start -> container.playerController.playSong(start, list) },
                        onToggleFavorite = toggleFavorite,
                        onPlayNext = container.playerController::playNext,
                        onAddToQueue = container.playerController::addToQueue,
                        onAddToPlaylist = { songForPlaylistDialog = it },
                        onOpenDetail = openOnlineDetail
                    )
                }
            }
        }

        // Full-screen Now Playing overlay sheet
        AnimatedVisibility(
            visible = isPlayerExpanded && playerState.currentSong != null,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            PlayerScreen(
                state = playerState,
                lyricsState = lyricsState,
                isFavorite = playerState.currentSong?.id in favoriteIds,
                onCollapse = { isPlayerExpanded = false },
                onTogglePlayPause = container.playerController::togglePlayPause,
                onSkipNext = container.playerController::skipNext,
                onSkipPrevious = container.playerController::skipPrevious,
                onSeekTo = container.playerController::seekTo,
                onToggleShuffle = container.playerController::toggleShuffle,
                onCycleRepeat = container.playerController::cycleRepeatMode,
                onToggleFavorite = toggleFavorite,
                onAddToPlaylist = { songForPlaylistDialog = it },
                onQueueItemClick = container.playerController::skipToQueueIndex,
                onQueueItemRemove = container.playerController::removeFromQueue,
                onLoadRadio = container.playerController::loadRadioForCurrent
            )
        }
    }

    songForPlaylistDialog?.let { song ->
        AddToPlaylistDialog(
            song = song,
            playlists = localPlaylists,
            onSelectPlaylist = { playlistId ->
                scope.launch { container.libraryRepository.addSongToPlaylist(playlistId, song) }
                songForPlaylistDialog = null
            },
            onCreatePlaylist = { name ->
                scope.launch {
                    val newId = container.libraryRepository.createPlaylist(name)
                    container.libraryRepository.addSongToPlaylist(newId, song)
                }
                songForPlaylistDialog = null
            },
            onDismiss = { songForPlaylistDialog = null }
        )
    }
}

@Suppress("UNCHECKED_CAST")
private fun <T : ViewModel> simpleFactory(creator: () -> T): ViewModelProvider.Factory {
    return object : ViewModelProvider.Factory {
        override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
    }
}
