# Design review: «Смыслы» feed, wallpaper, lesson, plan, khatm, drill, quiz (iOS)

Reviewer role: senior product designer (iOS). Date: 2026-11-27. Source: iOS screenshots 50–61, 70–83, 143, 145, 151–153,
160, 161 in the audit scratchpad, plus `OWNER_FEEDBACK_2026-11-27.md`. Nothing else was read, so this verdict is
independent of the other audits and plans.

## Verdict in one paragraph

The owner is right. Most of these screens are put together from good parts: a calm paper colour, a good Arabic face, and a
lesson loop of listen, read, recall that rests on sound memorization practice. But the screens do not *compose*. Every
screen adds one more floating pill, one more chip, one more caption, one more explanation of itself. The visual grammar
changes from screen to screen: a cream background in the reader and lesson, iOS grouped grey in the tabs, white cards here,
a bare row there, tonal pills next to filled pills next to grey chips. The app explains itself instead of showing. At large
text sizes (AX5) several screens break: words are split mid-word and the primary actions are cut off. For an audience that
is often older and has weak eyesight, that is a release blocker, not polish. As a learning design, the lesson has the right
skeleton but feels like a form: it never says *why* this passage, never shows progress within the passage, and ends recall
with a binary «Помню / Ошибся» that teaches nothing.

Average score for this group: **4/10**.

---

## Part 1. «Смыслы» feed (ayah-by-ayah translation)

### 50 · Feed, translation only (light): 4/10
1. **First impression:** one centred paragraph floating in a sea of cream, under a heavy four-button dock.
2. **Right, keep:** one ayah at a time is a valid focus mode. The header (surah ▾ / `2:4 · джуз 1 · 0 %`) is the right
   idea. Big, high-contrast body text.
3. **Wrong:**
   - **Centred body text** over 6 lines. Centred multi-line prose is hard to read, worst of all for older eyes: every line
     starts at a different x. Long text must be leading-aligned (left for Cyrillic).
   - Vertical balance: the text block sits optically low, with about 450 pt of dead space above and below. That looks like
     a loading state, not a design choice.
   - The **dock takes about 12 % of the screen** for four actions of very different importance. «Перевод вслух» wraps to two
     lines plus a gold «Hifz+» badge, so the four cells have different heights and baselines. That is a custom component,
     not a toolbar.
   - **Up/down chevrons** hang off the right edge with no container. Their touch targets look under 44 pt, and they clash
     with the system's own swipe affordance. They do not tell you where you are in 286 ayahs (owner point 9).
   - The `2:4` caption under the text repeats the header.
   - `0 %` in the header is noise on a reading screen (and demotivating at the start).
4. **Extra:** the in-text `2:4` caption, «0 %», the chevrons as they are now, the «Обои» and «Перевод вслух» dock cells.
5. **Modern version:** a full-bleed reading page. Nav bar with a Liquid Glass close button on the left, a title menu in the
   centre («Аль-Бакара ▾», subtitle «Аят 4 из 286»), and *one* `…` menu on the right that holds Обои, Перевод вслух
   (with a Hifz+ badge inside the menu), Арабский текст (toggle with a checkmark) and Открыть в тексте. The text is
   leading-aligned, 22–24 pt (Dynamic Type `title3`-based), line height 1.4, measure ≤ 34 em, and sits at the top third.
   Swiping moves to the next ayah with a light haptic. A thin **position scrubber** on the trailing edge (as in Photos or
   Books) replaces the chevrons. At the bottom: one Liquid Glass play button (a mini-player), or nothing until audio starts.

### 51 · Feed menu: 4/10
1. **First impression:** a menu with two items, one of which is a help page.
2. **Right:** a native menu is the correct component.
3. **Wrong:** «Арабский текст» has no icon and **no checkmark state**, so you cannot tell whether Arabic is on. «Как это
   работает» on a reading screen means the screen failed to explain itself. The two rows are misaligned (one has an icon,
   one does not).
4. **Extra:** «Как это работает».
5. **Modern version:** this menu becomes *the* home for every secondary action (see 50). Toggles use the native checkmark.
   Order: Арабский текст ✓ · Перевод вслух · Обои с этим аятом · Открыть в тексте · (divider) Размер текста.

