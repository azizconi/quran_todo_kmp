# Tab bar customization: hide and reorder tabs — research

> 27.11.2026. Question from the owner: people should be able to hide tabs they don't need ("Сегодня", "Заучивание") and pick the
> order (which tab is first or last), from Settings. The planned default bar is **Сегодня · Коран · Заучивание · Настройки**
> ([PERSONAL_APP_PLAN.md §1.1](../PERSONAL_APP_PLAN.md)).
> Code read: `iosApp/iosApp/Features/Shell/MainTabs.swift`, `iosApp/iosApp/App/Router.swift`,
> `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/navigation/{MainTab,DeepLink}.kt`,
> `composeApp/src/androidMain/kotlin/tj/app/quran_todo/ui/{QuranHifzApp.kt,navigation/*}`, `ui/state/UiPrefs.kt`.
> Facts below come from the sources in §8. Where I could not verify a claim about a third-party app, it says so.

## 0. Short answer

- **Do it, but narrowly.** Two tabs can be hidden ("Сегодня", "Заучивание"). "Коран" and "Настройки" can never be hidden. Every tab
  except "Настройки" can be moved. "Настройки" stays last. So the bar always has 2–4 tabs.
- **One editor, in Settings**, built from the same reorderable list component as the "Сегодня" editor in §3 of the plan: a toggle and
  a drag handle on each row, plus "Выше" / "Ниже" in a row menu for WCAG 2.5.7, plus "Сбросить". The real tab bar stays visible under
  the editor and updates live, so it is the preview. No separate mock bar is needed.
- **No long-press on the bar.** iPhone has no native gesture for this; on iPad the long-press is part of the iPadOS 18 sidebar. The app
  is iPhone-only (`TARGETED_DEVICE_FAMILY = 1`, iPad moves to 2.3).
- **Don't use `TabViewCustomization` now.** It only works with `.sidebarAdaptable`, its editing UI is iPad-only, it is iOS 18+, and it
  has no public setter for tab order, only resets. Our own ordered list in shared `UiPrefs` drives a `ForEach` on iOS 17–26 and the
  Android bar.
- **The start tab is the first visible tab.** If "Сегодня" is hidden, or moved down, the app opens on whatever is first, usually
  "Коран". Android system back from any other tab leads to that tab.
- **Nothing gets lost when a tab is hidden.** Every deep link, notification and widget names a *preferred* tab. If that tab is hidden,
  the shared router sends it to a *host* tab, usually "Коран". The lesson already opens as a cover over any tab.
- **Goals don't hide tabs.** Every goal gets the same four tabs. The goal changes what the tabs *contain* (§1.1, §3 of the plan). A
  hidden tab is always the person's own choice.
- **Effort:** about 5–7 agent-days across 3 packages: Kotlin model and routing with tests (1.5–2 d), iOS shell and editor (2 d),
  Android shell and editor (1.5–2 d). Add 0.5–1 d if the reorderable row component isn't built yet for the "Сегодня" editor.

## 1. What the guidelines say

### 1.1 Apple HIG — Tab bars (updated 8 June 2026)

- On every platform: *"Don't disable or hide tab bar buttons, even when their content is unavailable."* The reason given is that an
  interface where tabs come and go looks unstable and unpredictable. This rule is about the **app** hiding tabs depending on state. It
  doesn't forbid the **person** choosing their own bar, which the same page recommends on iPadOS. For us: the app never hides a tab by
  itself, for example because there is no plan or because of the goal.
- *"Use the appropriate number of tabs"*, *"it's generally easier to navigate among fewer tabs"*, and *"Avoid overflow tabs"* (the
  "More" tab). A 2–4 tab bar never overflows.
- iPadOS: *"Let people customize the tab bar."* The page gives Music's pinned playlist as the example, and says *"aim for a default list
  of five or fewer"* so that compact and regular sizes stay continuous. The developer pointers are `TabViewCustomization` and
  `Tab.Placement`.
- iOS 26: the bar floats on Liquid Glass and can carry a bottom accessory (our mini player, `miniPlayerAccessory`), with an optional
  minimize behavior. Changing how many tabs there are doesn't affect this.

