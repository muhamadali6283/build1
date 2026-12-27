package com.ytmusic.base.data.innertube

import com.ytmusic.base.core.model.Album
import com.ytmusic.base.core.model.Artist
import com.ytmusic.base.core.model.DetailPageData
import com.ytmusic.base.core.model.HomeFeed
import com.ytmusic.base.core.model.HomeSection
import com.ytmusic.base.core.model.LyricLine
import com.ytmusic.base.core.model.LyricsData
import com.ytmusic.base.core.model.MediaItemSummary
import com.ytmusic.base.core.model.MoodChip
import com.ytmusic.base.core.model.Playlist
import com.ytmusic.base.core.model.SearchResults
import com.ytmusic.base.core.model.Song
import com.ytmusic.base.core.model.StreamInfo
import com.ytmusic.base.core.model.WatchNextData
import com.ytmusic.base.core.util.Formatters
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Pure JSON parser transforming raw InnerTube responses into strongly typed domain models.
 * Designed without Android framework dependencies so every parser method is easily unit-tested.
 */
object InnerTubeParser {

    fun parseHomeFeed(root: JsonObject): HomeFeed {
        val singleCol = root.obj("contents")?.obj("singleColumnBrowseResultsRenderer")
        val tabs = singleCol?.arr("tabs")
        val tabContent = tabs?.firstOrNull()?.obj()?.obj("tabRenderer")?.obj("content")
            ?.obj("sectionListRenderer")
            ?: root.obj("continuationContents")?.obj("sectionListContinuation")

        val chips = mutableListOf<MoodChip>()
        tabContent?.obj("header")?.obj("chipCloudRenderer")?.arr("chips")?.forEach { chipEl ->
            val renderer = chipEl.obj()?.obj("chipCloudChipRenderer") ?: return@forEach
            val title = renderer.obj("text")?.runsText().orEmpty()
            val params = renderer.obj("navigationEndpoint")?.obj("browseEndpoint")?.str("params")
            if (title.isNotBlank() && !params.isNullOrBlank()) {
                chips += MoodChip(title = title, params = params)
            }
        }

        val sections = parseSections(tabContent?.arr("contents"))
        val continuation = extractContinuation(tabContent?.arr("continuations"))

        return HomeFeed(
            chips = chips,
            sections = sections,
            continuation = continuation
        )
    }

    fun parseSearchResults(root: JsonObject): SearchResults {
        val sectionList = root.obj("contents")
            ?.obj("tabbedSearchResultsRenderer")
            ?.arr("tabs")
            ?.firstOrNull()?.obj()
            ?.obj("tabRenderer")?.obj("content")
            ?.obj("sectionListRenderer")
            ?: root.obj("continuationContents")?.obj("musicShelfContinuation")?.let { shelf ->
                val items = parseShelfItems(shelf.arr("contents"))
                return SearchResults(items = items, continuation = extractContinuation(shelf.arr("continuations")))
            }

        val items = mutableListOf<MediaItemSummary>()
        var continuation: String? = null

        sectionList?.arr("contents")?.forEach { sectionEl ->
            val sec = sectionEl.obj() ?: return@forEach
            sec.obj("musicCardShelfRenderer")?.let { card ->
                parseCardShelfTopResult(card)?.let(items::add)
                parseShelfItems(card.arr("contents")).forEach(items::add)
            }
            sec.obj("musicShelfRenderer")?.let { shelf ->
                parseShelfItems(shelf.arr("contents")).forEach(items::add)
                if (continuation == null) {
                    continuation = extractContinuation(shelf.arr("continuations"))
                }
            }
        }

        return SearchResults(items = items.distinctBy { "${it::class.simpleName}_${it.id}" }, continuation = continuation)
    }

