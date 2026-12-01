# Full analytics coverage (owner decision 2026-12-01)

Owner: analytics is **always on** on both platforms, with no switch and no onboarding question. We want to know every tap, gesture,
setting change, what is read and for how long, which features are used. It replaces the opt-in rule of ANALYTICS_SCREENS_PLAN.md.

## What stays the same
- Firebase Analytics (+ Crashlytics where present). No IDFA, no AdSupport, no ad personalisation signals, no ATT prompt:
  data is not used for tracking across apps.
- No free text ever leaves the device (notes, search, names). `TelemetryGate` still strips free-text keys.
- Names come from `AnalyticsCatalog`; ids of controls are snake_case words fixed in code.

## Shared layer (done, commit "analytics: always on + full coverage events")
- `UiPrefs.analyticsEnabled` is always true; `setAnalyticsEnabled` only re-enables. Both `AppTelemetry` actuals start enabled.
- New events: `ui_tap{screen_name, element}`, `ui_gesture{screen_name, gesture, element}`,
  `surah_opened{surah, source, reading_mode}`, `surah_read{surah, count, reading_mode}` (one per surah of a visit, sent with
  `reader_closed`). `reader_closed` gains `duration_sec` (exact seconds) and `surah` (the main surah of the visit).
- Entry point for both apps: `UiTelemetry.tap(screen, element)`, `UiTelemetry.gesture(screen, gesture, element)`,
  `UiTelemetry.surahOpened(surah, source, readingMode)`; Swift: `UiTelemetry.shared`.
- Setting changes (font size, block sizes, theme, reciter …) already go through `setting_changed` (`SettingTelemetry`): every
  preference setter must call it. Gaps found are filled.

## Android (agent A)
- Remove the analytics switch from Settings, the consent step from onboarding and the analytics row of the update welcome.
- A helper so a tap is one line (e.g. `Modifier.trackedClickable(screen, element)` / `tracked(screen, element) { … }` wrapper
  for onClick). Wire it to every interactive control of every screen, sheet and dialog: buttons, rows, tabs, chips, switches,
  menu items, the player dock, the reader/mushaf toolbars.
- Gestures: page swipe in the mushaf (left/right), pinch zoom, long press on an ayah, drag-reorder of Today cards.
- `surah_opened` wherever the reader or mushaf opens a surah (source: surah_list, search, today, plan, bookmark, deep_link,
  notification, widget, continue).
- Make sure every preference setter in `UiPrefs`/reader prefs logs `setting_changed`.

## iOS (agent B)
- Link the Firebase Swift package (`firebase-ios-sdk`, product `FirebaseAnalytics` only, plus `FirebaseCrashlytics` if
  the Android side uses Crashlytics) to the app target. `Info.plist` `FIREBASE_ANALYTICS_COLLECTION_ENABLED = YES`;
  keep IDFV/ad-signal keys off. Backend `init` enables collection.
- Remove the analytics toggle in Settings and any consent question (onboarding, update welcome).
- A SwiftUI helper (`.trackTap(screen, element)` / `TrackedButton`) and wire it to every control of every screen, sheet and
  dialog; same gestures and `surah_opened` sources as Android.

## Outside the code
- App Store privacy label: from "Data Not Collected" to Usage Data (Product Interaction), Diagnostics (Crash, Performance),
  Identifiers? no. Not linked to the user, not used for tracking. Needs the owner's OK before `asc` push.
- Google Play Data safety: App activity (App interactions), App info and performance (Crash logs, Diagnostics); collected,
  not shared, processing ephemeral = no, required (no opt-out).
- Privacy policy page (gh-pages) and the in-app Privacy screen: say analytics is always on and what it contains.
- GA4: register custom dimensions `element`, `gesture`, `surah`, `screen_name`, `source`, `reading_mode`, `key`,
  `setting_value`; metric `duration_sec`.
- Note: with no opt-out, EU/UK users have no consent choice (GDPR risk accepted by the owner, 2026-12-01).
