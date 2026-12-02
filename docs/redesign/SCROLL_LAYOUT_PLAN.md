# «Листать»: wider text, actions in a row at the bottom (owner 2026-12-01)

## The problem
The three actions stand in a column on the right. To keep the text centred, the same margin is kept on the left, so the text gets
only ~250 pt of the 402 pt iPhone width (~24 Russian characters a line at the default size). Reading is choppy: the comfortable line is
45–75 characters, never under ~35.

## Options weighed
| Option | Text width (402 pt) | Verdict |
|---|---|---|
| Keep right column, buttons 36 pt, tight spacing | ~266 pt | still narrow, small targets |
| Buttons over the text (TikTok overlay) | full | text runs under the buttons on long ayahs |
| **Row of three icon buttons at the bottom, centred** | **~330 pt (+32%)** | **chosen** |

Why the bottom row: it frees the whole width (only the scale line at the right edge must stay clear), the bottom centre is the easiest
place for the thumb on a phone, and the owner allowed it ("либо же можно и вернуть, чтобы было внизу"). The row stays icon-only, so it
is light.

## Target layout (Android and iOS the same)
- **Text margins:** equal on both sides, `SideInset = 36` (Android dp, iOS pt). The scale line is in the 24-wide strip at the right edge,
  so 36 keeps the text clear of it with a 12 gap. The text stays centred.
- **Action row:** the same three round glass icon buttons as today (headphones/pause, bookmark, share; Android 48 dp, iOS 44 pt), in a
  horizontal row, centred, spacing 20 between buttons. Bottom edge at `barSpace` above the bottom safe area (Android `barSpace` already
  includes the navigation bar; iOS add `safeAreaInsets.bottom` as the pager does).
- **Page bottom inset** (where the text area ends): `barSpace + buttonSize + 16` plus the hint height when the first-time hint shows
  (keep today's hint allowance: Android 44 dp, iOS 48 pt). On iOS add the safe-area bottom as today.
- **First-time hint «↑ Листайте вверх»:** sits just above the row (bottom = `barSpace + buttonSize + 12`), not under it.
- **Show/hide:** the row hides and shows with a tap together with the top bar (as the column does now). Entrance: fade + offset y 12
  from below (the top bar uses −12 from above); reduced motion: fade only. When the row hides, the text does not move.
- **Scale:** unchanged (right edge, full height between the top bar and the bottom). The row is centred and narrow (3×48 + 2×20 = 184),
  so it never meets the scale.
- **Unchanged:** the label «Аль-Фатиха · 1:4» under the text, the scale behaviour, the pill, the end-of-surah page content (only its
  side margin changes to `SideInset`), haptics, accessibility labels of the buttons.

## Files
Android (`composeApp/src/androidMain/kotlin/tj/app/quran_todo/ui/feed/`):
- `SurahEndPage.kt`: `SideInset` 76 → 36; update its comment.
- `ScrollChrome.kt`: `ScrollActionColumn` becomes `ScrollActionRow` (a `Row`, `Arrangement.spacedBy(20.dp)`, items centred); update the
  KDoc. Keep `ActionItem` as is (icon-only).
- `FeedScreen.kt`: place the row `Alignment.BottomCenter` with `padding(bottom = barSpace)`, in the chrome `AnimatedVisibility`
  (`fadeIn + slideInVertically { it / 4 }` style, fade only under reduced motion); remove the column placement at `CenterEnd`.
  Pass `bottomSpace = barSpace + 48.dp + 16.dp` to `ScrollPage` and `SurahEndPage`.
- `ScrollPage.kt`: the swipe hint sits above the row: its bottom padding must clear `bottomSpace` (it is inside the page today); keep the
  hop animation as it is.

iOS (`iosApp/iosApp/Features/Feed/`):
- `ScrollPage.swift`: `ScrollLayout.sideInset` 76 → 36; update the comment.
- `ScrollChrome.swift`: `ScrollActionColumn` → a horizontal `HStack(spacing: 20)`; rename to `ScrollActionRow`; update the doc comment.
- `FeedScreen.swift`: in `chrome(...)` place the row `.frame(maxHeight: .infinity, alignment: .bottom)` with
  `.padding(.bottom, barSpace)` (the chrome sits inside the safe area, check that the hint uses the same base), transition
  `.opacity.combined(with: .offset(y: 12))`, reduced motion `.opacity`; drop `.padding(.trailing, ScrollScale.touchWidth + 4)`.
  `pageView`: ayah page `bottomInset: barSpace + ScrollActionRow.size + 16 + (ui.hintVisible ? 48 : 0) + bottom`; end page
  `bottomInset: barSpace + ScrollActionRow.size + 16 + bottom`. Move the hint chip up to `.padding(.bottom, barSpace + ScrollActionRow.size + 12)`.
- `SurahEndPage.swift`: uses `ScrollLayout.sideInset` already; nothing else.

Docs: `docs/redesign/SCROLL_SCREEN_SPEC.md`: replace the "Right edge → Actions" bullet and the Arithmetic section with the row and
`36 + 36 → ~330 pt`.

## Done when
- Android compiles: `./gradlew :composeApp:compileDebugKotlinAndroid` (only this task; no full builds).
- The Swift changes are consistent (names renamed everywhere: `grep -rn "ScrollActionColumn\|endInset" iosApp/iosApp` returns nothing).
- One commit on the branch, message in the repo style, no attribution lines.
