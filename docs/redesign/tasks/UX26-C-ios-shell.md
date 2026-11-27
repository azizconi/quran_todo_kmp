# UX26-C: iOS shell, 4 tabs, glass, covers and deep links (wave 0, after A is merged)

Read `docs/redesign/tasks/UX26-RULES.md` first, then §1 and §2 of `docs/redesign/UX26_PLAN.md`.

Package A is already merged into `redesign/android`. It gives you:
- `MainTab.Settings`;
- `DeepLink.parse(url:)` / `DeepLinkTarget` / `DeepLinkKind`;
- `Dest.Features` / `Dest.TextSize`;
- `TabsCopy.tabSettings`.

Package B is merged too, or is being merged right before you start. It gives you the system-native components, `QhBottomBar`, `.qhGlass`, and the text-size root. Read their code before you start.

## You own

- `iosApp/iosApp/App/Router.swift`
- `iosApp/iosApp/Features/Shell/**`: `MainTabs.swift`, `MiniPlayerSlot.swift` and the others in that folder.

**Allowed outside:** one-line call-site changes where a screen pushes `.lesson` or opens settings through a function you remove or rename. Prefer keeping the old function names working so you need none of these. List any you make.

## Tasks

### 1. Four tabs

Коран / Урок / Прогресс / Настройки.

- **`AppTab`:** add `.settings` (rawValue 3 maps to `MainTab.Settings`).
- **Settings tab:** the root is the existing `SettingsScreen` in its own `NavigationStack(path: router.settingsPath)`. Use the SF Symbol `gearshape` and the label `copy.tabs.tabSettings`, exposed by A through `IosCopy`.
- **Settings routes:** `.settings`, `.downloads`, `.privacy`, `.sources`, `.notes`, plus the new `.features` and `.textSize`. They live on the Settings stack. `Router.push(.settings)` from anywhere now means "switch to the Settings tab and pop it to root".
- **`openStack`:** fix it. Today it puts settings on the Lesson stack (`Router.swift`, `openStack`); route those to the Settings stack.
- **New routes `.features` and `.textSize`:** their `screen()` can show the existing `ComingSoon` view for now. Package E replaces those two lines; tell them where in your report. Map them to `DestFeatures` / `DestTextSize`.
- **Gears:**
  - Remove the Quran tab toolbar gear (`Features/Home/QuranTab.swift` — owned by package H; leave it, H removes it).
  - Remove the Lesson tab gear (`Features/Home/LessonTab.swift` — owned by D; leave it).
  - Make sure both still compile if they keep calling `router.push(.settings)`: it now switches tab.

### 2. Native tab bar and glass

- **Solid tab bar:** remove the forced `.toolbarBackground(qh.colors.surface, for: .tabBar)` and `.visible`. Remove the `.background(qh.colors.bg)` behind the `TabView`.
- **iOS 26:** `.tabBarMinimizeBehavior(.onScrollDown)`.
- **Tab bar on pushed screens:**
  - Keep the tab bar visible on pushed screens, except for routes where `Route.hidesTabBar == true`: reader, mushaf, quiz, tellApart, hardDrill, tafsir.
  - Replace the unconditional `.toolbar(.hidden, for: .tabBar)` in `stack(_:)` with that rule.
- **Mini player:**
  - On iOS 26, move it into `.tabViewBottomAccessory { ... }`. Check the exact API and the visibility variant available in the 26.5 SDK. If only the always-visible form exists, show the accessory only when something is playing, and keep the pill fallback otherwise.
  - Below 26, keep the current `miniPlayerInset` pill on the tab roots.
  - The accessory content is the existing `MiniPlayerSlot` content in a compact layout: title, play/pause, close. It opens the player as today.

### 3. Lesson, «Смыслы» and Таравих over any tab

Owner decision IOS_REVIEW §8.3: the lesson is a full-screen cover over any tab; closing returns where it was opened.

**Lesson:**
- `Router.openLesson()` sets `showLesson = true`.
- `MainTabs` presents `.fullScreenCover(isPresented: $router.showLesson) { NavigationStack(path: $router.lessonSessionPath) { LessonScreen()... } }`. Pushes from inside the lesson (plan, quiz, reader…) go on that inner stack.
- `Router.closeLesson()` dismisses it.
- `push(.lesson)` and `quranPath = [.lesson]` style calls become `openLesson()`. Keep a `Route.lesson` case only as an alias that `push` intercepts.
- Update `finishedOnboarding(.lesson)` and the `lesson` deep link.

**Covers:**
- **Feed:** `router.feed: FeedRequest?`, where `struct FeedRequest: Identifiable, Hashable { let id = UUID(); let surah: Int?; let ayah: Int? }`; nil surah means "continue where the person stopped". Present it with `.fullScreenCover(item: $router.feed) { FeedScreen(request: $0) }`.
  - Package G owns `FeedScreen` and will add the `request` parameter. For now, call the current `FeedScreen` initializer, ignore the request, and add the line `// UX26-G: pass request` where it goes.
  - Today the feed may be presented from `QuranTab.swift` directly. Leave that call; H moves the entry to `router.feed`.
- **Tarawih:** keep the cover. Replace its custom close button with a system `.cancellationAction` toolbar button.
- **Read-along hand-off for package F:** `router.pendingReadAlong: ReadAlongRequest?`, where `struct ReadAlongRequest: Hashable { let surah: Int; let ayah: Int }`. `openReader(surah:ayah:readAlong: true)` sets it and opens the reader. F consumes it.

### 4. Deep links through the shared parser

- **Parser:** `Router.open(url:)` calls `DeepLink.shared.parse(url: url.absoluteString)` (SKIE name may differ) and switches on `DeepLinkKind`.
- **Before routing:** every link first clears all four stacks and dismisses the lesson, feed and tarawih covers, then routes. This settles IA-4: the comment in the old code promised it but didn't do it.
- **Kind → screen:**
  - QURAN, LESSON, PROGRESS, SETTINGS: tab roots; LESSON opens the cover.
  - SETTINGS_TEXT, FEATURES, DOWNLOADS, ABOUT (`.privacy`), SOURCES, NOTES: on the Settings stack.
  - PLAN, KHATM, QUIZ: on the Lesson tab.
  - RAMADAN, RAMADAN_NIGHTS, RAMADAN_PRAYERS, RAMADAN_SUMMARY, SEASON: on the Lesson tab, with the hub underneath the sub-screens.
  - TARAWIH: cover. FEED: cover with a request. WALLPAPER: cover. LISTEN: as today.
  - DRILL, ANALYTICS: on the Progress tab.
  - READER: `openReader`. FOLLOW: reader with `readAlong`. MUSHAF: page. TAFSIR: release builds too now.
- **Not handled by the parser:** keep the DEBUG `s5route` hook and the widget listen hand-off.

### 5. Telemetry

Keep `logScreen` names. Add `tab_settings` through `MainTab.Settings.screenName`.

## Done when

- The iOS build passes.
- The Kotlin compile for iOS passes. You should not need Kotlin changes; if you do, report them.
- In the report, describe:
  - how each cover is presented and dismissed;
  - the exact `#available` branches and the fallbacks;
  - the list of call sites the wave-1 packages must change: QuranTab gear, LessonTab gear, the feed entry, `openReader(readAlong:)`.
