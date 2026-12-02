# «Текст и шрифт» — new design (2026-12-02)

Status: **design for owner approval**. Nothing is implemented yet.
Canvas: https://claude.ai/artifact/4AmtnxU7Y1nFeazA31K5Ma (5 artboards; the first one is a live prototype).

## 1. What is wrong now (iOS 2.0.1, checked on the simulator)

1. **The preview covers 40 % of the screen** and the form scrolls *under* it. Cards are cut in half under the preview edge.
2. **Four controls do one job.** «Быстрый выбор» and three sliders (app, Arabic, translation) all change size. A person does not know which one to touch.
3. **Numbers mean nothing.** «32», «18», «Как в системе» are point sizes and jargon.
4. **The fonts hide.** Only 3 of 7 are visible, and the horizontal row has no hint that it scrolls. Tiles have different heights; the selected glyph is clipped at the top.
5. **Two «Сбросить» rows** take two full rows of space.
6. **The floating tab bar** sits on top of the controls.
7. Grey section headers in a large font look like a 2015 settings form, not a modern app.

## 2. The idea

**The page is the hero, the controls are a short panel below it.** Like the photo editors on iOS and Android: what you change is always fully visible, and the tools sit in one fixed panel at the bottom. Nothing scrolls under anything.

Screen from top to bottom:

| Part | What it does |
|---|---|
| Top bar | Back · «Текст и шрифт» · «Сбросить» (grey when everything is default, green when something changed). One reset for the whole screen. |
| Page preview | Al-Fatiha 1:2 exactly as the reader shows it: reader paper, Arabic in the chosen font, ayah mark, translation. Fills all free height. Long text fades at the bottom and scrolls inside. |
| Panel | Two tabs: **Размер** and **Шрифт**. White panel with a 28 pt top radius, pinned to the bottom. |

### Tab «Размер»
- One name above the scale: «Обычный», «Крупный», «Очень крупный»… (9 steps, the same ladder as onboarding, `TextPresets.ladder`). No numbers.
- One scale with 9 dots, a small «A» button on the left and a big «A» on the right. Every dot is a 44 pt target. One move changes the Arabic, the translation and the menus together.
- «По отдельности ⌄» opens three compact steppers: **Арабский**, **Перевод**, **Меню и кнопки**, values in % of normal. When one of them differs from the ladder, the name says «Свой размер» and no dot is selected.

### Tab «Шрифт»
- All 7 fonts visible at once: 4 + 3 tiles of equal size (86 pt), the same word «بِسْمِ» in each font, short name below.
- The selected tile: green ring and green tint. One short line under the grid explains the selected font («Как в мусхафе Медины»).
- A tap changes the preview at once (cross-fade 200 ms).

## 3. UX/UI rules this design follows

- **One primary control per job** (Hick's law); the advanced part is behind progressive disclosure.
- **Direct feedback:** every change shows on the page instantly, text size animates (spring, fade under Reduce Motion).
- **Touch targets ≥ 44 pt (iOS) / 48 dp (Android)**; visible heights stay platform-standard (segmented 36 pt, M3 segmented 40 dp).
- **Plain words, no numbers in pt**, 1–3 words per label (owner rule, low-literacy users).
- **Contrast ≥ 4.5:1** for all text in light and dark; selection is shown by ring + tint + VoiceOver «выбрано», never by colour alone.
- **Accessibility:** the 9-dot scale is one adjustable element for VoiceOver/TalkBack (swipe up/down = step, value spoken as the name). At AX sizes the panel becomes a scrolling sheet and the preview keeps at least 35 % of the height.
- **Haptics:** a light tick on every step and on a font change; a soft bump at the ends.
- **Undo for reset:** «Сбросить» shows a snackbar/toast «Сброшено · Вернуть» for 5 s.
- **No tab bar** on this pushed screen (iOS `toolbar(.hidden, for: .tabBar)`, Android hides the floating pill).
- **No stars**, ornament only the round ayah mark.
- Colours are the app palette (bg `#F3EFE7`, page `#FAF7F1`, panel white, primary `#0E6B52`; dark `#0D1311`/`#141C19`/`#58CDA2`).

## 4. Platforms

- **iOS:** native segmented control, custom 9-step scale, `Stepper`-like pills for «По отдельности», nav bar with a «Сбросить» text button.
- **Android:** M3 top app bar (title left), M3 `SingleChoiceSegmentedButtonRow` with check icon, M3 `Slider(steps = 7)` with tick marks, same tiles and steppers.
- The reader's «Aa» sheet keeps its quick size slider; its «Текст и шрифт» row opens this same screen.

## 5. What stays the same (no data changes)

`ReadingPrefs` size / translationSize / style, `UiPrefs.uiTextStep`, `TextPresets` (ladder becomes the single scale), analytics event names (new ones: `text_size_step`, `text_size_tab`, `text_size_fine_open`). No schema changes.

## 6. Implementation plan (after the owner's OK)

1. Shared: `TextPresets.ladder` names for all 9 steps in 5 languages (ru, en, tg, uz, tr), font hint lines, «По отдельности», «Свой размер».
2. iOS: rewrite `TextSizeScreen.swift` (preview + bottom panel), new `SizeScale` and `FontGrid` views; remove the old sections.
3. Android: the same screen in Compose (`TextSizeScreen` in commonMain/androidMain).
4. Checks on both platforms: light/dark, AX5 / fontScale 2, VoiceOver/TalkBack, RTL-safe preview, iPhone SE width (375 pt), screenshots for the owner.

## 7. Questions for the owner

- Font names: Latin («Amiri») or local («Амири»)? The canvas shows local names.
- «По отдельности» closed by default (recommended) or open?
