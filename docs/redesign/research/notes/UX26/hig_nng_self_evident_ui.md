# Self-evident mobile UI: Apple HIG (iOS 26 / Liquid Glass), WWDC25, NN/g, Material 3

Research date: 2026-11-27. HIG text was read from Apple's JSON endpoints behind each HIG page (`developer.apple.com/tutorials/data/design/human-interface-guidelines/<page>.json`). Each finding links to the public HIG URL. A fetch tool extracted the quotes. They are believed verbatim, but spot-check the important ones before you put them into a spec. Several HIG pages now carry change-log entries dated after iOS 26 shipped (Dec 2025, Mar 2026, Jun 2026), so the live HIG may already include some WWDC26 refinements. Those entries are noted where they appear.

## 1. iOS 26 tab bars: how many tabs, Settings as a tab, the search tab, the accessory, minimizing on scroll

### Takeaway
Apple sets no hard maximum. The rule is "fewer is easier", plus five or fewer as the default for customizable tabs on iPadOS, and the trailing More tab is to be avoided. Tabs are for navigation, never actions. Labels are required and should be single words. iOS 26 adds a dedicated search tab at the trailing end, a bottom accessory for persistent features only (for example a mini player), and optional minimize-on-scroll. The HIG does not discuss a Settings tab. It treats settings as an infrequent, task-suspending destination, and the Android guidance says plainly that settings are typically not top-level.