    fun parseSearchSuggestions(root: JsonObject): List<String> {
        val suggestions = mutableListOf<String>()
        root.arr("contents")?.forEach { section ->
            section.obj()?.obj("searchSuggestionsSectionRenderer")?.arr("contents")?.forEach { entry ->
                val text = entry.obj()?.obj("searchSuggestionRenderer")?.obj("suggestion")?.runsText()
                    ?: entry.obj()?.obj("historySuggestionRenderer")?.obj("suggestion")?.runsText()
                if (!text.isNullOrBlank()) suggestions += text
            }
        }
        return suggestions.distinct()
    }

    fun parseDetailPage(browseId: String, root: JsonObject): DetailPageData {
        // Handle artist / album / playlist layouts across modern twoColumn and legacy singleColumn responses.
        val headerObj = root.obj("header")?.obj("musicImmersiveHeaderRenderer")
            ?: root.obj("header")?.obj("musicDetailHeaderRenderer")
            ?: root.obj("header")?.obj("musicVisualHeaderRenderer")
            ?: root.obj("contents")?.obj("twoColumnBrowseResultsRenderer")
                ?.arr("tabs")?.firstOrNull()?.obj()?.obj("tabRenderer")?.obj("content")
                ?.obj("sectionListRenderer")?.arr("contents")?.firstOrNull()?.obj()
                ?.obj("musicResponsiveHeaderRenderer")

        val isArtist = root.obj("header")?.obj("musicImmersiveHeaderRenderer") != null ||
            root.obj("header")?.obj("musicVisualHeaderRenderer") != null ||
            browseId.startsWith("UC")

        val title = headerObj?.obj("title")?.runsText() ?: "Detail"
        val subtitle = buildList {
            headerObj?.obj("subtitle")?.runsText()?.takeIf { it.isNotBlank() }?.let(this::add)
            headerObj?.obj("secondSubtitle")?.runsText()?.takeIf { it.isNotBlank() }?.let(this::add)
            headerObj?.obj("subscriptionButton")?.obj("subscribeButtonRenderer")
                ?.obj("subscriberCountText")?.runsText()?.takeIf { it.isNotBlank() }?.let(this::add)
            headerObj?.arr("straplineTextOne")?.let { /* ignore */ }
            headerObj?.obj("straplineTextOne")?.runsText()?.takeIf { it.isNotBlank() }?.let(this::add)
        }.distinct().joinToString(" • ")

        val description = headerObj?.obj("description")?.runsText()
            ?: headerObj?.obj("description")?.obj("musicDescriptionShelfRenderer")?.obj("description")?.runsText()

        val thumbnailUrl = extractBestThumbnail(headerObj?.obj("thumbnail"))
            ?: extractBestThumbnail(headerObj?.obj("foregroundThumbnail"))

        val secondarySections = root.obj("contents")?.obj("twoColumnBrowseResultsRenderer")
            ?.obj("secondaryContents")?.obj("sectionListRenderer")?.arr("contents")
            ?: root.obj("contents")?.obj("singleColumnBrowseResultsRenderer")
                ?.arr("tabs")?.firstOrNull()?.obj()?.obj("tabRenderer")?.obj("content")
                ?.obj("sectionListRenderer")?.arr("contents")

        val tracks = mutableListOf<Song>()
        val extraSections = mutableListOf<HomeSection>()

        secondarySections?.forEach { el ->
            val obj = el.obj() ?: return@forEach
            obj.obj("musicShelfRenderer")?.let { shelf ->
                val shelfTitle = shelf.obj("title")?.runsText().orEmpty()
                val shelfSongs = parseShelfItems(shelf.arr("contents"))
                    .filterIsInstance<MediaItemSummary.SongItem>()
                    .map { item ->
                        // Album tracks sometimes omit artist/thumbnail in the row; backfill from album header.
                        item.song.copy(
                            thumbnailUrl = item.song.thumbnailUrl ?: thumbnailUrl,
                            artist = item.song.artist.ifBlank {
                                headerObj?.obj("straplineTextOne")?.runsText() ?: title
                            },
                            album = item.song.album ?: if (!isArtist) title else null,
                            albumId = item.song.albumId ?: if (!isArtist) browseId else null
                        )
                    }
                if (tracks.isEmpty() && shelfSongs.isNotEmpty()) {
                    tracks += shelfSongs
                } else if (shelfSongs.isNotEmpty()) {
                    extraSections += HomeSection(
                        title = shelfTitle.ifBlank { "Lagu" },
                        items = shelfSongs.map { MediaItemSummary.SongItem(it) }
                    )
                }
            }
            obj.obj("musicPlaylistShelfRenderer")?.let { shelf ->
                val shelfSongs = parseShelfItems(shelf.arr("contents"))
                    .filterIsInstance<MediaItemSummary.SongItem>()
                    .map { it.song }
                tracks += shelfSongs
            }
            obj.obj("musicCarouselShelfRenderer")?.let { carousel ->
                val sectionTitle = carousel.obj("header")?.obj("musicCarouselShelfBasicHeaderRenderer")
                    ?.obj("title")?.runsText().orEmpty()
                val items = carousel.arr("contents")?.mapNotNull(::parseCarouselItem).orEmpty()
                if (items.isNotEmpty()) {
                    extraSections += HomeSection(
                        title = sectionTitle.ifBlank { "Lainnya" },
                        items = items
                    )
                }
            }
        }

        return DetailPageData(
            id = browseId,
            title = title,
            subtitle = subtitle,
            description = description,
            thumbnailUrl = thumbnailUrl,
            tracks = tracks.distinctBy { it.id },
            sections = extraSections,
            isArtist = isArtist
        )
    }

