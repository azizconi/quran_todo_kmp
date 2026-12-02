# Design review: reading part of the app (iOS), 2026-11-27

Reviewer role: senior product designer (iOS, 15 years), independent of the other audits. The source is the iOS screenshots
(1206×2622) in the audit scratchpad: 01–05 (onboarding, first home), 10–14 and 142, 150 (Quran tab), 20–40 and 157–159 (reader,
ayah sheet, Aa sheet, menus, go-to, player, mushaf, tafsir). The owner's complaints are in `OWNER_FEEDBACK_2026-11-27.md`. Where
this review agrees with one of them, the point number is given in brackets, for example [#11].

## Verdict

The owner is right. The app does not look broken; it looks **busy and self-made**. Almost every screen has the right content,
but it is wrapped in three or four layers too many: a card inside a card, a tinted pill button where a plain row would do, an
uppercase section label above every group, a caption under every title, and the same action offered in two or three places.
Each screen uses its own mix of tinted buttons, chips, segmented controls, steppers and toggles. Nothing is clearly
"the one thing to do here". The colour green is used for everything: headings, buttons, chips, icons, links and selection.
So it marks nothing.

Things that are genuinely good and must survive: the Arabic typography (the Madinah/KFGQPC face, generous line height, true RTL),
the warm paper background in the reader, the mushaf page, the system tab bar and menus (the Liquid Glass parts are the best-
looking parts of the app), and the restraint of the dark theme. The new design should *remove*, not add.

Average score for this part of the app: **4.6 / 10**.

---

## Screen by screen

### 01 Onboarding · language — 6/10
1. **First impression:** clean and friendly, but it reads as a template and the language list is too heavy.
2. **Keep:** the calligraphic basmala, the large "Quran Hifz" title, one primary button at the bottom, the progress segments.
3. **Wrong:**
   - The language rows are 5 full cards (≈ 96 pt each) with letter avatars ("Ру", "En", "Тҷ"). The avatars add nothing; the
     names are already in their own script.
   - The selected state uses three signals at once: a green fill, a green border and a check. One is enough.
   - "CHOOSE YOUR LANGUAGE" in uppercase sits *left*-aligned, while the hint under it is *centred*. That is two alignments in two lines.
   - The tagline promises "never forget it". That is a memorizing promise to someone who may only want to read [#21].
   - The background lattice pattern behind the title shows through and makes it look muddy.
   - The list is cut off at Türkçe, behind the button. It scrolls under a solid button with no edge fade.
4. **Extra:** the avatars, the hint line (the language is obviously changeable), the lattice.
5. **Modern version:** the basmala (smaller), then "Quran Hifz" and a neutral one-liner ("Read, understand and memorize the
   Quran"). Under it, one inset-grouped list with five plain rows, each name in its own script, and a system checkmark on the
   selected row. Preselect the device language. The button says "Continue". No progress bar on this step; the language step
   is setup, not part of the journey.

### 02 Onboarding · what to learn — 5/10
1. **First impression:** a hifz-only questionnaire, with too much text in every option.
2. **Keep:** the large question as the title, the single primary button, and the "read and listen only" exit.
3. **Wrong:**
   - The person is asked *what juz to memorize* before being asked *whether they want to memorize at all* [#18, #21]. "Пока
     только читать и слушать" is a small green link, yet for most users it is the main answer.
   - Each card has three lines in three styles: a title, grey counts, and a green "Начнём с …". At a glance that is 12 lines of text.
   - The selected card again uses a fill, a border and a filled check.
   - "37 сур · 564 аята" is noise for a beginner.
4. **Extra:** the counts line and the subtitle about «Мой план».
5. **Modern version:** start onboarding with a goal question: "What do you want to do?" with three or four large tappable
   tiles (Read · Understand · Memorize · Listen), several allowed. Only if "Memorize" is picked does this step appear: three plain
   rows ("Juz Amma, from the end", "Juz Tabarak", "From the beginning"), with one secondary line each ("Starts with An-Nas"). Put
   "Choose surahs…" as a last row with a chevron.

### 03 Onboarding · already known — 5/10
1. **First impression:** a wall of 20+ identical bordered cards. It is tiring to scan.
2. **Keep:** the idea of asking. Saying "review, not learn again" is excellent UX writing.
3. **Wrong:**
   - A two-column grid of bordered cards forces long names to wrap ("Аль-\nКафирун"), and the grid breaks at larger text.
   - The scalloped number badges are decorative noise at 20 per screen.
   - The primary button says "Пока ничего". The *primary* action is the negative answer, and it is not clear what the button
     will say once something is selected.
   - It has no selected state preview, no count and no "select all of Juz Amma".
4. **Extra:** the badges, the borders, the second column.
5. **Modern version:** a single-column plain list with multi-select checkmarks (like Reminders' list picker): the name, then
   the Arabic name on the trailing side in grey. Add a "Mark all of Juz Amma" row at the top. The button changes from "Skip" to
   "Continue · 3 surahs".

### 04 Onboarding · plan ready — 6/10
1. **First impression:** calm and close to shippable, but half the screen is empty and the stepper is custom.
2. **Keep:** the summary with three facts, and one primary plus one text button.
3. **Wrong:**
   - The icons are in three different colours (green book, gold calendar, gold clock), and the calendar is a filled emoji-like glyph.
   - The stepper uses two 56 pt grey circles. This is not a system `Stepper`, and it is heavier than the data it changes.
   - "Аятов в день" is a separate card. It belongs in the same group.
   - "Позже" is ambiguous: later for what?
   - The bottom 40 % is empty.
4. **Extra:** the second card and the coloured icons.
5. **Modern version:** a large title "Your plan". One inset group: "First lesson: An-Nas 1–6", "Ayahs a day [ – 5 + ]" (a system
   stepper), and "Finish Juz Amma ≈ 20 March 2027" (which updates live). Use monochrome SF Symbols in secondary colour. Then the
   primary "Start first lesson" and the text button "Go to the Quran". Optional: a reminder-time row here, because this is the
   natural moment to ask.

### 05 First home (Quran tab, new user) — 3/10
1. **First impression:** four competing calls to action before the person sees a single surah.
2. **Keep:** the system large title, the search field and the tab bar.
3. **Wrong:**
   - In order from the top: a "Фильтр: Все" pill, the search field, the «Урок дня» card, the "Начните с Аль-Фатихи" hero card with
     a pattern and a «Слушать» button, the «Смыслы: аят за аятом» section with a description, a tinted button and a «Выбрать суру»
     link, and *then* the segmented control and the list. Six calls to action sit above the fold.
   - The «Слушать» button inside the hero card duplicates the player [#12].
   - "Начать · Аль-Фатиха" and "Начните с Аль-Фатихи" say the same thing twice, a few centimetres apart.
   - «Выбрать суру» is a link on the very screen that *is* the surah list.
   - The hero card has a lattice background, a gold border, a drop shadow, an uppercase eyebrow, a title, the Arabic name, a
     subtitle, a chevron and a button. That is nine elements in one card.
   - "Фильтр: Все" is the most prominent control on the screen and the least used [#4].
4. **Extra:** the filter pill (move it into the list), the «Смыслы» block, «Выбрать суру», «Слушать» in the card, and the lattice.
5. **Modern version:** see the Quran tab below. A new user gets one "Start with Al-Fatiha" row. Everything else is the list.

### 10 Quran tab (returning user) — 3/10
1. **First impression:** a dashboard pretending to be a table of contents. The list starts at about 90 % of the first screen.
2. **Keep:** the large title, the search, the segmented Surahs/Juz control, and the list rows (see 11).
3. **Wrong:**
   - **There are two "continue" points with different positions**: the hero says Al-Ankabut 29:2, and the feed block says
     «Продолжить · Аль-Бакара, 2:4». The person cannot tell which one is "where I stopped" [#5, #6].
   - The hero card wraps "Аль-\nАнкабут\n29:2" into three lines because the Arabic name takes the right half. The giant 29:2
     competes with the name.
   - "Страница 396 · Аят 2 из 69" wraps for the same reason. A progress bar at 3 % is visual noise.
   - «ВЫ ЧИТАЛИ» chips (Ар-Рум, Аль-Бакара) are a third "continue" mechanism.
   - «Урок дня · 1 шаг · ≈5 мин» is a lesson entry on the *Quran* tab, while the lesson has its own tab.
4. **Extra:** the lesson row (it has a tab), the «Вы читали» chips, the «Смыслы» block (fold it into reading, see the reader),
   the listen button, the progress bar, the pattern, the page/ayah sub-line and the filter pill.
5. **Modern version (top to bottom):**
   - Large title «Коран». On the trailing side of the nav bar, one icon button (`line.3.horizontal.decrease` menu: All / Learning /
     Learned, plus sort), shown as an icon and not a labelled pill.
   - The search field (system `.searchable`, collapsing into the nav bar on scroll).
   - **One** "Continue" row in an inset group: "Al-Ankabut · ayah 2" with the Arabic name trailing in secondary colour and a chevron.
     It shows the last reading position, whatever the mode was. No button, no pattern, no shadow. Optionally a thin progress line
     under the row.
   - A segmented control: Surahs | Juz | (Pages).
   - The list.
   That is it. The lesson lives on its tab; recent surahs are reachable through search suggestions.

### 11 Quran tab, scrolled — 5/10
1. **First impression:** the list itself is decent. The chrome around it is not.
2. **Keep:** the row anatomy: number, name, translated name, ayah count, and the Arabic name trailing in green.
3. **Wrong:**
   - The collapsed nav shows a small "Коран" on the left with a big "Фильтр: Все" pill on the right, and the search bar floats
     *below* as a separate glass capsule over the content. That makes three floating layers.
   - The scalloped number badge ("rosette") looks like clip-art at list scale.
   - The translated name and ayah count wrap onto two lines ("Открывающая Коран ·\n7 аятов"), so the row heights vary (2 vs 3 lines).
   - A `•••` button on every row is redundant with long-press and makes the list noisy. It is also a 44 pt target next to the row target.
   - The separators start at the text, which is correct, but the green Arabic is the same green as the buttons.
4. **Extra:** the per-row `•••` (use a context menu), the rosette badges and the green Arabic colour.
5. **Modern version:** a plain list row: the number in a fixed-width monospaced secondary column (no badge), then the title
   "Al-Fatiha" and the subtitle "The Opening · 7" on a single line, truncated. The Arabic name sits trailing in `label` colour at
   about 22 pt in the Quran font. A small status glyph (half circle / check) appears only if learning or learned. Long-press opens
   a context menu with a preview.

### 12 Filter menu — 6/10
1. **First impression:** a native menu, fine.
2. **Keep:** the system menu.
3. **Wrong:** "Все" ("All") is the label of the trigger. A checkmark menu with three words does not need a "Фильтр:" prefix in
   the toolbar [#4]. The filter only makes sense for people who memorize.
4. **Extra:** the label in the trigger.
5. **Modern version:** an icon-only filter button that fills (`line.3.horizontal.decrease.circle.fill`) when a filter is active.
   Show it only when the person has a memorizing plan.

### 13 Row menu — 5/10
1. **First impression:** native, but the content duplicates itself.
2. **Keep:** the system context menu.
3. **Wrong:**
   - «Учу» and «Выучено» are in the menu, and «Статус суры» *also* opens a sheet with the same three states (screen 14).
   - «Слушать суру» is the third "listen" entry point to the same surah.
   - The icons mix filled (half circle), outlined (check circle), a pushpin and sliders.
4. **Extra:** «Статус суры» (the status lives here inline) and the pin (who pins surahs? recents are enough).
5. **Modern version:** Read · Listen · divider · an inline status picker (Not started / Learning / Learned, as a menu section
   with a checkmark). Three to four items.

### 14 Surah status sheet — 4/10
1. **First impression:** a whole sheet for a three-way choice that the menu can already make.
2. **Keep:** "Выучено 0 из 7 аятов" is useful information.
3. **Wrong:**
   - Three large bordered tiles, with the selected one shown by a grey fill and a thick border. That is neither tinted nor native.
   - The header is truncated ("Открывающая Коран · 7 а…").
   - It has a gold pin icon and a green headphones icon: two "settings-app style" coloured squares, a third icon language in the app.
   - The sheet is 55 % empty.
4. **Extra:** the whole sheet.
5. **Modern version:** remove it. Status lives in the context menu and in the reader header menu.

### 142 Quran tab, dark — 4/10
Same structure as 10, so the same verdict. In dark mode the hero card's lattice and green glow look even more like a game UI.
The "continue" positions differ again (3:1 in the hero, 2:5 in the feed). Dark mode itself is well balanced: true black
background and readable greys. Keep the tokens; remove the card.

### 150 Quran tab at the largest text size (AX5) — 2/10
1. **First impression:** broken. "ПРОД / ОЛЖИ / ТЬ" is hyphenated mid-word, "Урок дня · 1 / шаг · ≈5 / мин" wraps into three
   giant lines, and the search field balloons to three times its height.
2. **Keep:** the fact that Dynamic Type is honoured at all. Older users with poor eyesight are the core audience.
3. **Wrong:** the custom cards and eyebrows do not reflow. Uppercase tracking breaks words. The hero card fills more than one
   screen on its own.
4. **Extra:** everything 10 marks as extra. At AX5 every extra element costs a full screen.
5. **Modern version:** with plain list rows this screen fixes itself. System rows reflow to stacked layouts at accessibility
   sizes. Never use uppercase eyebrows, and never put two columns in a card.

### 20 Reader, top (light and dark) — 4/10
1. **First impression:** a beautiful page buried under a header that is three screens of chrome.
2. **Keep:** the paper background, the cartouche *idea*, the basmala, the ayah typography, the "Джуз 29 · Хизб 57 … стр. 562"
   marker line, and the nav title with a chevron (a surah switcher).
3. **Wrong:**
   - **The surah name appears four times**: in the nav title, in the Arabic cartouche, as a bold heading, and as a translated
     subtitle. "Мекканская · 30 аятов" follows them.
   - A «Не начато» status dropdown sits in the reading header. Memorizing status is not reading content.
   - **A horizontal chip row** (Слушать, Следить за чтением, Проверьте себя, Страницы, …) is cut off on both sides, with tinted
     pills of different widths [#11]. «Слушать» duplicates the mini-player play button right below [#12].
   - An ornamental divider (dot, diamond, dot) sits between the chips and the basmala. The owner rule against stars is respected,
     but it is a fourth ornament on one screen: cartouche, divider, ayah-number rings, and the similar-ayah glyph.
   - The inline question «Показать перевод под аятами? Да / Нет» is a settings prompt injected into scripture, with a tinted
     pill next to a bare text button.
   - Each ayah has a gold number ring plus a "two circles" glyph (similar ayahs) on its own line *above* the text. That costs a
     whole row per ayah for metadata.
   - The mini-player at the bottom has a *white* surface over the cream page and leaves a white strip under it (the home-indicator
     area) that does not match the paper.
   - The trailing toolbar is a pill holding "Aa" and "•••". It is fine, but "Aa" in a capsule next to a round back button is
     two shapes.
4. **Extra:** the bold title and the translated subtitle (keep the cartouche *or* the title, not both), the status dropdown, the
   whole chip row, the translation prompt, the divider, and the per-ayah metadata row.
5. **Modern version (top to bottom):**
   - A transparent nav bar: the back button; the title "Al-Mulk ⌄" (a tap opens the surah/ayah/page jumper), with the subtitle
     "p. 562 · Juz 29" in secondary colour; on the trailing side **one** "Aa" button and **one** "•••" menu. The bar hides on
     scroll and comes back on tap or on scroll up.
   - A slim cartouche with the Arabic surah name (about 64 pt tall instead of 140), and one secondary line under it: "Al-Mulk ·
     The Sovereignty · Meccan · 30 ayahs".
   - The basmala.
   - The ayahs. The number sits *inline at the end of the ayah* as the classic ayah-end mark (۝ in the Quran font, as on the
     mushaf page), not as a ring on its own line. Show the similar-ayah marker as a small tinted dot next to the number, and only if
     the person memorizes.
   - The translation under each ayah in `secondaryLabel`, when on.
   - A mini-player only while audio is active or paused, in the system style (Liquid Glass capsule above the home indicator,
     like Music/Podcasts in iOS 26). When nothing is playing, there is no player and the "•••" menu has "Listen".
   - The "•••" menu holds: Listen from here, Follow my recitation, Test myself, Mushaf pages, Go to ayah…, Surah status ▸, and
     Share. The chip row disappears.

### 21 Reader, chip row scrolled — 3/10
This screen proves the problem: the chip row is a horizontally scrolling toolbar of five tinted pills, and the person has to
*scroll the toolbar* to discover features. It breaks the HIG ("don't hide primary actions in horizontal scrollers") and fails at
large text. Remove the row entirely and move its items into the "•••" menu (see 20).

### 22 Reader, ayahs with translation (light and dark) — 6/10
1. **First impression:** the best screen in the reader. It is almost there.
2. **Keep:** the Arabic size and line height, the translation in secondary grey, the hairline separators between ayahs, the
   footnote marker [73] in tint, and the dark theme's warm-black page.
3. **Wrong:**
   - The ayah number ring and the similar glyph take an entire row (≈ 60 pt) per ayah. On a 30-ayah surah that is 1,800 pt of
     metadata.
   - The translation text is 18 pt at about 60 % contrast grey on cream. For older eyes it is too light. Use `secondaryLabel`
     at full strength, or make the size a step larger.
   - The separators run edge to edge with the text margin, but the Arabic is right-aligned and the translation left-aligned with
     no shared grid. This is acceptable for bilingual content, but the gap between them (≈ 70 pt) is larger than the gap
     between ayahs. Group the pair tighter, and leave more space between ayahs.
   - The mini-player covers the next ayah with no fade.
4. **Extra:** the number row and the always-visible player.
5. **Modern version:** the Arabic with an inline end-of-ayah number. 8 pt below it, the translation. 28 pt and a hairline before the
   next ayah. A tap on an ayah highlights it softly and opens the ayah sheet. Also offer a translation-only layout [#7], a toggle in
   Aa ("Arabic: Show / Hide"), so that people who read only meanings use the *same* reader instead of a separate feed [#5, #6].

### 23 / 24 Ayah sheet — 4/10
1. **First impression:** a settings page disguised as a context menu: seven coloured icon rows, a primary button, a note field
   and two more buttons.
2. **Keep:** the Arabic preview at the top, the "Аль-Мульк · Аят 2" title and the note feature.
3. **Wrong:**
   - **Seven rows with white glyphs in solid green squares**, in Settings.app style, used for *actions*. Settings-style icon tiles
     are for navigation categories, not verbs. The repetition makes everything equal.
   - The labels mix tones: «Слушать отсюда», «Проверьте себя отсюда» (imperative, polite), «Смыслы с этого аята», «Похожие (1)».
   - «Знаю этот аят» is a full-width *primary filled* button, the loudest element, for a memorizing-only action. For a reader it
     is meaningless.
   - The note is a large beige text area, always open, even when empty.
   - «Копировать» and «Поделиться» are tinted pills at the very bottom, below the fold. They are the two most common actions
     for most people.
   - On scroll (24) the Arabic slides *behind the grabber* and shows above the sheet's top edge. This is a clipping bug.
   - The badge "2" in a gold ring repeats the "Аят 2" next to it.
4. **Extra:** the coloured tiles, «Обои» (rare; move it into Share), «Смыслы с этого аята» (the reader shows the translation
   already; open the same reader with Arabic hidden instead), the always-open note field and the number badge.
5. **Modern version:** a medium-detent sheet.
   - Header: "Al-Mulk 2" with a close button.
   - The Arabic (the full ayah) and its translation.
   - A row of 3–4 **large round icon buttons with labels** (as in Apple Maps place cards): Play · Copy · Share · Note.
   - One inset list: Tafsir ›, Similar ayahs (1) ›, Repeat this ayah, Test myself from here. Use monochrome symbols in
     secondary colour.
   - Show "I know this ayah" only for people with a memorizing plan, as a list row with a checkmark toggle.
   - A note exists as a row "Add note"; tapping it opens an editor. If a note exists, show its first line.

### 25 Aa sheet, Text tab (dark) — 4/10
1. **First impression:** the preview box is the largest thing on the sheet [#1], and every control is a different custom shape.
2. **Keep:** live preview as a concept, the font choice by sample, and the Translation toggle.
3. **Wrong:**
   - The preview card is about 210 pt tall, *plus* a second preview of the translation at the bottom.
   - The sliders have **±** circle buttons on both ends, *and* a numeric value in green, *and* a pill-shaped thumb. That is three
     ways to set one number. The thumb is not the system slider thumb.
   - The fonts are horizontal cards that are cut off (Scheheraza…), with a green border and a green fill on the selected one.
   - "Перевод" toggle, then "Перевод: Центр «Руввод»". The word appears twice.
   - The segmented "Текст | Дополнительно" splits a short list into two tabs. "Дополнительно" is a junk drawer.
   - The live document behind the sheet *is* the preview. Apple Books and Kindle use no preview box at all: the text changes
     behind a small sheet.
4. **Extra:** both preview boxes, the ± buttons (keep them only for accessibility, or use a system Stepper), the green numbers
   and the segmented tabs.
5. **Modern version:** a small (≈ 40 %) sheet over the live reader, like Apple Books' "Themes & Settings":
   - A row with "A  ———●———  A" for the Arabic size (a system slider with small/large glyphs at the ends).
   - The same for the translation size.
   - A font picker as a menu row: "Arabic font: Madinah ›".
   - Translation: a menu row "Translation: Ruwwad ›" (with "Off" as an option inside), which removes the separate toggle.
   - Arabic: Show / Hide [#7].
   - Theme: three round swatches (Paper, White, Dark) plus "Match system". No section labels needed.

### 26 Aa sheet, More tab — 4/10
1. **First impression:** a settings screen inside a sheet inside the reader.
2. **Keep:** tajweed, word-by-word, keep screen on.
3. **Wrong:**
   - «Метки похожих аятов» has a three-line description of a niche feature.
   - «Значки у аята» is a legend that explains icons. When an icon needs a legend, the icon has failed.
   - «Что значат цвета» is a third level of navigation.
   - The theme segmented control duplicates Settings.
   - «Значения слов (англ.)» advertises an English-only feature to Russian, Tajik and Uzbek users.
4. **Extra:** the legend, the similar-ayahs toggle (put it in Settings › Memorizing), the theme here *or* in Settings (not both),
   «Подсветка слов при слушании» (just do it, always on [#17]), and «Не гасить экран» (do it automatically while the reader is
   open).
5. **Modern version:** merge into the single sheet of 25. Tajweed becomes a toggle with an (i) that shows the colour key. Move the rest to Settings.

### 27 Reader "•••" menu (mid-animation) — n/a
It was caught mid-morph, so it cannot be judged visually. The fact that it exists is right: this is where the chip row's items
belong.

### 28 Go-to sheet (dark) — 4/10
1. **First impression:** a form for something that should be a picker.
2. **Keep:** the range hint "от 1 до 30".
3. **Wrong:**
   - The primary button is **pure black on a dark-grey sheet** with green text. It reads as a hole, not a button.
   - The placeholder "1" is hidden behind the cursor.
   - Small-caps-style labels («Сура», «Аят · от 1 до 30») in low contrast.
   - A text field for the surah plus a text field for the ayah, and no page or juz option.
4. **Extra:** the separate title "Перейти" plus a button "Перейти".
5. **Modern version:** tapping the nav title opens a sheet with a segmented control "Surah | Juz | Page". Under it, two
   side-by-side wheel pickers (surah name · ayah number), or one search field ("2:255", "Аль-Курси", "562"). Confirm with a toolbar
   button "Go", and jump instantly on return.

### 29 Go-to sheet from the translation feed (light) — 3/10
Same as 28, with a worse problem: the disabled «Перейти» is pale green text on white, about 1.3:1 contrast, so it is invisible.
The feed behind it shows the Arabic *centred* with a 3-line wrap, and the translation in large dark text with an unexplained "^"
chevron at the right. This is a second reader with its own rules [#5]. Retire the feed. "Meanings" becomes the same reader with
Arabic hidden.

### 30 Expanded player with tip (dark) — 3/10
1. **First impression:** a 3D clay illustration and a tip card inside a media player. The style clashes with everything else.
2. **Keep:** nothing specific. The tip content (repeat a range) is useful *once*.
3. **Wrong:** the 3D illustration is the only one of its kind in this part of the app. The tip sits inside the player sheet and
   pushes the controls off screen. Ayah 12 now appears **twice on screen**, in the reader behind and in the player card.
4. **Extra:** the illustration and the in-sheet tip. Use a system TipKit popover anchored to the repeat control instead, once.
5. **Modern version:** see 32.

### 31 Expanded player (dark) — 4/10
1. **First impression:** a half-height sheet that repeats the ayah already highlighted behind it.
2. **Keep:** the big round play button, reciter name, and "Аят 12 из 30".
3. **Wrong:**
   - The ayah card repeats the reader's text.
   - The progress shows "0:00 — 0:00" before it loads. That is a broken-looking state.
   - The collapse button is a 56 pt grey circle plus a grabber. That is two ways to close.
   - The play button is mint green with dark glyph, while elsewhere primary buttons are dark green with white text. That is two
     primaries.
   - The badge "12" repeats "Аят 12".
4. **Extra:** the ayah card (the reader *is* the visual), the badge and the extra close button.
5. **Modern version:** iOS 26 Music-style: a compact glass bar at the bottom while playing (ayah n of N · reciter, play/pause,
   next). A tap expands it to a full-screen player with the surah name, reciter, a scrubber with real times, ‹‹ ▶ ››, and a bottom
   row of three icon buttons: Repeat (a menu: Off / Ayah / Range…), Speed (a menu), and Sleep timer (a menu). The reciter opens from
   tapping its name.

### 32 / 33 Player, full and settings (dark) — 3/10
1. **First impression:** seven settings groups in four different control types (row, segmented, chips with checks, toggle card),
   with explanatory paragraphs.
2. **Keep:** the features themselves (repeat, pause for repeating, echo, speed, sleep timer) are exactly what hifz users need.
3. **Wrong:**
   - The chips with "✓ Нет" duplicate the segmented control right above (the "ПОВТОР" segmented control vs the chip rows).
     There are two selection components for the same kind of choice.
   - «Эхо» needs a three-line paragraph to explain itself. «Пауза между аятами» and «Эхо» overlap in meaning.
   - The sleep timer chips wrap onto a second line ("30 мин" alone).
   - The "Следующий аят автоматически" card has a gold icon tile, while «Чтец» has a different gold tile. These are coloured
     tiles again.
   - The reciter row has a source line below it ("Quran Foundation · Мишари Аль-Афаси"). That is attribution noise in the main flow.
4. **Extra:** echo as a separate concept (merge into "Pause after ayah: Off / Short / Ayah length ×1 / ×2"), auto-advance
   (always on unless repeat is set), and the explanation paragraphs.
5. **Modern version:** no settings page in the player. Three menu buttons in the player's bottom row (Repeat, Speed, Timer) and
   a "Pause between ayahs" item inside the Repeat menu. Each is a system pull-down with checkmarks. Choosing the reciter is a pushed
   list with preview. Attribution goes into the reciter list footer.

### 35 Mushaf page, zoomed (light) — 6/10
1. **First impression:** a lovely page with clumsy controls on it.
2. **Keep:** the page typesetting, ayah-end rings, the cartouche (this one, slim, is the right size; use it in the reader too)
   and the page number.
3. **Wrong:**
   - The toolbar capsule holds three unrelated icons: a green mic, a green "list" glyph, and "•••". Their meaning is unclear,
     and the list glyph looks like "align right".
   - The subtitle "Джуз 29 · Хизб…" is truncated.
   - The zoom capsule "– 1× +" floats over the last line of text, *and* a second floating "expand" arrow sits in the corner.
   - The diamonds on the cartouche are fine (not stars), but they are a gold ornament on gold.
4. **Extra:** the zoom capsule (pinch to zoom is native, with a double-tap to reset) and the expand arrow (tap the page to hide
   chrome, as screen 36 already does).
5. **Modern version:** a full-bleed page. Chrome (nav bar with back, title, "•••") appears on tap and hides on the next tap.
   Pinch to zoom. A thin page scrubber appears at the bottom with the chrome (drag through pages, with a juz/page bubble) [#9].
   The mic and translation-list actions go into "•••".

### 36 Mushaf page, 1× without chrome — 7/10
1. **First impression:** the calmest screen in the app. This is the target mood.
2. **Keep:** everything except the toast.
3. **Wrong:** the toast «Коснитесь страницы, чтобы вернуть панель» covers the cartouche and is shown every time. The status bar
   hides as well, which is fine for immersion.
4. **Extra:** the toast after the first time.
5. **Modern version:** the same, with the hint shown once, smaller, at the bottom.

### 37 Mushaf "•••" menu — 6/10
Native menu, good. "Слушать", "Проверьте себя", divider, "Перейти к аяту…". The icon set is inconsistent: a filled triangle, an
outlined eye and a "#" glyph. Use matching SF Symbols (`play`, `eye`, `number`), all outlined. This menu is what the reader's chip
row should become.

### 40 Tafsir — 5/10
1. **First impression:** readable, but the top half is chrome and a repeated ayah card.
2. **Keep:** the source chips idea (as a picker), long-form text at a large size, and the ‹ › ayah navigation.
3. **Wrong:**
   - The title "Тафсир" sits in the nav, and *another* header row "Аль-Мульк · аят 3" sits between two big grey 56 pt circle
     buttons.
   - The ayah card (white on grey) takes 45 % of the first screen.
   - The tafsir body uses about 2.0 line height, which is far too loose. Paragraphs read as separate lines.
   - The source chips are cut off on the right ("Ибн…").
   - The page background is grey (#F2F2F7) while the reader is cream, so you go from scripture to tafsir and the paper changes.
4. **Extra:** the second header row and the circles.
5. **Modern version:** the nav title "Al-Mulk 3", and in the toolbar ‹ › chevrons (or swipe between ayahs). Below: the Arabic
   (collapsed to 2 lines, expandable) and the translation, *without* a card. Then a menu button "Tafsir: as-Sa'di ⌄" to choose the
   source. Then the body text at a 1.45 line height on the same paper background as the reader.

### 157 / 158 / 159 Reader at AX5 — 2/10
1. **First impression:** unusable. The mini-player grows to 25 % of the screen and **clips**: the badge "1" is cut on the left,
   the "next" button runs off the right edge, and "Аль-Афаси" breaks onto two lines. "Мединская · 200 аятов" breaks
   letter-wise ("Мединс / кая ·"). The status pill truncates to "Не…". The basmala breaks into one word per line.
2. **Keep:** the scaling of the Arabic itself is right.
3. **Wrong:** custom horizontal layouts with no accessibility fallback. The nav bar correctly does *not* scale; the custom bars should behave the same way.
4. **Extra:** all of the header block (status pill, chips, meta line). The fewer custom elements there are, the fewer break.
5. **Modern version:** at accessibility sizes, the mini-player becomes one row (play button plus "Ayah 1/200"), the meta line
   drops, and the cartouche title uses a fixed maximum size. Test every screen at AX3 and AX5 as part of done.

---

## The 10 most important design moves

1. **One reader, three layouts.** Merge the surah reader, the "Смыслы: аят за аятом" feed and the mushaf into one reader with a
   layout switch in Aa: *Arabic + translation · Translation only · Mushaf page*. One position, one "continue", one set of controls
   [#5, #6, #7, #17].
2. **Kill the chip row and put everything in "•••".** The reader header has back, the title ⌄, Aa and •••, and nothing else.
   "Listen" lives only in the player and in "•••" [#11, #12].
3. **The Quran tab is a table of contents.** It holds the title, search, one "Continue" row, a segmented control and the list.
   Remove the lesson row, the hero card, «Вы читали», the «Смыслы» block, «Выбрать суру» and the filter pill [#4, #15].
4. **Show memorizing UI only for people who memorize.** This covers status pills, «Знаю этот аят», similar-ayah marks, the
   filter, the status sheet and the lesson entry. A reader who chose "Read" in onboarding never sees them [#17, #21].
5. **Use system components only.** Sliders, steppers, menus, segmented controls, lists, sheets with detents, TipKit and the
   iOS 26 tab bar and mini-player. Remove the custom ± circles, the bordered tile pickers, the chips-with-checkmarks and the
   coloured icon tiles on action rows [#16].
6. **Put the ayah number inline at the end of the ayah,** as on the mushaf page. That saves ≈ 60 pt per ayah and removes the
   gold ring and the extra row. It is also the traditional form.
7. **Use one colour, sparingly.** Green is the tint for the selected tab, links, the one primary button per screen, and active
   toggles. Everything else is label/secondary grey. Gold belongs only to the Quran frame (cartouche, ayah marks). Remove green
   Arabic in lists, green section eyebrows and mint-vs-dark green primaries [#10].
8. **Make the mini-player look like Apple Music's.** It appears only while audio is active, as a glass capsule above the home
   indicator. The full player has three menus (Repeat, Speed, Timer), with no settings page and no repeated ayah text.
9. **Rebuild the ayah sheet like a Maps place card.** The ayah, a row of 3–4 round labelled action buttons (Play, Copy, Share,
   Note), then a short monochrome list (Tafsir, Similar, Repeat, Test). Fix the clipping bug.
10. **Design for AX5 and for older eyes first.** Use plain rows that reflow, no uppercase eyebrows, no two-column cards, and
    translation text at full secondary contrast. Add a draggable page/ayah scrubber [#9]. Every screen ships only after an AX5 screenshot.

---

## Design language proposal: "Paper and ink"

**Principle.** The Quran text is the only hero. The interface is ink on paper: quiet, native and mostly monochrome. Anything that
is not scripture or the one next action should be grey, small, or inside a menu.

**Type scale** (SF Pro for UI, KFGQPC/Madinah for Arabic, all Dynamic Type):

| Role | Style | Notes |
|---|---|---|
| Screen title | Large Title, 34 bold | system nav bar only, no custom headings |
| Section header | Headline, 17 semibold, sentence case | **no uppercase tracked eyebrows anywhere** |
| Row title | Body, 17 regular | |
| Row subtitle / meta | Subheadline, 15, secondaryLabel | one line, truncates |
| Translation | Body +1 step (19), secondaryLabel at full strength, 1.45 line height | |
| Arabic in the reader | 30–34 default, 1.9 line height | scales independently (Aa) |
| Arabic in lists | 22, label colour | not green |
| Footnote / caption | Footnote, 13 | rarely; never for anything you must read |

**Spacing.** Use an 8-pt grid, a 20 pt screen margin (system readable width) and 12 pt inside rows. Leave 28 pt between ayahs
and 8 pt between an ayah and its translation. Sections in inset-grouped lists get 35 pt of system spacing. Nothing is more than
two levels of container deep (screen › group). Never put a card inside a card.

**Colour.**
- Backgrounds: in the reader, *paper* (warm off-white #FAF7F1 / dark #121110), everywhere else the system grouped background.
  Apply paper consistently to every scripture surface (reader, mushaf, tafsir, ayah sheet).
- Text: label, secondaryLabel and tertiaryLabel only.
- Tint: one green (current dark green, with a lighter dark-mode variant). Use it on at most one filled element per screen.
- Gold: reserved for the Quran frame (cartouche, ayah-end marks). Never use it on UI icons or tiles.
- Status colours appear only as small glyphs (half circle = learning, check = learned), never as fills.

**Cards vs lists.** The default is **lists** (inset grouped for settings-like content, plain for the surah list). A card is allowed
only for a single "continue/next" item, and only one per screen. It has no pattern, no shadow, no border, the system secondary
background and a 16 pt corner radius. Remove the decorative lattices from all surfaces.

**Iconography.** Use SF Symbols only, in one weight (regular) and one style (outlined, filled only for the selected tab or an
active state), in secondary colour by default. No coloured icon tiles except in Settings rows that navigate to categories.
No 3D or clay illustrations inside functional UI. If illustration is wanted, use fine-line calligraphic or geometric
(non-star) drawing for empty states and onboarding only. When an icon needs a legend, replace it with text.

**Controls.** One component per kind of choice:
- Two to three options visible: a segmented control.
- More options or a rare change: a pull-down menu with checkmarks.
- On/off: a toggle.
- A number: a slider with A/A glyphs (size), or a system stepper (counts).
- Primary action: one filled button, at full width at the bottom of flows, otherwise in the toolbar.
- Secondary: plain text buttons or menu items, never tinted pills in a row.

**Chrome behaviour.** In reading, chrome hides on scroll and returns on tap, as in Books. Use system sheets with detents, and a
grabber *or* a close button, never both plus a custom circle. Use the iOS 26 Liquid Glass tab bar, nav bar and mini-player as
they are; do not imitate glass on custom cards.

**Motion.** Use system transitions only (push, sheet, menu morph, zoom from a list row into the reader). Highlight the current
ayah during audio with a soft background fade (200 ms ease), and follow it with gentle auto-scroll. Use haptics for status
changes (success) and for snapping on the scrubber. Avoid bouncy or celebratory animation on scripture surfaces. Respect Reduce Motion.

**Copy.** Use one voice: short and neutral imperative ("Listen", "Test yourself"). Never explain a control in a paragraph; if
it needs one, it is a candidate for removal. Do not repeat a word in a label and in its value ("Перевод: … " under "Перевод").
