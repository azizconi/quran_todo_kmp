# UX26-J: the Android reader, mushaf and player at parity (wave 1, last batch, Android)

Read first:
- `docs/redesign/tasks/UX26-RULES.md`;
- `docs/redesign/UX26_DESIGN_RULES.md`, especially §1, §3 and §6;
- the report of package F in the merge commit message for UX26-F (`git log --grep "UX26-F"`), and F's iOS code in `iosApp/iosApp/Features/Reader/`, `Features/Mushaf/` and `Common/QuranText.swift`. Mirror F's decisions; do not invent different ones.

Packages A to I are merged.

Android has no voice features until the iOS 2.1 results (decision §15.11a). Skip «Следить за чтением» and «Проверьте себя голосом». Keep the existing «Проверьте себя» check mode without voice.

## The problem to solve

The Android reader should follow the same rules as iOS:
- labelled app-specific actions;
- every gesture with a visible twin;
- separate Arabic and translation sizes with a live preview;
- the mushaf zoomed by buttons;
- sound that does not die with the screen off.

The research has a strong signal from Android users in our audience: in one RuStore sample, 7 of 21 reviews were about sound stopping when the screen locks. On aggressive battery savers (Xiaomi, Huawei, Oppo, Vivo, some Samsung), a foreground media service is not always enough.

## What F left for you (from its report)

- **Strings.** All new reader strings are in `ui/i18n/ReaderVoiceCopy.kt` (`readerVoiceCopy(language)`, `rememberReaderVoiceCopy()`): strip labels, «Смыслы с этого места/аята», «Текст и шрифт», smaller/larger, `repeatState(n, total)`, zoom labels. Use them; do not duplicate them.
- **Repeat state.** `ReaderViewModel.repeatProgress: StateFlow<RepeatProgress?>` and `ReaderAudioState.repeatsRemaining` drive «Повтор N из M».
- **Arabic line heights** (× font size, from `QhQuranFace.readingLineFactor`, measured over all Quran words):

  | Face | Factor |
  |---|---|
  | amiri | 2.2 |
  | madinah | 1.9 |
  | scheherazade | 2.2 |
  | lateef | 1.9 |
  | naskh | 1.9 |
  | nastaliq | 2.6 |
  | ruqaa | 2.2 |

- **Zoom.** Button steps 1, 1.5, 2, 3, 4. Only the current page is re-rendered, at 2× density, from 1.5× zoom up; the bitmap is dropped at 1×.
- **Tajweed contrast fails in the light theme.** It is below 4.5:1 on paper for the worst palette (sand). Fix the shared palette on both platforms: the iOS `Features/Common/TajweedPalette.swift` (you may edit it) and its Kotlin mirror (find it, e.g. by `#D4573F`).

  | Rule | Now | Ratio | Suggested |
  |---|---|---|---|
  | gray (hamzat wasl, lam shamsiyah, silent) | #7F848D | 3.48 | #6B7077 |
  | madd normal | #D4573F | 3.72 | #BA4C37 |
  | idgham with ghunna | #3F8A24 | 4.00 | #397E21 |
  | ikhfa | #2A8C74 | 3.82 | #257D68 |
  | ikhfa shafawi | #6A8A1C | 3.70 | #5D7918 |
  | qalqalah | #0A87AD | 3.83 | #09799B |

  Recompute every tajweed colour against every paper of every palette, in both themes. Write a unit test that checks 4.5:1 for all of them from the Kotlin values, then make iOS use the same values. The dark theme passes already; keep it passing.

## You own

- Android: `ui/reader/**`, `ui/mushaf/**`, `ui/playback/**`, `ui/listen/**` (if the player UI lives there), `ui/tajweed/**`, `ui/translation/**`.
- Copy: none of your own. Reuse F's keys in `ReaderCopy`, `MushafCopy`, `PagesCopy`, `AyahActionsCopy` and `AudioCopy`. You may add keys to those files for Android-only lines, e.g. the battery step; F is merged.
- **The «Чтение и звук» row:** one row in Android `ui/settings/` (E is merged). Make the smallest edit and report it.
- **The manifest:** `AndroidManifest.xml`, only if a permission or intent is needed, and report it. Do not add `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`: open the system list screen instead.