### 1.2 WWDC24 "Elevate your app's design with tab and sidebar" (session 10147) and the SwiftUI documentation

- Customization is presented as an **iPadOS 18** feature. In the sidebar, people show, hide and reorder tabs. They drag favorites from
  the sidebar into the tab bar and drag them off again. Tab placements decide what's allowed: *fixed* tabs come first and can't be
  customized, *pinned* tabs (Search) stay at the trailing edge, and *sidebarOnly* tabs never enter the bar.
- SwiftUI pieces:
  - `@AppStorage var customization: TabViewCustomization` with `.tabViewCustomization($customization)`;
  - `.customizationID("…")` on every customizable `Tab` or `TabSection`;
  - `.customizationBehavior(.disabled | .reorderable, for: .sidebar, .tabBar)`;
  - `.defaultVisibility(.hidden, for: .sidebar)`;
  - all of it needs `.tabViewStyle(.sidebarAdaptable)`.

  `TabViewCustomization` and `TabCustomizationBehavior` are **iOS/iPadOS 18.0+**. The public API covers visibility
  (`subscript(sidebarVisibility:)`), `resetVisibility()`, `resetTabOrder()` and `resetSectionOrder()`. There's **no API to set an
  order**: the system owns the order, and the value is opaque to us.
- **iPhone:** `sidebarAdaptable` simply draws the bottom tab bar on iPhone. The press-and-hold editing of the bar is described as
  *"One iPad-only feature"* (9to5Mac, June 2024). Apple's docs and the session never show an iPhone editing UI. **So iOS has no native
  way for a person to customize tabs on iPhone.** The only old exception is UIKit's `UITabBarController.customizableViewControllers`:
  the "More" → "Edit" screen that appears with more than five tabs. It's an overflow pattern the HIG now tells you to avoid, and with
  ≤ 4 tabs it never appears.

### 1.3 Material 3 / Android

- Navigation bar: *"three to five destinations"* of equal importance, at the same level of the hierarchy, and the same on every screen
  (Android "Layouts and navigation patterns"; Compose "Navigation bar"). Fewer than three → use tabs. More than five → a drawer.
- A bar of only **two** tabs ("Коран" + "Настройки", someone who hid both optional tabs) is below the M3 minimum. HIG sets no minimum.
  We allow it deliberately, as the person's choice and never the default (see §2.1).
- Our Android bar is drawn by hand (`MainTabBar.kt`, not `NavigationBar`). It already gives each item `weight(1f)`, so 2, 3 or 4 items
  lay out without any further work.

### 1.4 NN/g on customization

- Customization means the *user* configures the UI; personalization means the *system* adapts it. Customization costs effort, and
  NN/g reports many cases where companies invested heavily *"only to find that users rarely — if ever — customize."* Some people won't
  customize however easy it is, so **the default has to be good without any change** ("Customization of UIs and Products";
  "Customization vs. Personalization").
- For us: keep the editor cheap to build and out of the way (one row in Settings). Put the real effort into the goal-based *content*
  (the plan's personalization), not into the bar.

### 1.5 How other apps do it

| App | What it allows | Where | Source |
|---|---|---|---|
| Apple Music, TV, News, Podcasts (iPadOS 18+) | Show, hide and reorder in the sidebar; drag items into or out of the top tab bar; core tabs (News "Today") are locked | Press and hold the bar / sidebar "Edit" | WWDC24 10147, 9to5Mac |
| Todoist (iPhone, Android) | Pick 3–5 tabs including the fixed "Browse", drag to reorder (iOS needs "Edit" first; Android uses a ⋯ menu to swap or remove), **"Restore defaults"** | Browse → ⚙ → Navigation | Todoist help |
| Ivory (Tapbots) | Up to six tabs plus "More"; a shortcut in "More" sets the order | The "More" tab | MacStories (Ivory 2.2) |
| Telegram (iOS) | Removing the Contacts tab from the bar (moved into Settings) brought complaints and requests for a choice | — | bugs.telegram.org #67508 |
| Tweetbot, Apollo (discontinued) | Remembered as letting people swap what a tab shows (long-press / Settings) | — | from memory, **not verified** |
| Instagram, Spotify | No user tab customization. They rearranged tabs themselves, which shows how much people care about a stable bar | — | general knowledge, not verified |

The pattern that works on phones (Todoist) is a **Settings screen with drag handles, a minimum count, one locked tab, and "Restore
defaults"**. That's what we propose. Telegram shows the other side: moving a tab away *for* people annoys them, while letting them choose
doesn't.

## 2. Rules and risks

### 2.1 Which tabs, and how many

| Tab | Hide | Move | Why |
|---|---|---|---|
| Сегодня | yes | yes | Personal home. A reader who only wants the surah list doesn't need it. |
| Коран | **no** | yes | The core of the app and the fallback host for links (§2.2). Without it the app has no way into the text. |
| Заучивание | yes | yes | Not everyone memorizes. The lesson still opens from the notification and the "Сегодня" card. |
| Настройки | **no** | **no, always last** | It's the only way back into the editor (if Settings could be hidden, there'd be no way to bring it back). Last is the iOS and Android convention. It also keeps `Route.isSettingsRoute` simple. |

