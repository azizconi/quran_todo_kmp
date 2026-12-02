# Android design review — Quran Hifz 2.0.1 (2026-11-27)

Reviewer stance: senior product designer, Material 3 / Material You. Independent review from the 139 screenshots in the
audit set (light, dark, 200 % font). I read only `OWNER_FEEDBACK_2026-11-27.md` for context. Screen IDs refer to the
screenshot file names.

## Verdict in one paragraph

The owner is right. The app is not ugly in its details: the green is calm, the Arabic is set well, spacing is mostly
on an 8 dp grid, and the dark theme is good. It looks bad **as a whole** because every screen is a stack of cards with
explanations, every feature has its own entry point in three places, and the visual language mixes four idioms: M3
(nav bar, switches, expressive sliders), iOS (large collapsing titles, wheel picker, inset grouped lists with
multicolour icon tiles), "Islamic decorative" (patterned mint hero cards, gold cartouches, ornament dividers) and
"web dashboard" (cards with a title, a paragraph and two buttons). Nothing is wrong enough to stop you; together it
reads as busy, dated and unsure of what matters. The fix is subtraction, not polish: fewer destinations, one place
per setting, one player, list items instead of cards, one primary action per screen.

**Overall: 4.5 / 10.** Reading surfaces 6/10, lesson 5/10, tab roots 3–4/10, settings 3/10, 200 % font 2/10.

---

## Part 1. Problems that repeat across the app

These are the real causes of "looks bad, a lot of extra stuff". Per-screen notes below refer back to them as G1–G14.

| # | Problem | Where seen | Why it hurts |
|---|---|---|---|
| G1 | **Card for everything.** Rows, settings groups, empty states, hero blocks, even single links ("Как устроен урок") sit in rounded off-white cards on a cream background. Cards inside sheets, cards inside cards (Aa sheet, player). | 16, 44, 51, 54, 59, 61, 47, 48 | M3 uses cards for a *few* distinct, actionable objects. When everything is a card nothing is; the eye gets no hierarchy and the screen looks like a dashboard. |
| G2 | **Decorative surfaces.** Mint gradient + geometric lattice pattern on hero cards ("Продолжить", lesson card, Ramadan, Progress ring), gold cartouche around the surah name, ornament dividers ("— ◆ —"). | 16, 20, 44, 51, 61–63, 15 | Reads as 2016 skeuomorphism. Modern Google apps put decoration into *content* (the calligraphy), never into containers. |
| G3 | **Too many button styles on one screen.** Filled, tonal pill, outlined pill, white pill on tinted card, text link, icon-over-label "tile" buttons, chip-buttons. The lesson bottom bar alone has three shapes (tile, circle, pill). | 05, 09, 16, 44, 47, 48 | One screen should have one filled button (the next step), maybe one tonal, everything else text/icon. |
| G4 | **The same feature has 3–5 entry points.** "Слушать": reader chip row, hero card, ayah sheet, surah sheet, "Ещё" sheet, feed bar, mini player, mushaf toolbar. "Показывать перевод": reader inline prompt, Aa sheet, Settings, Text & font. "Не гасить экран", theme, highlight: Aa → Дополнительно *and* Settings. "Как устроен урок": lesson menu, lesson tab, Settings, Features. | everywhere | Duplicates make every screen longer and make the user wonder whether the two controls are the same thing. |
| G5 | **Explanatory copy everywhere.** "Как это работает" links (khatm, quiz, notes, Ramadan ×3), "Где найти" boxes, a sentence of supporting text under almost every row and toggle, OEM battery instructions inline. | 46, 47, 49, 55, 57, 61–63, 54 | A modern app explains by being obvious. Supporting text should be the exception (one line, only where the label is not enough). |
| G6 | **Section headers in letter-spaced CAPS** ("ЧТЕНИЕ И ЗВУК", "СТАТУС АЯТА", "ЗАМЕТКА", "БЫСТРЫЙ ВЫБОР"). | 22, 24, 54, 26, 48 | M3 uses Title Small / Label Large in sentence case, primary colour. Cyrillic caps with tracking are the hardest text to read for the target audience. |
| G7 | **Labels under top-bar icons** ("Тт Вид", "⋮ Ещё", "Слушать / Наизусть / Текстом"). | 20–32, 33 | Non-standard; makes the bar 72 dp tall, collides at 200 % (91). M3: icon buttons with tooltips/content descriptions; if a label is truly needed, the action belongs in a toolbar or a menu. |
| G8 | **Scrolled top bar is see-through.** Content text is visible "ghosted" behind collapsed titles ("Новое Ан-Нас 1-6" behind "Урок", "Изменить порядок" behind "Мой план", "Пятница" behind "Настройки"). | 44-2, 48-2, 51-2, 52, 54-2…7, 59-bottom | Looks like a rendering bug. M3 scrolled state = opaque `surfaceContainer`. |
| G9 | **Truncation with ellipsis inside controls.** "Обыч… Круп… Очен…" (onboarding text size, Text & font), "Хоро…" (grade), "Мар…" (prayers), "С текущей страницы …", "Schehera", "Ибн Каси", "Стран" (chip row cut by screen edge), "Аль Имран · 200 ат…". | 01, 26, 12, 63, 46, 24, 23, 20, 17 | A label that does not fit is a layout bug, not a style. Horizontal chip rows without a scroll affordance hide actions. |
| G10 | **200 % font breaks the layout.** Settings titles wrap letter-by-letter ("П е р е в о д / с м ы с л о в") because the trailing value keeps its width; "ПРОДОЛЖИТ / Ь"; nav labels "Прог… / Наст…"; reader subtitle clipped vertically; "Вид Ещё" collide. | 90–94 | The audience is older with poor eyesight; this is the mode many of them will actually use. Must be a release blocker. |
| G11 | **Two different mini players** (docked bar with "Аят N из 286" in the reader; floating pill with "Аят 257 · 1×" and × elsewhere) plus a third bottom strip in the mushaf (−, 1×, +, page, expand) stacked under the pill. | 20, 29, 33, 44, 45 | One app = one player. In the mushaf "1×" means zoom while the pill's "1×" means speed, one above the other. |
| G12 | **Multicolour icon tiles in lists** (orange, red, blue, gold, green tinted squares). | 54, 59, 71, 22, 27 | That is the iOS Settings idiom and it is noisy. M3 list items use one-colour leading icons (onSurfaceVariant) or none. |
| G13 | **Tiny, decorative ayah markers.** Scalloped rosette with a ~9 sp number, plus a two-ring "similar ayahs" glyph beside many ayahs. | 05, 20–30 | The number is the only way to know where you are; for poor eyesight it must be ≥ 14 sp. The "similar" glyph is meaningless to most readers and doubles the noise on every ayah. |
| G14 | **Mixed app-bar models.** Tab roots use a large collapsing title (iOS idiom); some pushed screens use a large title with back (Tafsir, Plan, Khatm, Privacy), others a small title (Text & font has both 26 and 26-2 variants); Settings root has a gear icon in its own top bar; the lesson uses × with a dropdown caret next to the title that has no obvious meaning. | 16, 23, 26, 48, 54, 05 | Choose one rule: roots = M3 `TopAppBar` (or `LargeTopAppBar` consistently), pushed screens = small `TopAppBar` with back, full-screen tasks = × close. |

