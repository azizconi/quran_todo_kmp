# Этап 2 — архитектура (цели, 3 вкладки, «Сегодня»)

> 28.11.2026. План архитектора; решения по §6 приняты по умолчанию: метка Hifz+ только на iOS и только у карточек, ведущих в Hifz+; кольцо «Учить» следует за завершением урока, «6 мин» лишь показывается (шаговик — этап 4); страница засчитывается после остановки на ней (debounce, как сохранение места); цели и карточки — только на устройстве (без копии/iCloud) в этапе 2; «Мои суры» и «Слушать» — этап 4; строка в «Что нового» о новых вкладках — да.

## Phase 2 architecture: goals, 3 tabs, «Сегодня»

### What exists now (read-only survey)
- **Tabs.** `MainTab` {Quran, Lesson, Progress, Settings} is used on Android by `MainTabs.kt`, `MainTabBar.kt` and `QuranHifzApp.kt` (the tab is saved as an ordinal). On iOS, `AppTab` in `Router.swift` maps by **rawValue → `MainTab.allCases[rawValue]`**, so changing the order of the Kotlin enum crashes iOS at runtime, not at compile time. `DeepLinkTarget.tab` is hard-wired to Lesson and Progress.
- **Goals.** `UiPrefs.onboardingGoals` holds the strings read, listen, memorize. Onboarding writes either {memorize} or {read, listen}. `HomeStateBuilder.lessonFirst` reads them.
- **Daily progress.**
  - **No per-day reading or meaning log exists.** The only position stores are `UiPrefs.saveLastRead`, called from `MushafViewModel.commitPage` (debounced) and `ReaderViewModel.commitVisibleAyah`, and `UiPrefs.saveFeedIndex`, called from `FeedViewModel.persist/flushPlace`.
  - The khatm has a per-day record: `KhatmProgress.readDays` and `Khatm.status(...) == DoneToday`.
  - The lesson has everything needed: `hifz.lesson(ticker.day)` gives `LessonPlan.isComplete / totalMinutes / remainingMinutes / paused / hasPlan`, and `LessonCardBuilder` gives `LessonCardState`.
- **Shared transitions.**
  - Android already has `HeroCard` using `SharedKeys.surahContainer(origin, surah)`, which matches `ReaderHeader`, and `LessonCard`/`LessonScreen` sharing `SharedKeys.LessonCard`. Both helpers turn themselves off under reduced motion.
  - iOS has zoom only for pushed routes. The lesson `fullScreenCover` has no zoom.
- **Ayah of the day** exists only in Swift (`Features/Widgets/DayAyah.swift`).
- **Wiring facts.** Android registers view models again in `androidMain/ui/di/UiModules.kt`. The Xcode project uses synchronized folders, so new Swift files need no pbxproj edits. Sync and backup (`BackupSettings`) carry only a subset of settings.

### 1. Data model (commonMain, new package `ui/today/`)
- **`Goal`** enum: READ("read"), MEANING("meaning"), MEMORIZE("memorize").
- **`GoalMeasure`**:
  - pages per day 1..20, default 2
  - meaning ayahs 1..50, default 5
  - lesson minutes 3..30, default 6
- **`GoalsState(enabled: Set<Goal>, pages, ayahs, minutes, explicit: Boolean)`.**
- **`TodayPrefs(KeyValueStore)`** uses the same file as `UiPrefs.PREFS_NAME`. It is registered as a single in `SharedUiModule`, `UiModules.kt` and `IosUiPlatformModule`. Keys:
  - goals: `goals_enabled`, `goal_pages`, `goal_ayahs`, `goal_minutes`
  - card layout: `today_cards` (comma list of card keys, absent means derived)
  - tabs: `tab_today_visible` (default true), `tab_today_first` (default true)
  - daily activity: `day_activity_day`, `day_pages`, `day_meaning`
  - tip: `use_days`, `use_last_day`, `today_tip_dismissed`
  - celebration: `goals_all_done_day`

  Everything is device-local in phase 2.
- **Migration (pure).** `GoalsResolver.resolve(stored, onboardingGoals, hasPlan, hasKhatm)`:
  - If `goals_enabled` is stored, it wins.
  - Otherwise: onboarding memorize → MEMORIZE; read or listen → READ; an existing hifz plan → MEMORIZE; an existing khatm → READ.
  - Nothing at all → {READ, MEANING}.
  - The result is derived on every read until the person saves once, so no async migration step is needed.
