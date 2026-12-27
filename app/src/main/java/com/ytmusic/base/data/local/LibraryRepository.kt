package com.ytmusic.base.data.local

import com.ytmusic.base.core.model.Song
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LibraryRepository(
    private val favoriteDao: FavoriteDao,
    private val playlistDao: PlaylistDao,
    private val historyDao: HistoryDao
) {
    val favorites: Flow<List<Song>> = favoriteDao.observeAll().map { list -> list.map { it.toSong() } }
    val favoriteIds: Flow<Set<String>> = favoriteDao.observeIds().map { it.toSet() }
    val playlists: Flow<List<PlaylistWithCount>> = playlistDao.observeAllWithCount()
    val recentPlays: Flow<List<Song>> = historyDao.observeRecentPlays().map { list -> list.map { it.toSong() } }
    val searchHistory: Flow<List<String>> = historyDao.observeSearchHistory().map { list -> list.map { it.query } }

    suspend fun toggleFavorite(song: Song): Boolean {
        return if (favoriteDao.exists(song.id)) {
            favoriteDao.deleteById(song.id)
            false
        } else {
            favoriteDao.insert(FavoriteSongEntity.fromSong(song))
            true
        }
    }

    fun observePlaylist(playlistId: Long): Flow<PlaylistEntity?> = playlistDao.observePlaylist(playlistId)

    fun observePlaylistSongs(playlistId: Long): Flow<List<Song>> =
        playlistDao.observeSongs(playlistId).map { list -> list.map { it.toSong() } }

    suspend fun createPlaylist(name: String, description: String = ""): Long =
        playlistDao.createPlaylist(PlaylistEntity(name = name.trim(), description = description.trim()))

    suspend fun renamePlaylist(playlistId: Long, name: String) {
        if (name.isNotBlank()) playlistDao.renamePlaylist(playlistId, name.trim())
    }

    suspend fun deletePlaylist(playlistId: Long) = playlistDao.deletePlaylist(playlistId)

    suspend fun addSongToPlaylist(playlistId: Long, song: Song) {
        val nextPos = playlistDao.nextPosition(playlistId)
        playlistDao.addSong(PlaylistSongEntity.fromSong(playlistId, song, nextPos))
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: String) =
        playlistDao.removeSong(playlistId, songId)

    suspend fun recordPlay(song: Song) = historyDao.recordPlay(RecentPlayEntity.fromSong(song))

    suspend fun recordSearch(query: String) {
        val clean = query.trim()
        if (clean.isNotBlank()) historyDao.recordSearch(SearchHistoryEntity(clean))
    }

    suspend fun deleteSearch(query: String) = historyDao.deleteSearch(query)

    suspend fun clearSearchHistory() = historyDao.clearSearchHistory()
}
