package com.ytmusic.base.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val artistId: String? = null,
    val album: String? = null,
    val albumId: String? = null,
    val durationText: String? = null,
    val durationSeconds: Long? = null,
    val thumbnailUrl: String? = null,
    val isExplicit: Boolean = false
)

@Serializable
data class Album(
    val id: String,
    val title: String,
    val artist: String,
    val year: String? = null,
    val thumbnailUrl: String? = null
)

@Serializable
data class Artist(
    val id: String,
    val name: String,
    val subscribers: String? = null,
    val thumbnailUrl: String? = null
)

@Serializable
data class Playlist(
    val id: String,
    val title: String,
    val author: String? = null,
    val songCountText: String? = null,
    val thumbnailUrl: String? = null,
    val isLocal: Boolean = false
)

sealed interface MediaItemSummary {
    val id: String
    val title: String
    val subtitle: String
    val thumbnailUrl: String?

    data class SongItem(val song: Song) : MediaItemSummary {
        override val id: String get() = song.id
        override val title: String get() = song.title
        override val subtitle: String get() = listOfNotNull(song.artist, song.durationText).joinToString(" • ")
        override val thumbnailUrl: String? get() = song.thumbnailUrl
    }

    data class AlbumItem(val album: Album) : MediaItemSummary {
        override val id: String get() = album.id
        override val title: String get() = album.title
        override val subtitle: String get() = listOfNotNull("Album", album.artist, album.year).joinToString(" • ")
        override val thumbnailUrl: String? get() = album.thumbnailUrl
    }

    data class ArtistItem(val artist: Artist) : MediaItemSummary {
        override val id: String get() = artist.id
        override val title: String get() = artist.name
        override val subtitle: String get() = listOfNotNull("Artis", artist.subscribers).joinToString(" • ")
        override val thumbnailUrl: String? get() = artist.thumbnailUrl
    }

    data class PlaylistItem(val playlist: Playlist) : MediaItemSummary {
        override val id: String get() = playlist.id
        override val title: String get() = playlist.title
        override val subtitle: String get() = listOfNotNull(playlist.author, playlist.songCountText).joinToString(" • ")
            .ifBlank { "Playlist" }
        override val thumbnailUrl: String? get() = playlist.thumbnailUrl
    }
}

data class HomeSection(
    val title: String,
    val items: List<MediaItemSummary>
)

data class MoodChip(
    val title: String,
    val params: String
)

data class HomeFeed(
    val chips: List<MoodChip>,
    val sections: List<HomeSection>,
    val continuation: String? = null
)

enum class SearchFilter(val label: String, val params: String?) {
    ALL("Semua", null),
    SONGS("Lagu", "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"),
    VIDEOS("Video", "EgWKAQIQAWoKEAkQChAFEAMQBA%3D%3D"),
    ALBUMS("Album", "EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D"),
    ARTISTS("Artis", "EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D"),
    PLAYLISTS("Playlist", "EgeKAQQoAEABagoQAxAEEAkQChAF")
}

data class SearchResults(
    val items: List<MediaItemSummary>,
    val continuation: String? = null
)

data class DetailPageData(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String? = null,
    val thumbnailUrl: String? = null,
    val tracks: List<Song>,
    val sections: List<HomeSection> = emptyList(),
    val isArtist: Boolean = false
)

data class LyricLine(
    val timeMs: Long?,
    val text: String
)

data class LyricsData(
    val lines: List<LyricLine>,
    val source: String,
    val isSynced: Boolean
)

data class WatchNextData(
    val songs: List<Song>,
    val lyricsBrowseId: String? = null,
    val relatedBrowseId: String? = null,
    val continuation: String? = null
)

data class StreamInfo(
    val videoId: String,
    val url: String,
    val mimeType: String,
    val bitrate: Int,
    val contentLength: Long? = null,
    val expiresAtMs: Long,
    val clientName: String
)

enum class RepeatModeState {
    OFF, ALL, ONE
}

data class PlaybackUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val errorMessage: String? = null
)