- **`DailyActivity`.**
  - It resets lazily when the epoch day changes. It records:
    - distinct mushaf pages: `MushafViewModel.commitPage(page)`, and the text reader through `MushafPages.pageOf(surah, ayah)` in `commitVisibleAyah`;
    - distinct global ayah indexes viewed in «Смыслы»: `FeedViewModel` when the pager settles (the same moment as `persist`);
    - an opened tafsir: `TafsirViewModel` init.
  - Lists are capped at 604 and 6236 entries.
- **`GoalRings.of(goals, activity, lesson: LessonPlan?, khatm: KhatmState?, today)` → `GoalStripUi(rings, allDone, welcomeBack)`.**
  - READ: done = max(pagesToday) ≥ measure, or `Khatm.status == DoneToday`.
  - MEANING: distinct ayahs today / measure.
  - MEMORIZE:
    - fraction = (total − remaining) / total; ✓ when `isComplete`;
    - Paused shows «пауза» and counts as satisfied;
    - NoPlan shows a ring with «Составить план».
  - `allDone` requires every enabled ring to be satisfied. `welcomeBack` reuses `hifz.returnInfo`.
- **`TodayCardId`** (key, goal): continue(null), khatm(READ), meaning_feed(MEANING), day_ayah(MEANING), lesson(MEMORIZE), plan(MEMORIZE), review(MEMORIZE), progress(MEMORIZE), notes(null).
  - Season is automatic and not in the library.
  - «Мои суры» and «Слушать» wait for phase 4 (to confirm with the owner).
- **`TodayLayout`** (pure):
  - `default(goals)`:
    - MEMORIZE on: lesson, continue, plan, then the READ/MEANING cards, then review, progress;
    - otherwise: continue, khatm, meaning_feed, day_ayah.
  - `visible(stored, goals)` filters out cards of disabled goals; the data stays.
  - Also `remove`, `move(from, to)`, `moveUp/Down/First`, `enable(goal)` (inserts the missing default cards of that goal), `addable(...)`. Unknown keys are dropped.
- **`TabConfig`.**
  - New identity enum **`TabId` {TODAY, QURAN, SETTINGS}** (with screenName), so the old `MainTab` keeps compiling.
  - `order()` is [T, Q, S], [Q, T, S] or [Q, S]. `launchTab()` is the first visible tab. `backTarget(selected)`.
  - `resolve(TabId)` maps TODAY → QURAN when Today is hidden.
- **`TodayViewModel`** (hifz, uiPrefs, todayPrefs, activity, ticker, HomeViewModel, IslamicCalendar) → `TodayUi`:
  - date line with the Hijri date and its offset;
  - `HorizonPhase` (dawn/day/sunset/night from the minute of day);
  - `GoalStripUi`; visible cards; `editing`; `tipVisible` (third distinct day of use and not dismissed); `empty`;
  - `continueArabic`, the Arabic text of the last-read ayah.

  It also exposes the setters. The card contents reuse `HomeUiViewModel` (continue, lesson, plan row) and the existing khatm and season models.
- **Other shared pieces:**
  - `QuranStrip.of(continueItem, lessonCard, goals, todayVisible)` gives the 0–2 rows for the Quran tab when Today is hidden;
  - a Kotlin `DayAyah` with the same table and stride as the Swift one;
  - `TodayCopy` in five languages: all strings, with plurals through `russianPlural`.
  - `TabsCopy.tabToday`.
  - `Dest.Memorize` and `Dest.MyGoals`.
  - Deep link kinds TODAY ("today"), MEMORIZE ("memorize") and GOALS ("settings/goals").
  - a new `DeepLinkTarget.home: TabId`.
  - `AnalyticsScreens` gains TAB_TODAY, MEMORIZE and MY_GOALS.
- **Tests (commonTest):** GoalsResolver matrix, measure clamps and defaults, DailyActivity (rollover, dedupe, caps), GoalRings (every LessonCardState, khatm DoneToday, allDone), TodayLayout (defaults per goal set, filter, re-enable, moves), TabConfig, TodayTip day count, DeepLink parse/build round-trip with the new kinds, a DayAyah golden list matching Swift, and TodayCopy (non-empty in 5 languages, no «бесплатно / без рекламы / free / no ads», no stars).

