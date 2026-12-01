# Personal app research: onboarding, home screen, reading views, lesson (2026-11-27)

Focused web research for the "personal app" direction in `OWNER_FEEDBACK_2026-11-27.md` (points 5–9, 13–21). It builds on
`UX26_RESEARCH.md` and does not repeat it: tab labels, icon comprehension, Arabic type sizes, streak psychology, the three-step lesson,
TipKit and permission timing are already covered there and are only referred to.

Method: web search plus reading of primary pages (Apple HIG via its JSON feed, App Review Guidelines, Android design guidance, NN/g,
Apple and Muslim Pro help centres, Quran.com product updates, App Store listings and reviews, peer-reviewed papers). Dates are given
where the source shows them. Reddit was again not reachable, and Google Play review text did not load, so Android-side user voices
remain under-represented. Where a claim comes from a vendor blog or a search snippet rather than the page itself, it says so.

---

## 1. Goal-based onboarding that configures the app

**Findings**

- Headspace's onboarding test (Irrational Labs with Purchasely): a short personalization quiz that made the recommended course feel
  like a fit doubled course starts, from about 31% to 63%. Asking the questions alone (with the same Basics course recommended) added
  7.6 points. But average meditation days did not change, and returning users struggled to find their course on the Today page; the
  authors conclude that habit needs design across the whole experience, not only onboarding (page undated, screenshots April 2026)
  ([Irrational Labs](https://irrationallabs.com/case-studies/headspace-doubled-course-starts/)).
- Headspace's earlier flow asked three questions (experience, "what brings you", when you meditate), took about a minute, and ended
  with a recap of the answers and one button to start (2018 screenshots)
  ([Appcues GoodUX](https://goodux.appcues.com/blog/headspaces-mindful-onboarding-sequence)).
- Calm asks "What brings you to Calm?", lets people pick several answers and says it will personalize recommendations from them
  ([HelpGuide review](https://helpguide.org/handbook/online-therapy/calm-app-review);
  [Appcues GoodUX](https://goodux.appcues.com/blog/calm-app-new-user-experience)).
- Length and drop-off, Adapty "State of Onboarding 2026" (Nov 2025 – Oct 2026 data): median onboarding is 5 screens and 14 seconds;
  completion is 89.7% for 1–5 screens and 62.8% for 21+ screens; the first screen alone loses 10.2% of sessions, about five times any
  later screen; Health & Fitness completes worst (65.1%)
  ([Adapty](https://adapty.io/state-of-onboarding/report/)).
- The same report: 52% of top US apps personalize onboarding, but 33% of apps that run a quiz never play the answers back or show a
  plan built from them, so the questions feel like a survey ([Adapty](https://adapty.io/state-of-onboarding/report/)). Longer
  quiz flows convert more paid users per open in Health & Fitness and Education, but Adapty says this is correlation, not cause.
- Duolingo: "simply moving the sign-up screen back a few steps led to about a 20% increase in DAUs"; skippable "soft walls" (sign up
  "Later") and later wall changes added 8.2% DAU (2017)
  ([First Round Review](https://review.firstround.com/the-tenets-of-a-b-testing-from-duolingos-master-growth-hacker)).
- Apple: "Postpone nonessential setup flows or customization steps. Provide reasonable default settings so most people can
  immediately start"; a prerequisite flow should be brief and must not make people memorize a lot (HIG Onboarding, updated
  June 10, 2024) ([HIG, Onboarding](https://developer.apple.com/design/human-interface-guidelines/onboarding)). WWDC26 adds that
  responsible interfaces "wait for the right moment to ask for personal data"
  ([WWDC26, Principles of great design](https://developer.apple.com/videos/play/wwdc2026/250)).
- Apple Fitness+ Custom Plans are the closest Apple example of "answer a few questions, the app sets itself up": pick days, time per
  day, up to five activity types, trainers and music, then "Create Plan"; every part can be edited afterwards
  ([Apple Support, Custom Plans](https://support.apple.com/guide/fitness-plus/apdf222051d8/ios)).
- NN/g: users who know their goals do well with customization, but "most users are not interested in doing the work required to
  tweak the user interface"; whatever is set must be changeable as needs change (2016)
  ([NN/g, Customization vs personalization](https://www.nngroup.com/articles/customization-personalization/)).

**What Quran apps ask today**

- Muslim Pro: first screen "Prayer Times or Quran", then (Quran path) a 5 / 10 / 15-minute daily goal toward a khatm, then sign-in;
  a guest "will not have progress and settings saved"
  ([Muslim Pro Help](https://support.muslimpro.com/hc/en-us/articles/4648775233549-Setting-Up-A-Muslim-Pro-Profile)).
- Quranly: about 20 steps, permission prompts at the very start "before any value is shown", a daily verse goal, font, reciter,
  translation, then a soft paywall ([ScreensDesign](https://screensdesign.com/showcase/quran-by-quranly)).
- QuranPlanner (Oct 2025): "pick your goal (reading, study, memorization) and your daily time", then it generates a plan
  ([App Store](https://apps.apple.com/app/id6753586634)).
- Tadabbur (2026): starting surah, Arabic reading level and motivation ([App Store](https://apps.apple.com/app/id6766132608)).
- Quran.com added a guided tour for new visitors (March 2024), not a goal question
  ([Quran.com product updates](https://quran.com/en/product-updates)).
- Tarteel: goals are set inside the app (action Review / Memorize / Recite, a portion, a deadline); the free plan allows one goal
  ([Tarteel support](https://support.tarteel.ai/en/articles/12782033-how-do-i-use-the-goals-feature)). No public description of a
  first-run goal question was found.

**What this means for Quran Hifz**

1. One question first, as the first screen (it is the most expensive screen): "What do you want to do with the Quran?" with four
   large, labelled, multi-select tiles: «Читать», «Понимать смысл», «Учить наизусть», «Слушать». No account, no paywall, no
   permission before it.
2. At most two follow-ups, shown only if relevant, total ≤ 4–5 screens: text size on a live ayah plus translation language (for
   «Читать»/«Понимать»), and for «Учить наизусть» "What do you already know?" (nothing / Juz Amma / some surahs) and "Minutes a day".
3. End with an answer playback: "Here is what I set up for you" (home cards, reading view, lesson size), each line tappable to
   change, and one button whose label is the first action ("Открыть Аль-Фатиху", "Начать первый урок").
4. "Skip" gives sensible defaults (reading + translation). Answers choose defaults and home cards only; they never lock a mode, and
   every feature stays reachable (owner point 17).
5. "Мои цели" in Settings and «Изменить» on the home screen reopen the same question screen, so the answer is never final.

---

## 2. Customizable home screens

**Findings**

- Apple Fitness (iOS 18): "Edit Summary" sits at the bottom of the Summary page; "+ Add" picks cards, a minus removes, long-press
  drags to reorder (Oct 2024) ([iDrop News](https://www.idropnews.com/how-to/how-to-customize-your-iphones-fitness-summary/227225));
  a third-party guide says the Activity rings card at the top is locked while every other card can move or go
  ([Digit Patrox](https://digitpatrox.com/tailor-your-iphones-fitness-summary-to-your-workouts/); no Apple statement found).
- Apple Health: Summary → "Edit" next to the Favorites (earlier "Pinned") header, tap categories on or off, "Done"; Highlights below
  are chosen by the system ([Apple Support, Health app](https://support.apple.com/104997)).
- iOS 18 Control Center: long-press empty space or "+" enters edit mode, "Add a Control" opens a gallery, controls can be resized
  and spread over pages ([MacRumors](https://www.macrumors.com/guide/ios-18-control-center/)).
- HIG Tab bars: letting people choose tabs is fine in apps with many sections, but "aim for a default list of five or fewer"; never
  hide or disable tabs, show why a section is empty instead (updated June 8, 2026)
  ([HIG, Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)).
- WWDC26: "Sometimes, the best option, is to let people personalize your experience", and "When we say simple, we don't mean
  minimal… every element earns its place" ([WWDC26, Principles of great design](https://developer.apple.com/videos/play/wwdc2026/250));
  SwiftUI in the 2026 releases supports drag to reorder in any container
  ([WWDC26, State of the Union recap](https://developer.apple.com/videos/play/wwdc2026/122/)).
- Banking: Monzo's new Home (Nov 2023) lets people set order, visibility and level of detail through "Edit layout", hidden under the
  profile button, and can be made to look like the old screen; deeper insights are in Plus/Premium
  ([Monzo blog](https://monzo.com/blog/the-new-and-improved-home-screen)). NatWest offers both drag and an "Edit" mode with up/down
  arrows ([NatWest help](https://www.natwest.com/support-centre/banking-from-home/how-to-use-the-mobile-app/what-is-the-widgets-feature.html)).
- Failure case, Fitbit (Sept 2023): the redesigned Today tab put "edit at the top" and a goal "focus"
  ([Google blog](https://blog.google/products/fitbit/fitbit-app-redesign/)), but users called it cluttered, with limited
  customization; Fitbit had to restore the customizable focus metrics it had removed (Nov 2023)
  ([Gadgets & Wearables](https://gadgetsandwearables.com/2023/11/15/fitbit-app-redesign-update/);
  [TechRadar](https://www.techradar.com/health-fitness/fitbit-fans-arent-happy-about-the-official-apps-redesign-heres-why)). The 2026
  Google Health replacement drew a new wave over lost features and empty space on Today, with some premium cancellations
  ([PiunikaWeb, May 2026](https://piunikaweb.com/2026/05/25/google-health-app-fitbit-backlash-missing-features-ui-changes/);
  [9to5Google](https://9to5google.com/2026/05/27/google-health-roadmap-fitbit-backlash/)).
- Muslim Pro's Today page has a "Your Features" row; features not in it are under "All Features", and the menu is customised with a
  pen symbol ([Muslim Pro Help](https://support.muslimpro.com/hc/en-us/articles/29156070055321-Quran-Learn-Guided-Onboarding)).
- YouVersion's Home Feed "Daily Refresh" (v9.32–9.33, Nov–Dec 2023) is curated, not user-built, and chains Verse of the Day →
  Guided Scripture → Guided Prayer with "continue cards" ([release notes via Apptopia](https://apptopia.com/ios/app/282935706/about)).
- Most people keep defaults: Spool found that fewer than 5% of surveyed Word users had changed any setting (2011, informal sample)
  ([UIE](https://archive.uie.com/brainsparks/2011/09/14/do-users-change-their-settings/)); NN/g reports "severe usability issues"
  in customization tasks ([NN/g report](https://www.nngroup.com/reports/customization-features/)).
- Accessibility: WCAG 2.2 SC 2.5.7 (AA) requires every drag (reorder, slider) to have a single-tap alternative, e.g. "adjacent
  controls for moving the element up or down" ([W3C, Understanding 2.5.7](https://www.w3.org/WAI/WCAG22/Understanding/dragging-movements.html)).

**What this means for Quran Hifz**

1. Replace the «Прогресс» tab with a home tab («Главная» or «Сегодня»): a short vertical stack of cards. Tabs: home, «Коран»,
   «Урок», «Настройки», never hidden per goal (HIG); a reader who does not memorize sees an inviting start state in «Урок».
2. Defaults by goal, 2–3 cards at start, never more than ~6 visible:

   | Goal | Default cards (top first) |
   |---|---|
   | Читать | Продолжить чтение · Дневная цель / хатм |
   | Понимать смысл | Продолжить чтение (opens the translation view) · Аят дня со смыслом |
   | Учить наизусть | Урок на сегодня · Продолжить чтение · Круг повторения |
   | Слушать | Продолжить слушать · Любимые суры |

   Several goals: union in the order chosen, capped at 4. «Продолжить» is pinned like Fitness's rings.
3. A module library of about 8 (Continue, Lesson, Reading goal/khatm, Ayah of the day, Listen, Bookmarks & notes, Progress, seasonal
   Ramadan card that appears by itself in season). Progress becomes one card plus a row, as the owner asked.
4. Make editing visible twice: a text button «Изменить главную» at the end of the stack (Fitness pattern) and the same item in the
   "⋯" menu. Edit mode: minus to remove, «+ Добавить» sheet with live previews, reorder by drag and by up/down buttons (WCAG 2.5.7).
5. Never take away a card or a layout people have set up (Fitbit), and keep the person's layout across updates.

---

## 3. Paywalling personalization

**Findings**

- App Review 3.1.1: unlocking any feature needs in-app purchase. 3.1.2(a): a subscription must "provide ongoing value"; moving an
  app to subscriptions must not "take away the primary functionality existing users have already paid for"; bait-and-switch is
  removed ([App Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)). Nothing forbids paying for home
  modules, but a "slot" is not ongoing value in the way content, sync or a server service is.
- Taking something away that was free is what users resent most: a Pillars reviewer says the home-screen widget "is now locked
  behind a paywall forcing me to buy premium" ([Pillars, App Store US](https://apps.apple.com/us/app/-/id1559086853)).
- Pillars' accepted model: core prayer features free and ad-free; "Premium" pays for extras such as more themes, Apple Watch, a
  supporter icon (4.8 from 5.7K ratings) ([Pillars, App Store US](https://apps.apple.com/us/app/-/id1559086853)); it was founded on
  privacy after the 2020 Muslim Pro data story ([BuzzFeed News](https://www.buzzfeednews.com/article/ikrd/pillars-app)).
- Muslim Pro (Nov 2020): reports that location data reached a broker selling to US military contractors led users to delete the
  app; Muslim Pro denied selling and cut ties with the broker
  ([Al Jazeera](https://www.aljazeera.com/news/2020/11/17/report-us-military-buying-location-data-on-popular-muslim-apps);
  [Middle East Eye](https://www.middleeasteye.net/news/us-military-data-muslim-pro-app-denounced)). Trust in a religious app breaks
  over money and data together.
- Quranly's free option for those who cannot pay comes with a prompt that a reviewer says told him "it is between me and Allah",
  and he writes that the app has no right to ask whether people really lack money (Feb 2024)
  ([Quranly, App Store NG](https://apps.apple.com/ng/app/quranly/id1559233786)); a student without a card was relieved to find the
  free option (Nov 2023) ([Quranly, App Store PK](https://apps.apple.com/pk/app/quranly/id1559233786)).
- Tarteel puts "Peeking & Hidden Verses Mode", goal planning and mistake history in Premium
  ([Tarteel, App Store US](https://apps.apple.com/us/app/-/id1391009396)) and allows one free goal
  ([Tarteel support](https://support.tarteel.ai/en/articles/12782033-how-do-i-use-the-goals-feature)); the resulting "pay to
  memorize?" anger is documented in UX26.
- YouVersion: "every YouVersion product is completely free with no ads or purchases", funded by Life.Church and donations
  ([YouVersion privacy policy](https://www.bible.com/privacy)).
- Christian prayer apps: Hallow's $70/year drew "money grab" criticism and unease that ads "utilise religious elements" (July 2025)
  ([IBTimes UK](https://www.ibtimes.co.uk/hallow-app-controversy-why-some-users-call-it-money-grab-why-its-banned-some-countries-1738240)).
- Religious permissibility is not the issue: Islam Q&A calls a sincere Quran/hadith app "a great and blessed good deed" and sees
  nothing wrong in selling it on the App Store, provided specialists check its accuracy
  ([IslamQA 187114](https://islamqa.info/en/answers/187114)). The issue is fairness and dignity, not legality.

**What this means for Quran Hifz**

1. Do not sell home-screen slots. Editing the home screen is navigation: free for everyone, on both platforms, with no cap on free
   cards. Charging for "my own screen" reads as charging for access to free features by another route.
2. Must stay free (as UX26 already says, now extended): reading, listening, translations and tafsir, text size, the whole lesson loop
   (listen, read, recall from memory, repeat, revision cycle), home customization, goals and reminders, offline audio.
3. Hifz+ (iOS only) can carry ongoing value that costs money or is real depth: voice check of recitation, iCloud sync, detailed
   statistics and mistake history, extra reading themes and app icons (Pillars model). A Hifz+ card may sit in the module library
   with a «Hifz+» label; it sells the feature, not the place.
4. No paywall inside onboarding; first offer only after the first finished lesson or reading session. Never revoke something that
   was free (3.1.2(a) spirit, Pillars review).
5. For people who cannot pay: a "Request Hifz+ free" path with no questions and no religious wording (Apple offer codes), unlike the
   Quranly prompt. Never phrase a refusal in terms of Allah or guilt.

---

## 4. Reading views for translation readers

**Findings**

- Quran.com reading tabs: "Verse by Verse", plus Arabic and Translation focus views; settings let people choose Arabic, Translation
  or Word-by-Word ([Quran.com guide](https://quran.com/explore/build-your-personalized-quran-experience)). On Jan 16, 2026 it added a
  book-style "Translation Reading Mode": open Reading mode → "Translation Mode" → pick the translation; built "especially for readers
  who engage with the Quran through translation" ([Quran.com update](https://quran.com/product-updates/new-translation-reading-mode-read-like-a-book)).
- A 2022 request on Quran.com for an option to hide the Arabic got a reply citing a Hanafi ruling that publishing a translation
  without the Arabic is not permissible; the requester answered that it should only be an option
  ([feedback.quran.com](https://feedback.quran.com/feature-requests/p/only-translation)).
- Tarteel: two layouts, Adaptive (reflowing, any size) and the 15-line Mushaf, switched in settings (March 2025)
  ([Tarteel blog](https://tarteel.ai/blog/tarteel-ai-adaptive-mode/)); in Adaptive mode one translation shows at a time, more by
  long-press ([Tarteel support](https://support.tarteel.ai/en/articles/12414411-translations)).
- Muslim Pro: translations and transliteration show only in "List" view, toggled under the surah's settings → Text settings
  ([Muslim Pro Help](https://support.muslimpro.com/hc/en-us/articles/360028179492-How-to-change-the-Quran-transliteration);
  [missing translation](https://support.muslimpro.com/hc/en-us/articles/215349088-Why-is-my-Quran-translation-missing)).
- Users want the switch on the reading screen: a Quran Explorer reviewer asks for "a shortcut button/toggle… added to the main
  interface" to show or hide translation (April 2023) ([App Store MY](https://apps.apple.com/my/app/quran-explorer/id451133186)); an
  Ayah reviewer was upset that the English translation vanished after an update because following in English was "a huge part" of
  use ([Ayah, App Store BE](https://apps.apple.com/be/app/ayah-quran-app/id706037876)); Ayah offers translations by holding Page
  Settings ([Ayah, App Store HK](https://apps.apple.com/hk/app/id706037876)).
- Translation-only readers exist as a niche: "Quran: Monotheist Translation" added "a new option to hide Arabic text" (Nov 2024)
  ([App Store](https://apps.apple.com/us/app/quran-monotheist-translation/id6695758521)).
- Books apps put the layout switch in the "Aa" menu: Kindle's Continuous Scrolling (March 2018) is toggled from Aa → Layout
  ([MacRumors](https://www.macrumors.com/2018/03/19/amazon-kindle-ipad-split-view/);
  [TeleRead](https://teleread.org/2018/03/21/kindle-ios-app-now-allow-vertical-scrolling-window-splitting/)).
- Vertical one-ayah-per-screen feeds are marketed as "just like your favorite social media apps"
  ([QuranScroll](https://apps.apple.com/app/id6745479453)). NN/g: pages that "altered the rate and duration of scrolling while also
  requiring the user to read text" had the most severe usability problems; scrolljacking threatens "user control and freedom"
  (Aug 2023) ([NN/g, Scrolljacking 101](https://www.nngroup.com/articles/scrolljacking-101/)). HIG: vertical page-by-page navigation
  "works only when detail views are short" ([HIG, Lists and tables](https://developer.apple.com/design/human-interface-guidelines/lists-and-tables)),
  and long ayahs (2:282) are not short.

**What this means for Quran Hifz**

1. Drop the snap-per-ayah vertical feed ("scroll to Quran", owner point 5). The meaning reader becomes an ordinary continuous scroll,
   ayah after ayah, with ayah numbers as anchors and the mushaf page number visible.
2. One control for what is shown, in the reader's «Aa» sheet and remembered per person: «Арабский и перевод» / «Только перевод» /
   «Только арабский» (a segmented control). Whoever chose «Понимать смысл» in onboarding starts in a translation view, so a
   translation reader does zero extra steps (point 6).
3. «Только перевод» is a reading view, not removal: the ayah's Arabic stays one tap away in its menu and in «Слушать». Because some
   scholars object to translation without Arabic, keep «Арабский и перевод» as the default and consider a one-line note from a
   scholar the owner trusts.
4. «Страницы / Текст» stays (UX26). With three content views plus two layouts, keep them as two separate, labelled choices
   (layout: pages or text; content: Arabic, translation or both) rather than one long list of modes.
5. The bottom panel keeps only Play and «⋯»; «Перевод вслух», wallpaper and «В тексте» go into the menu (point 8).

---

## 5. Fast navigation in long text (scrubbers)

**Findings**

- Apple Books: touch and hold Contents, drag left or right, release to jump (current guide); older versions had a page slider at
  the bottom ([Apple Support, Books](https://support.apple.com/kb/HT201478)).
- Kindle Page Flip (2016): drag along the progress bar to skim; a "Back to loc x" banner and a filled dot keep the reading place,
  and the last three jump points are marked ([MacRumors](https://www.macrumors.com/2016/06/28/amazon-announces-page-flip/);
  [Amazon press](https://press.aboutamazon.com/uk/2016/6/amazon-announces-page-flip-a-new-way-to-hop-skim-and-jump-through-kindle-books)).
- iOS has had a draggable scroll indicator since iOS 13 (scroll a bit, then press and hold the indicator), but it is invisible until
  you scroll and widely unknown ([TidBITS, 2019](https://tidbits.com/2019/11/25/tipbits-scroll-more-quickly-in-ios-13/)). HIG:
  the indicator shows beginning, middle or end; page-by-page scrolling can help, with a little overlap kept between pages
  (updated June 8, 2026) ([HIG, Scroll views](https://developer.apple.com/design/human-interface-guidelines/scroll-views)).
- HIG page controls: "More than about 10 dots are hard to count"; with more, use another arrangement
  ([HIG, Page controls](https://developer.apple.com/design/human-interface-guidelines/page-controls)). HIG lists: do not combine a
  trailing index with trailing disclosure chevrons, because one triggers the other
  ([HIG, Lists and tables](https://developer.apple.com/design/human-interface-guidelines/lists-and-tables)); SwiftUI has
  `sectionIndexLabel(_:)` for list indexes ([Apple docs](https://developer.apple.com/documentation/swiftui/view/sectionindexlabel(_:))).
- Android: Google Photos' date scrubber (drag a handle on the right edge, a month/year label follows) is the reference; its web grid
  pre-allocates space so the scrollbar stays truthful ([Google Design](https://medium.com/google-design/45b714dfbed1)); Google is
  bringing the same scrubber to the system photo picker (Oct 2025)
  ([Android Authority](https://www.androidauthority.com/android-photo-picker-date-scrubber-voice-search-3607570)). The stock fast
  scroll thumb becomes "extremely tiny" in long lists ([Fritz AI](https://fritz.ai/adding-fast-scroll-to-recyclerview-in-android/));
  libraries such as AndroidFastScroll fill the gap ([GitHub](https://github.com/zhanghai/AndroidFastScroll)).
- Older adults: on touchscreens dragging stayed relatively slow compared with other movements, though touch narrowed the age gap
  versus a mouse (CHI 2013) ([Findlater et al.](https://faculty.washington.edu/wobbrock/pubs/chi-13.04.pdf)); WCAG 2.5.7 requires a
  non-drag alternative ([W3C](https://www.w3.org/WAI/WCAG22/Understanding/dragging-movements.html)).
- Quran apps mostly use pickers ("go to surah / juz / page"); Open Mushaf shows current, first and last page with neighbours and a
  page-number field ([Open Mushaf docs](https://www.mintlify.com/adelpro/open-mushaf-native/guides/navigation)); a Quran Explorer
  reviewer complained of "rapid scrolling" to find a page ([App Store MY](https://apps.apple.com/my/app/quran-explorer/id451133186)).

**What this means for Quran Hifz**

1. In the text reader: a visible handle on the trailing edge that appears while scrolling (Google Photos style), at least 44 pt
   tall, with a large bubble while dragging: «Стр. 45 · Джуз 3 · Аль-Бакара», and a light haptic tick at each juz and surah start.
2. Tapping the page badge (no drag needed) opens a «Перейти» sheet: surah, juz, page or ayah number. This satisfies WCAG 2.5.7 and
   suits people who find dragging hard.
3. In «Страницы»: a bottom slider shown with the toolbar, page number live while dragging, plus a Kindle-style «Назад к стр. 12»
   chip after any jump, so nobody loses their place.
4. Remove the up/down buttons (point 9) and do not use page dots; no letter index next to chevrons.

---

## 6. Settings structure

**Findings**

- HIG Settings (June 10, 2024): give defaults that suit most people; "Minimize the number of settings"; put general, rarely changed
  options in settings; put task-specific options (showing or hiding parts of a view, filters) in the screens they affect; don't make
  redundant copies of system-wide settings; add only the rarest options to the system Settings app and link to it
  ([HIG, Settings](https://developer.apple.com/design/human-interface-guidelines/settings)).
- Android settings pattern: an overview list of the most important settings with their current values as secondary text;
  "For 15 or more settings, group related settings under a subscreen"; the row label must match the subscreen title; keep version,
  licensing and account management out of settings; frequent contextual preferences belong next to the feature; labels avoid
  "Set, Change, Edit, Manage" ([Android Developers](https://developer.android.com/design/ui/mobile/guides/patterns/settings)).
- Navigation: a tab keeps its own navigation state ([HIG, Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars));
  the standard Back button "lets them retrace their steps through a hierarchy", and titles stay under 15 characters
  ([HIG, Toolbars](https://developer.apple.com/design/human-interface-guidelines/toolbars)). A tab root is the top of its hierarchy,
  so it has nothing to go back to. Rows that open a level use a disclosure indicator; an info button never navigates
  ([HIG, Lists and tables](https://developer.apple.com/design/human-interface-guidelines/lists-and-tables)).
- iOS has a per-app language setting (iOS 13+) in the system Settings app, offering only languages the app supports
  ([Apple QA1828](https://developer.apple.com/library/archive/qa/qa1828/_index.html);
  [How-To Geek](https://www.howtogeek.com/441716/how-to-change-the-language-of-an-app-on-your-iphone-or-ipad/)).
- Buttondown (March 2024) moved back from one long settings page to a few essentials with links to sub-pages and called the long
  page a design failure ([Buttondown](https://buttondown.com/blog/2024-03-14)).
- Naming (WWDC26): name for what a thing does for people, set the right expectation, stay consistent with existing vocabulary, test
  names out loud ([WWDC26, Craft clear names](https://developer.apple.com/videos/play/wwdc2026/290)). This applies to the «Все»
  filter (point 4) too.

**What this means for Quran Hifz**

1. Settings is the root of its own `NavigationStack` (Android: its own back-stack root), so it never shows a back button (point 3).
2. Root list of about 7 rows, each opening one screen, with the current value on the right: «Текст и шрифт» (Аа), «Перевод» (язык,
   издание), «Чтец и звук», «Напоминания» (all reminders, seasonal ones included, behind one row), «Оформление» (тема, шрифт
   арабского), «Мои цели и главная», and on iOS «Hifz+»; then a small group «Помощь», «О приложении» (version, licences, letters).
3. Everything task-bound moves to its task: reading view and size in «Аа», reciter and speed in the player, lesson size in the lesson.
   Settings is the second path, never the only one (UX26).
4. Do not duplicate system settings: interface language links to the iOS per-app language screen (the translation language stays
   in-app); notification permission links to system settings; theme follows the system unless the person picks a reading paper.
5. Shrink the «Текст и шрифт» preview (point 1) to one or two lines inside the row group, not a block above it.

---

## 7. Connections between features

**Findings**

- Quran.com Study Mode (Jan 22, 2026): one place per ayah for tafsir, reflections, lessons, related verses, hadith (Feb 2026),
  answers and qira'at, browsable ayah by ayah (June 2026), shareable by link (June 29, 2026); study languages chosen in one place
  (Aug 2026); named reading bookmarks and a reading-history calendar (Sept 2026); the homepage combines your plan, recent searches and
  features (July 2026) ([Quran.com product updates](https://quran.com/en/product-updates)).
- YouVersion: from a tapped verse, highlight, bookmark, private or public note, share, Verse Image, and Compare versions side by
  side ([YouVersion, App Store US](https://apps.apple.com/us/app/bible/id282935706)); Daily Refresh links Verse of the Day → Guided
  Scripture → Guided Prayer with "continue cards" (Dec 2023) ([Apptopia](https://apptopia.com/ios/app/282935706/about)).
- Bayyinah's redesign (v3.1.3) added "a dedicated home page to serve content and continue where you left off"; reviewers still
  report lost positions and no audio bookmarks ([Bayyinah, App Store US](https://apps.apple.com/us/app/bayyinah-btv/id1530635769?l=en)).
- Tarteel ties recitation to review: mistake history highlights weak spots, ayahs can be grouped by memorization method (March 2025)
  ([Tarteel blog](https://tarteel.ai/blog/tarteel-ai-adaptive-mode/)).
- Apple Books Home is "the place to pick up where you left off" through a Continue section
  ([Apple Support, Books for Mac](https://support.apple.com/guide/books/ibks5f526382)).
- The Headspace test showed the cost of a weak link: returning users "may have struggled to find their course on the Today page"
  ([Irrational Labs](https://irrationallabs.com/case-studies/headspace-doubled-course-starts/)).

**What this means for Quran Hifz**

1. One ayah menu, the same everywhere (reader, lesson, search): «Смысл» (translation and tafsir), «Слушать отсюда», «Выучить этот
   аят», «Закладка / заметка», «Поделиться». Five verbs, no more (point 20).
2. No dead ends: when a surah or a reading session ends, one card offers the next natural step: «Прочитать смысл прочитанного»,
   «Выучить последние аяты», or «Дальше: сура N». After a lesson: «Прочитать эти аяты со смыслом».
3. The home «Продолжить» card always shows the single most relevant next action (resume reading at 2:255, or the lesson's next step).
4. Remove duplicate entry points instead of adding links: «Слушать» in the surah chip row duplicates the player (point 12); the chip
   row folds into the ayah menu and the header «⋯» (point 11).

---

## 8. What makes a memorization lesson useful (new evidence)

**Findings**

- A teacher's diagnosis of a student who "revised every day for a year" but fell apart in salah: no teacher, no accountability, too
  fast, no structured cycle. Remedy: recite to a person weekly, go slowly and pause at each waqf, a fixed cycle through everything
  memorised, recite aloud from memory, mark the page where you stumbled and start there next time, test it in salah (June 2026)
  ([Qari Mubashir](https://qari.substack.com/p/he-revised-every-single-day-for-a)). Readers' stories: half the Quran forgotten and
  restarted, plans dropped under study pressure, one person gave up about 20 times over nine years (2023)
  ([Qari Mubashir](https://qari.substack.com/p/whats-your-struggle-with-quran-revision)).
- Amounts vary widely by school: "recent" (sabqi) from 2–3 pages to the last 15–20 pages or a juz; "old" (manzil) often a juz a day
  or the whole memorised part every 5–7 days ([QuranSheikh](https://www.quransheikh.com/quran-hifz-revision-schedule/)). A fixed rule
  would be wrong for many people; the size has to come from what the person knows and has time for.
- Retrieval matters more than an exact schedule: for text, repeated retrieval improved long-term retention, while expanding versus
  equal spacing did not matter (Karpicke & Roediger 2010, Memory & Cognition)
  ([PubMed](https://pubmed.ncbi.nlm.nih.gov/19966244/);
  [WashU profile](https://profiles.wustl.edu/en/publications/is-expanding-retrieval-a-superior-method-for-learning-text-materi/));
  expanding schedules help less, or reverse, for material that is forgotten slowly
  ([Storm, Bjork & Storm 2010](https://bjorklab.psych.ucla.edu/wp-content/uploads/sites/13/2016/07/Storm_Bjork_Storm_2010.pdf)).
- Meaning is not required for retention: in a study of 10 hafiz, half did not understand Arabic yet matched those who did on Quranic
  memory, which the authors call unexpected; memorising the Quran did not raise general memory capacity (2020, Memory)
  ([Black et al., White Rose](https://eprints.whiterose.ac.uk/id/eprint/164378/)). A study of a man who memorised Paradise Lost
  credits long repetition combined with analysis of the poem's structure and meaning (2010)
  ([Seamon et al.](https://www.gwern.net/docs/spaced-repetition/2010-seamon.pdf), from the paper's abstract as summarised in search).
- Graded muraja'ah predicted both recall and retention in an Indonesian pesantren sample (2026, correlational)
  ([Dar al-Ulum journal](https://e-jurnal.unisda.ac.id/index.php/dar/article/view/14323)). A Malaysian study: AI helps find errors
  and structure repetition but "cannot replace the role of teachers" in discipline, etiquette and understanding
  ([Quranica](https://ejournal.um.edu.my/index.php/quranica/article/download/64953/18918/180628)).
- Tools today: Tarteel hides verses (Premium), has a Test Mode that drops you at random places in what you know, and keeps mistake
  history ([Tarteel, App Store US](https://apps.apple.com/us/app/-/id1391009396)); its flexible goals re-plan when you fall behind,
  and Review/Memorize count only with ayahs hidden
  ([Tarteel support](https://support.tarteel.ai/en/articles/12782033-how-do-i-use-the-goals-feature)). Quran Companion loops an ayah
  up to 10 times and records your own recitation ([App Store JP](https://apps.apple.com/jp/app/id1111843462)). Sabaq serves schools,
  with teachers given access by the madrasa ([App Store](https://apps.apple.com/app/id1568365115)).

**What this means for Quran Hifz**

1. The lesson is sized from onboarding ("what I know", "minutes a day") and shows its result in plain numbers: «Новое: Аль-Мульк 1–5
   · Недавнее: 3 стр. · Старое: джуз 29, 1/4 · ≈ 15 мин». The old part is a visible cycle: «Весь выученный текст за 7 дней».
2. Recall means aloud, from memory, ayah by ayah, pausing at waqf marks; a peek is allowed and counted. A one-tap «Трудно» on a
   page or ayah puts it first in the next lesson (teacher practice, Tarteel mistake history).
3. Keep scheduling simple and fixed (new → recent → old cycle) rather than a clever expanding algorithm; the evidence says the count
   of honest recalls matters more than the interval pattern. Hide the scheduler (UX26).
4. Add the two things teachers say apps miss: «Прочитать в намазе сегодня: Аль-Мульк 1–5» as an optional real-life test, and
   «Прочитать кому-то» (record and send to a teacher or relative, or tick «Прочитал учителю»). Say plainly that the app supports a
   teacher and does not replace one.
5. Meaning is an optional enrichment beside the lesson (one tap to the translation of the ayahs being learned), never a gate: the
   York study shows non-Arabic speakers memorise as well.

---

## 9. Explainer video for the redesign (3–4 minutes, narrated)

**Findings**

- Wistia's 2024 report (2023 data): 3–5-minute videos average 43% engagement, instructional ones 74%; engagement for 1–5 minutes is
  about the same whatever the length, and drops above five minutes
  ([Wistia](https://wistia.com/learn/marketing/insights-state-of-video-report)).
- NN/g (Jan 2020): users complain that videos "don't get to the point quickly enough"; show the duration, add captions, add chapters
  for longer videos, split multi-step processes ([NN/g, Instructional video](https://www.nngroup.com/articles/instructional-video-guidelines/)).
- Mayer's multimedia principles: segmenting (learner-paced chunks), signaling (cues for the structure), coherence (cut extraneous
  words, pictures and sounds), redundancy (no full on-screen text repeating the narration, short labels are fine), temporal
  contiguity (voice and visuals in sync) ([Mayer, research-based principles](https://www.unh.edu/teaching-learning-resource-hub/sites/default/files/media/2023-06/itow-research-based-principles-for-designing-multimedia-instruction-mayer.pdf)).
- Script length: about 130–150 spoken words per minute is the common rule
  ([Neil Patel](https://neilpatel.com/blog/creating-a-explainer-video/);
  [Wyzowl](https://www.wyzowl.com/the-5-secrets-to-writing-an-amazing-explainer-video-script/)).
- Synthetic voice: Mayer's "voice principle" favours a friendly human voice, but Craig & Schroeder (2017, 2019) found modern TTS
  matched a human voice on learning, as summarised by a vendor ([ReadSpeaker](https://www.readspeaker.com/blog/elearning-voice));
  critics note the older evidence used old engines ([Education and Information Technologies, 2022](https://link.springer.com/10.1007/s10639-022-11255-6)).

**What this means for Quran Hifz**

1. Target 3:30, about 450–500 words of Russian narration at a calm ~135 wpm; show "3:30" next to the link.
2. Structure: 0:00–0:20 the problem in the owner's own words ("too much is packed in"); 0:20–0:45 one principle ("one question sets
   the app up; everything else is one tap away"); 0:45–2:50 five chapters of 20–25 s each, each a before/after: onboarding, home,
   reading, lesson, settings; 2:50–3:15 what is removed; 3:15–3:30 the decisions the owner must make.
3. Show real recordings of the current build for "before" and the mockups for "after" in the same device frame, side by side, with a
   highlight ring on each tap timed to the words (signaling, contiguity).
4. Chapter titles on screen; only short labels, not full subtitles of the voice-over (redundancy); captions as a separate file for
   viewing without sound. No music under the voice, or very quiet.
5. Use a warm, conversational ElevenLabs voice and listen to the whole track once before sharing; mispronounced Arabic terms (сура,
   аят, хатм) must be fixed with phonetic spelling.

---

## Gaps and checks

- Reddit and Google Play review text were not reachable; Android-side and Central Asian user voices are still thin.
- No public description of Tarteel's or Quran.com app's first-run questions was found; both should be checked on a device.
- No study measures paywalled home customization specifically; the paywall advice rests on reviews, Apple's rules and analogous
  backlash (Pillars widget, Fitbit).
- The religious question on translation-only reading needs a scholar the owner trusts; this note only reports that the objection exists.
- Before building: a 5-person test with older users for "find your translation", "add a card to the home screen" and "jump to page 300".

---

## Sources

Apple
- [HIG, Onboarding](https://developer.apple.com/design/human-interface-guidelines/onboarding)
- [HIG, Settings](https://developer.apple.com/design/human-interface-guidelines/settings)
- [HIG, Tab bars](https://developer.apple.com/design/human-interface-guidelines/tab-bars)
- [HIG, Toolbars](https://developer.apple.com/design/human-interface-guidelines/toolbars)
- [HIG, Lists and tables](https://developer.apple.com/design/human-interface-guidelines/lists-and-tables)
- [HIG, Scroll views](https://developer.apple.com/design/human-interface-guidelines/scroll-views)
- [HIG, Page controls](https://developer.apple.com/design/human-interface-guidelines/page-controls)
- [SwiftUI sectionIndexLabel(_:)](https://developer.apple.com/documentation/swiftui/view/sectionindexlabel(_:))
- [WWDC26, Principles of great design](https://developer.apple.com/videos/play/wwdc2026/250)
- [WWDC26, Craft clear names for features and labels](https://developer.apple.com/videos/play/wwdc2026/290)
- [WWDC26, Platforms State of the Union recap](https://developer.apple.com/videos/play/wwdc2026/122/)
- [App Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)
- [Apple Support, Custom Plans in Fitness+](https://support.apple.com/guide/fitness-plus/apdf222051d8/ios)
- [Apple Support, Health app](https://support.apple.com/104997)
- [Apple Support, Books on iPhone](https://support.apple.com/kb/HT201478)
- [Apple Support, Books for Mac (Continue)](https://support.apple.com/guide/books/ibks5f526382)
- [Apple QA1828, app language](https://developer.apple.com/library/archive/qa/qa1828/_index.html)

Google, W3C, NN/g and other guidance
- [Android, Settings pattern](https://developer.android.com/design/ui/mobile/guides/patterns/settings)
- [W3C, Understanding SC 2.5.7 Dragging Movements](https://www.w3.org/WAI/WCAG22/Understanding/dragging-movements.html)
- [NN/g, Customization vs personalization (2016)](https://www.nngroup.com/articles/customization-personalization/)
- [NN/g, Customization features report](https://www.nngroup.com/reports/customization-features/)
- [NN/g, Scrolljacking 101 (2023)](https://www.nngroup.com/articles/scrolljacking-101/)
- [NN/g, Instructional video guidelines (2020)](https://www.nngroup.com/articles/instructional-video-guidelines/)
- [UIE, Do users change their settings? (2011)](https://archive.uie.com/brainsparks/2011/09/14/do-users-change-their-settings/)
- [Google Design, Building the Google Photos web UI](https://medium.com/google-design/45b714dfbed1)
- [Android Authority, photo picker date scrubber (2025)](https://www.androidauthority.com/android-photo-picker-date-scrubber-voice-search-3607570)
- [Fritz AI, fast scroll in RecyclerView](https://fritz.ai/adding-fast-scroll-to-recyclerview-in-android/)
- [AndroidFastScroll](https://github.com/zhanghai/AndroidFastScroll)
- [TidBITS, scroll faster in iOS 13](https://tidbits.com/2019/11/25/tipbits-scroll-more-quickly-in-ios-13/)
- [MacRumors, iOS 18 Control Center](https://www.macrumors.com/guide/ios-18-control-center/)
- [How-To Geek, per-app language](https://www.howtogeek.com/441716/how-to-change-the-language-of-an-app-on-your-iphone-or-ipad/)
- [Buttondown, settings pages (2024)](https://buttondown.com/blog/2024-03-14)

Onboarding and growth case studies
- [Irrational Labs, Headspace course starts](https://irrationallabs.com/case-studies/headspace-doubled-course-starts/)
- [Appcues GoodUX, Headspace onboarding](https://goodux.appcues.com/blog/headspaces-mindful-onboarding-sequence)
- [Appcues GoodUX, Calm new user experience](https://goodux.appcues.com/blog/calm-app-new-user-experience)
- [HelpGuide, Calm review](https://helpguide.org/handbook/online-therapy/calm-app-review)
- [Adapty, State of Onboarding 2026](https://adapty.io/state-of-onboarding/report/)
- [First Round Review, Duolingo A/B testing (2017)](https://review.firstround.com/the-tenets-of-a-b-testing-from-duolingos-master-growth-hacker)
- [ScreensDesign, Quranly onboarding](https://screensdesign.com/showcase/quran-by-quranly)

Home screens and redesigns
- [iDrop News, Fitness Summary (2024)](https://www.idropnews.com/how-to/how-to-customize-your-iphones-fitness-summary/227225)
- [Digit Patrox, Fitness Summary](https://digitpatrox.com/tailor-your-iphones-fitness-summary-to-your-workouts/)
- [Monzo, new Home screen (2023)](https://monzo.com/blog/the-new-and-improved-home-screen)
- [NatWest, widgets](https://www.natwest.com/support-centre/banking-from-home/how-to-use-the-mobile-app/what-is-the-widgets-feature.html)
- [Google blog, Fitbit redesign (2023)](https://blog.google/products/fitbit/fitbit-app-redesign/)
- [Gadgets & Wearables, Fitbit fixes (2023)](https://gadgetsandwearables.com/2023/11/15/fitbit-app-redesign-update/)
- [TechRadar, Fitbit redesign criticism](https://www.techradar.com/health-fitness/fitbit-fans-arent-happy-about-the-official-apps-redesign-heres-why)
- [PiunikaWeb, Google Health backlash (2026)](https://piunikaweb.com/2026/05/25/google-health-app-fitbit-backlash-missing-features-ui-changes/)
- [9to5Google, Google Health roadmap (2026)](https://9to5google.com/2026/05/27/google-health-roadmap-fitbit-backlash/)

Quran, Muslim and other faith apps
- [Muslim Pro Help, profile and onboarding](https://support.muslimpro.com/hc/en-us/articles/4648775233549-Setting-Up-A-Muslim-Pro-Profile)
- [Muslim Pro Help, Quran Learn onboarding](https://support.muslimpro.com/hc/en-us/articles/29156070055321-Quran-Learn-Guided-Onboarding)
- [Muslim Pro Help, transliteration](https://support.muslimpro.com/hc/en-us/articles/360028179492-How-to-change-the-Quran-transliteration)
- [Muslim Pro Help, missing translation](https://support.muslimpro.com/hc/en-us/articles/215349088-Why-is-my-Quran-translation-missing)
- [Quran.com product updates](https://quran.com/en/product-updates)
- [Quran.com, Translation Reading Mode (2026)](https://quran.com/product-updates/new-translation-reading-mode-read-like-a-book)
- [Quran.com, personalized experience guide](https://quran.com/explore/build-your-personalized-quran-experience)
- [feedback.quran.com, Only translation](https://feedback.quran.com/feature-requests/p/only-translation)
- [Tarteel support, Goals](https://support.tarteel.ai/en/articles/12782033-how-do-i-use-the-goals-feature)
- [Tarteel support, Translations](https://support.tarteel.ai/en/articles/12414411-translations)
- [Tarteel blog, Adaptive Mode (2025)](https://tarteel.ai/blog/tarteel-ai-adaptive-mode/)
- [Tarteel, App Store US](https://apps.apple.com/us/app/-/id1391009396)
- [Pillars, App Store US](https://apps.apple.com/us/app/-/id1559086853)
- [BuzzFeed News, Pillars](https://www.buzzfeednews.com/article/ikrd/pillars-app)
- [Quranly, App Store NG](https://apps.apple.com/ng/app/quranly/id1559233786)
- [Quranly, App Store PK](https://apps.apple.com/pk/app/quranly/id1559233786)
- [QuranPlanner, App Store](https://apps.apple.com/app/id6753586634)
- [Tadabbur, App Store](https://apps.apple.com/app/id6766132608)
- [QuranScroll, App Store](https://apps.apple.com/app/id6745479453)
- [Quran Explorer, App Store MY](https://apps.apple.com/my/app/quran-explorer/id451133186)
- [Quran: Monotheist Translation, App Store](https://apps.apple.com/us/app/quran-monotheist-translation/id6695758521)
- [Ayah, App Store BE](https://apps.apple.com/be/app/ayah-quran-app/id706037876)
- [Ayah, App Store HK](https://apps.apple.com/hk/app/id706037876)
- [Quran Companion, App Store JP](https://apps.apple.com/jp/app/id1111843462)
- [Sabaq, App Store](https://apps.apple.com/app/id1568365115)
- [Open Mushaf, navigation docs](https://www.mintlify.com/adelpro/open-mushaf-native/guides/navigation)
- [Bayyinah BTV, App Store US](https://apps.apple.com/us/app/bayyinah-btv/id1530635769?l=en)
- [YouVersion Bible, App Store US](https://apps.apple.com/us/app/bible/id282935706)
- [YouVersion release notes via Apptopia](https://apptopia.com/ios/app/282935706/about)
- [YouVersion privacy policy](https://www.bible.com/privacy)
- [Al Jazeera, Muslim Pro data (2020)](https://www.aljazeera.com/news/2020/11/17/report-us-military-buying-location-data-on-popular-muslim-apps)
- [Middle East Eye, Muslim Pro users (2020)](https://www.middleeasteye.net/news/us-military-data-muslim-pro-app-denounced)
- [IBTimes UK, Hallow (2025)](https://www.ibtimes.co.uk/hallow-app-controversy-why-some-users-call-it-money-grab-why-its-banned-some-countries-1738240)
- [IslamQA 187114, making and selling Islamic apps](https://islamqa.info/en/answers/187114)

Books apps
- [MacRumors, Kindle Page Flip (2016)](https://www.macrumors.com/2016/06/28/amazon-announces-page-flip/)
- [Amazon press, Page Flip (2016)](https://press.aboutamazon.com/uk/2016/6/amazon-announces-page-flip-a-new-way-to-hop-skim-and-jump-through-kindle-books)
- [MacRumors, Kindle continuous scrolling (2018)](https://www.macrumors.com/2018/03/19/amazon-kindle-ipad-split-view/)
- [TeleRead, Kindle vertical scrolling (2018)](https://teleread.org/2018/03/21/kindle-ios-app-now-allow-vertical-scrolling-window-splitting/)

Memorization and learning research
- [Qari Mubashir, "He revised every single day for a year" (2026)](https://qari.substack.com/p/he-revised-every-single-day-for-a)
- [Qari Mubashir, struggles with revision (2023)](https://qari.substack.com/p/whats-your-struggle-with-quran-revision)
- [QuranSheikh, revision schedule](https://www.quransheikh.com/quran-hifz-revision-schedule/)
- [Black, Mushtaq, Baddeley & Kapur 2020, Memory](https://eprints.whiterose.ac.uk/id/eprint/164378/)
- [Karpicke & Roediger 2010, PubMed](https://pubmed.ncbi.nlm.nih.gov/19966244/)
- [Karpicke & Roediger 2010, WashU profile](https://profiles.wustl.edu/en/publications/is-expanding-retrieval-a-superior-method-for-learning-text-materi/)
- [Storm, Bjork & Storm 2010](https://bjorklab.psych.ucla.edu/wp-content/uploads/sites/13/2016/07/Storm_Bjork_Storm_2010.pdf)
- [Seamon, Punjabi & Busch 2010, Paradise Lost](https://www.gwern.net/docs/spaced-repetition/2010-seamon.pdf)
- [Tiered muraja'ah study, Dar al-Ulum (2026)](https://e-jurnal.unisda.ac.id/index.php/dar/article/view/14323)
- [Quranica, AI and Quran memorization](https://ejournal.um.edu.my/index.php/quranica/article/download/64953/18918/180628)
- [Findlater et al. 2013, CHI](https://faculty.washington.edu/wobbrock/pubs/chi-13.04.pdf)

Video
- [Wistia, 2024 State of Video insights](https://wistia.com/learn/marketing/insights-state-of-video-report)
- [Mayer, research-based principles for multimedia instruction](https://www.unh.edu/teaching-learning-resource-hub/sites/default/files/media/2023-06/itow-research-based-principles-for-designing-multimedia-instruction-mayer.pdf)
- [Neil Patel, explainer videos](https://neilpatel.com/blog/creating-a-explainer-video/)
- [Wyzowl, explainer video scripts](https://www.wyzowl.com/the-5-secrets-to-writing-an-amazing-explainer-video-script/)
- [ReadSpeaker, voice in e-learning](https://www.readspeaker.com/blog/elearning-voice)
- [Education and Information Technologies 2022, TTS and learning](https://link.springer.com/10.1007/s10639-022-11255-6)