    fun parseWatchNext(root: JsonObject): WatchNextData {
        val watchPanel = root.obj("contents")
            ?.obj("singleColumnMusicWatchNextResultsRenderer")
            ?.obj("tabbedRenderer")
            ?.obj("watchNextTabbedResultsRenderer")

        val tabs = watchPanel?.arr("tabs").orEmpty()
        var lyricsBrowseId: String? = null
        var relatedBrowseId: String? = null
        val songs = mutableListOf<Song>()
        var continuation: String? = null

        tabs.forEach { tabEl ->
            val tab = tabEl.obj()?.obj("tabRenderer") ?: return@forEach
            val tabBrowseId = tab.obj("endpoint")?.obj("browseEndpoint")?.str("browseId")
            val pageType = tab.obj("endpoint")?.obj("browseEndpoint")
                ?.obj("browseEndpointContextSupportedConfigs")
                ?.obj("browseEndpointContextMusicConfig")
                ?.str("pageType")

            when {
                pageType == "MUSIC_PAGE_TYPE_TRACK_LYRICS" || tab.str("title")?.equals("Lyrics", true) == true || tab.str("title")?.equals("Lirik", true) == true -> {
                    if (lyricsBrowseId == null) lyricsBrowseId = tabBrowseId
                }
                pageType == "MUSIC_PAGE_TYPE_TRACK_RELATED" || tab.str("title")?.equals("Related", true) == true || tab.str("title")?.equals("Terkait", true) == true -> {
                    if (relatedBrowseId == null) relatedBrowseId = tabBrowseId
                }
            }

            val queueRenderer = tab.obj("content")
                ?.obj("musicQueueRenderer")
                ?.obj("content")
                ?.obj("playlistPanelRenderer")
                ?: return@forEach

            parsePlaylistPanel(queueRenderer.arr("contents"), songs)
            if (continuation == null) {
                continuation = extractContinuation(queueRenderer.arr("continuations"))
            }
        }

        // Handle continuation response for radio autoplay.
        root.obj("continuationContents")?.obj("playlistPanelContinuation")?.let { cont ->
            parsePlaylistPanel(cont.arr("contents"), songs)
            if (continuation == null) {
                continuation = extractContinuation(cont.arr("continuations"))
            }
        }

        return WatchNextData(
            songs = songs.distinctBy { it.id },
            lyricsBrowseId = lyricsBrowseId,
            relatedBrowseId = relatedBrowseId,
            continuation = continuation
        )
    }

