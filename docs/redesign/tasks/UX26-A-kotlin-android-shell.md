# UX26-A: shared Kotlin base and Android shell (wave 0, runs first)

Read `docs/redesign/tasks/UX26-RULES.md` first, then §1, §3, §5, §7 of `docs/redesign/UX26_PLAN.md`.

Every other package builds on your contracts. Keep the APIs exactly as named below (Swift sees them through SKIE). If a name clashes with existing code, pick the closest name and say so in the report.

## You own

- `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/state/UiPrefs.kt`. You are its only editor in the whole wave, so add every key below now.
- `composeApp/src/commonMain/kotlin/tj/app/quran_todo/common/settings/AppSettings.kt` and the reading-size constants.
- `commonMain/.../ui/navigation/MainTab.kt` and its test.
- New `commonMain/.../ui/navigation/DeepLink.kt` and its test.
- `commonMain/.../ui/navigation/Dest.kt`.
- `commonMain/.../ui/i18n/TabsCopy.kt`.
- `commonMain/.../ui/i18n/FeaturesCopy.kt` (new).
- `commonMain/.../ui/features/FeatureCatalog.kt` (new).
- `commonMain/.../common/voice/live/SessionFollower.kt` and its test.
- New `commonMain/.../common/voice/VoiceAllowance.kt` and its test.
- `composeApp/src/iosMain/kotlin/tj/app/quran_todo/bridge/IosCopy.kt`.
- Android:
  - `composeApp/src/androidMain/AndroidManifest.xml` (intent-filter);
  - `ui/QuranHifzApp.kt`, `ui/navigation/**`, `ui/theme/**`;
  - `MainActivity` (deep link intents);
  - a placeholder `ui/features/FeaturesScreen.kt` and a placeholder `ui/settings/TextSizeScreen.kt`. Package E replaces both later, so keep them tiny.
  - In `ui/settings/SettingsScreen.kt`, only what you need to host it as a tab root (no back arrow when it is a tab).
- `docs/redesign/GLOSSARY.md`.

## Tasks

### 1. UiPrefs keys

Use the existing patterns: `MutableStateFlow` plus setter, `SettingTelemetry.logIfChanged` where settings are logged, and the `KEY_*` constants.

- `uiTextStep: StateFlow<Int>` (0..5, default 0) and `setUiTextStep(Int)`, clamped. 0 means as in the system; 1..5 means larger. Add a top-level `val UI_TEXT_SCALES = listOf(1.0f, 1.15f, 1.3f, 1.5f, 1.75f, 2.0f)` for Android and `fun uiTextStepCount(): Int`.
- Translation text size: default 16→18, range 13–26 → 13–34. Keep stored values (clamped).
- Arabic reading size (`AppSettings.readingFontSize`, `UserSettingsStorage`): default 28→32, range 22–40 → 22–60. Put the min/max/default in one shared Kotlin object `ReadingSizes` (MIN, MAX, DEFAULT, TRANSLATION_MIN, TRANSLATION_MAX, TRANSLATION_DEFAULT). Then iOS `ReadingPrefs` and Android can read them. Do not edit Swift, but update the Android call sites that hardcode 22/40.
- Feature intros:
  - `featureIntrosSeen: StateFlow<Set<String>>`;
  - `isFeatureIntroSeen(id: String): Boolean`;
  - `markFeatureIntroSeen(id: String)`;
  - `resetFeatureIntros()`.

  Store them as one string set or comma list. If the backup or transfer code (`ui/settings/TransferSettings.kt`, `hifz/backup/BackupFormat.kt`) already carries UiPrefs values, add this set. If not, don't, and say so.
- Voice allowance storage:
  - `voiceCheckDay: Long` (epoch day) and `voiceCheckCount: Int` with internal setters;
  - used by `VoiceAllowance`.

### 2. `MainTab.Settings`

- Add it as the 4th case, after Progress, with a screen name constant in `AnalyticsScreens` (`tab_settings`).
- Fix the exhaustive `when`s: Android `MainTabBar.kt`, `MainTabs.kt`, and `MainTabTest`.
- Back from Settings leads to Quran, like the other tabs.
- `TabsCopy.tabSettings` in 5 languages.

### 3. Android shell

