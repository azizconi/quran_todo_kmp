# Mixed banner set (owner 2026-12-03: "all the same style — I want variety")

The carousel shows several banners in a row. Each one must look clearly different from its neighbours
(background light/dark, colour, material, layout), while every banner stays PREMIUM (owner's top
criterion) and readable at 360×180 on a phone.

## Assignment (13 banners, 5 languages each = 65 PNGs)
| designer folder | style | banners |
|---|---|---|
| d1 | Lantern night (dark, as now) | ramadan, memory_mode |
| d1 | Lantern DAWN: light ivory/cream paper, soft morning light, deep-green ink arch, gold hairlines (a daytime sibling, not the night one) | lesson, feed, report |
| d4 | Dimensional glass (dark room, glass objects) — vary the colour per banner: emerald, deep teal, warm amber | listen, follow, wallpaper |
| d2 | Measured Gold illumination (medallion / ogee lattice, gold leaf) — vary the field: lapis, emerald, aubergine/deep plum | hifz_plus, meaning, plan |
| d3 | Monumental calligraphy, premium (flat rich field, huge tone-on-tone Arabic word, gold nuqta) — vary fields: saffron/ochre light field, ivory, ink | tajweed, quiz |

Mix layouts too where your style allows: text left / motif right is fine, but at least one banner per
designer should use a different composition (text right, centred word, motif bleeding behind text).

## Copy
`FEATURE_COPY.json` next to this file: {key: {lang: {word, sub1, sub2}}}. Use exactly; never add words.
Big `word` + accent dot; sub1 and sub2 as two short lines (sub1 neutral, sub2 accent). Ramadan has
no sub2. Arabic words allowed: درس حفظ ختم اقرأ تجويد تفسير آية رمضان قلب (single words only, no ayah text).

## Motif hints (inside your style)
lesson: three stacked bars (new / recent / review) · memory_mode: hidden lines + sound wave ·
plan: arc of days with a finish marker (must not look like a loading spinner) · follow: text lines with
one lit line · listen: echo rings / reciter wave · tajweed: Arabic-like strokes with a few tajweed
colours · meaning: Arabic line over translation lines · report: sheet with a rising bar chart ·
wallpaper: phone slab with one calligraphy word (no clock text) · feed: stacked ayah cards sliding up ·
quiz: two similar lines, one word lit differently · hifz_plus: 12-lobed medallion with a small «+» ·
ramadan: crescent (no star).

## Hard rules (unchanged)
No stars / sparkles / dots-as-stars / 8-fold rosettes. No ayah text. No "free/no ads". Top-right 15%×22%
empty (close-button zone kept clean). Nothing clipped or overlapping; auto-shrink headline (min 112px)
and subline (min 40px) before wrapping. 1200×600 PNG.

## Output
Write to `…/scratchpad/banners/mix/<key>_<lang>.png` (create the folder; only your keys).
Look at every ru PNG and the longest language of each key yourself; fix problems. Report briefly:
files, what shrank, weak spots. No git, no Gradle.
