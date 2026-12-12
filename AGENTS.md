# AGENTS.md

Commons Needs Photo is a Kotlin Android app that finds nearby Wikidata items without a `P18` image and lets users photograph them and upload the results to Wikimedia Commons. See [README.md](README.md) for the user flows and implementation details.

## Project layout

- `app/src/main/java/com/example/commonsneedsphoto/` contains the app. `MainActivity.kt` hosts Jetpack Compose, `CommonsNeedsPhotoApp.kt` configures app-wide dependencies, and `ui/MainViewModel.kt` coordinates screen state.
- `ui/` contains the map, settings, photo editor, and upload sheet. The map embeds osmdroid.
- `data/network/` handles Wikidata queries and MediaWiki APIs. `data/store/` persists nearby results and exclusions. `data/photo/` handles image processing and editing. `data/upload/` handles WorkManager uploads, retry state, notifications, and Commons wikitext.
- `app/src/test/java/` mirrors the app package structure. Existing HTTP tests use OkHttp MockWebServer.
- `app/build.gradle.kts` configures the app variants. Dependency versions live in `gradle/libs.versions.toml`.

## Build and verify

Use the checked-in Gradle wrapper with Android SDK 36. CI uses JDK 21 and Kotlin targets JVM 17. The app supports API 26 and up.

| Check | Windows PowerShell | macOS/Linux |
| --- | --- | --- |
| Unit tests | `.\gradlew.bat :app:testDebugUnitTest` | `./gradlew :app:testDebugUnitTest` |
| Debug APK | `.\gradlew.bat :app:assembleDebug` | `./gradlew :app:assembleDebug` |

For device checks, run the `app` configuration from Android Studio on an emulator or physical device. The debug application ID is `com.example.commonsneedsphoto.debug`, so it can coexist with the release app. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Behavior to preserve

- Keep new or changed UI strings in both `app/src/main/res/values/strings.xml` and `app/src/main/res/values-ru/strings.xml`.
- Panning, zooming, and recentering the map keep the current search results. Explicit refresh or **Search this area** starts a new search. The saved nearby snapshot retains excluded items so they can be restored without a new query.
- Upload retries resume from the persisted stash offset. Once Commons publishes the file, persist the result before attempting the best-effort Wikidata `P18` edit so a restart can resume without uploading the file again. Report a failed `P18` edit separately from the upload result.
- Keep the photo editor preview and full-resolution export consistent, and carry EXIF and GPS through edits.
- Keep `local.properties`, signing keys, and credentials out of version control. Pushing a `v*` tag triggers the release workflow in `.github/workflows/main.yml`.
