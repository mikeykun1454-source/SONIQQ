# SONIQ — Your Music. Your World.

Native Android Music Player built with **Kotlin**, **Jetpack Compose**, **Material 3**, **AndroidX Media3 (ExoPlayer + MediaLibraryService)**, **Room**, **DataStore**, **Hilt**, and **iOS-inspired Liquid Glass** design.

> **Important Note on Build Environment:** This cloud workspace does not include Java, Gradle, or the Android SDK, so an APK could not be compiled directly here. This repository is a **complete, build-ready Android Studio project** with an automated **GitHub Actions APK workflow** (`.github/workflows/android.yml`) that compiles unit tests and builds an installable APK on GitHub's runners.

---

## Key Features

- **Offline Local Music Player**: Scans device audio via `MediaStore` (MP3, AAC, WAV, FLAC, OGG, M4A, and OPUS where supported by device codecs). Supports background playback via `MediaSessionService` / `MediaLibraryService`, lock-screen & notification controls, Bluetooth/headphone buttons, audio focus, Android Auto browse tree, and Home Screen Mini Player widget.
- **Liquid Glass Dual-Theme UI**: Dark (AMOLED Black, Midnight Purple, Electric Lavender, Soft Blue), Light (Snow White, Soft Silver, Lavender Tint), and System Default modes. Dynamic accent color extraction from album artwork using `AndroidX Palette`, configurable glass intensity, and Reduced Motion mode.
- **Bilingual Localization**: Full runtime **English** and **Bengali (`বাংলা`)** support using `AppCompatDelegate.setApplicationLocales` and Android `res/values-bn/strings.xml`.
- **Modular Legal Online Streaming**:
  - **Audius Open Catalog** (`https://api.audius.co` — official public Discovery API, no key required).
  - **Jamendo API v3.0** (`https://api.jamendo.com/v3.0` — Creative Commons catalog requiring your own developer Client ID, encrypted in Android Keystore).
  - **Direct HTTPS Streams** — Play your own authorized HTTPS audio URLs without scraping, DRM bypass, or fabricated catalogs.
- **Real Audio Effects Engine**: Wraps Android's real `Equalizer`, `BassBoost`, `Virtualizer`, `LoudnessEnhancer`, and `Visualizer` APIs attached to ExoPlayer's `audioSessionId`. Reports actual hardware capability flags and active output route via `AudioManager.getDevices`.
- **Smart & Custom Playlists**: Create, rename, delete, reorder, backup (JSON export), and restore (JSON import) via Android Storage Access Framework. Smart views for Favorites, Recently Added, Most Played, and Recently Played.
- **Lyrics System**: Plain text and `[mm:ss.xx]` synchronized LRC parser, local Room editing, and optional public HTTPS lookup via `LRCLIB`.
- **Management & Search**: Global search across local + online sources with search history, duplicate detection, folder exclusion, safe local metadata/artwork overrides (does not alter original audio files), and share sheet integration.

---

## Project Structure

```
SONIQ/
├── .github/workflows/android.yml      # Automated GitHub Actions APK build
├── app/
│   ├── build.gradle.kts               # App module build & optional release signing
│   ├── proguard-rules.pro             # R8 rules for Serialization, Retrofit, Room
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml    # Minimal permissions, Media3 service, widget, Auto
│       │   ├── java/com/soniq/music/
│       │   │   ├── MainActivity.kt
│       │   │   ├── SoniqApplication.kt
│       │   │   ├── core/              # Theme, Liquid Glass, DI, Security, Format/Locale utils
│       │   │   ├── data/              # MediaStoreScanner, LyricsParser, DuplicateDetector, DataStore, Repos
│       │   │   ├── database/          # Room Entities, DAOs, Migrations, JSON BackupManager
│       │   │   ├── domain/            # Models & Repository interfaces
│       │   │   ├── navigation/        # Compose Navigation + Floating Liquid Nav Bar
│       │   │   ├── notifications/     # AppWidgetProvider & BroadcastReceiver
│       │   │   ├── permissions/       # API-version-aware permission helper
│       │   │   ├── player/            # MediaLibraryService, PlayerController, AudioEffectsManager, Palette
│       │   │   ├── streaming/         # Audius, Jamendo, Direct HTTPS providers
│       │   │   └── ui/                # ViewModels, Components, and 12 Compose Screens
│       │   └── res/                   # EN/BN strings, themes, icons, widget layout, XML configs
│       ├── test/                      # JUnit unit tests (FormatUtils, LyricsParser, DuplicateDetector)
│       └── androidTest/               # Instrumented Room database test
├── gradle/
│   ├── libs.versions.toml             # Pinned compatible dependency catalog
│   └── wrapper/gradle-wrapper.properties
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew / gradlew.bat
└── README.md
```

---

## Build Instructions (Automated APK via GitHub Actions)

