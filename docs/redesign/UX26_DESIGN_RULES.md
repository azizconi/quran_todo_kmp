# UX26 design rules (from the research, binding for every package)

Source: `docs/redesign/research/UX26_RESEARCH.md`, in Russian with 122 links. The notes are in `docs/redesign/research/notes/UX26/`. This file is the short, checkable version. If your brief and this file disagree, this file wins; say so in your report.

The owner's goal: the app is so clear that nobody needs an explanation of what the app or any feature is. Our audience reads Russian, Tajik, Uzbek and Turkish; many of them are older or have poor eyesight.

## 0. The four questions for every screen and feature you touch

Answer them in your report, one line each per feature:

1. **Visible where needed.** Is the entry visible on the screen where the need arises? The «Возможности» catalog and the Settings tab are second paths, never the only one.
2. **User's word.** Is it named in the user's word, from `docs/redesign/GLOSSARY.md` and §4 below?
3. **No hidden gestures.** Does every gesture (swipe, long press, pinch, tap on a title) have a visible button or menu item doing the same thing?
4. **Works without explanation.** Could a 65-year-old in reading glasses use it at accessibility text sizes without the intro sheet? If the intro sheet is the only way to understand the screen, the screen is not done.

## 1. Navigation and chrome

- Three tabs: «Сегодня», «Коран», «Настройки» (the lesson and progress live on «Сегодня» as cards; changed from four tabs in the 2026-11-29 release review). The labels are always visible, on Android too.
- Never minimize the tab bar. Do not use `tabBarMinimizeBehavior` anywhere.
- The reader, mushaf, lesson, test, drill and tafsir hide the tab bar completely.
- `tabViewBottomAccessory` holds only the mini player. Never put lesson buttons there.
- Glass is only for the navigation layer: bars, sheets, menus, the bottom action bar. The mushaf, cards and lists sit on solid backgrounds. Never put glass on glass. One tinted (prominent) action per screen.
- Toolbar icons without text are allowed only for universal actions:
  - close (`xmark`), share, search, play/pause, «⋯»;
  - the system back chevron.

  Every app-specific action is icon + text: «Страницы», «Проверьте себя», «Следить за чтением», «Смыслы». Where a toolbar has no room, put it in a labelled action strip in the content, or in the «⋯» menu with a label. At most three toolbar groups.