## Tasks

### 1. The reader chrome

- **Top bar.**
  - The title opens GoTo and shows a visible ▾.
  - The subtitle shows «с. 50 · джуз 3».
  - Trailing: «Aa» and «⋯» only.
- **The labelled action strip** under the surah header: «Слушать», «Проверьте себя», «Страницы». Material outlined buttons with an icon and text; they scroll horizontally at large font scales.
- **The «⋯» menu** repeats the strip actions, plus «Смыслы с этого места» (`Dest.Feed(surah, ayah)`) and «Перейти к аяту…».
- **The ayah sheet** gets «Смыслы с этого аята». Every long-press action is also reachable from the sheet, which opens with a visible tap on the ayah number.
- **The «Aa» sheet** (`AppearanceSheet.kt`):
  - separate Arabic (22…70) and translation (13…40) sliders, each with «−» / «+», over a live preview with the ayah and its translation;
  - a row «Текст и шрифт…» that opens E's screen (`Dest.TextSize`).

### 2. Arabic text in list mode

Use F's line heights per face, in sp, from F's report or code. Keep:
- no letter-spacing;
- start alignment at large sizes;
- no `maxLines` and no ellipsis on Arabic.

Check the tajweed colour contrast on Android with F's ratios, and fix the same colours.

### 3. The mushaf

- **Zoom 1–4×:**
  - pinch;
  - double tap (2×, then reset);
  - «−» / «+» buttons in a small control at the bottom edge.
- **Panning.** One finger pans when zoomed. Paging works only at 1× or at the edge; use `HorizontalPager` with `userScrollEnabled` tied to the zoom.
- **Memory.** Do not re-render bitmaps at more than 2×.
- **Never re-flow the page.**
- **A labelled «Текст» button** in the mushaf top bar returns to the list at the same ayah.
- **Landscape.** The existing landscape support (`MushafScreen.kt:287-291, 661-667`) keeps the current page and ayah on rotation. Check this and fix it if needed.

### 4. The player

- **Visible repeat state.** «Повтор 3 из 10», not reset by a stray tap.
- **The dock's Arabic size.** It uses `ReadingSizes`, wrapping instead of being capped at 30 (`PlayerDockBody` / its Android twin).
- **Background audio.** The sound and the «аят — перевод» sequence keep playing with the screen off. `PlaybackService` is a `mediaPlayback` foreground service; check that the notification has play, pause and next controls.

### 5. «Звук при выключенном экране», taught at the event

**Detect the event.** While playing, store a flag «playing since T». The flag is cleared on a user pause, on stop, or when the queue ends. If the app starts, or the service is created, and finds the flag set with no user stop, the system killed the playback. Write this logic in a small testable class with unit tests.

**The card.** On the next player or reader open after such a kill, and only when `PowerManager.isIgnoringBatteryOptimizations(packageName)` is false, show a card above the player:
- the text: «Звук остановился, когда погас экран? Разрешите приложению работать в фоне.»
- a button, «Открыть настройки». It opens `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` and falls back to the app details screen.
- «Не сейчас». The card shows at most 2 times in total.

**The Settings row.** Under «Чтение и звук» (E's section), add «Звук при выключенном экране», with the value «Разрешено» or «Ограничено системой» and the same action. Some vendors put this setting elsewhere; one line under the row says «На Xiaomi, Huawei и других: Настройки → Батарея → приложение → Без ограничений». Put the text in `AudioCopy`.

### 6. «Страницы / Текст»

The switch is on the reader screen (the strip and the mushaf «Текст» button). The stored mode is remembered per person, as today.

## Done when

- The common build/test command passes, with tests for the kill detection and the zoom state, if it is a pure state class.
- The Android build passes. Launch it once on the emulator if the orchestrator's rules allow; otherwise leave that to the orchestrator.
- The report includes:
  - what mirrors F, and anything that differs and why;
  - the battery flow;
  - the four questions for the reader, the mushaf and the player.
