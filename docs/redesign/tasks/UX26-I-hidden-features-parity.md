# UX26-I: features that explain themselves, the first run, parity and names (wave 1, both platforms)

Read first:
- `docs/redesign/tasks/UX26-RULES.md`;
- `docs/redesign/UX26_DESIGN_RULES.md`, especially §0, §4 and §5 («Explanations are a debt»);
- «Скрытые функции» in §4 and §7 of `docs/redesign/UX26_PLAN.md`.

## What is already in place

Packages A, B, C, D and E are merged, plus the base commit.

- **Texts and flags:** `FeaturesCopy` texts for every feature; the `UiPrefs` intro flags; the `DeepLink` kinds.
- **B's components:** `FeatureIntroSheet`.
- **C's Tarawih cover:** it has a system close button.
- **E's text presets:** shared `TextPresets` («Обычный / Крупный / Очень крупный» → text step, Arabic and translation sizes) and the «Возможности» catalog.
- **D's Lesson tab season card:** it covers Ramadan, Shaaban and the 30 days after Eid. H adds «Итоги Рамадана» to «Прогресс» after Eid.

## The problem to solve

- **Unknown features.** Nobody knows what «Таравих со мной» is or how it works, and «Слушать имама» sits behind a hidden «beta» switch.
- **Hard to reach.** Хатм по намазам, Рамадан outside the season and Итоги Рамадана are reachable only by deep link.
- **No explanation.** Заметки, Тест and Трудные места have no explanation.
- **Names differ.** The khatm has three names and the hard places four.

The research is clear that an explanation sheet does not fix this. A feature is understood when:
- its first screen says what it is in one line;
- its empty state teaches and offers the first action;
- its buttons are verbs.

Use sheets only where the first screen cannot carry the explanation.

## You own

- **iOS:**
  - `Features/Tarawih/TarawihScreen.swift` (not `TarawihModel.swift`, which belongs to F);
  - `Features/Khatm/**`, `Features/Season/**`, `Features/Quiz/**`, `Features/Drill/**`, `Features/Notes/**`, `Features/Onboarding/**`, `Features/WhatsNew/**`, `Features/Similar/**`;
  - `Features/Plan/**`, for the native header only. D changed Plan's wording; rebase and keep it.
- **Copy:** `KhatmCopy.kt`, `SeasonCopy.kt`, `SeasonUiCopy.kt`, `DrillCopy.kt`, `QuizCopy.kt`, `OnboardingCopy.kt`, `WidgetCopy.kt`, `SimilarCopy.kt`, `NotesCopy.kt` (if it exists).
  - The tarawih strings of `iosApp/iosApp/Features/Recitation/VoiceCopy.swift`: move them into `SeasonUiCopy.kt`, and remove them from `VoiceCopy.swift` in one small edit. Report it.
- **Shared Kotlin:** `commonMain/.../ui/onboarding/**`, `ui/khatm/**`, `ui/season/**`, `ui/quiz/**`, `ui/drill/**` and their tests.
- **Android:** `ui/khatm/**`, `ui/season/**` except `SeasonSection.kt` (E), `ui/quiz/**`, `ui/drill/**`, `ui/notes/**`, `ui/onboarding/**`, `ui/whatsnew/**`, `ui/similar/**`, `ui/plan/**` (header only).

## Tasks

### 1. Every feature screen explains itself (both platforms)

Apply this to Таравих со мной, Хатм, Хатм по намазам, Рамадан, Последние десять ночей, Тест, Трудные места, Мои заметки and Похожие аяты:

- **Lead line.** The top of the screen (a `List` header, or the first row) has one plain line saying what it is, taken from `FeaturesCopy.oneLine`. For example: «Хатм — прочитать Коран целиком. Выберите срок, и приложение разделит его на дни.»
- **A teaching empty state with an action** (`ContentUnavailableView` with a button on iOS):
  - Хатм without a plan: «Выберите срок» with the preset buttons.
  - Заметки: «Заметок пока нет. Нажмите на номер аята и выберите «Заметка»».
  - Трудные места with no data: «Пока нет трудных мест. Они появятся после первых проверок в уроке».
  - Тест before it is ready: what unlocks it, in one line.