- Short tasks (choose reciter, translation, goal) go in a medium sheet with «Отменить» / «Готово». The lesson and the test are full screen; closing with unsaved progress asks for confirmation.
- Any feature that depends on a setting links straight to that setting's row, rather than explaining where to find it.
- Empty states teach and offer a button: «Закладок пока нет. Нажмите на номер аята, чтобы добавить.» Use `ContentUnavailableView` with an action.
- At most two levels of disclosure. A link to the second level says what is there.
- A reversible delete happens at once, with no confirmation dialog, and offers «Отменить» in a bar. The bar stays 10 s (the long snackbar time, [Material, Snackbar](https://m3.material.io/components/snackbar/guidelines)); on Android the accessibility manager stretches it for TalkBack. With VoiceOver it stays until the next action, and it is announced. A timed control has to be reachable for older readers ([WCAG 2.2.1 Timing Adjustable](https://www.w3.org/WAI/WCAG22/Understanding/timing-adjustable.html)). Added 2026-11-27 after the notes undo test.

## 2. The lesson

- **One primary button on the lesson card (the Today tab), named by the action:** «Начать урок», then «Продолжить: Недавнее» (blocks: Новое, Недавнее, Повторение). When the day is done: «На сегодня всё» with one line about tomorrow.
- **All three blocks are visible at once, with concrete ranges and minutes:**
  - «Новое · Аль-Мульк 1–5 · ≈6 мин»;
  - «Недавнее · Аль-Мульк 1–15 · ≈4 мин»;
  - «Повторение · Ан-Наба · ≈5 мин».

  Never abstract rules («последние 7 дней») and never scheduler counts («143 к повторению»). The total is «3 шага · ≈15 мин». Intervals and counts live in «Прогресс» for those who want them.
- **Inside «Новое»** the verbs are «Слушать → Читать → Вспомнить», shown as a visible step row. Never only a hidden title menu. The repeat counter is visible: «Повтор 3 из 10».
- **«Вспомнить»** hides the text by default. Peeking is allowed and counted. Self-grade is two buttons, «Помню» and «С ошибкой» (neutral gender), with no scale. A separate one-tap «Трудно» on the passage result puts it first next time (phase 6).
- **No timers** in «Вспомнить» and the test, by default. The listen echo pause «Ваша очередь · 3 с» is not a test timer; keep it.
- **After a break of 2 or more days, or when review is behind:**
  - the card puts review first and says so in one calm line;
  - «Новое» is not locked;
  - missed review is spread over several days with a daily cap;
  - no red colour, no «вы пропустили N дней», no paid repair.
- **The day counts for the smallest step done.** Write «дней подряд», never «серия» or «стрик».
- **The core is free on iOS:** listen, read, recall and repeat. A limit on the voice check is stated before the person starts reading, not after.
- **The voice check is honest:**
  - it compares words, not tajweed;
  - it needs a quiet room;
  - it does not replace a teacher;
  - a false mistake is dismissed with one tap.
- Main lesson and player buttons are 56–64 pt high. The floor everywhere is 44 pt on iOS and 48 dp on Android.

## 3. The reader

- **Open at the last place and name it:** «Продолжить · Аль-Бакара 2:255». The place is saved automatically and survives updates, rotation and stray taps.
- **The «Страницы / Текст» switch is on the reading screen**, not in Settings. «Страницы» is the fixed 15-line mushaf; it is never re-flowed at any size.
- **The mushaf zooms 1–4×** with visible «+» / «−» buttons and a double tap, not only a pinch. In «Текст» the mushaf page number is visible.
- **«Aa» on the reading screen** sets the Arabic and translation sizes separately, with a live preview. One slider for both is forbidden.
- **Audio:**
  - it keeps playing with the screen locked, with lock-screen and notification controls;
  - the «аят — перевод» sequence plays in the background too;
  - on Android, «Разрешить работу в фоне» is one clear step with a direct link to the system screen, shown when the sound first stopped and also as a row in Settings.
- **Repeat state is visible** («Повтор 3 из 10») and a stray tap does not reset it. The highlight follows the real audio.
- **Every ayah action** is reachable from a visible button or menu. A long press is only a shortcut.
- **A new font or page look is only an option;** the old one stays.

## 4. Words (one word, one concept, all screens and languages)

| Concept | Russian | Never |
|---|---|---|
| Surah, ayah | сура, аят | стих, айа |
| Translation | «Перевод смыслов» in the title of the choice, «Перевод» on buttons | |
| Tafsir | «Тафсир» («толкование» only as an explanation) | |
| Memorizing | «Заучивание», with «(хифз)» in brackets where it helps | |
| Reviewing what is learned | «Повторение» | |
| Reciter | «чтец» | «кари» except as an explanation |
| Reading the whole Quran | «Хатм» (first mention: «Хатм — прочитать Коран целиком») | «План чтения» |
| Days without a break | «дней подряд» | «серия», «стрик» |
| Self-grade | «Помню» / «С ошибкой»; passage mark «Трудно» | «Ошибся» (gendered), «Плохо», scales |
| Lesson blocks | «Новое», «Недавнее», «Повторение» (was «Старое») | сабак, сабки, манзиль in labels |

Rules for wording:

- Buttons are verbs: «Начать урок», «Слушать», «Вспомнить», «Сравнить», «Тренировать».
- A setting's label says what happens when it is on. No «Управлять», «Изменить», «Параметры».
- Section and screen names describe their content: «Смыслы: аят за аятом».
- Turkish: «tekrar» is the hifz review. Audio looping needs another word, e.g. «döngü». Mark tg/uz/tr strings for native review.

## 5. Explanations are a debt

- **No intro carousels and no chains of coach marks.**
- **First run is one setup step**, not a tour: language and translation, plus a comfortable size chosen on a live ayah. Then the plan choice, then straight into the first lesson, which is the tutorial.
- **Permissions are asked at the moment of need:** notifications when the person sets a reminder, the microphone at the first voice use.
- **A `FeatureIntroSheet` is allowed only the first time a person opens a feature themselves.** It is one sheet, skippable, and can be re-opened from «Как это работает» in the screen's «⋯» menu. Never show it on app start or on a tab root.
- **TipKit:**
  - at most one tip per non-obvious control, one or two sentences;
  - it disappears once the control is used;
  - at most one tip on screen;
  - no ads, no error messages in tips.
- **Teach at the event:** the strictness choice at the first false mistake; «Разрешить работу в фоне» when the sound first stopped.
- **Off-season features** (Ramadan, Хатм по намазам, Итоги Рамадана) get an entry where they belong, on «Урок» or «Прогресс» during their window. Off-season they show a clear state («Рамадан начнётся через N дней») and what can be prepared now. The catalog is a fallback.

## 6. Text and eyes

- **Arabic in «Текст»/list mode:**
  - default 32, minimum 22, maximum 70 (`ReadingSizes`, done in the base commit);
  - the line height is about 1.9–2.2× the font size: check that shadda with harakat and the pause marks never touch the line above;
  - no letter-spacing;
  - at large sizes, no full justification with wide spaces: start-aligned text, ragged end. Full justification stays only in the mushaf.
- **The translation and the UI follow Dynamic Type up to AX5,** with no caps below 200%. At large sizes rows stack vertically and text is never truncated.
  - iOS: `.qhText({ $0.body.sized(size) })` already scales a pt size with `@ScaledMetric`; use it for the translation.
  - Android: sizes and `lineHeight` in sp, paddings in dp. The combined scale is capped by `combinedFontScale` (base commit). Test at 200% system scale plus the app step 5.
- **Contrast:**
  - the Quran text is at least 7:1 against its background;
  - each tajweed colour is at least 4.5:1, in both themes;
  - icons and controls are at least 3:1.
- **Light paper (white or cream) with near-black text is the default.** The dark theme is near-black grey, never pure black.
- **Respect the system settings** «Увеличить контраст», «Понижение прозрачности» (glass gets a solid fallback), «Жирный шрифт» and «Уменьшение движения» (replace zooms with fades).
- **No `.fixedSize` caps, `lineLimit(1)` on content text, or `minimumScaleFactor`** on reading text.

## 7. Never

- Ads; a paid core (reading, listening, the memorizing loop); a sign-in before reading.
- Silently changing the Arabic font or the mushaf look in an update.
- Losing the reading place.
- Sound that dies with the screen locked.
- One slider for Arabic and translation, or a size that does not apply in the mushaf.
- Re-flowing the mushaf.
- Unlabelled icons for app-specific actions; a feature reachable only by a gesture.
- Onboarding carousels and chains of coach marks; hiding behaviour that changes the lesson in Settings.
- «143 к повторению»; all missed review dumped on one day; red for missed days; «вы прервали серию».
- Timers in recall and tests by default; promising that the voice check replaces a teacher.
- Glass on content or glass on glass; tinting everything.
- Naming settings «Профиль», «Ещё» or «Параметры»; mixing «стих», «айа» and «аят».
- Stars of any kind (owner rule); «бесплатно, без рекламы» in banners and titles (owner rule).
