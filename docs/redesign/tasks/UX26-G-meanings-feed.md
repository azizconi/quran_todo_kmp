# UX26-G: «Смыслы: аят за аятом», the former translation feed (wave 1, both platforms)

Read first:
- `docs/redesign/tasks/UX26-RULES.md`;
- `docs/redesign/UX26_DESIGN_RULES.md`, especially §1, §4 and §5;
- the «Смыслы» part of §4 of `docs/redesign/UX26_PLAN.md`.

## Already in place

Packages A, B and C are merged, plus the base commit.

**From C (iOS):**
- `router.feed: FeedRequest?` is a full-screen cover in `MainTabs`. It calls `FeedScreen(onClose:onOpenReader:)` and is marked `// UX26-G: pass request`. Change that single call to pass the request; it is your only allowed edit in `MainTabs.swift`.
- `FeedRequest(surah:ayah:pick:)`. `pick: true` means: open the surah and ayah picker first.

**From the base commit:**
- iOS: a placeholder `FeedEntryCard()` in `Features/Feed/FeedEntryRow.swift`. Replace its body; keep the init argument-free.
- Android:
  - `Dest.Feed(surah, ayah, pick)`;
  - `MainTabActions.openFeed: (Dest.Feed) -> Unit`;
  - a placeholder `FeedEntryCard(onOpen: (Dest.Feed) -> Unit, modifier)` in `ui/feed/FeedEntryCard.kt`. Replace its body; keep the signature.
- Package H places both cards on the Quran tab and wires `onOpen`.

**Other contracts:**
- `DeepLinkKind.FEED` with an optional surah and ayah.
- The `FeaturesCopy` MEANINGS texts.
- From B: `QhBottomBar`, `FeatureIntroSheet` and `.qhReadingSurface()`.

## The problem to solve

The owner's words: «Читать перевод лентой» is incomprehensible.
- A tap opens an unexpected surah. The feed starts at the saved `feed_index`, or on first use at the reader's last-read ayah, and nothing shows where.
- There is no way to go to a specific surah. `FeedViewModel.jumpTo(surah, ayah)` exists, but nothing calls it.
- The right-edge icons have no labels.

The research fix: name the content, show the place, and label every action. Then the screen explains itself, with no explanation sheet.

## You own

- iOS: `iosApp/iosApp/Features/Feed/**`.
- Shared Kotlin: `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/feed/**` and its tests.
- Copy: `ui/i18n/FeedCopy.kt`.
- Android: `composeApp/src/androidMain/kotlin/tj/app/quran_todo/ui/feed/**`.
- Not in your scope: the Android reader's «Смыслы с этого аята» entry, which package J adds.

## Tasks

### 1. Name

The full name is «Смыслы: аят за аятом»; on buttons the short form is «Смыслы».

| Language | Full name | Short |
|---|---|---|
| EN | Meanings: ayah by ayah | Meanings |
| TG | Маъноҳо: оят ба оят | Маъноҳо |
| UZ | Ma'nolar: oyatma-oyat | Ma'nolar |
| TR | Meâller: ayet ayet | Meâller |

- Update every user-visible string in `FeedCopy`.
- Mark tg/uz/tr for native review.
- «Перевод смыслов» is the title of the edition choice; «Перевод» goes on buttons (design rules §4).

### 2. Start point (shared Kotlin)

- `FeedViewModel` gets `start(surah: Int?, ayah: Int?)`. Null means: continue from `feed_index`, or from 1:1 on first use. Never use the reader's last-read silently.
- Expose `startLabel(language)`: «Продолжить · Аль-Бакара, 2:255» or «С начала · Аль-Фатиха».
- Expose `currentPlace` (surah, ayah, juz, percent) for the title.
- Keep `jumpTo` and test it.

### 3. iOS `FeedScreen(request:)`

- **Bar.** A `NavigationStack` with an inline bar.
  - The principal title is a button «Аль-Бакара ▾» with the second line «2:255 · джуз 3 · 12%», which scales.
  - It opens the existing GoTo sheet content: the surah and ayah pickers in `Features/Reader`. Reuse them, don't copy them. The choice calls `jumpTo`.
  - When `request.pick` is true, the sheet opens right away.
- **Close.** `xmark` in `.cancellationAction`.
- **«⋯» menu.**
  - «Отметить хатм до страницы N»;
  - «Как это работает», which opens the MEANINGS `FeatureIntroSheet`. There is no automatic intro: the name, the place in the title and the labelled bar explain the screen.
- **Bottom bar.** `QhBottomBar` with labelled actions:
  - «Слушать»;
  - «Перевод вслух» (Hifz+ badge);
  - «Обои»;
  - «В тексте», which opens the reader at the current ayah and closes the cover.

  The bar replaces the unlabelled right-edge column. «Перевод вслух» keeps speaking with the screen locked, since the app has the audio background mode; check the audio session category.
- **Khatm.** Drop the touch-only `FeedEdge` bubble; the information is in the subtitle now. Keep a thin vertical progress indicator only if it costs nothing, and never as the only place for the information.
- **Reading.**
  - Use `.qhReadingSurface()` for the page.
  - Use the `ReadingPrefs` sizes for the Arabic and the translation; the translation keeps its ×1.35 and goes through `.qhText(... .sized(...))`, so it follows Dynamic Type.
  - Keep the footnote styling and the speech stripping from the 27.11 fix.
- **No TipKit tip.**

### 4. iOS entry card (`FeedEntryCard()` in `Features/Feed/FeedEntryRow.swift`)

- The title is «Смыслы: аят за аятом».
- The one-line description in plain words: «Перевод смыслов по одному аяту на экран». Put it in `FeedCopy`.
- Two actions:
  - **primary**, «Продолжить · <place>» or «Начать · Аль-Фатиха», sets `router.feed = FeedRequest(surah: nil, ayah: nil)`;
  - **secondary**, «Выбрать суру», sets `router.feed = FeedRequest(surah: nil, ayah: nil, pick: true)`.
- System look: a `Section` content view that sits well inside H's `List`. No custom card background; if a background is needed, use one solid surface without glass.

### 5. Android

The same changes in `ui/feed/FeedScreen.kt`:
- a top app bar title button «Аль-Бакара ▾» with the second line; it opens the existing GoTo sheet, and opens it right away when `route.pick` is true;
- a bottom bar with labelled actions: «Слушать», «Перевод вслух» (free on Android), «Поделиться» (instead of «Обои», as today) and «В тексте»;
- `Dest.Feed(surah, ayah)` honoured;
- a «⋯» menu with «Как это работает»;
- the real `FeedEntryCard`, with the same two actions through `onOpen(Dest.Feed(...))`.

## Done when

- The common build/test command passes, with the feed tests updated and new tests for `start`, `startLabel` and the pick flow.
- The iOS build passes.
- The report includes:
  - the start-point rules;
  - a screenshot list for the orchestrator;
  - the four questions for «Смыслы».