### 2. Screens
- **Today (both platforms).** Top to bottom:
  1. Large title «Сегодня», a date subtitle, «Изменить» in the trailing slot.
  2. Horizon band, hidden at accessibility text sizes.
  3. Goal strip; tapping it opens «Мои цели».
  4. Cards in the person's order: Continue shows the real mushaf line.
  5. Season card.
  6. One-time tip.
- **Edit mode:**
  - cards wiggle and get «−»;
  - «+ Добавить карточку» opens a sheet with the addable cards grouped by goal and a link to «Мои цели»;
  - the last row is the «Вкладка «Сегодня» — показывать» toggle.
- **Long press** offers «Изменить экран», «Убрать карточку» and «Переместить» (up / down / first). On iOS this is a `contextMenu` with preview; on Android a `DropdownMenu` with the LONG_PRESS haptic. The same actions are exposed as accessibility actions.
- **Empty state:** «Скрыть вкладку «Сегодня»? Приложение будет открываться на «Коране»» with the buttons [Скрыть] and [Добавить карточку].
- **«Мои цели» sheet** (medium/large detent; `ModalBottomSheet` on Android): one row per goal with a toggle and a stepper (reuse `ValueStepper.kt`). Memorize shows «Урок ≈ N мин» with «Изменить план ›» instead of a stepper. Footer: «Данные не стираются».
- **`MyGoalsScreen`** (Settings → «Мои цели и экран», first row): the same form, plus «Вкладки» (show Today, first tab Today/Коран, a mini tab-bar preview) and «Заучивание ›».
- **«Заучивание» (`Dest.Memorize`, a pushed screen):** today's LessonTab content (lesson card, «Мой план», «Тест», «Как устроен урок»), then a «Прогресс ›» row that pushes the existing Progress screen (`ProgressTabRoot` / `ProgressScreen(onBack=…)`). The khatm and season cards move to Today.
- **Quran tab:** the `LessonStrip` disappears when Today is visible. When Today is hidden, a `QuranStrip` shows «Продолжить · …» and, for Memorize, «Урок на сегодня · 6 мин». A strip that is «done» opens Заучивание.

### 3. Navigation and deep links
- **Home tab** means the first visible tab (Today, or Quran when Today is hidden).
- **Mapping:**

| Link | Lands on |
|---|---|
| today | home tab |
| quran | Quran tab |
| lesson | lesson cover / `Dest.Lesson` over the home tab |
| memorize | home tab + [Memorize] |
| plan, quiz, khatm, ramadan* | home tab, same stacks as today |
| progress | home tab + [Progress] |
| drill | home tab + [Progress, HardDrill] |
| analytics | home tab + [Progress, ProgressDetails] |
| settings/goals | Settings + [MyGoals] |
| all other settings links | unchanged |

- **Also update:** Android `ReminderTarget.Season`, which currently selects Lesson, goes to the home tab. iOS `WhatsNewSheet` calls `in: .lesson`. `AnalyticsScreen` and `ProgressTab` call `in: .progress`; these drop the explicit tab.
- **iOS Router:**
  - `AppTab` {today, quran, settings} mapped **by name** to `TabId`; paths today/quran/settings; new `Route.memorize`, `.progress`, `.myGoals`.
  - `openLesson(zoomSource:)`; a `zoomSources[Route]` map set by `openReader(…, zoomID:)`, so the zoom also survives the Pages-mode reroute to `.mushaf`.
  - The `TabView` is built from `TabConfig.order()`.
- **Android:** `MainTabs` takes `tabs: List<TabId>` and adds `composable<Dest.Memorize>`, `<Dest.Progress>` and `<Dest.MyGoals>`. `DeepLinkRoute.tab` becomes `TabId`.

### 4. Motions (reduce motion = 150 ms fade, no wiggle, no zoom)

