# Design review: season, paywall, progress, catalog (iOS, 2026-11-27)

Reviewer brief: senior product designer, iOS 26 / Liquid Glass standard, audience older readers with weaker eyesight.
Scope: screenshots 84–97, 120–122, 144, 154 (iOS, light unless noted). Read-only review; the owner feedback items (OF-n) are
from `OWNER_FEEDBACK_2026-11-27.md`.

Verdict in one line: this part of the app is a pile of **feature pages with nothing on them**. Off-season, four of the six
screens show "not yet" cards; the Progress tab shows 0 % and a button; the feature catalog and its sheets are a printed manual
for an app that should not need one. The visual layer (tinted cards with a lattice pattern, oversized pill buttons, mixed
navigation chrome) makes it look home-made rather than native.

---

## 84 · Ramadan hub, off-season — 3/10

1. **First impression:** a marketing landing page for a month that is months away.
2. **Keep:** the idea of one Ramadan place; plain large title; the clear "Начать хатм" verb.
3. **Wrong:**
   - The subtitle ("Всё о месяце в одном месте…") promises day of month, juz of the day — none of it is on screen.
   - The hero card repeats itself: eyebrow «РАМАДАН» under the title «Рамадан», then «До Рамадана далеко», then body «Рамадан ещё
     далеко». Three ways of saying one fact.
   - Lattice-pattern tinted card + beige hairline border + drop shadow = custom "decorated" component; nothing like iOS.
   - The two rows below are cards with no chevron, so they don't read as tappable; «Hifz+» in green looks like a link.
   - Ramadan-only features locked behind Hifz+ before Ramadan even starts: the person meets a lock, not value.
   - The tab bar shows «Урок» selected while the person is in "Ramadan" — the place has no home in the IA.
4. **Extra / remove:** the whole hub should **not exist off-season**. Out of Ramadan it should be invisible (or one quiet row
   in Settings › Seasons). "Start a khatm" is not a Ramadan feature; it belongs to the reading flow all year.
5. **Modern version:** in Ramadan only, a single Home card (Fitness-summary style): "Рамадан · день 12 · джуз 12" with a thin
   progress bar of the khatm and one button "Читать джуз". Tapping opens one inset-grouped list: Хатм (progress row), Ночи
   (row), Таравих (row). Off-season: nothing, or a single row "Хатм" in the reading area.

## 85 / 90 · Paywall (from Nights, from Wallpaper style) — 5/10 visual, 4/10 context

1. **First impression:** clean and honest, but it sells the wrong thing — the person tapped "Last ten nights" / a wallpaper
   style and is told "Read by heart — the app listens".
2. **Keep:** price of the billed plan is the largest number ($59.99), monthly alternative visible, trial terms in plain
   words ("Сегодня без оплаты · напомним за 2 дня"), Restore, Terms, Privacy, offer Code, visible close ✕. Calm tone, no
   countdowns, no fake discounts. The calligraphic mark is dignified.
3. **Wrong:**
   - **Context mismatch** (both entry points show the same voice headline and voice bullets). The feature the person wanted
     is not even in the list. This reads as bait-and-switch and is the biggest review and trust risk on the screen.
   - The auto-renew disclosure is the lightest grey on the page (~2:1 contrast). Apple 3.1.2 wants renewal terms clear and
     legible; for an older audience it's unreadable. Make it secondary label colour, not quaternary.
   - Lifetime is an underlined web-style link — a third plan styled as fine print. Either a proper third option or a row.
   - Selected plan: mint fill + dark green 2 pt border + filled check = three selection signals; cards are custom, not the
     native StoreKit `SubscriptionStoreView` look.
   - "≈ $5.00 в месяц · 7 дней пробы" wraps under "Год" and competes with the price; badge-like info would be cleaner.
   - The ✕ is small and grey on the right while "Восстановить" is a green text button on the left — two different chrome styles.
4. **Extra / remove:** the third bullet (privacy) is a feature-page fact, not a benefit; fold it into a footnote. Remove the
   underline link style.
5. **Modern version:** use **StoreKit `SubscriptionStoreView`** (or a faithful copy): contextual hero per entry point
   (nights → crescent + "Ночи Рамадана с дуа"; wallpaper → a wallpaper preview), 3 benefit rows with SF Symbols, plan picker
   as native options, one prominent button, legible renewal line, toolbar Restore. One component, many marketing headers.
   **Religious respect:** do not put the dua and readings of the last ten nights (Laylat al-Qadr) behind a paywall. Gating
   worship content in its holiest nights will be read as selling the religion; it's also the most shareable complaint. Keep
   Ramadan content free; charge for tools (voice check, analytics, iCloud).
   **App Store risk:** medium. Mismatched paywall copy (selling a feature other than the one tapped) and the faint renewal
   text are the two items a reviewer can cite. Everything else (Restore, terms links, price prominence, trial wording) is fine.

