# Onboarding v2: tactile first run

Owner, 2026-12-01: the language page was crowded and plain, and nobody understood why they had to pick a text size before they started.
v2 gives each question its own page. The first page is only about the language. The pages react to the finger: haptics, springs, and swiping between pages.
Same on Android (Compose) and iOS (SwiftUI). The step machine is shared (`OnboardingFlow`, commonMain).

## Pages (5 segments in the progress bar)

| # | Step | analytics | What is on it |
|---|------|-----------|---------------|
| 1 | Language | `onboarding_language` | Bismillah calligraphy on the lattice, "Quran Hifz", one-line subtitle. Five big language tiles (monogram + native name), the phone's language first. If the phone speaks another language with an edition, a translation card fades in under the tiles. |
| 2 | Text size (new) | `onboarding_text_size` | Live ayah 1:2 (Arabic + translation in the chosen language) on a card. Resize it with a three-stop slider (Normal, Large, Extra large) or by pinching the card. |
| 3 | Goals | `onboarding_goals` | Unchanged. |
| 4 | Measures | `onboarding_measures` | Unchanged. |
| 5 | Ready | `onboarding_ready` | Unchanged; one button runs the first action. |

`Known` stays in the enum for old saved positions but is not on the path.

## Motion and haptics

The whole flow:
- Swipe left or right to move between pages. The page follows the finger, and the active segment of the progress bar fills or empties with the drag.
- Release past 28% of the width (or with a fast fling) to move. Otherwise the page springs back.
- A forward swipe works only when the main button is enabled, the same rule as the button.
- A step haptic fires when the page changes, from the button, a swipe or Back.

Language page:
- Tap a tile: segment haptic. The tile scales on press, then a spring fills the check mark.
- The page's texts crossfade into the new language at once.
- The translation card slides up with a spring when it appears. Its switch uses a segment haptic.

Text size page:
- The slider snaps to three stops, with a tick haptic at each stop. The thumb springs to the stop.
- The ayah's Arabic and translation sizes animate with a spring.
- A pinch on the card moves one stop per 18% of scale change, with the same tick.
- Single-finger drags on the card still swipe the page. Drags on the slider stay with the slider.

Reduce Motion:
- No slide while swiping, only a crossfade between pages.
- Springs become snaps. Haptics stay.

## Words

Short texts in en, ru, tg, uz and tr, kept in `OnboardingCopy`. The text-size hint is one line: "Drag the slider or pinch the ayah."

## Kept behaviour

Unchanged:
- the language is applied at once and saved on leaving page 1;
- the translation offer logic (`FirstRunTranslationOffer`);
- what a preset writes (`TextPresets`: UI text step and both reading sizes);
- goals, daily amounts, tabs, finish, analytics events;
- the updaters' welcome flow.

Pencil frames were skipped. The screenshots in `onboarding_v2/` are the visual reference.
