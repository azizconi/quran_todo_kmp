# UX26-K: the Android lesson and Lesson tab, mirroring package D (wave 1, last batch, Android)

Read first:
- `docs/redesign/tasks/UX26-RULES.md`;
- `docs/redesign/UX26_DESIGN_RULES.md`, especially §2 and §5;
- `docs/redesign/tasks/UX26-D-lesson.md`, the iOS brief you mirror;
- the UX26-D merge commit and D's iOS code in `iosApp/iosApp/Features/Lesson/`, `Home/LessonTab.swift`, `Home/LessonCardView.swift` and `Common/RecallBottomBar.swift`.

D's shared Kotlin is merged:
- «Короткий урок»;
- the day counted for the smallest step;
- review-first after a break, and the daily cap;
- the linking ayahs, if D built them;
- the new Copy keys, «Помню» / «Ошибся» and «дней подряд».

Use them as they are. If you need a shared change, keep it to the smallest one, add a test, and report it.

Android has no voice features until the iOS 2.1 results (decision §15.11a). On Android, «Прочитать вслух» stays as it is today, whatever that is; do not add the daily allowance.

## You own

- Android: `ui/lesson/**`, `ui/hifz/**`, `ui/listen/**` (only the lesson parts, if package J also touches `ui/listen/` for the player: check `git log` and keep to the lesson files), `ui/plan/**` (entries only).
- `ui/home/LessonTab.kt` and the components only it uses: `home/components/LessonCard.kt`, `PlanRow.kt`, `QuizRow.kt`, `LessonStripCard.kt` if the Quran tab no longer uses it after package H.

## Tasks

Mirror D, in Compose with Material 3.

1. **The Lesson tab.**
   - A large top app bar with no gear.
   - The lesson card shows the three blocks with ranges and minutes, «3 шага · ≈15 мин», and one primary button, «Начать урок» or «Продолжить: Недавнее».
   - When the day is done: «На сегодня всё» and the tomorrow line.
   - «Мало времени? Короткий урок» as a text button.
   - «Мой план» is always visible; then «Тест», the Хатм card, the season card (three windows) and «Как устроен урок».
   - No long-press.
2. **The session top bar.**
   - A `TopAppBar` with the block as the title and «Шаг 1 из 3 · ≈6 мин» as the subtitle.
   - The title opens a dropdown of blocks and steps, with a visible ▾.
   - Leading: close, with a confirmation mid-block. Trailing: «⋯» with «Перевод», «Настройки прослушивания» and «Как устроен урок».
3. **The scroll content.**
   - The step row «Слушать › Читать › Вспомнить» at the top of the scroll, tappable, current bold, done steps checked, wrapping at large scales.
   - Then the passage header, the one-line plain hint, the ayahs, and the linking ayahs, dimmed, «Связка с прошлым уроком».
   - The ayah area takes at least 60% of the height on a 6.1″ phone at the default font scale.
4. **One bottom control row.**
   - **Слушать:** replay, play with the echo ring, «Дальше», and «Аят 2 из 6 · повтор 1 из 3» always visible.
   - **Вспомнить:** «Подсказка», «Послушать», «Показать», then «Помню» / «Ошибся».
   - Main buttons are 56–64 dp high. The row wraps to two rows at large font scales; never truncate.
5. **After a break:** the calm welcome-back line, review first, «Новое» not locked, no red, and «Лучший результат: N дней подряд».
6. **The summary:** «На сегодня всё», the tomorrow line and «Готово».
7. **No automatic intro sheet.** «Как устроен урок» opens the LESSON texts from `FeaturesCopy` in a bottom sheet.
8. **Text sizes.** The translation in the lesson uses the translation size from `UiPrefs`, in sp. Arabic uses the reading size.

## Done when

- The common build/test command passes, with the lesson tests updated.
- `./gradlew :composeApp:assembleDebug` passes.
- The report includes:
  - the estimated scroll-area height before and after;
  - anything that differs from iOS, and why;
  - the four questions for the Lesson tab and the session.