- **Min 2, max 4** visible tabs. Today the set of tabs is closed: you can't add tabs that don't exist, like "Прогресс" or "Заметки".
  That keeps the bar under the HIG's "five or fewer" and M3's five. If an "add tab" library ever comes, cap it at 5 and still never
  have a "More" tab.
- The two-tab bar ("Коран · Настройки") gets one quiet line in the editor: "Останутся две вкладки". It isn't blocked.
- **The app never hides a tab by itself.** Not because of the goal, not because of a season, not because the plan is empty: HIG
  forbids it. An empty "Заучивание" shows the invitation from §1.1 of the plan.

### 2.2 Deep links, notifications, widgets

Today `DeepLinkTarget.tab` (commonMain) gives one tab for every link kind. iOS `Router.route(to:)` and Android
`DeepLinkRoutes.of` + `selectTab(route.tab)` select it and push the stack. Once tabs can be hidden:

- Rename the concept: `DeepLinkTarget.preferredTab`. Add a pure `TabLayout.host(for: preferred)`: the preferred tab if it's visible,
  otherwise **"Коран"**. "Коран" is always visible, so a host always exists.
- What that means for each route:
  - **Lesson** (`quranhifz://lesson`, the daily notification): unchanged. It's a full-screen cover on iOS and `Dest.Lesson` on Android,
    over any tab. "Back"/"To home" from the lesson currently lands on `.quran` / `MainTab.Quran`. That changes to the **start tab**
    (first visible).
  - **Plan, quiz, khatm, Ramadan** (today on the Lesson tab): pushed onto the stack of the host tab ("Коран" if "Заучивание" is hidden).
    The screens don't care which stack they're on: iOS `Route.screen()` and Android `Dest` are the same in any tab.
  - **Season notification** (`ReminderTarget.Season`, today `selectTab(MainTab.Lesson)`): it opens the Ramadan screen *directly* (push
    `Dest.Ramadan` / `.ramadan`) on the host tab. It no longer relies on "the card is on the Lesson tab", so it works whatever is hidden.
  - **Widgets** ("Продолжить", "Слушать" → reader / `pendingListen` on `.quran`): no change, because "Коран" is never hidden.
  - **Settings links** (`settings/text`, `notes`, `downloads`, …): no change, because "Настройки" is never hidden. That's one more
    reason it's locked.
- This also does the plan's job of removing `.settings` from stacks (§5 of the plan, `Router.swift:398-403`) in the same edit.
- **Telemetry:** `screenName` of each tab stays the same. Add `tab_layout_changed` (order plus hidden set) as a setting event through
  `SettingTelemetry`, which already respects the analytics opt-in.

### 2.3 State restoration

- **Android:** `savedTab` is an **ordinal** (`MainTab.restore(saved: Int?)`). Ordinals break as soon as tabs move or are removed. Save
  the tab **id** string instead (`rememberSaveable`). On restore: if the id is missing or hidden → the start tab.
