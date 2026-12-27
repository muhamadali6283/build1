package com.ytmusic.base

import android.content.Context
import com.ytmusic.base.data.innertube.InnerTubeClient
import com.ytmusic.base.data.innertube.InnerTubeConfig
import com.ytmusic.base.data.innertube.InnerTubeYtMusicRepository
import com.ytmusic.base.data.innertube.YtMusicRepository
import com.ytmusic.base.data.local.AppDatabase
import com.ytmusic.base.data.local.LibraryRepository
import com.ytmusic.base.player.PlayerController
import com.ytmusic.base.player.StreamResolver
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit

/**
 * Lightweight manual dependency container so this base stays easy to read and modify.
 * Can be replaced with Hilt or Koin later without changing any feature layer contracts.
 */
class AppContainer(context: Context) {
    val apiHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                })
            }
        }
        .build()

    val streamHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    val innerTubeClient: InnerTubeClient = InnerTubeClient(
        httpClient = apiHttpClient,
        config = InnerTubeConfig(hl = "id", gl = "ID")
    )

    val ytMusicRepository: YtMusicRepository = InnerTubeYtMusicRepository(
        client = innerTubeClient,
        httpClient = apiHttpClient
    )

    val database: AppDatabase = AppDatabase.build(context)

    val libraryRepository: LibraryRepository = LibraryRepository(
        favoriteDao = database.favoriteDao(),
        playlistDao = database.playlistDao(),
        historyDao = database.historyDao()
    )

    val streamResolver: StreamResolver = StreamResolver(ytMusicRepository)

    val playerController: PlayerController = PlayerController(
        context = context.applicationContext,
        ytMusicRepository = ytMusicRepository,
        libraryRepository = libraryRepository,
        streamResolver = streamResolver
    )
}