| # | iOS | Android |
|---|---|---|
| 1 | Card `.qhZoomSource(QhZoomID.continueReading)`; `ZoomDestination` reads `router.zoomSources`; off when `qhReduceMotion` | `HeroCard` with origin `Origin.TODAY`: the key already matches `ReaderHeader` |
| 2 | Cover content `.navigationTransition(.zoom(sourceID: router.lessonZoomSource, in:))`; `.tick` | `SharedKeys.LessonCard` on the Today card only; Memorize passes `sharedKey = null` |
| 4 | `Circle().trim` + `.animation(QhMotion spring, value:)`, `.contentTransition(.numericText(value:))`, the model starts from the last shown value; `.segment` when a ring completes | `animateFloatAsState(spring)` + `AnimatedCounter`; SEGMENT_TICK |
| 5 | `PhaseAnimator` (rings shrink → gold capsule line → text); `.success` once per day (`goals_all_done_day`) | `updateTransition(allDone)`; CONFIRM |
| 7 | `.rotationEffect(±1.2°)` `.easeInOut(0.13).repeatForever`, random phase; reduced: stroke frame; `.tick` on entering | `rememberInfiniteTransition` → `graphicsLayer.rotationZ`; reduced: border |
| 8 | `List` + `.onMove`, `.segment` on drop; context-menu moves | long-press drag in `LazyColumn`, `animateItem()`, scale 1.03 + elevation; LONG_PRESS on start, SEGMENT_TICK per swap |
| 9 | `withAnimation(QhMotion.snappy)` on the tab array; `.tick` | items in `AnimatedVisibility` (shrinkHorizontally + fade) |
| 12 | `MeshGradient` 3×2 in `TimelineView(.periodic(by:60))`; static under reduce motion | `Brush` + `animateColorAsState` |

### 5. Packages (strict ownership)
**K lands first, alone.**
- **Owns in commonMain:**
  - new: `ui/today/*`, `ui/i18n/TodayCopy.kt`;
  - edits: `TabsCopy.kt`, `Dest.kt`, `DeepLink.kt` (add only), `MainTab.kt` (untouched until Z), `AnalyticsCatalog.kt`, `SharedUiModule.kt`, `MushafViewModel.kt`, `ReaderViewModel.kt`, `FeedViewModel.kt`, `FeedBindings.kt`, `TafsirViewModel.kt`;
  - tests in commonTest.
- **Owns in iosMain:** `IosCopy.kt`, `IosUi.kt`, `IosUiPlatformModule.kt`.
- **Owns in androidMain:** `ui/di/UiModules.kt`.
- **Contract files K creates:**
  - Android: `ui/today/TodayActions.kt` (frozen), stub `TodayScreen.kt` and `MyGoalsScreen.kt` (handed to A1); `home/components/LessonCard.kt` gets `sharedKey: String? = SharedKeys.LessonCard`; `motion/SharedKeys.kt`.
  - iOS: `Bridge/Copy.swift` (+`today`); `Features/Today/TodayContract.swift` with the `TodayActions` closures (frozen); stub `TodayScreen.swift` and `MyGoalsScreen.swift` (handed to I1); `Features/Home/LessonCardView.swift` gets `zoomSourceID: String? = nil`.
- **K checks:** gradle tests + assemble + `compileKotlinIosSimulatorArm64` + xcodebuild.

**Four packages in parallel after K:**
- **A1 (Android Today):** `ui/today/` UI files only: TodayScreen, GoalStrip, TodayCards, TodayReorder, AddCardSheet, GoalsSheet, MyGoalsScreen, HorizonBand, TodayTip.
- **A2 (Android shell):**
  - `navigation/MainTabs.kt`, `MainTabBar.kt`, `DeepLinkNavigation.kt` (+ `DeepLinkRoutesTest`);
  - `QuranHifzApp.kt`;
  - `home/LessonTab.kt` → new `memorize/MemorizeScreen.kt`;
  - `progress/ProgressScreen.kt`, `home/QuranTab.kt`, `home/components/LessonStripCard.kt`, `settings/SettingsScreen.kt`.
- **I1 (iOS Today):** `Features/Today/*` except `TodayContract.swift`.
- **I2 (iOS shell):**
  - `App/Router.swift`, `App/QuranHifzApp.swift`;
  - `Shell/MainTabs.swift`, `ZoomTransition.swift`, `MiniPlayerSlot.swift`;
  - `Home/LessonTab.swift` → `Features/Memorize/MemorizeScreen.swift`;
  - `Progress/ProgressTab.swift`, `Progress/Analytics/AnalyticsScreen.swift`, `WhatsNew/WhatsNewSheet.swift`;
  - `Home/QuranTab.swift`, `QuranTabParts.swift`, `Settings/SettingsScreen.swift`.
- **Rules:** I1 and A1 call only `TodayActions`, Kotlin and the existing views (read-only). They never touch `Router` or `NavController`.
- **Merge order:** K → A1 → A2 → I1 → I2 → **Z**.
- **Z (cleanup):** remove `MainTab.Lesson/Progress` and `DeepLinkTarget.tab`; update `MainTabTest`, `LessonStripTest` and `AnalyticsCatalogTest`.

