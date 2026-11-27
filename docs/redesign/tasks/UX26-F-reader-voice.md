# UX26-F: the surah screen, the mushaf, the player and read-along by voice (wave 1, iOS)

Read, in this order:
1. `docs/redesign/tasks/UX26-RULES.md`.
2. `docs/redesign/UX26_DESIGN_RULES.md`, especially §1 (toolbar icons), §3 (the reader), §5 and §6 (Arabic text).
3. The «Экран суры» part of §4 and §5 of `docs/redesign/UX26_PLAN.md`.
4. `docs/redesign/IOS_PRO_PLAN.md` §6.6 (what we may promise), §7 (how it looks), and §15 decisions 2 and 10 (free vs Plus; names).

Package J does the Android reader afterwards from your Copy keys; keep strings in Kotlin Copy files.

## What is already in place

Packages A, B and C are merged, plus the base commit.

- **From A:**
  - `SessionFollower` now has `wordInAyah` and `endSurah`;
  - `VoiceAllowance`;
  - the `FeaturesCopy` texts FOLLOW and VOICE_CHECK;
  - `DeepLinkKind.FOLLOW`.
- **From C:**
  - `router.pendingReadAlong: ReadAlongRequest?`, which you consume and set back to nil;
  - `openReader(_:ayah:origin:in:readAlong:)`;
  - `Route.hidesTabBar`, so the reader and mushaf hide the tab bar;
  - `router.feed = FeedRequest(surah:ayah:)` opens «Смыслы».
- **From B:** `QhBottomBar`, `FeatureIntroSheet`, `qhIcon`, `.qhReadingSurface()`.
- **Base commit:** `ReadingPrefs` limits come from `ReadingSizes` (Arabic 22…70, translation 13…40).

## The problem to solve

**People can't find the voice features.**
- «Следить за чтением» is free and unlimited. It was planned for the reader and the mushaf but never built.
- «Проверьте себя голосом» exists only inside the lesson's Recall step. In it the text is hidden and the words appear as you recite them correctly. One use per day is free; after that it needs Hifz+.

The engine is ready:
- `Services/Recitation/RecitationEngine.follower(surah:)`;
- `VoiceSession`;
- `LiveFollower` / `SessionFollower` in `commonMain/common/voice/live/`;
- `VoiceIntroSheet` in `Features/Lesson/LessonVoice.swift`;
- the Tarawih listener in `Features/Tarawih/TarawihModel.swift`.

The research adds three reader rules:
- app-specific actions need text labels;
- every gesture needs a visible twin;
- the mushaf must zoom with buttons, because a full page on a phone is small and people with poor eyesight cannot enlarge it today.

## You own

- `iosApp/iosApp/Features/Reader/**`, `Features/Mushaf/**`, `Features/Player/**`, `Features/Recitation/**`, `Services/Recitation/**`.
- `Features/Common/RecallControls.swift`, `Common/RecallVoice.swift`, `Common/QuranText.swift`, `Common/RecallPassage.swift`, `Common/RecallSupport.swift`.
- `Features/Lesson/LessonVoice.swift` (move it).
- `Features/Tarawih/TarawihModel.swift`, only to move the mic capture onto the shared loop.
- `iosApp/iosApp/Info.plist`: the microphone usage text only.
- Copy:
  - `ReaderCopy.kt`, `MushafCopy.kt`, `PagesCopy.kt`, `AyahActionsCopy.kt`, `AudioCopy.kt`, `GoToCopy.kt`, `HintsCopy.kt`, `PlayerCopy.kt` (if it exists);
  - the voice strings in `iosApp/iosApp/Features/Recitation/VoiceCopy.swift`, except its tarawih strings (package I). Move them into a Kotlin Copy file if that is simple; otherwise keep them, in 5 languages.

## Tasks

### 1. Shared mic loop

New `Services/Recitation/MicLoop.swift`. It handles:
- capture through the existing `RecitationAudioCapture`;
- the tick loop that feeds the follower;
- the input level for the UI;
- interruptions (calls, Siri, route changes such as AirPods), pausing and resuming cleanly;
- the permission state.

