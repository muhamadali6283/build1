package com.ytmusic.base.data.innertube

import com.ytmusic.base.core.model.DetailPageData
import com.ytmusic.base.core.model.HomeFeed
import com.ytmusic.base.core.model.LyricsData
import com.ytmusic.base.core.model.SearchFilter
import com.ytmusic.base.core.model.SearchResults
import com.ytmusic.base.core.model.Song
import com.ytmusic.base.core.model.StreamInfo
import com.ytmusic.base.core.model.WatchNextData
import com.ytmusic.base.core.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder

/**
 * Clean public interface for all YouTube Music data operations.
 * Makes it easy to swap or mock the data layer in tests or future features.
 */
interface YtMusicRepository {
    suspend fun getHomeFeed(params: String? = null, continuation: String? = null): Result<HomeFeed>
    suspend fun getCharts(): Result<HomeFeed>
    suspend fun search(query: String, filter: SearchFilter = SearchFilter.ALL, continuation: String? = null): Result<SearchResults>
    suspend fun getSearchSuggestions(query: String): Result<List<String>>
    suspend fun getDetailPage(browseId: String): Result<DetailPageData>
    suspend fun getWatchNext(videoId: String, playlistId: String? = null, continuation: String? = null): Result<WatchNextData>
    suspend fun getLyrics(song: Song, lyricsBrowseId: String? = null): Result<LyricsData?>
    suspend fun resolveAudioStream(videoId: String): Result<StreamInfo>
}

/**
 * Default implementation backed directly by InnerTubeClient (no separate backend server needed).
 * Includes optional LRCLIB fallback for synced timestamped lyrics when YT Music only returns plain text.
 */
class InnerTubeYtMusicRepository(
    private val client: InnerTubeClient,
    private val httpClient: OkHttpClient,
    private val json: Json = InnerTubeClient.DefaultJson,
    private val streamClientOrder: List<InnerTubeClientProfile> = listOf(
        InnerTubeClientProfile.VISIONOS,
        InnerTubeClientProfile.ANDROID,
        InnerTubeClientProfile.IOS,
        InnerTubeClientProfile.ANDROID_VR,
        InnerTubeClientProfile.TV_EMBEDDED
    )
) : YtMusicRepository {

    override suspend fun getHomeFeed(params: String?, continuation: String?): Result<HomeFeed> = runCatching {
        val raw = if (continuation != null) {
            client.browse(continuation = continuation)
        } else {
            client.browse(browseId = InnerTubeConstants.HOME_BROWSE_ID, params = params)
        }
        InnerTubeParser.parseHomeFeed(raw)
    }

    override suspend fun getCharts(): Result<HomeFeed> = runCatching {
        val raw = client.browse(browseId = InnerTubeConstants.CHARTS_BROWSE_ID)
        InnerTubeParser.parseHomeFeed(raw)
    }

    override suspend fun search(
        query: String,
        filter: SearchFilter,
        continuation: String?
    ): Result<SearchResults> = runCatching {
        val raw = client.search(
            query = query,
            params = filter.params,
            continuation = continuation
        )
        InnerTubeParser.parseSearchResults(raw)
    }

    override suspend fun getSearchSuggestions(query: String): Result<List<String>> = runCatching {
        if (query.isBlank()) return@runCatching emptyList()
        val raw = client.getSearchSuggestions(query)
        InnerTubeParser.parseSearchSuggestions(raw)
    }

    override suspend fun getDetailPage(browseId: String): Result<DetailPageData> = runCatching {
        val normalized = Formatters.toPlaylistBrowseId(browseId)
        val raw = client.browse(browseId = normalized)
        InnerTubeParser.parseDetailPage(normalized, raw)
    }

    override suspend fun getWatchNext(
        videoId: String,
        playlistId: String?,
        continuation: String?
    ): Result<WatchNextData> = runCatching {
        val raw = client.next(videoId = videoId, playlistId = playlistId, continuation = continuation)
        InnerTubeParser.parseWatchNext(raw)
    }

    override suspend fun getLyrics(song: Song, lyricsBrowseId: String?): Result<LyricsData?> = runCatching {
        // 1. Try synced lyrics via LRCLIB first for karaoke-style highlighting.
        val synced = runCatching { fetchLrcLibLyrics(song) }.getOrNull()
        if (synced != null) return@runCatching synced

        // 2. Fall back to official YouTube Music InnerTube lyrics.
        val browseId = lyricsBrowseId ?: run {
            val next = client.next(videoId = song.id)
            InnerTubeParser.parseWatchNext(next).lyricsBrowseId
        } ?: return@runCatching null

        val rawLyrics = client.browse(browseId = browseId)
        InnerTubeParser.parseLyrics(rawLyrics)
    }

    override suspend fun resolveAudioStream(videoId: String): Result<StreamInfo> = runCatching {
        var lastError: Throwable? = null
        for (profile in streamClientOrder) {
            try {
                val raw = client.player(videoId = videoId, profile = profile)
                val stream = InnerTubeParser.parseAudioStream(
                    videoId = videoId,
                    root = raw,
                    clientName = profile.clientName
                )
                if (stream != null) return@runCatching stream
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw IOException(
            "Gagal mengambil URL audio untuk videoId=$videoId dari semua client InnerTube (${streamClientOrder.joinToString { it.clientName }})",
            lastError
        )
    }

    private suspend fun fetchLrcLibLyrics(song: Song): LyricsData? = withContext(Dispatchers.IO) {
        val track = URLEncoder.encode(song.title, "UTF-8")
        val artist = URLEncoder.encode(song.artist, "UTF-8")
        val durationPart = song.durationSeconds?.let { "&duration=$it" }.orEmpty()
        val url = "https://lrclib.net/api/get?track_name=$track&artist_name=$artist$durationPart"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "YtMusicBase/1.0 (Android)")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            val body = response.body?.string() ?: return@withContext null
            val obj = json.parseToJsonElement(body).jsonObject
            val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull
            if (!synced.isNullOrBlank()) {
                return@withContext InnerTubeParser.parseLrcLyrics(synced, source = "LRCLIB (Synced)")
            }
            val plain = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull
            if (!plain.isNullOrBlank()) {
                return@withContext LyricsData(
                    lines = plain.lines().map { com.ytmusic.base.core.model.LyricLine(null, it.trim()) },
                    source = "LRCLIB",
                    isSynced = false
                )
            }
            null
        }
    }
}
