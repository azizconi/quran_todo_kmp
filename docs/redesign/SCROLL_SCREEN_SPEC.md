# «Листать»: how the screen must look (owner 2026-12-01)

One ayah per screen, swiped up like a short-video feed. Android and iOS are the same.

## Layout, top to bottom
- **Top row** (hides with a tap): back, the pill «Аль-Фатиха · 1:4 ▾» (surah name, surah number : ayah number; opens the picker), «⋯».
- **The ayah, in the middle of the screen.** The Arabic (smaller, muted; can be turned off) above the translation (big). Both are
  centred on the screen itself, not on what is left of it: the side margins are **equal** on the left and the right
  (`SideInset` = 36 pt/dp), so the text never runs under the scale and still stands in the middle.
- **Under the text:** one quiet line «Аль-Фатиха · 1:4»: surah name, surah number and ayah number. It is always on the page (the pill
  hides).
- **Nothing of the next ayah** shows. A long ayah scrolls inside its page with an arrow at the foot; a pull past its end turns the page.

## Bottom and right edge
- **Actions:** a row of three round buttons, centred at the bottom (spacing 20), shown and hidden with the top bar (fade and a small
  slide up; fade only under reduced motion), **icons only** (headphones / pause, bookmark, share). No words
  under them; the names stay for TalkBack/VoiceOver. 48 dp on Android, 44 pt on iOS (each platform's touch minimum).
- **Scale** (redone 2026-12-01: it was hard to grab and it jumped):
  - A thin line along the right edge, the part read filled, and a **pill handle** on it (8×30, 10×40 while held, light rim).
  - **Grab zone 44 pt / 48 dp** wide (the touch minimum); the line stays in the 24 pt strip at the edge. The row of buttons is centred and
    narrow (184), so it never meets the zone.
  - **Android:** the system Back swipe of the right edge is switched off around the handle (±100 dp, the 200 dp the system allows).
  - **Moves with the swipe:** the handle follows the pager continuously (its offset in pages), no spring after the page settles.
  - **Drag:** a bubble «1:4» next to the handle, a tick per ayah; on release the page jumps and the handle **stays where it was let go**
    until the page arrives (no going back first; at most 1.5 s).
  - **New surah:** the line fades in afresh instead of the fill running from full to empty.
  - Tap: «Аят 4 из 7 · джуз 1» for a moment. VoiceOver/TalkBack: adjustable, one ayah up or down.

## Arithmetic (402 pt iPhone)
scale 24 + gap 12 = 36 on the right → 36 on the left too → about 330 pt for the text (was ~250). The page bottom clears the row:
bar space + button + 16 (+ the hint when it shows).
