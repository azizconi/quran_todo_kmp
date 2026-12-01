# Owner feedback on the UX26 build (2026-11-27)

The owner walked the iOS build after UX26 (packages A–K) and is not satisfied: "сейчас тут очень все плохо". Numbered so that the
audits and the plan can refer to each point. Quotes are the owner's words (spoken, lightly cleaned).

## Screens

1. **«Текст и шрифт»: the preview block takes far too much space** and looks bad.
2. **Settings are too long.** Anything that does not fit or is not needed goes. Groups such as the seasonal reminders become one row
   that opens one screen. «Оформление» and similar rows open their own screen. Settings become a short list of rows, each opening the
   right screen, "not everything on this screen".
3. **The Settings tab shows a back button.** A tab root must not have one.
4. **Quran tab: the filter says «Все»**, a word that matches nothing else on the screen. Shorten it or do better.
5. **«Смыслы: аят за аятом» (the translation feed) is not liked.** The owner also calls the vertical swipe reading "scroll to Quran":
   "works badly and is not understandable".
6. **A person who only wants to read translations must not do extra steps.**
7. **The translation reading screen needs a setting to hide the Arabic**, so a person can read the translation only.
8. **The bottom panel of the feed** («Слушать», «Перевод вслух», «Обои», «В тексте») has too many elements. Fold them into the menu
   button, or otherwise give the text more room.
9. **A page/position indicator you can drag to scroll** (a scrubber). Now there are only up/down buttons.
10. **Colours: on the wallpaper screen the download icon is black but must be white.** "And the ayah is fixed there too" (check:
    can the person choose the ayah for the wallpaper?). Fix colours across the app.
11. **The surah screen's row of chips** («Слушать», «Следить за чтением», «Проверьте себя», «Страницы», …) is inconvenient for a
    reader. Consolidate and improve it.
12. **«Слушать» in that row duplicates the player at the bottom.** Remove the duplicate logic.
13. **The lesson is not liked.** It must really help the person, not just be "some lesson". Making the app interactive and personal
    will be discussed later, but the plan must already say how the lesson becomes useful.
14. **Progress tab:** move Progress inside (e.g. a row that opens it) and put a different tab in its place, one where the person can
    go and *do* something.

## The whole app

15. **Too much is packed in; many screens even the owner does not know.** The app must be minimal and excellent. Plan which
    features to remove.
16. **Components are not made by the Human Interface Guidelines.** Walk the whole app so that UX/UI is the best possible by HIG:
    colours, components, sizes, native and beautiful, nothing unclear.
17. **The person must not have to think about choosing modes.** They set the app up themselves and then simply use it.

## Personal app (the new direction)

18. **Onboarding as an assistant:** the person taps what they want (read, memorize, understand, …) and the app suggests and sets
    things up from that answer, instead of only informing.
19. **An interactive, customizable home screen.** Start minimal (e.g. only reading); the person can add more features to the home
    screen. Extending the home screen could be part of the subscription; the person can also pick a "type" of app and continue
    with it.
20. **Connections between features**, e.g. after reading up to an ayah you can at once open its meaning, and so on.
21. **For every Muslim**, not one goal only: anyone who wants to read the Quran, learn it by heart or understand it.

## Deliverables asked for now

22. Subagents audit and test the whole app (every screen, colours, components, sizes, native look).
23. A deep expert analysis and a clear, detailed plan (including what to remove).
24. An explainer video with an ElevenLabs voice-over (the API is set up in the owner's CleanSwipe marketing studio) explaining how
    everything will work.

## Standing constraints that still apply

- Android stays fully free (decision 2026-10-30); the subscription (Hifz+) is iOS only. The UX26 rule "the core is free: reading,
  listening, the memorizing loop" stands unless the owner changes it.
- No star motifs; never "free, no ads" in banners, titles or short store texts; QuranEnc translation text is never altered.

## Added later the same day

25. **Every screen gets a senior UX/UI designer review** (a separate subagent looking at the screenshots as a senior product designer):
    what is right, what is wrong, what is extra. The owner finds the app looks bad and overloaded; the target is a very modern,
    minimal design. This review step is part of the plan, and it repeats after each implementation phase.