    fun parseLyrics(root: JsonObject): LyricsData? {
        val sectionList = root.obj("contents")?.obj("sectionListRenderer")?.arr("contents") ?: return null
        var text: String? = null
        var footer: String? = null

        sectionList.forEach { el ->
            val shelf = el.obj()?.obj("musicDescriptionShelfRenderer") ?: return@forEach
            val body = shelf.obj("description")?.runsText()
            if (!body.isNullOrBlank()) {
                text = body
                footer = shelf.obj("footer")?.runsText()
            }
        }

        val finalBody = text ?: return null
        val lines = finalBody.lines().map { LyricLine(timeMs = null, text = it.trim()) }
        return LyricsData(
            lines = lines,
            source = footer?.ifBlank { "YouTube Music" } ?: "YouTube Music",
            isSynced = false
        )
    }

    fun parseLrcLyrics(lrcText: String, source: String = "LRCLIB"): LyricsData? {
        val regex = Regex("^\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?](.*)$")
        val lines = lrcText.lineSequence()
            .mapNotNull { raw ->
                val match = regex.matchEntire(raw.trim()) ?: return@mapNotNull null
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val ms = when (fracRaw.length) {
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val text = match.groupValues[4].trim()
                LyricLine(timeMs = min * 60_000L + sec * 1_000L + ms, text = text)
            }
            .toList()

        return if (lines.isNotEmpty()) {
            LyricsData(lines = lines, source = source, isSynced = true)
        } else null
    }

    /**
     * Picks the best direct audio adaptive format from a `/player` response.
     * Prefers Opus/WebM or AAC/M4A high-bitrate audio streams with a direct `url`.
     */
    fun parseAudioStream(
        videoId: String,
        root: JsonObject,
        clientName: String,
        nowMs: Long = System.currentTimeMillis()
    ): StreamInfo? {
        val playability = root.obj("playabilityStatus")?.str("status")
        if (playability != null && playability != "OK") {
            return null
        }

        val adaptiveFormats = root.obj("streamingData")?.arr("adaptiveFormats") ?: return null
        val expiresInSec = root.obj("streamingData")?.str("expiresInSeconds")?.toLongOrNull()
        val expiresAtMs = if (expiresInSec != null && expiresInSec > 120L) {
            nowMs + (expiresInSec - 120L) * 1000L
        } else {
            nowMs + InnerTubeConstants.DEFAULT_STREAM_TTL_MS
        }

        val candidates = adaptiveFormats.mapNotNull { el ->
            val fmt = el.obj() ?: return@mapNotNull null
            val url = fmt.str("url") ?: return@mapNotNull null
            val mimeType = fmt.str("mimeType").orEmpty()
            if (!mimeType.startsWith("audio/")) return@mapNotNull null
            val bitrate = fmt.int("bitrate") ?: fmt.int("averageBitrate") ?: 0
            val contentLength = fmt.str("contentLength")?.toLongOrNull()
            // Favor mp4a (broadest ExoPlayer HW compatibility) and opus/webm at high bitrate.
            val codecBonus = when {
                mimeType.contains("mp4a", ignoreCase = true) -> 20_000
                mimeType.contains("opus", ignoreCase = true) -> 15_000
                else -> 0
            }
            Pair(
                bitrate + codecBonus,
                StreamInfo(
                    videoId = videoId,
                    url = url,
                    mimeType = mimeType,
                    bitrate = bitrate,
                    contentLength = contentLength,
                    expiresAtMs = expiresAtMs,
                    clientName = clientName
                )
            )
        }

        return candidates.maxByOrNull { it.first }?.second
    }

    private fun parseSections(contents: JsonArray?): List<HomeSection> {
        val result = mutableListOf<HomeSection>()
        contents?.forEach { el ->
            val obj = el.obj() ?: return@forEach
            obj.obj("musicCarouselShelfRenderer")?.let { carousel ->
                val title = carousel.obj("header")
                    ?.obj("musicCarouselShelfBasicHeaderRenderer")
                    ?.obj("title")?.runsText().orEmpty()
                val items = carousel.arr("contents")?.mapNotNull(::parseCarouselItem).orEmpty()
                if (items.isNotEmpty()) {
                    result += HomeSection(title = title.ifBlank { "Rekomendasi" }, items = items)
                }
            }
            obj.obj("musicShelfRenderer")?.let { shelf ->
                val title = shelf.obj("title")?.runsText().orEmpty()
                val items = parseShelfItems(shelf.arr("contents"))
                if (items.isNotEmpty()) {
                    result += HomeSection(title = title.ifBlank { "Pilihan" }, items = items)
                }
            }
        }
        return result
    }

    private fun parseCarouselItem(element: JsonElement): MediaItemSummary? {
        val obj = element.obj() ?: return null
        obj.obj("musicResponsiveListItemRenderer")?.let { return parseResponsiveListItem(it) }
        obj.obj("musicTwoRowItemRenderer")?.let { return parseTwoRowItem(it) }
        return null
    }

    private fun parseShelfItems(contents: JsonArray?): List<MediaItemSummary> {
        return contents?.mapNotNull { el ->
            el.obj()?.obj("musicResponsiveListItemRenderer")?.let(::parseResponsiveListItem)
        }.orEmpty()
    }

    private fun parseCardShelfTopResult(card: JsonObject): MediaItemSummary? {
        val title = card.obj("title")?.runsText() ?: return null
        val subtitleRuns = card.obj("subtitle")?.runsList().orEmpty()
        val thumbnailUrl = extractBestThumbnail(card.obj("thumbnail"))
        val videoId = card.obj("title")?.arr("runs")?.firstOrNull()?.obj()
            ?.obj("navigationEndpoint")?.obj("watchEndpoint")?.str("videoId")
            ?: card.obj("onTap")?.obj("watchEndpoint")?.str("videoId")
        val browseId = card.obj("onTap")?.obj("browseEndpoint")?.str("browseId")

        return when {
            !videoId.isNullOrBlank() -> {
                val artist = subtitleRuns.firstOrNull { it != "Song" && it != "Lagu" && it != "Video" && !it.contains(":") }
                    .orEmpty().ifBlank { "YouTube Music" }
                val duration = subtitleRuns.lastOrNull { it.matches(DURATION_REGEX) }
                MediaItemSummary.SongItem(
                    Song(
                        id = videoId,
                        title = title,
                        artist = artist,
                        durationText = duration,
                        durationSeconds = Formatters.parseDurationToSeconds(duration),
                        thumbnailUrl = thumbnailUrl
                    )
                )
            }
            !browseId.isNullOrBlank() && browseId.startsWith("UC") -> {
                MediaItemSummary.ArtistItem(
                    Artist(id = browseId, name = title, subscribers = subtitleRuns.lastOrNull(), thumbnailUrl = thumbnailUrl)
                )
            }
            !browseId.isNullOrBlank() && (browseId.startsWith("MPREb_") || browseId.startsWith("OLAK")) -> {
                MediaItemSummary.AlbumItem(
                    Album(id = browseId, title = title, artist = subtitleRuns.getOrNull(1).orEmpty(), thumbnailUrl = thumbnailUrl)
                )
            }
            !browseId.isNullOrBlank() -> {
                MediaItemSummary.PlaylistItem(
                    Playlist(id = browseId, title = title, author = subtitleRuns.getOrNull(1), thumbnailUrl = thumbnailUrl)
                )
            }
            else -> null
        }
    }

    private fun parseTwoRowItem(renderer: JsonObject): MediaItemSummary? {
        val title = renderer.obj("title")?.runsText() ?: return null
        val subtitle = renderer.obj("subtitle")?.runsText().orEmpty()
        val subtitleParts = renderer.obj("subtitle")?.runsList().orEmpty()
        val thumbnailUrl = extractBestThumbnail(renderer.obj("thumbnailRenderer"))

        val nav = renderer.obj("navigationEndpoint")
        val watchId = nav?.obj("watchEndpoint")?.str("videoId")
        val browseEndpoint = nav?.obj("browseEndpoint")
        val browseId = browseEndpoint?.str("browseId")
        val pageType = browseEndpoint?.obj("browseEndpointContextSupportedConfigs")
            ?.obj("browseEndpointContextMusicConfig")?.str("pageType")

        return when {
            !watchId.isNullOrBlank() -> {
                val artist = subtitleParts.firstOrNull { !it.contains("views") && !it.contains("ditonton") }
                    .orEmpty().ifBlank { subtitle.ifBlank { "YouTube Music" } }
                MediaItemSummary.SongItem(
                    Song(id = watchId, title = title, artist = artist, thumbnailUrl = thumbnailUrl)
                )
            }
            pageType == "MUSIC_PAGE_TYPE_ARTIST" || (browseId != null && browseId.startsWith("UC")) -> {
                MediaItemSummary.ArtistItem(
                    Artist(id = browseId ?: return null, name = title, subscribers = subtitle.ifBlank { null }, thumbnailUrl = thumbnailUrl)
                )
            }
            pageType == "MUSIC_PAGE_TYPE_ALBUM" || (browseId != null && browseId.startsWith("MPREb_")) -> {
                val year = subtitleParts.firstOrNull { it.matches(YEAR_REGEX) }
                val artist = subtitleParts.firstOrNull { !it.matches(YEAR_REGEX) && !TYPE_LABELS.contains(it.lowercase()) }
                    .orEmpty().ifBlank { subtitle }
                MediaItemSummary.AlbumItem(
                    Album(id = browseId ?: return null, title = title, artist = artist, year = year, thumbnailUrl = thumbnailUrl)
                )
            }
            !browseId.isNullOrBlank() -> {
                MediaItemSummary.PlaylistItem(
                    Playlist(id = browseId, title = title, author = subtitle.ifBlank { null }, thumbnailUrl = thumbnailUrl)
                )
            }
            else -> null
        }
    }

    private fun parseResponsiveListItem(renderer: JsonObject): MediaItemSummary? {
        val flexColumns = renderer.arr("flexColumns").orEmpty()
        val firstColRuns = flexColumns.getOrNull(0)?.obj()
            ?.obj("musicResponsiveListItemFlexColumnRenderer")?.obj("text")?.arr("runs")
        val title = firstColRuns?.runsText() ?: return null
        val thumbnailUrl = extractBestThumbnail(renderer.obj("thumbnail"))

        val secondaryRuns = flexColumns.drop(1).flatMap { col ->
            col.obj()?.obj("musicResponsiveListItemFlexColumnRenderer")?.obj("text")?.arr("runs")
                ?.mapNotNull { it.obj() } ?: emptyList()
        }
        val secondaryTexts = secondaryRuns
            .mapNotNull { it.str("text")?.trim() }
            .filter { it.isNotBlank() && it != "•" && it != "·" && it != "," && it != "&" }

        val videoId = renderer.obj("playlistItemData")?.str("videoId")
            ?: firstColRuns.firstOrNull()?.obj()?.obj("navigationEndpoint")?.obj("watchEndpoint")?.str("videoId")
            ?: renderer.obj("overlay")?.obj("musicItemThumbnailOverlayRenderer")
                ?.obj("content")?.obj("musicPlayButtonRenderer")
                ?.obj("playNavigationEndpoint")?.obj("watchEndpoint")?.str("videoId")

        val navBrowse = renderer.obj("navigationEndpoint")?.obj("browseEndpoint")
        val browseId = navBrowse?.str("browseId")
        val pageType = navBrowse?.obj("browseEndpointContextSupportedConfigs")
            ?.obj("browseEndpointContextMusicConfig")?.str("pageType")

        val fixedDuration = renderer.arr("fixedColumns")?.firstOrNull()?.obj()
            ?.obj("musicResponsiveListItemFixedColumnRenderer")?.obj("text")?.runsText()
            ?.takeIf { it.matches(DURATION_REGEX) }

        if (!videoId.isNullOrBlank()) {
            var artistId: String? = null
            var artistName: String? = null
            var albumId: String? = null
            var albumName: String? = null

            secondaryRuns.forEach { run ->
                val text = run.str("text")?.trim().orEmpty()
                val ep = run.obj("navigationEndpoint")?.obj("browseEndpoint")
                val id = ep?.str("browseId")
                val pt = ep?.obj("browseEndpointContextSupportedConfigs")
                    ?.obj("browseEndpointContextMusicConfig")?.str("pageType")
                when {
                    pt == "MUSIC_PAGE_TYPE_ARTIST" || (id != null && id.startsWith("UC")) -> {
                        if (artistName == null) {
                            artistName = text
                            artistId = id
                        }
                    }
                    pt == "MUSIC_PAGE_TYPE_ALBUM" || (id != null && id.startsWith("MPREb_")) -> {
                        if (albumName == null) {
                            albumName = text
                            albumId = id
                        }
                    }
                }
            }

            val fallbackArtist = artistName
                ?: secondaryTexts.firstOrNull { !TYPE_LABELS.contains(it.lowercase()) && !it.matches(DURATION_REGEX) && !it.contains("plays", true) && !it.contains("diputar", true) }
                ?: "YouTube Music"
            val duration = fixedDuration ?: secondaryTexts.lastOrNull { it.matches(DURATION_REGEX) }

            return MediaItemSummary.SongItem(
                Song(
                    id = videoId,
                    title = title,
                    artist = fallbackArtist,
                    artistId = artistId,
                    album = albumName,
                    albumId = albumId,
                    durationText = duration,
                    durationSeconds = Formatters.parseDurationToSeconds(duration),
                    thumbnailUrl = thumbnailUrl
                )
            )
        }

        if (!browseId.isNullOrBlank()) {
            return when {
                pageType == "MUSIC_PAGE_TYPE_ARTIST" || browseId.startsWith("UC") -> {
                    MediaItemSummary.ArtistItem(
                        Artist(
                            id = browseId,
                            name = title,
                            subscribers = secondaryTexts.firstOrNull { !TYPE_LABELS.contains(it.lowercase()) },
                            thumbnailUrl = thumbnailUrl
                        )
                    )
                }
                pageType == "MUSIC_PAGE_TYPE_ALBUM" || browseId.startsWith("MPREb_") -> {
                    val year = secondaryTexts.firstOrNull { it.matches(YEAR_REGEX) }
                    val artist = secondaryTexts.firstOrNull { !it.matches(YEAR_REGEX) && !TYPE_LABELS.contains(it.lowercase()) }
                        .orEmpty()
                    MediaItemSummary.AlbumItem(
                        Album(id = browseId, title = title, artist = artist, year = year, thumbnailUrl = thumbnailUrl)
                    )
                }
                else -> {
                    MediaItemSummary.PlaylistItem(
                        Playlist(
                            id = browseId,
                            title = title,
                            author = secondaryTexts.firstOrNull { !TYPE_LABELS.contains(it.lowercase()) },
                            songCountText = secondaryTexts.lastOrNull { it.contains("song", true) || it.contains("lagu", true) || it.contains("view", true) },
                            thumbnailUrl = thumbnailUrl
                        )
                    )
                }
            }
        }
        return null
    }

    private fun parsePlaylistPanel(contents: JsonArray?, target: MutableList<Song>) {
        contents?.forEach { el ->
            val obj = el.obj() ?: return@forEach
            val renderer = obj.obj("playlistPanelVideoRenderer")
                ?: obj.obj("playlistPanelVideoWrapperRenderer")?.obj("primaryRenderer")?.obj("playlistPanelVideoRenderer")
                ?: return@forEach
            val videoId = renderer.str("videoId") ?: return@forEach
            val title = renderer.obj("title")?.runsText() ?: return@forEach
            val longRuns = renderer.obj("longBylineText")?.arr("runs")?.mapNotNull { it.obj() }.orEmpty()
            var artist: String? = null
            var artistId: String? = null
            var album: String? = null
            var albumId: String? = null

            longRuns.forEach { run ->
                val txt = run.str("text")?.trim().orEmpty()
                val ep = run.obj("navigationEndpoint")?.obj("browseEndpoint")
                val id = ep?.str("browseId")
                val pt = ep?.obj("browseEndpointContextSupportedConfigs")
                    ?.obj("browseEndpointContextMusicConfig")?.str("pageType")
                when {
                    pt == "MUSIC_PAGE_TYPE_ARTIST" || (id != null && id.startsWith("UC")) -> {
                        if (artist == null) {
                            artist = txt
                            artistId = id
                        }
                    }
                    pt == "MUSIC_PAGE_TYPE_ALBUM" || (id != null && id.startsWith("MPREb_")) -> {
                        if (album == null) {
                            album = txt
                            albumId = id
                        }
                    }
                }
            }
            val duration = renderer.obj("lengthText")?.runsText()?.takeIf { it.matches(DURATION_REGEX) }
            val finalArtist = artist ?: renderer.obj("shortBylineText")?.runsText().orEmpty().ifBlank { "YouTube Music" }

            target += Song(
                id = videoId,
                title = title,
                artist = finalArtist,
                artistId = artistId,
                album = album,
                albumId = albumId,
                durationText = duration,
                durationSeconds = Formatters.parseDurationToSeconds(duration),
                thumbnailUrl = extractBestThumbnail(renderer)
            )
        }
    }

    private fun extractContinuation(continuations: JsonArray?): String? {
        return continuations?.firstOrNull()?.obj()
            ?.obj("nextContinuationData")?.str("continuation")
            ?: continuations?.firstOrNull()?.obj()
                ?.obj("nextRadioContinuationData")?.str("continuation")
    }

    private fun extractBestThumbnail(container: JsonObject?): String? {
        val thumbs = container?.obj("musicThumbnailRenderer")?.obj("thumbnail")?.arr("thumbnails")
            ?: container?.obj("croppedSquareThumbnailRenderer")?.obj("thumbnail")?.arr("thumbnails")
            ?: container?.obj("thumbnail")?.arr("thumbnails")
            ?: container?.arr("thumbnails")
            ?: return null
        val bestUrl = thumbs.mapNotNull { el ->
            val obj = el.obj() ?: return@mapNotNull null
            val url = obj.str("url") ?: return@mapNotNull null
            val w = obj.int("width") ?: 0
            w to url
        }.maxByOrNull { it.first }?.second
        return Formatters.upgradeThumbnail(bestUrl)
    }

    private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
    private fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray
    private fun JsonObject.str(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull
    private fun JsonObject.int(key: String): Int? = this[key]?.jsonPrimitive?.intOrNull
    private fun JsonObject.long(key: String): Long? = this[key]?.jsonPrimitive?.longOrNull
    private fun JsonElement.obj(): JsonObject? = this as? JsonObject

    private fun JsonObject.runsText(): String {
        val fromRuns = arr("runs")?.runsText()
        if (!fromRuns.isNullOrBlank()) return fromRuns
        return str("simpleText").orEmpty()
    }

    private fun JsonArray.runsText(): String =
        joinToString("") { el -> el.obj()?.str("text").orEmpty() }.trim()

    private fun JsonObject.runsList(): List<String> =
        arr("runs")?.mapNotNull { el ->
            el.obj()?.str("text")?.trim()?.takeIf { it.isNotBlank() && it != "•" && it != "·" }
        } ?: listOfNotNull(str("simpleText")?.trim()?.takeIf { it.isNotBlank() })

    private val DURATION_REGEX = Regex("^\\d{1,2}:\\d{2}(:\\d{2})?$")
    private val YEAR_REGEX = Regex("^(19|20)\\d{2}$")
    private val TYPE_LABELS = setOf("song", "lagu", "video", "album", "single", "ep", "artist", "artis", "playlist")
}