### 6. Risks and open decisions for the owner
1. **Hifz+ badges on Today cards** (APP_SPEC §13 p.2): proposal is to badge only cards that open Hifz+ screens on iOS, with no badge on Android.
2. **Memorize measure.** Minutes are a result of the plan. Proposal: the ring follows lesson completion and «6 мин» is only shown; the stepper lands in phase 4 together with the plan editor.
3. **What counts as a page read.** Proposal: a debounced rest on the page. Fast scrolling can inflate the count; a dwell threshold of about 15 s is an option.
4. **Goals, card order and tabs stay out of backup and iCloud in phase 2.** Adding them later needs a tolerant `BackupSettings` field.
5. **Ayah of the day** is in two copies (Swift widget and Kotlin); the golden test guards against drift.
6. **Duplicate shared-element or zoom keys** while Memorize sits over Today: handled through the `sharedKey` and `zoomSourceID` params.
7. **Android Pages mode.** Continue opens `Dest.Mushaf`, which has no shared key yet; there it falls back to a slide.
8. **iOS `List` edit mode** gives no per-shift haptic during a drag.
9. **Deferred cards** «Мои суры» and «Слушать» (phase 4?).
10. **Existing users lose the Lesson and Progress tabs** in an update: a one-time What's-new line?

### Critical Files for Implementation
- /Users/azizjon/projects/quran_todo_kmp/composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/navigation/DeepLink.kt
- /Users/azizjon/projects/quran_todo_kmp/composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/home/HomeUiViewModel.kt
- /Users/azizjon/projects/quran_todo_kmp/iosApp/iosApp/App/Router.swift
- /Users/azizjon/projects/quran_todo_kmp/iosApp/iosApp/Features/Shell/MainTabs.swift
- /Users/azizjon/projects/quran_todo_kmp/composeApp/src/androidMain/kotlin/tj/app/quran_todo/ui/QuranHifzApp.kt

---

# Приложение: контракт пакета K (слит, 1ac08e2)

Package K is done and committed as 1ac08e2 on the worktree branch (reset to redesign/android 9f11cb8 first, nothing pushed). Everything builds. Gradle `testDebugUnitTest`, `assembleDebug` and `compileKotlinIosSimulatorArm64` pass (about 2420 tests, 0 failures). `linkDebugFrameworkIosSimulatorArm64` and `xcodebuild` (iosApp, generic iOS Simulator) report BUILD SUCCEEDED. The xcodebuild derived data is deleted.

## Public API

All Kotlin below is in package `tj.app.quran_todo.ui.today` (commonMain) unless noted.

**Goals**
- `enum Goal(key) { READ, MEANING, MEMORIZE }`, with `Goal.decode(text)`, `Goal.encode(set)` and `Goal.fromKey`.
- `GoalMeasure` holds `PAGES_MIN/MAX/DEFAULT` 1/20/2, `AYAHS` 1/50/5 and `MINUTES` 3/30/6, plus the clamps `pages()`, `ayahs()`, `minutes()`.
- `GoalsState(enabled: Set<Goal>, pages, ayahs, minutes, explicit)`, with `has(goal)` and `ordered`.
- `GoalsResolver.resolve(stored: Set<Goal>?, onboardingGoals: Set<String>, hasPlan, hasKhatm): Set<Goal>`. A stored set wins; otherwise the onboarding goals, plan and khatm signals are added together; if none apply it falls back to {READ, MEANING}.
- `GoalsResolver.state(settings, onboardingGoals, hasPlan, hasKhatm)` returns a `GoalsState`.

**Prefs and activity**
- `TodayPrefs(KeyValueStore)` exposes `settings: StateFlow<TodaySettings>` and these setters: `saveGoals(set)`, `setPages`, `setAyahs`, `setMinutes`, `saveCards(list)`, `resetCards()`, `setTodayVisible`, `setTodayFirst`, `recordUseDay(day)`, `dismissTip()`, `markAllDone(day)`.
  - Keys are exactly those in the plan.
  - `TodaySettings` carries `storedGoals`, `pages`, `ayahs`, `minutes`, `storedCards`, `todayVisible`, `todayFirst`, `useDays`, `useLastDay`, `tipDismissed`, `allDoneDay`, and a `tabs: TabConfig` getter.
