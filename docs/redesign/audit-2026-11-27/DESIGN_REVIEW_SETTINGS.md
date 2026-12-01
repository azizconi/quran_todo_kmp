# Design review: Settings and its sub-screens (iOS, 2026-11-27)

Reviewer stance: senior iOS product designer, measured against Apple's own iOS 26 apps (Settings, Health, Books, Music) and the
Human Interface Guidelines. Audience reminder: many readers are older, many have weak eyesight, the UI languages are ru/tg/uz/tr.

Screens reviewed (full-res PNGs in the audit scratchpad): 100–104 (Settings scroll), 110–111 (Текст и шрифт), 112 (back button
bug), 123 (privacy), 124–125 (downloads), 126 (notes), 127 (backup sheet), 128 (language sheet), 129 (translation sheet), 130
(reciter sheet), 131 (redeem code), 140 (Settings dark), 141 (Text and font dark), 155 (Text and font AX5), 156 (Settings AX5).

Owner feedback addressed: #1 (preview too big), #2 (Settings too long), #3 (back button on a tab root), #15–#17 (too much,
not HIG, no mode-picking).

## Verdict in one paragraph

The owner is right. Settings is a 35-row, 12-section, five-screen scroll that puts every toggle and every explanation on the root.
Each row is a fraction too big, almost every row has a two-line grey explanation, every section header is a heavy black title
that competes with the rows, and the icon tiles alternate between only two colours (green and gold), so nothing guides the eye.
Sub-screens each invent their own layout: headers are uppercase grey on one screen and bold black on another, sheets come in three
different header styles, rows sit in cards on one screen and on the bare background on the next. Nothing is broken enough to crash,
but nothing looks *made by one hand*, and that is what reads as "looks very bad". The fix is not polish; it is structure: a short root
of 8 rows that each open a screen, plain native lists in every sub-screen, one header style, one sheet style, and far fewer words.

---

## Screen by screen

### 100–104 Settings root (light), 5 screens of scroll — **3/10**

1. **First impression.** A wall. Five full screens of rows; I lose track of where I am by the second screen. It looks like a
   developer's preferences panel, not like Apple Settings.
2. **Right.** Inset grouped cards with continuous corners; system toggles; current values on the right for Чтец, Язык and storage
   (0 КБ); a plain, honest privacy footer («Только на этом телефоне, ничего не отправляется»); tab bar is the iOS 26 floating glass bar.
3. **Wrong.**
   - *Length and flat structure.* 35 rows in 12 sections: Hifz+ (3), Чтение и звук (5), Напоминания (1), Сезонные напоминания (5),
     Календарь (1), Оформление (4 incl. palette), Данные (3), iCloud (3), Помощь (3), Конфиденциальность и источники (2),
     О приложении (2), plus the top group (3). Apple's rule for a root is: rows that *open* things, not rows that *are* things.
   - *Section headers.* Bold black ~22 pt titles («Чтение и звук», «Сезонные напоминания») nearly the size of the rows. They shout.
     A header should be secondary-label, smaller than the row text, and sit close to its card. Downloads (124) uses UPPERCASE grey
     headers instead: two header systems in one app.
   - *Descriptions under every toggle.* «Под арабским текстом каждого аята.», «Пока вы читаете или слушаете.», «Звук начинается, как
     только открывается сура.», «Лёгкая вибрация при нажатиях.». They double the height of every row and the label already says it.
     Apple uses a section footer, once, only when the label cannot carry the meaning.
   - *Long labels that wrap.* «Подсвечивать играющий аят», «Включать звук при открытии суры», «Синхронизация через iCloud»,
     «Рамадан: вечера и нечётные ночи» all wrap to two lines at default size. Labels must be 1–3 words.
   - *Icon tiles carry no meaning.* Only green and gold, alternating almost at random (Чтец gold, Показывать перевод green, Подсвечивать
     gold, Не гасить green). Five seasonal rows share the same calendar glyph. In Apple Settings the tile colour *is* the wayfinding.
   - *Hijri row* is a custom block: title «Поправка хиджры», then green «Поправка хиджры: 0» (the same words twice), a four-line
     explanation and a grey stepper. Belongs on a Reminders sub-screen as «Поправка даты — 0» with a stepper and one footer line.
   - *Palette picker* is three 80-pt half-moon circles with a gold dot inline in a list. Heavy, decorative and unlike any iOS
     control. The «Тема» value is a green menu with ⌃⌄ while every other value is grey with a chevron: two value styles.
   - *«Hifz+» section header above a row also called «Hifz+»*, then «Восстановить покупки» and «Ввести код» as root rows. Three
     purchase rows on a root is App-Store-admin territory; they belong inside the Hifz+ screen.
   - *iCloud rows* show a toggle that is visibly OFF and says «Доступно в Hifz+» in grey: is it disabled or tappable? Ambiguous.
   - *Help* (Возможности, Как устроен урок, Показать подсказки снова), *legal* (Политика, Источники) and *Версия* as a full row with
     an icon tile: seven rows of low-frequency content on the root.
   - *Collapsed title is centred and small with no glass background behind it* (100–104): row content scrolls under the title and
     is blurred but still visible through it; the title floats over text.
