package com.ytmusic.base

import com.ytmusic.base.core.model.MediaItemSummary
import com.ytmusic.base.data.innertube.InnerTubeParser
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InnerTubeParserTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parseSearchResults_extractsSongs() {
        val sample = """
            {
              "contents": {
                "tabbedSearchResultsRenderer": {
                  "tabs": [{
                    "tabRenderer": {
                      "content": {
                        "sectionListRenderer": {
                          "contents": [{
                            "musicShelfRenderer": {
                              "contents": [{
                                "musicResponsiveListItemRenderer": {
                                  "playlistItemData": { "videoId": "vid_001" },
                                  "thumbnail": {
                                    "musicThumbnailRenderer": {
                                      "thumbnail": {
                                        "thumbnails": [
                                          { "url": "https://lh3.googleusercontent.com/test=w60-h60-l90-rj", "width": 60, "height": 60 },
                                          { "url": "https://lh3.googleusercontent.com/test=w120-h120-l90-rj", "width": 120, "height": 120 }
                                        ]
                                      }
                                    }
                                  },
                                  "flexColumns": [
                                    {
                                      "musicResponsiveListItemFlexColumnRenderer": {
                                        "text": { "runs": [{ "text": "Komang" }] }
                                      }
                                    },
                                    {
                                      "musicResponsiveListItemFlexColumnRenderer": {
                                        "text": {
                                          "runs": [
                                            { "text": "Song" },
                                            { "text": " • " },
                                            {
                                              "text": "Raim Laode",
                                              "navigationEndpoint": {
                                                "browseEndpoint": {
                                                  "browseId": "UC_ARTIST_1",
                                                  "browseEndpointContextSupportedConfigs": {
                                                    "browseEndpointContextMusicConfig": { "pageType": "MUSIC_PAGE_TYPE_ARTIST" }
                                                  }
                                                }
                                              }
                                            },
                                            { "text": " • " },
                                            { "text": "3:42" }
                                          ]
                                        }
                                      }
                                    }
                                  ]
                                }
                              }]
                            }
                          }]
                        }
                      }
                    }
                  }]
                }
              }
            }
        """.trimIndent()

        val results = InnerTubeParser.parseSearchResults(json.parseToJsonElement(sample).jsonObject)
        assertEquals(1, results.items.size)
        val songItem = results.items.first() as MediaItemSummary.SongItem
        assertEquals("vid_001", songItem.song.id)
        assertEquals("Komang", songItem.song.title)
        assertEquals("Raim Laode", songItem.song.artist)
        assertEquals("UC_ARTIST_1", songItem.song.artistId)
        assertEquals("3:42", songItem.song.durationText)
        assertEquals(222L, songItem.song.durationSeconds)
        assertEquals("https://lh3.googleusercontent.com/test=w544-h544-l90-rj", songItem.song.thumbnailUrl)
    }

    @Test
    fun parseAudioStream_prefersHighestBitrateDirectAudio() {
        val sample = """
            {
              "playabilityStatus": { "status": "OK" },
              "streamingData": {
                "expiresInSeconds": "21600",
                "adaptiveFormats": [
                  { "mimeType": "video/mp4; codecs=\"avc1\"", "bitrate": 1200000, "url": "https://example.com/video.mp4" },
                  { "mimeType": "audio/webm; codecs=\"opus\"", "bitrate": 64000, "url": "https://example.com/low.webm" },
                  { "mimeType": "audio/mp4; codecs=\"mp4a.40.2\"", "bitrate": 128000, "url": "https://example.com/hq.m4a" }
                ]
              }
            }
        """.trimIndent()

        val stream = InnerTubeParser.parseAudioStream(
            videoId = "abc123",
            root = json.parseToJsonElement(sample).jsonObject,
            clientName = "ANDROID_VR",
            nowMs = 1_000L
        )
        assertNotNull(stream)
        assertEquals("https://example.com/hq.m4a", stream?.url)
        assertEquals(128000, stream?.bitrate)
    }

    @Test
    fun parseLrcLyrics_extractsSyncedTimestamps() {
        val lrc = """
            [00:12.50] Baris pertama
            [00:18.00] Baris kedua
            [01:05.250] Baris ketiga
        """.trimIndent()

        val parsed = InnerTubeParser.parseLrcLyrics(lrc)
        assertNotNull(parsed)
        assertTrue(parsed!!.isSynced)
        assertEquals(3, parsed.lines.size)
        assertEquals(12_500L, parsed.lines[0].timeMs)
        assertEquals("Baris pertama", parsed.lines[0].text)
        assertEquals(65_250L, parsed.lines[2].timeMs)
    }

    @Test
    fun parseSearchSuggestions_extractsStrings() {
        val sample = """
            {
              "contents": [{
                "searchSuggestionsSectionRenderer": {
                  "contents": [
                    { "searchSuggestionRenderer": { "suggestion": { "runs": [{ "text": "tulus hati-hati di jalan" }] } } },
                    { "historySuggestionRenderer": { "suggestion": { "runs": [{ "text": "mahalini" }] } } }
                  ]
                }
              }]
            }
        """.trimIndent()

        val suggestions = InnerTubeParser.parseSearchSuggestions(json.parseToJsonElement(sample).jsonObject)
        assertEquals(listOf("tulus hati-hati di jalan", "mahalini"), suggestions)
    }
}