- `TodayTip.countUse(useDays, lastDay, today)` and `TodayTip.visible(useDays, dismissed)`; the tip shows from the third distinct day.
- `DailyActivity(prefs: TodayPrefs, today: () -> Int)` has `state: StateFlow<DayActivityState>`, `recordPage(page)`, `recordMeaningIndex(feedIndex)` and `recordMeaning(surah, ayah)`.
  - `DayActivityState(day, pages: Set<Int>, ayahs: Set<Int>)` has `on(today)`, which gives an empty day when the stored day is old.
  - Lists are capped at 604 and 6236.

**Rings**
- `GoalRings.of(goals: GoalsState, activity: DayActivityState, lesson: LessonPlan?, khatm: KhatmState?, today: Int, returnInfo: ReturnInfo? = null): GoalStripUi`.
- `GoalStripUi(rings, allDone, welcomeBack)`.
- `GoalRingUi(goal, fraction, current, target, state: RingState, minutesLeft)`, with `satisfied`.
- `RingState { ACTIVE, DONE, PAUSED, NO_PLAN, PLAN_FINISHED }`.
- Rings are ordered MEMORIZE, READ, MEANING (`GoalRings.Order`).

**Cards and tabs**
- `TodayCardId(key, goal?) { CONTINUE, KHATM, MEANING_FEED, DAY_AYAH, LESSON, PLAN, REVIEW, PROGRESS, NOTES }`.
- `TodayLayout` has `default`, `visible`, `decode`, `encode`, `remove`, `move`, `moveUp`, `moveDown`, `moveFirst`, `add`, `enable(stored, goal)`, `addable(shown, goals): List<AddableGroup(goal?, cards)>` and `commit`.
- `TabId { TODAY, QURAN, SETTINGS }` with `key`, `screenName` and `fromKey`.
- `TabConfig(todayVisible = true, todayFirst = true)` has `order()`, `launchTab()`, `backTarget(selected): TabId?`, `resolve(id)` and `restore(key)`.
- `DayAyah.pick(epochDay): DayAyah.Ref(surah, ayah)`, plus `refs` and `STRIDE = 11`. The golden test matches the Swift table, which has 62 entries.
- `QuranStrip.of(continueItem: ContinueUi?, lessonCard: LessonCardUi?, goals: Set<Goal>, todayVisible): List<QuranStripRow>`. Rows are `Continue(item)` and `Lesson(minutes, done)`. A done lesson row should open Memorize.

**TodayViewModel**
- Constructor: `(hifz, uiPrefs, todayPrefs, activity, ticker, home: HomeViewModel, calendar: IslamicCalendar, debugDay: StateFlow<Int?> = MutableStateFlow(null), minuteOfDay)`.
- `ui: StateFlow<TodayUi>` with these fields:
  - `loaded`, `today`, `date: TodayDate(epochDay, weekday /*0=Mon*/, hijri: HijriDate)`
  - `horizon: HorizonPhase { DAWN, DAY, SUNSET, NIGHT }`
  - `goals`, `strip`, `cards`, `addable`, `editing`, `tipVisible`, `empty`
  - `continueArabic: String?`, `dayAyah`, `tabs: TabConfig`, `allDoneCelebrated`
- Actions:
  - Edit mode: `startEditing`, `finishEditing`, `toggleEditing`.
  - Goals: `setGoalEnabled(goal, enabled)`, `setPages`, `setAyahs`, `setMinutes`.
  - Cards: `removeCard`, `addCard`, `moveCard(from, to)`, `moveCardUp`, `moveCardDown`, `moveCardFirst`, `resetCards`.
  - Tabs: `setTodayTabVisible` (hiding also ends edit mode), `setTodayTabFirst`.
  - Tip and celebration: `dismissTip`, `markAllDoneCelebrated`.

**TodayCopy** (`ui/i18n/TodayCopy.kt`, 5 languages)
- Functions: `todayCopy(lang)`, `rememberTodayCopy()`.
- Strings and builders:
  - `title`, `dateLine(weekday, HijriDate)`, `weekdayName`, `hijriMonthName`, `horizonDescription`
  - `cardTitle`, `cardHint`, `continueFresh`, `meaningToday`
  - `goalName`, `ringName`, `ringValue(ring)`, `ringDescription`, `allDoneLine`, `welcomeBack`, `welcomeBackBody`, `stripHint`
  - `edit`, `done`, `editScreen`, `addCard`, `removeCard`, `removeCardDescription`, `move*`, `showTabToggle`, `addSheetEmpty`, `addGroupAny`, `addSheetGoalsLink`
  - `emptyTitle`, `emptyBody`, `emptyHide`, `tipText`, `tipClose`
  - `myGoalsTitle`, `myGoalsScreenTitle`, `pagesPerDay`, `ayahsPerDay`, `lessonMinutes`, `changePlan`, `goalsFooter`, `tabsSection`, `firstTab`, `tabsHint`, `memorizeTitle`
  - `quranStripLesson`, `quranStripLessonDone`, `whatsNewTabsLine`
