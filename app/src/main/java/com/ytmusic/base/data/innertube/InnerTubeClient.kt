package com.ytmusic.base.data.innertube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * Low-level HTTP client for YouTube Music InnerTube endpoints (`/youtubei/v1/{endpoint}`).
 * Keeps visitorData cached across requests so personalized home feeds & search continue smoothly.
 */
class InnerTubeClient(
    private val httpClient: OkHttpClient,
    private val config: InnerTubeConfig = InnerTubeConfig(),
    private val json: Json = DefaultJson
) {
    @Volatile
    private var visitorData: String? = null

    suspend fun search(
        query: String,
        params: String? = null,
        continuation: String? = null
    ): JsonObject = post(
        endpoint = "search",
        profile = InnerTubeClientProfile.WEB_REMIX,
        queryParams = continuation?.let { mapOf("ctoken" to it, "continuation" to it, "type" to "next") } ?: emptyMap()
    ) {
        if (continuation == null) {
            put("query", query)
            if (!params.isNullOrBlank()) put("params", params)
        } else {
            put("continuation", continuation)
        }
    }

    suspend fun getSearchSuggestions(query: String): JsonObject = post(
        endpoint = "music/get_search_suggestions",
        profile = InnerTubeClientProfile.WEB_REMIX
    ) {
        put("input", query)
    }

    suspend fun browse(
        browseId: String? = null,
        params: String? = null,
        continuation: String? = null
    ): JsonObject = post(
        endpoint = "browse",
        profile = InnerTubeClientProfile.WEB_REMIX,
        queryParams = continuation?.let { mapOf("ctoken" to it, "continuation" to it, "type" to "next") } ?: emptyMap()
    ) {
        if (!browseId.isNullOrBlank()) put("browseId", browseId)
        if (!params.isNullOrBlank()) put("params", params)
        if (!continuation.isNullOrBlank()) put("continuation", continuation)
    }

    suspend fun next(
        videoId: String,
        playlistId: String? = null,
        continuation: String? = null
    ): JsonObject = post(
        endpoint = "next",
        profile = InnerTubeClientProfile.WEB_REMIX
    ) {
        if (continuation != null) {
            put("continuation", continuation)
        } else {
            put("videoId", videoId)
            put("playlistId", playlistId ?: "RDAMVM$videoId")
            put("enablePersistentPlaylistPanel", true)
            put("isAudioOnly", true)
        }
    }

    suspend fun player(
        videoId: String,
        profile: InnerTubeClientProfile = InnerTubeClientProfile.ANDROID_VR,
        playlistId: String? = null
    ): JsonObject = post(
        endpoint = "player",
        profile = profile,
        includeExtraThirdPartyContext = profile == InnerTubeClientProfile.TV_EMBEDDED
    ) {
        put("videoId", videoId)
        if (!playlistId.isNullOrBlank()) put("playlistId", playlistId)
        put("contentCheckOk", true)
        put("racyCheckOk", true)
    }

    private suspend fun post(
        endpoint: String,
        profile: InnerTubeClientProfile,
        queryParams: Map<String, String> = emptyMap(),
        includeExtraThirdPartyContext: Boolean = false,
        bodyBuilder: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit
    ): JsonObject = withContext(Dispatchers.IO) {
        val urlBuilder = StringBuilder(profile.baseUrl).append(endpoint).append("?prettyPrint=false")
        queryParams.forEach { (k, v) ->
            urlBuilder.append('&').append(k).append('=').append(java.net.URLEncoder.encode(v, "UTF-8"))
        }

        val payload = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", profile.clientName)
                    put("clientVersion", profile.clientVersion)
                    put("hl", config.hl)
                    put("gl", config.gl)
                    profile.osName?.let { put("osName", it) }
                    profile.osVersion?.let { put("osVersion", it) }
                    profile.deviceMake?.let { put("deviceMake", it) }
                    profile.deviceModel?.let { put("deviceModel", it) }
                    profile.androidSdkVersion?.let { put("androidSdkVersion", it) }
                    visitorData?.let { put("visitorData", it) }
                    put("utcOffsetMinutes", 420)
                }
                if (includeExtraThirdPartyContext) {
                    putJsonObject("thirdParty") {
                        put("embedUrl", "https://www.youtube.com/")
                    }
                }
            }
            bodyBuilder()
        }

        val requestBody = payload.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url(urlBuilder.toString())
            .post(requestBody)
            .header("User-Agent", profile.userAgent)
            .header("Origin", profile.origin)
            .header("Referer", profile.referer)
            .header("X-YouTube-Client-Name", profile.clientId)
            .header("X-YouTube-Client-Version", profile.clientVersion)
            .header("Accept-Language", "${config.hl}-${config.gl},${config.hl};q=0.9,en;q=0.8")
            .apply {
                visitorData?.let { header("X-Goog-Visitor-Id", it) }
            }
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("InnerTube [$endpoint / ${profile.clientName}] HTTP ${response.code}: ${raw.take(240)}")
            }
            val parsed: JsonElement = json.parseToJsonElement(raw)
            val obj = parsed.jsonObject
            val newVisitorData = obj["responseContext"]
                ?.jsonObject?.get("visitorData")
                ?.jsonPrimitive?.contentOrNull
            if (!newVisitorData.isNullOrBlank()) {
                visitorData = newVisitorData
            }
            obj
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        val DefaultJson: Json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            explicitNulls = false
        }
    }
}