### Cited Findings
- Tab count: "Use the appropriate number of tabs required to help people navigate your app." … "keep in mind that it's generally easier to navigate among fewer tabs." For complex structures, "consider a sidebar or a tab bar that adapts to a sidebar" — [HIG Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- The More tab is a discoverability cost: "The More tab makes it harder for people to reach and notice content on tabs that are hidden, so limit scenarios in your app where this can happen." — [HIG Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- iPadOS customizable tabs: "aim for a default list of five or fewer to preserve continuity between compact and regular view sizes." — [HIG Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- Navigation, not actions: "Use a tab bar to support navigation, not to provide actions." … "If you need to provide controls that act on elements in the current view, use a toolbar instead." — [HIG Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- Labels: "Include tab labels to help with navigation." … "Use single words whenever possible." Icons: "Consider using SF Symbols" … "Prefer filled symbols or icons for consistency with the platform." — [HIG Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- Always visible and stable: "If you hide the tab bar, people can forget which area of the app they're in. The exception is when a modal view covers the tab bar". Also: "Don't disable or hide tab bar buttons, even when their content is unavailable." … "If a section is empty, explain why its content is unavailable." — [HIG Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- Badges: "Reserve badges for critical information so you don't dilute their impact and meaning." — [HIG Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- Search tab: "A tab bar can include a dedicated search tab at the trailing end." — [HIG Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars). WWDC25 adds: "When content isn't visible upfront, Search becomes essential." … "iOS now includes a dedicated Search tab at the bottom, making it quicker to access and easier to reach." — [WWDC25 "Get to know the new design system"](https://developer.apple.com/videos/play/wwdc2025/356/)
- Two search-tab styles. "Standard tab" navigates "to a search landing page with a search field at the top". "Button appearance" "brings focus to the search field and displays the keyboard". Choose the standard tab "to provide suggestions, promote discovery, and encourage exploration", and the button appearance "to help people quickly find what they need". The change log entry for June 8, 2026 reads "Updated terminology and refined guidance for search as a tab in iOS" (a post-iOS-26 refinement). — [HIG Search fields](https://developer.apple.com/design/human-interface-guidelines/search-fields)
- SwiftUI: "set a search role on one of your tabs and place a searchable modifier on your TabView." … "When someone selects this tab, a search field takes the place of the tab bar" (`Tab(role: .search)` + `.searchable`) — [WWDC25 "Build a SwiftUI app with the new design"](https://developer.apple.com/videos/play/wwdc2025/323/)
- Accessory, from the HIG: "For tab bars with an attached accessory, like the MiniPlayer in Music, you can choose to minimize the tab bar and move the accessory inline with it when a person scrolls down. A person can exit the minimized state by tapping a tab or scrolling to the top of the view." — [HIG Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- Accessory scope: "Tab bars can also support persistent features using accessory views, like media playback controls that stay visible across your app. Avoid placing screen-specific actions here—a checkout button, for example, belongs with the content it supports." — [WWDC25 356](https://developer.apple.com/videos/play/wwdc2025/356/)
- API: "Place a view above the bar with the tabViewBottomAccessory modifier." Then "read the tabViewBottomAccessoryPlacement from the environment" and "adjust the content of your accessory when it collapses". Minimize with `.tabBarMinimizeBehavior(.onScrollDown)`, and "the tab bar re-expands when scrolling in the opposite direction." — [WWDC25 323](https://developer.apple.com/videos/play/wwdc2025/323/)
- Floating glass: "A tab bar floats above content at the bottom of the screen. Its items rest on a Liquid Glass background". For colourful content, "prefer a monochromatic appearance for tab bars". The change log has "July 28, 2025 — Added guidance for Liquid Glass" and "December 16, 2025 — Updated guidance for Liquid Glass." — [HIG Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- Settings, which the tab bars page does not mention. HIG Settings says: "People must suspend what they're doing to open an app's or game's settings area, so you want to include options that people don't need to change all the time." Also "Put general, infrequently changed settings in your custom settings area." and "When possible, prefer letting people modify task-specific options without going to your settings area." and "Minimize the number of settings you offer." — [HIG Settings](https://developer.apple.com/design/human-interface-guidelines/settings)
- The HIG's only placement hint is the onboarding page, which names "a help, account, or settings area" as the place to keep an optional tutorial. — [HIG Onboarding](https://developer.apple.com/design/human-interface-guidelines/onboarding)

### Inferences
- A Settings tab is not prohibited by the HIG. However, the HIG frames tabs as frequently used content sections and settings as rarely changed, task-suspending options. Putting Settings in a tab spends one of the few slots on the least-visited destination. Android guidance says it outright (section 11). The cross-platform-consistent choice: 3–4 content tabs plus the search tab, with Settings reached from a toolbar or profile button on the main screen. If the Quran/hifz app has an always-visible reciter player, it belongs in `tabViewBottomAccessory`. Lesson-specific actions such as "Mark ayah as memorised" do not.
- Task-specific options (reader font size, translation choice, recitation speed) should live in the reader or player itself, per "prefer letting people modify task-specific options without going to your settings area".
- Minimize-on-scroll hides the labels. MacStories questions it (section 12), and the HIG warns that hiding the tab bar makes people "forget which area of the app they're in". For a reading screen where immersion matters, minimizing is defensible. On hub screens, leaving the bar fully expanded keeps the labels in view.

### Gaps
- No Apple text gives an explicit maximum tab count for iPhone. "Five or fewer" is stated only for customizable iPadOS tabs. Whether Apple's own iOS 26 apps (Music, Podcasts) put settings behind an account avatar or a toolbar button was not verified from a primary source in this session.

## 2. iOS 26 navigation bars and toolbars: icon-only vs labelled items, grouping, ToolbarSpacer

### Takeaway
In iOS 26 the HIG merged navigation-bar guidance into "Toolbars". Bars now favour symbols over text, but only "simple, recognizable symbols". When no symbol clearly fits, text is preferred. Items are grouped by function and frequency, with at most about three groups. A text button and a symbol button must never sit together in one group. There is one tinted primary action (Done), on the trailing side.

### Cited Findings
- "Don't make people guess or experiment to figure out what a toolbar item does. Prefer simple, recognizable symbols for items instead of text, except for actions like edit that aren't well-represented by symbols." — [HIG Toolbars](https://developer.apple.com/design/human-interface-guidelines/toolbars)
- WWDC25: "bars now rely more on symbols than text, and this shift is happening across the platform, including menus." … "When there's no clear shorthand, a text label is always the better choice." — [WWDC25 356](https://developer.apple.com/videos/play/wwdc2025/356/)
- No mixing: "Keep actions with text labels separate. Placing an action with a text label next to an action with a symbol can create the illusion of a single action". Also "insert fixed space between the buttons" — [HIG Toolbars](https://developer.apple.com/design/human-interface-guidelines/toolbars). In WWDC25 356: "be sure to not group symbols with text, like 'Select' and the share icon … since it could be perceived as a single button." and "If you have a need for text buttons, allow them to sit on their own containers."
- Grouping: "Group toolbar items logically by function and frequency of use." … "Minimize the number of groups." … "In general, aim for a maximum of three." — [HIG Toolbars](https://developer.apple.com/design/human-interface-guidelines/toolbars)
- ToolbarSpacer: "I used the new ToolbarSpacer API with fixed spacings to split them into their own group." … "ToolbarSpacer can also be used to create a flexible space that expands between toolbar items." Also "Toolbar items are automatically grouped" separately from the system back button. — [WWDC25 323](https://developer.apple.com/videos/play/wwdc2025/323/)
- Crowding: "Choose items deliberately to avoid overcrowding." (HIG). WWDC25: "If your bar is feeling too crowded, use it as a cue to remove anything unnecessary and move secondary actions into a more menu". HIG on the More menu: "Try to include all actions in the toolbar if possible, and only add this menu if you really need it." — [HIG Toolbars](https://developer.apple.com/design/human-interface-guidelines/toolbars); [WWDC25 356](https://developer.apple.com/videos/play/wwdc2025/356/)
- Primary action: "Use the .prominent style for key actions such as Done or Submit." … "Only specify one primary action, and put it on the trailing side of the toolbar." — [HIG Toolbars](https://developer.apple.com/design/human-interface-guidelines/toolbars). WWDC25: Done "appears tinted, often as a blue checkmark on iOS and iPadOS". — [WWDC25 356](https://developer.apple.com/videos/play/wwdc2025/356/)
- Titles: "Provide a useful title for each window." … "Don't title windows with your app name." … "keep the title under 15 characters long". — [HIG Toolbars](https://developer.apple.com/design/human-interface-guidelines/toolbars)
- Appearance: "Reduce the use of toolbar backgrounds and tinted controls." … "Prefer system-provided symbols without borders." Tint icons only "to convey meaning, like a call to action or next step, but not just for visual effect." — [HIG Toolbars](https://developer.apple.com/design/human-interface-guidelines/toolbars); [WWDC25 323](https://developer.apple.com/videos/play/wwdc2025/323/)
- Menus: "We recommend populating your menus with symbols where it helps recognition." For closely related actions, "Use the symbol once to introduce the group, and let text do the rest." — [WWDC25 356](https://developer.apple.com/videos/play/wwdc2025/356/)
- Change log: "June 9, 2025: Added guidance for grouping bar items, updated guidance for using symbols, and incorporated navigation bar guidance." — [HIG Toolbars](https://developer.apple.com/design/human-interface-guidelines/toolbars)

### Inferences
- An icon-only toolbar button is acceptable only for symbols that are truly standard: share, close (xmark), search, plus, ellipsis "more", and play/pause. App-specific concepts need text buttons or labelled menu items, because no SF Symbol is "simple, recognizable" for them. Examples: "Repeat portion", "Tajweed colours", "Mushaf page / list view". This matches the NN/g and UserTesting evidence in section 9.
- Every icon-only toolbar button still needs an accessibility label. The SwiftUI `Label("…", systemImage:)` form gives VoiceOver and long-press text for free, and on iOS 26 it renders icon-only in bars.

### Gaps
- No Apple quantitative data on how well iOS 26 icon-only toolbars are recognised was found.

## 3. Sheets vs full-screen covers for focused tasks

### Takeaway
Use a sheet for a brief, occasional, self-contained task. Use a full-screen modal for media, camera, or a multistep editing-style task. Never use either for navigating content. Show one sheet at a time. A sheet gets Cancel (leading) and Done (trailing), and swipe-to-dismiss must work. In iOS 26, partial-height sheets are inset Liquid Glass, and custom sheet backgrounds should be removed.

### Cited Findings
- "Keep sheet interactions brief and occasional. Use a sheet only as a temporary interruption to the current workflow, and only to facilitate an important task. Avoid using a sheet to help people navigate your app's content." — [HIG Sheets](https://developer.apple.com/design/human-interface-guidelines/sheets)
- "For complex or prolonged user flows, consider alternatives to sheets." iOS "offer[s] a full-screen style of modal view that can work well to display content like videos, photos, or camera views or to help people perform multistep tasks like document or photo editing." — [HIG Sheets](https://developer.apple.com/design/human-interface-guidelines/sheets)
- "Present content modally only when there's a clear benefit." … "Consider using a full-screen modal style for in-depth content or a complex task." … "Aim to keep modal tasks simple, short, and streamlined." — [HIG Modality](https://developer.apple.com/design/human-interface-guidelines/modality)
- "Take care to avoid creating a modal experience that feels like an app within your app." … "Let people dismiss a modal view before presenting another one." … "Always give people an obvious way to dismiss a modal view." — [HIG Modality](https://developer.apple.com/design/human-interface-guidelines/modality)
- Detents: "In an iPhone app, consider supporting the medium detent to allow progressive disclosure of the sheet's content." … "Include a grabber in a resizable sheet." — [HIG Sheets](https://developer.apple.com/design/human-interface-guidelines/sheets)
- Buttons: "the Cancel button belongs on the leading edge of the top toolbar. When present, the Done button belongs on the trailing edge." … "If you provide a Done button, always pair it with a Cancel button" … "Avoid showing all three buttons — Cancel, Done, and Back — together." The change log has "March 24, 2026: Updated guidance for button placement." — [HIG Sheets](https://developer.apple.com/design/human-interface-guidelines/sheets)
- "Support swiping to dismiss a sheet." … "Display only one sheet at a time from the main interface." — [HIG Sheets](https://developer.apple.com/design/human-interface-guidelines/sheets)
- iOS 26: "partial height sheets are inset by default with a Liquid Glass background." … "If you've used the presentationBackground modifier to apply a custom background to your sheets, consider removing that". — [WWDC25 323](https://developer.apple.com/videos/play/wwdc2025/323/). Action sheets "now … spring[] from the action itself". — [WWDC25 356](https://developer.apple.com/videos/play/wwdc2025/356/)

### Inferences
- Map these to app tasks:
  - Sheet (medium detent): choosing a reciter or translation, setting a daily goal, a quick "what does this colour mean" legend.
  - `fullScreenCover`: a focused memorisation or test session with multiple steps, where an accidental swipe-dismiss would lose progress. Confirm before discarding, per Modality: "help people avoid data loss by getting confirmation before closing a modal view."
  - Push navigation (not a sheet): browsing surahs, juz, or a feed.

### Gaps
- No Apple text gives numeric guidance on how many steps make a flow "too complex" for a sheet.

## 4. Lists, forms and settings screens

### Takeaway
Text-first, scannable content belongs in a List. Grouped style uses headers and footers to separate groups. A disclosure chevron means drill-in, and the info button means details only. Settings labels must be practical, with a one-line description of what the "on" state does. When you point users to a setting, link to it rather than describing where it is.

### Cited Findings
- "Prefer displaying text in a list or table." … "the row-based format is especially well suited to making text easy to scan and read." — [HIG Lists and tables](https://developer.apple.com/design/human-interface-guidelines/lists-and-tables)
- "the grouped style uses headers, footers, and additional space to separate groups of data." — [HIG Lists and tables](https://developer.apple.com/design/human-interface-guidelines/lists-and-tables)
- "If you need to let people drill into a list or table row's subviews, use a disclosure indicator". "Use an info button only to reveal more information about a row's content." — [HIG Lists and tables](https://developer.apple.com/design/human-interface-guidelines/lists-and-tables)
- "Keep item text succinct so row content is comfortable to read." — [HIG Lists and tables](https://developer.apple.com/design/human-interface-guidelines/lists-and-tables)
- "Keep settings labels clear and simple." … "If the setting label isn't enough, add an explanation. Describe what it does when turned on, and people can infer the opposite." — [HIG Writing](https://developer.apple.com/design/human-interface-guidelines/writing)
- "If you need to direct someone to a setting, provide a direct link or button, rather than trying to describe its location." — [HIG Writing](https://developer.apple.com/design/human-interface-guidelines/writing)
- "Aim to provide default settings that give the best experience to the largest number of people." … "Avoid using settings to ask for setup information you can get in other ways." — [HIG Settings](https://developer.apple.com/design/human-interface-guidelines/settings)

### Inferences
- In SwiftUI, `Form` (grouped List) with section footers is the native home for "what this does" explanations. Footer text, not a tooltip, is how a setting explains itself on iOS.
- Wherever a feature depends on a setting (for example, notifications for a daily wird), the CTA should deep-link to that setting row.

### Gaps
- The fetched HIG Lists page does not cover inset-grouped style, swipe-action discoverability or forms specifically. NN/g evidence on swipe is in section 9.

## 5. Liquid Glass do's and don'ts

### Takeaway
Liquid Glass is for the floating navigation/control layer only (tab bars, toolbars, sidebars, sheets, menus). Never use it for content such as lists, cards or the app background. Avoid glass on glass. Use the Regular variant by default and Clear only over rich media with a dimming layer. Tint only primary actions. Remove the custom bar and sheet backgrounds you used to need.

### Cited Findings
- "Liquid Glass forms a distinct functional layer for controls and navigation elements — like tab bars and sidebars — that floats above the content layer". — [HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials)
- "Don't use Liquid Glass in the content layer." … "including it in the content layer can result in unnecessary complexity and a confusing visual hierarchy. Instead, use standard materials for elements in the content layer, such as app backgrounds." The exception is transient controls "like sliders and toggles" while they are being activated. — [HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials)
- "Use Liquid Glass effects sparingly." … "Limit these effects to the most important functional elements in your app." — [HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials)
- "You may be tempted to use Liquid Glass everywhere but it is best reserved for the navigation layer that floats above the content of your app." … "Consider this tableview: making it Liquid Glass would make it compete with other elements and muddy the hierarchy." — [WWDC25 "Meet Liquid Glass"](https://developer.apple.com/videos/play/wwdc2025/219/)
- "always avoid glass on glass". For elements on top of glass, "use fills, transparency, and vibrancy for the top elements". — [WWDC25 219](https://developer.apple.com/videos/play/wwdc2025/219/)
- Variants: Regular and Clear "should never be mixed". "Regular is the most versatile". Clear only when "the element you're applying it to is over media-rich content", a dimming layer is acceptable, and "the content sitting above it is bold and bright." For bright content, the HIG suggests "a dark dimming layer of 35% opacity". — [WWDC25 219](https://developer.apple.com/videos/play/wwdc2025/219/); [HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials)
- Tint: "Tinting should only be used to bring emphasis to primary elements and actions in the UI." … "When every element is tinted, nothing stands out". — [WWDC25 219](https://developer.apple.com/videos/play/wwdc2025/219/)
- Hierarchy: "Instead of relying on decoration, hierarchy should be expressed through layout and grouping." Scroll edge effects "are not decorative" … "Apply one scroll edge effect per view." — [WWDC25 356](https://developer.apple.com/videos/play/wwdc2025/356/)
- Cleanup: "If your app has any extra backgrounds or darkening effects behind the bar items, make sure to remove them". — [WWDC25 323](https://developer.apple.com/videos/play/wwdc2025/323/)
- Accessibility: the variants' appearance changes with "accessibility settings that reduce transparency or increase contrast". — [HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials)

### Inferences
- Mushaf pages, ayah cards, progress cards and lesson lists stay on solid/standard materials. Glass goes only on the bars, the floating player and sheets. Gold/brand tint goes only on the single primary CTA per screen (for example, "Start lesson").
- Test with Reduce Transparency and Increase Contrast turned on, because glass appearance changes under both.

### Gaps
- None material. Apple gives no numeric limit on how many custom glass elements per screen.

## 6. Apple HIG on onboarding, offering help, TipKit, feedback and writing

### Takeaway
Apple's position: the app should be understood "simply by experiencing it". If onboarding exists, it is "fast, fun, and optional" and interactive rather than slides. Ask for permissions at the moment of use. Defer setup and use sensible defaults. Prefer context-specific tips over a single flow. A tip covers a simple feature (three actions or fewer) in one or two sentences, only for eligible users, never for promotion or errors, and is invalidated once the user performs the action. Empty states teach and offer the action. Labels are plain verbs.

### Cited Findings
- "Ideally, people can understand your app or game simply by experiencing it, but if onboarding is necessary, design a flow that's fast, fun, and optional." — [HIG Onboarding](https://developer.apple.com/design/human-interface-guidelines/onboarding)
- "Teach through interactivity. People tend to grasp and retain information better when they can actually perform the task they're learning about instead of just viewing instructional material." — [HIG Onboarding](https://developer.apple.com/design/human-interface-guidelines/onboarding)
- "Consider providing a collection of context-specific tips instead of a single onboarding flow." … "When you have instructional content that refers to a specific area of the interface, display these instructions near that area." — [HIG Onboarding](https://developer.apple.com/design/human-interface-guidelines/onboarding)
- "if you try to teach too much, people can feel overwhelmed and may be less likely to remember what they learned." — [HIG Onboarding](https://developer.apple.com/design/human-interface-guidelines/onboarding)
- Optional tutorial: "If you let people skip the tutorial when they first launch your app or game, don't present it again on subsequent launches, but make sure it's easy for people to find if they want to view it later." — [HIG Onboarding](https://developer.apple.com/design/human-interface-guidelines/onboarding)
- "Keep onboarding content focused on the experience you provide." … "Postpone nonessential setup flows or customization steps. Provide reasonable default settings". "Prefer letting people experience your app or game before prompting them for ratings or purchases." "Don't let large downloads hinder onboarding." — [HIG Onboarding](https://developer.apple.com/design/human-interface-guidelines/onboarding)
- Permissions: integrate into onboarding only if the app needs access "before it can function". "Otherwise, present a permission request when people first access the specific function that relies on private data or resources." — [HIG Onboarding](https://developer.apple.com/design/human-interface-guidelines/onboarding)
- "Although the most effective experiences are approachable and intuitive, you can provide contextual help when necessary." … "directly relate the help you provide to the precise action or task people are doing right now and make it easy for people to dismiss or avoid the help". — [HIG Offering help](https://developer.apple.com/design/human-interface-guidelines/offering-help)
- "Avoid bloating your help content by explaining how standard components or patterns work." — [HIG Offering help](https://developer.apple.com/design/human-interface-guidelines/offering-help)
- Tips: "Tips are a great way to teach people about new or less obvious features". "If a feature requires more than three actions, it's probably too complicated for a tip." "Keep your tips to one or two sentences and avoid including content that's promotional". "people who've already used a feature won't appreciate viewing a tip that describes it." Set cadence, "for example, once every 24 hours." Popover tips "preserve the content flow". Inline tips are used "when you want to ensure that surrounding information is visible". — [HIG Offering help](https://developer.apple.com/design/human-interface-guidelines/offering-help)
- TipKit, when not to use it. Apple's four negative examples: "The first is promotional and the second is an error message, neither of which are educational. In the third, it's great that the feature is better, but people don't need to do anything. The last is useful, but too complicated to read and remember in the moment." — [WWDC23 "Make features discoverable with TipKit"](https://developer.apple.com/videos/play/wwdc2023/10229/)
- TipKit mechanics: tips should be dismissed "if someone uses the feature described in the tip". Use `invalidate(reason: .userPerformedAction)` and `.maxDisplayCount(5)` in the example. TipsCenter frequency is `.daily`, `.hourly` or custom. — [WWDC23 10229](https://developer.apple.com/videos/play/wwdc2023/10229/)
- Feedback: "Consider integrating status feedback into your interface." "Use alerts to deliver critical — and ideally actionable — information." "Warn people when they initiate a task that can cause data loss that's unexpected and irreversible." Confirm completions only for "activities that are sufficiently important". "Show people when a command can't be carried out and help them understand why." — [HIG Feedback](https://developer.apple.com/design/human-interface-guidelines/feedback)
- Writing: "Choose simple, plain language … avoiding jargon". "Create a list of common terms, and reference that list to keep your language consistent." "When labeling buttons and links, it's almost always best to use a verb." "just saying "Send" often works better than "Let's do it!"" — [HIG Writing](https://developer.apple.com/design/human-interface-guidelines/writing)
- Empty states: "Provide clear next steps on any blank screens." … "guide people on actions they can take, and give them a button or link to do so if possible. Remember that empty states are usually temporary, so don't show crucial information that could then disappear." — [HIG Writing](https://developer.apple.com/design/human-interface-guidelines/writing)
- Errors: display "as close to the problem as possible, avoid blame, and be clear about what someone can do to fix it." Prefer "Unable to load content" over "we" phrasing. Multistep flows: "Begin with language like "Get Started"" … "Make it clear when a flow is complete by using language like "Done."" — [HIG Writing](https://developer.apple.com/design/human-interface-guidelines/writing)

### Inferences
- First launch for the Quran/hifz app could follow this pattern:
  - Optionally pick the goal (content customization is the one onboarding type NN/g endorses, see section 7).
  - Go straight into a first lesson that is the tutorial: "teach through interactivity".
  - Ask for notification permission only when the user first sets a reminder.
- Each non-obvious gesture or mode gets at most one TipKit tip, gated by an event rule and invalidated on use. Examples: long-press an ayah, tap a word for meaning, swipe between pages. Keep a global cadence of `.daily`.
- A glossary file (the repo already has `docs/redesign/GLOSSARY.md`) is exactly the HIG "list of common terms".

### Gaps
- The HIG Onboarding page does not discuss sign-in or "What's New" screens.

## 7. NN/g evidence on onboarding tutorials and coach marks

### Takeaway
NN/g's research says users skip tutorials, the tutorials do not improve task performance, and people quickly forget them. NN/g recommends avoiding onboarding where possible, preferring contextual "pull" help, showing one hint at a time, and keeping the only defensible first-run step to content customization.

### Cited Findings
- "Tutorials interrupt users, don't necessarily improve task performance, and are quickly forgotten." … "we find that users frequently skip them." … "Users want to start using the product right away." — [NN/g, Laubheimer, "Onboarding Tutorials vs. Contextual Help" (2023)](https://www.nngroup.com/articles/onboarding-tutorials/)
- "Push revelations are well-named: they are typically pushy, devoid of context, and intrusive." Prefer "Pull revelations", meaning "help content triggered by some signal that the user would benefit from". "Make it easy to dismiss (and recall) the help content." Tutorials remain useful "for onboarding new users to a novel interaction paradigm like AR". — [NN/g, Onboarding Tutorials vs. Contextual Help](https://www.nngroup.com/articles/onboarding-tutorials/)
- "we recommend professionals avoid creating app onboarding whenever possible." "we don't recommend deck-of-cards onboarding". If you use it anyway, "ensure there's a highly visible Skip option." Deck-of-cards "tends to make the interface appear more complicated than it actually is." "tutorials didn't improve task performance." — [NN/g, Kendrick, "Mobile-App Onboarding: An Analysis of Components and Techniques" (2020)](https://www.nngroup.com/articles/mobile-app-onboarding/)
- "Avoid feature-promotion onboarding at first launch." "Content customization can create a relevant experience and is more likely to be appropriate for initial app onboarding." "Instructional onboarding should not be used to supplement poor design." — [NN/g, Mobile-App Onboarding](https://www.nngroup.com/articles/mobile-app-onboarding/)
- Coach marks: "users tend to dismiss them quickly and do not read thoroughly". Short-term memory "fades in about 20 seconds". "Presenting hints one-by-one, at the right moment, makes it a lot easier for users to understand and learn instructions." Avoid chains of tips. "People must immediately be able to distinguish between hint screens and actual elements of the interface." — [NN/g, Harley, "Instructional Overlays and Coach Marks for Mobile Apps" (2014)](https://www.nngroup.com/articles/mobile-instructional-overlay/)

### Inferences
- The existing "deck of cards" intro screens (if any) should be replaced by (a) one content-customization step (goal, recitation, translation language) and (b) contextual TipKit tips. This aligns NN/g with HIG Onboarding.

### Gaps
- No NN/g data specific to religious or reading apps was found.

## 8. Progressive disclosure, discoverability vs findability, and features users don't find

### Takeaway
Show the few most important options first and put advanced ones one clearly labelled step away. Never go deeper than two levels. Discoverability (finding features you didn't know about) is a different problem from findability (finding what you expect to exist), and both are diagnosed by testing.

### Cited Findings
- "Initially, show users only a few of the most important options." "Offer a larger set of specialized options upon request." "You must get the right split between initial and secondary features." "It must be obvious how users progress from the primary to the secondary disclosure levels". "label the button or link in a way that sets clear expectations". "designs that go beyond 2 disclosure levels typically have low usability." — [NN/g, Nielsen, "Progressive Disclosure" (2006)](https://www.nngroup.com/articles/progressive-disclosure/)
- Staged disclosure "is useful when you can divide a task into distinct steps that have little interaction." — [NN/g, Progressive Disclosure](https://www.nngroup.com/articles/progressive-disclosure/)
- Apple's equivalent: the medium sheet detent "to allow progressive disclosure of the sheet's content." — [HIG Sheets](https://developer.apple.com/design/human-interface-guidelines/sheets)
- Findability: "Users can easily find content or functionality that they assume is present". Discoverability: "Users encounter new content or functionality that they were not aware of previously." — [NN/g, Cardello, "Low Findability and Discoverability: Four Testing Methods" (2014)](https://www.nngroup.com/articles/navigation-ia-tests/)
- Empty states as discovery: "Help users discover unused features and increase learnability of the application." "Provide direct pathways for getting started with key tasks." "Do not default to totally empty states." — [NN/g, Kaplan, "Designing Empty States in Complex Applications" (2021)](https://www.nngroup.com/articles/empty-state-interface-design/)

### Inferences
- "Features users don't find" usually have one of two causes: an invisible entry point (a UI or discoverability problem) or a mismatched name (an IA or findability problem). The two need different fixes (section 10). A useful audit question for each hidden feature: "is the entry point visible on the screen where the need arises, and is it named in the user's word?"

### Gaps
- No NN/g quantitative study of feature-discovery rates in mobile apps beyond the hidden-navigation study (section 9) was found.

## 9. Icon-only vs labelled controls, hamburger and hidden navigation, gestures

### Takeaway
Icons that everyone recognises are rare. Labelled icons were predicted correctly 88% of the time vs 60% for unlabelled ones, and 34% for app-unique unlabelled icons. Hidden navigation cut discoverability nearly in half. Swipe and long-press actions are mostly undiscovered, so they must be shortcuts, never the only path.

### Cited Findings
- "most icons continue to be ambiguous to users". "a text label must be present alongside an icon to clarify its meaning in that particular context." "Icon labels should be visible at all times, without any interaction from the user." 5-second rule: "if it takes you more than 5 seconds to think of an appropriate icon for something" (the article then advises against using an icon). — [NN/g, Harley, "Icon Usability" (2014)](https://www.nngroup.com/articles/icon-usability/)
- UserTesting study (as reported by Smashing): "users were able to correctly predict what would happen when they tapped a labelled icon 88% of the time; that number dropped to 60% for unlabelled icons." For app-unique unlabelled icons, "only 34% of the time." "Even for universal icons, including a label is usually safer." — [Smashing Magazine, Babich (2016)](https://www.smashingmagazine.com/2016/10/icons-as-part-of-a-great-user-experience/). The original UserTesting post at usertesting.com/blog/user-friendly-ui-icons/ returned 404. A search summary attributes the "35 users / 190 icons on Android apps" sample to it, but this was not verified.
- Hidden navigation: "Discoverability is cut almost in half by hiding a website's main navigation." "On mobile people used the hidden navigation in 57% of the cases, and the combo navigation in 86% of the cases." "the difficulty rating showed a 21% increase in the hidden-navigation condition". "On mobile people were 15% slower when the navigation was hidden (compared with the combo condition)." — [NN/g, Pernice & Budiu, "Hamburger Menus and Hidden Navigation Hurt UX Metrics" (2016)](https://www.nngroup.com/articles/hamburger-menus/)
- "If your site has 4 or fewer top-level navigation links, display them as visible links." — [NN/g, Hamburger Menus](https://www.nngroup.com/articles/hamburger-menus/)
- Tab bars: "tab bars are persistent, that is, they are always visible". On labelled tab icons: "a recommended best practice in most cases." Hamburger: "makes the navigation options least discoverable". — [NN/g, Budiu, "Basic Patterns for Mobile Navigation" (2015)](https://www.nngroup.com/articles/mobile-navigation-patterns/)
- Swipe: "Lack of signifiers makes it unclear where the contextual swipe can be used." "most users won't discover these actions". "Burying key actions behind a contextual swipe prevents users from discovering them." "Limit contextual swipe to destructive actions." — [NN/g, Li, "Using Swipe to Trigger Contextual Actions" (2017)](https://www.nngroup.com/articles/contextual-swipe/)
- Gestures "rely heavily on recall", so they need tips and signifiers. "The icons do not promote recognition". — [NN/g, Budiu, "Memory Recognition and Recall in User Interfaces"](https://www.nngroup.com/articles/recognition-and-recall/)
- Apple's own example: MacStories asks "Who's going to guess that you can long-press on a minimized tab bar in the Music app to switch from Home to Library?" On share-sheet behaviour: "(I found out by accident; the system never tells you)". — [MacStories iOS 26 review, "Buttons, Toolbars, and Tab Bars"](https://www.macstories.net/stories/ios-and-ipados-26-the-macstories-review/3)
- Baymard: no Baymard study testing icon-only vs labelled controls was found. Baymard's account-dashboard article notes that icons attract scanning attention, so inconsistent icon use makes un-iconed items overlooked. That comes from a search summary, not a fetched page. — [Baymard, "Use icons in the account dashboard"](https://baymard.com/blog/use-icons-in-the-account-dashboard)

### Inferences
- Rules:
  - Tab items always have visible labels.
  - App-specific actions appear as icon plus text (a labelled button, or a menu row with icon and text).
  - Every swipe or long-press action also has a visible button or menu entry.
  - The "…" overflow holds secondary actions only, never the main feature of a screen.

### Gaps
- No iOS 26-specific icon-recognition study was found.

## 10. Naming features in the user's language, recognition over recall, empty states

### Takeaway
Use the words users already use (heuristic #2), keep terms consistent through a glossary, and expand any jargon on first use. Keep options visible so users recognise rather than recall them: menus, recents, contextual tips. Treat every empty state as a lesson with a button.

### Cited Findings
- "The system should speak the users' language, with words, phrases, and concepts familiar to the user". "never assume that our own interpretations and understanding of words or objects match those of our users". "Lead with the full phrase, what it means, and why it matters before condensing it down to a shorter mnemonic." — [NN/g, Kaley, "Match Between the System and the Real World" (2018)](https://www.nngroup.com/articles/match-system-real-world/)
- Recognition over recall: "making information and interface functions visible and easily accessible." "Recognition is easier than recall because it involves more cues." "A menu system is the most classic example of a recognition-based user interface." "Providing access to the pages recently visited and searches performed in the near past" helps users resume tasks. "Instead of showing general tutorials, use contextual tips tailored to the page that the user is visiting." — [NN/g, Budiu, "Memory Recognition and Recall in User Interfaces" (2024 update)](https://www.nngroup.com/articles/recognition-and-recall/)
- Apple renamed a tab for clarity: "We've renamed the Browse tab on Apple Podcasts to New to better convey what the page is all about: new shows, seasons, and your best episodes". — [Apple Podcasts for Creators, "iOS 26: What's new"](https://podcasters.apple.com/support/5549-iOS-26-whats-new-for-apple-podcasts)
- Empty states: see HIG Writing in section 6 and NN/g Kaplan in section 8. Apple's tab bars page also says "If a section is empty, explain why its content is unavailable." — [HIG Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- Placeholder text is a teaching tool: "Use placeholder text to help people know what they can search for." Search suggestions such as "recent searches before search begins" help recognition. — [HIG Search fields](https://developer.apple.com/design/human-interface-guidelines/search-fields)

### Inferences
- For a Quran/hifz app, users' words are domain words: "сура", "аят", "джуз", "повторение", "хифз", "мурааджа". Whether to say "мурааджа" or "повторение" is exactly the heuristic-#2 question, and should be settled by what the target users say. Lead with the plain word and add the Arabic term as a subtitle if needed ("Повторение (мурааджа)"), per "Lead with the full phrase".
- The Podcasts rename (Browse → New) shows that a tab name should describe what is there, not an abstract activity.

### Gaps
- NN/g's article gives no concrete method for eliciting users' vocabulary. Standard methods are search-log review, interviews and card sorts. These are not sourced here.

## 11. Material Design 3 equivalents for Android

### Takeaway
Android matches iOS well:
- The navigation bar holds 3–5 equal-importance destinations with labels.
- Settings is "typically" not top-level and goes in the top app bar (icon or overflow, last except Help & feedback). It must be labelled "Settings", not "Options" or "Preferences".
- There is at most one FAB-level action per screen.
- Infrequent actions go to overflow.
- M3 Expressive adds the short navigation bar and the docked/flexible toolbar.

### Cited Findings
- Navigation bars are for "Three to five destinations of equal importance", "Compact window sizes", and "Consistent destinations across app screens". M3 Expressive adds `ShortNavigationBar`. — [Android Developers, Compose Navigation bar](https://developer.android.com/develop/ui/compose/components/navigation-bar)
- "The navigation bar can hold three to five navigation destinations across the same hierarchy level." The drawer can hold more, but "the pattern isn't as ideal as the navigation bar." "Avoid using the same bottom navigation bar across sizes" (use a nav rail on large screens). — [Android Developers, Layouts and navigation patterns](https://developer.android.com/design/ui/mobile/guides/layout-and-content/layout-and-nav-patterns)
- Actions: for "actions of the highest importance, a FAB" … "Provide only one action at a time at this level." "For any additional actions that aren't promptly or frequently needed, add those actions in an overflow menu." Also "If your app contains multiple destinations … we recommend employing layout and navigation pairings that are commonly used by other apps." — [Android Developers, Layouts and navigation patterns](https://developer.android.com/design/ui/mobile/guides/layout-and-content/layout-and-nav-patterns)
- Settings placement: "Typically settings aren't classified as a top-level navigation destination. However, if certain settings are crucial to your user's journey, place them in a primary navigation component". "Usually settings are not essential to the primary user journeys of the app and are placed in secondary navigation locations, such as top bars or menus." "You can place Settings in the top app bar menu after all other items, except Help & Feedback". "Don't use synonyms such as "Options" or "Preferences."" "Be cautious when using other icons, such as Profile, to access settings." "Make sure that settings are always accessible, even in a signed out state, if combining sections." — [Android Developers, Settings pattern](https://developer.android.com/design/ui/mobile/guides/patterns/settings)
- Settings content: "Don't include frequently accessed actions. These should be contextual to the feature they most affect." "Place frequent contextual preferences close to the feature it affects." "For 15 or more settings, group related settings under a subscreen." "the label of the setting that opens a group must match the subscreen title." Labels: "Use impersonal labels like "Notifications"". Avoid "generic terms, such as: Set, Change, Edit, Modify, Manage" and "technical jargon". "Keep explanations brief and show the setting status instead of describing the setting." "Avoid information about the app, such as a version number or licensing information in settings." — [Android Developers, Settings pattern](https://developer.android.com/design/ui/mobile/guides/patterns/settings)
- Top app bar: it "Generally hosts a title, core action items, and certain navigation items". `actions` are "Icons that provide the user access to key actions". Scroll behaviours are `enterAlways`, `exitUntilCollapsed` and `pinned`. M3 Expressive "medium flexible and large flexible app bars are recommended over the medium and large app bars". For a bottom bar, "use the docked toolbar (FlexibleBottomAppBar) instead of the standard bottom app bar", with `AppBarRow` moving extra items "into an overflow menu when space is limited." — [Android Developers, Compose App bars](https://developer.android.com/develop/ui/compose/components/app-bars)
- Labels in the nav bar: older (pre-M3) Material guidance said that with 3 destinations all show icon and label, and with 4–5, inactive items may be icon-only. This came via search summary and was not verified against current M3. The m3.material.io pages are JS-rendered and could not be fetched. — [Material.io Bottom navigation (legacy)](https://material.io/components/bottom-navigation)

### Inferences
- One consistent cross-platform structure:
  - 3–4 labelled content destinations: an iOS tab bar with a trailing Search tab, and the Android NavigationBar with search in the top app bar or as a destination.
  - Settings behind a gear or "…" in the top bar on both platforms.
  - Task-specific options inside the feature screens.
  - One primary CTA per screen: an iOS `.prominent` toolbar button or tinted glass button, an Android FAB or filled button.
- Keep Android nav labels always visible. The M3 Compose sample always passes a label, and the NN/g label evidence applies equally.

### Gaps
- The current m3.material.io guidelines text (navigation bar label rules, the top-app-bar action count, the toolbar component) could not be fetched. Verify in a browser if exact M3 wording is needed.

## 12. How Apple's own apps and Apple Design Award winners surface secondary features; what changed from iOS 18

### Takeaway
Apple's iOS 26 media apps (Music, Podcasts, News) use a floating tab bar that shrinks on scroll, a separate trailing search button, and a mini player as the tab accessory. Reviewers flag the cost: hidden gestures and icon-only controls hurt discoverability even in Apple's apps. ADA "Interaction" winners are praised for intuitive controls and "patient onboarding" spaced into lessons, not tutorials. The main iOS 18 → 26 changes are floating Liquid Glass bars, the bottom search tab, the tab accessory and minimize behaviour, symbols over text in bars and menus, toolbar grouping and spacers, inset glass sheets, and navigation-bar guidance folded into Toolbars.

### Cited Findings
- Apple Music, News and Podcasts tab bars are "redesigned to float above users' content, dynamically shrink when users are browsing". This is from Apple's newsroom, seen via search snippet only, not fetched. — [Apple Newsroom, iOS 26 (June 2025)](https://www.apple.com/newsroom/2025/06/apple-elevates-the-iphone-experience-with-ios-26/)
- MacStories: "When scrolling down, the tab bar collapses and only the current tab item remains visible as a small circular button". "the search button always remains visible as a separate entity from the tab bar." The mini player is "the tab accessory". "I'm less certain about the idea of collapsing tab bars into the currently active tab when scrolling." "even when an icon isn't used for a button, the word is always enclosed within a tappable shape." "menus now always place the glyph for each item before its text label." "I'm concerned about the discoverability of all this". — [MacStories iOS 26 review](https://www.macstories.net/stories/ios-and-ipados-26-the-macstories-review/3)
- Podcasts renamed Browse to New "to better convey what the page is all about". — [Apple Podcasts for Creators](https://podcasters.apple.com/support/5549-iOS-26-whats-new-for-apple-podcasts)
- ADA 2025 Interaction category: "deliver intuitive interfaces and effortless controls that are perfectly tailored to their platform." Finalist Skate City: "Its patient onboarding affords plenty of time to learn … which you can then upgrade through smartly spaced-out lessons." Finalist Gears & Goo: "easy to pick up, understand, and enjoy." Inclusivity winner Speechify: "The design team clearly worked to reduce cognitive load all throughout the app". Finalist Mela's cooking mode: steps "are subtly dimmed and highlighted at the proper time". — [Apple Design Awards 2025](https://developer.apple.com/design/awards/2025/)
- iOS 18 → 26 changes confirmed from sources:
  - The tab bar on iPhone "floats above the content, and can be configured to minimize on scroll" ([WWDC25 323](https://developer.apple.com/videos/play/wwdc2025/323/)).
  - "iOS now includes a dedicated Search tab at the bottom" ([WWDC25 356](https://developer.apple.com/videos/play/wwdc2025/356/)).
  - Navigational controls "would blend into the background when the interface was at rest. Liquid Glass helps lift them" ([WWDC25 356](https://developer.apple.com/videos/play/wwdc2025/356/)).
  - Extra button backgrounds and borders are now "unnecessary" ([WWDC25 356](https://developer.apple.com/videos/play/wwdc2025/356/)).
  - "bars now rely more on symbols than text" ([WWDC25 356](https://developer.apple.com/videos/play/wwdc2025/356/)).
  - Navigation bar guidance was incorporated into Toolbars on June 9, 2025 ([HIG Toolbars](https://developer.apple.com/design/human-interface-guidelines/toolbars)).
  - Partial sheets are "inset by default with a Liquid Glass background" ([WWDC25 323](https://developer.apple.com/videos/play/wwdc2025/323/)).
  - Action sheets now spring from their source ([WWDC25 356](https://developer.apple.com/videos/play/wwdc2025/356/)).
  - Typography is "bolder and left-aligned to improve readability in key moments like alerts and onboarding" ([WWDC25 356](https://developer.apple.com/videos/play/wwdc2025/356/)).
  - "Icons use monochrome rendering in more places, including in toolbars" ([WWDC25 323](https://developer.apple.com/videos/play/wwdc2025/323/)).

### Inferences
- Copy Apple's structure (labelled tabs, separate search, a persistent player as accessory), but not its hidden gestures. Every gesture shortcut, like Music's long-press on the minimized tab bar, needs a visible equivalent.
- "Smartly spaced-out lessons" (Skate City) is the ADA-endorsed version of NN/g's "pull revelations". It fits a hifz app especially well: introduce each tool on the day the user first needs it.

### Gaps
- Not verified from primary sources: where Apple's iOS 26 Music, Podcasts and Books place account and settings entry points (an account avatar in the top bar is believed but unconfirmed). Also unverified: the exact tab sets of Books and Podcasts on iOS 26.
- The SwiftUI `Tab`/`Tab(role: .search)` API itself predates iOS 26: it was introduced with iOS 18 / WWDC24. This is background knowledge, not fetched this session. iOS 26 changed its iPhone presentation.
- No ADA winner was found that is documented specifically for "self-evident secondary features" in a reading or education app.
