# HIG components audit (iOS 26 + iOS 17 fallback, Android M3 pass) — 2026-11-27

Branch `redesign/android` at `d777ae9`, read-only code audit (no build, no simulator). Answers owner points #1, #3, #4, #8, #10, #11,
#12 and #16 of `docs/redesign/OWNER_FEEDBACK_2026-11-27.md`, checked against `docs/redesign/UX26_DESIGN_RULES.md`.
Call-site counts are `grep` counts over `iosApp/iosApp/{Features,App,Services,Bridge}` (calls / files), previews and the
definition file excluded. Contrast values come from a WCAG 2.x script over the real tokens (§3.2).

**Short version.** UX26 already moved most of the iOS kit onto system styles: buttons, segmented pickers, toggles, sheets and the
empty state are built on native controls. What the owner sees comes from four things:

1. **One colour bug that touches the whole app.** The root sets an explicit foreground (`ink`) for the whole tree, and every glyph
   that does not pick its own colour inherits it. That is why the download icon on «Обои» is black on green (§3.3).
2. **Navigation built by hand.** There is not one `NavigationLink` in the app. Rows are `Button`s with a drawn chevron, sheets page
   inside themselves with fake back chevrons, and deep links stack a second Settings screen on the Settings tab. That second screen
   is the back button the owner saw on the Settings tab (§2.1).
3. **Three sheet systems and two bar systems side by side.** `qhSheet` is native. `qhSheetStyle` paints over the glass, and
   `QhSheetHeader` draws a second title and a second close button. On the bar side there is a glass slab with glass buttons on it,
   and the reader's player dock is an opaque slab with a fake grabber.
4. **Brand pieces that read as Android or iOS 16 on iOS 26.** These are capsule chips used as actions, uppercase overline headers,
   gradient hero cards with coloured shadows, a toast at the top, fixed corner radii on sheets and solid tinted navigation bars.

---

## 1. Component table (iOS, `iosApp/iosApp/DesignSystem/**` and the screen-level look-alikes)

Legend. **Native?** ✓ = built on the system control. ◐ = system control under custom paint or behaviour. ✗ = drawn by hand.
**P** = priority (P0 owner-named or a legal/contrast failure, P1 systemic non-HIG, P2 polish).

### 1.1 Controls