4. **Extra.** Haptics toggle, Reduce motion toggle (both should follow iOS), «Показать подсказки снова», «Возможности», «Версия» as a
   row, all toggle descriptions, «Ввести код», «Восстановить покупки», the duplicated footers.
5. **Should look like.** See the full tree below: one Hifz+ card, then 8 rows in three groups, each with a coloured tile, a 1–2 word
   label and its current value in grey, fitting on one screen with no scroll at default size.

### 112 Settings root with a back button — **1/10** (bug)

1. A tab root with a glass «‹» button and a large title. Wrong on sight: there is nowhere to go back to.
2. Large title «Настройки» itself is correct for a tab root.
3. The bug is not consistent: 100–104 and 128/140 show the root without the button, 112 and 127 show it. It appears after a
   sub-screen was opened and the tab was re-selected (the navigation stack is not reset, or the root is being pushed again on top
   of itself). A second Settings layer under the first means one tap on the button shows *the same screen*. Fix in navigation, not
   by hiding the button: re-selecting the tab pops to root; the root view never has `navigationBarBackButtonHidden` hacks.
4. The 56-pt glass circle is also bigger than the iOS 26 toolbar button (44 pt).
5. Root: large title, no leading button, nothing trailing. Re-tapping the tab pops to root and scrolls to top.

### 110–111 Текст и шрифт (light) — **3/10**

1. The sample block is pinned to the top and takes ~30 % of the screen at default size and ~45 % at AX5. Everything you adjust
   scrolls underneath it. It feels like a banner, not a preview.
2. Right: live preview is the right idea; real ayah (1:2) with translation; three real font samples (bismillah in each face);
   ± buttons beside sliders help motor-impaired users.
3. Wrong.
   - *Preview:* the label «Так выглядит текст приложения» is chrome; the cream card on grey background is a third surface colour; it
     is sticky, so it never gets out of the way; the hard edge where content slides under it (y≈870) looks like a rendering seam.
   - *Three overlapping size controls:* «Быстрый выбор» (Обычный / Крупный / Очень крупный), «Текст приложения» slider, «Арабский»
     slider, «Перевод» slider. Which wins? A person has to understand the model before using it, against owner rule #17.
   - *«Быстрый выбор»* is a custom segmented control of three mint pills; «Очень крупный» wraps to two lines at default size.
   - *«Текст приложения» slider* duplicates iOS Dynamic Type and then a footer explains how to do it in iOS Settings anyway.
   - *Slider value* as a bare green number («32», «18») above the track: the number means nothing to a reader. The knob is a white
     wide pill; ± buttons are 64 pt grey circles: larger than the slider they serve.
   - *Font picker:* three grey tiles with a bold green selection border and a check badge; «Scheherazade» touches the tile edges.
   - *Two «Сбросить» buttons*, one per section, in green text, each in its own padded row.
