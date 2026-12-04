# Splash «Колоннада» (owner choice 2026-12-03)

Prototype (reference for every number below): `docs/redesign/splash/splash_elements.html`, concept 4 «Колоннада».
Rules: no text, no letters, no logo, no star shapes. One splash for every language.

## What it is
A row of four pointed arches (a mosque colonnade seen in perspective) draws itself from the nearest to the farthest; a soft light comes up in the farthest arch; then the camera flies forward through the arches and the farthest arch opening becomes a window onto the app, which grows until the splash is gone.

## When it shows
| Launch | What plays |
|---|---|
| First cold start after install, and first cold start after an app update (stored version code / build number differs) | **Full**, 1.75 s |
| Any other cold start | **Short**, 0.75 s |
| Warm / hot start (process alive, app back from background) | Nothing |
| Cold start from a notification, widget, deep link or shortcut | Nothing (content first) |
| Reduce Motion on (iOS `UIAccessibility.isReduceMotionEnabled`, Android `Settings.Global.ANIMATOR_DURATION_SCALE == 0`) | Static frame: fades in 0–250 ms, holds, fades out 700–950 ms, no haptics |

- The splash is an overlay above the app root. The app (home or onboarding) composes and loads underneath from frame 1; the splash never delays anything.
- A tap anywhere: in the full version jumps the timeline to the exit (t = 1000 ms, skipping earlier haptics); in the short version it does nothing extra. The overlay never blocks input after it ends (remove it from the tree).
- Store "full splash seen for version X" in a small prefs key of its own (do not touch the existing `UiPrefs` files, they have uncommitted edits on develop).

## Geometry (design frame 300 × 640, scale `u = min(width/300, height/640)`, centred)
- Vanishing point `VP = (w/2, h*0.625)`.
- Base arch (scale 1), in design units relative to VP: half width `hw = 110`, feet at `VP.y + 120`, shoulders at `VP.y - 100`, apex at `VP.y - 210`, centre x = VP.x.
- Path (open, for the line): `M (cx-hw, base) L (cx-hw, sh) C (cx-hw, sh-0.62k) (cx-0.22hw, apex+0.22k) (cx, apex) C (cx+0.22hw, apex+0.22k) (cx+hw, sh-0.62k) (cx+hw, sh) L (cx+hw, base)` with `k = sh - apex`. Closed version adds `Z`.
- Four arches = the base arch scaled about VP by `S = [1, 0.64, 0.41, 0.26]`.
- Floor: two lines from the near arch feet `(VP.x ∓ 110, VP.y + 120)` to the far arch feet `(VP.x ∓ 110·0.26, VP.y + 120·0.26)`.
- Stroke widths stay constant on screen while scaling (non-scaling): arch i = `1.2 + 0.8·S[i]` dp/pt; floor 0.8 dp at 60 % opacity.

## Colours (theme aware, from the app's own tokens)
| Token | Light | Dark |
|---|---|---|
| Background (must equal the system launch colour: Android `qh_bg`, iOS `LaunchBackground`) | `#FAF7F1` | `#0D1311` |
| Line (gold) | `#A97B2C` | `#DDB76A` |
| Light in the far arch | `#FFE2A0` | `#F3D99A` |

Far arch light: radial gradient centred at `(VP.x, VP.y - 20u)`, radius `80u`, colour at full opacity → transparent, clipped to the far arch's closed path.

## Timeline, full version (ms)
- Arch i line trims 0 → 1 over `[150·i, 150·i + 450]`, ease in-out cubic (near arch first).
- Floor lines trim over `[200, 800]`, ease in-out cubic; fade out over `[1000, 1300]`.
- Light opacity `0.9 · easeOutCubic(prog(500, 1000))`, then × `(1 − prog(1300, 1600))`.
- Exit from 1000: `e = easeInCubic(prog(1000, 1700))`, world scale about VP `k = (1/0.26 · 1.8)^e` (far arch ends at ~1.8× screen).
  - From t = 1000 the splash background has a hole = far arch closed path × the same world transform; the app shows through it.
  - The far arch interior is painted with the background colour (plus the light) and that fill fades `1 − prog(1000, 1250)`, so the window opens softly.
  - Arch i opacity `1 − prog(S[i]·k, 1.5, 3.0)` (each arch fades as it passes the camera).
