# UX26-D: the lesson and the Lesson tab, self-explaining (wave 1: iOS and the shared lesson logic)

Read, in this order:
1. `docs/redesign/tasks/UX26-RULES.md`.
2. `docs/redesign/UX26_DESIGN_RULES.md`, especially §2 (the lesson), §4 (words) and §5 (explanations are a debt).
3. The «Урок дня» part of §4 in `docs/redesign/UX26_PLAN.md`.
4. `docs/redesign/IOS_REVIEW.md` §4.1 (LOOP-1…14) and §8 (owner decisions).
5. For the method, the «Урок дня» section of `docs/redesign/research/UX26_RESEARCH.md`.

Package K mirrors this package on Android after you merge, so put every new rule in shared Kotlin with tests, and every string in the Copy files.

Packages A, B and C are merged, plus the base commit.

From A:
- `FeaturesCopy` (the LESSON texts);
- `UiPrefs.isFeatureIntroSeen` / `markFeatureIntroSeen`;
- `VoiceAllowance`;
- `ReadingSizes`.

From B:
- native `QhButton`, segmented control and sheets;
- `QhBottomBar`, `FeatureIntroSheet`, `qhIcon`, `.qhReadingSurface()`.

From C:
- the lesson is a full-screen cover (`Router.openLesson()` / `closeLesson()`) with its own `NavigationStack`, `lessonSessionPath`;
- `push(.lesson)` opens the cover;
- `replaceTop(.plan)` inside the cover pushes the plan on top.

## The problem to solve

**The scroll area is tiny.** On an iPhone 14 Pro the lesson shows about 300 pt of scrolling ayahs; the rest is fixed.
- Top: `LessonTopBar`, three step-progress columns, `PassageHeader`, the Слушать/Читать/Вспомнить segment, and the hint line with a progress bar.
- Bottom: the «Ваша очередь» line, three round buttons, and a full-width «Дальше».

**People don't understand the lesson mode.**

The research says the fix is not an explanation. The day has to be visible as a short, finite list: three blocks with concrete ayahs and minutes, one main button, and inside «Новое» the verbs «Слушать → Читать → Вспомнить» in plain sight. No competitor gives a ready day in these terms; making it obvious is the product.

## You own

- iOS:
  - `iosApp/iosApp/Features/Lesson/**`, except `LessonVoice.swift` (package F moves it);
  - `Features/Listen/**`;
  - `Features/Home/LessonTab.swift`, `Home/LessonCardView.swift`;
  - `Features/Common/RecallBottomBar.swift`, `Common/RecallSheets.swift`, `Common/HifzAyahContent.swift`;
  - `WelcomeBack*`, wherever it lives;
  - `Features/Plan/**`, but only for entry and wording changes. Package I converts Plan's header.
- Shared Kotlin:
  - `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/lesson/**`, `ui/hifz/**`, `ui/listen/**`, `ui/plan/**` (logic);
  - their tests in `commonTest`.
- Copy: `LessonCopy.kt`, `LessonListenCopy.kt`, `LessonCardCopy.kt`, `WelcomeBackCopy.kt`, `PlanCopy.kt`, `ListenCopy.kt`, `HifzCopy.kt`, `PauseCopy.kt`, `SummaryExtrasCopy.kt`.
- Not Android UI: package K does it from your shared code.

## Tasks

### 1. The Lesson tab (iOS `LessonTab.swift`, `LessonCardView.swift`)