- `TabsCopy.tabToday` is added.

**Navigation and analytics**
- New `DeepLinkKind` values `TODAY`, `MEMORIZE`, `GOALS`. They parse and build as `today`, `memorize` and `settings/goals`.
- `DeepLinkTarget.home: TabId`. The old `tab` still works, and the new kinds map to Quran, Lesson and Settings there.
- `Dest.Memorize` and `Dest.MyGoals` are added; `Dest.Progress` already existed.
- `AnalyticsScreens.TAB_TODAY` ("today"), `MEMORIZE` ("memorize"), `MY_GOALS` ("my_goals").

**Activity hooks**
- `MushafViewModel`, `ReaderViewModel`, `FeedViewModel` and `TafsirViewModel` take a new last constructor parameter `activity: DailyActivity? = null`.
  - Mushaf calls `recordPage` in `commitPage`.
  - Reader calls `recordPage(MushafPages.pageOf(...))` in `commitVisibleAyah`.
  - Feed calls `recordMeaningIndex` in `persist`, the same moment the place is saved.
  - Tafsir calls `recordMeaning` in `init`.
- All DI sites pass `activity = get()`.

**Android contract**
- `TodayActions` is a data class of lambdas, all with defaults, and has `TodayActions.None`.
  - `openReader: (ContinueUi) -> Unit`
  - `openLesson`, `openMemorize`, `openPlan`, `openProgress`, `openKhatm`, `openKhatmPicker`, `openNotes`, `openMyGoals`: `() -> Unit`
  - `openFeed(surah: Int, ayah: Int)`, where 0, 0 continues from where the feed stopped
  - `openDayAyah(surah, ayah)`
  - `openMushaf(page: Int)`
  - `openSeason: (SeasonCard) -> Unit`
  - `todayTabVisibleChanged(visible: Boolean)`: the screen writes through the view model first, then calls this so the shell can move to the Quran tab.
- Stub signatures:
  - `TodayScreen(actions: TodayActions, modifier: Modifier = Modifier, contentPadding: PaddingValues = PaddingValues(), viewModel: TodayViewModel = koinViewModel())`
  - `MyGoalsScreen(actions: TodayActions, onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: TodayViewModel = koinViewModel())`
- `LessonCard` gained `sharedKey: String? = SharedKeys.LessonCard`, and the shared-bounds modifier is skipped when it is null.
- `SharedKeys` already had `ContinueReading`; I added `GoalStrip` and `todayCard(key)`.
- DI: `todayUiModule` in `UiModules.kt` registers `TodayPrefs` and `DailyActivity` as singles and `TodayViewModel` as a view model.

**iOS**
- `IosUi.today()` returns a `TodayViewModel`. New singletons: `IosUi.todayPrefs` and `IosUi.dailyActivity`.
- `IosCopy.todayCopy()` is added, and `Copy.swift` has `copy.today`.
- `TodayPrefs` is bound in `iosUiPlatformModule`. `DailyActivity` and `TodayViewModel` are in `sharedUiModule`.
- Swift `TodayActions` is a struct with `var` closures that have defaults, plus `static let none`:
  - `openReader: (ContinueUi, String?) -> Void`: place and zoomID
  - `openLesson: (String?) -> Void`: zoomSource
  - `openMemorize`, `openPlan`, `openProgress`, `openKhatm`, `openKhatmPicker`, `openNotes`, `openMyGoals`: `() -> Void`
  - `openFeed(surah, ayah)`, `openDayAyah(surah, ayah)`
  - `openMushaf(page)`
  - `openSeason(SeasonCard)`
  - `todayTabVisibleChanged(Bool)`
- Stub inits: `TodayScreen(actions: TodayActions)` and `MyGoalsScreen(actions: TodayActions)`.
- `LessonCardView` gained `var zoomSourceID: String? = nil`, unused for now.

