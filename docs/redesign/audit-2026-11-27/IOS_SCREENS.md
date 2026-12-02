# iOS screen audit (2026-11-27)

Build: `QH-DD/main` Debug, installed on the simulator "iPhone 17" (iOS 26, 402×874 pt), branch `redesign/android` at `d777ae9`.
Screenshots are full-resolution PNGs in
`/private/tmp/claude-501/-Users-azizjon-projects-quran-todo-kmp/21ea7fab-2f64-400c-b960-f2b97662f449/scratchpad/audit/ios/`.
Numbers in brackets such as [75] are screenshot file prefixes. "AX5" means system text size
`accessibility-extra-extra-extra-large`.

Read with: `OWNER_FEEDBACK_2026-11-27.md` (owner points #1–#17), `UX26_DESIGN_RULES.md` (rules §0–§7).

Severity:
- **P0**: broken or ugly at first sight.
- **P1**: confusing or not native.
- **P2**: polish.

---

## 1. Inventory

Verdicts:
- **keep**: the screen stays as it is, apart from its listed fixes.
- **simplify**: the screen stays, with less on it.
- **merge into X**: the content moves into screen X.
- **remove**: the screen goes.

| # | Screen | How it is reached | Purpose | Shots | Verdict and why |
|---|---|---|---|---|---|
| 1 | Onboarding: language | First launch | Pick the UI language | [01] | **simplify**: add the translation and the comfortable size on a live ayah (§5); the default is English on an English-locale phone, though the audience is ru/tg/uz/tr |
| 2 | Onboarding: «Что будем учить?» | Language → Start | Pick a plan source | [02] | **keep**: clear, concrete («Начнём с Ан-Нас · 6 аятов») |
| 3 | Onboarding: «Что уже знаете?» | → Далее | Mark known surahs | [03] | **keep**, but the filled primary «Пока ничего» is a negative choice in the prominent slot |
| 4 | Onboarding: «План готов» | → Пока ничего | Confirm the plan | [04] | **keep**; «5–10 минут в день» vs «≈5 мин» on the cards |
| 5 | Quran tab | Tab 1 | Continue reading, surah list, lesson shortcut, feed entry | [05][10][11][142][150] | **simplify**: 5 blocks before the list (search, lesson row, continue card, «Вы читали», feed block); the filter and the feed block go |
| 6 | Filter menu | Quran → «Фильтр: Все» | Все / Учу / Выучено | [12] | **merge into** the «Суры / Джузы» segmented control as a third segment «Учу», or remove (#4) |
| 7 | Surah row menu | Quran → row «⋯» | Status, listen, … | [13] | **keep** |
| 8 | Surah status sheet | Row menu → status | Учу / Выучено | [14] | **simplify**: custom segmented look-alike → native `Picker(.segmented)` or menu |
| 9 | Reader (Текст) | Quran → continue card or row | Read a surah | [20][21][22][157–159] | **simplify**: chip row (#11, #12), the translation is grey, no bookmark |
| 10 | Ayah sheet | Reader → tap ayah number | Ayah actions | [23][24] | **simplify**: 7 rows plus a filled «Знаю этот аят» |
| 11 | Aa sheet «Вид текста» | Reader → Aa | Sizes, font, translation, theme | [25][26] | **keep**, rename to the same name as Settings |
| 12 | Reader ⋯ menu | Reader → ⋯ | More actions | [27] | **keep**; holds the same actions as the chip row |
| 13 | Go to ayah sheet | Reader title ▾ / feed title ▾ | Jump to surah:ayah | [28][29] | **keep**, fix the disabled button |
| 14 | Player (expanded, full, settings) | Reader → «Слушать» / mini player | Audio | [30–33] | **simplify**: chain of 3 coach marks, too many modes (#17) |
| 15 | Mushaf (Страницы) | Reader → «Страницы» | Fixed 15-line page | [35–37] | **keep**; opened blank and then at 1.5× zoom; ayah actions only by long press |
| 16 | Tafsir | Ayah sheet → Тафсир | Commentary | [40] | **keep**; custom round buttons, source chips cut off |
| 17 | Feed «Смыслы: аят за аятом» | Quran → «Продолжить · …» | One ayah per screen with translation | [50–54][145][160] | **merge into** the reader as a «Только перевод» mode (#5–#8); P0 glyph bug |
| 18 | Wallpaper | Feed → Обои / ayah sheet | Lock-screen image | [60][61][161] | **keep** behind the ayah sheet; fix colours and AX5 |
| 19 | Lesson tab | Tab 2 | Today's lesson, plan, khatm | [70][143][151] | **keep**, tidy the layout |
| 20 | Lesson: Listen / Read / Recall | Lesson → «Начать урок» | The memorizing loop | [71–76][152] | **simplify**: P0 word breaks, no repeat counter (#13) |
| 21 | Lesson exit confirm | Lesson → X | Confirm leaving | [77][153] | **keep**, fix the anchor |
| 22 | «Мой план» | Lesson → Мой план | Plan editor | [78–80] | **simplify**: P0 overlap, abstract rule slider |
| 23 | Хатм | Lesson → Хатм | Whole-Quran reading plan | [81] | **keep**, fix truncation and duplicate copy |
| 24 | Drill «Трудные места» (empty) | Deep link / catalog | Practise hard places | [82] | **keep** with ContentUnavailableView and a way to the lesson |
| 25 | Quiz (empty) | Deep link / catalog | Test | [83] | **merge into** the drill: same empty state, one name |
| 26 | Ramadan (off-season) | Lesson / catalog | Seasonal hub | [84] | **simplify**: «через N дней», no duplicate headline |
| 27 | Paywall | Locked items | Hifz+ | [85][90] | **keep**; the headline must match the feature tapped |
| 28 | Хатм по намазам | Ramadan → card | Prayer-split khatm | [86][87] | **merge into** Ramadan as one card; intro sheet tells you to go where you are |
| 29 | Последние десять ночей | Ramadan → card / deep link | Last ten nights | [88] | **merge into** Ramadan; the deep link bypasses the paywall the card shows |
| 30 | Итоги Рамадана | Deep link | Season summary | [89] | **merge into** Progress during Ramadan; bare text now |
| 31 | Таравих | Deep link / catalog | Tarawih log | [91–93] | **merge into** Ramadan, show only in season |
| 32 | Progress tab | Tab 3 | Progress ring | [95][144][154] | **remove as a tab** (#14): a row on the Lesson tab opens it |
| 33 | Analytics «Подробно» | Deep link only | Forecast, heatmap, hard places | [96][97] | **merge into** Progress; glossary break «Забыл / Трудно» |
| 34 | Settings root | Tab 4 | 12 sections, 35 rows | [100–104][140][156] | **simplify** to about 10 rows (#2) |
| 35 | Текст и шрифт | Settings → row 1 | Sizes and fonts | [110][111][141][155] | **simplify** (#1) |
| 36 | Settings stacked twice (bug) | What's new / Возможности / notifications → link | n/a | [112] | **fix** (#3) |
| 37 | Возможности catalog | Settings → Возможности | 33 features with search | [120] | **simplify** to a help page; the catalog is a symptom of #15 |
| 38 | Feature detail sheet | Catalog → row | Explains one feature | [121] | **simplify**: medium detent clips «Где найти» and the open button |
| 39 | Источники | Settings → Источники | Credits | [122] | **keep**, translate the English developer text |
| 40 | Политика конфиденциальности | Settings | Privacy | [123] | **keep** |
| 41 | Загрузки и хранилище | Settings | Offline audio | [124][125] | **simplify**: dead «Чтец» row, «Кэш прослушивания» |
| 42 | Мои заметки | Settings → Данные | Notes list | [126] | **keep**, but also reachable from the reader; native search and swipe |
| 43 | Резервная копия sheet | Settings → Данные | Export / import | [127] | **keep**, fix wording |
| 44 | Язык приложения sheet | Settings → Язык | UI language | [128] | **keep** |
| 45 | Перевод sheet | Settings → Перевод смыслов | Translation edition | [129] | **keep**, add «Готово»; title differs from the row |
| 46 | Чтец sheet | Settings → Чтец | Reciter with preview | [130] | **keep**, fix centred wrapped text and the duplicate al-Husary |
| 47 | Ввести код | Settings → Hifz+ | Offer code | [131] | **remove** from the root; move inside the Hifz+ screen |

---

## 2. Issues per screen

### Cross-cutting (affect many screens)

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| **P0** | **Icons on filled buttons are black (light) or white on mint (dark)**, while the text is white or dark. Seen on: «Начать урок» [70][143][151]; «Показать» eye in Recall [75]; «Сохранить ночь» and «Слушать · Hifz+» [92]; «Изменить порядок» [79]; «Сохранить в Фото» [60]; «Слушать» headphones on the continue card [05][10]. | `QhButton` (`DesignSystem/Components/Buttons.swift`) colours only the `Text` (`color: { _ in onSolid ?? tint }`); the `Image` inherits the label colour. In dark mode white on #5BCFA5 is about 1.8:1, below the 3:1 rule in §6. This is owner #10. | Put `.foregroundStyle(onSolid ?? tint)` on the whole label `HStack`, or build the label as `Label(title, systemImage:)` inside `.buttonStyle(.borderedProminent)` and let the system colour it. Check every `QhButton` call site after the change. |
| **P0** | **Words break in the middle at AX5, and in the Recall dock at the default size.** Default size: «Подск/азка», «Послу/шать», «Прочи/тать…», «Пок/аза/ть» [75]. AX5: «ПРОД/ОЛЖИ/ТЬ», «Аль Имр/ан» [150]; «Арабски/й» [156]; «Мединс/кая» [158]; «Слуша/ть», «Перево/д» [160]; «Со/х…», «По/д…» [161]; «невыполненн/ого» [153]. | HIG Typography: at accessibility sizes content must reflow; a word must never break mid-word. The cause is fixed-width columns (HStack of 4 equal buttons, icon tile + text, 2×2 grid). | At `dynamicTypeSize.isAccessibilitySize`, switch `HStack` → `VStack` (`ViewThatFits` or `AnyLayout`), make toolbars icon-above-text in one row with a menu for overflow, and move icon tiles above the text. Remove `lineLimit(1)` and `minimumScaleFactor` from button labels. |
| **P1** | **The dark theme is pure black** (#000) on Quran, Lesson, Progress, Settings, «Текст и шрифт» [140–144]. | Rule §6: "near-black grey, never pure black". | Use `Color(.systemGroupedBackground)` / `secondarySystemBackground` in dark, or the palette's near-black (#121212–#1C1C1E). |
| **P1** | **Large title is inconsistent.** Quran, Lesson and Progress have large titles; Settings uses an inline «Настройки» even at the top [100]. Quran at AX5 falls back to inline [150]. | HIG: tab roots use the same title style. | `.navigationTitle` + `.navigationBarTitleDisplayMode(.large)` on all four roots. |
| **P1** | **Several "close" styles**: glass X circle (reader, lesson, feed), grey X (wallpaper [161]), text «Закрыть» (tarawih [92]), «Готово» (drill [82], language [128]), «Назад» (quiz [83]), nothing (translation sheet [129]). | HIG: one pattern per presentation type. Rule §1: medium sheets have «Отменить» / «Готово». | Full-screen covers: toolbar `xmark` in `.cancellationAction`. Sheets: «Готово» in `.confirmationAction`. Remove the extra «Готово» buttons in empty states. |
| **P1** | **«Hifz+» everywhere as a label, title and verb** («Hifz+» button [87], «Перевод вслух / Hifz+» [50][160], «Слушать · Hifz+» [92]). | A brand word is not a verb; older users do not know what it means. | Button: «Подключить Hifz+» or the feature verb with a small lock glyph. Show «Hifz+» once per card. |
| **P1** | **Intro sheets explain how to reach the screen you are already on** («1. Откройте раздел «Рамадан». 2. Нажмите «Хатм по намазам»» [86]; tarawih [91]). The «Понятно» button is clipped at the bottom [91]. | Rule §5: the intro sheet is skippable help, not navigation. | Generate the intro content from what the screen does, not from catalog "where to find" text. Use the `.medium, .large` detents so the button is never clipped. |
| **P2** | **Three number-badge styles**: scalloped circle (surah list, onboarding [03]), juz circle (downloads [125]), plain circle with the ayah number (feed, reader). | Consistency. | One `NumberBadge` view. |
| **P2** | Surah name spelling: «Аль Имран» (no hyphen) [142][157] next to «Аль-Бакара». | Glossary consistency. | Fix the name table: «Аль Имран» → «Али Имран» (or the glossary form) everywhere. |

### Onboarding [01–05]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P1 | The language defaults to English on an English-locale phone; the list is custom cards with «Ру / En / Тҷ» tiles. | The audience is ru/tg/uz/tr. iOS has per-app language in system Settings. | Pre-select by `Locale.preferredLanguages` among the 5 languages, falling back to Russian. Use a plain inset list with a checkmark. |
| P1 | There is no choice of translation and no size choice on a live ayah. | Rule §5: first run is "language and translation, plus a comfortable size chosen on a live ayah". | Add one screen: an ayah with its translation and three size buttons («Обычный / Крупный / Очень крупный»), with the translation edition under it. |
| P1 | After onboarding the home card says «Начните с Аль-Фатихи» [05] while the plan starts with Ан-Нас [04] and the lesson row says «Урок дня». | Two different starting points on the first screen. | When there is no reading history, the continue card shows the first lesson range, or hides. |
| P2 | «Что уже знаете?» has «Пока ничего» as the filled primary [03]. | One prominent action, named by the action. | «Далее» as primary; «Пока ничего» is implicit when nothing is marked. |

### Quran tab [05][10–14][142][150]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P1 | «Фильтр: Все» toolbar menu (#4). «Все» matches nothing on the screen; the menu has Все / Учу / Выучено [12]. | Rule §1: app-specific toolbar items need a clear label; the label shows state, not an action. | Remove it from the toolbar. Add «Учу» as a third segment beside «Суры / Джузы», or a section «Учу сейчас» at the top of the list. |
| P1 | Five stacked blocks before the surah list: search, «Урок дня» row, continue card, «Вы читали» chips, feed block with two buttons [10][11]. On a fresh install there is a second «Начать · Аль-Фатиха» button [05]. | HIG: one primary task per screen. Reading is the primary task here. | Keep search + continue card + list. The lesson row lives on the Lesson tab. «Вы читали» becomes the continue card's subtitle. The feed block goes (see #5). |
| P0 | AX5: the «ПРОДОЛЖИТЬ» caption breaks into three lines, «Аль Имран» breaks mid-word, the Arabic name is clipped to «آل», the search placeholder is cut [150]. | §6: no truncation at large sizes. | At accessibility sizes, stack the Arabic name under the Latin name; use sentence case for the caption (all caps with tracking also hurts low-vision readers). |
| P1 | The continue card's «Слушать» is a full-width tonal button with a black icon inside a decorative card [10]. | Duplicates the reader's player (#12). | Make the whole card one tap target «Продолжить · Али Имран 3:1»; drop the inner button or reduce it to a trailing `play.fill` icon button with a label. |
| P2 | All-caps «ВЫ ЧИТАЛИ», «ПРОДОЛЖИТЬ». | Caps are harder to read for older users. | Sentence case `.headline`. |

### Reader [20–22][27][157–159]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P1 | The chip row under the header («Слушать», «Следить за чтением», «Проверьте себя», «Страницы», …) is cut off at the right edge; it repeats the ⋯ menu (#11). | Rule §1 allows a labelled action strip, but it must fit and not duplicate. | Two actions in the content: «Страницы / Текст» as a segmented control, and «Проверьте себя». Everything else goes in ⋯ with labels. |
| P1 | «Слушать» appears 3 times: the chip, the player panel, and the continue card before (#12). | One control, one behaviour. | Only the bottom player (`tabViewBottomAccessory` / mini player) starts audio. Remove the chip. |
| P0 | AX5: the header (surah meaning, «Мединская · 200 аятов») has no side margin and breaks mid-word; the status chip shows «Не…»; the bottom player panel is fixed, takes about 35% of the height and is clipped left and right (the ayah badge «1» and the next button are cut) [157][158]. | §6. | At accessibility sizes, collapse the player to a single row (play/pause + «1/200»), with the rest behind a tap; give the header `.padding(.horizontal)`; let the chip wrap. |
| P1 | The translation is grey (secondary) [22]. | §6: text must be readable; older readers read the translation more than the Arabic. | `.primary` colour for the translation, `.secondary` only for the ayah number. |
| P1 | No bookmark action visible. | Rule §1 empty state text even mentions bookmarks. | «Закладка» in the ayah sheet and a list in the Quran tab. |
| P2 | The «Aa» sheet title «Вид текста» differs from Settings «Текст и шрифт» [25]. | One name per concept. | «Текст и шрифт» everywhere. |

### Ayah sheet [23][24]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P1 | 7 rows plus a filled «Знаю этот аят» button. | One prominent action; the most common task here is listen/copy/share. | Top row of three system tonal buttons: Слушать · Копировать · Поделиться. Then a short list: Тафсир, Заметка, Закладка, Обои. Status goes to the surah level. |

### Go-to sheet [28][29]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P1 | The disabled confirm button is invisible in light and solid black in dark. | HIG: disabled controls use the system dimmed style. | Use `.borderedProminent` with `.disabled()`; do not style the disabled state by hand. |

### Player [30–33]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P1 | A chain of 3 coach marks on first open [30]. | Rule §5: no chains of coach marks. | At most one TipKit tip, on the repeat control. |
| P1 | Many modes (repeat counts, ayah/translation sequence, speed, range, reciter) on one screen [32][33] (#17). | The person should not choose modes. | Default: play from here to the end. One «Повтор» control with «Повтор 3 из 10» visible. The rest in a «Настройки прослушивания» sheet. |

### Mushaf [35–37]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P0 | It opened blank, then at 1.5× zoom with the page clipped [35]. | First impression of the page view. | Open at 1× (fit width); remember zoom per session only. |
| P1 | Ayah actions only by long press; unlabelled icons in the bar [37]. | Rule §0.3 and §3: a long press is only a shortcut. | Tap an ayah to open the same ayah sheet as in «Текст». Label the bar icons. |

### Tafsir [40]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P1 | Custom circle prev/next buttons; source chips cut off. | HIG: use toolbar buttons; chips must fit or be a menu. | Toolbar «‹ Предыдущий / Следующий ›» or a `Menu` for the source. |

### Feed «Смыслы: аят за аятом» [50–54][145][160]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| **P0** | **Dotted circles inside the Arabic** (U+06DF small high rounded zero rendered as a missing glyph) in light and dark [53][145]. | Quran text is shown wrong. `FeedScreen.swift:394` does not pass the text through `QuranGlyphs.prepare`; only `WallpaperCard` and `ReadingWidgetWriter` use it. | Apply `QuranGlyphs.prepare` in every place that renders Arabic with the Madinah font, or do it once in the data layer. Add a check that greps for U+06DF in rendered text. |
| P0 | AX5: the bottom bar becomes a 2×2 grid covering about 60% of the screen, the translation of the ayah is not visible at all, and labels break mid-word [160]. | §6. | See the #8 answer: a single «Слушать» button and a ⋯ menu. |
| P1 | A hidden tap on the screen toggles the Arabic (`FeedScreen.swift:388` `onTapGesture`). | Rule §0.3: no hidden gestures. | A visible «Арабский текст» toggle in ⋯ and in the Aa sheet (#7). |
| P1 | «В тексте» opens the reader at ayah 1 instead of the current ayah [54]. | Losing the place (§7). | Pass the ayah to `openReader`. |
| P1 | The vertical paging with up/down arrows is the only navigation; there is no position indicator (#9). | | See #5 and #9. |

### Wallpaper [60][61][161]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P0 | The «Сохранить в Фото» download icon is black on green (#10) [60]. | Cross-cutting icon bug. | See cross-cutting fix. |
| P0 | AX5: buttons read «Со/х…» and «По/д…», style names «Бу…», «Изу…», «Тол…», the ayah row «Аль-…»; thumbnails overlap the big preview [161]. | §6. | Stack the two buttons vertically at accessibility sizes; put style names under thumbnails with two lines allowed; shrink the preview. |
| P1 | The ayah can be chosen, but the row «Аят · 1:2 · Аль-Фатиха ›» does not say so (#10) [61]. | A link must say what it does. | «Выбрать аят: Аль-Фатиха 1:2». |
| P1 | The wallpaper translation is tiny, all caps, one line with `minimumScaleFactor` (`WallpaperScreen.swift:131`) [60]. | §6: no `lineLimit(1)` / `minimumScaleFactor` on reading text. | Sentence case, up to 3 lines, a fixed readable size. |
| P1 | The default style «Тьма» is pure black. Tapping a locked style opens the paywall headed with the voice feature [90]. | Paywall context must match. | Default to the cream style; open the paywall on the «Стили обоев» page. |

### Lesson tab [70][143][151]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P0 | Black play icon on the green «Начать урок» (white on mint in dark) [70][143]. | Cross-cutting. | |
| P1 | Layout: a lesson card, a «Мой план» card, then a bare «Хатм» row outside any card, then a «Как устроен урок» card [70]. | HIG lists: rows of one kind belong in one inset group. | One inset group under the lesson card: «Мой план», «Хатм», «Прогресс» (see #14). Move «Как устроен урок» into the lesson ⋯ menu only. |
| P1 | Only «Новое» shows; no «Недавнее / Старое» rows even as "not yet" (fresh plan). | Rule §2: all three blocks visible. | Show the three blocks with a muted «пока нет» line when empty. |

### Lesson session [71–77][152][153]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| **P0** | **Recall dock at the default size**: four equal buttons break words mid-word («Подск/азка», «Послу/шать», «Прочи/тать…», «Пок/аза/ть») [75]. | Breaks at the default size, not only at AX5. | Two rows: the primary «Показать текст» full width; «Подсказка», «Послушать», «Прочитать» as a row of three icon-above-text buttons, or behind a «Помощь» menu. |
| P1 | No visible «Повтор N из M» during Listen [71]. | Rule §2. | Show «Повтор 2 из 3 · аят 4» above the play button. |
| P1 | The step row «Слушать › Читать › Вспомнить» is also in the title menu [72]; jumping to Read via the menu marks Listen as done ✓ [73]. | Duplicate navigation; a skip is not a completion. | Keep the visible row, remove the title menu. A skipped step stays unmarked. |
| P1 | Two filled buttons in the Listen dock (▶ and «Дальше») [71]. | §1: one tinted action per screen. | ▶ prominent; «Дальше» bordered. |
| P1 | Recall reveal: the subtitle still says «текст скрыт» after reveal; no peek counter [76]. | Rule §2: peeking is counted. | Subtitle «Подсмотрели 1 раз»; update the state text. |
| P1 | The «1 бесплатная проверка в день» note appears in the dock [75]. | Rule §2: state the limit before starting, once. | Show it on the voice-check button only. |
| P1 | The exit confirmation is a popover whose arrow points at the middle or bottom of the screen, not at the X [77][153]. AX5: «невыполненн/ого» [153]. There is no «Остаться» button. | HIG: a confirmation from a toolbar button is a `confirmationDialog` anchored to it, with a cancel. | `.confirmationDialog(..., titleVisibility: .visible)` attached to the X button, with «Выйти» (destructive) and «Продолжить урок» (cancel). |
| P2 | AX5: the title «Новое / Шаг 1 из 1» does not scale [152]. | §6. | Use text styles, not fixed sizes, in the principal toolbar item. |

### «Мой план» [78–80]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| **P0** | The floating glass «Сохранить» covers the red «Удалить план» button at the bottom [79]. | Overlap at first sight; risk of a wrong tap on a destructive action. | Move «Сохранить» to the toolbar (`.confirmationAction`), or add bottom content inset equal to the button height. |
| P1 | The «Повторять всё выученное за 7 дней» rule with a slider [80]. | Rule §2: no abstract rules; rule §7: do not hide lesson behaviour in settings. | Remove the slider; the app spreads review by itself. |
| P1 | The chips mix "what" and "order" (Джуз Амма / Джуз Таборак / С начала / Свои суры); lowercase label «что учу» [78]. | Clarity. | Section «Что учу» with a menu picker; order is a separate «Порядок» row. |
| P1 | A wheel picker for «Аятов в день / Закончить к дате» [78]. | HIG: inline wheels are for dates; for a count use a stepper as onboarding does [04]. | Stepper «Аятов в день: 5» and a `DatePicker(.compact)` for the end date. |
| P2 | «Показать все (37)» sits behind the tab bar; «Изменить порядок» has a black pencil [79]. | | Content inset; cross-cutting icon fix. |

### Хатм [81]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P1 | Chips truncated «С первой стран…» / «С текущей страни…». | §6. | Segmented control with short labels «С начала» / «С текущей». |
| P1 | Four big buttons 7/15/30/60 days plus «Выбрать дату окончания»; the description repeats twice; the ⋯ menu holds only «Как это работает». | Too much for one choice. | A `Picker` (menu) «За сколько дней: 30», one sentence of description, «Как это работает» as a toolbar `info` item or plain link. |

### Drill, quiz [82][83]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P1 | Two different empty states: «Пока нет трудных мест» with «Готово», and «Пока рано для теста» with «Назад». Neither offers a way to the lesson. | Rule §1: empty states teach and offer a button. | `ContentUnavailableView` with one action «Начать урок». One screen «Проверьте себя» instead of two. |

### Ramadan family [84–93]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P1 | Off-season: «До Рамадана далеко» and «Рамадан ещё далеко» on one screen; no «через N дней» [84]. | Rule §5. | One line «Рамадан начнётся через 98 дней» and what can be prepared now («Начать хатм»). |
| P1 | Cards «Последние десять ночей» and «Хатм по намазам» have no chevron but are tappable; tapping «ночи» opens the paywall headed «Читайте наизусть — приложение слушает» [85]. | Affordance; context mismatch. | Chevron rows; paywall page for the tapped feature. |
| P1 | The deep link `quranhifz://nights` opens the nights screen, bypassing the paywall that the card shows [88]. | Inconsistent gating. | Gate in the router, not only in the card. |
| P1 | Nights large title truncated «Последние десять н…» at the default size; the description is duplicated [88]. | §6. | `.inline` title or a shorter title «Десять ночей». |
| P1 | «Итоги Рамадана» is a bare paragraph with misaligned left edges [89]. | Rule §1. | `ContentUnavailableView` «Итоги появятся после Рамадана». |
| P1 | Tarawih: available off-season with no seasonal state; text «Закрыть»; two filled buttons; black icons [91–93]. | | Show it inside Ramadan only, in season. |

### Progress tab [95][144][154] and analytics [96][97]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P1 | The tab shows one empty card «0%» with حفظ, the text «Здесь появится ваш прогресс» and a filled «Мой план» (a noun, and a duplicate of the Lesson tab). Nothing for a reader (#14). | A tab must have a job. | See #14. |
| P1 | Analytics is reachable only by deep link; uses «Забыл / Трудно» while the lesson uses «Помню / Ошибся» [96]. | Glossary §4. | Merge into the Progress screen; use «Ошибся». |
| P2 | Tiny heatmap; the highlighted forecast row's tint does not fit the rounded card [97]. | | Larger cells, clip the highlight to the card shape. |

### Settings root [100–104][140][156]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P1 | 12 sections, 35 rows, about 6 screens of scrolling (#2). The Hifz+ commerce group is second from the top. | HIG Settings: short, grouped, most used first. | See #2 for the proposed list. |
| P1 | Duplicates: «Тема», «Не гасить экран», «Показывать перевод» are also in the Aa sheet; «Как устроен урок» is in three places. | One place per setting, a link from the other. | Keep reading options in the Aa sheet; Settings links to it. |
| P1 | «Синхронизация через iCloud» is a toggle that looks enabled but says «Доступно в Hifz+» [103]. | A control must not look usable when it is not. | Row with a lock and «Hifz+ ›» that opens the paywall. |
| P1 | «Показать подсказки снова» has a chevron but runs an action and shows a toast [104]. | A chevron means navigation. | A plain button row without a chevron. |
| P1 | «Поправка хиджры» repeats in its own value «Поправка хиджры: 0» [102]. | | Stepper with the value only. |
| P0 | AX5: the 78 pt icon tile squeezes the text into a narrow column; «Арабски/й» breaks mid-word [156]. | §6. | At accessibility sizes, hide the icon tiles or put them above the text. |
| P2 | Mixed icon tile colours (brown, green, ochre) with no meaning. | HIG Settings icons use colour by category. | One tint, or system colours by group. |

### «Текст и шрифт» [110][111][141][155]

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| P1 | The sticky preview card takes about 170 pt; with the title the top region is a third of the screen (#1) [110]. AX5: it takes 45% and the Arabic line is clipped so only its diacritics show [155]. Dark: the preview sits on a different grey band with a hard seam [141]. | | See #1. |
| P1 | Four ways to change size on one screen: «Быстрый выбор» tiles, «Текст приложения» slider, Arabic slider, Translation slider; plus two «Сбросить» buttons [110][111]. | Too many controls. | See #1. |
| P1 | The «Быстрый выбор» tiles are custom; «Очень крупный» wraps; dark mode inverts the selected style (mint fill with dark text next to dark-green tiles) [141]. | HIG: a single choice of three is `Picker(.segmented)`. | Segmented control «Обычный / Крупный / Очень крупный», or remove (see #1). |
| P2 | Font cards: «Scheherazade» touches the card edges [111]. | | Padding, or a menu picker «Шрифт: Амири». |

### Settings stacked twice [112] (owner #3)

| Sev | Issue | Reason | Fix |
|---|---|---|---|
| **P0** | The Settings tab shows a back button over a second copy of Settings. Reproduced from the What's new «Возможности» link and from `FeaturesScreen` links. While stacked, the pushed copy showed «Показывать перевод» on while the root showed it off (observed once, not verified). | `App/Router.swift` pushes `.settings` on top of the Settings tab root: `case .settingsText: openStack([.settings, .textSize], in: .settings)`, the same for `.features`, `.downloads`, `.about`, `.sources`, `.notes`. | Drop `.settings` from these arrays: `openStack([.textSize], in: .settings)`. Add a unit test: no Settings deep link produces a path that starts with `.settings`. |

### Other Settings screens [120–131]

| Sev | Screen | Issue | Fix |
|---|---|---|---|
| P1 | Возможности [120][121] | 33 entries in sections with search; the medium detail sheet clips «Где найти» and the open button. The catalog itself shows #15: features that need a catalog to be found. | Keep as «Справка» with 6–8 topics. Detail sheet detents `.medium, .large`, button pinned to the bottom. |
| P1 | Источники [122] | English developer text in the Russian UI («Similar verses: computed by the app…», «bundled with the app, unchanged», «scripts/build_mutashabihat.py»); very light grey text. | Translate; remove file names; `.secondary`, not tertiary, text. |
| P1 | Загрузки [124][125] | The «Чтец» row is a dead end and its value sits under the icon; «Кэш прослушивания» is jargon; icon-only download buttons; a third number-badge style. | Reciter row opens the reciter sheet; «Уже прослушанное»; buttons «Скачать» with text. |
| P1 | Мои заметки [126] | Custom search field; a description between double dividers; a trash icon outside the card instead of swipe; reachable only from Settings. | `.searchable`, `.swipeActions` delete with undo, entry from the reader ⋯ and the ayah sheet. |
| P2 | Резервная копия [127] | «Отмена» (rules say «Отменить»); the footnote is copied from Settings and says «ниже» about iCloud, which is not in this sheet. | Fix the words. |
| P1 | Перевод sheet [129] | Titled «Перевод», while the row says «Перевод смыслов»; no «Готово»; 70% of the large sheet is empty; «Другие языки» is a custom disclosure. | Medium detent, «Готово», title «Перевод смыслов», `DisclosureGroup`. |
| P1 | Чтец sheet [130] | Wrapped names and descriptions are centre-aligned («для заучивания» in the middle); al-Husary appears twice (teacher and murattal) without a clear difference; the section footer repeats the row subtitle. | `.multilineTextAlignment(.leading)`; one row per reciter with a «Учитель» badge; drop the footer. |
| P2 | Ввести код [131] | In the simulator: alert «Покупки пока недоступны». The row is in the root list. | Move to the Hifz+ screen. |

---

## 3. Answers to owner points #1–#14

**#1 «Текст и шрифт»: the preview takes too much space.** Confirmed: about 170 pt sticky at the default size, 45% of the screen at AX5 with the Arabic clipped [110][155]. The screen also has four size controls and two reset buttons.
Proposal:
- Remove the sticky preview.
- Show live text inside each section: under the Arabic slider, one line of Arabic at the chosen size; under the translation slider, one line of translation.
- Remove «Быстрый выбор». Its job is done by the two sliders, which must be visible at once (rule §3).
- Replace the «Текст приложения» slider with one sentence and a button «Открыть настройки iPhone». The app already follows Dynamic Type.
- Use a menu picker «Шрифт: Амири» instead of the font cards.
- Keep one «Сбросить» at the bottom.

The screen becomes three short sections that fit on one phone screen.

**#2 Settings too long.** Confirmed: 35 rows in 12 sections [100–104]. Proposed root, about 10 rows:
1. Текст и шрифт ›
2. Язык ›
3. Перевод смыслов ›
4. Чтец ›
5. Напоминания › — the daily reminder plus the five seasonal toggles plus «Поправка хиджры» on one screen.
6. Оформление › — Тема, Палитра, Тактильный отклик, Меньше анимаций.
7. Загрузки ›
8. Данные и iCloud › — Мои заметки (also reachable from the reader), Резервная копия, iCloud.
9. Hifz+ › — subscription, Восстановить покупки, Ввести код.
10. О приложении › — version, Оценить, Политика, Источники, Справка (ex «Возможности», «Как устроен урок», «Показать подсказки снова»).

Remove from Settings:
- «Показывать перевод», «Не гасить экран» and «Подсвечивать играющий аят»: they live in the Aa sheet only.
- «Включать звук при открытии суры»: make it the default off and drop the toggle.

**#3 Back button on the Settings tab.** Confirmed and root-caused [112]. `Router.swift` deep links push `[.settings, X]` onto the Settings tab whose root is already `SettingsScreen`. Fix: `openStack([X], in: .settings)` for `.settingsText`, `.features`, `.downloads`, `.about`, `.sources`, `.notes`.

**#4 «Фильтр: Все».** Confirmed [10][12]. The menu has only Все / Учу / Выучено, and on a fresh install all three show the same list. Proposal: remove the toolbar item. Add «Учу» as a third segment next to «Суры / Джузы», shown only when at least one surah is marked; «Выучено» is visible as a check in the row.

**#5 The feed «Смыслы: аят за аятом» is not liked.** Problems found:
- P0 dotted circles in the Arabic [53][145].
- A hidden tap toggles the Arabic.
- Vertical paging with only arrow buttons.
- «В тексте» loses the place [54].
- A 4-item bar that eats the screen, 60% at AX5 [160].

Proposal: remove the feed as a separate full-screen mode. In the reader, add a «Только перевод» option to the Aa sheet («Арабский текст: показывать / скрыть»). The person reads the translation in the same scrolling list, with the same player, place and bookmarks. The home block «Смыслы: аят за аятом» goes.

**#6 A translation-only reader must not do extra steps.** Today: Quran tab → scroll past four blocks → «Продолжить» in the feed block → tap the screen to hide the Arabic, which is undiscoverable. Proposal: in onboarding, the new setup step asks «Как будете читать?» with two choices, «Арабский и перевод» and «Только перевод». The choice sets the reader mode. The continue card then opens the reader in that mode, one tap from launch.

**#7 Setting to hide the Arabic.** Today it is a hidden tap (`FeedScreen.swift:388`). Proposal: a toggle «Арабский текст» in the Aa sheet and in the reader's ⋯ menu, which applies to the one reader (see #5).

**#8 The feed's bottom panel has too many items.** Confirmed [50][160]. Proposal, if the feed is kept at all:
- one «Слушать» button in the bottom bar;
- «Перевод вслух», «Обои», «Открыть в тексте» and «Арабский текст» in the ⋯ menu with labels.

With the merge from #5 the panel disappears: listening is the mini player, and Обои is in the ayah sheet.

**#9 Draggable page/position indicator.** There are only up/down buttons now [50]. Proposal for the reader (the single reading screen after #5):
- a native scroll indicator with `scrollIndicators(.visible)`, plus a scrubber on the trailing edge that shows «2:255 · стр. 42» while dragging, like Photos and Books;
- in the mushaf, a page slider in the bottom bar («стр. 42 из 604»);
- keep the «Перейти к аяту» sheet for exact jumps.

**#10 Colours; the wallpaper download icon is black; can the ayah be chosen?**
- The icon bug is real and app-wide. Root cause: `QhButton` colours only the text. The same bug appears on 7+ buttons (see Cross-cutting).
- The ayah can be chosen on the wallpaper screen [61], but the row «Аят · 1:2 · Аль-Фатиха ›» does not say so. Rename it «Выбрать аят».
- Also: the default style «Тьма» is pure black, and dark theme screens are pure black.

**#11 The surah screen's row of chips.** Confirmed [20][21]: the row is cut off at the right edge and repeats the ⋯ menu. Proposal:
- A segmented «Текст / Страницы» under the title.
- One labelled button «Проверьте себя».
- Everything else goes in ⋯ with labels: «Следить за чтением», «Тафсир», «Заметки», «Перейти к аяту».
- No «Слушать» chip.

**#12 «Слушать» duplicates the player.** Confirmed. «Слушать» appears in the chip row, in the player panel and on the home continue card [10][20]. Proposal: the only way to start audio in the reader is the play button in the bottom player. The home card keeps a small labelled play icon, which starts the same player and opens nothing else.

**#13 The lesson is not liked.** What the walk shows:
- The session is mostly a list of ayahs with a dock of buttons [71][73].
- The Recall dock is broken at the default size [75].
- There is no visible repeat counter, so the person does not know how much is left.
- Skipping a step marks it done [73].
- The plan contains abstract rules [80].
- Progress shows nothing [95].

What makes the lesson useful, as the plan should say:
- **Listen**: one ayah at a time, large, with «Повтор 2 из 3». Then the whole passage. The echo pause «Ваша очередь · 3 с» is visible.
- **Read**: the person reads the passage aloud. A big «Прочитал(а)» button; an optional voice check stated up front.
- **Recall**: the text is hidden and revealed word by word or line by line. Peeks are counted. «Помню / Ошибся» per ayah. A wrong ayah goes into «Трудные места» automatically and comes back tomorrow.
- **The end screen**: what was learned today, what comes tomorrow, and «дней подряд». It must not say «Урок завершён» and nothing else.
- **Review**: the next day starts with the previous passage. The card says which passage and why («вчера 2 ошибки в 3-м аяте»).

**#14 Progress tab → something to do.** Today the tab is one empty card and a «Мой план» button [95][154]. Proposal:
- Move Progress into a row «Прогресс ›» on the Lesson tab (a ring plus «выучено 12 из 564 аятов»). Merge analytics «Подробно» into that screen.
- Put a tab where the person *does* something in its place. Recommended: **«Слушать»**, the listening hub: continue the last surah, the lesson passage on repeat, a reciter list and downloads. It serves readers, learners and older people who prefer to listen.
- An alternative is **«Повторить»**, the review and «Проверьте себя» hub. It would overlap with «Урок», so it is second choice.

---

## 4. Top 15 problems, ranked by how much an older user would suffer

1. **The Recall dock breaks words mid-word at the default size** («Подск/азка», «Пок/аза/ть») [75]. This is the core memorizing step; a reader in glasses cannot read the buttons. (P0)
2. **Words break and text is clipped everywhere at AX5**: Quran tab, reader header and player, feed bar, wallpaper buttons, Settings rows [150][156][158][160][161]. The very people who raise the text size get the worst app. (P0)
3. **The feed shows dotted circles inside the Quran text** [53][145]. To a believer this looks like damaged Quran text. (P0)
4. **At AX5 the feed's bottom bar covers the translation completely** [160]; a translation-only reader sees no translation. (P0)
5. **Black icons on green buttons (white on mint in dark)** on «Начать урок», «Показать», «Сохранить в Фото» and 4+ more. Contrast is under 3:1, and the button reads as broken. (P0, owner #10)
6. **The reader player at AX5 is clipped and takes a third of the screen** [157]; play/next controls run off the edge. (P0)
7. **«Мой план»: «Сохранить» covers «Удалить план»** [79]. A shaky finger can hit the destructive button. (P0)
8. **The Settings tab sometimes opens with a back button over a second Settings** [112]. The person does not know where they are, and the two copies may show different values. (P0, owner #3)
9. **Settings is 35 rows over six screens**, with duplicates of reader options and a commerce block near the top [100–104]. An older person cannot find «Текст и шрифт» siblings or understand which copy wins. (P1, owner #2)
10. **«Текст и шрифт» has four size controls and a preview that eats a third of the screen** (45% at AX5, with the Arabic clipped) [110][155]. This is the screen these users need most. (P1, owner #1)
11. **Hiding the Arabic is a hidden tap; reading translation only takes several steps through a separate feed** (owner #5–#7). The main need of many Russian-speaking readers is undiscoverable. (P1)
12. **Pure black dark theme and the pure-black default wallpaper** [140–144][60]. Halation for older eyes, against rule §6. (P1)
13. **«Слушать» three times and a cut-off chip row in the reader** [10][20]. The person does not know which «Слушать» to press or what it will do. (P1, owners #11 and #12)
14. **The lesson hides its state**: no «Повтор N из M», a skipped step marked done, abstract «7 дней» rules, and an empty Progress tab [71][73][80][95]. The lesson does not feel like it helps. (P1, owner #13)
15. **Intro sheets and coach marks that explain navigation** (a chain of 3 in the player; «Откройте раздел «Рамадан»» while in Ramadan) [30][86][91]. These are extra reading and taps for no gain. (P1)

---

## 5. State changed on the simulator during the audit

All changes were in the app's own data on the audit simulator. The app was reinstalled clean at the end for the onboarding walk, which wiped them:
- Turned on the Arabic in the feed.
- Answered «Да» to the reader translation question.
- Set the mushaf zoom to 1×.
- Changed the wallpaper style.
- Lesson steps Listen and Read were marked done; Recall was graded once.
- Tips were re-enabled by a stray tap on «Показать подсказки снова».

After the reinstall, onboarding was completed with «Русский», «Джуз Амма», «Пока ничего» and «Позже».

Final simulator state: light appearance, size `large`, status bar override cleared, app on the Quran tab.
