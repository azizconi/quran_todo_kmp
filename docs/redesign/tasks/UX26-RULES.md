# UX26: common rules for every package

Plan: `docs/redesign/UX26_PLAN.md` (in Russian, owner-approved 27.11.2026). Your package brief is `docs/redesign/tasks/UX26-<letter>-*.md`.

**Design rules: read `docs/redesign/UX26_DESIGN_RULES.md` before you write any code.** They come from the research (`docs/redesign/research/UX26_RESEARCH.md`) and win over the plan and over your brief when they disagree; say so in your report. The owner's goal is an app that needs no explanation; an intro sheet or a tip never makes up for an unclear screen.

## Start

1. Your worktree may be based on an old commit (the worktree shares the repository, so the local branch `redesign/android` is visible). First run `git reset --hard redesign/android` if you have no commits yet (otherwise `git rebase redesign/android`), then check that `git log -1` shows the latest redesign/android commit and that `docs/redesign/tasks/UX26-RULES.md` exists.
2. Work only in the files your brief says you own. If you must touch another file, keep it to the smallest signature change and list it in your report under "Touched outside my files".
3. Commit to your worktree branch (several small commits are fine; lowercase short messages like the repo history). Never push. Never merge into redesign/android: the orchestrator does that.

## Product rules

- All user-visible text lives in `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/i18n/*Copy.kt` in five languages (ru, en, tg, uz, tr) and is shared with Android. Follow `docs/redesign/GLOSSARY.md` and the naming table in §7 of the plan. No hardcoded strings in Swift or Compose (except accessibility identifiers).
- Never alter QuranEnc translation text; footnote marks `[N]` are only styled (`TranslationFootnotes.split`).
- No star shapes anywhere in the UI (no stars, no 8-point stars, no rub el hizb glyph U+06DE). Use calligraphy and non-star geometry.
- Never write «бесплатно, без рекламы» / "free, no ads" in banners, titles or short texts.
- Android is fully free (no Hifz+ on Android). On iOS, whatever was free in 2.0 stays free.
- iOS: SwiftUI, system components, SF Pro text styles (owner decision: "fully system" look; palette colour is the accent). iOS 26 APIs (glassEffect, `.glass`/`.glassProminent` button styles, ToolbarSpacer, tabViewBottomAccessory, scrollEdgeEffectStyle) only under `if #available(iOS 26.0, *)` with a fallback that compiles and looks right on iOS 17. Deployment target stays 17.0. Dynamic Type everywhere; no `fixedSize` caps on text; tap targets at least 44×44. Never use `tabBarMinimizeBehavior`.
- The Xcode project uses synchronized folders: new Swift files under `iosApp/iosApp/` need no `project.pbxproj` edit. Do not edit `project.pbxproj`.

## Build and test (no simulators: the orchestrator runs simulators)

- Android/shared: `./gradlew :composeApp:testDebugUnitTest :composeApp:assembleDebug :composeApp:compileKotlinIosSimulatorArm64` must pass. Run it with `--console=plain` and keep the output short (`| tail -40`).
- iOS (if your package touches iOS or shared code iOS uses): run `scripts/fetch_onnxruntime_ios.sh` once (it uses a local cache, no new download), then
  `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'generic/platform=iOS Simulator' -derivedDataPath "$HOME/Library/Developer/QH-DD/ux26-<letter>" build CODE_SIGNING_ALLOWED=NO | tail -30`.
  Do not boot, create or delete simulators. Do not run `xcodebuild test` (needs a simulator; the orchestrator runs it).
- Never run `./gradlew --stop`: agents share the Gradle daemons, and a stop kills the other agents' builds. The orchestrator stops them at the end.

## Report (your final message)

1. What you did, by file (short).
2. Build/test results (numbers).
3. Contracts other packages rely on (signatures you added).
4. Touched outside my files.
5. The four questions of `UX26_DESIGN_RULES.md` §0, one line each for every feature you touched.
6. What you could not do or verify, and open questions.