- **iOS:** `Router.selectedTab` isn't persisted (a cold start opens `.quran`). It changes to `layout.startTab`. Within a run, if a tab
  is hidden, clear its path (`setPath([], of:)`). The person is always on the Settings tab while editing, so the *selected* tab can
  never be the one being hidden. This removes the hardest case.
- `AppTab: Int` (iOS) mirrors the Kotlin ordinal (`AppTab(rawValue: Int(target.tab.ordinal))`). Map by id instead, because order is no
  longer identity.
- **Backup and transfer:** include the layout in `BackupSettings`, and validate it on restore with the same `TabLayout.sanitized()`. A
  restore from a newer version with an unknown id drops that id.

### 2.4 Live updates in the running bar

- iOS: build the tabs with `ForEach(layout.visible, id: \.self)`. Each tab's `NavigationStack` keeps its identity by id, so a move
  reorders the tabs without rebuilding them. **Risk to test:** SwiftUI on iOS 17 sometimes resets the *selected* tab's stack when the
  `TabView`'s children change. The editor sits two levels deep on the Settings stack, so verify on 17.x and 26.x that it stays open while
  rows are toggled. If it doesn't, apply the layout when the editor closes (`onDisappear`) and show the preview strip from §3.3 instead.
- Android: `MainTabBar` and the `when(selected)` body read `layout.visible`. The `SaveableStateHolder` is keyed by `tab.name` (id), so
  moving tabs keeps their scroll positions.

### 2.5 VoiceOver / TalkBack

- The bar announces "Вкладка, 2 из 3". Both systems compute this from what's actually there, so it's correct for free.
- The editor announces every change: iOS `AccessibilityNotification.Announcement("Коран — первая вкладка")`, Android a live region or
  `announceForAccessibility`.
- Locked rows say why: "Коран — нельзя скрыть", as the accessibility value or hint, with no disabled toggle that looks broken. Show a
  lock glyph instead of a toggle. ("No star motifs" doesn't affect this.)
- iOS's reorder control in `List` edit mode isn't accessible enough on its own. Add named custom actions "Переместить выше" / "Ниже" on
  each row (`.accessibilityAction(named:)`, Compose `CustomAccessibilityAction`). Then a VoiceOver or Switch Control user never has to
  drag.

## 3. The editor

### 3.1 Where

- Settings is meant to have 7 rows (§5 of the plan). Don't add an eighth. Put **"Вкладки"** on the **"Мои цели"** screen, under the goal
  question. It's the screen about "what the app shows me", and the "Сегодня" editor fits there too ("Главный экран — Изменить").
  Alternative: the "Оформление" group of "Текст и оформление". **Owner's call** (§7, question 1).
- The row shows its current value: "Сегодня, Коран, Заучивание" (the visible tabs, Settings omitted), or "Как по умолчанию".

### 3.2 The screen

```
Вкладки
┌───────────────────────────────────────────────┐
│ ≡  [icon] Сегодня                    [ on  ]  ⋯ │
│ ≡  [icon] Коран                      [lock]   ⋯ │
│ ≡  [icon] Заучивание                 [ on  ]  ⋯ │
│    [icon] Настройки   всегда последняя [lock]    │
└───────────────────────────────────────────────┘
Первая вкладка открывается при запуске.
Скрытое не пропадает: урок открывается из уведомления,
«Мой план» и «Тест» — с экрана «Сегодня» или «Коран».

            Сбросить
```

- **Drag handle `≡`** on the left (iOS `List` + `.onMove` with `editMode` `.active`; Android: long-press-drag on the handle). Drag is
  the fast path, not the only one.
- **Toggle** only on hideable rows. A hidden row stays in the list, dimmed, with its position kept, so turning it back on returns it to
  the same place.
- **`⋯` row menu** (WCAG 2.5.7 single-pointer alternative): "Сделать первой", "Выше", "Ниже". The same actions are exposed as
  accessibility custom actions.
- **"Сбросить"** (plain text button at the bottom, enabled only when the layout differs from the default). It restores the default
  order and shows every tab. It's reversible and small, so no confirmation, but an undo bar per the UX26 rule (10 s, until the next
  action with VoiceOver).
