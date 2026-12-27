package com.ytmusic.base.core.util

import java.util.Locale

object Formatters {
    fun formatDurationMs(ms: Long): String {
        if (ms <= 0L) return "0:00"
        val totalSeconds = ms / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun parseDurationToSeconds(text: String?): Long? {
        if (text.isNullOrBlank()) return null
        val clean = text.trim()
        val parts = clean.split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> null
        }
    }

    /**
     * Upgrades Googleusercontent / YT Music thumbnail URLs to a crisper square resolution.
     */
    fun upgradeThumbnail(url: String?, sizePx: Int = 544): String? {
        if (url.isNullOrBlank()) return null
        return when {
            url.contains("lh3.googleusercontent.com") || url.contains("yt3.ggpht.com") -> {
                url.replace(Regex("=w\\d+-h\\d+[^&]*"), "=w$sizePx-h$sizePx-l90-rj")
                    .replace(Regex("=s\\d+[^&]*"), "=s$sizePx-l90-rj")
            }
            url.startsWith("//") -> "https:$url"
            else -> url
        }
    }

    /**
     * Extracts a YouTube playlist browseId prefix cleanly ("VL" is required by InnerTube browse).
     */
    fun toPlaylistBrowseId(rawId: String): String {
        return when {
            rawId.startsWith("VL") || rawId.startsWith("MPREb_") || rawId.startsWith("UC") -> rawId
            rawId.startsWith("PL") || rawId.startsWith("RD") || rawId.startsWith("OLAK") -> "VL$rawId"
            else -> rawId
        }
    }
}
