# Retro Player

A personal-use, offline-first native Android music player built with Kotlin, Jetpack Compose, and AndroidX Media3 ExoPlayer, styled in a **Retro Industrial × Vintage Mechanical** hardware aesthetic.

## Core Capabilities

- **Local Music Library (`musiclibrary/`)**:
  - Scans device audio via Android `MediaStore` (`mp3`, `flac`, `wav`, `aac`, `m4a`, `ogg`, `opus`) with `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (Android 12 and below).
  - Supports zero-permission fallback and custom imports via Android Storage Access Framework (`OpenMultipleDocuments` & `OpenDocumentTree`) with embedded artwork caching (`MediaMetadataRetriever`).
  - Folder exclusion management, sorting, list/grid toggle, favorites, and custom playlists with Android Photo Picker (`PickVisualMedia`) artwork selection.
- **Media3 Background Playback (`playback/`)**:
  - `RetroMediaService` (`MediaLibraryService`) backed by `ExoPlayer` with audio focus handling, becoming-noisy unplug pause, gapless playback, playback speed (`0.5x–2.0x`), shuffle/repeat modes, and persistent queue/position restore in Room.
- **Hardware Audio FX & Live Spectrum (`audiofx/`)**:
  - Real Android `Equalizer`, `BassBoost`, `Virtualizer`, `LoudnessEnhancer`, and custom Media3 `ChannelBalanceAudioProcessor`.
  - Real-time `Visualizer` FFT VU meter gated behind opt-in `RECORD_AUDIO` runtime permission, plus live `AudioManager` volume control and `AudioDeviceInfo` output inspection.
- **Authorized Online Providers (`onlineproviders/`)**:
  - Modular `MusicProvider` interface featuring an official `JamendoMusicProvider` (Retrofit + Moshi HTTPS v3 API using a user-configured Jamendo `client_id`) alongside honest `SpotifyProviderAdapter` and `AppleMusicProviderAdapter` configuration modules.
- **Offline Vault (`downloads/`)**:
  - Real OkHttp HTTPS streaming downloader with HTTP `Range` resume support, Wi-Fi-only gating, and live `StatFs` storage telemetry.

## Privacy & Permissions

- Local-first and account-free: zero telemetry, zero ads, zero external uploads of your music library.
- Permissions used strictly for requested features: `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` (local library scan), `FOREGROUND_SERVICE_MEDIA_PLAYBACK` & `POST_NOTIFICATIONS` (background playback notification), `RECORD_AUDIO` (optional live VU spectrum), `INTERNET` & `ACCESS_NETWORK_STATE` (user-configured authorized providers & downloads).

## Build & Verify

```bash
./gradlew assembleDebug
./gradlew :app:testDebugUnitTest
```
