# YtMusicBase — Android Kotlin + Jetpack Compose + Media3 + InnerTube API

Base / source aplikasi musik Android native yang terhubung **langsung ke API YouTube Music (InnerTube)** tanpa server backend terpisah. Cocok dijadikan fondasi (starter codebase) untuk dikembangkan lebih lanjut.

## Fitur Utama

- **Home Feed & Charts (`FEmusic_home` & `FEmusic_charts`)**: Feed beranda, filter mood/genre, dan tangga lagu.
- **Pencarian Lengkap**: Live search suggestions, riwayat pencarian lokal (Room), serta filter **Semua / Lagu / Video / Album / Artis / Playlist**.
- **Halaman Detail Terpadu**: Buka detail **Album**, **Artis**, **Playlist Online**, maupun **Playlist Lokal** dengan tombol *Putar Semua* dan *Acak*.
- **Streaming Audio Background (Media3 + ExoPlayer)**:
  - Menggunakan `MediaSessionService` (notifikasi media, kontrol lock-screen, audio focus, auto-pause saat headset dicabut).
  - Resolusi stream URL lazy melalui `ResolvingDataSource` dengan skema `ytmusic://<videoId>` + cache TTL di memori (`StreamResolver`).
  - Fallback multi-client otomatis (`ANDROID_VR` → `IOS` → `ANDROID` → `TVHTML5_SIMPLY_EMBEDDED_PLAYER`).
- **Lirik & Antrean / Radio (Up Next)**:
  - Lirik tersinkronisasi (auto-scroll + tap-to-seek) via LRCLIB, otomatis fallback ke lirik resmi YouTube Music (`next` → `browse`).
  - Antrean lagu (Queue) dinamis, *Putar Berikutnya*, *Tambah ke Antrean*, dan tombol **Muat Radio** otomatis dari endpoint `next`.
- **Koleksi Lokal (Room Database)**:
  - Lagu favorit
  - Playlist lokal (buat, tambah lagu, hapus lagu, hapus playlist)
  - Riwayat lagu yang baru diputar
  - Riwayat pencarian

## Struktur Proyek

```text
app/src/main/java/com/ytmusic/base/
├── YtMusicApp.kt               # Application class
├── AppContainer.kt             # Manual DI container (mudah diganti Hilt/Koin)
├── MainActivity.kt             # Entry point Compose edge-to-edge
├── core/
│   ├── model/MediaModels.kt    # Model domain (Song, Album, Artist, Playlist, Lyrics, StreamInfo, dll)
│   └── util/Formatters.kt      # Format durasi, upgrade resolusi thumbnail, normalisasi browseId
├── data/
│   ├── innertube/
│   │   ├── InnerTubeModels.kt  # Profil client InnerTube & konstanta browseId
│   │   ├── InnerTubeClient.kt  # HTTP client OkHttp ke /youtubei/v1/* + cache visitorData
│   │   ├── InnerTubeParser.kt  # Parser JSON murni (bisa di-unit-test tanpa Android SDK)
│   │   └── YtMusicRepository.kt# Repository high-level (beranda, cari, detail, lirik, stream)
│   └── local/
│       ├── Entities.kt         # Entitas Room (Favorite, Playlist, RecentPlay, SearchHistory)
│       ├── Daos.kt             # DAO berbasis Flow
│       ├── AppDatabase.kt      # Konfigurasi Room DB
│       └── LibraryRepository.kt# Repository koleksi lokal
├── player/
│   ├── StreamResolver.kt       # Cache TTL & resolver videoId -> URL audio
│   ├── PlaybackService.kt      # Media3 MediaSessionService + ExoPlayer
│   └── PlayerController.kt     # Wrapper StateFlow untuk UI + auto-radio + lirik
└── ui/
    ├── theme/                  # Material 3 dark theme (Color, Type, Theme)
    ├── components/             # ArtworkImage, MediaCard, SongRow, MiniPlayer, Dialog
    ├── navigation/AppNavHost.kt# Bottom nav, NavHost, MiniPlayer, expandable PlayerScreen
    └── screens/                # Home, Search, Detail, Library, Player
```

## Cara Build & Menjalankan

### Android Studio
1. Buka folder `YtMusicBase/` di Android Studio.
2. Tunggu Gradle sync selesai (Android SDK 34, JDK 17+).
3. Jalankan ke emulator atau perangkat Android (minSdk 26 / Android 8.0+).

### CLI (Gradle)
```bash
# Jalankan unit test
gradle testDebugUnitTest

# Build APK Debug
gradle assembleDebug
```
Hasil APK debug: `app/build/outputs/apk/debug/app-debug.apk`.

## Catatan Kustomisasi & Pengembangan

- **Bahasa & Region**: Ubah `InnerTubeConfig(hl = "id", gl = "ID")` di `AppContainer.kt`.
- **Stream Resolution**: Google sesekali memperbarui versi client InnerTube atau menerapkan `signatureCipher` / PoToken. Arsitektur ini mengisolasi logika resolusi URL di `InnerTubeModels.kt` dan `YtMusicRepository.resolveAudioStream()`, sehingga mudah diperbarui atau diintegrasikan dengan extractor pihak ketiga (seperti NewPipeExtractor / backend proxy / Piped).
- **DI**: Saat ini memakai `AppContainer` ringan agar kode mudah dibaca dan cepat di-build. Anda dapat bermigrasi ke Hilt/Koin tanpa mengubah kontrak `YtMusicRepository` atau `LibraryRepository`.
