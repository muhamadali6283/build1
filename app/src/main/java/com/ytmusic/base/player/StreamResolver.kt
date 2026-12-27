package com.ytmusic.base.player

import com.ytmusic.base.core.model.StreamInfo
import com.ytmusic.base.data.innertube.YtMusicRepository
import kotlinx.coroutines.runBlocking
import java.util.concurrent.ConcurrentHashMap

/**
 * Resolves `videoId` to playable audio stream URLs with an in-memory TTL cache.
 * Can be called synchronously from ExoPlayer's background loader thread via [resolveBlocking].
 */
class StreamResolver(
    private val repository: YtMusicRepository
) {
    private val cache = ConcurrentHashMap<String, StreamInfo>()

    fun resolveBlocking(videoId: String): StreamInfo {
        val now = System.currentTimeMillis()
        val cached = cache[videoId]
        if (cached != null && cached.expiresAtMs > now) {
            return cached
        }
        val fresh = runBlocking {
            repository.resolveAudioStream(videoId).getOrThrow()
        }
        cache[videoId] = fresh
        return fresh
    }

    fun invalidate(videoId: String) {
        cache.remove(videoId)
    }

    fun clear() {
        cache.clear()
    }
}