- End at 1750: remove the overlay.

`prog(a,b) = clamp((t-a)/(b-a), 0, 1)`; easeInOutCubic, easeOutCubic, easeInCubic as usual.

## Short version (0.75 s)
- 0–200 ms: the finished frame (full timeline at t = 980) fades in from the background (the background itself is opaque from frame 1, so no flash).
- 300 ms: one light tick.
- 300–750 ms: the full exit (t = 1000 → 1750) played compressed into 450 ms.

## Haptics (full version)
Fire each event when the timeline crosses it; cancel the rest on skip / dispose. Respect the in-app haptics switch (iOS `QhHaptics.enabled`, Android the app's haptics setting) and the system setting.
| t (ms) | Event | iOS | Android |
|---|---|---|---|
| 450, 600, 750, 900 | an arch finishes | transient, intensity 0.3, sharpness 0.4 | `PRIMITIVE_LOW_TICK` scale 0.6 |
| 1000–1600 | flight | continuous, intensity curve 0.1 → 0.4, sharpness 0.2 | `PRIMITIVE_SLOW_RISE` scale 0.4 at 1000 |
| 1480 | passing an arch | transient 0.4 / 0.5 | `PRIMITIVE_TICK` scale 0.6 |
| 1620 | inside | transient 0.7 / 0.3 | `PRIMITIVE_THUD` scale 0.7, else `PRIMITIVE_CLICK` |

- iOS: Core Haptics (`CHHapticEngine`, check `capabilitiesForHardware().supportsHaptics`; create and start the engine after the first frame, not before). Fallback: `UIImpactFeedbackGenerator(.soft)` for ticks, `.medium` for the 1620 event, nothing for the continuous part.
- Android: API 30+ `VibrationEffect.startComposition()` per event, guarded by `areAllPrimitivesSupported`; fallback `View.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)` for ticks and `CONFIRM` (API 30+) / `VIRTUAL_KEY` for 1620; skip the continuous part.
- Short version: one tick at 300 ms. Reduce Motion: none.

## Platform hand-off
- Android: keep `installSplashScreen()`. Make the system splash plain: background `qh_bg` (already), icon a transparent drawable (`windowSplashScreenAnimatedIcon`), and `setOnExitAnimationListener { it.remove() }` so nothing animates out. The Compose overlay draws the background on its first frame. Compose `Canvas` / `drawWithCache`; `PathMeasure.getSegment` for the trims (cache paths, no per-frame allocations); hole with `BlendMode.Clear` on an offscreen layer (`graphicsLayer { compositingStrategy = Offscreen }`).
- iOS: `UILaunchScreen` stays `LaunchBackground`. A SwiftUI overlay at the app root (ZStack, ignores safe area), opaque in that colour from the first frame; `TimelineView(.animation)` + `Canvas`; trims with `Path.trimmedPath(from:to:)`; hole with `.blendMode(.destinationOut)` inside `.compositingGroup()`.
- Keep the root hook to one or two lines in `QuranHifzApp.kt` / `QuranHifzApp.swift` (both have uncommitted edits on develop); everything else in new files (`ui/splash/` on Android, `Features/Splash/` on iOS).

## Analytics
`splash_shown` with `variant` = full | short | static, and `splash_skipped` with `at_ms`, through the app's existing analytics wrapper.

## Debug
- Android debug: intent extra `splash=full|short` forces a variant. iOS: launch argument `-splash full|short`.

## Done when
- Full, short and static versions match the prototype in light and dark, no flash between the system launch screen and the overlay, the home screen is interactive the moment the overlay is gone.
- No splash on warm start or from a notification / deep link.
- First-frame time not worse than before (measure once before and after).