4. Extra: the preview caption, «Быстрый выбор», «Текст приложения» slider and its footer, the second reset.
5. Should look like: see the compact design below.

### 141 Текст и шрифт (dark) — **3/10**

Same structure. Specific to dark: the selected preset is a light mint pill with dark text, the unselected ones are dark green
pills: the inactive options are heavier than the background and the whole row looks like a toy. The preview card is near-black on
black; its edge almost disappears, which actually is better. Slider fill mint, fine.

### 155 Текст и шрифт (AX5) — **1/10**

The preview caption becomes three huge lines, the Arabic is cut off at the bottom of the sticky card, and the first control
(«Быстрый выбор») starts below the fold. At the size where this screen matters most it is unusable: you cannot see the preview and
the control together. The preview must have a fixed maximum height and scroll with the content; at accessibility sizes the
caption is removed and the sample shows one line that fades.

### 140 Settings (dark) — **4/10**

Clean black background and #1C1C1E cards are correct. But the icon tiles turn into **pastel tiles with dark glyphs** (light mint,
sand, salmon). Apple never inverts tiles in dark mode: tiles keep their saturated colour and the glyph stays white. Pastel tiles
glow on black and look like stickers. The selected tab is a bright mint that does not match the deep forest green used in light.
Toggle OFF track is fine. Same structural problems as light.

### 156 Settings (AX5) — **2/10**

The tile grows to ~80 pt and keeps its place to the left, leaving a narrow column so the subtitle breaks mid-word
(«Арабски / й 32 ·»). One row fills the screen. At accessibility sizes iOS lets the tile stay small (it is scaled with a cap) and
lets text use the full width; the value moves under the label. The value string «Арабский 32 · Перевод 18 · Текст: как в системе» is
far too long for a value at any size: show one word («Крупный»).

### 123 Конфиденциальность — **5/10**

1. A large title that fills the whole width, then a paragraph, then long rows of prose with tiles.
2. Honest content in plain words; «Без аккаунтов» first is the right lead.
3. The large title is so long it nearly clips at default size and will truncate in Uzbek/Tajik. Rows are not in a card (plain list on
   grey), unlike the root. Five API host names in body text («api.alquran.cloud, api.quran.com, cdn.islamic.network…») are noise
   for this audience. Lines are long and grey.
4. Extra: the intro sentence, the host list (move to the full policy).
5. Should look like Apple's «Privacy» summary pages: inline title «Конфиденциальность», 3–4 short rows of a bold 1-line claim and one
   line of secondary text, a «Полный текст» link row at the bottom. Host names only in the full policy.

### 124 Загрузки и хранилище — **3/10**

1. Messy. Mixed patterns on one screen.
2. Wi-Fi-only toggle; sizes on the right.
3. «Чтец — Меняется в настройках звука. — Аль-Афаси»: the value wrapped under the icon, an information row that looks tappable and
   tells you to go elsewhere. Rows sit on the bare background, no cards (root uses cards). Uppercase grey headers (root uses black
   bold). «Удалить все загрузки» is a disabled-looking grey pill with green text: a destructive action must be red text in its own
   row, and hidden when there is nothing to delete (0 КБ). «Очистить» is a mint pill inside a row. «Кэш прослушивания: До 1 ГБ; старые
   файлы удаляются первыми.» is engineer copy. «Свободно на телефоне 13,6 ГБ» is iOS's job.
4. Extra: Чтец row, Свободно на телефоне, the cache explanation, both custom pill buttons.
5. Should look like: inset grouped list. Group 1: «Только по Wi-Fi» toggle. Group 2 (header «На телефоне»): «Аудио — 0 КБ»,
   «Переводы — 1 из 5». Group 3: «Скачать» list (below). Last group: red «Удалить загрузки» (only if > 0), red «Очистить кэш — 1,2 МБ».

### 125 Downloads list (plan, juz) — **5/10**