- **Footer** says which tab opens first and where hidden content still lives. This prevents the "where did my plan go?" support case.
- **Hiding "Заучивание" while the goal includes "учить"** shows an inline note under the row, not a dialog: "Урок на сегодня останется
  на экране «Сегодня» и в уведомлении."
- **Hiding both optional tabs** shows the "Останутся две вкладки" line from §2.1.

### 3.3 Live preview

- The real bar under the Settings tab *is* the preview. Keep the tab bar visible on this screen (don't add the route to
  `hidesTabBar`). Every toggle and move changes it at once, and that is the most honest preview possible.
- A drawn mini bar at the top of the editor is only the fallback if §2.4 shows that live changes break the stack on iOS 17.

### 3.4 Long-press on the bar

- **iPhone: not supported natively.** SwiftUI gives no gesture on `TabView` items. A `UITabBar` long-press recognizer through
  introspection is fragile under Liquid Glass and will break in a future iOS. **Don't.**
- **Android:** our bar is custom, so a long-press → "Настроить вкладки" would be cheap. But it would differ from iOS, nobody would find
  it (NN/g), and it could conflict with TalkBack's long-press. **Not in the first version.**
- **iPad (2.3):** switch then to `.sidebarAdaptable`. The system press-and-hold works, see §4.3.

### 3.5 Shared component with the "Сегодня" editor

§3 of the plan already needs a list with drag + "вверх/вниз" + add/remove for home cards. Build **one** reorderable row component per
platform (`QhReorderableList` iOS / Compose) and use it for both editors. That's where most of the editor cost goes. The tab editor on
its own is small.

## 4. Implementation design for this codebase

### 4.1 Shared Kotlin model (commonMain)

```kotlin
// ui/navigation/MainTab.kt
enum class MainTab(val id: String, val screenName: String, val hideable: Boolean, val movable: Boolean) {
    Today("today", AnalyticsScreens.TAB_TODAY, hideable = true, movable = true),
    Quran("quran", AnalyticsScreens.TAB_QURAN, hideable = false, movable = true),
    Memorize("memorize", AnalyticsScreens.TAB_LESSON, hideable = true, movable = true),   // the old "home" name stays for the reports
    Settings("settings", AnalyticsScreens.TAB_SETTINGS, hideable = false, movable = false),
    ;
    companion object { fun byId(id: String?): MainTab? = entries.firstOrNull { it.id == id } }
}

// ui/navigation/TabLayout.kt — pure, no platform types
data class TabLayout(val order: List<MainTab>, val hidden: Set<MainTab>) {
    val visible: List<MainTab> get() = order.filterNot { it in hidden }
    val startTab: MainTab get() = visible.first()                    // never Settings while Quran is locked visible
    fun host(preferred: MainTab): MainTab = preferred.takeIf { it in visible } ?: MainTab.Quran
    fun backTarget(selected: MainTab): MainTab? = startTab.takeIf { selected != it }
    fun moved(tab: MainTab, to: Int): TabLayout = …   // Settings never moves; nothing goes below it
    fun toggled(tab: MainTab, visible: Boolean): TabLayout = …   // ignored for locked tabs
    fun sanitized(): TabLayout = …  // unknown/duplicate ids dropped, missing tabs appended at their default position,
                                    // Quran/Settings un-hidden, Settings forced last
    companion object {
        val Default = TabLayout(listOf(Today, Quran, Memorize, Settings), emptySet())
        fun encode(l: TabLayout): String      // "today,quran,-memorize,settings" (a leading "-" marks hidden): one string key
        fun decode(s: String?): TabLayout     // null/garbage → Default; always sanitized
    }
}
```

- **Storage:** one key in `UiPrefs` (`KEY_TAB_LAYOUT`), with `tabLayout: StateFlow<TabLayout>` and `setTabLayout()` (sanitizes, logs a
  setting event). The format follows the existing `encodeInts` lists. One string means the order and the hidden set are written
  atomically. iOS reads it through `IosUi.shared.uiPrefs`, as it already does for the intro flags.