- **«Как это работает»** in the screen's «⋯» menu opens `FeatureIntroSheet` with the `FeaturesCopy` steps. Android uses its own sheet with the same texts.
- **Automatic first-open sheet** only for «Таравих со мной» and «Хатм по намазам». Their first screen depends on the imam's reading or the prayer times and cannot explain itself. Record the seen flag in `UiPrefs`. Every other screen gets no automatic sheet.
- **Buttons are verbs:** «Начать хатм», «Отметить ночь», «Тренировать», «Сравнить», «Начать тест».

### 2. Tarawih (iOS)

- Remove the hidden `@AppStorage("qh.tarawih.listenBeta")` switch.
- «Слушать имама» shows directly, with a «Бета» label and its honest note: «Распознаёт слова, а не таджвид. Лучше в тихом месте, рядом с имамом». It is still Hifz+.
- The lead line: «Отмечайте каждую ночь, что прочитал имам, — приложение ведёт хатм за Рамадан».
- Convert the screen to `Form` / `List` with native controls.
- `KhatmScreen.swift` has its own local tarawih cover with a custom close button (C's report). Switch it to `router.showTarawih`, or to a system close button.

### 3. Findability and off-season states (both platforms)

- **Off-season states.** The Ramadan hub, Хатм по намазам and Итоги Рамадана open with a clear state when they are out of season:
  - «Рамадан начнётся через N дней», and what can be prepared now (a khatm plan, reminders);
  - after the season, the summary of the last Ramadan, or «Итоги появятся после Рамадана».
- **Entries.** D's season card and H's Progress row are the in-place entries; the catalog is the fallback. Check that each of your screens opens correctly from each of those entries and from its deep link.
- **The Eid card** gets an action «Итоги Рамадана».
- **Dead code.** Remove the dead `RamadanCard` in the khatm home cards on both platforms.
- **The khatm screen's Tarawih row** shows only during Shaaban, Ramadan, and the 3 days after Eid.
- **No timers in «Тест»** by default. If one exists, make it an option that is off. Report what you found.

### 4. Names

Apply the table in `UX26_DESIGN_RULES.md` §4, `docs/redesign/GLOSSARY.md` and §7 of the plan to your Copy files, in 5 languages:

- **Хатм** everywhere, not «План чтения» or «план хатма». The first mention on the Хатм screen is «Хатм — прочитать Коран целиком».
- **«Трудные места»**, with the action «Тренировать».
- **«Последние десять ночей»**, in the screen title too.
- **«Похожие аяты»**, with the action «Сравнить».
- **«Тест»**.
- **Turkish:** «tekrar» stays the hifz review word; audio looping uses another word.

Keep the meaning, and keep the tg/uz/tr review notes.

### 5. The first run (both platforms)

Make it one setup step, then the plan, then straight into the first lesson. No tour, and no feature slides.

1. **«Язык и текст».** One screen with:
   - the app language;
   - a live ayah, 1:2 in Arabic, with its translation in that language;
   - the three `TextPresets` as big buttons: «Обычный», «Крупный», «Очень крупный».

   Tapping a preset changes the live ayah at once. The translation edition follows the language as it does now.
2. **The plan:** the existing preset and known-surahs steps.
3. **Ready:** one primary button, «Начать первый урок». It opens the lesson (`router.openLesson()` on iOS; the existing finish path on Android).

Also:

- **Android.** Remove the separate «как читать» (`ReadingModeStep`) step. The reader's on-screen «Страницы / Текст» switch replaces it (design rules §3). Keep the stored default: list.
- **No feature tour.** Remove any feature slides or tour pages, e.g. «Короткий гид по функциям» (`AppStrings.onboardingFeaturesTitle`), if they are still shown anywhere. Report each one.
- **No permission requests in onboarding.** Notifications are asked when the person sets a reminder (the lesson summary already asks). Move any request you find.
- **No paywall after onboarding** (decision 6).
- **Tests.** Update the `OnboardingFlow` tests for the new steps.

### 6. What's New

What's New gets a final link, «Все возможности», to the catalog (`DeepLinkKind.FEATURES`).

### 7. Native controls

- Convert the custom headers in `QuizScreen.swift` and `DrillScreen.swift` to the system bar.
- In `PlanScreen`, replace the custom back chevron with the system back button.
- The quiz and the drill are full screen. Closing one with unsaved progress asks for confirmation.

## Done when

- The common build/test command passes.
- The iOS build passes.
- The report includes:
  - the lead lines and empty states per screen;
  - the two automatic intro ids;
  - the renamed strings (old → new);
  - the off-season states;
  - the tarawih changes;
  - the onboarding steps before → after;
  - the four questions for every feature in task 1.