## Deviations from the plan
1. **Two files outside my scope were edited**, with a one-line change each. The new `DeepLinkKind` values made an exhaustive Kotlin `when` and a Swift `switch` fail to compile.
   - `DeepLinkNavigation.kt` maps `TODAY`, `MEMORIZE` and `GOALS` to an empty stack.
   - `Router.swift` adds `case .today, .memorize, .goals: break`.
   - A2 and I2 should overwrite these.
2. The date line has no "offset" field. The Hijri day already includes the person's correction, and `IslamicCalendar.offset` is private.
3. `TodayViewModel` takes an extra optional `debugDay`, so it matches the khatm card.
4. In the iOS `TodayActions`, `openReader` and `openLesson` take zoom ids, to match the router's `zoomSources`.
5. `TodayLayout.commit` keeps the cards of disabled goals at their original positions.
6. `GoalRings.of` takes an optional `returnInfo`. `welcomeBack` is true when the days missed reach `WelcomeBack.MIN_MISSED_DAYS` (2), the lesson was not started today, and every ring is untouched.
7. `NO_PLAN` is not satisfied, so a person with Memorize on and no plan never gets `allDone`.

## Tests
Added in commonTest:
- `GoalsTest`, `DailyActivityTest`, `GoalRingsTest`, `TodayLayoutTest`
- `TabConfigTest`, `DayAyahTest` (golden table plus picks generated from the Swift file)
- `TodayStateTest` (HorizonPhase, QuranStrip)
- `TodayDeepLinkTest`, `TodayCopyTest`
- `TodayCopyTest` covers all five languages, non-empty, no «бесплатно», «без рекламы», "free", "no ads", and no star shapes.

Early runs showed one failure: my own star check matched "Start" in "Start with Al-Fatihah". I changed it to match the whole word "star" only, and the later runs passed.
## Итог (28.11.2026)

**Сборки и тесты.** Android: юнит-тесты и сборка проходят. iOS: сборка и 51 тест, 0 ошибок.

**Проверено вручную:**
- Симулятор iPhone 17 (iOS 26):
  - «Сегодня»: режим «Изменить» с покачиванием, «−» и ручками; лист «Мои цели», где кольца меняются сразу;
  - ссылки `quranhifz://settings/goals` и `quranhifz://memorize`;
  - скрытие «Сегодня»: вкладок две, на «Коране» строка «Урок на сегодня»;
  - тёмная тема, самый крупный текст.
- Эмулятор Android 15: «Сегодня», правка, лист целей, тёмная тема, шрифт 2×.

**Найдено и исправлено при проверке:**
- iOS: строка урока на «Коране» не появлялась, когда «Сегодня» скрыта. `.task` висел на пустом `Group`, поэтому данные «Сегодня» не загружались.

**Ревью дизайнера: 25 замечаний, исправлены все.** Главное:
- **Цифры урока.** Минуты урока на iOS берутся из плана (было выдуманное «≈ 6 мин»). Везде одна форма «≈5 мин». Без плана показывается «Составить план».
- **Кольца.** Предел размера на крупном тексте, кольцо слева, текст справа. Единый вид на обеих платформах: значок цели в центре, сверху значение «1 из 2 стр.», снизу название; готово — зелёным.
- **Порядок целей** одинаковый: Учить, Читать, Понимать.
- **Карточки:**
  - урок: зум из карточки (движение №2) и заголовок «Урок на сегодня»;
  - «Продолжить» на iOS как на «Коране», плюс строка аята;
  - «−» не закрывает текст;
  - на Android видимая ручка перетаскивания.
- **Повторы убраны.** Двойной отклик при скрытии вкладки на iOS. Повтор «Продолжить» на «Коране» на Android.
- **Пустой экран.** Кольца остаются; режим правки сам выходит.
- **Без солнца с лучами.** Значок вкладки — календарь, у «Аята дня» — книга.
- **Горизонт** стал тонкой полосой. Дата под заголовком на обеих платформах.
- **Предпросмотр панели** выглядит как панель. У строки настроек есть сводка.
- **Тексты:** «Показывать вкладку «Сегодня»», «джумада-ль-ахира», «3 из 5 аятов сегодня».

**Осталось на следующие этапы (пакет Z):**
- убрать старые `MainTab.Lesson/Progress` и `DeepLinkTarget.tab`;
- общий HomeModel для оболочки и «Сегодня» на iOS;
- лист «Что нового» на самом крупном тексте;
- у «Аята дня» только ссылка, без текста;
- карточка «Повторение» открывает урок.
