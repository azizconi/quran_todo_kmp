# «Сегодня» v2: один день, один следующий шаг

Owner approved 2026-12-04. Mockup (source of truth for the look): https://claude.ai/artifact/U34AWDBAHoKnFTy82KkXyL
(4 artboards: morning 0 of 3, evening 2 of 3, all done, reader-only at night).

## Why

Current Today: a half-screen banner first; the lesson shown twice (ring «Урок 0 из 15 мин» + card «Урок на сегодня»); cards
with no order (lesson, continue, Friday); nothing that brings the person back tomorrow; «Изменить» as the loudest word on top.

## Screen, top to bottom (phone)

1. **Header.** Row: date line (weekday · Hijri, as today) left; a round 40 pt «⋯» button right (menu: «Изменить экран» → edit mode,
   «Мои цели» → goals sheet). This replaces the «Изменить» text button (in edit mode the row keeps «+» and «Готово» as now).
   Below: large title «Сегодня» left, the **horizon arch** right (46×56 pt), hidden at accessibility text sizes.
2. **Hero «Сейчас»** — one big card with the next step of the plan (see `DayHeroUi`). Background: the "hero" colour (light
   `#0E6B52`, dark `#10392C`), text white / `#D5EBDF` / label `#BDEFD9` (dark: `#BDEFD9` labels). Radius 28. Content:
   - label row: «Сейчас · шаг 1 из 3» (or «Остался 1 шаг» when it is the last one) left, «≈15 мин» right (when minutes known);
   - title (24 pt bold) + one subtitle line (17 pt);
   - for READ / MEANING with a target: a 6 pt progress bar (gold fill `#DDB76A` on white 18%);
   - one line of Arabic (the step's first ayah, mushaf font as the app uses for the continue card, ~32 pt, one line, ellipsis);
   - one full-width button, platform large height (iOS controlSize .large ≈ 50, Android 48–56 dp), cream `#FAF7F1` fill, primary text.
   - faint double arch line art in the top-right corner (opacity 0.10) — optional decoration, no stars.
   Modes: `STEP` (above), `ALL_DONE` (light primaryContainer card: arch with a check mark, «День выполнен», one line listing the
   steps, a chip «5 дней подряд», a filled primary button «Читать дальше» → continue reading), `CONTINUE` (no plan steps: «Продолжить»,
   surah · ayah, Arabic line, button «Читать»).
3. **«План на день»** — section title + «N из M» right (primary colour when > 0). White card r26, one row per step (min 64 pt):
   status mark 28 pt (empty circle `hairline`-ish stroke / current = primaryContainer fill + primary stroke + dot / partial = ring
   arc / done = filled primary circle with white check), title 17 semibold, subtitle 15 secondary, chevron. Done rows: muted title,
   subtitle «готово», no chevron. Rows are joined by a 2 pt vertical line between marks (primary when the upper step is done).
   The **season row** (Friday Al-Kahf, Ramadan, Eid … — the existing `SeasonHomeCard` data) is the last row after a hairline:
   gold 28 pt tile with a small arch, title, «По желанию» subtitle, chevron; its dismiss stays available (context menu / swipe or a
   small × as today).
   When the plan is all done the card collapses to one row «План на день · 3 из 3» (three overlapped green dots), tap expands.
4. **Week** — white card: «4 дня подряд» (or «Неделя» when streak 0) left, «Неделя» right; 7 circles (32 pt) for the last 7 days
   ending today, weekday initials below (12 pt); done = filled primary; not done = `surfaceMuted`; today = ring arc of the day's
   fraction (dashed outline when 0), bold primary label.
5. **Ayah of the day** — the existing DAY_AYAH card restyled as in the mockup (gold small caps label «Аят дня», reference right,
   Arabic 2 lines right-aligned, translation 3 lines, buttons «Слушать», «Тафсир», share icon). Shown only if DAY_AYAH is in the
   person's cards. In ALL_DONE mode it moves **above** the plan (the reward).
6. **The person's other cards** in their order: every library card except LESSON, CONTINUE, REVIEW (the plan and hero replace them)
   and DAY_AYAH (fixed place above). Existing card views, unchanged.
7. Ayah-notification offer (as now), then **banners** — the carousel moves here, smaller (height ~112–120 pt).
8. The goal strip (rings) is no longer drawn on Today; goals sheet opens from «⋯ → Мои цели» and from the plan title.

Edit mode stays as it is (list of all cards, reorder, remove, add, show-tab toggle).
Wide windows (iPad / foldables): landscape — left column header + hero + plan, right column week + ayah + other cards + banners;
portrait — the phone column capped at the adaptive content width.

### Horizon arch (46×56, viewBox 0 0 64 78)
Arch path `M6 78 V34 Q6 12 32 4 Q58 12 58 34 V78 Z`, clipped content, outline stroke 2.
- DAWN: fill `#F3E7CA`, sun circle (32,58) r13 `#D9A441`, ground rect y58 `#E9DCB8`, horizon line `#A97B2C`, outline `#A97B2C`.
- DAY: fill `#E6F1EC`, sun (32,34) r11 `#D9A441`, ground y60 `#D5EBDF`, outline `#0E6B52`.
- SUNSET: fill `#F6DDD3`, sun (32,60) r14 `#C9683F`, ground y60 `#EFC9B8`, line + outline `#B4573A`.
- NIGHT: fill `#16332B`, crescent `M38 30 a12 12 0 1 1 -12 -14 a9.5 9.5 0 1 0 12 14 Z` `#F3E7CA`, ground y62 `#0F2620`, outline `#0E6B52`.
**No stars, ever** (owner rule). Dark theme: same colours are fine (they sit on their own fill). Cross-fade when the phase changes.

## Shared model (commonMain `ui/today`)

```kotlin
enum class DayStepKind { NEW, REVIEW, READ, MEANING, MAKE_PLAN }

@Immutable data class DayStepUi(
    val kind: DayStepKind,
    val done: Boolean,
    val fraction: Float,          // 0..1 (1 when done)
    val current: Int = 0,         // pages / ayahs / passages done
    val target: Int = 0,          // pages / ayahs / passages in all
    val minutes: Int = 0,         // minutes left (NEW, REVIEW); 0 = unknown
    val surah: Int? = null,       // NEW: block; REVIEW: first not-done item; READ: last-read place; MEANING: reading place
    val startAyah: Int? = null,
    val endAyah: Int? = null,
    val page: Int? = null,        // READ: mushaf page of the place
)

enum class HeroMode { STEP, ALL_DONE, CONTINUE }

@Immutable data class DayHeroUi(
    val mode: HeroMode,
    val step: DayStepUi? = null,  // STEP: the first not-done step
    val index: Int = 0,           // 1-based number of that step among the plan's steps
    val count: Int = 0,
    val arabic: String? = null,   // one ayah of the step (STEP) or of the last-read place (CONTINUE / ALL_DONE), bismillah cut
    val surah: Int = 1, val ayah: Int = 1, // CONTINUE / ALL_DONE: the last-read place
)

@Immutable data class WeekDayUi(val epochDay: Int, val weekday: Int, val done: Boolean, val isToday: Boolean, val fraction: Float)
@Immutable data class WeekUi(val days: List<WeekDayUi> = emptyList(), val streak: Int = 0)

@Immutable data class DayPlanUi(
    val steps: List<DayStepUi> = emptyList(),
    val doneCount: Int = 0,
    val allDone: Boolean = false,
    val hero: DayHeroUi = DayHeroUi(HeroMode.CONTINUE),
    val week: WeekUi = WeekUi(),
)
```
`TodayUi` gains `val plan: DayPlanUi = DayPlanUi()`.

### Rules (pure `object DayPlan` with a `build(...)`, unit-tested)
- Steps in this order: MEMORIZE steps, READ, MEANING — each only when its goal is enabled.
- MEMORIZE from `LessonPlan`: null (loading) → no steps; `paused != null` → no steps; `!hasPlan` → MAKE_PLAN (not done);
  `isEmpty` → no steps. Else: `newBlock` with state PENDING/DONE → NEW (done = DONE, minutes = ceil(estimateSeconds/60),
  surah/start/end of the block); `recent + old` not empty → REVIEW (target = count, current = done count, done = all done,
  minutes = ceil(sum of not-done estimateSeconds / 60), place = first not-done item).
- READ / MEANING: current/target/done exactly as the `GoalRings` READ / MEANING ring (so khatm "done today" counts);
  READ place = last-read position (Al-Fatiha 1 without one), page via the mushaf page lookup the app already has;
  MEANING place = the shared reading place.
- `doneCount` = done steps; `allDone` = steps not empty and all done.
- Hero: first not-done step → STEP (index, count, arabic of that step's ayah); all done → ALL_DONE; no steps → CONTINUE.
  The hero's Arabic is loaded off the main thread with one short `home.ayah` query, like `continueArabic()`.
- Week: `TodayPrefs` stores the days the plan was all done (`today_done_days`, comma epoch days, keep the newest 120).
  The VM records today as soon as `plan.allDone` (a collector, not inside `build`). `days` = 7 days ending today, oldest first;
  today's `done` = allDone, `fraction` = doneCount / steps.size (0 without steps). `streak` = consecutive done days ending today
  when today is done, else ending yesterday.

### Copy (`TodayCopy`, 5 languages ru/en/tg/uz/tr, Russian plurals via `russianPlural`)
Short plain words (owner rule: 3–8 simple words a line). Needed strings: hero labels «Сейчас · шаг {n} из {m}», «Остался 1 шаг»,
«≈{m} мин»; step titles «Урок», «Повторить», «Прочитать {n} страниц(ы)», «Понять {n} аятов», «Составить план»;
subtitles «{place} · {m} мин», «{n} отрывков · ≈{m} мин», «с {surah} {s}:{a}», «{cur} из {target}», «С переводом · {cur} из {n}»,
«Чтобы учить наизусть», «готово», «По желанию»; buttons «Начать урок», «Повторить», «Продолжить чтение», «Читать»,
«Понимать дальше», «Составить план», «Читать дальше»; «План на день», «{done} из {all}»; «День выполнен»; «{n} дней подряд»;
«Неделя»; menu «Изменить экран», «Мои цели»; weekday one/two-letter initials; accessibility labels for the step marks
(«сделано», «не сделано», «{cur} из {target}») and the week circles.

## Actions
NEW / REVIEW → open the lesson (the lesson resumes at the right block); READ → open reading at the last-read place (the existing
continue action, with its zoom transition on iOS); MEANING → the existing meaning-feed action; MAKE_PLAN → the existing "make a
plan" action of the lesson card; ALL_DONE button → continue reading. Analytics (`Track.tap` / Android equivalent):
`today_hero_<kind>`, `today_step_<kind>`, `today_hero_done`, `today_hero_continue`, `today_more_edit`, `today_more_goals`,
`today_plan_expand`, `today_season_row`.

## Motion
Hero content cross-fades + slight slide when the step changes (spring, `QhMotion.snappy`); a step's mark fills with a short
spring and the success haptic once; the week's today ring animates its arc; ALL_DONE plays the existing all-done celebration once a
day (`allDoneCelebrated` / `markAllDoneCelebrated`). Reduce motion: fades only.

## Packages
- **S (shared):** model + `DayPlan.build` + week store + VM wiring + copy + host tests (`androidHostTest`).
- **I (iOS):** `TodayScreen` + new views (`TodayHero`, `DayPlanCard`, `WeekCard`, `HorizonArch`, restyled ayah card), wide layout.
- **A (Android):** the same in Compose.
I and A start after S is merged into `develop`.
