# UX26-B: iOS design system goes native (wave 0, parallel with A)

Read `docs/redesign/tasks/UX26-RULES.md` first, then §2 and §3 of `docs/redesign/UX26_PLAN.md`.

**Goal:** screens outside the reading surfaces look like a stock iOS 26 app, without editing their call sites. That means system backgrounds, system label colours, SF Pro text styles, system controls, and Liquid Glass on bars and floating controls, with the palette's primary as the accent. Reading surfaces keep the palette's paper and ink: the reader, the mushaf, the lesson passages and the feed page.

The technique: re-implement each existing component under its current API on top of the system one. Then all call sites (137 `QhButton`, 52 `QhCard`, 16 segmented controls…) become native at once. Do not convert screens to `List`/`Form`; the wave-1 packages do that.

## You own

- `iosApp/iosApp/DesignSystem/**`
- `iosApp/iosApp/App/QuranHifzApp.swift`
- `iosApp/iosApp/App/AppEnvironment.swift`

**Exception:** you may add one line `.qhReadingSurface()` at the root of the body of `Features/Reader/ReaderScreen.swift`, `Features/Mushaf/MushafScreen.swift`, `Features/Feed/FeedScreen.swift` and `Features/Lesson/LessonScreen.swift`, and nothing else in those files. Report it.

## Tasks

### 1. Colours: system chrome, paper only on reading surfaces

`QhThemeRoot` (`DesignSystem/QhTheme.swift`) provides `\.qh`.

1. Add a chrome variant of `QhColors`. Map the tokens used as backgrounds and text to dynamic system colours: background → `systemGroupedBackground`, surface → `secondarySystemGroupedBackground`, surfaceMuted → `tertiarySystemFill`, ink → `label`, inkSecondary → `secondaryLabel`, inkTertiary → `tertiaryLabel`, hairline → `separator`, and so on.
2. Keep the brand tokens from the palette: primary, onPrimary, gold, accent tints, and the status colours.
3. Add `.qhReadingSurface()`, a modifier that sets `\.qh` back to the full paper palette for its subtree.
4. `QhThemeRoot` uses the chrome variant by default.
5. Check contrast in light and dark for every palette: text ≥ 4.5:1 on its background, and primary on surface ≥ 3:1 for controls.

### 2. Typography: system text styles (SF Pro)

`DesignSystem/QhTypography.swift`:

1. Map each `QhTextStyle` step to `Font.system(<TextStyle>, weight:)`, with larger bases:
   - display → `.largeTitle`
   - headline → `.title`
   - title1 → `.title2`
   - title2 → `.headline`
   - body → `.body` (17)
   - callout → `.callout` (16)
   - label → `.subheadline`
   - overline → `.caption`
2. Keep `@ScaledMetric` line spacing.
3. Keep the Arabic faces as they are (`qhArabic`, `quranInline`…).
4. Leave the Manrope files in the bundle (the sweep removes them).
5. Honour `legibilityWeight == .bold` (system fonts do it automatically).

### 3. Icons scale with text

Add `qhIcon(_ size: CGFloat, weight:, relativeTo: Font.TextStyle = .body)`, a `@ScaledMetric`-backed `.font(.system(size:weight:))`. Convert the `.font(.system(size:))` icon sites inside `DesignSystem/**`. Other packages convert their own.

### 4. Components on top of system controls (same public API)

| Component | Change |
|---|---|
| `QhButton` (`Components/Buttons.swift`) | `Button` with `.borderedProminent` (primary), `.bordered` (tonal/secondary), `.borderless` (text), danger = prominent with a red tint; `.controlSize` per size; `.buttonBorderShape(.capsule)`; loading = `ProgressView` in the label; `fullWidth` keeps working. Environment flag `qhInBar`: when true, on iOS 26 use `.glassProminent` / `.glass`. |
| `QhIconButton` | `Button` + `Label(...).labelStyle(.iconOnly)`, `.bordered`, `.buttonBorderShape(.circle)` when filled, `.borderless` otherwise; at least 44×44. |
| `QhIconLabelButton`, `QhLargeTopBar`, `QhLargeTitleScroll`, `QhSheetHeader`, `QhSearchField`, `QhInlineHint` | Keep them working and add `@available(*, deprecated, message: "UX26: use <system replacement>")`. |
| `QhSegmentedControl` | `Picker(selection:) { ... }.pickerStyle(.segmented)` with the same binding API. Remove the xxxLarge growth cap. If an option list is longer than 5 or labels overflow at accessibility sizes, fall back to a `Menu` picker. |
| `QhSwitchRow` | A system `Toggle` with label and description. Keep the whole row tappable in cards. Inside `List`/`Form` it must look like a normal row. |
| `QhNavRow` | A `Button` row with a trailing chevron that reads as a navigation row in a `Form`. |
| `QhValueRow` | `LabeledContent`. |
| `QhIconTile` | Optional, smaller: the iOS Settings style rounded-square tile. |
| `QhCard` (`Components/Surfaces.swift`) | When the environment flag `qhInList` is true, draw no background or padding (the List row provides it). Otherwise use the `surface` token with a continuous corner radius of 20, and no shadow on iOS 26. |
| `qhSheet` (`Components/Sheets.swift`) | A system `.sheet` whose content sits in a `NavigationStack`, with an optional title (`navigationTitle`, inline) and a «Готово» button in `.confirmationAction`. Take the label from the shared copy the app already uses for done/close; if none exists, use the system `Button(role: .close)` on iOS 26 and an `xmark` button labelled from A11yCopy below 26. Drop the custom fill and 28 pt corners, so the system sheet background (glass on 26) shows. Keep `detents`. |
| `.pressable` (`Pressable.swift`, 47 uses) | Back it with a real `Button` and a custom `ButtonStyle` keeping the press scale and highlight, so VoiceOver gets the button trait and actions. |
| `QhEmptyState` | `ContentUnavailableView` (iOS 17). |
| `Skeleton` | Keep it, but give one accessibility label for the whole group (`A11yCopy` loading) instead of one per bar. |
| Toast | A glass capsule on iOS 26, `.regularMaterial` capsule below. |

