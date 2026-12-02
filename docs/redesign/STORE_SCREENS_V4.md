# Store screenshots v4: storyboard and capture contract

Owner request 2026-12-02. The v3 set (13–14 Nov) shows the old UI and none of the new killer features. This file is the single brief for every agent working on v4.

Owner decisions: two concepts (A dark, B light) were shown 2026-12-02 and REJECTED: keep the v3 style exactly (big word + dot, two-line subtitle, dark glow, phone + tilted pop card), only new captures, screens and copy (v3 format word/sub1/sub2). Scope: 5 languages, Play phone + tablets, App Store 6.9/6.5, feature graphic, listing texts.

## Copy rules (owner, mandatory)
- Never "бесплатно / без рекламы / free / no ads" or translations, anywhere.
- No stars of any kind (8/6/5-point, sparkles, SF `star*`, `sparkle*`, `wand.and.stars`, Material `Star*`, `AutoAwesome`). Ornament = Arabic calligraphy, mihrab arch, 12-lobed medallion, ogee lattice, rhombus.
- Plain short words, one idea per line, 3–8 words. Glossary (`docs/redesign/GLOSSARY.md`): сура, аят (never стих), чтец, хатм, «дней подряд» (never серия/стрик), «Помню» / «С ошибкой», blocks «Новое» «Недавнее» «Повторение».
- Voice is honest: it compares words, not tajweed or harakat. Never claim "AI teacher" or "checks tajweed".
- No leaderboards, no red for missed days, calm tone.
- iOS voice check is Hifz+ (one free check a day); don't write "unlimited" or "free" on that screen.

## Storyboard (order = selling priority)
Panorama: screens 01 and 02 share one background and one element crossing their border (only the first 3 are visible in App Store search).

| id | feature | ru headline (line 1 / accent line 2) | iOS | Android |
|---|---|---|---|---|
| 01_today | Lesson for today | Коран наизусть / по уроку в день | ✓ | ✓ |
| 02_memory | Voice «По памяти» on mushaf | Читайте по памяти / слова открываются голосом | ✓ | ✓ |
| 03_review | Spaced review, plan, finish date | Выученное / не забудется | ✓ | ✓ |
| 04_follow | «Следить за чтением» | Читайте вслух / страницы листаются сами | ✓ | — |
| 05_listen | Reciters + echo «Слушать и повторять» | Слушайте чтеца / и повторяйте за ним | ✓ | ✓ |
| 06_mushaf | Mushaf pages + tajweed colours | Как в печатном Коране / с цветами таджвида | ✓ | ✓ |
| 07_meaning | Translation + tafsir, 24 languages (5 bundled offline) | Смысл каждого аята / на вашем языке | ✓ | ✓ |
| 08_ramadan | Tarawih log + 30-night khatm | Таравих и хатм / в Рамадан | ✓ | ✓ |
| 09_report | Progress + report for the ustaz (PDF) | Отчёт устазу / одним касанием | ✓ | ✓ |
| 10_daily | Ayah every day: widget, wallpaper, notification | Аят каждый день / на вашем экране | ✓ | ✓ |

App Store: all 10. Play phone (8): 01 02 03 05 06 07 08 + 09 or 10 (chosen at the concept gate). Play tablets: same 8.
Copy per language lives in `play_store_assets/screens_v4/copy/<lang>.json`: `{ "lang": "ru", "screens": { "01_today": {"l1": "...", "l2": "..."}, ... }, "banner": {"title": "...", "sub": "..."} }`.

## What each screen captures
Demo data = the debug seed (Juz Amma plan at 5 ayahs/day, 105–114 known, recent passages, review history, a few hard ayahs, a khatm plan; v4 adds tarawih nights and a month of history for the report). Status bar: iOS 9:41 full bars; Android 12:00 via `capture/demo_mode.sh`.