What is genuinely good and must survive the redesign:

- Arabic typesetting: line height, word highlighting while playing (30), the blurred recall (09, 36), tajweed colours in
  dark (83).
- The calm green as brand colour; dark theme surfaces (80–88) are better than light.
- The recall concept (blur + reveal + "Помню / Ошибся") and the order quiz (49) are clear and focused.
- Expressive M3 sliders with stop indicators (24) and M3 segmented buttons are already the right components.
- Empty-state calligraphy ("اقرأ" in an arch, 57, 60) — that is the right kind of decoration: content, not chrome.
- Nothing in the UI uses star motifs; the scalloped ayah marker and diamond ornaments comply.

---

## Part 2. Screen by screen

Format: **impression** / right / wrong / extra (remove) / target M3 design / score.

### A. Onboarding

**01 Welcome + language + text size** — *Beautiful header, then a form.*
- Right: calligraphic basmala header, big language rows with check, live text-size preview, progress dashes.
- Wrong: three jobs on one screen (language, text size, welcome). Language rows are cards with "Ру/En" avatars (G1).
  Text-size segmented truncates to "Обыч… Круп… Очен…" (G9). The Russian variant scrolls the subtitle off the top
  ("Позже его можно изменить в настройках" is half-clipped). CAPS overline "CHOOSE YOUR LANGUAGE" (G6).
- Extra: the second hint paragraph under text size; "You can change it later in Settings".
- Target: screen 1 = calligraphy, app name, one line of value, a list of 5 languages as M3 `ListItem` with
  `RadioButton` trailing (no avatars), full-width filled "Продолжить". Text size moves to its own step with the
  preview *and* three large choices as a vertical radio list (labels never truncate). 
- **6/10**

**02 Goal ("Что будем учить?")** — *Clear choice, card overload.*
- Right: concrete options with numbers ("37 сур · 564 аята"), recommended option preselected, a quiet "только читать"
  escape.
- Wrong: four tall cards each with three lines in three colours; the green "Начнём с Ан-Нас · 6 аятов" line looks like
  a link. The real "what do you want" question (read / understand / memorize — owner point 18) is not asked; this
  screen assumes memorizing and hides reading behind a text link.
- Target: first ask the intent with 3 large selectable `ListItem`s (Читать, Понимать, Заучивать; multi-select
  `Checkbox`), then only for "Заучивать" show this choice as a radio list: title + one supporting line.
- **5/10**

**03 Known surahs** — *Useful idea, wall of chips.*
- Right: two-column grid, numbers, selected state visible, counter "Отмечено: 1 сура".
- Wrong: 114 outlined boxes with tiny number badges; primary button says "Пока ничего →" until you pick, which is odd
  wording for a primary action.
- Target: M3 `FilterChip` flow or a checklist `ListItem` with search; primary "Продолжить", text button "Пропустить".
  Show Juz Amma first, the rest behind "Все суры".
- **6/10**