- **`DeepLinkTarget.tab` → `preferredTab`**, with the Progress kinds (`PROGRESS`, `DRILL`, `ANALYTICS`) remapped to `Memorize` once
  "Прогресс" becomes a screen under "Заучивание" (§1.1 of the plan). Both platforms then call `layout.host(target.preferredTab)`.
- **Migration:**
  - The key is absent → `Default`. No user has a layout yet, so nothing to migrate.
  - The 2.x tab change (Progress → Today, Lesson → Memorize) is handled by id. Android's saved `savedTab` ordinal is ignored once
    (`rememberSaveable` only, never persisted across installs), so the app simply opens on `startTab`.
  - `MainTab.Default` (a constant `Quran`) is removed. Every caller uses `layout.startTab`.
- **Tests** (`composeApp/src/androidUnitTest/.../navigation/TabLayoutTest.kt`, next to the existing `MainTabTest`; or move both to
  `commonTest` as AGENTS.md suggests):
  - the default order;
  - encode/decode round trip;
  - garbage, empty, duplicates, unknown id and missing tab → sanitized;
  - Quran and Settings can't be hidden; Settings stays last after any `moved`;
  - `startTab` with "Сегодня" hidden → Quran, and with Memorize moved first → Memorize;
  - `host()` for every `DeepLinkKind` × every reachable layout (2⁴ hidden subsets filtered to the valid ones × a few orders): never a
    hidden tab;
  - `backTarget` with the new start tab;
  - backup sanitizing.

  Roughly 15 tests. Update `MainTabTest` (the ordinal tests go).

### 4.2 iOS (SwiftUI, deployment target 17.0, built with the iOS 26 SDK)

- `AppTab` becomes an id-based mirror of `MainTab` (or uses `MainTab` directly). The `Router` keeps one path per tab in
  `[AppTab: [Route]]`, adding `todayPath` for the new tab.
- `MainTabs.body`:
  ```swift
  TabView(selection: $router.selectedTab) {
      ForEach(layout.visible, id: \.self) { tab in
          stack(tab) { root(for: tab) }
              .tabItem { Label(title(tab), systemImage: symbol(tab)) }
              .tag(tab)
      }
  }
  ```
  `.tabItem` + `.tag` + `ForEach` works the same on 17 and 26 (Liquid Glass is applied by the SDK). There's no reason to fork onto the
  iOS 18 `Tab(value:)` builder: `ForEach` over `Tab` would be the 18+ path, and it buys nothing here.
- `layout` is observed from `uiPrefs.tabLayout` (an `@Observable` wrapper in `AppEnvironment`, like the other flows).
  `.onChange(of: layout)`: clear the paths of newly hidden tabs; if `selectedTab` isn't visible, set it to `startTab`.
- `Router.route(to:)`: `selectedTab = layout.host(target.preferredTab)`, and `openStack(..., in: host)`. `goHome` and
  `finishOnboarding` use `startTab` instead of `.quran`.
- **`TabViewCustomization`: no**, for now. It needs `sidebarAdaptable`, it's 18+, its editing UI is iPad-only, and its order is opaque,
  so it can't be fed from or kept in sync with our shared model. **For iPad (2.3):** use `.sidebarAdaptable` with
  `.customizationBehavior(.disabled, for: .sidebar, .tabBar)` on Коран and Настройки. Give the two optional tabs `customizationID`s and
  keep *visibility* in sync both ways through `customization[sidebarVisibility: id]`. Leave the iPad order to the system, or disable
  reordering there and keep ours. Decide when iPad work starts.
- Editor screen: `TabsSettingsScreen` (a new `Route.tabs`, `isSettingsRoute`). `List` with `.environment(\.editMode, .constant(.active))`,
  `.onMove`, a row `Menu`, `.accessibilityAction(named:)`, announcements, and the undo bar for "Сбросить".

### 4.3 Android (Compose, Material 3 tokens, custom bar)

- `QuranHifzApp.kt`:
  - `val layout by uiPrefs.tabLayout.collectAsStateWithLifecycle()`;
  - `savedTab` becomes `rememberSaveable { mutableStateOf<String?>(null) }` (id);
  - `selectedTab = MainTab.byId(savedTab)?.takeIf { it in layout.visible } ?: layout.startTab`;
  - deep links call `selectTab(layout.host(route.tab))`;
  - the reminder code uses the host and `startTab` instead of the hard-coded `MainTab.Quran` / `MainTab.Lesson` (lines ~446–451, ~601).
