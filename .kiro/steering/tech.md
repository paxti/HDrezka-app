---
inclusion: always
---

# Technology & build

## Stack

- **Language:** Kotlin. **UI:** XML layouts + **ViewBinding** (no Jetpack Compose).
- **Architecture:** Model–View–Presenter (see `structure.md`).
- **Async:** Kotlin coroutines — pervasively `GlobalScope.launch` + `withContext(Dispatchers.Main)`.
- **Scraping/HTTP:** Jsoup (`org.jsoup`).
- **TV playback:** ExoPlayer 2.15.1 + Leanback extension. **Mobile playback:** WebView-based.
- **Persistence:** Room (kapt) for bookmarks/watch-later; SharedPreferences via `SettingsData`;
  plain files via `FileManager`.
- **Images:** Glide + Picasso (both present). **Crash/analytics:** Firebase Crashlytics + Analytics.
- **Process restart:** Jake Wharton `ProcessPhoenix` (used when switching device UI mode).

## Toolchain (pin these — do not casually upgrade)

- Gradle **7.5**, Android Gradle Plugin **7.4.2**, Kotlin plugin **1.6.21**.
- `minSdk 26`, `target/compileSdk 33`, `buildToolsVersion 30.0.3`.
- Note the mismatch: `build.gradle` sets `ext.kotlin_version = "1.5.20"` (used only for
  `kotlin-stdlib`), which differs from the 1.6.21 Kotlin plugin. Leave as-is unless intentionally fixing.

## Commands

```bash
./gradlew assembleDebug          # build debug APK
./gradlew installDebug           # build + install on connected device/emulator
./gradlew test                   # JVM unit tests
./gradlew connectedAndroidTest   # instrumented tests (needs device/emulator)
./gradlew lint                   # Android lint
./gradlew clean
```

Run a single unit test: `./gradlew test --tests "com.paxti.hdrezkaapp.SomeTest.method"`.
There are currently **no real tests** — only generated template stubs.

## Build prerequisites (will block a fresh clone)

- **`app/google-services.json` is required and gitignored**, and is NOT in a fresh clone, so the
  build fails until supplied (Firebase plugins are applied in `app/build.gradle`). If Firebase is
  irrelevant to your change and you only need to compile, temporarily remove the `google-services`
  / `firebase-crashlytics` plugin lines — **do not commit that**.
- Release builds use the **debug** signing config and `minifyEnabled false`.

## Networking specifics

- Single HTTP entry point: `BaseModel.getJsoup(link)` — sets the user agent
  (`SettingsData.mobileUserAgent`), a custom `X-App-Hdrezka-App` header, 30s timeout, `ignoreContentType`.
- A custom `controllers/SocketFactory` is installed via `setDefaultSSLSocketFactory`, plus
  `usesCleartextTraffic="true"` + `network_security_config.xml`, to cope with mirror certs.