### 52 · Feed with Arabic: 5/10
1. **First impression:** finally looks like a Quran page, but two centred blocks compete.
2. **Right:** Arabic first, translation under it is the correct order. The Arabic size and line height are good.
3. **Wrong:** the translation is still centred. There is no visual separation (rule or space) between the Arabic and the
   translation, so they read as one block. The next ayah's Arabic peeks out *under* the dock (bottom edge), so the dock
   overlaps content without a fade. The chevrons collide with the translation's right edge.
4. **Extra:** the same as 50.
5. **Modern version:** Arabic right-aligned (natural RTL), translation leading-aligned in secondary label colour, 24 pt gap
   and no box. The bottom gets a scroll-edge fade (iOS 26 does this for free with a standard toolbar).

### 53 · Feed, Arabic glyph bug: 2/10 (a bug, not a design)
- **Dotted-circle placeholders (◌)** render in the middle of «أُو۟لَٰٓئِكَ». The font lacks a combining mark (most likely the
  small high round zero U+06DF or a related Uthmani mark), and it shows in light (53) *and* dark (145). In a Quran app, a
  broken glyph in the holy text is the worst possible defect: it damages trust immediately. Fix the font fallback or
  normalize the text before any visual work.
- Otherwise the same as 52.

### 54 · «В тексте» opens at ayah 1: 3/10
1. **First impression:** I tapped «В тексте» on 2:5 and landed on the surah header and ayah 1.
2. **Wrong:** it **loses the reading position** (bug). The destination itself is busy: an ornate gold cartouche, a big
   title, «Корова», «Мединская · 286 аятов» *wrapped onto two lines*, a «Не начато» status pill, a row of horizontally
   scrolling tonal chips (cut off at the right edge), a diamond divider, the Bismillah, a page rule «стр. 2», gold numbered
   medallions, a stray «linked rings» icon on ayah 2, and a mini-player. That is ten visual ideas before the first
   ayah. The header bar has three different button styles (a circle back button, a pill holding «Aa» and «…»).
3. **Extra:** the «Не начато» pill, the chip row (owner 11/12), the gold medallions (plain numerals are enough), the
   separate «Aa» button (put it in `…`).
4. **Modern version:** open *at* 2:5 with that ayah briefly highlighted (a 1 s tint fade). Surah header: Arabic name in
   calligraphy, one line «Аль-Бакара · Корова · 286 аятов», nothing else. Ayah numbers as small ornamental numerals inline
   or at the trailing edge.

### 145 · Feed dark: 4/10
- Dark theme colours are good (near-black, not pure black, with soft white text). The same layout problems apply, the
  glyph bug is visible, and the next ayah shows **under** a translucent dock that is barely blurred, so the Arabic and the
  button labels overlap visually. In dark mode the dock needs a stronger material or a scroll-edge fade.

### 160 · Feed at AX5: 1/10
- **Broken.** The dock grows to about 60 % of the screen and labels split mid-word («Слуша / ть», «Перево / д», «В /
  тексте»). The chevrons become huge. Reading content is pushed out. For this audience AX sizes are common. Fix rule:
  toolbars show **icons only** at accessibility sizes (with the large-content viewer on long-press, as UIKit does). Better
  still, the dock disappears into the `…` menu as proposed, which solves this for free.

### Feed, as a product
The owner says it is «not understandable», and he is right. The feed is a third reading mode (beside the mushaf page and
the surah list) with its own navigation model (vertical paging with chevrons), its own toolbar, and its own menu. A person
who «only wants translations» (owner 6–7) does not need a separate mode. They need the **surah reader with a «Перевод
only» display option** remembered per user. Recommendation: **fold the feed into the reader** as a display style
(«Арабский · Арабский + перевод · Только перевод») and delete the feed as a separate destination. If it stays at all, keep
it as a focus mode reached from the reader's `…` menu, styled exactly like the reader.

---

## Part 2. Wallpaper

### 60 · Wallpaper, light: 5/10
1. **First impression:** a decent «make a wallpaper» sheet, but the bottom third is crowded and the main button has a
   colour bug.
2. **Right:** the large live preview, horizontal style thumbnails, an ayah picker row, Save/Share as the two actions. The
   sheet's large title and close button are native.
