# Adaptive layout: foldables and tablets (Android)

Owner request 2026-12-04: «Сделай адаптивку под фолды, планшеты», then «и для iPad тоже сделай» (overrides the earlier "iPad → 2.3").
Android packages A–C below, iPad package D at the end. A phone must look exactly as before: every change below is gated on the window class.

## Foundation (done, `ui/adaptive/WindowLayout.kt`)

- `LocalWindowLayout` (provided at the root in `QuranHifzApp`): window `width`/`height`, `widthClass` (COMPACT < 600dp, MEDIUM
  600–839, EXPANDED ≥ 840), `heightClass` (COMPACT < 480), `hinge` (from `androidx.window` `FoldingFeature`, only when separating or
  half opened).
- Shortcuts: `compact`, `wide` (medium or expanded), `twoPane` (expanded, or a book-posture fold), `shortHeight` (phone on its side),
  `tabletop`.
- `Modifier.readableWidth(max = AdaptiveWidths.content)`: centres a column and caps its width; no-op look on a phone because the cap
  is wider than a phone. `AdaptiveWidths`: content 640dp, reading 720dp, sheet 560dp, rail 88dp.
- The background of a screen keeps spanning the window; only the content column is capped.

## Rules for every package

1. Phones (compact) unchanged: no visual difference at 360–430dp widths.
2. Wide: content columns are centred with `readableWidth`; scroll containers stay full width (so the scrollbar/fling area is the whole
   window) and the cap goes on the content inside (`LazyColumn` items: put `readableWidth` on each item or use `contentPadding`
   computed from the window width: `horizontal = max(QhSpacing.screen, (maxWidth - cap) / 2)`).
3. Nothing important under a hinge: when `hinge?.vertical == true`, two panes split at the hinge; a single centred column narrower than
   one half is fine as is.
4. Sheets and dialogs on wide windows are at most `AdaptiveWidths.sheet` wide and centred.
5. Landscape phone (`shortHeight`): screens must still scroll to every control; no fixed-height hero that eats the screen.
6. No new strings unless unavoidable (then all languages of `ui/i18n`). No star motifs.
7. RTL: the rail sits on the start side; mushaf pages keep their printed order.

## Packages

### A — Shell and tabs (`ui/navigation`, `ui/home`, `ui/today`, `ui/settings`)
- `MainTabs`: on `wide`, a vertical `MainTabRail` on the start side (same look as `MainTabBar`: icon over word, chosen tab on the soft
  pill, same haptics, analytics and Today show/hide animation, `AdaptiveWidths.rail` wide, status/nav-bar insets padded inside),
  content to its end; `LocalBottomChrome.height` stays 0 with the rail. Compact keeps the bottom bar.
- Mini player on wide: centred, at most `AdaptiveWidths.sheet` wide, above the bottom inset.
- Today, Quran tab, Settings hub: content `readableWidth` (lists via item/content padding, rule 2). Quran tab grids (surah list,
  juz) may use two columns when `widthClass == EXPANDED` if the list is a plain list of rows.

### B — Reading (`ui/mushaf`, `ui/reader`, `ui/feed`, `ui/playback`, `ui/player`, `ui/ayah`, `ui/tafsir`, `ui/translation`, `ui/similar`, `ui/words`)
- Mushaf spread: when `twoPane` and the window is landscape (width > height), the pager pages over spreads of two printed pages
  (spread k = pages 2k−1 on the right and 2k on the left, as in the printed Madani mushaf; page 1–2 is the first spread), each half
  laid out with the existing `PageGeometry` for half the width (minus the hinge width when there is a vertical hinge). The
  "current page" for progress, bookmarks, the bar and audio is the right page unless the selected/playing ayah is on the left one.
  Opening a page lands on its spread. Zoom is off in spread mode. Turning back to one page keeps the same page.
- Reader (`LazyColumn`), Feed pages, tafsir and translation pages: text column capped at `AdaptiveWidths.reading`, centred.
- Ayah sheet, player sheet, picker sheets: rule 4.
- Mushaf chrome (top and bottom bars) spans the window but its controls stay grouped (no buttons stretched to 1000dp).