- **4 tabs:** Коран, Урок, Прогресс, Настройки. Bottom bar icon: settings gear.
- **Settings tab root.** The existing Settings screen (`ui/settings/SettingsScreen.kt`) becomes the root of the Settings tab, with no back arrow.
- **Opening Settings from elsewhere.** Every place that navigated to `Dest.Settings` now switches to the Settings tab instead. Search for it. The Settings children (downloads, about, sources, notes…) stay pushed destinations.
- **Gears.** Remove the gear entries on the Quran/Lesson tab top bars, if any.
- **New `Dest` entries:**
  - `Dest.Features` (catalog) and `Dest.TextSize` (text and font screen), with placeholder screens wired in the NavHost;
  - check that `Dest.Feed(surah, ayah)` is wired with its arguments.

### 4. Android text size

In `ui/theme/` (the `QhTheme` root), wrap the content so that:

```kotlin
CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * UI_TEXT_SCALES[step]))
```

`step` comes from `UiPrefs.uiTextStep`.

Raise the Android base type sizes in `QhTypography.kt`: body 17 sp, callout 15, label 14, overline 12. Keep the scale's other steps proportional, and look at the screens you touch for clipping.

### 5. Deep links, one parser for both platforms

New `ui/navigation/DeepLink.kt`. iOS `Router.swift` (package C) will call it; Android `MainActivity` and `QuranHifzApp` use it now.

```kotlin
enum class DeepLinkKind {
    QURAN, LESSON, PROGRESS, SETTINGS, SETTINGS_TEXT, FEATURES, DOWNLOADS, ABOUT, SOURCES, NOTES, PLAN, KHATM,
    RAMADAN, RAMADAN_NIGHTS, RAMADAN_PRAYERS, RAMADAN_SUMMARY, SEASON, TARAWIH, DRILL, QUIZ, ANALYTICS,
    READER, FOLLOW, FEED, WALLPAPER, LISTEN, MUSHAF, TAFSIR,
}
data class DeepLinkTarget(val kind: DeepLinkKind, val surah: Int? = null, val ayah: Int? = null, val page: Int? = null) {
    val tab: MainTab // the tab the target lives on
}
object DeepLink {
    const val SCHEME = "quranhifz"
    fun parse(url: String): DeepLinkTarget?
    fun build(target: DeepLinkTarget): String
}
```

What `parse` must accept:
- Everything iOS accepts today (see `iosApp/iosApp/App/Router.swift`, `func open(url:)`), including `reader/2/255` and `reader?surah=2&ayah=255`.
- The new paths: `settings/text`, `features`, `notes`, `ramadan/prayers`, `ramadan/summary`, `feed`, `feed/2/255`, `follow/67/1`, `mushaf/<page>`, `tafsir/2/255`.

It rejects anything invalid: a surah outside 1..114, an ayah below 1 or above the surah's length if a length table is available in commonMain, or a page outside 1..604. Tests cover every kind and the bad cases.

On Android:
- an intent-filter `VIEW`/`DEFAULT`/`BROWSABLE` with `android:scheme="quranhifz"` on the launcher activity;
- handle it in `onCreate`/`onNewIntent`: clear the back stack to the tab root, switch tab, then push the `Dest`;
- map every kind to an existing Android screen. Kinds without an Android screen (TARAWIH, WALLPAPER) go to the closest tab root.

### 6. Voice contracts (shared engine, iOS uses them)

- **`SessionFollower`:**
  - add `wordInAyah: Int` to its state: the 0-based index of the current word inside the current ayah, which `describe()` already computes privately;
  - add a constructor parameter `endSurah: Int? = null`. When it is set, filling stops at the end of that surah, and the state reports `finished = true` when the last word of that surah is reached;
  - tests in `commonTest/.../voice/live/SessionFollowerTest.kt`.
- **`common/voice/VoiceAllowance.kt`:**

  ```kotlin
  class VoiceAllowance(prefs: UiPrefs, private val perDay: Int = 1) {
      fun remaining(today: Long): Int
      fun canUse(today: Long): Boolean
      fun use(today: Long)
  }
  ```

  Plus a Koin binding next to the other shared singletons, and a way for Swift to reach it (`IosUi`-style accessor or Koin helper, whatever the repo uses), with tests.

### 7. Feature catalog and intro texts (both platforms render these)