| Component (file) | Calls / files | Imitates | Native? | HIG-correct replacement | P | Flags |
|---|---|---|---|---|---|---|
| `QhButton` (Components/Buttons.swift) | 145 / 48 (≈74 primary, 47 tonal, 22 text, 2 danger) | system button | ✓ `.borderedProminent` / `.bordered` / `.borderless`, `.glassProminent` / `.glass` in bars | Keep. Fix the icon colour. Limit to one prominent button per screen. | **P0** (icon) | The icon `Image` has no colour (line 80), so it renders `ink`: black on green in light mode, white on light green in dark mode (1.97:1). Primary buttons are stacked in several places: QuizScreen 8, RamadanScreens 5, KhatmScreen 5, RecallVoice 4. Every press plays a haptic tick. |
| `QhIconButton` (Buttons.swift) | 24 / 12 | round icon button | ✓ `.bordered` + `.circle`, `.glass` in bars | In toolbars use a plain `Button { } label: { Label(…) }` (the system draws the glass). In content keep it. | P2 | It is also used as a fake back chevron inside sheets (§2.2). |
| `QhIconLabelButton` | 0 | — | ✗ | Delete (already deprecated). | P2 | |
| `QhBarAction` (Features/Common/RecallBottomBar.swift:152) | 5 | a tab-bar-like tile (icon over word) | ◐ `.glass` / `.bordered` | Toolbar buttons with `Label` + `.labelStyle(.titleAndIcon)` in `ToolbarItemGroup(placement: .bottomBar)`, or a `Menu`. | P1 | Same icon-colour bug: the icon is `ink`, the word is `primary` (line 167). Glass buttons on the glass `QhBottomBar` = glass on glass. |
| `QhSegmentedControl` (Components/SegmentedControl.swift) | 12 / 8 | segmented control | ✓ `Picker(.segmented)`, `.menu` above 5 options or at AX sizes | Keep. Do not use it as tabs inside a sheet. | P2 | The Aa sheet «Текст / Дополнительно» and the GoTo sheet tabs (ReaderSheets.swift:484) are fake tab bars. Make them sections or `NavigationLink` rows. It plays a haptic on change; the system control has none. |
| Text-size presets (Features/Settings/TextSizeScreen.swift:71) | 1 | segmented control | ✗ three filled rounded rects, the selected one solid primary | `Picker(.segmented)`, or three `.bordered` buttons with `.borderedProminent` on the selected one | P1 | A fake segmented control, 56 pt tall, `title2` text. |
| `QhChip` (Components/Chips.swift:69) | 13 / 11 | Material FilterChip | ✗ capsule + `pressable` | Single choice: `Picker(.segmented)` (≤4 short options) or `Picker(.menu / .inline)` in a `Form`. Multiple choice: rows with checkmarks or `Toggle(.button)`. Action: `Button(.bordered)`. | P1 | **Chips used as actions** (`selected: false`): ActivitySection.swift:214, SimilarSheet.swift:188, ReminderAskCard.swift:45. Single-choice chips: PlanSheets:178, PlanSections:59, KhatmScreen:122-123, RamadanScreens:250, PlayerDockBody:251, TafsirScreen:80. A toggle chip: LessonNewCard:141. The label has `lineLimit(1)`, so it truncates at AX sizes. |
| `StatusPill` (Chips.swift:24) | 1 (reader header, ReaderParts.swift:178) | a pop-up button | ✗ capsule with `chevron.down`, 28 pt tall | `Menu` (or `Picker(.menu)`) whose label is the status, ≥44 pt | P1 | Looks native, behaves differently: it opens a sheet, not a menu. Touch target 28 pt. |
| Reader action strip (Features/Reader/ReaderActionStrip.swift) | 1 | a chip row | ◐ four `.bordered` tinted buttons in a horizontal `ScrollView` | See §2.4: one labelled «Слушать» lives in the player; the Text/Pages switch goes into «Aa»; follow and check go into the bar menu or one «Проверить себя» button | **P0** (#11, #12) | Four equal tinted buttons = no hierarchy. The fourth one is off screen on a 6.1″ phone. «Слушать» duplicates the dock right below. |
| `QhSlider` (Components/Toggles.swift:178) | 3 / 3 | slider | ✓ `Slider` + step haptics | Keep. In «Текст и шрифт» use `Slider(minimumValueLabel: "A" small, maximumValueLabel: "A" large)` like iOS Settings › Text Size, or a `Stepper` row. | P2 | TextSizeScreen and the Aa sheet wrap it in hand-made 44 pt −/+ circles (TextSizeScreen.swift:196, `SizeStepper` in ReaderSheets). |
| `AyahWheel` (Components/Wheel.swift) | 3 / 2 | the wheel picker | ✗ `ScrollView` + `scrollTransition` | `Picker(.wheel)` (already used in WallpaperAyahPicker) | P2 | |
| `PaletteSwatches` (Features/Settings/SettingsParts.swift:8) | 1 | colour picker | ✗ | Fine as is, or `Picker(.palette)` in a menu | P2 | `onTapGesture` row inside a `Form`. |
| Font cards (TextSizeScreen.swift:137, `FontCarousel` in ReaderSheets) | 2 | a picker | ✗ | Fine. Apple Books uses a list of font names drawn in their face (`Picker(.navigationLink)`). | P2 | The 104 pt cards scroll sideways and hide most of the faces. |

### 1.2 Rows, lists, cards

| Component | Calls / files | Imitates | Native? | Replacement | P | Flags |
|---|---|---|---|---|---|---|
| `QhNavRow` (Toggles.swift:124) | 27 / 8 | `NavigationLink` row | ✗ `Button` + `QhPressStyle` (scale 0.99) + drawn chevron | Push: `NavigationLink(value: Route)`, which gives the system chevron, row highlight and VoiceOver trait. Sheet: plain `Button` row with no chevron. External: `Link` with `arrow.up.forward`. Immediate action: `Button` with no chevron. | P1 | **Looks native, behaves differently.** There is no grey row highlight, only a squeeze. A chevron also appears on rows that open a sheet («Резервная копия», «Как устроен урок»), show a toast («Показать подсказки снова», SettingsScreen.swift:168) or leave the app («Оценить», SettingsScreen.swift:183). |
| `QhValueRow` (Toggles.swift:146) | 10 / 6 | `LabeledContent` / `Picker` row | ◐ `LabeledContent` + drawn chevron | For a choice: `Picker(selection:) { … }.pickerStyle(.navigationLink)` or `.menu` (Language, Reciter). For a value: `LabeledContent`. | P1 | «Язык» opens a hand-made sheet list with checkmarks (SettingsParts.swift:100). |
| `QhSwitchRow` (Toggles.swift:83) | 19 / 9 | toggle row | ✓ `Toggle` in a `Form`; ◐ in a card (whole-row tap style) | Keep it in `Form`/`List` only | P2 | |
| `QhIconTile` (Toggles.swift:4) | 14 / 10 | the iOS Settings tile | ◐ | Keep the shape. Use **fixed saturated tile colours with white glyphs in both modes**, as iOS Settings does. Pick the colours by category, not from status tokens. | P2 | In dark mode the tile is the lightened token with a black@75% glyph, which is not the iOS look. Tiles borrow status meanings: `due` orange for «Текст и шрифт», `danger` red for «Восстановить», `learned` for «Не гасить экран». |
| `QhRowDivider` | 16 / 5 | list separator | ✗ | Goes away with `List`/`Form` | P2 | |
| `QhCard` (Components/Surfaces.swift:31) | 60 / 25 (11 with `onTap`) | an inset-grouped cell | ◐ custom 20 pt surface; draws nothing when `qhInList` | Lists of rows: `List`/`Form` `.insetGrouped` `Section`s. A single block: a `Section` or `GroupBox`. A tap: `NavigationLink`/`Button` row, not `pressable`. | P1 | Most screens are `ScrollView` + `QhCard` instead of `List`, so there is no system row highlight, no swipe actions, no separators and no edit mode. |
| `QhCard(style: .hero)` | 8 | — | ✗ gradient + arabesque lattice + gold hairline + coloured shadow | A plain inset section or the system background. Liquid Glass makes content flat, and the chrome carries the depth. | P2 | iOS 16-era hero. QuranTabParts:77, Quiz:291, Ramadan ×4, SeasonModels:54, LessonReviewCard:45. |
| `QhSectionHeader` (Surfaces.swift:81) | 23 / 12 | the grouped-table header of iOS ≤ 13 | ✗ `.uppercased()` + tracking 0.6, 12 pt bold | `Section { } header: { Text(…) }` (system, sentence case). Outside lists use `.headline`. | P1 | Contradicts `SettingsSection` (SettingsSupport.swift:84: "capitals of Cyrillic are hard to read"). Gold uppercase overlines are also used in LessonNewCard:106 and LessonReviewCard:47. |
| `QhEmptyState` (Components/EmptyState.swift) | 13 / 11 | `ContentUnavailableView` | ✓ | Keep. Prefer `Label(title, systemImage:)` and the system title style. | P2 | |
| `Skeleton` / `SkeletonRow` | 33 / 15, 1 | placeholder | ✗ shimmer | `.redacted(reason: .placeholder)` on the real row layout | P2 | |
| `QhProgressRing` / `QhLinearProgress` | 2 / 2, 13 / 12 | progress | ✗ | `ProgressView(value:)` (linear), `Gauge(…).gaugeStyle(.accessoryCircularCapacity)` (ring) | P2 | The track is `tertiarySystemFill`, 1.15:1 against the cell, so it is nearly invisible. |

### 1.3 Sheets, bars, overlays

| Component | Calls / files | Imitates | Native? | Replacement | P | Flags |
|---|---|---|---|---|---|---|
| `.qhSheet` (Components/Sheets.swift:7) | 7 / 5 | system sheet | ✓ `NavigationStack` + inline title + `Button(role: .close)` | Make it **the only** sheet wrapper | P1 | Its body sets `.foregroundStyle(ink)` (line 34; see §3.3). With a `QhSheetHeader` inside you get two titles and **two close buttons**: PlanSheets.swift:21 (add surah) and :173 (pause), ReminderAskCard.swift:99. |
| `qhSheetStyle` (Features/Reader/ReaderSheets.swift:25, private) | 8 | system sheet | ◐ paints `surface` over the sheet and sets `ink` | Migrate to `qhSheet` (title in the navigation bar, system background) | P1 | Kills the iOS 26 sheet glass. Used by the ayah sheet, the Aa sheet, Go to, the surah sheet and others; each draws its own `title1` header in the content. |
| `QhSheetHeader` | 5 / 4 | sheet title bar | ✗ | `navigationTitle` + `ToolbarItem(.cancellationAction / .confirmationAction)` | P1 | Deprecated but still used (PlanSheets ×2, ReminderAskCard, OnboardingSteps:508, PlayerDockBody:145). |
| `.presentationCornerRadius(28)` / `.presentationBackground(surface)` | 9 / 1 | — | override | Remove: iOS 26 sheets have concentric corners and glass | P2 | QuranTab.swift:50-51 (surah sheet), ReaderSheets:39, EpochDay:68, SimilarSheet:143, WhatsNew:82, Khatm:97, Onboarding:532, PlayerDock:290, PlayerDockBody:165. |
| `QhBottomBar` (Components/BottomBar.swift) | 8 / 5 | bottom toolbar | ◐ `GlassEffectContainer` + `.glassEffect` slab; `.bar` below 26 | `ToolbarItemGroup(placement: .bottomBar)` with `ToolbarSpacer` (iOS 26), or `safeAreaInset` with plain buttons on one glass shape | P1 | **Glass on glass:** the slab is glass, and the `QhButton` / `QhIconButton` / `QhBarAction` inside switch to `.glass` / `.glassProminent` (`qhInBar`). UX26 §1 forbids this. |
| Reader `PlayerDockBar` (Features/Player/PlayerDock.swift:~180-216) | 1 | a sheet at its smallest detent | ✗ opaque `readerSurface` slab, `xlTop` corners, **drawn 32×4 grabber** | A bottom glass bar (toolbar `.bottomBar` or one glass capsule). The expand button opens the real sheet. | P1 | Looks native, behaves differently: it has a grabber, but you cannot drag it like a sheet. |
| Mini player (Features/Shell/MiniPlayerSlot.swift) | 2 | Music mini player | ✓ `tabViewBottomAccessory` on iOS 26.1; ✗ pill below that | Keep the accessory. On the fallback use system fonts. | P2 | The fallback title is `Manrope-SemiBold` 15 (line 47); icons use `.font(.system(size: 14))`. |
| `Toaster` / `QhToast` (Components/Toast.swift) | 47 calls / 22 files | an Android toast | ✗ glass capsule at the top, 3 s | Success: no toast (the state changes visibly) or a symbol effect. Error: inline text or `.alert`. Undo: the UX26 bottom bar. Always post `AccessibilityNotification.Announcement`. | P1 | **VoiceOver never hears a toast** (only `.updatesFrequently`; the one announcement in the app is in NotesScreen.swift:58). Two more hand-made notices exist: WallpaperScreen.swift:38 and FeedScreen.swift:61. |
| `FeatureIntroSheet` (Components/FeatureIntro.swift) | 5 / 5 (+ `featureHowItWorks` 9) | Apple's "What's New" sheet | ◐ | Keep, but put it in a `NavigationStack` with a close button. Use `.borderedProminent` for start. | P2 | |
| `QhSearchField` | 4 / 4 | a search field | ✗ 52 pt pill | `.searchable` on a `NavigationStack` inside the sheet | P1 | GoTo picker (ReaderSheets:257), NotesScreen:78, PlanSheets:22, OnboardingSteps:509. |
| `QhInlineHint` / `QhTextTip` | 1 / 0 | a tip | ✗ / TipKit | `TipView` / `.popoverTip` (2 + 1 uses already) | P2 | Delete `QhInlineHint` (RecallControls:121). |
| `pressable` / `QhPressStyle` (DesignSystem/Pressable.swift) | 41 / 20 | the system highlight | ✗ scale 0.97 + veil | Buttons get system styles; rows get `NavigationLink`/`Button` in `List` | P2 | Inside a `Form` it replaces the system row highlight (QhNavRow, QhValueRow). |
| `.qhNavigationStyle()` (Components/TopBars.swift) | 14 / 10 | — | ✓ | Redundant on iOS 26, since the bar already shows the scroll-edge glass | P2 | |
| Decor: `SurahNumberBadge` 12, `AyahRosette` 8, `AnimatedCounter` 8, `OrnamentDivider` 4, `CalligraphyText` 3, `CelebrationBurst` 3, `DotSpinner` 3, `qhSoftShadow` 4, `SurahCartouche` / `MihrabCalligraphy` / `ArabesqueLattice` 1, `staggeredEnter` 25 | | brand | ✗ | Keep the ornaments on reading surfaces. Use `ProgressView` instead of `DotSpinner`. Drop staggered list entrances (not an iOS behaviour). | P2 | |

### 1.4 Native API usage (for scale)

`NavigationLink` **0** · `List` 8 · `Form` 9 · `Section` 56 · `Toggle` 7 · `Picker` 16 · `Menu` 17 · `LabeledContent` 3 · `ShareLink` 2 ·
`.searchable` 4 · `.searchScopes` 0 · `ContentUnavailableView` 1 (+13 through `QhEmptyState`) · `.confirmationDialog` 9 · `.alert` 8 ·
`.swipeActions` 4 · `.contextMenu` 1 · `ToolbarItem` 28 · `ToolbarItemGroup` 2 · `ToolbarSpacer` 0 · `.presentationDetents` 21 ·
`.fullScreenCover` 15 · `tabViewBottomAccessory` 1 · `tabBarMinimizeBehavior` 0 (correct per UX26) · `.labelStyle(.titleAndIcon)` **0** ·
`.buttonStyle(.plain)` 30 · `.font(.system(size:))` 60.

---

## 2. Navigation chrome

### 2.1 Why the Settings tab root shows a back button (owner #3), and the fix

The Settings tab's root view is `SettingsScreen()` (Features/Shell/MainTabs.swift:28). The `Route` enum also has a `.settings` case
whose screen is a **second** `SettingsScreen()` (App/Router.swift:156). Six deep-link targets build their stack *with* that case on top
of the root (App/Router.swift:398-403):

```swift
case .settingsText: openStack([.settings, .textSize], in: .settings)
case .features:     openStack([.settings, .features], in: .settings)
case .downloads:    openStack([.settings, .downloads], in: .settings)
case .about:        openStack([.settings, .privacy], in: .settings)
case .sources:      openStack([.settings, .sources], in: .settings)
case .notes:        openStack([.settings, .notes], in: .settings)
```

The real stack is then root `SettingsScreen` → pushed `SettingsScreen` → target. Going back from the target lands on the pushed copy.
It carries a large «Настройки» title and a system back button «‹ Настройки», so it looks exactly like the tab root with a back button.

Ways in, all common:

- every «Открыть» in «Возможности» (FeaturesScreen.swift:110 → `router.open(url:)`);
- «Что нового» → «Возможности» (WhatsNewSheet.swift:27);
- notifications and widgets;
- the QA launch argument `-qhOpen`.

Android maps the same kinds without Settings (`DeepLinkKind.SETTINGS_TEXT -> listOf(Dest.TextSize)`,
`composeApp/src/androidMain/.../navigation/DeepLinkNavigation.kt:52`). The iOS port added the extra element.

`push(.settings)` is already special-cased (Router.swift:287: select the tab, empty its path), so only these stacks are wrong.

**Fix (Router.swift):**

1. Drop `.settings` from the six arrays: `openStack([.textSize], in: .settings)` and so on.
2. Add a guard so this cannot come back: in `setPath(_:of:)` / `openStack`, filter `routes.filter { $0 != .settings }`.
3. Turn `Route.settings` into "select the tab", so `Route.screen()` never builds a second `SettingsScreen`.

### 2.2 Every custom back / close / header

| Place | What | Verdict |
|---|---|---|
| ReaderSheets.swift:72 (surah sheet, "status" page), :254 (GoTo "choose surah" page) | `QhIconButton("chevron.backward")` + `offset(x: -12)` for paging inside one sheet | ✗ Use a `NavigationStack` in the sheet and `NavigationLink` to the second page (system back, swipe-back) |
| OnboardingView.swift:110 | `QhIconButton("chevron.backward")` | ◐ Acceptable in a custom flow; better as a `NavigationStack` with the system back |
| PlanScreen.swift:64-68 | hides the system back while edited and shows `Label(c.back, "chevron.backward")` + `SwipeBackGuard` | ◐ A known pattern for unsaved changes. On iOS 26 the system back is a glass circle with a bare chevron, so the hand-made «‹ Назад» with text now looks different. Prefer `.interactiveDismissDisabled`-style confirmation, or keep it and match the look. |
| QuizScreen.swift:105-109, DrillScreen.swift:99-103 | **pushed** screens with the back hidden and an `xmark` in its place | ✗ A pushed screen with a modal close. Either present them full-screen like the lesson (`fullScreenCover`, `xmark` correct), or keep the system back and confirm on leave. |
| ReaderScreen.swift:232, :511-514 (recall mode) | back hidden, custom `xmark` `minWidth: 32`, bar painted `goldContainer` | ✗ Close target 32 pt wide. A tinted navigation bar is an iOS 6-16 idiom; use a tinted principal title and the system bar. |
| MushafScreen.swift:123, MushafCheck.swift:15 | back hidden in check mode; custom 40×40 `xmark` in content | ✗ Size, and a header drawn in content (`HStack` title + counter). Move it to the toolbar. |
| WallpaperScreen.swift:54-65 | the whole top bar is drawn: `title1` text + 36×36 grey circle `xmark` | ✗ Use a `NavigationStack` in the cover, `navigationTitle`, `ToolbarItem(.cancellationAction) { Button(role: .close) }` |
| FeedScreen.swift:71-77 | system toolbar: `xmark`, principal title button, `⋯` menu | ✓ |
| LessonScreen.swift:51-69, MainTabs.swift:55-62 (Tarawih) | system toolbar close + `⋯` menu / «Закрыть» text | ✓ |
| Aa sheet (ReaderSheets.swift:~476-540) | `title1` header in content; a fake tab bar; then **a sheet on a sheet** with `TextSizeScreen` | ✗ See §4.4 |

### 2.3 Tab roots and pushed screens

- **Tab roots:** Quran (QuranTab.swift:29-30), Lesson (LessonTab.swift:72-73), Progress (ProgressTab.swift:44-45) and Settings
  (SettingsScreen.swift:63-64) all use the system large title. ✓ (except the duplicate in §2.1).
- **Pushed screens:** they use the system back, apart from Quiz/Drill/recall (§2.2). `Features` and `Plan` use large titles on a
  pushed screen. That is acceptable, but iOS Settings sub-pages use inline titles; switch `FeaturesScreen` to `.inline`.
- **Tab switching:** `MainTabs.swift:80` plays a haptic on every tab change. The system tab bar has none, and HIG asks for sparing
  haptics. Remove it (P2).
- **Cross-tab pushes:** `push()` sends every `isSettingsRoute` to the Settings tab (Router.swift:292). Today only Settings calls them,
  and the Aa sheet opens «Текст и шрифт» as a sheet, which is correct. Keep it that way: a push must never switch tabs.

### 2.4 Toolbars: icon-only buttons and the reader chip row

- **Mushaf** (MushafContent+Toolbar.swift:28-34): «Следить» and «Текст» are `Label`s in `ToolbarItemGroup(.topBarTrailing)`. A navigation
  bar draws a `Label` **icon-only** (the code knows this; see the comment at QuranTab.swift:75), and the app never sets
  `.labelStyle(.titleAndIcon)`. So the person sees a bare `mic` and `text.alignright`, which breaks UX26 §1 (app-specific actions need
  a word). Fix: `.labelStyle(.titleAndIcon)`, or a text-only `Button("Текст")`. Better: move the Text/Pages switch into «Aa».
- **Reader:** «Aa» is `Text("Aa").font(.custom("Manrope-Bold", size: 17))` (ReaderScreen.swift:522). Use the system font (or
  `textformat.size` with a label). The `⋯` menu repeats every strip action with words. ✓
- **Quran tab filter** (owner #4, QuranTab.swift:66-80): the toolbar shows «Фильтр: Все». «Все» names nothing on screen. HIG pattern
  (Mail, Files): a `line.3.horizontal.decrease.circle` button that turns `.fill` and tinted when a filter is on, with a `Menu`
  holding an inline `Picker` («Все суры / Учу / Выучено»). Its accessibility label says the active filter. Alternative:
  `.searchScopes` for «Суры / Джузы», with the status filter in that menu.
- **The surah chip row** (owner #11, #12; ReaderActionStrip.swift, placed at ReaderParts.swift:183): four tinted `.bordered` buttons
  in a sideways scroll under the title. Proposed HIG layout:
  - «Слушать» is removed: the player dock below already plays.
  - «Страницы / Текст» becomes a `Picker(.segmented)` at the top of «Aa». Apple Books puts Scroll/Page in its Aa panel.
  - «Следить за чтением» and «Проверьте себя» become one labelled `Menu` button «Проверить себя ▾» (follow, check). Or keep both in
    the `⋯` menu and show a single `.bordered` button only when the person is memorizing this surah.
  - The result is one row with at most one button, so nothing hides off screen.
- **Feed bar** (owner #8, FeedScreen.swift:233-291): four icon-over-word tiles in a glass slab. Keep «Слушать» as the one labelled
  bottom action. Put «Перевод вслух», «Обои» and «В тексте» in the `⋯` menu with words. Use a bottom `ToolbarItemGroup(.bottomBar)`
  on iOS 26 so the system glass and minimization apply. The item colour bug (§3.3) is gone with system toolbar items.
- **Toolbar groups:** at most two groups everywhere (✓ within UX26's three). `ToolbarSpacer` is never used. On iOS 26 put
  `ToolbarSpacer(.fixed)` between «Aa» and `⋯`, so the reader's two actions sit in separate glass capsules (they do different
  things).

### 2.5 Settings (owner #2), component side only

Today the Settings root is one `Form` with about 12 sections and 35 rows:

- text and language;
- Hifz+;
- reading and sound (5);
- reminders (6);
- season;
- calendar;
- look (4);
- data (3);
- iCloud (up to 6);
- help (3);
- privacy (2);
- about (2).

The HIG Settings pattern is a short root of `NavigationLink` rows, each pushing one `Form`:

- «Текст и шрифт»;
- «Язык и перевод»;
- «Чтение и звук»;
- «Напоминания»;
- «Оформление»;
- «Данные и iCloud»;
- «Hifz+»;
- «Помощь»;
- «О приложении».

This needs `NavigationLink(value:)` and new `Route`s (P1, together with the `QhNavRow` replacement).

---

## 3. Colours

### 3.1 Tokens (DesignSystem/QhColors.swift)

**Chrome** (every screen outside the reading surfaces; `asChrome()`, QhColors.swift:97):

| Token | Light | Dark |
|---|---|---|
| bg | `systemGroupedBackground` #F2F2F7 | #000000 |
| surface | `secondarySystemGroupedBackground` #FFFFFF | #1C1C1E |
| surfaceMuted / surfaceStrong | `tertiarySystemFill` / `secondarySystemFill` | same, dark |
| hairline | `separator` | `separator` |
| ink | `label` #000000 | #FFFFFF |
| inkSecondary | **#5E5E63** (custom, darker than `secondaryLabel`) | `secondaryLabel` |
| inkTertiary | `tertiaryLabel` (#3C3C43 @30%) | `tertiaryLabel` (#EBEBF5 @30%) |

**Brand and status** (all surfaces; the palette changes only `primary*`, `bg`, `readerBg`):

| Token | Light (forest / sand / ocean) | Dark (forest / sand / ocean) |
|---|---|---|
| primary | #0E6B52 / #8C6A1E / #1A6579 | #58CDA2 / #E3C278 / #7DCBDF |
| onPrimary | #FFFFFF | #003324 / #3A2A06 / #00303B |
| primaryContainer | #D5EBDF / #F2E5C2 / #D3E9EF | #10392C / #3B3019 / #12333D |
| onPrimaryContainer | #08392C | #BDEFD9 |
| gold = learning | #A97B2C | #DDB76A |
| goldContainer = learningContainer | #F3E7CA | #33291A |
| learned | #0E6B52 (= forest primary) | #58CDA2 |
| due / dueContainer | #B4573A / #F6DDD3 | #E89676 / #3A2219 |
| danger / onDanger | #B3412F / #FFFFFF | #F08A7A / #3A140D |

**Paper** (reader, mushaf, lesson passages, feed; `qhReadingSurface()`):

| Token | Light | Dark |
|---|---|---|
| bg | #F6F3EC / #F7F2E6 / #F2F5F5 | #0D1311 / #13110C / #0C1214 |
| readerBg | #FBF8F2 / #FBF6EA / #F8FAFA | #11100E / #12100B / #0F1213 |
| surface / surfaceMuted | #FFFDF9 / #EFEADF | #141C19 / #1A2420 |
| ink / inkSecondary / inkTertiary | #16201C / #5D6862 / #8B938E | #ECF2EE / #A7B3AC / #76837C |
| readerHighlight | primary @7% | primary @12% |

Note: in the forest palette `learned` is the brand `primary`, so "memorized" green and every tint are the same colour. The status
icon shape carries the meaning (✓). In sand and ocean the status green stays forest, so those palettes have two accents.

### 3.2 Contrast of the pairs actually used (WCAG 2.x; text 4.5:1, Quran text 7:1, icons and controls 3:1)

| Pair (where) | Ratio | Need | |
|---|---|---|---|
| label on grouped bg / cell (all chrome text) | 18.8 / 21.0 | 7 | ok |
| inkSecondary #5E5E63 on cell / grouped bg (L) | 6.45 / 5.78 | 4.5 | ok |
| secondaryLabel on cell (D) | 5.95 | 4.5 | ok |
| **inkTertiary (`tertiaryLabel`) as text**, L / D | **1.73 / 2.48** | 4.5 | **FAIL** (≈22 text sites, incl. the **paywall legal text**, PaywallView.swift:238; struck price :184; mushaf page number; feed reference; credits) |
| **paper inkTertiary as text** on readerBg (L) | **2.97** | 4.5 | **FAIL** (MushafMarkLineView, ReaderParts.swift:63/65; FeedScreen.swift:401/406) |
| primary on cell / grouped bg (L), forest | 6.47 / 5.80 | 4.5 | ok |
| **sand primary on grouped bg** (L) | **4.49** | 4.5 | **FAIL** (borderline; every link and tinted label in sand) |
| **sand tonal button label** (primary on tint@15%) | **4.12** | 4.5 | **FAIL** |
| **sand primary on primaryContainer** (badges) | **4.00** | 4.5 | **FAIL** |
| onPrimary on primary (L / D), all palettes | 5.0-6.6 / 7.1-8.1 | 4.5 | ok |
| **QhButton icon = ink on primary**, dark mode | **1.97** (forest), 1.71 (sand), 1.83 (ocean) | 3 | **FAIL**; in light it is black on green (3.2:1, passes but is the wrong colour, owner #10) |
| **gold as text** on cell / grouped bg (L) | **3.78 / 3.39** | 4.5 | **FAIL**; the token says "never for body text", yet ≈12 text sites use it («В плане», «Hifz+», overlines, «Бета», the Ramadan overline on the paywall, the Notes «Отменить») |
| **gold on paper readerBg** (L) (sajda label, ReaderParts.swift:111) | **3.57** | 4.5 | **FAIL** |
| **due as text on grouped bg** (L) | **4.31** | 4.5 | **FAIL** |
| learned / danger text (L / D) | 5.1-6.5 / 7.0-8.6 | 4.5 | ok |
| QhChip selected onPrimaryContainer on primaryContainer | 10.3 / 10.1 | 4.5 | ok |
| QhChip unselected inkSecondary on fill (L) | 5.05 | 4.5 | ok |
| status icons on their containers (L), learning / due / learned | 3.08 / 3.71 / 5.17 | 3 | ok (learning is borderline) |
| icon tile glyph, white on light tints (L) | 3.8-6.6 | 3 | ok |
| icon tile glyph, black@75 on dark tints (D) | 6.0-7.6 | 3 | ok, but not the iOS look; white on the dark tints would be 1.7-2.0 |
| **Notes undo bar in dark mode**: gold «Отменить» on `ink` = **white** bar (NotesScreen.swift:128-139) | **1.90** | 4.5 | **FAIL**: the "inverted" bar uses chrome `ink`, which turns white in dark mode |
| **Feed bar «Hifz+»**: gold 12 pt on light glass | **≈3.5** | 4.5 | **FAIL** |
| paper ink on readerBg, all palettes L / D | 15.5-16.8 | 7 | ok |
| paper inkSecondary (translation) on readerBg L / D | 5.4-5.5 / 8.7-8.8 | 4.5 | ok |
| ink on the current-ayah highlight (L) | 14.2 | 7 | ok |
| tajweed, worst light / dark on readerBg | 4.79 (maddNormal, sand) / 6.49 | 4.5 | ok |
| **tajweed maddNormal on the highlight**, sand (L) | **4.39** | 4.5 | **FAIL** (minor; #AD4431 gives 4.96) |
| progress track vs cell (L) | 1.15 | — | track invisible (the fill passes at 5.6:1) |
| Wallpaper «Минимал» art: reference #8C8C8C / tertiary #B0B0B0 on white | 3.36 / 2.17 | 4.5 | FAIL (artwork, P2) |

Replacement values that pass on #F2F2F7 and on paper:

| Token | Replacement |
|---|---|
| gold for text | #86621F (4.98:1) |
| sand primary (light) | #7E5F1A (5.3:1, tonal 4.7:1) |
| due (light) | #A54F34 (5.0:1) |
| inkTertiary as text | never; use inkSecondary |

### 3.3 Root cause of "the download icon is black" (owner #10)

1. `QhButton` colours its `Text` (`onSolid ?? tint`) but not its icon (Buttons.swift:80):
   `Image(systemName: icon).qhIcon(15, …)`, no `foregroundStyle`. The same happens in `QhBarAction` (RecallBottomBar.swift:167) and
   in the ayah-sheet «Поделиться» `ShareLink` (ReaderSheets.swift:392). The neighbouring «Копировать» is a `QhButton` with the same
   bug.
2. The icon then inherits the **explicit** foreground that `QhThemeRoot` puts on the whole app (QhTheme.swift:88,
   `.foregroundStyle(theme.colors.ink)`). It is set again by `QhSheetBody` (Sheets.swift:34), `qhSheetStyle` (ReaderSheets.swift:36)
   and `QhReadingSurface` (QhTheme.swift:103). A foreground style set on an ancestor wins over the default label colour of system
   button styles. So on a solid green «Сохранить» the arrow is `label`, which is black in light mode and white in dark mode, while
   the word is white or dark green.
3. Where it shows:
   - every `QhButton` with an `icon:`: 42 calls, at least 23 on solid fills, including «Начать урок» (LessonCardView.swift:114),
     «Сохранить» on «Обои» (WallpaperScreen.swift:158), the recall buttons, «Читать» on the Khatm cards and the Tarawih buttons;
   - every tonal button with an icon: green word, black icon;
   - possibly system toolbar buttons and `Menu` labels that do not set a colour (check on device: «Готово» in `.confirmationAction`
     on iOS 26 is a prominent glass button).
4. Fix:
   - (a) give the icon the label colour: put `.foregroundStyle(onSolid ?? tint)` on the `HStack`, not only on the `Text`;
   - (b) remove the four blanket `.foregroundStyle(ink)` calls. Text already gets its colour through `qhText`, and on chrome `ink` is
     `label`, which is the default anyway;
   - (c) add a light and dark preview with an icon button to Buttons.swift (it already has `QhButton("Continue", icon: "play.fill")`
     in `ButtonsPreview`, and that preview shows the bug).

### 3.4 Hard-coded colours

| Where | What | Verdict |
|---|---|---|
| Wallpaper/WallpaperCard.swift:41-153 | six palettes of the picture (black, white, hex gradients, blurred circles) | Artwork baked into the PNG. OK, except the «Минимал» greys (§3.2). |
| WallpaperScreen.swift:126-127 | lock badge: white glyph on black@60% circle over the thumbnail | ✓ the correct way to put a glyph over an image (works on any thumbnail) |
| WallpaperScreen.swift:79, WordMeanings.swift:134, Toast.swift:100 | `.shadow(color: .black…)` | P2: the system glass has its own shadow |
| Tarawih/TarawihScreen.swift:306-340 | pure-black "screen on" mode, white text @60% | OK (intended dark room mode). The Arabic name uses `.font(.system(size: 44))`, a fixed size. |
| Toggles.swift:14, ReaderSheets.swift:729 | `qh.isDark ? Color.black.opacity(0.75) : .white` (tile glyphs) | See the `QhIconTile` row: use white on saturated tiles in both modes |
| Services/ReportPdfRenderer.swift:11-17 | PDF palette copied as UIColor hex | OK (print document) |
| NotesScreen.swift:128-139, QuranMapSection.swift:217-221, WallpaperScreen.swift:39-41, FeedScreen.swift:62-64 | "inverted" bars built from chrome `ink` / `bg` | ✗ In dark mode `ink` is white, so the "dark snackbar" turns into a white slab, and gold on it is 1.9:1. Use `.regularMaterial` / glass with `label`, or a fixed dark surface (`Color(uiColor: .systemGray6)` inverted via `.environment(\.colorScheme, .dark)`). |

### 3.5 Controls over images or gradients

- **Wallpaper preview** (WallpaperScreen.swift:67-92): nothing is drawn *over* the picture. The controls sit around it, on `bg`. ✓
  The problem on this screen is the black arrow on the green «Сохранить» button (§3.3), not an icon on the image.
- **Wallpaper thumbnails**: the lock badge uses a dark scrim circle. ✓ The style names under them are `Manrope-SemiBold 10.5` with
  `minimumScaleFactor(0.7)` and `lineLimit(1)`, which shrinks them to about 7 pt. ✗
- **Hero cards** (gradient `primaryContainer` → `surface` + lattice): ink text stays above 10:1 on both ends. ✓ The soft coloured
  shadow and the gold hairline are decoration that iOS 26 does not use. P2.
- **Owner question "is the ayah fixed?"**: no. The «Аят · 94:5 ›» row (WallpaperScreen.swift:140-154) opens a picker with three wheels
  (surah, first, last ayah). It looks like a card, not a control, so people miss it. Make it a `LabeledContent` row in a list section
  under the styles («Аят» … «94:5 ›»), or a labelled toolbar button «Выбрать аят». The sheet's fixed `.height(340)` detent cuts the
  wheels at AX sizes; use `.medium`.

### 3.6 Tint usage and destructive actions

- **The accent is used for too much.** There are 188 `primary` and 67 `gold` references in Features, besides the global `.tint`.
  Primary marks:
  - prominent buttons;
  - tonal buttons;
  - selection;
  - links;
  - **numeric value labels** («32» in `title2` green, TextSizeScreen.swift:94/111/166 and the Aa sheet counters);
  - toolbar word buttons (mushaf);
  - the four strip buttons;
  - the Feed active item;
  - tile backgrounds;
  - progress;
  - counters.

  Gold is a second accent: tiles, overlines, badges, the current-ayah bar, pins, sajda, the flame, «Hifz+» and undo.

  Rule to adopt:
  - **primary** is for the one prominent action, the selection state and links only;
  - **values and counters** are `.secondary` / `label`;
  - **gold** is decorative non-text only (≥3:1), or the darker text gold of §3.2;
  - **tiles** use a small fixed set of category colours.
- **Destructive:**
  - `role: .destructive` is used in 13 places (swipe delete, alerts, confirmation dialogs); `variant: .danger` appears twice. ✓
  - The «Восстановить из копии» row uses a red tile without being destructive itself. The confirm alert's «Заменить» is
    destructive, which is correct. Drop the red tile.
  - Delete in Notes and Downloads is a red swipe action. ✓

---

## 4. Sizes and type

### 4.1 Touch targets under 44 pt (interactive only)

| Where | Size | Fix |
|---|---|---|
| Chips.swift:54 `StatusPill` with `onTap` (reader header) | 28 pt high | `Menu`, ≥44 pt |
| WallpaperScreen.swift:60 close | 36×36 | system `Button(role: .close)` in the toolbar |
| ReaderScreen.swift:513 (recall exit), :593 (`barButton`) | 32 wide | system toolbar button |
| MushafCheck.swift:16 close | 40×40 | toolbar |
| PaywallView.swift:257 legal links (Terms, Privacy, Code) | 32 high | ≥44 pt; App Review checks these links |
| PaywallView.swift:206 «Навсегда …» text button | 28 high | ≥44 pt |
| PlayerDock.swift:96 «Нет связи · Повторить» | 28 high | ≥44 pt |
| QuranMapSection.swift:221 «Открыть» capsule | 36 high | ≥44 pt |
| RecallControls.swift:207 hint menu chip | 36 high | ≥44 pt (or a `Menu` in the bar) |
| OnboardingSteps.swift:65 removable chip (× 10 pt glyph) | 36 high | ≥44 pt; better a list row with a swipe-to-delete or a `minus.circle` |
| ReaderParts.swift:270 / :290 header chips | 40 high | 44 |
| SearchField.swift:34 clear | 24 drawn, 48 hit | ✓ |
| `QhChip` | 36 drawn, 48 hit | ✓ |

`QhSpacing.minTouch` is 48 (the Android value). `QhButton` and `QhIconButton` reach ≥44. ✓

### 4.2 Fixed font sizes that ignore Dynamic Type

- **Interface text and icons:** 60 × `.font(.system(size:))`, almost all on icons. The worst files are PlanSections ×6,
  TarawihScreen ×4, PaywallView ×4, MiniPlayerSlot ×4 and OnboardingSteps ×4. Use `qhIcon` (it scales) or a text-style
  font. Rule UX26 §6 already says so.
- **`fixedSize:` fonts on UI:**
  - AnalyticsScreen.swift:319, chart month labels at 10 pt;
  - QuizScreen.swift:295/504, Arabic at 38/20;
  - QuranText.swift:257, ayah-number digits;
  - ReportSheet.swift:223-254, the shareable report image (acceptable there: it is a picture).
- **The reading Arabic** is `Font.custom(face, fixedSize: readingSize)` (QuranText.swift:98). That is intended: the person sets it
  with the «Aa» size (22-70). ✓
- **Manrope is still bundled and used in UI text**, mixed with SF Pro. UX26 says the interface font is the system font. Places:
  - MiniPlayerSlot.swift:47;
  - ReaderScreen.swift:522 «Aa»;
  - ReaderSheets.swift:216, :376 (note editor 16 pt);
  - ReaderRows.swift:267 and TranslationViews.swift:214 (footnote marks);
  - TafsirScreen.swift:185, :226 (the whole tafsir body);
  - WallpaperScreen.swift:130;
  - MushafLayout.swift:280;
  - QuranText.swift:257;
  - AnalyticsScreen.swift:319.

  Move all of them to the system font; keep Manrope only inside exported images if wanted. P1.

### 4.3 lineLimit / minimumScaleFactor on content

- 55 × `lineLimit(1)` in 24 files. On content this truncates at AX sizes:
  - surah names in rows: PlanSections:105-106, PlanSheets:40, QuranTabParts ×3;
  - the reader header / marks (ReaderParts ×6);
  - the mini player title;
  - chip labels;
  - toolbar titles (Mushaf:13/16, recall title).

  Allow 2 lines, or stack at AX sizes.
- `minimumScaleFactor`: PaywallView.swift:186 (the **price**: shrinking a price to 70% is a legal-clarity risk; let it wrap),
  WallpaperScreen.swift:131 (style names), Calligraphy.swift:103 (0.2, decorative), Ornaments.swift:305, WallpaperCard (artwork, OK).
- Size caps: none beyond the app's own step (`QhTextSizeModifier` caps at `.accessibility5`). ✓
- Fixed-height sheets: `.height(340)` (wallpaper ayah wheels), `.height(360)` (ReminderAskCard time), `.height(380)`
  (ReminderSection). At AX sizes they clip. Use `.medium`, or measure.

### 4.4 «Текст и шрифт» (owner #1)

How it is built (TextSizeScreen.swift:28, :39-48):

- `ReadingPreview` is pinned in a `.safeAreaInset(edge: .top)` over the `Form`, on a `.bar` material slab.
- Its height is `min(measured, 320)` plus 16 pt padding.
- The tab bar stays visible, because `.textSize` is not in `hidesTabBar`.

At default sizes (Arabic 32 in Madinah, whose line box is 1.76 em ≈ 56 pt; translation 18; body Large) the preview is:

- 16 pt padding;
- the UI sample line «Так выглядит текст приложения», 22 pt;
- 16 pt gap;
- the ayah, 56 pt;
- 16 pt gap;
- the translation, 24-48 pt;
- 16 pt padding;
- 16 pt outer padding.

That totals **≈ 180-210 pt**, about 30% of the ≈ 660 pt between the inline bar and the tab bar on a 6.1″ iPhone. At Arabic 50-70 and
translation 28-40 it reaches the 320 cap, **≈ 336 pt, about half the screen**, and less is left at AX type. The `.bar` slab under the
iOS 26 glass navigation bar draws a second band of chrome.

The Aa sheet in the reader has its **own** preview (ReaderSheets.swift:570-600, capped at about 2 lines with a fade) and the same
Arabic size control. It then opens `TextSizeScreen` as a sheet on top of a sheet, which brings a second preview and a second copy of
the size controls.

What it should be:

1. **In the reader, the page is the preview** (the Apple Books «Aa» pattern). «Aa» opens one `.medium`-detent sheet holding:
   - a «Текст / Страницы» `Picker(.segmented)`;
   - the Arabic size;
   - the translation size;
   - font, theme and show/hide translation.

   The sheet does not cover the ayah being read, so no preview is needed. Use `presentationBackgroundInteraction(.enabled(upThrough: .medium))`
   so the page stays scrollable. Drop the nested `TextSizeScreen` sheet.
2. **In Settings**, `TextSizeScreen` stays a plain `Form`. Its first `Section` is a **compact preview that scrolls with the form** (not
   pinned, no `.bar`):
   - one ayah line, clipped with the fade already written for the Aa sheet;
   - the translation, at most 2 lines with a fade;
   - **no UI sample line**: the form rows are themselves drawn at the app text size, so they are the preview.

   Target ≤ ~120-140 pt at default sizes. If it must stay pinned, cap it at about 20% of the container
   (`containerRelativeFrame(.vertical) { h, _ in h * 0.2 }`) and drop the material slab.
3. Replace the value labels in `title2` primary with `LabeledContent("Арабский", value: "32")`, and put the slider under it with the
   «A / A» end labels. Make the presets a `Picker(.segmented)`.

---

## 5. iOS 26 specifics

**Correct already**

- System `TabView` with four labelled tabs; no `tabBarMinimizeBehavior` (UX26 §1).
- The mini player in `tabViewBottomAccessory` on iOS 26.1 (MiniPlayerSlot.swift:148-154), with the `.inline` placement handled.
- `Button(role: .close)` in `qhSheet`.
- `toolbarBackgroundVisibility(.hidden)` on Settings-like screens, so the scroll-edge glass shows.
- Pickers and toggles are system controls.

**Wrong use of glass**

- **Glass on glass** in `QhBottomBar`: a `.glassEffect` slab with `.glass` / `.glassProminent` buttons inside (BottomBar.swift:13-17 +
  Buttons.swift:110-115). It is used by the Feed bar and the recall bars. Pick one: a bottom toolbar (system glass items, no slab),
  or one glass shape with plain buttons.
- **Glass removed where it belongs:**
  - `qhSheetStyle` paints sheets solid (8 sheets);
  - `presentationBackground(surface)` on the surah sheet;
  - `presentationCornerRadius(28)` on 9 sheets;
  - `.toolbarBackground(readerBg)` on the reader and mushaf bars (ReaderScreen.swift:78/233, MushafScreen.swift:124);
  - `goldContainer` paints the whole bar in recall mode;
  - the reader player dock is an opaque slab.

  On iOS 26 reading screens can keep a paper-coloured scroll edge with `.scrollEdgeEffectStyle(.soft, for: .top)`; the bar items
  should stay glass.
- The toast is glass over content (an overlay, acceptable). The `.bar` slab on «Текст и шрифт» sits under the glass navigation bar,
  which makes two layers.

**Not used yet**

- `ToolbarSpacer`.
- `ToolbarItemGroup(placement: .bottomBar)` for the reader, mushaf and feed actions.
- `.searchScopes`.
- `Tab(…)` / `Tab(role: .search)`: MainTabs uses the iOS 17 `.tabItem`. `Tab` needs iOS 18 availability; it is not required, but it
  enables the iPad sidebar later (2.3).
- `.safeAreaBar` (26) for the feed and recall bars.
- `presentationBackgroundInteraction` on the Aa sheet.
- `.labelStyle(.titleAndIcon)` in toolbars.
- The Quran tab forces `.navigationBarDrawer(displayMode: .always)`. That is fine, but it keeps the iOS 16 top drawer. Re-evaluate
  together with the filter change (§2.4).

**What still looks like iOS 16 or Android**

- capsule chips (Material) and chips used as actions;
- uppercase tracked section overlines;
- gradient hero cards with lattice, gold hairline and coloured shadow;
- the top toast;
- the "inverted ink" snackbars;
- hand-drawn row chevrons with squeeze feedback instead of row highlight;
- fake grabber on the player dock;
- hand-made top bar and 36 pt close on «Обои»;
- in-sheet paging with fake back chevrons;
- `QhSearchField` pills;
- fixed 28 pt sheet radii;
- solid and tinted navigation bars;
- Manrope next to SF Pro;
- staggered list entrance animations;
- a haptic on every tap and every tab switch.

---

## 6. Android (Material 3), shorter

The Android kit (`composeApp/src/androidMain/.../ui/components/**`, 3.6 k lines) is **fully custom**:

- M3 counts: `NavigationBar` 0, `ListItem` 0, `SegmentedButton` 0, `Snackbar` 0, `LargeTopAppBar` 0, `TopAppBar` 1. `ModalBottomSheet`
  1 (inside `QhSheet`, ✓). `AlertDialog` 8 and `DropdownMenu` 4 are native.
- `MaterialTheme` gets a mapped `colorScheme` (theme/QhTheme.kt:67), so the few M3 components inherit the brand.

| Custom (calls) | M3 replacement | P | Notes |
|---|---|---|---|
| `MainTabBar` (navigation/MainTabBar.kt) | `NavigationBar` + `NavigationBarItem` (80 dp, 64×32 indicator, always-visible labels) | P1 | A 64 dp hand-made copy with a 56×28 pill. Labels are `maxLines = 1` with an ellipsis, so they truncate at 200%. |
| `QhLargeTopBar` (12) | `LargeTopAppBar` / `MediumTopAppBar` + `exitUntilCollapsedScrollBehavior` | P1 | Its collapsing behaviour copies the iOS large title. |
| `QhSegmentedControl` (17) | `SingleChoiceSegmentedButtonRow` + `SegmentedButton` | P1 | An iOS-style sliding pill. The track `surfaceMuted` vs `bg` is 1.08:1, so it is invisible. |
| `QhButton` (164), `QhIconButton` (55), `QhDialogButton` (18) | `Button` / `FilledTonalButton` / `TextButton`, `IconButton` / `FilledTonalIconButton` | P1 | Labels are `maxLines = 1` + ellipsis. `pressable` sets `indication = null` (motion/Pressable.kt:79/88), so **no ripple anywhere**. Primary and tonal buttons have `highlight = false`, so with reduced motion (no scale) there is no pressed state at all. |
| `QhNavRow` / `QhValueRow` / `QhSwitchRow` (26 / 14 / 25) | `ListItem` (headline, supporting, leading, trailing) + `Switch` | P2 | |
| `QhChip` (20), `StatusPill` (5) | `FilterChip`, `AssistChip`, `SuggestionChip` | P2 | Already 48 dp through `minimumInteractiveComponentSize`. ✓ |
| `ToastHost` / `QhToast` (4 hosts) | `SnackbarHost` + `Snackbar` (bottom, action «Отменить», `SnackbarDuration.Long`) | P1 | UX26 already describes the undo bar as a snackbar. |
| `QhSearchField` (8) | `SearchBar` / `DockedSearchBar` | P2 | |
| `QhCard` (71) | `Card` / `ElevatedCard`, or `ListItem` groups | P2 | |

Android contrast runs on the paper tokens everywhere:

| Pair | Ratio | Need | |
|---|---|---|---|
| inkTertiary text on surface / bg (L) | 3.10 / 2.84 | 4.5 | FAIL |
| gold text on surface / bg (L) | 3.72 / 3.41 | 4.5 | FAIL |
| due on bg (L) | 4.34 | 4.5 | FAIL |
| sand primary on bg (L) | 4.48 | 4.5 | FAIL |
| sand primary on primaryContainer (L) | 4.00 | 4.5 | FAIL |
| inkSecondary (L) | 4.8-5.7 | 4.5 | ok |
| primary (L) | 5.8 | 4.5 | ok |
| all dark text pairs | ≥ 8.6 | 4.5 | ok |

Use the same replacement values as iOS (§3.2).

48 dp: `minTouch` = 48, and buttons and chips use `minimumInteractiveComponentSize` (12 sites). The exceptions are custom heights
on clickable rows: RecentSection.kt:98 (38 dp), QuranMap.kt:498 (36 dp), HifzControls.kt:268 (36 dp). Check that each has the
minimum interactive modifier.

---

## 7. Prioritized fix list (work packages)

**P0: owner-named defects and legal/contrast failures**

| # | Package | Files | Done when |
|---|---|---|---|
| P0-1 | **Icon colour everywhere** (#10) | DesignSystem/Components/Buttons.swift:76-92; Features/Common/RecallBottomBar.swift:167; Features/Reader/ReaderSheets.swift:383-399; remove the blanket `.foregroundStyle(ink)` in DesignSystem/QhTheme.swift:88 and :103, Components/Sheets.swift:34, ReaderSheets.swift:36 | The icon equals the label colour in every `QhButton`/`QhBarAction`/`ShareLink` variant in light and dark. Previews with icons are added. «Готово» and `Menu` labels are checked on iOS 26 and 17. |
| P0-2 | **No back button on the Settings root** (#3) | App/Router.swift:156, :250-257, :369-375, :398-403 | Deep links build `[target]` on the Settings tab. `.settings` can never be on a stack. Test: «Возможности» → «Открыть» Notes → back → the root has no back button. |
| P0-3 | **«Текст и шрифт» compact preview + one Aa sheet** (#1) | Features/Settings/TextSizeScreen.swift:28-53, :57-85, :89-176; DesignSystem/Components/ReadingPreview.swift:31; Features/Reader/ReaderSheets.swift:~470-600 | The preview is a scrolling first section ≤ ~140 pt at default, with no UI sample line and no `.bar`. Presets are a `Picker(.segmented)`. The Aa sheet is `.medium` over the live page with the Text/Pages picker; no sheet-on-sheet. |
| P0-4 | **Surah screen action row** (#11, #12) | Features/Reader/ReaderActionStrip.swift; ReaderParts.swift:178-183 (StatusPill → `Menu`); ReaderScreen.swift:509-550; Mushaf/MushafContent+Toolbar.swift:25-54 | No «Слушать» duplicate of the dock. Text/Pages lives in «Aa». At most one labelled practice button or menu. Mushaf toolbar words are visible (`.labelStyle(.titleAndIcon)`) or moved. |
| P0-5 | **Feed bottom bar** (#8) | Features/Feed/FeedScreen.swift:233-291, :212-230 | One labelled bottom action; the other three are in `⋯` with words; a system bottom toolbar on iOS 26; no glass-on-glass. |
| P0-6 | **Quran filter «Все»** (#4) | Features/Home/QuranTab.swift:66-80 | A filter icon that fills when active, a `Menu` with an inline `Picker`, and an accessibility label with the active filter. |
| P0-7 | **«Обои» chrome** (#10) | Features/Wallpaper/WallpaperScreen.swift:26-65, :140-164, :242 | `NavigationStack` + title + system close. «Аят» is a clear row. Save is prominent with a white icon. Share is a `ShareLink` (drop `WallpaperShareSheet`). The notice becomes the shared bar or an announcement. The picker uses `.medium`. |
| P0-8 | **Paywall legibility** | Features/Subscription/PaywallView.swift:184, :186, :206, :238, :253, :257 | Legal text, the struck price and the dots in `inkSecondary` (≥4.5:1). The price wraps instead of scaling. Links and the lifetime button ≥44 pt. |

**P1: systemic non-HIG components**

| # | Package | Files |
|---|---|---|
| P1-1 | **Rows → `NavigationLink` / `Button` / `Link` / `Picker`**, and the Settings root split into ~9 pushed forms (#2) | DesignSystem/Components/Toggles.swift:124-174; Features/Settings/SettingsScreen.swift (whole); SettingsParts.swift:100-145 (Language → `Picker(.navigationLink)`); App/Router.swift (new routes) |
| P1-2 | **One sheet system** (`qhSheet` only) | Delete `qhSheetStyle` (ReaderSheets.swift:25-40) and `QhSheetHeader` (Sheets.swift:55); fix the double close in Plan/PlanSheets.swift:21, :173 and Lesson/ReminderAskCard.swift:99; OnboardingSteps.swift:508; PlayerDockBody.swift:145; GoTo and the surah sheet (ReaderSheets.swift:60-75, :240-262) become a `NavigationStack` push with `.searchable`; remove `presentationCornerRadius` / `presentationBackground` (9 + 1 sites) |
| P1-3 | **Bars**: no glass on glass; the player dock without the fake grabber | DesignSystem/Components/BottomBar.swift; Buttons.swift:109-123 (`qhInBar` styles); RecallBottomBar.swift; Features/Player/PlayerDock.swift:~180-216 |
| P1-4 | **Contrast tokens** | QhColors.swift: text-gold #86621F, sand primary light #7E5F1A, due light #A54F34; replace the ≈22 `inkTertiary` text uses with `inkSecondary`; NotesScreen.swift:128-139 undo bar on material (dark-mode 1.9:1); the Feed «Hifz+» badge; ReaderParts.swift:111 sajda label; the same token changes in Android theme/QhColors.kt |
| P1-5 | **Toasts**: fewer, and announced | DesignSystem/Components/Toast.swift (post `AccessibilityNotification.Announcement` in `Toaster.show`); audit the 47 calls (drop success toasts where the state is visible); WallpaperScreen.swift:38-43 and FeedScreen.swift:61-66 notices use the shared component |
| P1-6 | **Touch targets** (§4.1) | Chips.swift:54; WallpaperScreen.swift:60; ReaderScreen.swift:513, :593; MushafCheck.swift:16; PlayerDock.swift:96; QuranMapSection.swift:221; RecallControls.swift:207; OnboardingSteps.swift:65; ReaderParts.swift:270, :290 |
| P1-7 | **Dynamic Type and one font**: `.font(.system(size:))` → `qhIcon` / text styles (60 sites); Manrope → the system font (11 sites in §4.2); content `lineLimit(1)` → 2 lines or stack at AX; the fixed-height detents | Files listed in §4.2 and §4.3 |
| P1-8 | **Chips**: single-choice → `Picker`, actions → `.bordered` buttons, toggles → `Toggle(.button)` | Sites listed in the `QhChip` row (§1.1) |
| P1-9 | **Modal vs push**: Quiz and Drill as full-screen covers (or system back + confirm); the recall bar untinted with a 44 pt close | Quiz/QuizScreen.swift:100-113; Drill/DrillScreen.swift:96-108; Reader/ReaderScreen.swift:232-233, :509-518; Mushaf/MushafScreen.swift:123-125 |
| P1-10 | **Headers and cards**: `QhSectionHeader` → system `Section` headers in sentence case; `ScrollView` + `QhCard` lists → `List` / `Form` where the content is rows | DesignSystem/Components/Surfaces.swift:81-100 (23 sites); the 60 `QhCard` sites, starting with Settings-like screens, Khatm, Plan and Downloads |
| P1-11 | **Android**: `NavigationBar`, `LargeTopAppBar`, `SegmentedButton`, `Snackbar`, ripple back on buttons | ui/navigation/MainTabBar.kt; ui/components/TopBars.kt, SegmentedControl.kt, Toast.kt, Buttons.kt; ui/motion/Pressable.kt:79/88 |

**P2: polish**

- Haptics only where meaningful. Remove them from tab switches (MainTabs.swift:80), every `QhButton` / `QhIconButton` tap and the
  segmented changes.
- Use native placeholders and pickers:
  - `Skeleton` → `.redacted(reason: .placeholder)`;
  - `QhProgressRing` → `Gauge`;
  - `QhLinearProgress` → `ProgressView(value:)`;
  - `AyahWheel` → `Picker(.wheel)`;
  - `DotSpinner` → `ProgressView`.
- Flatten the hero cards. Drop `qhSoftShadow` and the `staggeredEnter` list animations.
- Icon tiles: saturated fixed colours with white glyphs in both modes; category colours instead of status tokens; no red tile on
  «Восстановить».
- iOS 26:
  - `ToolbarSpacer` between «Aa» and `⋯`;
  - `.scrollEdgeEffectStyle` instead of `.toolbarBackground(color)` on the reader and mushaf;
  - consider the `Tab` API with iOS 18 availability;
  - reconsider the always-on search drawer;
  - `FeaturesScreen` title `.inline`.
- Delete the deprecated components after the migrations: `QhIconLabelButton`, `QhInlineHint` (RecallControls.swift:121),
  `QhSearchField`, `QhSheetHeader`, and `QhTextTip` (unused).
- Wallpaper «Минимал» artwork greys (WallpaperCard.swift:152-153); tajweed `maddNormal` light → #AD4431 for the sand highlight
  (Features/Common/TajweedPalette.swift:12; mirror it in Kotlin).
- Android: `ListItem`, `FilterChip`, `SearchBar` and `Card` replacements; tab labels allowed to wrap; the 36-38 dp clickable rows.

**Not verified here (needs a device or simulator pass):**

- the exact rendering of toolbar `.confirmationAction` and `Menu` labels under the root `foregroundStyle` (P0-1);
- the measured preview height in pt on «Текст и шрифт» at default and AX5 (P0-3);
- whether the variable Manrope font resolves `Manrope-SemiBold` / `-Bold` names. If it does not, these fall back to the system font
  silently.
