# TF-Android — new «Текст и шрифт» screen on Android

Design (approved by the owner 2026-12-03): canvas https://claude.ai/artifact/4AmtnxU7Y1nFeazA31K5Ma (artboard 5 is Android),
plan `docs/redesign/TEXT_FONT_REDESIGN.md` (read it first, sections 2–4 are the spec). Shared words are already in
`SettingsFormCopy` (commit 898b9fb6): `sizeTab`, `fontTitle`, `separately`, `customSize`, `menusTitle`, `arabicTitle`,
`translationTitle`, `reset`, `resetDone`, `undo`, `smaller`, `larger`, `ladderName(i)`, `fontName(style)`, `fontHint(style)`.

## Rewrite `composeApp/src/androidMain/kotlin/tj/app/quran_todo/ui/settings/TextSizeScreen.kt`

Keep the signature `TextSizeScreen(onBack: () -> Unit)` and the data sources it uses today (`UiPrefs.uiTextStep`,
`SettingsViewModel.translationTextSize`, `LocalAppSettings.readingFontSize`, `LocalReadingFontStyle(Setter)`,
`ReadingPreviewSource.translation`, `ReaderPreviewCard`). Layout, top to bottom (no scrolling form):

1. M3 small top app bar (not the large collapsing one): back arrow, title `form.textAndFont` left-aligned, `TextButton(form.reset)`
   right — `primary` when anything differs from defaults (ladder step 2 = `TextPresets.NORMAL`, uiStep 0, default font),
   disabled otherwise. Reset sets all defaults and shows a snackbar «`resetDone`» with action `undo` (5 s) restoring the previous
   values (ui step, Arabic, translation, font).
2. Page preview: `ReaderPreviewCard` (drop the `uiSample` line) filling all free height (`weight(1f)`), `bgGrouped` behind,
   16 dp side padding; scrolls inside itself when taller, with a bottom fade (`graphicsLayer` + `drawWithContent` gradient mask
   over the last ~18 %).
3. Bottom panel: `QhTheme.colors.surface`, top corners 28 dp, soft shadow (light) / hairline (dark), padding 16 top / 20 sides,
   plus navigation-bar inset. Contents:
   - M3 `SingleChoiceSegmentedButtonRow` with two `SegmentedButton`s: `form.sizeTab`, `form.fontTitle` (check icon on the
     selected one is the M3 default; height 40 dp). Tab state in `rememberSaveable`.
   - **Size tab**: centered name (titleLarge-ish, semibold): `form.ladderName(i)` for the matched step of `TextPresets.ladder`
     (exact match of uiStep, arabic, translation), or `form.customSize` if none matches. Row below: 48 dp round tonal button «A»
     small, M3 `Slider(value = index, valueRange = 0f..8f, steps = 7)` with tick marks (custom `track` drawing ticks is fine),
     48 dp round button «A» large; buttons disabled at the ends. Moving the slider applies the ladder step: ui step, Arabic and
     translation together (same writes as today's preset buttons). When custom, the thumb sits at the nearest step by Arabic size
     and the name says `customSize`. TalkBack: slider `stateDescription` = the name. Haptic tick on each step (`LocalHaptics`).
     Preview text size animates (`animateFloatAsState`, snap under `LocalReducedMotion`).
   - `TextButton` «`form.separately`» with a chevron that rotates; collapsed by default (`rememberSaveable`). Expanded: a 16 dp
     rounded container in `surfaceMuted` with three rows (min 56 dp): label (`arabicTitle`, `translationTitle`, `menusTitle`) and a
     pill stepper `[−] value [+]` (48 dp touch targets, tabular value ≥ 56 dp). Values in % of normal: Arabic `size*100/32`
     (±2, `ReadingSizes.MIN..MAX`), translation `size*100/18` (±1, `TRANSLATION_MIN..MAX`), menus `100 + step*10` %
     (0..`UI_TEXT_STEP_MAX`). Content descriptions from title + `smaller`/`larger`.
   - **Font tab**: `LazyVerticalGrid`/`FlowRow` 4 columns, spacing 8 dp, 7 tiles 86 dp high, corner 16 dp: «بِسْمِ» at 26 sp in
     that font (RTL), `form.fontName(style)` 12 sp semibold below. Selected: `primaryContainer` + 2 dp `primary` border, caption
     primary; others `surfaceMuted`. `Modifier.selectable(role = Role.RadioButton)`. Tap sets the style, haptic, preview
     cross-fades (`Crossfade`). Under the grid one centered line `form.fontHint(selected)` in `inkSecondary`.
   - Panel height animates between tabs and when «separately» opens (`animateContentSize`).
4. The floating tab pill must not cover this screen. Find how other pushed settings screens hide it; if hiding needs a change in
   `ui/QuranHifzApp.kt`, make it the smallest possible change and say so in the report (another session edits that file too).
5. fontScale 2: the panel content scrolls inside a box capped at ~60 % of the height; the grid becomes 2 columns.
6. Analytics: use the existing `tracked` helper; events `text_size_step`, `text_size_tab`, `text_size_fine_open`,
   `settings_set_style`, `text_size_reset`, `text_size_undo`.

Remove the old presets / app text / Arabic / translation sections and the reset rows, and any helpers that become unused.
Colours, type and spacing only from `QhTheme` / `QhSpacing` (no hard-coded hex). No star shapes. Do not touch iOS files or shared
Kotlin files other than what this screen alone uses.

## Work rules
- You are in a git worktree created from an old commit. FIRST run `git reset --hard develop` and check `git log -1` shows
  `898b9fb6` or later. A worktree has no `local.properties`: `export ANDROID_HOME=/Users/azizjon/Library/Android/sdk`.
- Compile with `./gradlew :composeApp:compileAndroidMain` (if the first run fails with `[ksp] Cannot use unbound generics`, run it
  again). Then `./gradlew :androidApp:installDebug` once, on the emulator `DoruIman_API_35`
  (`$ANDROID_HOME/emulator/emulator -avd DoruIman_API_35 -no-window -no-snapshot-save -no-boot-anim &`, adb at
  `$ANDROID_HOME/platform-tools/adb`). Open the screen with
  `adb shell am start -a android.intent.action.VIEW -d quranhifz://settings/text`. Screenshot
  (`adb exec-out screencap -p -d $(adb shell dumpsys SurfaceFlinger --display-id | head -1 | awk '{print $2}') > file.png`):
  both tabs, «separately» open, dark (`adb shell cmd uimode night yes`, then `no`), fontScale 2
  (`adb shell settings put system font_scale 2.0`, then back to `1.0`). Fix what looks wrong compared to the canvas.
- When done: kill the emulator (`adb emu kill`), commit (short lowercase message starting `android: text and font —`), then
  `rm -rf composeApp/build androidApp/build .gradle .kotlin` in the worktree. Report: commit hash, what you checked, screenshot
  paths (save them under /tmp/tf-android-shots), anything left open.
