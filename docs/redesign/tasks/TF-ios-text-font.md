# TF-iOS — new «Текст и шрифт» screen on iOS

Design (approved by the owner 2026-12-03): canvas https://claude.ai/artifact/4AmtnxU7Y1nFeazA31K5Ma, plan
`docs/redesign/TEXT_FONT_REDESIGN.md` (read it first, sections 2–4 are the spec). Shared words are already in
`SettingsFormCopy` (commit 898b9fb6): `sizeTab`, `fontTitle`, `separately`, `customSize`, `menusTitle`, `arabicTitle`,
`translationTitle`, `reset`, `resetDone`, `undo`, `smaller`, `larger`, `ladderName(i)`, `fontName(style)`, `fontHint(style)`.
On iOS `ReadingFontStyle` is the Kotlin enum (`ReadingFontStyle.entries` / `.companion.fromStorage`); `ReadingFontChoice.all`
in `SettingsParts.swift` has the same order.

## Rewrite `iosApp/iosApp/Features/Settings/TextSizeScreen.swift`

Layout, top to bottom (no `Form`, no scrolling form):
1. Navigation bar: inline title `f.textAndFont`; trailing toolbar text button `f.reset`, tinted primary when anything differs
   from defaults (ladder step 2 = `TextPresets.NORMAL` values, uiStep 0, font `ReadingPrefs` default face), `inkTertiary` and
   disabled otherwise. Reset sets all defaults and shows a small toast/capsule at the bottom «`resetDone` · `undo`» for 5 s; undo
   restores the previous four values. Keep the existing reader toolbar «Готово» working (the reader presents this screen in a
   `NavigationStack` with its own `.toolbar`, see `ReaderSheets.swift:348`): use `ToolbarItem(placement: .topBarTrailing)`
   only if it does not collide; if it does, put reset as `.topBarLeading`-free placement that still shows both — check it.
2. Page preview: `ReadingPreview` (keep it; drop the `uiSample` line if it still draws one) filling all free height between the
   bar and the panel: `bgGrouped` background, 16 pt side padding; the card scrolls inside itself when the text is taller, with a
   bottom fade (mask gradient, last ~18 %). A small caption row above the Arabic is optional — skip it unless trivial.
3. Bottom panel (`safeAreaInset(edge: .bottom)` or a VStack bottom), `qh.colors.surface`, top corners 28, soft shadow in light,
   hairline top border in dark, padding 16 top / 20 sides. Contents:
   - Native `Picker(.segmented)` with two items: `f.sizeTab`, `f.fontTitle` (state is local `@State`, default size tab).
   - **Size tab**: centered name (title3 semibold): `f.ladderName(i)` for the matched step of `TextPresets.ladder`, or
     `f.customSize` when the current (uiStep, arabic, translation) matches no step exactly. Below it a row:
     44 pt round button «A» small (footnote), a custom 9-dot scale, 44 pt round button «A» large (title2); buttons dim at the ends.
     The scale: track 4 pt, filled in primary up to the current step; 9 dots, every dot a ≥44 pt hit target; current step is a
     28 pt white thumb with a 6 pt primary ring; drag along the track snaps to steps (DragGesture), tap on a dot jumps. When the
     sizes are custom, no thumb is drawn at a step (show the thumb at the nearest step by Arabic size but hollow/neutral).
     Accessibility: the whole scale is ONE element, `.accessibilityAdjustableAction` (increment/decrement), value = the name.
     Applying a step writes all three values: `model.setUiTextStep(p.uiStep)`, `reading.setSize(p.arabic)`,
     `reading.setTranslationSize(p.translation)` (same as `model.apply(preset:)` does; reuse it if it accepts a `TextPreset`).
     Haptic `.step` on each change, soft at the ends. Size change in the preview animates (`.animation(.spring, value:)`,
     none under Reduce Motion).
   - Text button «`f.separately` ⌄» (chevron rotates), collapsed by default. Expanded: a rounded 16 pt container in
     `surfaceMuted` with three rows (min 52 pt): label left (`arabicTitle`, `translationTitle`, `menusTitle`), right a capsule
     stepper `[−] value [+]` (each button 44×36, value tabular, ≥56 pt wide). Values in percent of normal:
     Arabic `size*100/32` (step 2 per tap, range `ReadingPrefs.minSize...maxSize`), translation `size*100/18` (step 1,
     `minTranslationSize...maxTranslationSize`), menus `100 + uiStep*10` % (0...`UI_TEXT_STEP_MAX`). VoiceOver labels:
     «Арабский мельче/крупнее» built from `arabicTitle` + `smaller`/`larger`.
   - **Font tab**: grid of 4 columns (`LazyVGrid`, spacing 8), 7 tiles, each 86 pt high, corner 16: the word «بِسْمِ» in that
     font at 26 pt (RTL), `f.fontName(style)` caption 12 pt semibold below. Selected: `primaryContainer` fill + 2 pt `primary`
     border, caption `primary`; others `surfaceMuted`. Tap: `reading.setStyle(storage:)`, haptic `.segment`, preview cross-fades.
     Below the grid one centered line `f.fontHint(selected)` in `inkSecondary`. Selected tile gets `.isSelected` trait.
   - The panel height changes smoothly between tabs and when «separately» opens (spring).
4. Hide the tab bar on this screen: `.toolbar(.hidden, for: .tabBar)` (check the app's floating tab bar is a custom view —
   find how other pushed screens hide it and do the same).
5. Accessibility sizes (`dynamicTypeSize.isAccessibilitySize`): the panel content goes into a ScrollView capped at ~60 % of
   the height, preview keeps the rest. The 4-column grid becomes 2 columns.
6. Analytics: keep `Track` style; events `text_size_step`, `text_size_tab`, `text_size_fine_open`, `settings_set_style`,
   `text_size_reset`, `text_size_undo`.

Remove the old presets/appText/arabic/translation sections and the two reset rows. Keep the file's doc comment updated.
Do not edit Kotlin files, `Router.swift`, `ReaderSheets.swift` (unless the toolbar check in step 1 forces a one-line change),
`OnboardingView.swift` or any file outside `Features/Settings/` and `DesignSystem/` without a reason in your report.
Palette and spacing only from `qh.colors` / `QhSpacing` / `qh.shapes` (no hard-coded hex). No star shapes.

## Work rules
- You are in a git worktree created from an old commit. FIRST run `git reset --hard develop` and check `git log -1` shows
  `898b9fb6` or later.
- Build: build the Kotlin framework the way the Xcode project expects (the scheme's run script does it) with
  `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -destination 'platform=iOS Simulator,name=iPhone 17'
  -derivedDataPath /tmp/tf-ios-dd build` (derived data OUTSIDE the repo). After every xcodebuild run
  `git checkout -- iosApp/iosApp.xcodeproj/project.pbxproj` (xcodebuild rewrites it).
- Check on the already booted «iPhone 17» simulator only (do not create or boot other simulators): install the built app
  (`xcrun simctl install booted <app>`), open `quranhifz://settings/text`, screenshot both tabs, «separately» open, dark mode
  (`xcrun simctl ui booted appearance dark`, then back to light), and AX size. Fix what looks wrong compared to the canvas.
- When done: commit (short lowercase message starting `ios: text and font —`), then `rm -rf composeApp/build .gradle .kotlin`
  in the worktree and delete `/tmp/tf-ios-dd`. Report: commit hash, what you checked, screenshot paths, anything left open.
