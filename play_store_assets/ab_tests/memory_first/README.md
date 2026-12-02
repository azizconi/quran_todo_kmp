# A/B test of the Google Play screenshots: «Листать» first vs «По памяти» first

- **A (current listing):** `play_store_assets/localized/<locale>/{phone,tablet7,tablet10}/`, order feed, memory, listen, today, quiz, plan, daily, report.
- **B (this folder):** `localized/<locale>/{phone,tablet7,tablet10}/`, the same 8 shots with «По памяти» first: memory, feed, listen, today, quiz, plan, daily, report.
- Locales: ru-RU, en-US, tg, uz, tr-TR. Feature graphic is not part of the test (one hypothesis at a time); it stays as in A.

Only the order differs, so the test measures one thing: does the voice check or the feed sell better as the first frame.

## Running it (owner, Play Console)
Grow users → Store listing experiments → Create experiment → Default store listing, type "Localized" (per language) or "Default graphics".
- Attribute: Phone screenshots (optionally the tablet ones from the same folder).
- Variant: upload the 8 files of B per language; control = current listing (A).
- Audience 50 %, metric "Retained first-time installers", run at least 7 days and until Play shows a result; per roadmap the window is 15 Dec – 18 Jan.
- Languages with little traffic (tg, uz) may never reach a result; the main read is ru, en, tr.

Rebuild: `python3 play_store_assets/screens_v4/build_v4.py --langs ru,en,tg,uz,tr --formats phone,tablet7,tablet10 --play-order 02_memory,13_feed,05_listen,01_today,12_quiz,03_review,10_daily,09_report --out play_store_assets/ab_tests/memory_first`
