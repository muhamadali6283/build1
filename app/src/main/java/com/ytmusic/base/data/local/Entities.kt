package com.ytmusic.base.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ytmusic.base.core.model.Song

@Entity(tableName = "favorite_songs")
data class FavoriteSongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val artistId: String?,
    val album: String?,
    val albumId: String?,
    val durationText: String?,
    val durationSeconds: Long?,
    val thumbnailUrl: String?,
    val addedAtMs: Long = System.currentTimeMillis()
) {
    fun toSong() = Song(
        id = id,
        title = title,
        artist = artist,
        artistId = artistId,
        album = album,
        albumId = albumId,
        durationText = durationText,
        durationSeconds = durationSeconds,
        thumbnailUrl = thumbnailUrl
    )

    companion object {
        fun fromSong(song: Song) = FavoriteSongEntity(
            id = song.id,
            title = song.title,
            artist = song.artist,
            artistId = song.artistId,
            album = song.album,
            albumId = song.albumId,
            durationText = song.durationText,
            durationSeconds = song.durationSeconds,
            thumbnailUrl = song.thumbnailUrl
        )
    }
}

@Entity(tableName = "local_playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId")]
)
data class PlaylistSongEntity(
    val playlistId: Long,
    val songId: String,
    val title: String,
    val artist: String,
    val artistId: String?,
    val album: String?,
    val albumId: String?,
    val durationText: String?,
    val durationSeconds: Long?,
    val thumbnailUrl: String?,
    val position: Int,
    val addedAtMs: Long = System.currentTimeMillis()
) {
    fun toSong() = Song(
        id = songId,
        title = title,
        artist = artist,
        artistId = artistId,
        album = album,
        albumId = albumId,
        durationText = durationText,
        durationSeconds = durationSeconds,
        thumbnailUrl = thumbnailUrl
    )

    companion object {
        fun fromSong(playlistId: Long, song: Song, position: Int) = PlaylistSongEntity(
            playlistId = playlistId,
            songId = song.id,
            title = song.title,
            artist = song.artist,
            artistId = song.artistId,
            album = song.album,
            albumId = song.albumId,
            durationText = song.durationText,
            durationSeconds = song.durationSeconds,
            thumbnailUrl = song.thumbnailUrl,
            position = position
        )
    }
}

@Entity(tableName = "recent_plays")
data class RecentPlayEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val artistId: String?,
    val album: String?,
    val albumId: String?,
    val durationText: String?,
    val durationSeconds: Long?,
    val thumbnailUrl: String?,
    val playedAtMs: Long = System.currentTimeMillis()
) {
    fun toSong() = Song(
        id = id,
        title = title,
        artist = artist,
        artistId = artistId,
        album = album,
        albumId = albumId,
        durationText = durationText,
        durationSeconds = durationSeconds,
        thumbnailUrl = thumbnailUrl
    )

    companion object {
        fun fromSong(song: Song) = RecentPlayEntity(
            id = song.id,
            title = song.title,
            artist = song.artist,
            artistId = song.artistId,
            album = song.album,
            albumId = song.albumId,
            durationText = song.durationText,
            durationSeconds = song.durationSeconds,
            thumbnailUrl = song.thumbnailUrl
        )
    }
}

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAtMs: Long = System.currentTimeMillis()
)