## 86 · Prayer khatm intro sheet — 2/10

1. **First impression:** a tutorial that tells me to open the screen I am already on.
2. **Keep:** the sheet style (system sheet with grabber) is native; one button.
3. **Wrong:** step 1 «Откройте раздел «Рамадан»», step 2 «Нажмите «Хатм по намазам»» — the person has just done both. The
   subtitle repeats the screen subtitle behind it word for word. Big mint icon disc is decoration. Shown over a disabled feature.
4. **Extra:** **delete all such "how it works" intro sheets** (86, 91, 121). If a screen needs a 3-step manual, the screen is wrong.
5. **Modern version:** nothing. The empty state of the screen itself explains in one line.

## 87 · Prayer khatm (off-season, locked) — 2/10

1. **First impression:** three disabled boxes stacked on each other.
2. **Keep:** the offline prayer-time note is reassuring; the concept (pages after each salah) is genuinely useful in Ramadan.
3. **Wrong:**
   - Three states fight: "not yet Ramadan" card, "Hifz+" lock card with a button whose label is just «Hifz+» (a brand, not
     an action), and a disabled City section at ~1.5:1 contrast.
   - Subtitle, card body and sheet all repeat the same sentence.
   - Title-level paywall for a feature that cannot be used anyway — selling something unusable for months.
   - A disabled grey "Выбрать город" pill looks like a broken button.
4. **Extra:** as a separate screen it should not exist. Merge into the Ramadan khatm: one setting "Разделить по намазам" (toggle)
   on the khatm screen; city picked from the system location/one picker once in Settings.
5. **Modern version:** in Ramadan, khatm screen shows "Сегодня: 4 стр. · после Зухра 1 стр." as rows with checkmarks next to the
   five prayers (like Reminders). Off-season: hidden.

## 88 · Last ten nights (off-season) — 2/10

1. **First impression:** an empty screen with a truncated title.
2. **Keep:** nothing visible besides the intent.
3. **Wrong:** large title truncates ("Последние десять н…") — must use inline title or allow two lines; subtitle and card say
   the same sentence twice; 70 % of the screen is empty.
4. **Extra:** do not allow navigation to it off-season.
5. **Modern version:** in Ramadan, a list of 10 rows "Ночь 21 … 30", today's highlighted, each opening the reading with
   audio. No card.

## 89 · Ramadan summary (off-season) — 1/10

1. **First impression:** a blank page.
2. **Keep:** the idea of a year-end summary (Apple Fitness "Year in review" is a good model).
3. **Wrong:** subtitle and empty-state are two misaligned grey lines (different insets, different sizes). No visual, no action.
4. **Extra:** must not be reachable until it has data. Off-season: remove the entry.
5. **Modern version:** after Eid, a one-time full-screen summary card: pages read, khatm %, nights logged; a share button
   (native share sheet); then it lives as one row in Progress.

## 91 · Tarawih intro sheet — 2/10

Same verdict as 86, plus a **layout bug**: the "Понятно" button is clipped by the bottom of the sheet (visible green edge only),
so the sheet has no visible exit except dragging — critical for older users. Remove the sheet.

## 92 / 93 · Tarawih with me — 4/10

1. **First impression:** a reasonable form, buried under prose.
2. **Keep:** the inset grouped list with "С аята / До аята" value rows and chevrons is native and correct; one primary action;
   the "words, not tajweed" honesty note is good.
3. **Wrong:**
   - Navigation chrome differs from every other screen: "Закрыть" text pill on the left, inline title, ⋯ on the right (other
     screens use a round back button + large title). Pick one per presentation type (modal → Cancel/Done; push → back).
   - Defaults "Аль Имран · 1 → Аль Имран · 1" are meaningless; default should continue from the last saved night.
   - The checkmark in «Сохранить ночь» is **black on dark green** — fails contrast; should be the label colour (white).
   - Save button inside the list card, full-width pill, 56 pt — oversized and non-native; plus footer text in **black** body
     size where iOS footers are secondary small.
   - "Ночи" empty card repeats the instructions a third time.
   - "Слушать имама · Бета" with a gold "Бета" badge and a lock button: a beta feature behind a paywall during worship is a
     bad combination (paid + unreliable). The explanatory paragraph sits inside the card like a row.
   - Two helper lines at the bottom with different spacing.
