# Banner style brief (shared by all designers)

## What
Promo banners for the app "Quran Hifz" (Quran memorization, iOS + Android). One banner sits on the
main "Today" screen as a **photo** (a picture, 2:1, 1200×600 px source). It advertises a feature,
an offer or news (e.g. Ramadan is near). The whole picture is the button. The owner rejected three
safe directions (dark store-like card, green app card, light ivory card) as boring. They want
something **very interesting and cool** — museum-grade craft, not a template.

## Method: canvas-design skill (follow it)
1. Write a design philosophy (.md, 4–6 paragraphs): name the movement (1–2 words), describe space,
   form, colour, scale, rhythm, composition, hierarchy. Stress master-level craftsmanship.
2. Find the subtle reference inside the subject (Quran memorization: the heart keeps what the eye
   no longer sees; recitation; the night; the page; the voice), weave it in quietly.
3. Express it on the canvas: 90% visual, 10% essential text. Repeating patterns and perfect shapes.
   Nothing overlaps, nothing falls off the edge, generous margins.
4. Second pass: do not add more, refine what is there until it is pristine.

## Hard constraints (owner rules — breaking any = rejected)
- **No star shapes anywhere**: no 5/6/8-point stars, no khatam / rub el hizb rosettes, no
  sparkles, no twinkles, no crescent-with-star, no starry sky dots. Allowed ornament: Amiri Quran
  calligraphy, the mihrab arch, a 12-lobed medallion, ogee lattice, rhombus, lines, circles, light.
- No people, faces, animals. No Quran ayah text used as decoration (never crop, overlay or distort
  ayah text). Arabic calligraphy only of single words like رمضان, حفظ, قلب.
- Never write "free", "no ads", "бесплатно", "без рекламы".
- Words: one big word or a very short headline (1–3 words) + at most one short line (3–8 words).
- The **top-right corner** (right 15% × top 22%) holds the app's close button (a 30pt dark circle):
  keep it empty and calm (no text, no key detail there).
- On a phone the picture is shown about **360×180 pt** with corners rounded 26 pt. Everything must
  read at that size: the big word ≥ ~22% of the height; the small line ≥ ~7% of the height.
- One design system that works for **any** banner: same grid, type, treatment; only the word, the
  visual motif and maybe the accent colour change.
- Brand palette to respect or reinterpret boldly: ivory #FAF7F1, primary green #0E6B52 (light
  #58CDA2), gold #A97B2C / #DDB76A, ink #16201C. Store style the owner liked: very dark #050E0C,
  one huge word ending in a coloured dot, two-line subtitle (white, then accent colour).
- The owner likes: visual-first, modern, plain short words, HIG/M3 quality.

## Texts (render with these exactly)
Banner A — Ramadan is coming (news / offer):
- ru: «Рамадан близко» / line «Подготовьтесь к Рамадану»
- en: «Ramadan is near» / line «Get ready for Ramadan»
- tg: «Рамазон наздик» / line «Ба Рамазон омода шавед»
Banner B — feature «По памяти» (read aloud with ayahs hidden; the app listens and opens each ayah
when you recite it, marks mistakes):
- ru: «По памяти» / line «Читайте — приложение слушает»
- en: «From memory» / line «Recite — the app listens»
- tr: «Ezberden» / line «Okuyun — uygulama dinler»
(uz name: «Yoddan», tg name: «Аз ёд» — no need to render.)

## Deliverables (in your own folder only)
- `philosophy.md`
- `banner.html` (or a small set of html files) — one template, text and motif switched by URL
  query or by separate files; fonts from Google Fonts `<link>` or the local Amiri Quran font at
  `/Users/azizjon/projects/quran_todo_kmp/composeApp/src/commonMain/composeResources/font/amiri_quran.ttf`
  (use it via `@font-face { src: url('file:///…') }`). Do not download other files.
- PNG renders at 1200×600: `A_ru.png`, `A_en.png`, `A_tg.png`, `B_ru.png`, `B_en.png`, `B_tr.png`.
- `phone.png`: one mock of a phone-width Today screen (~390 px wide, ivory #FAF7F1 background)
  with banner A_ru placed as a 2:1 card with 26px corners and a 30px dark close circle top-right,
  so the judge sees the real size.
- Render with headless Chrome, e.g.:
  `"/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless=new --hide-scrollbars --force-device-scale-factor=1 --window-size=1200,600 --virtual-time-budget=4000 --screenshot=OUT.png "file:///…/banner.html?b=A&l=ru"`
- Look at every PNG yourself (Read tool) and fix anything clipped, overlapping, crowded or weak.
  Do two refinement passes.
- No git, no Gradle, no edits to the repo. Only write in your folder.

## Report back (short)
Movement name, 3 sentences on the idea, the file paths, and honest weak points.