Move `VoiceSession` (the lesson/recall check) and the Tarawih listener onto it, with no behaviour change for them.

### 2. Reader chrome: labelled, no hidden gestures

- **Toolbar: only universal icons.**
  - The title opens GoTo, with a visible chevron: «Аль-Бакара ▾».
  - The subtitle shows the mushaf page and juz: «с. 50 · джуз 3». This is how «Текст» keeps the link to the page.
  - The trailing items are «Aa» and «⋯». Hit areas are 44×44; use `qhIcon`.
  - Remove the unlabelled «Страницы», eye and mic icons from the toolbar.
- **The labelled action strip** sits right under the surah header: «Слушать», «Следить за чтением», «Проверьте себя», «Страницы».
  - Use system bordered buttons, each an SF Symbol plus text.
  - It scrolls horizontally at AX sizes, and scrolls away with the content.
- **The «⋯» menu** repeats every strip action with labels, so they stay reachable after the strip scrolls away. It also holds «Смыслы с этого места» (`router.feed = FeedRequest(surah:, ayah: <top ayah>)`) and «Перейти к аяту…».
- **Ayah actions.** The ayah action sheet gets «Смыслы с этого аята» (`router.feed = FeedRequest(surah:, ayah:)`). Every action you reach by a long press must also be in this sheet, which a visible tap on the ayah number opens.
- **«Aa» sheet.**
  - Keep it compact.
  - It has separate Arabic and translation sliders, each with «−» / «+» buttons and a live preview line.
  - Add a row «Текст и шрифт…» that opens the Settings screen through `router.open(url:)` with `DeepLink.build(SETTINGS_TEXT)`, or through `Route.textSize`.
- **VISUAL-6.** Drop the medallion over the cartouche, and the ▾ name button if the principal title already opens GoTo. The first ayah should sit in the top half of the screen.
- **No TipKit tip in the reader.** The labels do the work.

### 3. Arabic text in «Текст» (list) mode (`Common/QuranText.swift`)

- **Line height.** About 1.9–2.2× the font size, set per face. Check on each face that shadda with harakat and the pause marks never touch the line above, at 22, 32, 52 and 70.
- **No letter-spacing.**
- **No full justification with wide spaces at large sizes.** Use the natural start alignment, right for Arabic.
- **No caps.** No `minimumScaleFactor` and no `lineLimit` on Arabic.
- **Contrast.** The Quran text colour against the reading surface is at least 7:1 in both themes, and each tajweed colour is at least 4.5:1. Write the measured ratios in your report and fix the colours that fail. Tajweed colours are yours if they live in `Features/Tajweed`; otherwise report them.
- **Report the numbers** you chose per face, so package J uses the same on Android.

### 4. The mushaf: zoom and a visible way back

- **Zoom 1–4×** on a page, by:
  - pinch;
  - double tap (2× around the tap; double tap again resets);
  - visible «−» / «+» buttons in a small glass control at the bottom edge, shown while the page is zoomed or after one tap on the page.
- **Keep the zoom per session.** A zoomed page pans with one finger. Swiping between pages works only at 1× or at the page edge, so the gestures do not fight.
- **Memory.** Never re-render pages at more than 2× scale for zoom; scale the existing image. If that blurs too much, render the current page only at 3×. Report the memory you saw in a debug build, if you can measure it without a simulator; otherwise describe the approach.
- **The mushaf is never re-flowed.**
- **A visible way back to «Текст».** The mushaf toolbar has a labelled «Текст» button (SF Symbol plus text) that returns to the list reader at the same ayah.

### 5. «Следить за чтением» in the reader (`Features/Recitation/ReadAlong.swift`, `ListeningPanel.swift`)

- **`ReadAlong`** is `@Observable` and wraps `SessionFollower(start: <the ayah at the top of the screen>, endSurah: surah)`. Its states:
  - preparing (model download %, via the existing `RecitationModel`);
  - listening;
  - interrupted;
  - micDenied (a clear message and a button to open Settings);
  - failed;
  - surahDone («Сура прочитана», with «Следующая сура»).