4. **Extra:** the intro subtitle (repeats sheet), the empty "Ночи" card text, the beta listening block (move to a toolbar
   button or drop until it's reliable).
5. **Modern version:** modal sheet, title "Таравих", Cancel / **Сохранить** in the toolbar. Section "Сегодня": one row
   "Имам читал до" → ayah picker (start = auto from last night). Footer: "Это засчитается в хатм". Section "Ночи": rows
   "Ночь 3 · 2:142–2:252 · 5 стр." with swipe to delete. Optional toolbar mic icon for listening.

## 95 · Progress tab (empty) — 3/10 · 144 dark — 3/10 · 154 AX5 — 3/10

1. **First impression:** a zero, a ring and a blob of a button — on a whole tab.
2. **Keep:** the ring as the one visual metaphor (Activity-like) is right; the calligraphic حفظ in gold is a tasteful
   non-star accent; dark mode colours are correct (green brightens, gold keeps contrast); Dynamic Type actually scales.
3. **Wrong:**
   - A tab whose first-run state is "0 %" tells a new user they have nothing — demotivating and wasted prime real estate (OF-14).
   - "Мой план" button is a squat pill (height ≈ half its width) — looks like a blob, not an iOS button; and "Мой план" is not the
     action the text asks for ("learn a first portion"). Mismatch.
   - "0" + superscript "%" in two sizes and colours is fussy.
   - Card inside a page with nothing else: the card is the page; drop the card.
   - AX5 (154): the ring does not shrink, the heading breaks one word per line, the button goes off-screen. At accessibility
     sizes, swap to a stacked layout: small ring (or none), left-aligned text, button pinned.
   - Inconsistency: Progress says "nothing yet" while Analytics (96) already shows a plan with dates for 6 surahs.
4. **Extra:** the Progress **tab** should go (owner agrees, OF-14). Replace it with a "Сегодня"/"Do" tab.
5. **Modern version:** Progress becomes a pushed screen from Home/Today (one summary row "Выучено 3 суры · 2 %" with a
   mini ring). Inside: Apple Health "Summary" pattern — ring + 2–3 metric tiles (выучено, повторений за неделю, дней подряд
   *without* streak-shaming), then "Показать всё" rows. Empty state: no screen at all — the Home card says "Начните первый урок".

## 96 / 97 · Analytics ("Подробно") — 4/10

1. **First impression:** a statistics report written for the developer.
2. **Keep:** forecast list (surah, remaining ayahs, ETA date) is genuinely useful and readable; native segmented control
   Суры/Джузы; "Ещё 31" disclosure instead of a 37-row wall; friendly "Трудных мест нет".
3. **Wrong:**
   - Each section has an uppercase eyebrow **plus** a 2–3 line definition paragraph ("Доля повторений без «Забыл» за 90 дней.
     Только там, где было хотя бы 3 повторения; слабые сверху."). This is documentation, not UI.
   - Heatmap: cells ~5 pt, unreadable for the audience; month labels misaligned; legend swatches bigger than the cells; year
     chevrons for a calendar with zero data. GitHub-style heatmap is a developer idiom, not an Apple one.
   - Highlighted current row: mint fill is a sharp rectangle bleeding to the card edge (not clipped to the card's corner
     radius on top) — rendering defect.
   - Surah-number badges are scalloped rosettes — busy, and close to a star/medallion motif the owner forbids; use plain numbers.
   - Three-line row "Ан-Нас / сейчас · осталось / 6 аятов" wraps awkwardly; the "сейчас" state needs a word or a tint, not both.
   - Empty "first try" section shows an explanation card, not a chart.
   - Title "Подробно" is an adverb, not a place name.
4. **Extra:** the year heatmap (replace with a week strip), the definition paragraphs, the "first try" metric until data exists.
5. **Modern version:** title "Статистика". Section 1: Swift Charts bar chart "Повторения за 4 недели" (large bars, one colour).
   Section 2: "Прогноз" list rows (name, secondary "осталось 5 аятов", trailing date). Section 3: "Трудные аяты" rows → open
   ayah. Definitions live in an (i) button popover, not in the body.

## 120 · Features catalog ("Возможности") — 2/10

1. **First impression:** the app's own table of contents, because nobody can find anything.
2. **Keep:** native inset grouped list rows with icon tiles and chevrons — the component itself is correct.
3. **Wrong:**
   - This screen exists because the IA failed (OF-15: "many screens nobody knows"). A catalog is not a fix; it's an admission.
   - It lives under **Settings**, the least likely place to discover features.
   - 3-line subtitles on every row; ten-plus rows of similar dark-green icon tiles with no grouping logic beyond "Учёба".
   - Overlaps: "Тест" vs "Проверьте себя" vs "Прочитать вслух" vs "Трудные места" vs "Слушать старое" — five ways to review.
4. **Extra:** **remove the whole screen.** Features should be found where they are used (Home cards, ayah menu, lesson).
   If anything stays, it is the owner's planned "add to Home" gallery (OF-19), which is a different screen with a different job.
5. **Modern version:** no catalog. A customizable Home ("Edit" → add/remove cards, like iOS widgets gallery) covers discovery.

## 121 · Feature detail sheet — 2/10

1. **First impression:** a manual page telling me where the feature is, instead of opening it.
2. **Keep:** sheet presentation.
3. **Wrong:** "Как это работает" + "Где найти: вкладка «Урок», часть «Старое», кнопка «Слушать»" — the catalog knows where the
   feature is and still makes the user walk there. Content is clipped at the bottom. Large mint icon disc again.
4. **Extra:** remove with the catalog. Every catalog row, if kept, should **open the feature directly**.
5. **Modern version:** none.

## 122 · Sources — 4/10

1. **First impression:** a licence file pasted into the app.
2. **Keep:** listing sources and licences is necessary (Tanzil, QuranEnc, CC BY) and respectful; it builds trust.
3. **Wrong:** English and Russian mixed in one row ("bundled with the app, unchanged" / "Similar verses: computed by the app");
   a repo path **`scripts/build_mutashabihat.py`** shown to users; "Tanzil.net · tanzil.net" duplicated; the lightest grey
   metadata is ~2:1; rows without separators/card, uneven indent vs. section headers; link icons + green text inside rows.
4. **Extra:** script paths, duplicated domains, developer notes.
5. **Modern version:** Settings › About › "Источники": grouped list, one row per source — title (localized), secondary
   "Лицензия CC BY 4.0", trailing ↗ opens the site. Licence text on a pushed detail if required.

---

## The 10 most important design moves for this part

1. **Hide what can't be used.** Ramadan hub, prayer khatm, nights, tarawih, summary: invisible outside Ramadan (except khatm,
   which becomes a year-round reading feature). No "до Рамадана далеко" pages anywhere.
2. **Delete the features catalog and every "how it works / where to find" sheet** (86, 91, 120, 121). Discovery happens on Home.
3. **Replace the Progress tab with a "Сегодня" (do) tab**; Progress becomes a pushed summary screen reached from a Home row.
4. **One paywall component, contextual header per entry point**, built on (or faithful to) StoreKit `SubscriptionStoreView`;
   legible renewal text; lifetime as a real option.
5. **Do not paywall worship content** (Ramadan nights' readings/duas, Ramadan khatm). Charge for tools, not for the religion.
6. **Kill the decorated card**: lattice pattern, beige hairline, mint tint, drop shadow. Use plain system grouped
   backgrounds; colour only for the one primary action and progress.
7. **One navigation grammar**: push = system back + large title (two lines allowed, never truncated); modal = Cancel / Done
   text buttons in the toolbar. No "Закрыть" pills, no ⋯ menus with nothing behind them.
8. **Say it once.** Title → no repeating eyebrow → no subtitle restating it → no body restating it. Definitions go into (i).
9. **Native controls at native sizes**: 50 pt `.borderedProminent` buttons with proper width, toolbar actions instead of
   in-card full-width pills, footers in secondary small text, icon tint = label colour on filled buttons.
10. **Charts readable at a glance for older eyes**: Swift Charts bars, large targets, no 5 pt heatmap cells; plain numbers
    instead of rosette badges; stacked accessibility layout at AX sizes.

## Design language proposal ("Quiet Mushaf")

- **Principle:** the Quran is the only ornament. Chrome is system-plain; beauty comes from Arabic typography and one calm accent.
- **Surfaces:** `systemGroupedBackground` + inset grouped lists; Liquid Glass only for system bars (tab bar, toolbars,
  sheets). No custom patterns, no card shadows, no tinted cards except a single "today" hero per screen.
- **Colour:** one accent (the existing deep green, brightened in dark), gold reserved for the calligraphic حفظ mark and
  achievement moments only. All text ≥ 4.5:1; no grey below `secondaryLabel` for anything a person must read
  (prices, renewal terms, licences).
- **Type:** SF Pro with Dynamic Type everywhere; large titles that wrap; body 17+ by default for this audience; Arabic in the
  chosen mushaf font, never decorative UI fonts.
- **Components:** system list rows, segmented controls, Toggles, Pickers, `.borderedProminent` / `.bordered` buttons,
  sheets with detents, Swift Charts, StoreKit views, share sheet. Icons = SF Symbols in label or accent colour, no filled tiles
  except in a Settings-style list.
- **Motifs:** calligraphy and non-star geometry only (rings, arcs, the crescent for Ramadan); no rosettes or medallions.
- **Content:** one sentence per screen at most; no tutorials; empty states with one line and one action; seasonal things
  appear only in season.
- **Monetization tone:** quiet, contextual, never on worship content, never in empty states of locked-and-unavailable features.