Right: juz names in Arabic, sizes and surah ranges, a clear download glyph. Wrong: rows not in cards; the juz numbers are gold
outline circles while surah 114 is a scalloped rosette badge: two numbering motifs on one screen, and the rosette edges toward the
forbidden star family; the green download glyph is 32 pt but drawn as a thin ring; «Всё из моего плана» uses a filled green tile
while its children don't. Should be: one numbering style (plain number in secondary text or a simple circle), download as an
SF `arrow.down.circle` trailing button, progress ring replacing it while downloading.

### 126 Мои заметки — **4/10**

Large title, then a subtitle between two hairlines (custom), a search field, one note as a free-floating white card with a trash can
*outside* the card. iOS pattern: searchable list with swipe-to-delete and Edit in the ⋯ menu; no subtitle; no exposed trash. Notes
are content, not a setting: they belong next to bookmarks in the Quran tab (library), not inside Settings.

### 127 Резервная копия sheet — **4/10**

Three clear options with tiles; «Восстановить из файла» in red signals danger, good. But: the sheet's footer repeats the parent
footer word for word and says «…через iCloud ниже» while there is nothing below in the sheet; the sheet glass is so transparent
that the parent rows ghost through behind its title; «Отмена» as a glass pill on the left and the title off-centre. And Backup is
split across two places (this sheet and the iCloud section on the root). One Backup screen should hold iCloud sync, file copy and
restore.

### 128 Язык приложения sheet — **7/10**

The best screen in the group: native names, a checkmark, «Готово». Issues: rows are tall (≈100 pt); the sheet is full-height for
five items (use a medium detent or a pushed list); the parent behind shows the root without the back button, confirming the bug is
state-dependent.

### 129 Перевод sheet — **4/10**

Left-aligned large title with no close button (the reciter and language sheets have centred titles and «Готово»): third sheet
style. One row not in a card, the edition repeated twice («Центр «Руввод»» / «Центр перевода «Руввод»»), a «QuranEnc.com» source line,
a green «На устройстве» badge *and* a filled check: two green ticks with different meanings. «Другие языки» as a custom disclosure
row, then 70 % of the sheet empty. Should be a pushed list: section «Русский» with the editions (check on the selected, «Скачан» as
secondary text), section «Другие языки» with the languages as rows.

### 130 Чтец sheet — **5/10**

Right: a preview play button per reciter (excellent for choosing by ear); short tempo descriptions; grouping «Для заучивания» vs
«Муратталь». Wrong: **the second line of wrapped titles and subtitles is centred** («для заучивания», «аль-Минышави», «и плавно»), a
text-alignment bug that makes it look broken; al-Husary appears twice; the footer «Медленно, с паузами для повтора» repeats the row
subtitle; the selected check sits next to the play button, two trailing controls compete. Should be: leading play button, name
(1 line, truncates) and one-line description, trailing check only.

### 131 Ввести код → alert — **3/10**

Tapping «Ввести код» shows «Hifz+ — Покупки пока недоступны» (the simulator has no StoreKit, fine), but the design point stands:
offer codes on iOS must use the system redemption sheet (`offerCodeRedemption` / `presentOfferCodeRedeemSheet`), and the entry
point belongs inside the Hifz+ screen, not on the Settings root.

---

## The proposed Settings tree

Rules: the root has rows that open screens; each root row has a coloured tile and its current value; sub-screens are plain inset
grouped lists **without tiles** (as in Apple Settings sub-pages); no row has a description unless it is ambiguous, and then the
explanation goes into one section footer.

### Root «Настройки» (large title, no back button, one screen at default size)