- **`ListeningPanel`** replaces the player dock while active (bottom `safeAreaInset`, `QhBottomBar`). It shows:
  - a level pulse;
  - «Слушаю · аят 255»;
  - «Стоп»;
  - after 6 s without progress: «Не слышно? Читайте громче и ближе к телефону».

  Starting the panel stops the audio player, and playing stops listening.
- **In the reader** (`ReaderScreen.swift`):
  - The current ayah uses the existing follow/auto-scroll path (`followTarget`, `bring(_:anchor:)`).
  - The word highlight is `FollowedQuranText` with `wordInAyah`.
  - A manual drag pauses auto-scroll; the existing «К текущему аяту» chip brings it back.
- **In the mushaf** (`MushafContent+Actions.swift` / `+Toolbar.swift`):
  - a labelled «Следить» button in the mushaf toolbar;
  - as the ayah changes, set the page to `MushafPages.pageOf(surah, ayah)`, and highlight the ayah the same way playback does.
- **Entry points:**
  - the strip;
  - the «⋯» menu;
  - `router.pendingReadAlong`, for the `quranhifz://follow/S/A` deep link and the catalog.
- **First use.** `VoiceIntroSheet` once, covering privacy, the model download and the FOLLOW text in one sheet. No second sheet. Put the honest line from §6.6 in the panel's info button: «Сверяет слова, а не таджвид. Лучше в тихой комнате. Не заменяет учителя.»
- **Gating:** none. It is free and unlimited.

### 6. «Проверьте себя голосом» in the reader's check mode

- **The move.** Move `LessonVoice` to `Features/Recitation/VoiceCheck.swift` and keep `typealias LessonVoice = VoiceCheck`, so the lesson package compiles unchanged.
- **The mic in check mode.** `RecallControlsHost` (`Common/RecallControls.swift`) gains `voice: RecallVoice?`.
  - The mic shows only while the ayah is hidden.
  - Words open as recited, and wrong words turn red at the end, the same as in the lesson.
- **False mistakes.** A tap on a red word offers «Я прочитал верно», which clears it and does not count it. This is how a false mistake is removed in one tap.
- **The limit is shown first.** When the person is not Plus, the mic button shows «1 раз в день бесплатно» before they start.
- **Gate:** `store.isPlus || VoiceAllowance.canUse(today)`; call `use(today)` on start. When it is used up, open the paywall with the reason «Проверьте себя голосом — 1 раз в день бесплатно».
- **Not in this package:** voice in the mushaf `CheckPanel`. Note it as a follow-up.

### 7. The player (`Features/Player/**`)

- **Repeat state.** While a repeat is set, the player dock shows «Повтор 3 из 10», and the state is not reset by a stray tap.
- **The «аят — перевод» sequence** keeps playing with the screen locked.
- **Lock screen.** Check that `IosNowPlaying.kt` (shared Kotlin, iosMain) shows the controls; the orchestrator tests it on a device. Do not rewrite it; fix only what you find broken, and report it.
- **The dock's Arabic size.** Use `ReadingSizes` via `ReadingPrefs`, capped only by the available space with wrapping, not by a fixed 30.

### 8. Mic permission text

Rewrite `NSMicrophoneUsageDescription` in `Info.plist`, and its localizations if the project has `InfoPlist.strings`. The meaning: «Микрофон нужен, чтобы следить за вашим чтением. Голос обрабатывается на телефоне, не записывается и никуда не отправляется.» The permission is asked at the first voice use only, never at launch.

## Done when

- The common build/test command passes.
- The iOS build passes.
- Your report includes:
  - the state machine of `ReadAlong`, and how interruptions are handled;
  - the gating code path;
  - the Arabic line heights per face and the contrast ratios;
  - the zoom approach and its memory;
  - what the orchestrator must test on a real iPhone: Al-Mulk read aloud, the lock screen, AirPods, an incoming call, mushaf zoom at 4×;
  - the four questions for the reader, the mushaf, «Следить за чтением» and «Проверьте себя голосом».