### C — Every other screen (`ui/about`, `ui/components`, `ui/lesson`, `ui/memorize`, `ui/progress`, `ui/onboarding`, `ui/downloads`,
`ui/plan`, `ui/quiz`, `ui/khatm`, `ui/tarawih`, `ui/season`, `ui/hifz`, `ui/listen`, `ui/wallpaper`, `ui/store`, `ui/splash`,
`ui/update`, `ui/banners`, `ui/features`, `ui/reminder`, `ui/tajweed`)
- `AboutScaffold` content `readableWidth` (covers settings pages, privacy, sources, khatm, Ramadan, tafsir list…), and its large title
  aligned with the column.
- Lesson, memorize, progress, onboarding, downloads, plan, quiz, hifz, listen, wallpaper: content `readableWidth`; big illustrations
  and heroes keep a sane max size; full-screen steps (onboarding) centred.
- Shared sheets/dialogs in `ui/components`: rule 4. Toast and banners already cap at 480dp.
- Landscape phone check (rule 5) for onboarding and lesson.

## Checks
- Compile: `./gradlew :composeApp:compileAndroidMain` once per package.
- Emulators: phone (`DoruIman_API_35`) unchanged; Pixel Tablet-like AVD (2560×1600) landscape and portrait; Pixel Fold-like AVD
  (folded / unfolded). Screenshots of Today, Quran tab, Settings, a settings page, lesson, mushaf spread, reader, feed.

## D — iPad (iosApp)

Foundation (done): `TARGETED_DEVICE_FAMILY = "1,2"` for app, widget and tests; `UISupportedInterfaceOrientations~ipad` = all four
(iPhone stays portrait); `DesignSystem/Adaptive.swift`: `QhAdaptive` widths (content 640, reading 720, panel 560, spread from 900pt),
`.qhReadableWidth()`, `\.qhWide` (regular horizontal size class). Multitasking (Split View, Slide Over, Stage Manager) must work, so
the app is not full-screen-only.

- Shell: the native `TabView` already becomes the iPadOS 18 floating tab bar; check it with the mini player accessory, covers and the
  lesson. Use `.tabViewStyle(.sidebarAdaptable)` only if it looks right.
- Every list/settings/card screen: content `.qhReadableWidth()` inside the scroll view (scroll view stays full width). `List`/`Form`
  screens can use `.contentMargins(.horizontal, …, for: .scrollContent)` computed from the width.
- Reader, Feed, tafsir/translation: text column `.qhReadableWidth(QhAdaptive.reading)`.
- Mushaf: two-page spread when the window is landscape and at least `QhAdaptive.spreadMinWidth` wide (same mapping as Android B:
  pages 2k+1 right, 2k+2 left; current page = right unless the selected/playing ayah is on the left; zoom off in spread mode).
- Sheets: native iPad sheets are form sheets already; fix any `presentationDetents` content that assumed phone width. Full-screen
  covers (lesson, feed, tarawih, wallpaper, onboarding, splash) centre their content.