3. **Wrong:**
   - **The download glyph is black on green** while the label is white (owner 10). Same bug in the lesson's «▶ Начать урок»
     and the recall «👁 Показать». It is systemic: icon tint is not inherited from the button foreground.
   - «Сохранить в Фото» **wraps to two lines** at the *default* text size, so the two buttons have mismatched heights. Use
     «Сохранить».
   - The «Тьма» preview sets the translation in **ALL CAPS with wide tracking at about 9 pt**. All caps Cyrillic is hard to
     read, and on a lock screen it is tiny. Use sentence case.
   - The preview frame is a phone shape *without* lock-screen context (clock, widgets), so you cannot judge whether the
     text will collide with the clock. Show a ghost clock.
   - Thumbnail labels are truncated («Фото-размыт…»). The lock badges sit on three of five styles: 60 % of the choices
     are locked, which feels like a shop window rather than a gift.
   - The ayah row («Аят · 67:2 … Аль-Мульк ›») is a custom white card on a grey sheet with an odd interpunct. It should
     read «Аль-Мульк, 2 ›» as a standard inset-grouped cell.
4. **Extra:** the «Аят ·» prefix, the duplicate «Коран 67:2» line *and* the reference row (keep one).
5. **Modern version:** preview with a ghost clock (as on the iOS lock-screen editor), styles as a snapping carousel with
   the name under the selected one only, one row «Аят: Аль-Мульк, 2 ›», then one prominent **«Сохранить»** (white icon and
   text) and a Share icon button in the nav bar (`square.and.arrow.up`), the standard iOS place for share.

