# UX26-H: the Quran tab and the Progress tab, native and self-explaining (wave 1, both platforms)

Read first:
- `docs/redesign/tasks/UX26-RULES.md`;
- `docs/redesign/UX26_DESIGN_RULES.md`, especially §1, §2 (no scheduler counts, «дней подряд»), §3 (open at the last place and name it) and §4;
- §1 and §4 of `docs/redesign/UX26_PLAN.md`;
- `docs/redesign/IOS_REVIEW.md` §3, §4.5 (PROGRESS-1…12) and §8 (decisions 9 and 10).

## Already in place

Packages A, B and C are merged, plus the base commit.

- **Settings is a tab.** `router.push(.settings)` switches tab.
- **`router.openLesson()`** opens the lesson cover.
- **«Смыслы».** `router.feed = FeedRequest(surah:ayah:pick:)` opens it.
- **Entry cards:** the base commit has placeholders that package G replaces in parallel.
  - iOS: `FeedEntryCard()` (no arguments) in `Features/Feed/FeedEntryRow.swift`.
  - Android: `FeedEntryCard(onOpen: (Dest.Feed) -> Unit, modifier)` in `ui/feed/FeedEntryCard.kt`.

  You place them. Do not edit their files.
- **Android wiring:** `MainTabActions.openFeed: (Dest.Feed) -> Unit`. `MainTabs.kt` passes `{ actions.openFeed(Dest.Feed()) }` with the comment `// UX26-H`. Change that one line to pass the card's `Dest.Feed`; it is your only allowed edit in `MainTabs.kt`.
- **From B:** the native components and `qhIcon`.

## You own

- iOS: `Features/Home/QuranTab.swift`, `QuranTabParts.swift`, `SurahSheetView.swift`, `HomeModel.swift`, and `Features/Progress/**` including `Analytics/`.
- Copy: `HomeCopy.kt`, `ProgressCopy.kt`, `AnalyticsCopy.kt`.
- Android:
  - `ui/home/QuranTab.kt` and the `ui/home/components/**` it uses. Not `LessonTab.kt`, `LessonCard.kt`, `PlanRow.kt`, `QuizRow.kt` or `LessonStripCard.kt` if only the Lesson tab uses it: those belong to packages D and K.
  - `ui/progress/**`.

## Tasks

### Quran tab (iOS)

- **Bar.** Remove the toolbar gear (`QuranTab.swift:35`).
- **«Продолжить».** It names the place: «Продолжить · Аль-Бакара 2:255», with the mushaf page as the second line. One tap opens the reader there. This is the most important row of the tab: the research names a lost place as the top complaint.
- **«Вы читали».** The old «Недавние» is renamed «Вы читали» (COPY-9). It never repeats the surah that is already in «Продолжить» (GAP-2).
- **Lesson strip.**
  - It has one action, `router.openLesson()`, labelled «Урок дня · 3 шага · ≈15 мин», or «Урок дня · Продолжить: Недавнее».
  - When today's lesson is done, it says «На сегодня всё» and switches to the Lesson tab (IA-3).
  - Never a scheduler count.
  - Use the shared lesson summary that the Lesson tab uses. If package D renames it, take the current name from `LessonCardCopy`.
- **«Смыслы».** Place `FeedEntryCard()` as its own section above the surah list. Remove the local `showFeed` cover and the `FeedScreen` call (`QuranTab.swift:19-47`), since the router cover replaces them.
- **List.**
  - Use one Суры/Джузы `Picker(.segmented)` from B.
  - The status filter «Все / Учу / Выучено» moves into a toolbar `Menu`, labelled with text, e.g. «Фильтр: Все».
  - Keep the `List`, but let the rows look native: remove `.plainRow()` stripping where it fights the system look.
  - Keep the swipe actions, and add the same actions to a context menu and to the surah sheet, so no action is swipe-only.
- **Search.** It stays `.searchable`, with the prompt «Сура, аят или слово». Check that «2:255» and a surah name in Russian, Tajik, Uzbek and Turkish all work. Report what does not.
- **Empty states teach.** No results: «Ничего не найдено. Попробуйте номер суры или «2:255»».
- Convert icon sizes to `qhIcon`.

### Progress tab (iOS)

Use the system large title, with no custom header (`QhLargeTitleScroll` goes), no share icon in the bar (decision 9), and an insetGrouped `List`. Sections:

1. **Ring.**
   - Under the ring: the plan line without a repeated percent, then «дата · опережаете / отстаёте».
   - Two mini numbers: «Весь Коран: N / 6236» and «Наизусть: N сур» (PROGRESS-2).
   - The ring and the map both say «пройдено» (decision 10).
2. **«Мой план ›»** row.
3. **«Неделя».**
   - A Swift Charts `BarMark` (iOS 16+) replaces the hand-drawn chart in `ActivitySection.swift`.
   - Keep the day selection and the VoiceOver summaries.
   - Above the chart: «N дней подряд», never «Серия» (design rules §4). Change `ProgressCopy.streakLabel` and its other uses in 5 languages.
   - Missed days are neutral grey, never red.
4. **«Трудные места».** The only entry to the drill. The action word is «Тренировать». The row says what it is: «Аяты, где вы чаще ошибались».
5. **Map.** Collapsed by default, with a Суры/Джузы switch inside it (PROGRESS-7). It stays custom-drawn. Every cell has a VoiceOver label.
6. **«Отчёт для устаза».** A row with a description; the only report entry.
7. **«Слабее всего: …, N%».** One line, when there is data.
8. **«Итоги Рамадана».** A row only for the 30 days after Eid, using the existing season helpers. It opens the existing summary screen; package I owns that screen.

Also:
- **«Подробно» (analytics):** hide the row on both platforms. Keep the route and the screen behind the flag; the deep link still works on iOS. Intervals and scheduler counts live only there.
- **ReportSheet:** the main action is «Картинка за неделю»; the rest go under «Другие варианты» (PROGRESS-9). Check the image save path for the crash noted in `IOS_PRO_PLAN.md:25`, and fix it if you find it.

### Android

The same structure.
- **Quran tab:**
  - no gear;
  - «Продолжить · <place>»;
  - the lesson strip;
  - «Вы читали»;
  - the `FeedEntryCard` section, wired to `MainTabActions.openFeed`;
  - the picker plus the labelled filter menu;
  - the search prompt;
  - long-press menus as twins of the swipes.
- **Progress:** no extra header actions, the same sections, «дней подряд», «Трудные места» as the only drill entry, the report row and «Итоги Рамадана» after Eid.

## Done when

- The common build/test command passes, with the progress and home tests updated.
- The iOS build passes.
- The report includes:
  - what moved where;
  - any metric you changed (covered vs learned);
  - the removed entry points;
  - the search cases that fail;
  - the four questions for the Quran tab and the Progress tab.