**04 Plan ready** — *Summary plus a stepper plus a consent switch — three things again.*
- Right: concise plan summary, ayahs/day stepper, analytics opt-in off by default.
- Wrong: icon bullets in three colours; analytics toggle with a 4-line paragraph in a card at the moment of
  excitement; "Позже" text button under the primary is ambiguous (later what?).
- Target: headline "Ваш план", 3 `ListItem`s (lesson, pace with trailing stepper, finish date), filled "Начать первый
  урок". Analytics consent moves to Settings › Privacy (it is off anyway).
- **6/10**

### B. Daily lesson flow

**05 Listen step** — *The core of the app, but the chrome competes with the text.*
- Right: ayah list with live word highlight; repeat counter; clear "Дальше".
- Wrong: top bar has ×, title "Новое", a dropdown caret with no clear meaning, subtitle, ⋮. Then a text breadcrumb
  "Слушать › Читать › Вспомнить" (looks like links), then surah header, then an instruction + "Перевод" chip. Bottom:
  tile button "Сначала" (icon over label), circular play, pill "Дальше" — three shapes (G3). Rosette markers tiny (G13).
- Extra: the caret on the title; the breadcrumb as text; the instruction sentence after day 2.
- Target: small top bar (× · "Ан-Нас 1–6" · ⋮) with a 3-segment `LinearProgressIndicator` under it (Listen / Read /
  Recall, current segment filled). Content: ayahs only. Bottom `BottomAppBar`: leading icon buttons (replay, speed),
  centre the play/pause as the only `FloatingActionButton`, trailing text/filled "Дальше". Translation toggle in ⋮.
- **5/10**

**06 Lesson menu** — fine M3 dropdown; "Как устроен урок" here duplicates G4. **6/10**

**07 Lesson settings sheet** — *Good components, settings mid-task.*
- Right: M3 segmented buttons for repeats, live summary "Каждый аят ×3, затем весь отрывок ×2".
- Wrong: the toggle card with a paragraph (G1/G5); this belongs to the plan, not to every lesson.
- Target: keep as a sheet reached from ⋮, two segmented rows, toggle as plain `ListItem`. **6/10**

**08 Read step** — *Clean.* Right: translation under each ayah, "Перевод" selected chip. Wrong: instruction sentence and
chip occupy a whole row on every visit; translation toggle state differs per step. Target: same as 05 with no bottom
transport. **6/10**

**09 Recall + hint sheet** — *Best idea in the app, framed in too much UI.*
- Right: blur with first word visible; hint sheet with visual previews of each level.
- Wrong: hint is a 3-option sheet you must understand before you can recall; tile buttons again; "Показать" with an
  eye icon competes with "Подсказка".
- Target: tap an ayah to reveal it progressively (word → whole); bottom = one filled "Показать" + icon button "hint"
  that cycles levels (with a tooltip). No sheet.
- **6/10**

**10 Recall shown** — "Помню" filled vs "Ошибся" pink with a red dot: good binary. Pink container with a dot is custom;
use filled + tonal (`errorContainer` is fine). **7/10**

**11 After new / 12 Grade sheet** — *Grading twice.*
- Wrong: after "Помню/Ошибся" per ayah the user is asked again to grade the passage with four coloured chips, one
  truncated ("Хоро…"), plus a grid of "Аят 1…6" chips to mark difficult ones. Three interaction models for one
  judgement. Check badges on rosettes are tiny.
- Target: derive the grade from the per-ayah answers; show the result line ("Хорошо — вернётся завтра") with a text
  button "Изменить" that opens a 4-option `SegmentedButton` (full labels, two rows if needed). Remove the ayah chip grid
  (the misses are already known).
- **4/10**

**13 Old step intro** — *A patterned card with the surah name — a pause screen that adds a tap.* Remove the screen;
go straight to recall with "Послушать сначала" as a secondary icon. **4/10**

**14 Old recall** — same as 09. **6/10**

**15 Summary** — *Celebration buried under forms.*
- Wrong: ornament divider; stats card mixes streak, plan date, "На сегодня всё", tomorrow; a reminder card with chips
  and two buttons; "Тест · 5 вопросов" link; "Готово". Four decisions on a "you are done" screen.
- Target: one calligraphic check/seal, headline "Урок выполнен", one line "Завтра: Аль-Фалак 1–5", filled "Готово".
  Reminder offer only once in the life of the app, as a small dialog. Quiz offered on the Learn tab, not here.
- **4/10**

**55 Lesson intro sheet** — explainer sheet with numbered steps + "Где найти" box. Needed at most once; drop the
"Где найти" box. **5/10**

### C. Quran tab

