# Android ↔ iOS parity plan (owner 2026-12-01)

Owner: "Android must be like iOS in every feature: animations, approximately the design. Where iOS has its own design, do it the
Android way, but very beautiful." iOS is the reference. Source: five code audits of 2026-12-01 (shell/Today/Quran tab/onboarding,
reader/mushaf/ayah sheet, feed/player/lesson, settings/tools, design system). Paths: `A` = composeApp/src/androidMain/kotlin/tj/app/quran_todo/ui,
`I` = iosApp/iosApp/Features.

## Decisions
- **Typography stays Manrope** (Android's own face; it has a larger x-height than SF Pro, so the 1 pt smaller steps read the same).
  Not changed in this round.
- **Not in this round** (iOS work still uncommitted in another session, or a separate project): voice read-along «Следить за чтением»
  (ReadAlong, ListeningPanel, FloatingListening), the morphing «Слушать с аята N» listen dock (ListenDock/MorphCapsule), the voice check
  in the lesson recall (Android voice engine is its own project), the Hifz+ paywall (Android is free), squircle corners.
- **Already equal, leave alone:** colours (all palettes, light/dark), spacing scale, motion durations and the five springs, press
  feedback, haptic vocabulary, loading gate, onboarding pager physics, update welcome flow, plan screen, about, tajweed content.

## Rules for every package
- Start from the local `develop` tip: `git log --oneline -1`; if it is not develop's tip, `git reset --hard develop` (worktrees branch
  from an old commit).
- Touch only the files of your package. Never edit `commonMain/.../i18n/ReaderVoiceCopy.kt` or any iOS file unless the package says so.
  Never edit translation texts. New user-visible strings go into the existing copy files in commonMain for all UI languages
  (ru, en, tg, uz, tr), short and plain.
- Android idiom: Compose + Material 3, `QhTheme` tokens, `QhMotion` springs/durations, `pressable` press feedback, `HapticKind`
  haptics, reduced motion (`LocalReducedMotion`) → fade or no motion. No star shapes anywhere.
- Compile only: `./gradlew :composeApp:compileDebugKotlinAndroid` (no full builds). One or a few commits, short lowercase messages in the
  repo style, no attribution lines. Then `rm -rf composeApp/build .gradle .kotlin`, no uncommitted changes left.
- Report: branch, commits, compile result, items done / skipped (with reason).

---

## P1 · Feed «Листать» (after the bottom-row change is merged) — Sonnet
Files: `A/feed/*` only.
1. **Start page before the first frame** (owner sees the next ayah): iOS computes it synchronously (`I/Feed/FeedScreen.swift:48`
   `FeedModel.startPage`). Android starts from `viewModel.ui.value.page` (`A/feed/FeedScreen.kt:120-123`) and then animates/scrolls in
   `LaunchedEffect(ui.page)` (:146-163): a slide to the neighbour or a one-frame wrong ayah. Compute the saved page synchronously
   (shared `FeedMath`/`ScrollPages` + saved position) for `rememberPagerState(initialPage = …)`.
2. **No neighbour pages during the open zoom:** the root uses `sharedBoundsKey(..., SharedResize.Remeasure)` (:201) with
   `beyondViewportPageCount = 1` (:205): while the pager is card-sized, neighbours can show. Clip each page to its bounds and do not
   compose neighbours until the transition has settled (or use `SharedResize` scale-to-bounds for this key) — whichever keeps the zoom.
3. **Re-snap after a far jump** like iOS (`FeedScreen.swift:159-169`, at 0.05 s and 0.4 s): if the pager rests between pages, snap.
4. **Do not drop a jump made while scrolling** (:155 `if (settledPage != target && !isScrollInProgress)`): retry when the scroll ends.
5. **Hint «↑ Листайте вверх»:** remove the 24 dp hop (`ScrollPage.kt:76-77, 241-264`; iOS has no hop); move the chip out of the page
   into the chrome so it fades with a tap (iOS `FeedScreen.swift:274-287`); the bottom allowance for it is the same on every page while
   the hint is on (iOS adds +48 to all pages), so the text does not jump when the hint ends.
6. **Long ayah pull-to-step:** iOS turns the page when the inner scroll is pulled 48 pt past its end (`ScrollPage.swift:26-27, 89-97`).
   Android relies on nested fling (`ScrollPage.kt:175-182`); add the same 48 dp overscroll step both ways.