- `MainTabs(selected, layout, onSelect, actions)`: `BackHandler` uses `layout.backTarget(selected)`. The body's `when` gets a `Today`
  branch.
- `MainTabBar`: `layout.visible.forEach { TabItem(...) }` instead of `MainTab.entries`. Weights already handle 2–4 items. Check that
  the labels are still on one line at the largest font scale with 2 items (wider, so easier).
- Editor: `TabsSettingsScreen` (a new `Dest.Tabs`, pushed from "Мои цели"). Rows use the shared reorderable component: drag on the
  handle (a small in-house `detectDragGesturesAfterLongPress` on 4 rows, or the `sh.calvin.reorderable` library if the "Сегодня" editor
  already brings it in), M3 `Switch`, an overflow `DropdownMenu`, `CustomAccessibilityAction`s, and the existing undo snackbar.

### 4.4 Effort (agent-days, Sonnet in worktrees as usual)

| Package | Scope | Days |
|---|---|---|
| K — Kotlin model | `MainTab` by id, `TabLayout`, `UiPrefs` key and flow, `preferredTab` + `host`, backup field, about 15 tests | 1.5–2 |
| I — iOS | `Router` paths by id, `ForEach` tabs, host routing, start tab, editor screen, VoiceOver actions, check live update on 17.x and 26.x | 2 |
| A — Android | id-based saved tab, bar from the list, host routing, back target, editor screen, TalkBack actions | 1.5–2 |
| (shared) | Reorderable row component, if not already built for the "Сегодня" editor | +0.5–1 per platform |

About **5–7 days** in total. It belongs in **stage 4** of the plan (with the "Сегодня" editor and the shared list), on top of stage 2's
tabs. Packages I and A depend on K. The only schema change is one preference key, and no Room migration is needed.

## 5. Interaction with goal-based onboarding (§2–3 of the plan)

- **Default bar per goal: the same for everyone.** Read, understand and memorize all get "Сегодня · Коран · Заучивание · Настройки".
  Reasons:
  1. HIG: the app shouldn't hide tabs, and a stable bar is the expected pattern.
  2. The plan already adapts the *content*. "Заучивание" shows one calm invitation to someone who didn't choose "учить". That
     invitation is the main way a reader discovers the hifz side of an app called *Hifz*.
  3. NN/g: personalization by the system should change content, and structural changes should stay with the person.
- **Optional, for the owner:** for the goal "только читать", the "Готово" step could offer one checkbox, "Скрыть «Заучивание»" (off by
  default), so the choice is explicit and the person's own. My recommendation is no: it adds a decision to a five-step flow.
- **Changing goals** in "Мои цели" never touches the tab layout. This matches the plan's rule that the new home "не стирает то, что
  человек собрал сам". Picking "учить" while "Заучивание" is hidden shows one inline offer: "Показать вкладку «Заучивание»?" [Показать].
- **The "Сегодня" editor and the tab editor** are two separate lists in the same place ("Мои цели"), built from the same component.
  The home editor (cards) is still reached from the "Изменить экран" button at the end of "Сегодня". The tab editor is reached only from
  Settings.
- **Hiding "Сегодня" → is "Коран" the start tab?** Yes, as long as "Коран" is first among the visible tabs (it always is in the default
  order). The rule is simply *first visible = start*. The editor footer says so. What's lost with "Сегодня" hidden is the
  "Продолжить чтение" card. Recommendation: when "Сегодня" is hidden, the "Коран" list gets **one** compact "Продолжить · Аль-Бакара
  2:255" row on top. That's not a card stack, so it doesn't break the plan's "no cards on Коран" rule.
- **Hiding "Заучивание" with an active plan:** the lesson still comes through the notification, through the "Урок на сегодня" card on
  "Сегодня" (if shown), and through `quranhifz://lesson`. If *both* "Сегодня" and "Заучивание" are hidden and a plan exists, the "Коран"
  row above becomes "Урок на сегодня · 5 мин" on lesson days, so the lesson always has a way in from the bar.