| | Row | Tile (SF Symbol, colour) | Value shown |
|---|---|---|---|
| Card | **Hifz+** — one tall row, app-mark glyph, «Подключить» or «Активна до 12.2027» | gold `plus` on gold | — |
| Group 1 | Язык | `globe`, blue | Русский |
| | Текст и шрифт | `textformat.size`, orange | Крупный |
| | Оформление | `circle.lefthalf.filled`, graphite | Авто · Лес |
| Group 2 | Чтение и перевод | `book`, green | Руввод |
| | Звук | `waveform`, pink | Аль-Афаси |
| | Напоминания | `bell`, red | 20:00 / Выкл |
| Group 3 | Данные и iCloud | `icloud`, teal | iCloud вкл / Копия: вчера |
| | О приложении | `info`, grey | — |

Footer under the last group: «Quran Hifz 2.0.0» in secondary text (no Version row).

### Hifz+ (pushed)
- Status card (plan, renews on …) or the paywall when not subscribed.
- «Восстановить покупки». «Ввести код» (system redemption sheet). «Управлять подпиской» (system sheet) when subscribed.

### Язык (pushed list)
- English / Русский / O‘zbekcha / Тоҷикӣ / Türkçe, checkmark. Footer: «Язык перевода Корана выбирается в «Чтение и перевод».»

### Текст и шрифт (see compact design below)

### Оформление
- Тема: Авто / Светлая / Тёмная (inline checkmark rows or a segmented control).
- Цвет: three small swatches (28 pt circles, check on the selected) in one row, labels under: Лес, Песок, Океан.
- Deleted: Тактильный отклик (follow iOS System Haptics), Меньше анимаций (follow iOS Reduce Motion).