7. TalkBack: per-page custom actions «next / previous ayah» (iOS adjustable action).

## P2a · Reader and the «Вид и текст» sheet — Sonnet
Files: `A/reader/**` (not mushaf).
1. **Aa sheet draft-and-commit** (`I/Reader/ReaderSheets.swift:313-362`): changes are a draft until «Готово»; swipe-down/back discards.
   Android applies at once (`A/reader/components/AppearanceSheet.kt:185-206`). Add the «Готово» primary button at the bottom.
2. **The sheet never jumps:** keep the translation-size row and dim it (alpha 0.4, disabled) when the view has no translation; dim the
   Arabic row for «Страницы» (iOS :385-397; Android removes the row :199-212). Fixed sheet height (iOS 0.92 of the screen).
3. **Preview:** fixed 132 dp area, real face and tajweed (the reader's Quran text composable), a page icon for «Страницы», faded end
   (iOS :403-445; Android plain Text :213-245).
4. **Next surah hand-over** (`I/Reader/ReaderScreen.swift:467-490`): the next-surah card rides up (smooth ~0.55 s), dissolves (0.18 s),
   then the reader swaps to the next surah with a `HapticKind.Step`. Android pushes a plain route (`ReaderScreen.kt:643`,
   `components/NextSurahCard.kt`). Swap in place (no new route) or make the new route arrive without a slide.
5. **Header:** drop the 44 dp `SurahNumberBadge` above the cartouche (iOS shows only cartouche + Bismillah,
   `ReaderParts.swift:140-170`); add the celebration burst when a surah is finished (iOS `ReaderScreen.swift:274`; reuse the burst the
   Quran tab uses on «Знаю», no stars).
6. **«Только перевод» reveal:** cross-fade (gentle) between the end sign and the Arabic on tap; draw the 28 dp ayah end sign
   (iOS `ReaderRows.swift:175, 213-224`; Android swaps instantly, plain text mark `AyahRow.kt:~255-263`).
7. **Word follow:** animate the current-word wash change (iOS easeInOut 0.12 s, `ReaderRows.swift:81`).
8. **Row padding** screen + x1, wash inset x2 (iOS) instead of screen / 8 dp; mark order note → similar → sajda; similar touch 40×48.
9. Chips (back chip etc.): snappy spring move+fade instead of tween 220 ms (`ReaderScreen.kt:736-760`).
10. One-time tajweed hint toast (`ReaderText.takeTajweedHint`, iOS `ReaderScreen.swift:279-280`).

## P2b · Mushaf pages — Sonnet
Files: `A/mushaf/**`.
1. Selected-ayah wash: primary 8 % (dark 16 %), radius 16, like the text reader (iOS `MushafPageView.swift:~237-250`); Android paints it
   gold 24/30 % like the flash (`PageCanvas.kt:176-193`). Keep gold only for the flash.
2. Animate the selected/playing underlays (fade 0.2 s) and the memory veil veiled↔revealed (easeInOut 0.55 s; alphas 0.55 hidden /
   0.4 waiting / 0.4 dimmed; wrong/hard colour 0.3 s) (iOS :149-163, 258-259; Android fixed alphas `PageCanvas.kt:166-170, 219-231`).
3. Page-number fade 0.2 s; chrome toggle with the gentle spring (iOS `MushafScreen.swift:152`).
4. Zoom toggle also in «⋯» (iOS `MushafContent+Toolbar.swift`), keep the Aa switch.

## P3 · Quran tab, mini player, Ramadan hub — Sonnet
Files: `A/home/**`, `A/player/MiniPlayerBar.kt`, `A/season/**`, `A/today/**` (only the items below).
1. **Surah row quick actions** (iOS `Home/QuranTab.swift:215-266`, `QuranTabParts.swift:199-221`): swipe right → Listen / Learning,
   swipe left → Pin / Known (Material `SwipeToDismissBox`-style with icons and colours, Step haptic at the threshold, the row springs
   back); long press → a quick menu (Listen, Pin, Learning, Known, Not started, Status…) instead of going straight to the sheet; the
   «⋯» button still opens the sheet.
2. **Mini player swipe down to stop** (iOS `MiniPlayerSlot.swift:51-76`): drag > 56 dp or a fling stops playback with a Tick; else it
   springs back (snappy). Ring track primary 14 % instead of hairline.
3. Shared-bounds (container transform) from the Quran tab «Читать» button and the lesson strip into the reader/lesson (now they just
   slide, `QuranTab.kt:590`).
4. Ramadan hub: 200 dp skeleton while loading (iOS `RamadanScreens.swift:70`; Android renders nothing `RamadanScreens.kt:90`).
5. Today edit mode: cards leave with a trailing slide + fade (iOS `TodayScreen.swift:104,111`), not fade only.

## P4 · Settings and tools — Sonnet
Files: `A/reminder/**`, `A/ayahnotif/**`, `A/settings/**`, `A/downloads/**`, `A/khatm/**`, `A/progress/**`, `A/tajweed/**`, and the
Android reminder scheduler if days need it.
1. **Reminder weekdays** (iOS `Reminder/ReminderSection.swift:70-100`): seven capsule chips bound to `UiPrefs.reminderDays`; the
   Android scheduler must honour the days (today only iOS `IosReminderPlanner` reads them).
2. Time and days rows only while the reminder is on, revealed with the gentle spring; the ayah-notification block too
   (iOS `AyahNotifSection.swift:50`).
3. Seasonal reminders inline on the Reminders page like iOS (`SettingsPages.swift:125-130`), not one level deeper.
4. Downloads: swipe-to-delete on rows with a Tick and a trailing exit (iOS `DownloadsScreen.swift:205-230`); keep undo.
5. Khatm: 200 dp skeleton while loading (Android returns nothing, `KhatmScreen.kt:~113`).
6. Progress: order as iOS (report/Ramadan row, then weakest line); empty-state action «Составить план» only without a plan, otherwise
   open the lesson (iOS `ProgressTab.swift:66-72`).
7. Settings root goals value: goal name if one, count if several, «—» if none (iOS `SettingsScreen.swift:50-58`).
8. Text size: rolling numbers (AnimatedContent slide) and a Segment haptic on steps (iOS `TextSizeScreen.swift:65-90, 111, 139`).
9. Tajweed download block: enter with fade + small move (iOS transition).

## P5 · Learning tools polish — Haiku
Files: `A/drill/**`, `A/quiz/**`, `A/lesson/**` (haptics only), `A/memorize/**`, `A/bookmarks/**`, `A/notes/**`, `A/translation/**`,
`A/words/**`, `A/tafsir/**`.
1. Drill: keep the screen on while a card shows (`FLAG_KEEP_SCREEN_ON` via the view, like iOS `DrillScreen.swift:114-118`); Success
   haptic on done; cards slide (trailing in / leading out + fade, emphasized long); done check fades in with a 12 dp rise.
2. Quiz: Segment haptic on each pick/answer, Success on «Знал» and on a flawless result (iOS `QuizScreen.swift:308, 357, 460, 557, 617`).
3. Lesson: `HapticKind.Reject` where iOS plays `.reject` (`LessonRecall.swift:236`).
4. Memorize: «Как устроен урок» as a primary-colour text link with an inkTertiary caption; «no plan» uses the shared empty state like iOS.
5. Bookmarks rows like iOS (`Bookmarks/BookmarksScreen.swift:~44-100`): plain list rows with hairlines, gold bookmark icon, one title
   «Name · 2:255», chevron, 2-line preview, Tick on delete; swipe + long-press menu only (drop the visible delete button).
6. Notes: Tick on delete; a «no match» state like iOS for searches.
7. Translation picker: Segment haptic and close the sheet when an edition is picked; the «Другие языки» chevron rotates.
8. Words popup: enter with scale 0.92 + fade.
9. Tafsir: cross-fade the ayah card on ayah change and roll the title number (AnimatedContent); Arabic (Muyassar) blocks right-to-left
   and end-aligned, sizes ×1.25 / ×1.1 like iOS (`TafsirScreen.swift:~60-85, 170-180`).

## P6 · Design system — Sonnet
Files: `A/components/Surfaces.kt`, `A/components/Toast.kt`, `A/components/Sheets.kt`, `A/motion/QhMotion.kt`.
1. Public `Modifier.qhGlass(shape)` in Surfaces.kt (surface at 0.92 + hairline; on API 31+ a light blur of what is behind is not
   available in Compose for overlays, so use a translucent surface + soft shadow), to replace the per-feature glass later.
2. Toast: glass surface + soft shadow (iOS radius 10, y 3) instead of flat surface.
3. QhMotion: add `arrive` (cubic 0.2, 0.9, 0.25, 1.15), `standard`, `fade` (150 ms ease-out) and an `orFade()` helper that becomes
   a fade under reduced motion (keep `orSnap` as is).
4. QhSheet: optional `halfExpanded` (medium detent) and optional title + close slot; defaults unchanged.

## P7 · Missing features — Sonnet (later wave, one at a time)
1. **Tarawih screen** (iOS `Tarawih/TarawihScreen.swift`, `TarawihModel.swift`) without the «listen to the imam» voice beta: from/to
   pickers with presets, save with Success + toast, nights list with undo, «mark in khatm», delete; Ramadan hub entry card while
   `SeasonWindows.tarawihIsOpen()`; Khatm Tarawih row; deep link instead of the tab root (`DeepLinkNavigation.kt:52`).
2. **Wallpaper screen** (iOS `Wallpaper/WallpaperScreen.swift`): big live preview, six looks, ayah range up to 8, Save to gallery
   (MediaStore) and Set as wallpaper (WallpaperManager), Share; deep link `wallpaper`.
3. **Widgets:** Continue reading and Ayah of the day (iOS `QuranHifzWidget/ReadingWidgets.swift`), Glance, like `LessonWidget`.

## Order (at most 3 worktree agents at once)
- Wave 1: bottom-row change (running) · P2a · P4.
- Wave 2: P1 (after the bottom row is merged) · P5 (Haiku) · P3.
- Wave 3: P2b · P6 · P7.1. Then P7.2, P7.3.
After each package: the orchestrator merges into develop, builds and checks on the emulator, then starts the next.

---

## Status 2026-12-01 (all packages merged into local `develop`, not pushed)
Built: Android debug installs, all ~2970 unit tests pass, iOS simulator build passes and launches.

**Done:** bottom action row (both platforms) · P1 feed · P2a reader/Aa sheet · P2b mushaf · P3 Quran tab · P4 settings · P5 learning
tools · P6 design system · P7.1 Tarawih · P7.2 Wallpaper · P7.3 widgets (Continue reading, Ayah of the day).

**Orchestrator fixes after review:** feed swipes bounced back to the old page (the model hears of a swipe a frame later; now only a
change of the model page moves the pager, a jump during a swipe waits for the rest); pull past a long ayah measured on the pager offset
(the pager takes every delta once it moves) and only for a long ayah; arrow centred in the gap above the row; Aa preview fades at the left
(RTL) end; wallpaper fonts preloaded (the first picture had no Arabic, saving/sharing could too); look tiles grow with their name at a
large text size; unit tests updated (fake DAO `getAyah`, bare `wallpaper` link).

**Skipped, with reason:**
- P2a: word wash animation (lives in `ui/playback`), similar-chip touch size (`ui/similar`), no route slide on «Следующая сура» (navigation
  files). Tajweed hint toast: Android already has its inline hint.
- P3: the row swipe is a two-step drag with a colour band (Android idiom), not iOS's revealed buttons; the reader's own mini bar
  (`player/ListenDock.kt`) has no swipe-to-stop yet.
- P7.2: the Dark look keeps the translation's own case (iOS uppercases it); no analytics event.
- P7.3: no Listen button and no lock-screen sizes (no Android equivalent); Glance draws Arabic in the system font.

**Owner checks (not run by the agents):** Save to gallery and Set as wallpaper on a phone; Tarawih hub card and Khatm row (only in
Shaaban/Ramadan/Eid; the screen itself opens with `quranhifz://tarawih`); reminder weekdays (no notification on a day switched off);
mushaf veil/underlay fades in «Проверить себя» and «По памяти»; new tg/uz/tr strings (TalkBack next/previous ayah, wallpaper) read by
a native speaker.

**Fixed after the round:** at the largest app text size (step 5) the mushaf top bar's second line («Джуз 2 · Хизб 4») ran into the
first line of the page (the bar was a fixed 64 dp); the bar row and the page top now grow with the text size (64 dp at the normal size).
