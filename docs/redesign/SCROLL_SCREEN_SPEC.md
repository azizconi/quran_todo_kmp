# «Листать»: how the screen must look (owner 2026-12-01)

One ayah per screen, swiped up like a short-video feed. Android and iOS are the same.

## Layout, top to bottom
- **Top row** (hides with a tap): back, the pill «Аль-Фатиха · 1:4 ▾» (surah name, surah number : ayah number; opens the picker), «⋯».
- **The ayah, in the middle of the screen.** The Arabic (smaller, muted; can be turned off) above the translation (big). Both are
  centred on the screen itself, not on what is left of it: the side margins are **equal** on the left and the right
  (`SideInset` = 76 pt/dp), so the text never runs under the buttons and still stands in the middle.
- **Under the text:** one quiet line «Аль-Фатиха · 1:4»: surah name, surah number and ayah number. It is always on the page (the pill
  hides).
- **Nothing of the next ayah** shows. A long ayah scrolls inside its page with an arrow at the foot; a pull past its end turns the page.

## Right edge
- **Actions:** three round buttons stacked in the vertical middle, **icons only** (headphones / pause, bookmark, share). No words
  under them; the names stay for TalkBack/VoiceOver. 48 dp on Android, 44 pt on iOS (each platform's touch minimum).
- **Scale:** a thin line along the right edge (24 pt/dp touch strip) with the place in the surah. It can be dragged: a bubble
  «1:4» follows the finger with a tick per ayah, and the page jumps there when the finger is lifted.

## Arithmetic (402 pt iPhone)
scale 24 + button 44 + gap 8 = 76 on the right → 76 on the left too → about 250 pt for the text.