1. Extract `SONIQ-android-project.zip` and create a new GitHub repository.
2. Upload all files inside `SONIQ/` to the root of the repository (ensure `.github/workflows/android.yml` is preserved).
3. Open your repository on GitHub and go to the **Actions** tab.
4. Select **Android Build (SONIQ APK)** and click **Run workflow** (it also runs automatically on pushes to `main`/`master`).
5. Wait for the build to complete (typically 4–6 minutes).
6. Download the **SONIQ-debug-apk** artifact, unzip it, copy the `.apk` to your Android phone (Android 8.0 / API 26 or newer), and install it (enable "Install unknown apps" when prompted).

### Optional Signed Release APK Secrets
To build a signed Release APK automatically in GitHub Actions, add these Repository Secrets under **Settings → Secrets and variables → Actions**:
- `RELEASE_KEYSTORE_BASE64` — Base64-encoded `.jks` keystore file
- `RELEASE_KEYSTORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`
- `JAMENDO_CLIENT_ID` *(optional)* — Baked in at build time if desired; users can also enter it directly inside the app under Provider Setup.

---

## Build Instructions (Local Android Studio)

1. Open the `SONIQ/` folder in **Android Studio Ladybug (2024.2+)** or newer with **JDK 17**.
2. Wait for Gradle Sync (if prompted, Android Studio will download Gradle 8.9 and generate `gradle/wrapper/gradle-wrapper.jar`).
3. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. The debug APK will be written to `app/build/outputs/apk/debug/app-debug.apk`.
5. Run unit tests via `gradle :app:testDebugUnitTest`.

---

## Permissions Explained

| Permission | Purpose |
| :--- | :--- |
| `READ_MEDIA_AUDIO` (API 33+) / `READ_EXTERNAL_STORAGE` (API 26–32) | Scan and play music files stored on your device. |
| `POST_NOTIFICATIONS` (API 33+) | Display persistent playback controls in the notification shade & lock screen. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK` / `WAKE_LOCK` | Keep music playing smoothly in the background or with the screen off. |
| `MODIFY_AUDIO_SETTINGS` | Attach Equalizer, Bass Boost, Virtualizer, and LoudnessEnhancer effects. |
| `RECORD_AUDIO` | Required by Android's `Visualizer` API to read live playback waveform data. Requested **only** when you tap "Enable Live Waveform" inside Equalizer. Playback works normally if denied. |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Used strictly for optional legal online streaming (Audius, Jamendo, Direct HTTPS) and optional LRCLIB lyrics lookup. |

No Contacts, SMS, Location, Camera, or Accessibility permissions are requested.

---

## Streaming Provider Setup

1. **Audius Open Catalog**: Ready out of the box. Uses `https://api.audius.co` dynamic discovery hosts over HTTPS.
2. **Jamendo API v3.0**: Register a free developer app at [developer.jamendo.com](https://developer.jamendo.com), copy your Client ID, open **Streaming → Settings → Provider Setup** inside SONIQ, and save it. Stored encrypted via Android Keystore (`EncryptedSharedPreferences`).
3. **Direct HTTPS Streams**: Paste any legal direct HTTPS audio URL (`.mp3`, `.aac`, `.ogg`, `.flac`, `.m3u8`). Non-HTTPS URLs are blocked by both code validation and `usesCleartextTraffic="false"`.

---

## Known Device-Dependent Limitations

- **Equalizer / BassBoost / Virtualizer**: Android manufacturers expose varying audio effect implementations; some Bluetooth/USB DAC routes bypass system DSP effects. SONIQ queries actual hardware support flags and disables unavailable sliders rather than simulating fake controls.
- **Audio Codecs**: MP3, AAC, WAV, FLAC, OGG, M4A, and OPUS depend on the Android OS version and hardware decoder support of your specific device.
- **Visualizer**: Android's `Visualizer` API requires `RECORD_AUDIO` permission and may return silence on protected or certain vendor audio routes.
- **Gradle Wrapper JAR**: Because this project was generated in an environment without Java/Gradle, `gradle/wrapper/gradle-wrapper.jar` is not pre-committed. The GitHub Actions workflow uses `gradle/actions/setup-gradle@v4` with Gradle 8.9 directly, and Android Studio generates the JAR automatically if desired.

---

## Troubleshooting

- **No local songs appear**: Ensure storage permission is granted in Android Settings → Apps → SONIQ → Permissions, check that your folders aren't excluded under Library → Folders, and lower **Settings → Minimum Track Duration** if you have short clips.
- **Online streaming fails**: Verify internet access; public Audius discovery nodes can occasionally rate-limit or be temporarily unreachable. Offline playback continues uninterrupted.
- **Background playback stops on aggressive OEM phones**: Set SONIQ's battery optimization to **Unrestricted** in Android System Settings.