### 60 · Wallpaper, dark: 4/10
- **«Сохранить в Фото» is white text on mint (#55D0A0-ish), about 1.8:1 contrast.** That fails WCAG badly. In dark mode
  either use dark text on mint (as «Начать урок» does in 143) or keep the deep green fill. Pick *one* rule app-wide: in the
  dark lesson tab the label is dark but the ▶ glyph is white, which is the inverse bug.
- The «Поделиться» tonal pill on near-black is fine.

### 61 · Ayah picker: 6/10
- The answer to the owner's «the ayah is fixed there too» question: **you can choose it**, but only via a row that does
  not look tappable enough. The three-wheel picker (Сура / С аята / По аят) is native and good. Problems: the column header
  «По аят…» is truncated (use the short «С» / «До»), the sheet is a light glass panel over a busy background so the wheels look
  dirty, and a range «from–to» for a wallpaper is a power feature most people will never use. Default to a single ayah and
  show «+ Добавить следующие аяты» only if needed.

### 161 · Wallpaper at AX5: 1/10
- The preview overlaps the thumbnails, labels become «Бу… Изу… Тол… Фот…», the ayah row breaks over two lines, and both
  buttons are **unreadable** («Со / х…», «По / д…»). At AX sizes stack the buttons vertically, full width, and let the
  preview shrink.

---

## Part 3. Lesson

### 70 · Lesson tab (light): 4/10
1. **First impression:** a big title, then four differently styled blocks that each want attention.
2. **Right:** the large title «Урок», one clear primary button, a time estimate (≈5 мин) to lower the barrier.
3. **Wrong:**
   - **About 200 pt of empty space above the large title.** It looks like a broken navigation bar.
   - The card says «1 шаг · ≈5 мин», then the row says «Новое · Ан-Нас 1–6 · ≈5 мин». The same time is shown twice, and
     «1 шаг» means nothing to a user.
   - The **empty radio circle** next to «Новое» looks tappable (a checkbox) but is a status indicator.
   - «Начать урок»: the **▶ glyph is black on green** (colour bug).
   - The «Мой план» card: a three-line subtitle that wraps «2027» onto its own line, with a flag icon that is not used
     anywhere else.
   - «Хатм» is a **bare row** on the grey background while the other blocks are cards: an inconsistent system.
   - «Как устроен урок» is a full card, the same weight as the plan. Help should never be a primary block.
   - The tab icon (graduation cap) is the only filled, multi-tone glyph in the tab bar. The bar mixes metaphors.
4. **Extra:** «1 шаг», the radio circle, «Как устроен урок» as a card, the separate «Хатм» row (it is a *reading* goal
   and belongs with the Quran/reading area, not the memorization lesson).
5. **Modern version** (Duolingo-clear, Apple-native):
   - Large title «Сегодня» (or «Урок»), correctly placed.
   - A **hero card**: the Arabic surah name in calligraphy, «Ан-Нас · аяты 1–6», a quiet line «≈5 минут», and one
     full-width «Начать» button with a white glyph. When the plan has review due, the card shows **two steps as a mini
     path** («Повторить 2 · Новое 1»), not a radio list.
   - Under it, a one-line progress strip: «Джуз Амма — 0 из 564 · до 20 марта» › (opens the plan).
   - Nothing else. Khatm moves out. Help goes into the `…` of the lesson player (where it already exists).

### 143 · Lesson tab (dark): 4/10
- Colours are good overall (the mint primary on near-black has energy). But the **▶ glyph is white while the label is dark**
  on the mint button: the opposite of the light-mode bug, the same root cause. The same structure problems as 70.

### 151 · Lesson tab at AX5: 3/10
- Survives better than the others, but «1 шаг · / ≈5 мин» and «Ан-Нас 1–6 / · ≈5 мин» break at the interpunct, and the
  plan card is pushed under the tab bar with its title colliding with it («Мой» shows under the glass). Fix: drop the
  duplicate meta line and let the hero card scroll.

### 71 · Lesson step «Слушать»: 5/10
1. **First impression:** clean Arabic list, but a lot of chrome around it.
2. **Right:** big, well-spaced Arabic. A clear instruction line. The «×3, затем ×2» repetition plan is good pedagogy and is
   shown honestly.
3. **Wrong:**
   - **The header** «Новое ▾ / Шаг 1 из 1 · ≈5 мин» is meaningless: a step menu with one step. Drop it.
   - The **breadcrumb** «Слушать › Читать › Вспомнить» uses chevrons that look like navigation links. It is a progress
     indicator, so it should look like one: a segmented progress bar, or three dots with the current label.
   - The surah name block (Ан-Нас + Arabic) repeats what the hero card said.
   - **No live highlight** of the ayah being recited, and no progress *inside* the passage («аят 2 из 6, повтор 2 из 3»).
     That is the single most important feedback in a listen step.
   - The «Перевод» chip duplicates the «Перевод» menu item (74).
   - Bottom bar: «Сначала» (tonal, icon over label), ▶ (round, filled) and «Дальше» (filled pill): **three button styles
     in one row**. «Дальше» is the biggest and boldest, so the UI invites skipping the listening, which is the opposite of
     the goal.
   - The gold numbered medallions add ornament without information.
4. **Extra:** the header step menu, the duplicate surah block, the translation chip (keep it in `…`), «Сначала» as a
   separate button.
5. **Modern version:** a top **progress bar for the whole lesson** (thin, Duolingo-like) with the close ✕ on the left.
   Then the ayah list with the **current ayah highlighted** (tinted background, the others at 60 % opacity), and a
   repetition counter ring on its number («2/3»). Bottom: one big round play/pause centred, with a small «Пропустить» text
   button that appears only after the first full play. «Дальше» appears *when the repetitions are done* (with a gentle
   success haptic).

### 72 · Step menu (title ▾): 3/10
- A menu listing «Новое · 0 из 1 / Слушать / Читать / Вспомнить». It duplicates the breadcrumb, which *also* lists those
  three steps, and lets people jump straight to recall, breaking the method. Remove it entirely.

### 73 · Lesson step «Читать»: 5/10
- Identical layout to 71 with a different instruction («Нажмите на аят, чтобы послушать его»), so the two steps feel the
  same and the learner does not feel progression. The *last ayah wraps* («ٱلنَّاسِ» alone on a line) and is clipped under
  the bottom bar. A good «Читать» step should ask the person to **read aloud** (optionally with «Следить за чтением»
  speech-follow), showing a mic state, not just «tap to listen», which repeats step 1.

### 74 · Lesson `…` menu: 4/10
- «Перевод» (duplicate of the chip), «Настройки прослушивания» (wraps to two lines), «Как устроен урок». The menu is
  fine as a container, but the translation chip must go, and «Настройки прослушивания» should be one short label
  («Повторы»).

### 75 · Lesson step «Вспомнить» (recall): 3/10
1. **First impression:** blurred ghosts and a bottom bar with **broken words**.
2. **Right:** hiding the text and revealing it ayah by ayah is the core of active recall. The blur hints at the line length
   (a good cue).
3. **Wrong:**
   - **Labels are hyphenated mid-word at the default text size**: «Подск / азка», «Послу / шать», «Прочи / тать…», «Пок /
     аза / ть». This looks broken to any user, at any age.
   - **Five controls** in the bar: «Подсказка», «Послушать», «Прочитать…», «Показать», plus the caption «1 бесплатная
     проверка в день». That is too many decisions at the hardest moment of the lesson.
   - The **paywall caption sits inside the learning moment.** «1 бесплатная проверка в день» at the moment of recall
     makes the user feel watched and limited. Monetize *after* the moment, never during it.
   - The «Показать» button is a circle with text in it, the 👁 glyph is black on green (the same bug).
   - The ayah rows are separated by hairlines here but not in 71/73: inconsistent.
4. **Extra:** «Послушать» (that is a hint, so merge it into «Подсказка»), the paywall caption, the «Прочитать…» ellipsis
   button (move speech check into a single mic button).
5. **Modern version:** one ayah in focus at a time (the current one is big, the done ones collapse above as small revealed
   lines, the next are ghosts). Bottom: **one primary action, «Показать»**, and one secondary icon button «Подсказка»
   (progressive: the first word, then the first half, then audio). Optional mic button if speech check is on. After reveal:
   a three-way self-grade (see 76).

### 76 · Recall graded: 4/10
- After «Показать», the bar becomes «Помню» (filled green) and «Ошибся» (salmon pill with a red dot). Issues: a binary
  grade is too coarse for spaced repetition (no «с трудом»); «Ошибся» is a masculine verb form (women are a large share of
  users; use «С ошибкой»); the red dot is decoration. There is no feedback after grading (no check, no motion, no word of
  encouragement). The ayah list grows a big empty gap between 5 and 6. Modern: three gender-neutral buttons in a row,
  **«Снова · Трудно · Помню»**, in neutral tonal styles with one colour accent, then a 300 ms check animation and
  auto-advance to the next ayah.

### 77 · Exit confirmation: 5/10
- The copy is reassuring («Сделанное сохранено…»), which is good. But it is a **popover with an arrow pointing at the
  first ayah**, not at the ✕ button. The single destructive red «Выйти» has no «Продолжить» counterpart (it relies on a tap
  outside), and the body is four lines for one idea. Use a standard **action sheet / confirmation dialog** anchored to ✕:
  title «Выйти из урока?», message «Прогресс сохранён», buttons «Выйти» (destructive) and «Продолжить» (cancel).

### 152 · Recall at AX5: 1/10
- The breadcrumb takes the top third, the instruction wraps over three lines, and **no ayah row is visible at all**; the
  «Помню / Ошибся» buttons are visible before the text you are grading. Unusable. At AX sizes: hide the breadcrumb (keep a
  thin bar), drop the surah block, and keep the ayah in view.

### 153 · Exit popover at AX5: 1/10
- The message hyphenates «невыполненн / ого»; the popover covers the whole screen with the content blurred through it.
  Native `confirmationDialog` would scale correctly.

### Lesson, judged as a learning designer
- **Is it obvious what to do?** Mostly yes at each step (an instruction line, one big button), but the learner never knows
  **how far through the passage** they are or **why** they are learning this passage today. «Новое · Шаг 1 из 1» is the
  system's vocabulary, not the learner's.
- **Does it feel helpful?** Not yet. The three steps look the same, so the session feels like pressing «Дальше» three times.
  Helpful means:
  1. **Chunking you can see:** 2–3 ayahs at a time (listen → repeat → hide → recall), then link the chunks (the classic
     sabaq method), not all six at once.
  2. **Live feedback:** the recited ayah highlighted, repetition counters, the mic showing that it hears you.
  3. **Graduated hints** in recall (first letter → first word → audio), so the learner rescues themselves instead of
     choosing «Показать».
  4. **A meaningful end screen:** «Ан-Нас 1–6 выучено. Повторим завтра и через 3 дня» plus one tap «Прочитать перевод
     этих аятов» (owner 20, connections between features). The lesson should end with *meaning*, not with a counter.
  5. **The next review is the hook**, not a streak: a notification «2 аята ждут повторения, 2 минуты».
  6. **No commerce during the lesson.** Ever.

---

## Part 4. Plan, Khatm, Drill, Quiz

### 78 · «Мой план» (top): 3/10
1. **First impression:** a settings form pretending to be a list.
2. **Right:** choosing what to learn and seeing the order is useful. «сейчас» marks the current surah.
3. **Wrong:**
   - The large title and an orphaned lowercase subtitle «что учу».
   - **Four chips in two rows** («Джуз Амма ✓», «Джуз Таборак», «С начала», «Свои суры»): two are scopes and two are
     orderings, mixed in one control.
   - The description says «С конца… (114 → 78)», a mode that has no chip, so the selection and the explanation disagree.
   - **Every surah row is its own card** with a scalloped (rosette) number badge. The rosette badge reads as a star-like
     ornament; given the owner's ban on star motifs, replace it with a plain numeral.
   - A **floating «Сохранить» pill overlaps the list** (on Аль-Кафирун) and looks disabled (grey with green text). An
     explicit save on an iOS settings screen is itself unusual; changes should apply immediately (with undo).
4. **Extra:** the save button, the subtitle, the per-row cards, «Изменить порядок» as a big tonal button (use `Edit` in the
   nav bar).
5. **Modern version:** an inset-grouped list. Section «Что учу»: one row «Джуз Амма ›» (a picker: Джуз Амма, Джуз
   Табарак, Весь Коран, Свои суры). Section «Порядок»: a segmented control «С конца / С начала». Section «Суры»: a plain
   list with numerals, «сейчас» as a trailing tag, first 5 then «Показать все 37». Section «Темп» (see 80). Section
   «Повторение». A footer with the forecast. Destructive «Удалить план» at the very bottom as a plain red text cell.
   Changes autosave.

### 80 · Plan (middle): 3/10
- «Показать все (37)» then a big tonal «Изменить порядок», then the section «ТЕМП» with a segmented control and an
  **inline wheel picker the full width of the screen** with only one number visible in the middle. The floating «Сохранить»
  covers the wheel's selected value. Modern: a single row «Аятов в день: 5» with a native stepper (− 5 +), or a row that
  opens a compact menu (3 · 5 · 7 · 10). The «Закончить к дате» mode becomes a date row that recalculates the pace.

### 79 · Plan (bottom): 2/10
- **«Удалить план» is rendered behind «Сохранить»**: two buttons stacked in the same spot, red over grey, text
  overlapping. This is a layout bug. Also: the «КРУГ СТАРОГО» slider («Повторять всё выученное за 7 дней») has an
  empty-state paragraph under it, and the forecast card shows an empty progress bar and «Осталось 564 из 564», which is
  demotivating. The «Пауза» row uses a filled gold tile icon that matches nothing else. Modern: «Повторение: всё выученное
  за 7 дней ›» as one row, the forecast as a section footer («Закончите примерно 20 марта 2027»), Pause as a plain row.

### 81 · Хатм: 4/10
1. **First impression:** four huge pills that all say «Начать хатм за N дней».
2. **Right:** preset durations are a good shortcut; the explanation is honest.
3. **Wrong:** the explanation appears **twice** (the subtitle and the card). The segmented chips are truncated at the
   default size («С первой стран…», «С текущей страни…»). Four full-width buttons that each *start* something, with 30
   days pre-highlighted as filled, is a form disguised as buttons: one mis-tap starts a plan. «Выбрать дату окончания» as a
   fifth option in link style.
4. **Extra:** the duplicate description, the repeated word «Начать хатм за» ×4.
5. **Modern version:** one sentence of explanation. A segmented control «7 · 15 · 30 · 60 дней · Дата», a live result
   line «≈ 20 страниц в день», a «Начинать с: Первой страницы ›» row, and **one** «Начать хатм» button. And move Khatm under
   the reading side of the app: it is a reading goal, not a memorization lesson.

### 82 · «Трудные места», empty: 6/10
- Clean empty state, and the arch with «اقرأ» is a tasteful non-star motif. But: «Готово» as the only button on an empty
  screen (it should be the ✕ only), a `…` menu on an empty screen, and the illustration sits low (optical centre should be
  about 40 % from the top). Better: do not let the user reach an empty drill at all; hide the entry until there are hard
  spots.

### 83 · «Тест», empty: 5/10
- The same template. The button is «Назад» here and «Готово» in 82 for the same role: inconsistent. «Пока рано для теста»
  is honest, but a gated feature reached from a menu is a dead end. Show the entry disabled with the reason, or hide it.

---

## The 10 most important design moves for this part

1. **Fix the trust breakers first:** the Arabic dotted-circle glyph bug (53/145), «В тексте» losing the position (54),
   icon tint not matching button text (▶, ⤓, 👁 black on green; white on mint in dark), the white-on-mint save button in
   dark (about 1.8:1), and the plan's Save/Delete overlap (79).
2. **Make AX sizes work everywhere** before any new visual work: no mid-word hyphenation, toolbars become icon-only,
   button rows stack vertically, decorative headers hide at AX3+. Test every screen at AX5.
3. **Fold the «Смыслы» feed into the reader** as a display option («Только перевод»), remembered per user. Delete the
   separate feed, its dock and its chevrons. Add a draggable position scrubber to the reader.
4. **One toolbar pattern:** at most one floating control cluster per screen; everything secondary lives in one `…` menu with
   native checkmarks. No four-cell docks, no chip rows.
5. **Leading-aligned body text** for every translation and description; centred text only for one-line titles and empty
   states.
6. **Rebuild the lesson as a guided session:** a thin top progress bar, the current ayah highlighted with a repetition
   counter, «Дальше» only when the step is done, chunks of 2–3 ayahs, graduated hints in recall, a three-way grade («Снова
   · Трудно · Помню»), and an end screen that links to meaning and shows the next review.
7. **No monetization inside the lesson.** Remove «1 бесплатная проверка в день» from the recall bar; show limits before
   starting or after finishing.
8. **Lesson tab = one hero card + one progress line.** Remove «1 шаг», the radio circle, the help card, and the Khatm
   row (move Khatm to reading).
9. **Plan and Khatm become native inset-grouped settings** with autosave: pickers, segmented controls and steppers instead
   of chips, inline wheels and floating Save buttons; one primary action on Khatm.
10. **One component vocabulary:** one primary button style (filled, white glyph and text in light; dark glyph and text on
    mint in dark), one secondary (tonal), one text button; system confirmation dialogs; plain numerals instead of gold
    medallions and rosettes; empty states without extra buttons.

## Design language proposal

**Type (Dynamic Type everywhere, SF Pro for Cyrillic/Latin, the current Uthmani face for Arabic):**
| Role | Style | Notes |
|---|---|---|
| Screen title | Large Title 34/41 bold | tab roots only; standard top inset |
| Card hero | Title 2 22/28 semibold | the surah name in the lesson card |
| Arabic, reading | 30–34 pt, line height 1.9 | scales with the user's Arabic size, RTL, right-aligned |
| Translation, reading | Title 3 20/25 → user size, line height 1.4 | leading-aligned, measure ≤ 34 em |
| Body / rows | Body 17/22 | |
| Secondary | Subheadline 15/20, secondary label | one line where possible |
| Captions | Footnote 13/18 | never ALL CAPS for Cyrillic except system section headers |
Minimum weight for any visible label: regular. No custom tracking.

**Spacing:** a 4-pt grid with 8 / 12 / 16 / 24 / 32 steps. Screen margins 16 (20 on Pro Max). 24 between Arabic and
translation. Content starts right under the nav bar: no empty band above titles. Touch targets ≥ 44 × 44 pt, ≥ 56 pt for
primary actions in the lesson.

**Colour:** system backgrounds for tabs and settings (grouped grey / black). The **paper tone is reserved for reading
surfaces** (reader, lesson player), so «paper = Quran text» becomes a meaningful signal. One accent, deep green
(#0F6B52-ish) in light and mint (#5BD1A4-ish) in dark, with foregrounds white (light) and near-black (dark) for *both*
glyph and label. Gold only for Hifz+ and the calligraphic surah name, never for numbers or badges. One semantic red for
destructive actions. All text ≥ 4.5:1, large text ≥ 3:1.

**Cards vs lists:** lists by default (inset-grouped, native separators). A card is allowed only for *the one thing to do
now* (the lesson hero) and for previews (wallpaper). Never a card per row. Never a bare row between cards.

**Icons:** SF Symbols only, one weight (regular, medium for the tab bar), outline in content and filled only for the
selected tab. Replace the graduation cap with `book.closed` / `brain.head.profile`-style or a custom calligraphic glyph in
symbol format. No decorative icons in menus unless every item has one.

**Motion:** native transitions only (push, sheet, zoom from a card to the lesson player). Micro-feedback in the lesson: the
recited-ayah highlight cross-fades (200 ms), a reveal unblurs (250 ms ease-out), a correct grade gives a soft check (300 ms)
plus a light haptic, and the lesson end is a calm full-screen moment (calligraphy fade-in, no confetti, no stars). Respect
Reduce Motion: cross-fades only.
