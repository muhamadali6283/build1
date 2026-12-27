package com.ytmusic.base

import com.ytmusic.base.core.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test
    fun formatDurationMs_handlesMinutesAndHours() {
        assertEquals("0:00", Formatters.formatDurationMs(0L))
        assertEquals("3:45", Formatters.formatDurationMs(225_000L))
        assertEquals("1:02:05", Formatters.formatDurationMs(3_725_000L))
    }

    @Test
    fun parseDurationToSeconds_parsesStandardFormats() {
        assertEquals(225L, Formatters.parseDurationToSeconds("3:45"))
        assertEquals(3_725L, Formatters.parseDurationToSeconds("1:02:05"))
        assertEquals(null, Formatters.parseDurationToSeconds("invalid"))
    }

    @Test
    fun upgradeThumbnail_rewritesSizeParameters() {
        val raw = "https://lh3.googleusercontent.com/abc=w120-h120-l90-rj"
        assertEquals(
            "https://lh3.googleusercontent.com/abc=w544-h544-l90-rj",
            Formatters.upgradeThumbnail(raw, 544)
        )
    }

    @Test
    fun toPlaylistBrowseId_prefixesRawPlaylistIds() {
        assertEquals("VLPL123", Formatters.toPlaylistBrowseId("PL123"))
        assertEquals("VLPL123", Formatters.toPlaylistBrowseId("VLPL123"))
        assertEquals("MPREb_abc", Formatters.toPlaylistBrowseId("MPREb_abc"))
    }
}