- **Large title, no gear.** A system large title, no custom collapsing header. Remove the gear: Settings is a tab now (C's report, line 18).
- **Layout.** `List` (insetGrouped). The first section is the lesson card; then «Мой план» (always visible), «Тест» (when ready), the active Хатм card, the season card, and «Как устроен урок».
- **The lesson card** shows the three blocks of today, each on its own row with a concrete range and minutes:
  - «Новое · Аль-Мульк 1–5 · ≈6 мин»;
  - «Недавнее · Аль-Мульк 1–15 · ≈4 мин»;
  - «Старое · Ан-Наба · ≈5 мин».

  A finished block gets a checkmark and stays visible. Above the rows: «3 шага · ≈15 мин».
  - Never show counts like «143 к повторению» or abstract rules.
  - No long-press anywhere.
  - «Урок дня» appears once (VISUAL-4 / COPY-8).
- **One primary button,** named by the action: «Начать урок», or «Продолжить: Недавнее» (the next unfinished block). It calls `router.openLesson()`.
- **When the day is done,** the button disappears. The card says «На сегодня всё» plus one line about tomorrow: «Завтра: Новое · Аль-Мульк 6–10».
- **«Короткий урок».** Under the button, a secondary text button «Мало времени? Короткий урок: Новое и Старое». It runs today's lesson without «Недавнее»; the skipped review stays due tomorrow.
  - Add this to the shared lesson logic as an option of the day with a test.
  - Hide the button when today has no «Недавнее» block, or when review is behind (see 3).
- **Days in a row.** «дней подряд» replaces «Серия» in all your Copy files, in 5 languages: `LessonCopy.streakFmt`, `PauseCopy`, `WelcomeBackCopy`. A day counts for the smallest finished block. Check the shared rule and test it; if it needs the full lesson today, change it.
- **Season card.** Keep it, and make sure it covers three windows, using the existing season helpers:
  - in Ramadan, the hub;
  - in Shaaban, «Рамадан через N дней» with what can be prepared;
  - for 30 days after Eid, «Итоги Рамадана».

  Package I builds the screens' off-season states. You only place the entries.

### 2. The lesson session (iOS `LessonScreen.swift`, `LessonNewCard.swift`, `LessonRecall.swift`, `LessonReviewCard.swift`, `LessonSummary.swift`)

1. **System bar instead of the custom header.**
   - Use the system navigation bar in the cover's `NavigationStack`. Drop `LessonTopBar` and the UIKit `SwipeBackGate`.
   - The inline title is the block («Новое», «Недавнее», «Старое»), with the subtitle «Шаг 1 из 3 · ≈6 мин». Use `.navigationSubtitle` on iOS 26 if the SDK has it; otherwise a principal `VStack` with two lines that scale with Dynamic Type.
   - `.toolbarTitleMenu` lists the blocks and the steps as a shortcut. iOS draws its chevron, so it is visible. It is not the only way to move.
   - Toolbar:
     - `xmark` in `.cancellationAction`, with a confirmation when leaving mid-block, as now;
     - a «⋯» `Menu` with labelled items: «Перевод» (toggle), «Настройки прослушивания» (the existing settings as a `Form` sheet), and «Как устроен урок» (the LESSON `FeatureIntroSheet`).
2. **The steps are visible, in the scroll.** The scroll content starts with a one-line step row «Слушать › Читать › Вспомнить».
   - The current step is bold and tinted; done steps have a checkmark. Each step is a button that jumps to it, as the old segment did.
   - It wraps to two lines at AX sizes and scrolls away with the content.
   - In «Недавнее» and «Старое» there are no sub-steps; show the range instead («Аль-Мульк 1–15»).
3. **Everything else scrolls.**
   - `PassageHeader` (surah, range, Arabic name) moves into the scroll content, together with the one-line hint for the step and the ayahs.
   - The hint is plain words in the user's language. In «Слушать»: «Слушайте аят и повторяйте за чтецом». In «Вспомнить»: «Прочитайте по памяти, текст скрыт».
   - The ayah area must take at least 60% of the screen height on a 14 Pro and at least 50% on an SE. Estimate it in your report; the orchestrator measures it.
4. **One bottom bar** (`QhBottomBar` in `.safeAreaInset(edge: .bottom)`). Main buttons are 56–64 pt high.
   - **Слушать:** replay, play with the echo ring (keep `EchoRing`), and «Дальше» as the prominent button on the trailing side.
     - The repeat counter is always visible in the bar: «Аят 2 из 6 · повтор 1 из 3» (`LessonListenCopy.ayahProgress`).
     - «Ваша очередь · 3 с» shows only while the echo pause runs.
   - **Читать:** «Дальше» (and replay if useful).
   - **Вспомнить:** `RecallBottomBar` becomes one row: «Подсказка», «Послушать», «Прочитать вслух», then «Показать», or «Помню» / «Ошибся» after showing.
     - The text is hidden by default.
     - Each «Подсказка» or «Показать» is counted as a peek, as the shared recall logic does now. Keep that, and check it with a test.
     - No timers.
   - The bar stays one row at the default size and may wrap to two rows at AX sizes. Use icons with labels; at AX sizes, icons with accessibility labels.
5. **Self-grade words:** «Помню» / «Ошибся» everywhere (owner decision §8.4). Fix `HifzCopy`, which still says «Трудно», and every leftover in your Copy files.
6. **«Прочитать вслух» allowance.**
   - Allow it when `store.isPlus || VoiceAllowance.canUse(today)`; call `use(today)` on start.
   - Before the person starts, show «1 бесплатная проверка в день» near the button when they are not Plus. Say the limit before, never after.
   - When it is used up, show the paywall as today.
   - Package F moves `LessonVoice` to `Features/Recitation/VoiceCheck.swift` with a `typealias LessonVoice`, so your code compiles either way.
7. **Translation size.** The translation under ayahs in the lesson and recall uses `ReadingPrefs.shared.translationSize` through `.qhText({ $0.body.sized(size) })`, so it also follows Dynamic Type. Arabic uses `ReadingPrefs.shared.size`.
8. **No automatic intro sheet.** The first lesson is the tutorial: the step row, the plain hints and the labelled buttons carry it. «Как устроен урок» opens the LESSON `FeatureIntroSheet` from the «⋯» menu and from the Lesson tab. No TipKit tip in the lesson.
9. **Linking ayahs (the method rule).** «Новое» starts from the last ayahs of the previous new passage.
   - When the previous new passage ends right before today's in the same surah, «Слушать» and «Читать» begin with up to 2 of its last ayahs.
   - They are marked «Связка с прошлым уроком», dimmed, not graded and not counted in progress.
   - Do this in the shared lesson logic with tests. If it cannot be done without changing the scheduler's stored data, skip it and explain why in your report.
10. **Coming back after a break,** for absences of 2 or more days or when review is behind:
    - The `WelcomeBack` card drops «Пропущено {n}» and uses one calm line: «С возвращением. Сегодня начнём с повторения.»
    - «Лучшая серия: {n}» becomes «Лучший результат: {n} дней подряд». The «Догнать за несколько дней» and «Облегчить неделю» choices stay.
    - The order becomes «Недавнее» / «Старое» before «Новое» that day, and the card says so in that line. «Новое» is not locked.
    - Missed review is spread over several days with a daily cap. Check whether the shared logic already does this when the person picks «Догнать за несколько дней», and what happens when they pick nothing. Test it.
    - No red colour for missed days.
11. Convert the `.font(.system(size:))` icon sites in your files to `qhIcon`, and remove the fixed sizes and caps (`LessonScreen.swift:212`).
12. **Keep all behaviour:** the listen queue, echo, repeats, recall hints, grading, summary, reminder ask and welcome-back. Only the order after a break, «Короткий урок» and the linking ayahs are new behaviour.

### 3. The summary

`LessonSummary` ends with «На сегодня всё» and the tomorrow line (the same text as the card), then one primary «Готово» that closes the cover. Keep the reminder ask: it is the moment of need for notifications.

## Done when

- The common build/test command passes. New tests cover:
  - «Короткий урок»;
  - the day counting for the smallest step;
  - review-first after a break and the daily cap;
  - the linking ayahs, or an explanation of why they were skipped;
  - the peek counter.
- The iOS build passes.
- Your report includes:
  - the estimated scroll-area heights before and after;
  - the new and renamed Copy keys (old → new);
  - the shared contracts package K needs on Android (function names and states);
  - anything you could not keep identical.
