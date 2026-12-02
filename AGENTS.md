# Repository Guidelines

## Project Structure & Module Organization
- `composeApp/` is the shared Kotlin Multiplatform module: an Android library (AGP 9's `com.android.kotlin.multiplatform.library`, namespace `tj.app.quran_todo.shared`, so its Android resources are `tj.app.quran_todo.shared.R`) and the iOS `ComposeApp` framework.
  - `composeApp/src/commonMain/` holds shared Compose UI and logic (`kotlin/`) plus resources in `composeResources/`.
  - `composeApp/src/androidMain/` contains Android-specific code (including `QuranTodoApplication` and `MainActivity`) and library `res/` (widgets, notification icon, font). It has no build variants: debug-only code does not go here.
  - `composeApp/src/androidHostTest/` (JVM unit tests) and `androidDeviceTest/` (instrumented tests).
  - `composeApp/src/iosMain/` contains iOS-specific Kotlin code.
- `androidApp/` is the Android application (AGP 9, built-in Kotlin): `applicationId`, `versionCode`/`versionName`, signing, R8 (`proguard-rules.pro`), `google-services.json`, Firebase plugins, `AndroidManifest.xml`, app-level `res/` (launcher icon, window themes, backup rules). `androidApp/src/debug/` holds debug-only code (store screenshot hooks `DemoHooks`, `DebugDateReceiver`) that never reaches release.
- `iosApp/` is the native iOS entry point for Xcode/SwiftUI glue.
- Gradle configuration lives in `build.gradle.kts`, `composeApp/build.gradle.kts`, `androidApp/build.gradle.kts`, and `settings.gradle.kts`.
- Room schemas are generated under `composeApp/schemas/`.

## Build, Test, and Development Commands
- `./gradlew :androidApp:assembleDebug` builds the Android debug APK.
- `./gradlew :androidApp:installDebug` installs the debug build on a connected device/emulator.
- `./gradlew :androidApp:bundleRelease` builds the Play AAB (`androidApp/build/outputs/bundle/release/androidApp-release.aab`).
- `./gradlew :composeApp:compileAndroidMain` compiles only the shared Android code; `./gradlew :composeApp:testAndroidHostTest` runs its JVM unit tests.
- `./gradlew build` runs the full Gradle build (all targets configured for the host).
- iOS: open `iosApp/` in Xcode and run the iOS scheme for device/simulator.

## Coding Style & Naming Conventions
- Kotlin code uses standard Kotlin formatting (4 spaces, braces on the same line) and Compose idioms.
- Package naming follows `tj.app.quran_todo` (lowercase with underscores where needed).
- Use PascalCase for classes/composables (e.g., `HomeScreen`), camelCase for functions/vars.

## Testing Guidelines
- No automated tests are currently present.
- When adding tests, place shared tests in `composeApp/src/commonTest/` and platform tests in `composeApp/src/androidHostTest/`, `androidDeviceTest/` or `iosTest/`.
- Typical command: `./gradlew test` (or `./gradlew :composeApp:allTests` for KMP-wide runs).

## Commit & Pull Request Guidelines
- Commit history suggests short, descriptive summaries (often lowercase, sometimes with bullet-style clauses). Keep messages brief and action-oriented.
- PRs should include: a concise description, affected platforms (Android/iOS), and screenshots or screen recordings for UI changes.
- Link related issues or tasks when applicable and mention any schema changes in `composeApp/schemas/`.

## Quran Translations and Tafsirs (mandatory)
Users must never see unreliable or erroneous religious text. Any translation of the meanings or tafsir, in any language, is added or kept only if all of the following hold:
- **Authoritative source only.** The edition is published or reviewed by a recognized body: King Fahd Glorious Quran Printing Complex, the Rowwad Translation Center / QuranEnc, a national religious authority (muftiyat, Diyanet, Kemenag, JAKIM, etc.), Al-Azhar, or a translator widely accepted by Sunni scholars. Unreviewed, amateur, sectarian or controversial editions are not added, and are not made the default. The text must also be ours to ship legally (see `docs/redesign/TRANSLATION_LICENSES.md`: today that means QuranEnc, plus ru.muntahab (Tanzil) and Taqi Usmani (quran.com), owner decision 2026-12-01).
- **Documented reputation.** Before an edition is added, record in `docs/redesign/TRANSLATION_QUALITY.md` who made and reviewed it, who recommends it, known criticism, and the source links. "Popular on some website" is not enough.
- **Automated check passes.** Every edition goes through the translation checker (all 6236 ayahs present; prophet and person names match the Arabic ayah, e.g. Ismail vs Israil in 2:127; no OCR artifacts or mixed alphabets; no ayah numbers or markup inside the text; no unexplained duplicate ayahs). Any hit is resolved before release, not waived silently.
- **Reading check.** Before an edition ships, the fixed sample (Al-Fatiha, 2:124–141, 2:255, 7:54, 19:58, 20:5, 48:10, 112–114) is read for meaning, names and distortions. Owner decision 2026-11-30: a native reader is not available, so a model reads it (`scripts/translations/review_sample.py`, report in `docs/redesign/TRANSLATION_AI_REVIEW_2026-11-30.md`), and every serious finding is confirmed against the text before acting on it. A native reader, when there is one, still takes precedence. Readers can report an error under any ayah ("Error in the translation" opens QuranEnc's remarks form).
- **Text is never edited by us.** An error found in a source text is reported to its publisher (QuranEnc has a correction form). Until it is fixed, the edition is not made the default, and a severe error removes it from the catalog.
- **Defaults are the best edition, not the old one.** If an edition shown to users turns out to have errors, users are moved off it (with a short notice), rather than pinned to it.

## Configuration Notes
- Ensure `local.properties` points to a valid Android SDK path.
- iOS builds require Xcode and CocoaPods tooling as needed by the KMP setup.