- Rotation and resizing: no layout code reads `UIScreen.main.bounds` for sizes (ReaderScreen uses it once) — use GeometryReader.
- Widgets on iPad: check the families still render.
- App Store: iPad screenshots (13") are required on the next submission — owner item, not code.

## Status
- 2026-12-04: foundation done; packages A, B, C given to agents. iPad foundation done; package D next.
- 2026-12-04: A, B, C, D merged into develop (local). Android checked on the emulator at phone, tablet landscape/portrait and unfolded-fold
  sizes (`wm size`): rail, columns and the mushaf spread work; the spread was capped by height so 15 lines fit. iPad (13" simulator,
  portrait): floating tab bar, centred columns, onboarding OK. Open: iPad landscape spread, Split View/Stage Manager, a real fold
  (half-opened hinge), the iPhone 1:1 look, 13" iPad store screenshots before the next iOS submission.

## Stage 2 — big-screen redesign (owner OK 2026-12-04)

Mockups: design canvas https://claude.ai/artifact/BwrcCsWY1fVA67vWDnypCV (rows 1–5). Rules:

- **Rotation keeps state.** Reading place, audio, lesson step, open sheet survive a rotation and a fold/unfold.
- **Landscape (wide and not tall):** panes side by side. **Portrait wide:** panes stacked, or the list slides in from the left
  (button «Суры», edge swipe). **Width < 600:** the phone layout, unchanged.
- **Mushaf view modes** (menu «Вид» on wide windows only; phones keep today's behaviour):
  `SPREAD` (Разворот), `SINGLE` (Одна страница, fits height), `MEANINGS` (Страница и смыслы: page + Перевод/Тафсир/Слова pane,
  the ayah highlighted in both), `LARGE` (Крупно: page fits width, scrolls vertically), `MEMORIZE` (Заучивание: page + «По памяти»
  pane). Defaults: landscape → SPREAD, portrait → SINGLE. The choice is remembered separately for landscape and portrait.
  Stored names are these enum names (Android `UiPrefs`, iOS its own store) so backups can carry them later.
  MEANINGS: pane on the right in landscape (≈40 %), at the bottom in portrait (draggable split, default 45 %).
- **List-detail:** Quran tab (surah list | surah), Settings (list | page) in landscape; portrait opens the detail full-screen
  with the list as a slide-in. Today: two columns in landscape, one 640 column in portrait with small cards in pairs.
- **Lesson:** landscape — big ayah left, steps + passage right; portrait — ayah on top, steps strip and passage at the bottom.
- **Fold:** book posture — panes on each side of the hinge (never content under it); tabletop — page on the top half,
  audio/controls on the bottom half. **Duo:** outer screen = phone layout, inner = wide layout, same place.
- **Keyboard (iPad + Android with keyboard):** ←/→ pages, space play/pause, ⌘F search, ⌘[ back.

Packages: E Android mushaf modes · F iOS mushaf modes · G Android shell/screens (list-detail, Today, Lesson, fold postures,
keys) · H iOS shell/screens (same for iPad).

### Stage 2 status (2026-12-04)
- E, F, G, H merged on develop (local, not pushed). Fixes after merge: mushaf in a Quran pane shows «Суры» instead of a dead back
  arrow; the banner carousel keeps a card width on tablets; iOS `Route.surahNumber` matches `.mushaf` by payload.
- Android checked on the emulator (2560x1600 / 1600x2560): Today two columns, Quran list | mushaf with «Страница и смыслы»,
  portrait «Суры» slide-in, «По памяти» pane. Open: Settings panes, lesson wide, fold postures, keys, divider drag.
- iPad checked on the iPad Pro 13" simulator (a09772b8): Today two columns, Quran list | mushaf spread and «Страница и смыслы»,
  rotation to portrait (one page, list folded, opens beside it), Settings list | page, lesson two-pane with a capped bar; iPhone
  unchanged. Fixed on the way: Quran and Settings were stacks nested in the tab's stack (no mushaf toolbar, no list title and
  search) → `NavigationSplitView`; Today columns squeezed to 640 by the list content margins; the mushaf ran under the floating
  sidebar; `qhListColumn` centres in the room left by a sidebar; the lesson cover did not read the layout. Open: Split View and
  Stage Manager widths, keyboard shortcuts, the «Вид» menu by hand (modes checked through the stored setting), portrait lesson.
- Owner: tg/uz/tr wording of the new strings.
- 2026-12-04 owner OK: the Android Quran pane opens the reading place (or Al-Fatiha) by itself, like the iPad; that open is not
  logged as a surah opened (47197317). Android checked again: Settings list | page, lesson two-pane (the big ayah's number now
  stands beside its line, RTL), Ctrl+F slides the list in with the focus in search, the «По памяти» divider drags. Fold postures
  not checked (no foldable emulator).
- iPad checked again: portrait lesson (big ayah over the passage), the «Вид» menu by hand (portrait: one page, page and meanings,
  large, memorize; switching works), landscape list | «Страница и смыслы». Fixed: the big ayah of the lesson was against the right
  edge under a centred number → `\.quranTextCentered` centres it (plain and word-following text). Arrow-key paging could not be
  sent from the simulator tool; Split View / Stage Manager still unchecked.
- Later: iOS uses Swift `MushafModeCopy`, Android Kotlin `MushafViewCopy` — move iOS to the Kotlin copy.
