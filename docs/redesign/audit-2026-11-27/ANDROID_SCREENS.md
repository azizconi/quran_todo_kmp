# Android screen audit (2026-11-27)

The build was `redesign/android` at `d777ae9`, debug 2.0.1 (9), the first emulator run of the UX26 packages. The device was the
`DoruIman_API_35` emulator: Android 15, 1080×2400, 420 dpi, so 48 dp = 126 px. The device locale was English and the app language
Russian. The run started from clean data and covered light, dark (`uimode night yes`) and 200% system font (`font_scale 2.0`). The owner's points
are numbered as in `OWNER_FEEDBACK_2026-11-27.md` (#1–#17). Severity: **P0** crash, broken or ugly. **P1** confusing or
non-native. **P2** polish.

The screenshots are in the session scratchpad, which is temporary. Copy them out if they are needed later:
`/private/tmp/claude-501/-Users-azizjon-projects-quran-todo-kmp/21ea7fab-2f64-400c-b960-f2b97662f449/scratchpad/audit/android/`
(139 files, `NN-screen-variant.png`).

**Stability.** There was no crash in about 2 hours of use: the crash buffer is empty and there are no ANRs. The new UX26 screens all open. These are
the calm-page reader, lesson, Aa sheet, mushaf zoom, deep links, Features and Text and font. The problems are layout, text rendering,
wrong places and controls that are hard to see.

---

## 0. The owner's points on Android

| # | Holds on Android? | What the emulator shows |
|---|---|---|
| 1 | **Yes** | «Текст и шрифт» keeps a sticky preview card that takes about a quarter of the screen. There is a blank band above it, and the sliders scroll *under* it, half hidden. The three «Быстрый выбор» buttons are cut at 100%: «Обы…», «Кру…», «Оче…» (26-text-and-font*.png). |
| 2 | **Yes** | The Settings tab is about 7 screen heights long: 9 groups and about 40 rows (54-tab-settings-1…7). It repeats the Aa sheet (show translation, keep the screen on, theme, highlight). |
| 3 | No | The tab root has no back button. A decorative gear tile at the top right looks like a button. Tapping it hits the row scrolled underneath (see P0-5). |
| 4 | **Yes** | «Фильтр: Все ▾» opens a menu with Все / Учу / Выучено (17, 18). |
| 5 | **Yes** | The same full-screen vertical pager, one ayah per page. The tiny up and down chevrons sit at the right edge. There is no scrubber (37, 40). |
| 6 | **Yes** | To read only the translation: Quran tab → «Смыслы» card «Начать» → ⋮ → untick «Арабский текст». That is 3 steps, and the option is hidden in a menu. |
| 7 | Partly | The feed has «Арабский текст» in the ⋮ menu (38-feed-menu, 38-feed-no-arabic). The text reader has no way to hide the Arabic. |
| 8 | **Yes** | The feed's bottom bar has 4 labelled buttons: Слушать, Перевод вслух, Поделиться, В тексте. «Перевод вслух» wraps to two lines at 100%. Android has «Поделиться» where iOS has «Обои». |
| 9 | **Yes** | No position scrubber anywhere. The reader has only the header «257 / 286». The feed has only the up and down chevrons. The mushaf has only swipes and a page number. |
| 10 | n/a and Yes | Android has no wallpaper screen: `quranhifz://wallpaper` lands on the Quran tab. Colours are a problem elsewhere. An off switch is 1.3:1 against its card, an unselected radio 1.35:1, and the selected segment in dark mode 1.09:1 against the track. |
| 11 | **Yes** | The surah header has the chips «Слушать», «Проверьте себя» and «Страницы». The third is cut at the screen edge and scrolls sideways (20). There is no «Следить за чтением» on Android. |
| 12 | **Yes, worse** | «Слушать» appears in the chip row, again in the «Ещё» sheet, and as the docked player at the bottom. The ayah sheet adds «Слушать отсюда». «Проверьте себя» and «Страницы» also appear twice (20, 27). |
| 13 | **Yes** | See the lesson rows in §2. The «Читать» step looks the same as «Слушать», «Подсказка» opens a settings sheet, and the passage grade is a 4-step scale. |
| 14 | **Yes** | The Progress tab is a long read-only page: ring, plan, week chart, hard places, Quran map, 30-juz grid, report. The only action in it is «Отчёт для устаза» (51, 52). |

---

## 1. Screen inventory

Starting point: onboarding is done and the app is on the Quran tab. "Taps" are counted from there. Verdicts: **keep**, **simplify**,
**merge**, **remove**.

| # | Screen | How to reach | Purpose | Screenshots | Verdict |
|---|---|---|---|---|---|
| 1 | Onboarding 1: language | first launch | app language | 01-onboarding-welcome*, 96 | **keep**. Add the translation and a text size on a live ayah here (UX26 §5). |
| 2 | Onboarding 2: what to learn | 1 → Далее | choose the memorizing plan | 02 | **simplify**. Ask first what the person wants (read, understand, memorize; owner #18). «Пока только читать и слушать» is a small text link. |
| 3 | Onboarding 3: what you know | 2 → Далее | mark known surahs | 03* | **keep** (memorizing path only) |
| 4 | Onboarding 4: plan ready | 3 → Далее | summary, ayahs per day, analytics opt-in | 04 | **keep** |
| 5 | Quran tab | tab 1 | lesson banner, continue card, «Смыслы» card, surah/juz list | 16, 17, 45, 80, 99-fresh-quran-tab | **simplify**. Three starting points on first run, and the list starts below the fold. |
| 6 | Filter menu | Quran tab → «Фильтр: Все» | Все / Учу / Выучено | 18 | **simplify** into two FilterChips «Учу», «Выучено» |
| 7 | Surah actions sheet | list row → ⋯ | status, pin, listen | 19 | **keep** |
| 8 | Lesson tab | tab 2 | today's lesson, plan, test, khatm, Friday | 44*, 85, 99-fresh-lesson-tab | **simplify**. Two or three filled buttons, and «Хатм» looks like a label. |
| 9 | Progress tab | tab 3 | stats | 51*, 52*, 86 | **merge** into a row elsewhere (owner #14). Remove the 30-juz grid, which repeats the Quran tab's «Джузы». |
| 10 | Settings tab | tab 4 | everything | 54-tab-settings-1…7, 84, 94 | **simplify** into about 8 rows that open screens (owner #2) |
| 11 | Reader, text ("calm page") | Quran tab → surah row | Arabic + translation + audio | 20, 21, 29, 30, 81, 83, 91 | **keep** the page. **Remove** the chip row. |
| 12 | Ayah sheet | reader → ayah number medallion | ayah actions, status, note, copy/share | 22* | **simplify**. Copy and Share appear only after scrolling, and «Знаю этот аят» is the loudest button. |
| 13 | Aa sheet «Вид текста» (Текст / Дополнительно) | reader → «Tт Вид» | sizes, font, translation; toggles and theme | 24, 25, 82*, 92 | **keep** «Текст». **Merge** «Дополнительно» into Settings. |
| 14 | «Ещё» sheet | reader → «⋮ Ещё» | Слушать, Проверьте себя, Страницы, Смыслы, status, go to ayah | 27 | **simplify** into an M3 dropdown menu of what is not on screen |
| 15 | «Перейти» sheet + surah list | reader title ▾, «Ещё» → «Перейти к аяту…», feed title | jump to a surah or ayah | 28*, 32, 39* | **keep**. Fix the wrong ayah after the jump (P1). |
| 16 | Player, docked and expanded | reader bottom bar, tap | transport, reciter, repeat, pause, auto-next, echo, speed, sleep | 30, 31* | **simplify**. Transport goes at the top, and the settings move behind one row. |
| 17 | Similar ayahs sheet | reader → two-rings icon | mutashabihat | 101 | **keep** (label the icon) |
| 18 | Tafsir | ayah sheet → «Тафсир» | 3 tafsirs | 23* | **keep** |
| 19 | Mushaf | «Ещё» → «Страницы», chip «Страницы» | 15-line pages, zoom | 33, 34, 35, 87 | **keep**. Fix the zoom chrome (P0). |
| 20 | Mushaf check «Наизусть» | mushaf toolbar → «Наизусть» | hide the page and recall | 36 | **keep** (rename to the word the reader uses) |
| 21 | Feed «Смыслы: аят за аятом» | Quran tab → «Смыслы» card | one ayah per screen | 37*, 38*, 40, 41, 88 | **simplify** (owner #5–#9). Make it the translation-reading mode of the reader. |
| 22 | Lesson, «Новое» step (Слушать / Читать / Вспомнить) | Lesson tab → «Начать урок» | new passage | 05–11, 97 | **simplify** (owner #13) |
| 23 | Lesson settings sheet | lesson ⋮ → «Настройки прослушивания» | repeats, «Повторяю за чтецом» | 07 | **merge** with the player's echo/pause |
| 24 | Hint mode sheet | recall → «Подсказка» | hint mode | 09-lesson-recall-hint | **simplify**. The button should give a hint, not open settings. |
| 25 | Passage grade sheet | after recall → «Изменить» | 4-step grade + hard ayahs | 12 | **remove** the 4-step scale (UX26 §2/§4) |
| 26 | Lesson «Старое» step | lesson step 2 | review | 13, 14 | **simplify** (empty card screen) |
| 27 | Lesson summary | end of lesson | done, tomorrow, reminder ask | 15, 95 | **keep** |
| 28 | Test | Lesson tab → «Тест» | 5 questions | 49*, 50 | **keep**. Show the surah, and use the same grade words. |
| 29 | My plan | Lesson tab → «Мой план» | what, order, pace, review circle, forecast, pause, delete | 48* | **simplify**. Use one stepper instead of the wheel, and make delete a text button. |
| 30 | Khatm picker / Khatm | Lesson tab → «Хатм» | read the whole Quran by a date | 46, 47 | **keep** |
| 31 | Hard places (drill) | Features → «Трудные места», `quranhifz://drill` | train hard ayahs | 60 | **keep** (reach it from the lesson) |
| 32 | Details «Подробно» | `quranhifz://analytics` | recall rate, year heatmap, forecast per surah | 65 | **remove** or fold into Progress. The heatmap is too small to read. |
| 33 | Report sheet | Progress → «Отчёт для устаза» | share a report | 53 | **keep** |
| 34 | Ramadan hub | Features → «Рамадан», `quranhifz://ramadan` | season hub | 61 | **merge** into a seasonal card on the Lesson tab |
| 35 | Last ten nights | Ramadan → card | nightly readings | 62 | **merge** (dead end off-season) |
| 36 | Khatm by prayers | Ramadan → card | pages per prayer | 63* | **merge** |
| 37 | Ramadan summary | `quranhifz://ramadan/summary` | month results | 64 | **merge** (one line off-season) |
| 38 | Features catalog | Settings → «Возможности» | 31 features in 6 groups | 59* | **keep** as a fallback. It shows how much there is (#15). |
| 39 | Text and font | Settings → «Текст и шрифт», Aa → «Текст и шрифт…» | sizes, fonts | 26*, 93 | **merge** into the Aa sheet (owner #1) |
| 40 | Language sheet | Settings → «Язык» | app language | 66 | **keep** |
| 41 | Translation sheet | Settings → «Перевод смыслов» | choose a translation | 67 | **keep** (fix the radio contrast) |
| 42 | Reciter sheet | Settings → «Чтец» | choose a reciter with samples | 68 | **keep** |
| 43 | Background sound | Settings → «Звук при выключенном экране» | battery exemption | 69 (system screen) | **simplify**. Open the app's own battery page, not the list of all apps. |
| 44 | Reminder time | Settings → «Время» | M3 time picker | 70 | **keep**. Add the keyboard input mode. |
| 45 | Downloads and storage | Settings → «Загрузки и хранилище» | audio by plan or juz, cache, translations | 56* | **keep** |
| 46 | My notes | Settings → «Мои заметки» | notes list | 57 | **keep** (move next to the reader) |
| 47 | Backup sheet | Settings → «Резервная копия» | save, send, restore | 58 | **keep** |
| 48 | Privacy | Settings → «Политика конфиденциальности» | summary | 71 | **keep** |
| 49 | Sources | Settings → «Источники» | licences | 72 | **keep** (fix the English and the developer path) |
| 50 | Feature intro sheet | first open of a feature (e.g. «Как устроен урок») | explains a feature | 55, 63-khatm-by-prayers | **simplify**. The khatm-by-prayers sheet tells you to open the screen you are already on. |

Not reached: the word-meaning popup, tajweed legend, What's new sheet, home-screen widget, plan pause, plan reorder, notes with
content. The season, Taraweeh and wallpaper links have no Android screen.

---

## 2. Issues per screen

### P0: broken, ugly or wrong

| ID | Where | Problem | Fix |
|---|---|---|---|
| P0-1 | Reader list, feed, Aa preview. Probably also lesson, test, tafsir, similar, ayah sheet. | **Dotted circles inside Quran words.** With the default Madinah face, every U+06DF (small high rounded zero, e.g. ءَامَنُوا۟, كَفَرُوٓا۟, أُو۟لَٰٓئِكَ) draws as a dotted circle with a black dot (29, 30, 40, 81, 82). iOS replaces it with the sukun for that face in the reader and everywhere through `QuranGlyphs.swift` / `ReaderModel.swift:100`. Android does it only in `MushafScreen.kt:659-679`. | Move the replacement into one commonMain helper, e.g. `displayText(face)`. Use it in every Android composable that draws ayah text. Add a test with 2:254 and 2:257. |
| P0-2 | Settings tab (all value rows); 100% and 200% | Labels break letter by letter. At 100%: «Звук при выключен/ном экране». At 200%: «Пе/ре/во/д см/ыс/ло/в», «З/в/у/к п/р/и» (54-tab-settings-1, 94*). The value column keeps its width and squeezes the label. | In `QhValueRow`, give the label the weight. When the value does not fit next to the label, or `fontScale ≥ 1.5`, put the value on its own line under the label (UX26 §6 "rows stack"). |
| P0-3 | Text and font, passage grade sheet, khatm picker, khatm by prayers; **at 100%** | Button and chip labels are cut: «Обы…», «Кру…», «Оче…» (26). «Хоро…» (12). «С текущей страницы …» (46). «Маг…», with «Иша» off-screen (63-khatm-by-prayers-body). | Never ellipsize a button label. Use `FlowRow` for chips, and stack the quick-choice buttons vertically when they do not fit (they already stack at 200%). |
| P0-4 | Tab bar at 200% | «Прог…», «Наст…» (90, 94). UX26 §1 says the labels are always visible. | Cap the label's font scale (e.g. 1.3×) or allow two lines. Do not shrink the reading text. |
| P0-5 | Every screen with `QhLargeTopBar` after it collapses (Settings, Progress, Plan, Khatm, Downloads, Features) | **Taps go through the title bar.** Tapping the gear area on the scrolled Settings tab opened «Как устроен урок», the row underneath (55-lesson-intro-sheet-tapthrough). On Plan, «Удалить план» can scroll under the bar. | Make the bar consume pointer input. Better: use M3 `LargeTopAppBar` + `exitUntilCollapsedScrollBehavior` in a `Scaffold`, so the list sits below the bar. |
| P0-6 | Mushaf zoom (new in UX26) | At 2×, the «− 2× +» pill, the page number and «Больше места» float over the Quran text with almost no background. The mini player covers the bottom lines (34 + crop). The zoom buttons are 105 px (40 dp) tall. | Make it a solid bottom bar of 56–64 dp. The page area ends above it and above the player. Zoom stays on the current line. |

### P1: confusing or non-native

**Shared components**

- **Off switches are 1.3:1.** `QhSwitchRow` recolours the M3 Switch. The unchecked thumb is `surface` (white) and the border has
  the track colour, which removes the outline that makes an M3 switch visible (`Toggles.kt:111-117`). In dark mode it is dark grey
  on dark grey. Fix: keep the M3 defaults for the unchecked state (outline border and thumb), at least 3:1.
- **Radio buttons are 1.35:1** in the translation sheet (67). Use the `outline` role colour.
- **The custom segmented control** (`QhSegmentedControl`) copies iOS: a white pill on a grey track. In dark mode the selected
  segment is 1.09:1 against the track, so the choice is invisible (80). It is used for Суры/Джузы, Текст/Дополнительно, theme,
  repeat, lesson repeats and the plan pace. Fix: M3 `SingleChoiceSegmentedButtonRow`, which has a check mark and the
  `secondaryContainer` colour.
- **Translucent collapsed bar.** Text shows through under the status bar and the title, e.g. «НЕДЕЛЯ ЗАНЯТИЙ» behind «Прогресс»
  (51-tab-progress-3, 48-plan-2, 54-*). The bar paints `bg` at `0.96 × collapsedFraction` (`TopBars.kt:104`). Fix: an opaque
  `scrolledContainerColor`.
- **Things that look like iOS:**
  - surah rows use a horizontal «⋯»; Android uses ⋮;
  - Plan has a wheel picker for «аятов в день», while onboarding sets the same value with −/+;
  - toolbar buttons are icons with small captions («Вид», «Ещё», «Слушать / Наизусть / Текстом»);
  - «Ещё» opens a bottom sheet, not a menu;
  - the reciter and Aa sheets open to full height under the status bar, with the drag handle over the clock (68, 82).
- **Three sets of grade words.**
  - Lesson: «Помню / Ошибся».
  - Passage sheet: «Забыл / Трудно / Хорошо / Легко», in red and amber (12). UX26 §2/§4 forbids a scale and «Трудно».
  - Summary line: «Отрывок: Хорошо».
  - Test: «Знал / Не знал».

  Fix: one pair everywhere. Drop the 4-step sheet and keep only the «Трудные аяты» chips.
- **Three names for the silence to repeat.** The lesson sheet says «Повторяю за чтецом», the player has «Пауза между аятами»
  and «Эхо» (07, 31). Fix: one setting, explained in one line.
- **Deep links sent to the running app are dropped silently after some use.** 6 of 17 warm links did nothing:
  - from the Features screen (twice), the Settings tab, the Lesson tab (twice) and the Quran tab;
  - they work on a cold start and right after a restart;
  - `QuranHifzApp.kt:465-473` waits at most 3 s for `navController.isIdle()` and then drops the link.

  Also, `quranhifz://feed/67/1` opened the feed at the saved 2:282 (88). Fix: keep the link queued until navigation is idle, with no timeout,
  and make the feed obey the place in the route. This matters for reminder and widget taps while the app is open.
- **The top toast covers the back arrow** («Хатм начат», 47). Use an M3 Snackbar at the bottom.
- **«Изменить» buttons** («Изменить» in the lesson, «Изменить порядок», «Изменить срок») go against UX26 §4. Name the action instead.

**Reader**

- **«Перейти к аяту 255» lands on 254.** The header and the player say 254 / 286, and Play plays 2:254 (29, 30). Fix: after a
  jump, the current ayah is the target. Scroll it to the top under the bar.
- **The feed's «В тексте» at 2:282 opened the mushaf at page 43**, the player's 2:257, in pages layout (42). Fix: pass the feed's
  ayah, and open the text reader as the label says.
- Chip row: see owner #11/#12. Fix: remove it. Put «Страницы/Текст» in the toolbar as a labelled switch (UX26 §3). Move «Проверьте себя» into
  ⋮. Listening is the player only.
- **Expanded player.** First comes a tip card, then the whole ayah text again, and only then the transport buttons. The person
  has to scroll inside the sheet to find Pause (31-player-expanded*). Six settings groups follow. The progress line has no thumb.
  Fix: transport and a draggable position at the top, with the settings behind one «Настройки звука» row.
- The docked player has a second sheet peeking out under it, the expanded sheet's text at the bottom edge (20 crop, dump of 30).
- The similar-ayahs icon (two rings) and the inline «Показать перевод под аятами? Да / Нет» banner are unexplained. The banner
  belongs in the Aa sheet only.
- The title ▾ opens «Перейти» with Аят = 1, not the current ayah (32).

**Mushaf**

- The toolbar says «Наизусть» and reads aloud as «Проверьте себя», while the reader chip says «Проверьте себя». Use one word on
  every screen (UX26 §4).
- Back from a mushaf opened with «Страницы» skips the reader, and the layout stays «Страницы» for the next surah. Check that this
  is intended.

**Feed**

- The Arabic is drawn smaller than the translation. Long ayahs are centred and scroll inside the card. The «1:1» label is
  2.84:1. The up and down chevrons are faint and overlap the text column. «0 %» in the subtitle means nothing to a newcomer
  (37, 40).
- «Перевод вслух» gives no feedback while the system voice loads. With no Russian voice installed (emulator, Google TTS error
  −4), the button turned into «Остановить» about 30 s later and stayed silent. Fix: say «Голос для чтения не установлен» and
  link to the system TTS settings.

**Lesson**

- The «Читать» step is the same screen as «Слушать» except for one hint line. There is no goal, counter or reason to move on (08).
- «Подсказка» opens a sheet that chooses the hint mode (Нет / Первое слово / Первые буквы) instead of giving a hint (09).
- «Ошибся» and «Забыл» are coral or red.
- The menu repeats the visible «Перевод» chip. The menu item «Настройки прослушивания» opens a sheet called «Настройки урока» (06, 07).
- The «Старое» step is a single card with 60% of the screen empty (13).
- At 200%, the bottom bar reorders: «Дальше» goes on top, the play button moves to a corner, and «Сначала» becomes the big
  button (97).
- Done correctly: the step row is visible, «Аят 1 из 6 · повтор 1 из 3» is visible, there are no timers, recall hides the text,
  and the reminder is asked at the end of the lesson.

**Quran tab**

- On first run there are three starting points: «Урок дня» (Ан-Нас), «Начните с Аль-Фатихи · Слушать» and «Смыслы · Начать ·
  Аль-Фатиха». The surah list starts at about 80% of the screen height (99-fresh-quran-tab).
- «Семейство Имрана · 200 аят…» is cut at 100%. Hyphenation is inconsistent: «Аль Имран» next to «Аль-Бакара».
- At 200%: «ПРОДОЛЖИТ/Ь» breaks mid-word next to the calligraphy, and «Продолжить · Аль-Ба…» is cut (90).

**Lesson tab**

- There are two filled primary buttons: «Начать урок» and the Friday «Читать». With a khatm there is a third. UX26 §1 allows one.
- «Хатм» is drawn as a grey label with an icon, with no card or chevron, but it is a button (44).

**Settings tab**

- The gear tile in the top bar is decoration that looks like a button.
- Rows repeated from the Aa sheet: «Показывать перевод», «Не гасить экран», theme. There are two highlight settings,
  «Подсвечивать играющий аят» and «Подсветка слов при слушании».
- The Ramadan seasonal reminder is on by default, but the lesson reminder is off.
- «Звук при выключенном экране» opens the system «App battery usage» list of all apps (69), not the app's page (UX26 §3: "one clear
  step with a direct link").

**Text and font** (owner #1)

- The preview is in the Latin form «Al-Fātiḥah · 1:2» on a Russian screen.
- The screen repeats the Aa sheet completely: Arabic size, font, translation size.

**Aa sheet**

- «Дополнительно» is a second settings screen (toggles, theme, icon legend).
- At 200% the tab reads «Дополните…» (92).
- Done correctly: separate Arabic and translation sliders with − / +, and a preview that fades after about two lines.

**Plan**

- The wheel picker.
- «Удалить план» is a large filled red button. Make it a text button in the error colour, with a confirmation.
- The ghosting top bar (48-plan-2).

**Khatm**

- The «Пропущено» legend is pink, which goes against the no-red rule.
- The explanation is repeated in the subtitle and again in the card (46).

**Test**

- The surah is not named until the answer is shown, so a Basmala question is ambiguous (49).
- TalkBack reads the cards as «Аят 5», «Аят 4», «Аят 6», which gives away the order.
- After «Верно» the cards keep the person's order instead of the right one.

**Ramadan**

- «До Рамадана далеко» instead of «Рамадан начнётся через N дней» (UX26 §5).
- The two cards are only as wide as their text and have no chevron (61).
- «Последние десять ночей» is a dead end off-season (62).
- The khatm-by-prayers intro sheet says «Откройте раздел «Рамадан»… Нажмите «Хатм по намазам»» while you are on that screen.
- The summary is one line of text (64).

**Sources**

- English strings and a developer file path are shown to users: «Similar verses: computed by the app from the Tanzil text»,
  «scripts/build_mutashabihat.py» (72).

**Downloads**

- «Чтец — Меняется в настройках звука» is plain text. Make it a link to the reciter row (UX26 §1).

**Onboarding**

- The memorizing question comes first (owner #18).
- There is no translation step and no text size step (UX26 §5).
- «Джуз Амма (с конца)», but «Джуз Таборак» starts from Аль-Мурсалят without «(с конца)».
- The surah number badges are about 9 sp.

### P2: polish

- Touch targets under 48 dp:
  - the Quran map cells are 34 dp;
  - the khatm day cells are 36 dp tall;
  - the Friday card's close button is half hidden behind the mini player (44);
  - the inline Да/Нет buttons are 47 dp.
- The «Как это работает» text buttons are indented about 20 dp away from the content edge (Khatm, Test, Notes, Ramadan).
- The small gold overline «СТАРОЕ · 1 ИЗ 1» is 3.0:1. The translation text is 5.5:1 in light mode, which passes AA; for this
  audience consider more.
- Footnotes show as a raw «[2]» in the tafsir header card.
- The sheet's back arrow in the surah list has the accessible name «Перейти».
- The time picker has only the dial, with no keyboard mode. The inner 24-hour ring is small.
- The fullscreen hint «Коснитесь страницы, чтобы вернуть панель» covers the first mushaf line.
- «Подробно»: the year heatmap and the month labels are too small to read.
- The reciter sheet has ten filled play circles, so nothing stands out.
- The translation sheet is titled «Перевод», but the row is «Перевод смыслов» (UX26 §4 wants «Перевод смыслов» in the title of the choice).
- «naskh» is left in Latin letters inside Russian descriptions.
- The similar sheet highlights almost the whole other ayah. The shared phrase, the reason the ayahs are similar, stays plain.

---

## 3. Differences from iOS that matter to a user

| Area | Android | iOS | Matters because |
|---|---|---|---|
| U+06DF in Madinah text | dotted circles everywhere except the mushaf | replaced with the sukun everywhere | Android looks like a broken mushaf (P0-1) |
| «Следить за чтением», voice check | none (`ReaderActionStrip.kt:33`: "no voice features until iOS 2.1") | yes | the chip row and lesson differ between platforms |
| Wallpaper «Обои» | none, so the link lands on the Quran tab and the feed has «Поделиться» | yes | owner #10 applies to iOS only |
| Taraweeh, season screens | links fall back to a tab root | own screens | links from shared texts land on a different screen |
| Settings tab back button | no | yes (#3) | iOS-only bug |
| Subscription, iCloud | none (Android is free); Google auto-backup + file backup | Hifz+, iCloud in Hifz+ | expected |
| Background sound row | yes (Android only), opens the wrong system screen | n/a | needs a proper link |
| Feed hide-Arabic | ⋮ menu | ⋮ menu | same on both; both hide it |
| Component language | iOS look-alikes on Android: segmented pill, wheel, «⋯», caption toolbar buttons, translucent bars | native | Android looks like a port, not a Material app |
| Deep links | warm links get dropped (P1) | `Router.open(url:)` | widgets and reminders can fail on Android only |

---

## 4. Top 10 problems for a real older user

1. **Strange circles inside Quran words** (P0-1). They hurt trust in the text, and they show on the default font.
2. **Text cut or broken into single letters at the large sizes this audience uses.** Settings rows, tab labels, «Быстрый выбор»
   and the grade chips are affected (P0-2, P0-3, P0-4).
3. **Can't tell whether a switch is on or off.** An off switch is 1.3:1 and a radio 1.35:1. In dark mode the selected segment is
   invisible.
4. **Lands in the wrong place.** «Перейти к аяту 255» plays 254. «В тексте» from the feed opens another page in another layout. A
   link from a reminder or widget sometimes does nothing.
5. **Too many ways to do the same thing.** «Слушать» appears 3–4 times on the reader. The Quran tab has three starting points.
   Settings repeat the Aa sheet. Text and font repeats the Aa sheet.
6. **Mushaf zoom buttons lie on top of the Quran text** and are small (P0-6).
7. **The lesson does not say what to do.** «Читать» looks like «Слушать». «Подсказка» opens settings. The grade words change
   from screen to screen («Помню», «Забыл / Трудно / Хорошо / Легко», «Знал»).
8. **The Pause button is hidden** under the ayah text in the expanded player. There are three overlapping "pause, echo, repeat
   after the reciter" settings.
9. **Settings are about 7 screens long.** The sound-in-background row opens a list of every app on the phone.
10. **Accidental actions.** A tap on the title bar opens the row underneath (P0-5). The «Хатм начат» toast covers the back
    arrow. «Удалить план» is the biggest, reddest button on the plan.

Test conditions were restored at the end: night mode is off, font_scale is 1.0, the emulator was killed and the Gradle daemon
stopped. No source file was changed.