Keep the palette swatches, Ornaments, Calligraphy, Celebration, CircularReveal, ArabesqueLattice and `AyahRosette`. For `AyahRosette`, replace the 8-petal rosette with a simple circle ring with the number (owner decision: nothing star-like).

### 5. New building blocks (used by wave-1 packages)

All generic: they take strings and closures and do not depend on any Copy file.

- **`QhBottomBar<Content>`:** a container for bottom controls, used with `.safeAreaInset(edge: .bottom)`. On iOS 26 it is a `GlassEffectContainer` with a glass capsule or rounded rect; below 26, `.bar` material with a top hairline. It sets `qhInBar = true` for its children.
- **`.qhGlass(in shape:)`:** `glassEffect` on 26, `.regularMaterial` fill below.
- **`FeatureIntroSheet`:**
  - Init: `(icon: String, title: String, oneLine: String, steps: [String], startLabel: String, secondaryLabel: String? = nil, onStart: () -> Void)`.
  - Content: an SF Symbol in a tinted circle, the title, the one line, three numbered steps (`1`, `2`, `3` in circles), a prominent start button, and an optional text button.
  - Presentation: `.presentationDetents([.medium, .large])`, scrolls at large text sizes.
  - Add a view modifier `.qhFeatureIntro(id: String, isPresented:..., content:)`, or a helper the packages can call that shows it once. The "seen" flag will be `IosUi.shared.uiPrefs.isFeatureIntroSeen(id:)` / `markFeatureIntroSeen(id:)` from package A. Until A is merged, keep the flag behind a tiny protocol or closure parameters, so you need no symbols that don't exist yet.
- **`ReadingPreview`:**
  - Init: `(uiSample: String, arabic: String, face: <the existing reading face type>, arabicSize: CGFloat, translation: String?, translationSize: CGFloat)`.
  - Content: the UI sample line in body style, the Arabic RTL in the chosen face and size, and the translation at its size, with footnote marks styled the way the reader does (reuse the reader's helper if it lives in a shared place; otherwise accept an `AttributedString`).
  - It sits on a reading surface (`.qhReadingSurface()`).
- **`Tips.swift` (TipKit, iOS 17):**
  - `QhTips.configure()`, called once at app start in `QuranHifzApp.swift`;
  - `QhTips.requestReset()`, which sets a flag so the next launch calls `Tips.resetDatastore()` before `configure()`;
  - a generic `struct QhTextTip: Tip` with `id`, title, message and optional SF Symbol, created by packages from their Copy strings.

### 6. Text size (in-app step on top of the system Dynamic Type)

- **Modifier `.qhTextSize(step: Int)`.** It reads the outer `@Environment(\.dynamicTypeSize)` and applies `.dynamicTypeSize(shifted)`, where `shifted` is the system size moved up by `step` along `DynamicTypeSize.allCases`, capped at `.accessibility5`.
- **Apply it in `QuranHifzApp.swift` (or `QhThemeRoot`).** Read the step from a closure or observable for now, defaulting to 0. After package A merges, the orchestrator wires it to `UiPrefs.uiTextStep` (one line). Put the line `// UX26: step from UiPrefs.uiTextStep after A` exactly where it goes.
- **UIKit-hosted views.** They read the trait collection, so they don't see the step: the mushaf `TouchCatcher`, any `UIViewRepresentable`, and the `SwipeBackGate`. List them in the report.

### 7. Navigation style

`qhNavigationStyle()` (`Components/TopBars.swift`):
- On iOS 26, stop painting the bar background, so the system scroll-edge glass shows.
- On every version, stop painting the page background; system grouped background is the default.
- Keep `.toolbarColorScheme` behaviour only if needed for the paper reading screens.

### 8. Catalog

Update `DesignCatalogView.swift` so every component above appears. It is the place the orchestrator screenshots to check the components in light, dark and AX sizes.

## Done when

- The iOS build passes. Deprecation warnings are fine; errors are not.
- `./gradlew :composeApp:compileKotlinIosSimulatorArm64` still passes (you should not touch Kotlin).
- In the report, list:
  - every public API you changed, with its behaviour change;
  - the deprecated components with their remaining call-site counts;
  - anything that will look odd until a wave-1 package converts its screen.