| id | open with | demo state | pop box (the card lifted out of the phone) |
|---|---|---|---|
| 01_today | `quranhifz://today` | seeded | the lesson card with Новое / Недавнее / Повторение and the start button |
| 02_memory | mushaf page 604 (112–114), «По памяти» on | `memory`: ~60 % of the page's words revealed, one word marked wrong (red), the rest hidden, the listening panel visible | the revealed block with the red word |
| 03_review | `quranhifz://plan` (or memorize, whichever shows blocks + finish date best) | seeded | the plan card with the finish date |
| 04_follow | `quranhifz://follow/67/1` (iOS) | `follow`: highlight on a word mid-ayah, floating listening pill visible | the highlighted ayah + pill |
| 05_listen | `quranhifz://listen/2/255` or reader 2:255 playing | `echo`: reciter word highlight on, echo ring in "your turn" state | the ayah with the highlighted word + echo ring |
| 06_mushaf | reader 2:255 as mushaf (page 42), tajweed on | — | a few lines of the page with tajweed colours |
| 07_meaning | `quranhifz://tafsir/2/255` with translation on | — (second shot: translation language picker showing many languages) | the ayah + translation + tafsir chips |
| 08_ramadan | `quranhifz://tarawih` (and `quranhifz://ramadan`) | seeded nights 1–17 | the night log / khatm ring |
| 09_report | `quranhifz://progress`, then the report sheet open | `report`: report sheet open on "month" with the preview | the report preview |
| 10_daily | `quranhifz://wallpaper/2/286` | — (+ widget PNGs, see below) | the wallpaper preview; widgets composed beside it |

## Debug hooks (debug builds only, never in release)
- iOS launch args (existing): `-qhSeedDemo YES`, `-qhOpen <link>`, `-qhMushaf YES`, `-qhTajweed YES`, `-AppleLanguages (xx)`. New: `-qhDemoState memory|check|follow|echo|report` and `-qhRenderWidgets <dir>`.
- Android (new): `adb shell am start -n tj.app.quran_todo/.MainActivity -a android.intent.action.VIEW -d '<link>' --ez qhSeedDemo true --es qhDemoState memory`. Extras are read only when the build is debug.
- Demo state is a frozen picture: no microphone, no audio, no timers that change it.

## Raw capture contract (input of the compositor)
`play_store_assets/capture/raw_v4/<platform>/<device>/<lang>/<id>.png` (+ optional `<id>_b.png` for a second shot, e.g. `07_meaning_b.png`, and `widgets/*.png`).
- platform: `ios` | `android`; device: `phone` | `tablet`.
- iOS phone: iPhone 17 Pro Max simulator, 1320x2868. Android phone: `DoruIman_API_35`, 1080x2400. Android tablet: a Pixel Tablet AVD, 2560x1600 (landscape) or portrait.
- Pop boxes are written by the capture drivers into `raw_v4/<platform>/<device>/<lang>/boxes.json` as fractions of the frame `{ "<id>": [x0, y0, x1, y1] }` found from the accessibility tree / view frames where possible; the compositor falls back to defaults in `storyboard.json`.

## Outputs
- Play: `play_store_assets/localized/<locale>/phone/NN-<id>-1080x1920.png`, `tablet7/…-1200x1920.png`, `tablet10/…-1600x2560.png`, `feature-graphic-1024x500.png`. Locales: ru-RU en-US tg uz tr-TR.
- App Store: `play_store_assets/app_store_screenshots/<lang>/6.9/NN-<id>.png` (1320x2868) and `6.5/` (1242x2688).
- Concepts: `play_store_assets/screens_v4/concepts/` (A and B, ru, screens 01–03 + banner, plus `sheet-ru.png`).

