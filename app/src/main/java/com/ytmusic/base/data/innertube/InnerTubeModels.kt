package com.ytmusic.base.data.innertube

import kotlinx.serialization.Serializable

/**
 * Supported YouTube InnerTube client profiles.
 * - WEB_REMIX is best for browse, search, charts, lyrics, and watch-next metadata.
 * - ANDROID_VR / IOS / ANDROID / TVHTML5_SIMPLY_EMBEDDED_PLAYER are used for stream URL resolution
 *   because they frequently return direct adaptive audio URLs without web signature ciphering.
 */
enum class InnerTubeClientProfile(
    val clientName: String,
    val clientId: String,
    val clientVersion: String,
    val userAgent: String,
    val baseUrl: String,
    val origin: String,
    val referer: String,
    val osName: String? = null,
    val osVersion: String? = null,
    val deviceMake: String? = null,
    val deviceModel: String? = null,
    val androidSdkVersion: Int? = null
) {
    WEB_REMIX(
        clientName = "WEB_REMIX",
        clientId = "67",
        clientVersion = "1.20241111.01.00",
        userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:131.0) Gecko/20100101 Firefox/131.0",
        baseUrl = "https://music.youtube.com/youtubei/v1/",
        origin = "https://music.youtube.com",
        referer = "https://music.youtube.com/"
    ),
    // Client utama untuk URL audio: tanpa PO token dan tanpa dekripsi signature.
    VISIONOS(
        clientName = "VISIONOS",
        clientId = "101",
        clientVersion = "1.02",
        userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15",
        baseUrl = "https://www.youtube.com/youtubei/v1/",
        origin = "https://www.youtube.com",
        referer = "https://www.youtube.com/",
        osName = "visionOS",
        osVersion = "26.5.23O471",
        deviceMake = "Apple",
        deviceModel = "RealityDevice17,1"
    ),
    ANDROID_VR(
        clientName = "ANDROID_VR",
        clientId = "28",
        clientVersion = "1.65.10",
        userAgent = "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
        baseUrl = "https://www.youtube.com/youtubei/v1/",
        origin = "https://www.youtube.com",
        referer = "https://www.youtube.com/",
        osName = "Android",
        osVersion = "12L",
        deviceMake = "Oculus",
        deviceModel = "Quest 3",
        androidSdkVersion = 32
    ),
    IOS(
        clientName = "IOS",
        clientId = "5",
        clientVersion = "21.02.3",
        userAgent = "com.google.ios.youtube/21.02.3 (iPhone16,2; U; CPU iOS 18_1_0 like Mac OS X;)",
        baseUrl = "https://www.youtube.com/youtubei/v1/",
        origin = "https://www.youtube.com",
        referer = "https://www.youtube.com/",
        osName = "iPhone",
        osVersion = "18.1.0.22B83",
        deviceMake = "Apple",
        deviceModel = "iPhone16,2"
    ),
    ANDROID(
        clientName = "ANDROID",
        clientId = "3",
        clientVersion = "21.02.35",
        userAgent = "com.google.android.youtube/21.02.35 (Linux; U; Android 14; en_US; Pixel 8 Pro) gzip",
        baseUrl = "https://www.youtube.com/youtubei/v1/",
        origin = "https://www.youtube.com",
        referer = "https://www.youtube.com/",
        osName = "Android",
        osVersion = "14",
        deviceMake = "Google",
        deviceModel = "Pixel 8 Pro"
    ),
    TV_EMBEDDED(
        clientName = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
        clientId = "85",
        clientVersion = "2.0",
        userAgent = "Mozilla/5.0 (PlayStation; PlayStation 4/11.00) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/15.4 Safari/605.1.15",
        baseUrl = "https://www.youtube.com/youtubei/v1/",
        origin = "https://www.youtube.com",
        referer = "https://www.youtube.com/"
    )
}

@Serializable
data class InnerTubeConfig(
    val hl: String = "id",
    val gl: String = "ID"
)

object InnerTubeConstants {
    const val HOME_BROWSE_ID = "FEmusic_home"
    const val EXPLORE_BROWSE_ID = "FEmusic_explore"
    const val CHARTS_BROWSE_ID = "FEmusic_charts"
    const val MOODS_BROWSE_ID = "FEmusic_moods_and_genres"
    const val NEW_RELEASES_BROWSE_ID = "FEmusic_new_releases"
    const val DEFAULT_STREAM_TTL_MS = 5 * 60 * 60 * 1000L // 5 hours safety margin (YT URLs expire ~6h)
}