## 6. Risks summary

| Risk | Mitigation |
|---|---|
| Person hides everything useful and gets lost | Коран and Настройки are locked; footer text; "Сбросить" |
| Link or notification to a hidden tab goes nowhere | `TabLayout.host()`, tested over all layouts × kinds |
| Lesson unreachable | Lesson is a cover or own destination; fallback row on "Коран" (§5) |
| SwiftUI rebuilds the Settings stack while editing (iOS 17) | Test early; fallback to apply on close + drawn preview |
| Saved tab ordinal points at the wrong tab | ids everywhere, ordinals dropped |
| Analytics breaks | `screenName` per tab unchanged; one new setting event |
| Two-tab bar under M3's minimum | Allowed only as the person's explicit choice, never the default |
| Few people use it (NN/g) | Cheap, one row, shared component; the value is mostly for people who strongly dislike a tab |

## 7. Questions for the owner

1. Where does "Вкладки" live: on the "Мои цели" screen (recommended, keeps 7 rows) or in "Текст и оформление"?
2. Can "Коран" be moved (recommended: yes, it just can't be hidden), or should it be fixed first?
3. Should onboarding offer "Скрыть «Заучивание»" to readers? (Recommended: no.)
4. Should Android get long-press on the bar → editor? (Recommended: not in the first version.)

## 8. Sources

- Apple HIG, Tab bars (change log: 8 June 2026; iPadOS 18 guidance 6 Aug 2024): https://developer.apple.com/design/human-interface-guidelines/tab-bars
- SwiftUI `TabViewCustomization` (iOS 18.0+; members `resetTabOrder()`, `resetVisibility()`, `subscript(sidebarVisibility:)`; "only
  sidebarAdaptable supports customization"): https://developer.apple.com/documentation/swiftui/tabviewcustomization
- SwiftUI `customizationBehavior(_:for:)`, `TabCustomizationBehavior` (`.disabled`, `.reorderable`; iOS 18.0+):
  https://developer.apple.com/documentation/swiftui/tabcontent/customizationbehavior(_:for:)
- SwiftUI `sidebarAdaptable` (bottom tab bar on iOS, sidebar-adaptable top bar on iPadOS): https://developer.apple.com/documentation/swiftui/tabviewstyle/sidebaradaptable
- WWDC24 session 10147, "Elevate your app's design with tab and sidebar" (transcript index): https://nonstrict.eu/wwdcindex/wwdc2024/10147/ ·
  https://developer.apple.com/videos/play/wwdc2024/10147/
- 9to5Mac, "iPadOS 18's new tab bar for apps is more powerful than it first appears" (press-and-hold customization, "iPad-only"):
  https://9to5mac.com/2024/06/13/ipados-18s-new-tab-bar-for-apps-is-more-powerful-than-it-first-appears/
- Donny Wals, "Using iOS 18's new TabView with a sidebar": https://donnywals.com/using-ios-18s-new-tabview-with-a-sidebar
- Android, Layouts and navigation patterns (navigation bar: three to five destinations):
  https://developer.android.com/design/ui/mobile/guides/layout-and-content/layout-and-nav-patterns
- Compose, Navigation bar: https://developer.android.com/develop/ui/compose/components/navigation-bar
- Material 3, Navigation bar guidelines: https://m3.material.io/components/navigation-bar/guidelines
- NN/g, Customization of UIs and Products: https://www.nngroup.com/articles/customization-of-uis-and-products/
- NN/g, Customization vs. Personalization: https://www.nngroup.com/articles/customization-personalization/
- Todoist help, Customize the Todoist navigation bar: https://www.todoist.com/help/todoist/features/customize-the-todoist-navigation-bar-L4qpkI0xj
- MacStories, Ivory 2.2 navigation (tabs + More, order setting): https://www.macstories.net/?p=76367
- Telegram bug tracker, Contacts tab removed from the bar: https://bugs.telegram.org/c/67508
- WCAG 2.2, SC 2.5.7 Dragging Movements: https://www.w3.org/WAI/WCAG22/Understanding/dragging-movements.html