## Status
- 2026-12-02: plan approved; phase 1 (S1 iOS hooks, S2 Android hooks + driver + shared seed, S3 compositor) started.
- 2026-12-02 (S5): listing texts rewritten for the new features (Play ru-RU en-US tg uz tr-TR, App Store ru en-US tr). Facts: 24 translation languages offered (5 app languages bundled + 19 QuranEnc, `GeneratedTranslations.kt`); 12 reciters on Android, 9 on iOS (the licensed profile hides reciters without a Quran Foundation path: no Husary, Tablawi, slow Husary); tafsir: as-Sa'di (ru), Ibn Kathir abridged (en), al-Muyassar (ar), al-Mukhtasar (ru en tr uz). Removed outdated claims: "5 languages" of translation, "Rowwad", statistics "off by default" (now always on). tg/uz/tr Play texts still need a native read.
- 2026-12-02 (owner): style = v3 exactly. Only 7–8 killer-feature screens, no generic Quran screens (mushaf/tajweed/tafsir dropped). App Store (8): today, memory, follow, plan, listen, ramadan, report, daily. Play phone + tablets (7, +report if the Android capture is good): today, memory, plan, listen, quiz (new id 12_quiz), ramadan, daily.
- 2026-12-02 (owner, later): Ramadan OUT; «Листать» (one-ayah feed, `13_feed`) is screen 1 to attract users. App Store (8): feed, today, memory, follow, listen, plan, report, daily. Play (8): feed, today, memory, listen, quiz, plan, daily, report (8th only if the Android report shot is good). Banner: «Хифз.» + «Листайте Коран — и учите наизусть.» with the feed on the phone.
- 2026-12-02 (owner): only the most popular ayahs on screens. Feed 2:255 (fallback 13:28), wallpaper 94:5–6, memory page 604 (112–114), follow 67:1, lesson/listen from Juz Amma.
- 2026-12-02: published (in the repo only, not uploaded): Play phone/tablet7/tablet10 8 shots × 5 locales, App Store 6.9/6.5 8 shots × 5 languages, feature graphic × 5. Style v3, flat pop cards cropped exactly to one UI block (`screens_v4/snap_block.py`). Rebuild: `python3 play_store_assets/screens_v4/build_v4.py --langs ru,en,tg,uz,tr --formats phone,tablet7,tablet10,appstore69,appstore65,banner --publish`.
- 2026-12-02: checked: the tg report's «ноя», «дек» are the standard Tajik (CLDR) abbreviations, not Russian; no fix needed.
- 2026-12-02: checked, not bugs: (1) uz translation in Cyrillic: QuranEnc publishes every Uzbek edition (sadiq, rwwad, mansour) in Cyrillic only, its terms forbid transliterating, and the Latin Sodiq (quran.com 55) has no license (TRANSLATION_LICENSES.md); note: `uzbek_sadiq` is missing from QuranEnc's API list (77 editions) though its page is live. (2) tr iOS shows 23 Cemaziyelahir: the TR calendar group (Aladhan DIYANET) matches Diyanet's site for 2026-12-02 (23 Cemaziyelahir 1448); Umm al-Qura gives 22. Android tr shows 22 because the emulator region is not TR (the group follows the region, not the language).
- 2026-12-02 (owner asked to pick the 8 by data and trends): new order. Play: feed, memory, listen, today, quiz, plan, daily, report. App Store: feed, memory, follow, listen, today, plan, daily, report. Why: only ~9% of visitors swipe the gallery (AppsFlyer), so the first 3 carry it; voice checking is what the niche wants (Tarteel, Hifz AI; IOS_PRO_PLAN §11.2 asks for follow + check as the first frames); listening was the heaviest habit in 1.x (≈77 plays per person, FEATURE_USAGE_REPORT); report 1 user and widget 1 tap → last; feed stays first (owner decision). Next: Play Store Listing Experiment feed-first vs memory-first (roadmap test 15 Dec–18 Jan).
- 2026-12-02: A/B variant B («По памяти» first) for Play built in `play_store_assets/ab_tests/memory_first/` (phone, tablet7, tablet10 × 5 locales); how to run it in its README. Not uploaded.
- 2026-12-02: Play Console (account Tusa, app 4974638873398069903), default store listing: en-US, ru-RU, tr-TR texts from `listing/*.md` and v4 phone + 7" + 10" screenshots (8 each, in play order) saved as a DRAFT, not sent for review; it goes out together with the 2.0.1 AAB. The listing has no tg/uz languages. Feature graphic was already v4. Library names: `v4-<locale>-<format>-NN-<id>.png`.