**16 / 99 Quran tab top** — *A home screen pretending to be a surah list.*
- Right: "continue reading" is the correct first thing; Arabic name on the card.
- Wrong: before the list there are: a status row "На сегодня всё" (lesson state on the reading tab), a patterned hero
  card with progress and an outlined "Слушать" (duplicates the mini player, owner #12), a "Смыслы: аят за аятом" card
  with a tonal button and a text button, a segmented control, a search field, a "Фильтр: Все" text dropdown. On a
  fresh install (99) the actual list is below the fold. Hero CAPS overline "ПРОДОЛЖИТЬ" (G6).
- Extra: lesson status row; "Слушать" on the hero; the Meanings card; "Фильтр: Все".
- Target: M3 `SearchBar` at the top ("Сура, аят или слово"); under it one "Продолжить чтение" `ListItem`-style card
  (surah, ayah, thin progress — no pattern, no button; tap = open); then a single row of `FilterChip`s: Суры · Джузы ·
  Изучаю · Выучено (replaces the segmented control *and* the filter menu, solves owner #4); then the list.
- **3/10**

**17 Surah list** — *The list itself is fine.*
- Right: number, transliterated name, meaning + ayah count, Arabic name, learned state as filled circle.
- Wrong: ⋯ icon on every row is small and low contrast; subtitle truncates ("200 ат…"); number badge outline is
  faint; row height ~76 dp with three text styles is busy.
- Target: M3 two-line `ListItem`: leading 40 dp number badge (filled tonal when learned, outline otherwise), headline
  name, supporting "Корова · 286", trailing Arabic name. Move row actions to long-press + a 48 dp trailing overflow only
  in "Изучаю" filter. **6/10**

**18 Filter menu** — plain M3 menu, but "Все" as visible state is the owner's complaint; replaced by chips. **5/10**

**19 Surah actions sheet** — custom three-tile status selector, "Закрепить", "Слушать суру". Use an M3 single-choice
`SegmentedButton` (Не начато · Учу · Выучено) and two `ListItem`s; drop "Слушать суру" (play is in the reader).
**5/10**

### D. Reader (text mode)

**20 Surah opening** — *Ornate and crowded before the first ayah.*
- Right: Arabic name calligraphy, basmala, translation question asked in context.
- Wrong: rosette with the surah number above a gold double-frame cartouche, then title with caret, meaning, meta line,
  status chip, then a horizontal row of outlined chips cut off at the edge ("Слушать · Проверьте себя · Стран…",
  owner #11, #12), an ornament divider, the basmala, an inline "Показать перевод под аятами? Да / Нет" bar, a "стр. 2"
  rule. Eight layers before "الم".
- Extra: cartouche frame, number rosette, status chip, chip row, ornament, inline question (ask once in onboarding).
- Target: a quiet header block: Arabic surah name in calligraphy (no frame), "Аль-Бакара · Корова", one meta line
  "Мединская · 286 аятов"; basmala; text. Actions live in the top bar (Aa, ⋮) and the player.
- **4/10**

**21 / 29 / 30 Reading with translation, playing** — *The best screen in the app.*
- Right: generous Arabic, translation in body text, footnote superscripts, active ayah tinted with a leading accent
  bar, word highlight, thin progress line under the app bar.
- Wrong: top bar labels (G7); the two-ring "similar" glyph next to most ayahs (G13); rosette numbers ~9 sp; dividers
  between every ayah plus page rules — two separator systems; the docked player repeats "Аят 254 из 286" which is
  already in the top-bar subtitle.
- Target: `TopAppBar` small: back · title "Аль-Бакара" + subtitle "Джуз 3 · стр. 42" · icons Aa, ⋮. Ayah number as a
  plain 16 sp numeral in a simple circle (or the Uthmani end-of-ayah glyph inline, as in the mushaf). One separator
  system (space, not lines). Player as in G11 fix.
- **7/10**

**22 Ayah sheet** — *A settings page in a bottom sheet.*
- Wrong: six list actions with tinted icon tiles (G12), then a full-width **filled** "Знаю этот аят" (strongest button
  on the screen for a minor flag), then a CAPS-labelled note text field, then Copy/Share tonal buttons. Needs scrolling.
- Target: M3 modal sheet: ayah reference as title; one row of 4 icon buttons with labels underneath (Play from here,
  Bookmark/Known toggle, Copy, Share) — this is the one place where labelled icon buttons are standard; then a short
  list: Тафсир, Смысл, Похожие аяты, Заметка (opens editor). Repeat goes into the player. **4/10**

**23 Tafsir** — *Readable, but a large title on a pushed reading screen wastes 100 dp.*
- Right: ayah card, source chips, comfortable body text, prev/next ayah.
- Wrong: large title "Тафсир"; source chips cut off ("Ибн Каси"); loading state is a dot and a sentence.
- Target: small top bar "Тафсир · 2:2" with prev/next icon buttons; source as an `ExposedDropdownMenu` or a scrollable
  chip row with edge fade; `LinearProgressIndicator` while loading. **6/10**

**24 / 25 Aa sheet (Текст / Дополнительно)** — *Two tabs of settings in a sheet, half of them duplicated elsewhere.*
- Right: live preview, expressive sliders, font previews.
- Wrong: tabs inside a sheet; preview card + sliders + font carousel cut off ("Schehera") + translation switch +
  translation picker + "Текст и шрифт…" link to a *full screen with the same controls*. Advanced tab duplicates
  Settings (theme, keep screen on, highlight) and adds a legend of ayah icons.
- Target: one sheet, no tabs: Arabic size slider, translation size slider, font as a 3-option `SegmentedButton` or
  radio list, "Перевод" switch, "Только перевод" switch (owner #7), "Таджвид" switch. Everything else goes to
  Settings. No preview card — the page behind the sheet *is* the preview (use a partial-height sheet).
- **4/10**

**26 Text & font screen** — *Owner #1 is correct.*
- Wrong: the preview card is ~25 % of the screen and pins over content so controls slide under it (26-2/-3 show
  clipped sliders); quick-choice segmented truncates; three size controls (quick choice, app text, Arabic, translation)
  with "Сбросить" under each; font cards with 4-line descriptions.
- Target: delete this screen; the Aa sheet + Settings › Текст covers it. If kept: one compact preview line, radio list
  for size presets, slider for fine-tune, fonts as radio list with the sample on the trailing side.
- **3/10**

**27 "Ещё" sheet** — list of 6 actions in a card with tiles (G12); "Слушать" and "Проверьте себя" duplicate chips (G4).
Target: plain M3 `DropdownMenu` from ⋮ with: Перейти к аяту, Режим (Текст/Страницы/Перевод), Проверить себя, Статус
суры. **4/10**

**28 / 32 Go to ayah** — good: dropdown + number field + filled "Перейти". Make the surah field an M3
`ExposedDropdownMenuBox` with search. **7/10**

**31 Expanded player** — *A settings screen with a play button.*
- Wrong: a promo card with a 3D-ish illustration ("Повторяйте отрывок · Далее"), the Arabic text again, transport,
  reciter row, repeat segmented, pause chips, auto-next switch card with paragraph, echo chips with a paragraph, speed
  chips, sleep timer chips. 5 screens of scrolling.
- Target: Google-style now-playing sheet: surah + ayah, reciter as supporting text, `Slider` scrubber, transport
  (prev · play/pause FAB · next), then **one row of four icon buttons**: Скорость (opens menu 0.75–2×), Повтор
  (cycles off/ayah/passage), Таймер (menu), Чтец (sheet). Echo/pause/auto-next move to Settings › Звук.
- **3/10**

**101 Similar ayahs sheet** — clear, differences highlighted; CAPS overline; cards per result. Use list items with
dividers. **6/10**

### E. Mushaf (page mode)

**33 / 34 / 35 / 43 / 87 Mushaf** — *Faithful page, but the bottom is crowded.*
- Right: real page layout, inline ayah glyphs, current ayah tint, dark version is handsome.
- Wrong: top bar with three labelled actions (G7); floating player pill **and** a second bottom strip with −/1×/+,
  page number, expand (G11) — "1×" is zoom there; full-screen hint is a pill toast overlapping the first line.
- Target: top bar: back · title/subtitle · icons (play, ⋮). Pinch to zoom (no buttons), page number as a small centred
  label at the bottom margin, tap to toggle chrome, `Snackbar` at bottom for the first-time hint. Same mini player as
  everywhere. **6/10**

**36 Mushaf self-check** — blurred lines are a smart idea; bottom card with × and "Показать". Make it a
`BottomAppBar` with "Показать" + "Помню/Ошибся" after reveal, same as the lesson. **6/10**

### F. "Смыслы: аят за аятом" feed

**37 / 38 / 40 / 41 / 88 Feed** — *One ayah floating in a blank screen, with a fake navigation bar.*
- Right: very large readable translation, Arabic can be hidden (38-no-arabic), works in dark.
- Wrong: 60 % empty space; up/down chevrons are tiny, faint and at the right edge (owner #9); the bottom bar with four
  labelled icons (Слушать, Перевод вслух, Поделиться, В тексте) looks exactly like an M3 `NavigationBar` but performs
  actions — users will think they are tabs (owner #8); the only menu has two items; a long ayah (40) becomes a wall with
  no translation visible.
- Extra: the whole separate mode.
- Target: fold it into the reader as a third view, "Перевод": vertical list of ayahs, translation large, Arabic optional
  (switch in Aa), standard scrolling with a draggable fast-scroll thumb showing "2:255" while dragging (owner #9). Share
  and TTS go to the ayah sheet. **3/10**

**39 Feed picker** — sheet with back arrow inside a sheet and a search field; fine as a list but should be the same
picker as the reader's go-to. **5/10**

### G. Learn tab (Урок), khatm, plan, quiz

**44 / 100 / 99-fresh Lesson tab** — *A feed of unrelated cards.*
- Right: the main card states today's state and the next step clearly; "Начать урок" is the obvious primary.
- Wrong: below it: Plan card, Quiz card, a lone "Хатм" label with an icon that looks tappable but is a header, a khatm
  card with two buttons, a dismissible Friday card with a **filled** "Читать" (as strong as "Начать урок"), a "Как
  устроен урок" card. Up to 4 filled buttons on one screen. Mint pattern hero (G2). Scrolled top bar ghosting (G8).
- Target: this becomes the "Сегодня" home: one hero (today's lesson, filled button), then an M3 list section "Также
  сегодня" with plain `ListItem`s (Хатм: стр. 1–21, Пятница: Аль-Кахф, Повторение 1 мин), each with a trailing
  checkbox or chevron. Plan and quiz are list rows in the Learn section, not cards. Help link removed. **4/10**

**46 Khatm picker** — four stacked tonal buttons + one filled, plus a chip pair and a link. Target: radio list
(7 / 15 / 30 / 60 дней / своя дата), start-page `SegmentedButton`, one filled "Начать". **4/10**

**47 Khatm** — the day grid is good. Wrong: confirmation "Хатм начат" rendered as a pill at the **top** (M3 snackbar is
bottom), two buttons inside a card, "Изменить срок" tonal at the very bottom. Target: header progress (linear), today's
range as a list row with "Отметить прочитанным" checkbox, grid, overflow for "Изменить срок". **5/10**

**48 My plan** — *Too many control types: chips, list, wheel picker, segmented, slider, stepper, red button, sticky
save.*
- Wrong: iOS-style **wheel picker** for ayahs/day (not an Android pattern); explicit sticky "Сохранить" that is
  disabled and overlaps content (settings should apply instantly with Undo); a full-width **filled red** "Удалить план"
  (most prominent element for the rarest action).
- Target: sections as `ListItem`s: Что учу (opens picker), Порядок, Темп (stepper or slider with value), Повторение
  (slider), Прогноз (read-only line), Пауза (switch). Delete in ⋮ with a confirmation dialog. No save button. **3/10**

**49 Quiz** — *Focused and calm — the model for the rest.*
- Right: one task per screen, clear progress "2 из 5" + linear indicator, large tappable cards, one primary button.
- Wrong: intro paragraph + "Как это работает"; selected-state borders all look equal (49-q2-ordered). **7/10**

**50 Leave quiz dialog** — standard M3 dialog. **8/10**

### H. Progress

**51 Progress tab** — *A huge ring for 1 %.*
- Wrong: patterned hero ring dominates for a number that will stay small for months (demotivating); a "حفظ" label in
  gold inside; weekly bar chart with one bar; an empty-state card for "Трудные места"; an accordion "Карта Корана"; a
  report card. Owner #14 wants this off the tab bar — agree.
- Target: a pushed screen "Прогресс" from Home/Learn: headline numbers as three M3 stat rows (Выучено аятов, Дней
  подряд, Финиш плана), the 114-cell map, then rows "Трудные аяты", "Отчёт для устаза". **4/10**

**52 Quran map / juz list** — map is a good visual; legend contrast too low ("Учу" vs "Не начато" almost the same);
30 juz rows of "0 %" are noise — show only started juz. **5/10**

**53 Report sheet** — one primary + "Другие варианты": good. **7/10**

**65 Progress details** — year heatmap with ~6 dp cells is unreadable; a forecast list per surah. Cut to the forecast
list or remove. **3/10**

### I. Settings and sub-screens

**54 Settings (1–7)** — *Seven screens of rows; owner #2 is right.*
- Right: grouped, values shown trailing, switches are M3.
- Wrong: ~32 rows: reading, sound, OEM battery hint paragraph, 5 seasonal toggles, Hijri offset stepper, theme +
  palette + haptics + reduce motion, data, help (Features, lesson help, hints), privacy, sources, version, rate.
  Multicolour icon tiles (G12). A gear icon inside the Settings root top bar (what does it do?). Ghosting top bar
  (G8). Supporting text under most rows (G5).
- Target top level (M3 `ListItem`s, one-colour icons, no cards, no supporting text except values):
  1. Чтение (text size, font, translation, tajweed, keep screen on)
  2. Звук (reciter, auto-next, echo, background playback)
  3. Заучивание (plan, repetitions, reminders)
  4. Напоминания (daily time; "Особые дни" one row → screen, owner #2)
  5. Оформление (theme, palette)
  6. Данные (downloads, notes, backup)
  7. О приложении (privacy, sources, version, rate)
- **3/10**

**56 Downloads** — long but clear. Wrong: large title on a utility page; reciter row duplicated here; disabled tonal
"Удалить все загрузки" looks like a chip; 30 juz with icons. Target: storage summary row, "Только по Wi-Fi" switch,
sections Мой план / Джузы as list items with trailing download icon button (48 dp), destructive action in ⋮. **5/10**

**57 Notes (empty)** — nice calligraphic empty state. Remove "Как это работает"; tonal "Открыть Коран" is fine. **6/10**

**58 Backup sheet** — three clear rows with tinted icons. Use one-colour icons; otherwise OK. **6/10**

**59 Features** — *A catalogue of the app's features is proof the app has too many.* Remove the screen. **2/10**

**60 Difficult places (empty)** — × close + "Готово" tonal: two exits. Keep one. **5/10**

**61 / 62 / 63 / 64 Ramadan hub, Last ten nights, Khatm by prayers, Ramadan summary** — *Four screens that say "not
now".* Large titles, patterned "До Рамадана далеко" cards, explanation links, a city button, prayer chips truncated
("Мар…"), a summary that says "results will appear after Ramadan". Hide all of it off-season; in season, show one
"Рамадан" row on Home. **2/10**

**66 Language sheet** — cards with initials. Use radio list items. **5/10**

**67 Translation sheet** — radio list, source, "На устройстве": good, closest to M3. **7/10**

**68 Reciter** — sample play buttons are great; cards → list items with a leading play `FilledTonalIconButton`; the
full-height sheet's drag handle collides with the status bar. **6/10**

**69 Background sound** — sends the user to the system "App battery usage" list with no app selected; at least deep-link
to this app's page. **3/10** (flow, not visual)

**70 Reminder time** — custom time dialog with a stacked filled "Готово" + text "Отмена". Use the stock M3
`TimePicker` dialog (dial/keyboard toggle, "Отмена / ОК" text buttons right-aligned). **5/10**

**71 Privacy** — honest, readable. Large title, cards with tinted icons. Plain text with headings is enough. **6/10**

**72 Sources** — Wrong: shows developer detail ("scripts/build_mutashabihat.py", API hostnames) to end users. Keep
attribution and licences, drop internals. **4/10**

### J. Dark theme (80–88)

*The best-looking version of the app.* Deep green-black surfaces, mint primary, readable tajweed colours, the mushaf
cartouche works on black. Issues are the same structural ones (G1–G8); the patterned hero cards glow slightly and look
cheaper in dark; mint filled buttons with dark text are correct M3. Check contrast of "Выбрать суру" mint text on
`surfaceContainer` (looks ~4:1). **6/10**

### K. 200 % font (90–98)

*Not shippable for the target audience.* Settings rows break letter by letter (G10); hero overline "ПРОДОЛЖИТ/Ь";
nav labels "Прог…/Наст…" (use shorter labels or hide unselected labels at large scale — M3 allows label-only-selected);
reader subtitle clipped; top-bar labels collide. What works: onboarding and the lesson bottom bar re-flow (97 stacks
buttons), quick choice becomes a vertical list (93). Rule: any `ListItem` with a trailing value must move the value
under the headline when the headline would wrap more than twice. **2/10**

---

## Part 3. The 10 most important design moves for Android

1. **Cut the destinations to three plus settings.** Bottom `NavigationBar`: **Сегодня** (home), **Коран**, **Заучивание**.
   Settings opens from a top-bar icon on the home screen (as in Google apps); Progress is a pushed screen from
   Заучивание (owner #14). Remove Features (59), the Ramadan screens off-season (61–64), Progress details (65), the
   Text & font screen (26) and the feed as a separate mode (37).
2. **One place per setting.** Reader Aa sheet = display only (sizes, font, translation on/off, Arabic on/off,
   tajweed). Settings = everything else, 7 top-level rows with sub-screens (owner #2). Delete every duplicate listed in
   G4. Settings apply instantly; no "Сохранить".
3. **One player, everywhere.** A single docked mini player above the nav bar (surah · ayah · play/pause · close) and
   one now-playing sheet with scrubber, transport and four icon buttons (speed, repeat, timer, reciter). Remove every
   other "Слушать" button except "play from here" in the ayah sheet (owner #12).
4. **Replace cards with lists.** Rows are `ListItem`s on the surface; cards only for the one hero item per screen. No
   patterned or gradient containers, no multicolour icon tiles, no ornament dividers. Decoration lives only in content:
   surah calligraphy, basmala, empty-state calligraphy.
5. **One primary action per screen.** Exactly one filled button (or FAB) for the next step. Everything else is tonal
   at most, mostly text or icon buttons. Destructive actions go into overflow menus with a dialog.
6. **Rebuild the reader header and chrome.** Quiet surah header without frame or chips; small top bar with two icons
   (Aa, ⋮) and no labels; a third view "Перевод" with optional Arabic; a draggable fast-scroll thumb that shows
   "сура:аят" (owners #5–#9, #11).
7. **Make 200 % font a release gate.** Two-line `ListItem` re-flow for trailing values, no fixed-width chips, labels
   never ellipsize inside controls, nav labels short ("Сегодня / Коран / Учить"). Ayah numbers ≥ 14 sp, body text
   18 sp default.
8. **Simplify the lesson to one loop.** 3-segment progress bar instead of a text breadcrumb; listen → recall with tap to
   reveal; "Помню / Не помню" is the only grading; the grade sheet, the old-step intro and the summary forms go.
9. **Write less.** Delete every "Как это работает", "Где найти" and second line that restates the title. Section
   headers in sentence case. First-run tips as one dismissible snackbar or a tooltip, never a permanent block.
10. **Fix the app-bar system and stock components.** Opaque scrolled top bar (no ghosting), back only on pushed
    screens, × only on full-screen tasks, no gear inside Settings, no labelled top-bar icons; stock `TimePicker`,
    `Snackbar` at the bottom (with Undo), `ExposedDropdownMenu`, `SearchBar`, `SegmentedButton`, `FilterChip`.

---

## Part 4. Design language proposal ("Paper and ink")

Goal: the text is the interface. Chrome is neutral, quiet and stock; colour and ornament belong to the Quran text.
It maps 1:1 to native iOS components so both apps feel like the same product without either looking ported.

**Colour**
- One brand seed (the current deep green) → full M3 tonal palette (Material Theme Builder). Roles only, no
  hand-picked hexes in components. Light: neutral warm-white `surface`, no cream-on-cream; dark: as today.
- Gold is reserved for Quran ornaments (ayah markers, surah calligraphy) and never used for UI controls or text.
- Palettes (Лес / Песок / Океан) stay as alternative seeds, applied via the same roles. Optional "Цвета системы"
  (dynamic color) as a fourth palette for Android 12+.
- Semantic: `error` for "Не помню"/delete only; no extra red/orange/blue accents.

**Typography**
- UI: Roboto Flex (Android) / SF Pro (iOS) via M3 type roles. Default body 18 sp (Body Large +2) for this audience;
  titles Title Large; root titles Headline Small. Sentence case everywhere; no tracked caps.
- Arabic: one recommended mushaf font, 30–34 sp, line height ≈ 1.9; translation Body Large. Ayah number numerals 14–16 sp.

**Shape and space**
- M3 shape scale: list containers 16 dp, cards 12 dp, sheets 28 dp top, buttons full-round, chips 8 dp.
- 16 dp screen margins, 8 dp grid, list rows 56 dp (one line) / 72 dp (two lines), all targets ≥ 48 dp.
- Grouped lists may use the M3 Expressive "connected list" (rounded group, 2 dp gaps) — it reads like iOS inset grouped
  without copying iOS.

**Iconography**: Material Symbols Rounded, weight 400, filled when selected; one colour (onSurfaceVariant). iOS uses
the SF Symbol with the same meaning.

**Motion**: M3 standard easing and container transform for card → reader; no parallax, no springs on content; respect
"remove animations".

**Component map (Android ↔ iOS)**

| Need | Android (M3) | iOS (native) |
|---|---|---|
| Destinations | `NavigationBar`, 3 items | `TabView`, 3 tabs |
| Mini player | Docked bar above nav bar | `tabViewBottomAccessory` (iOS 26) / bar above tab bar |
| Root title | `TopAppBar` (or `LargeTopAppBar` consistently) | Large title navigation bar |
| Pushed screen | Small `TopAppBar` + back | Inline title + back |
| Full-screen task (lesson) | × close + `LinearProgressIndicator` | `fullScreenCover` + "Закрыть" + `ProgressView` |
| Options on a screen | `ModalBottomSheet` (partial) | `.sheet` with `.medium` detent |
| Overflow | `DropdownMenu` from ⋮ | `Menu` from ellipsis.circle |
| Lists / settings | `ListItem` (+ connected group) | `List` `.insetGrouped` |
| Single choice | `SegmentedButton` / radio `ListItem` | `Picker(.segmented)` / checkmark rows |
| Filters | `FilterChip` row | `Picker(.segmented)` or `Menu` |
| Toggle | `Switch` | `Toggle` |
| Values | `Slider` (expressive, with stops) | `Slider` |
| Search | `SearchBar` | `.searchable` |
| Confirmation / undo | `Snackbar` with action | Undo banner / `alert` |
| Time | `TimePicker` dialog | `DatePicker(.hourAndMinute)` |

**Rules that keep both platforms consistent**
1. Same information architecture, same names, same order of rows; different native chrome.
2. Same content components (ayah row, ayah marker, surah header, recall blur) drawn identically on both — that is the
   brand. Everything around them is stock for the platform.
3. One primary action per screen on both; same wording.
4. Every screen must pass at 200 % (Android) and AX5 Dynamic Type (iOS) before it ships.

---

## Score table

| Area | Screens | Score |
|---|---|---|
| Onboarding | 01–04 | 6 / 5 / 6 / 6 |
| Lesson flow | 05–15, 55 | 5 / 6 / 6 / 6 / 6 / 7 / 4 / 4 / 6 / 4 / 5 |
| Quran tab | 16–19, 99 | 3 / 6 / 5 / 5 |
| Reader | 20–32, 101 | 4 / 7 / 4 / 6 / 4 / 3 / 4 / 7 / 3 / 6 |
| Mushaf | 33–36, 43, 87 | 6 / 6 |
| Feed | 37–42 | 3 / 5 |
| Learn tab, khatm, plan, quiz | 44–50, 100 | 4 / 4 / 5 / 3 / 7 / 8 |
| Progress | 51–53, 65 | 4 / 5 / 7 / 3 |
| Settings and sub-screens | 54, 56–72 | 3 / 5 / 6 / 6 / 2 / 5 / 2 / 5 / 7 / 6 / 3 / 5 / 6 / 4 |
| Dark | 80–88 | 6 |
| 200 % font | 90–98 | 2 |
| **Overall** | | **4.5** |

## Defects to log regardless of the redesign

- G8 see-through scrolled top bars (44-2, 48-2, 51-2, 52, 54-x, 59-bottom).
- Truncated labels in controls (01, 12, 23, 24, 26, 46, 63) and chip row cut at screen edge (20).
- 200 % font: settings rows wrap letter by letter (94), "ПРОДОЛЖИТ/Ь" (90), reader subtitle clipped (91).
- Mushaf: "1×" zoom control under a mini player that shows "1×" speed (33/34).
- "Хатм начат" confirmation at the top of the screen (47).
- Sources screen exposes `scripts/build_mutashabihat.py` and API hostnames (72).
- Reciter sheet drag handle overlaps the status bar (68).
- Background-sound row opens the generic system battery list (69).
- Gear icon in the Settings root top bar with no clear purpose (54).