- **`ui/features/FeatureCatalog.kt`:**

  ```kotlin
  enum class FeatureSection { LEARN, READ, KHATM_SEASONS, SOUND, DATA }
  enum class FeatureId(val key: String) { ... }
  data class FeatureInfo(val id: FeatureId, val section: FeatureSection, val ios: Boolean, val android: Boolean,
                         val iosPlus: Boolean, val link: DeepLinkTarget?)
  object FeatureCatalog {
      fun forIos(): List<FeatureInfo>
      fun forAndroid(): List<FeatureInfo>
  }
  ```

  The features:

  | Section | Features |
  |---|---|
  | LEARN | LESSON «Урок дня», PLAN «Мой план», LISTEN_OLD (the lesson's «Слушать старое» repetition), QUIZ «Тест», HARD_PLACES «Трудные места», CHECK «Проверьте себя», RECITE_ALOUD «Прочитать вслух» (iOS, Plus with one free use per day), SIMILAR «Похожие аяты», REPORT «Отчёт для устаза» |
  | READ | READER (reading a surah), MUSHAF (pages), FOLLOW «Следить за чтением» (iOS, free), VOICE_CHECK «Проверьте себя голосом» (iOS, one free per day), MEANINGS «Смыслы: аят за аятом», TAFSIR, TAJWEED, WORD_MEANINGS, NOTES «Мои заметки», WALLPAPER (iOS) |
  | KHATM_SEASONS | KHATM «Хатм», RAMADAN, TEN_NIGHTS «Последние десять ночей», KHATM_PRAYERS «Хатм по намазам», RAMADAN_SUMMARY «Итоги Рамадана», TARAWIH «Таравих со мной» (iOS), SEASONS (Friday Al-Kahf, the night Al-Mulk, the Hijri months) |
  | SOUND | RECITERS (player, echo, speed), DOWNLOADS |
  | DATA | REMINDERS, BACKUP, ICLOUD (iOS), WIDGETS |

  Check each against the code so the flags are true. For example, the Android widget exists but has only the lesson. The links use `DeepLinkTarget`.
- **`ui/i18n/FeaturesCopy.kt`**, in the same style as the other Copy files: an `@Immutable` data class built per `AppLanguage`, plus a top-level `fun featuresCopy(language: AppLanguage): FeaturesCopy` and the Composable accessor the repo uses. It holds:
  - `catalogTitle` «Возможности», `catalogSubtitle`, `howItWorks` «Как это работает», `start` «Начать», `open` «Открыть», `showTipsAgain` «Показать подсказки снова», `iosOnly`/`plusBadge` words;
  - section titles;
  - for every `FeatureId`: `title(id)`, `oneLine(id)` (what it is, one line, plain words, no jargon), and `steps(id): List<String>` (exactly 3 short steps for how it works).

  Write the Russian first, warm and plain, like a teacher explaining to a grandparent. Then en, tg, uz, tr. Mark tg/uz/tr for native review in the KDoc.

  The required phrasings:
  - TARAWIH: «Отмечайте каждую ночь, что прочитал имам, — приложение ведёт хатм за Рамадан»; mention «Слушать имама (бета)» on iOS.
  - MEANINGS: «Листайте вверх, как ленту: один аят и его смысл на экране».
  - FOLLOW: what it does, plus the honest line from `IOS_PRO_PLAN.md §6.6`.
  - LESSON: the three blocks (Новое: слушать → читать → вспомнить; Недавнее; Старое).
- Expose `featuresCopy` and `tabSettings` to Swift the way `IosCopy.kt` exposes the others.

### 8. Glossary

Apply the naming table of plan §7 to `docs/redesign/GLOSSARY.md`: one term per feature, what it replaces, the five languages if known. Do not rename strings in other packages' Copy files; they do that.

## Done when

- The common rules build/test command passes (all tests green, new tests added).
- The iOS build passes. Adding `MainTab.Settings` may break exhaustive Swift switches over `MainTab`. Fix only those Swift lines, with the smallest change (a `default`/`.settings` case), and report them.
- Android on device: 4 tabs, and Settings is a tab. `adb shell am start -a android.intent.action.VIEW -d "quranhifz://reader/2/255"` would route correctly; it's enough that the code path is unit-tested, as you cannot run an emulator.