### Чтение и перевод
- Section «Перевод»: «Перевод — Руввод ›» (pushed edition list, see 129), «Показывать перевод» toggle, **«Показывать арабский»**
  toggle (owner #7: translation-only reading).
- Section «Во время чтения»: «Не гасить экран» toggle.

### Звук
- «Чтец — Аль-Афаси ›» (pushed list with preview buttons, see 130).
- «Подсвечивать аят» toggle, «Включать при открытии суры» toggle.
- Section «Загрузки»: «Только по Wi-Fi» toggle, «Скачать суры и джузы ›», «На телефоне — 0 КБ ›» (manage/delete).

### Напоминания
- «Урок» toggle + time row (appears when on). Footer: «Не приходит, если урок уже сделан.»
- «Особые дни ›» — one row opening a screen with the five toggles (Рамадан, Шаабан, Зуль-хиджа, Новый год хиджры, Пятница — аль-Кахф)
  and «Поправка даты — 0» stepper with one footer line. Root of Reminders thus has 2–3 rows.

### Данные и iCloud
- «Синхронизация iCloud» toggle (with a small «Hifz+» capsule when locked; tapping opens the paywall, never a disabled-looking toggle).
- «Сохранить копию в файл», «Отправить копию», «Восстановить из копии…» (red, confirmation alert).
- One footer: «Данные хранятся на этом iPhone и в вашем iCloud. У нас нет сервера.»

### О приложении
- «Оценить приложение», «Написать нам».
- «Конфиденциальность ›», «Источники ›».
- «Показать подсказки снова» as a plain button row at the bottom.
- Footer: version.

### Deleted or moved out of Settings
- Moved: **Мои заметки** → Quran tab (library, beside bookmarks); **Как устроен урок** → the lesson screen's ⓘ button;
  **Восстановить покупки / Ввести код** → Hifz+ screen; **Backup sheet and iCloud section** → one «Данные и iCloud» screen;
  **Hijri correction** and the five seasonal toggles → «Напоминания › Особые дни».
- Deleted: «Возможности» screen; «Тактильный отклик»; «Меньше анимаций»; «Версия» row; «Текст приложения» slider; «Быстрый выбор»;
  «Свободно на телефоне»; «Чтец» info row in Downloads; every toggle description; duplicated footers; the API host list on the
  privacy summary.

Result: 35 root rows → 8 (+ Hifz+ card); 12 sections → 4; five screens of scroll → one.

---

## «Текст и шрифт», compact design

Inset grouped list, inline title, no sticky elements.

1. **Preview card (scrolls with the page).** Height capped at ~140 pt at any text size. Background = the reading surface colour of
   the current theme (so it *is* the reader, not a third colour). Content: 1:2 in the chosen Arabic face and size, right-aligned, one
   line; the translation under it in the chosen size, max 2 lines with a fade. No caption. At AX sizes the card stays 140 pt and the
   text simply crops with a fade, so the slider below is always on screen.
2. **Section «Арабский».** A native `Slider` with a small «ا» at the leading end and a large «ا» at the trailing end (as iOS Display
   › Text Size). No number. Below it: «Шрифт — Madinah ›» opening a list of three rows, each row showing «بِسْمِ ٱللَّهِ» in its face
   with a trailing check.
3. **Section «Перевод».** Same slider with a small «А» and a large «А».
4. **Section footer:** «Размер текста приложения меняется в Настройках iPhone.» with a link row «Открыть настройки iPhone» only if the
   owner insists.
5. **One** «Сбросить» as a plain row at the bottom (or in the ⋯ menu).

The ± step buttons may stay for motor accessibility but as 44 pt borderless SF symbols (`minus`, `plus`) at the slider ends, not
64 pt grey discs. If the owner wants presets for older users, replace both sliders with one 3-segment native `Picker(.segmented)`
«Обычный / Крупный / Огромный» that sets Arabic and translation together, and hide the sliders under «Точная настройка» — but not both
models visible at once.

---

## The 10 most important design moves

1. **Fix the back button on the Settings tab**: re-selecting a tab pops to its root; the root view is never pushed onto itself.
2. **Root = 8 rows that open screens**, each with a tile, a 1–2 word label and a grey current value. No toggles on the root.
3. **No icons in sub-screens.** Tiles are for the root only, as in Apple Settings; sub-screens are plain native lists.
4. **One section header style**: sentence case, secondary label colour, footnote/subheadline weight, close to the card. Kill the
   22 pt bold black headers and the uppercase ones.
5. **Delete descriptions under rows.** Labels say it; when they cannot, one section footer.
6. **One sheet style and fewer sheets**: pushed screens for lists (language, translation, reciter); sheets only for short tasks, all
   with centred title and «Готово» (or ✕) in the same place, medium detent when content is short.
7. **Meaningful tile colours, saturated in both modes with white glyphs**: one distinct hue per root row; no pastel tiles in dark.
8. **Text and font becomes one short screen**: a non-sticky preview capped at ~140 pt, two native sliders, a font row, one reset.
9. **Design for AX sizes explicitly**: cap tile size, let labels take full width, move values under labels, never break words; test
   every Settings screen at AX3 and AX5 before shipping.
10. **Remove custom controls**: custom segmented pills, half-moon palette circles, in-row pill buttons, external trash icons,
    custom disclosure rows → native `Picker`, small swatches, red destructive rows, swipe-to-delete, `DisclosureGroup`/pushed lists.

---

## Design language proposal: «Quiet page»

- **Surfaces:** only two in Settings: system grouped background and system card. The cream «page» colour is reserved for Quran
  text (reader, preview) so it means «this is the Mushaf».
- **Colour:** one accent (forest green) for interactive tint only: toggles, links, checkmarks, selected tab. Gold is reserved for
  Quran-specific marks (ayah numbers) and Hifz+; never as a generic tile colour. Red only for destructive actions.
- **Type:** SF Pro with Dynamic Type everywhere; body for row labels, secondary label for values and footers; titles: large title
  on tab roots, inline title on pushed screens. Arabic in the chosen Quran face only inside content, never in chrome.
- **Shape:** system continuous corners; no extra borders, no shadows inside lists; glass only for system bars, toolbar buttons
  and sheets, never for content cards.
- **Icons:** SF Symbols only, one weight (regular), in tiles on roots, bare elsewhere. No star or rosette shapes; numbers in plain
  circles or as plain text.
- **Words:** labels of 1–3 words, values of 1–2 words, at most one footer line per section; no explanations of iOS itself.
- **Motion and haptics:** follow the system settings; no in-app switches for them.
