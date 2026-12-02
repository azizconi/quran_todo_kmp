# Self-explanatory daily sessions in learning/habit apps, feature discovery in Quran apps, and Quran vocabulary in Russian, Tajik, Uzbek and Turkish

Research date: 2026-11-27. Where a claim comes from a search-engine summary rather than a page I fetched and read, it is marked "(search summary)". Treat those as leads that should be spot-checked before quoting in product copy.

---

## 1. How do the best learning and habit apps make the daily session obvious without tutorials (one primary action, visible steps, plain names, "done for today", recovery, streak pressure, teaching in context)?

### Takeaway
The leading apps settled on a single guided path with one "next" node and a tiny, unambiguous definition of "done for today". Duolingo counts one lesson toward the streak. Brilliant counts 3 problems or one lesson. They forgive misses mechanically (freezes, charges, revival), and they teach mechanics at the moment of use, not through up-front tutorials. Peer-reviewed work shows that a broken streak demotivates, especially when users blame themselves. Recovery design and wording matter as much as the streak itself.

### Cited Findings

**One path, one next action**
- Duolingo replaced its skill tree with a linear path. The reason given: learners "often wondered whether they were using Duolingo 'correct' or 'best' way", and the company wanted "a clear path to follow". The post is dated May 6, 2022, and the path launched for all learners on November 1, 2022. — [Duolingo blog: new home screen design](https://blog.duolingo.com/new-duolingo-home-screen-design)
- Path details:
  - Each circle is one level, and tapping a circle opens a popup with the lesson topic.
  - Unit headers use plain-language goals ("get directions" instead of "City 3"), and each unit has a guidebook in its top-right corner.
  - A floating arrow in the bottom-right corner jumps back to the learner's current spot.
  - Practice and Stories are built into the path, and new and old material is interleaved by spaced repetition.
  - Returning learners may be placed "at a spot earlier in the path" to finish skipped levels.

  — [Duolingo blog: new home screen design](https://blog.duolingo.com/new-duolingo-home-screen-design)
- The path drew backlash from experienced users, who lost control over lesson order and found it harder to revisit specific material. — [PiunikaWeb, Oct 17, 2022](https://piunikaweb.com/2022/10/17/duolingo-app-update-with-path-ui-faces-backlash-from-users/); [Korben](https://korben.info/en/duolingo-overhauled-courses-alienated-users.html) (search summary)
- A UX critique praised the forward-only model ("you complete a lesson, and you move on to the next lesson"). — [UX Collective: Duolingo's redesign](https://uxdesign.cc/duolingos-redesign-4-things-they-got-right-1-possible-improvement-acec8af9ec10) (search summary)
- Headspace's Today tab, refreshed in June 2026 "based on member feedback", reportedly brings back the "Checklist" style as "Essentials": Today's Meditation, The Wake Up and a 1-minute breathing exercise in one place. — [Headspace Help Center, Refreshed Today Tab Experience June 2026](https://help.headspace.com/hc/en-us/articles/51443842967195-Refreshed-Today-Tab-Experience-June-2026) (the page returned 403 to my fetcher; content is from the search summary)
- Apple's "Behind the Design" says Headspace's user research led the team to the Today tab, which gives "one-tap access to activities of varying lengths for morning, afternoon, and night". — [Behind the Design: Headspace](https://cur.at/UjZvbxT?m=web) (search summary)

**A tiny, explicit "done for today"**
- Duolingo decoupled the streak from the daily goal, so "just a single lesson each day" extends the streak and goal progress is shown separately (Anton Yu, Nov 19, 2020).
  - Rationale: learners with "intense" goals were least likely to have a streak. Almost 40% of learners who were active two days in a row without a streak had such a goal.
  - A/B results: Day-14 retention +3.3%, daily active learners +1%, share of daily learners on a streak +10.5% within 20 days, and new learners on a streak +19%.
  - Trade-off: fewer learners hit their daily goal.
  - One year later, "just over half" of daily learners had a streak of at least 7 days, up from about a third.

  — [Duolingo blog: Improving the streak](https://blog.duolingo.com/improving-the-streak)
- Brilliant extends the streak with "either 3 problems or a full lesson in a single day". A missed day consumes a "streak charge" if one is available instead of resetting. "Quick 2-minute practice sessions" keep the streak on busy days. — [Brilliant Help: What is a streak?](https://brilliant.org/help/using-brilliant/what-is-a-streak) (search summary; the page was last updated June 3, 2025)
- Design guidance from a 2026 Smashing Magazine article (Victor Ayomipo, Feb 18, 2026):
  - Make the qualifying action "as small as humanly possible while still achieving progress".
  - Define a day by the user's local calendar date ("not the server time").
  - Allow a 2–3 hour grace window.
  - The goal: "encouragement to the user, not pressure or obligation".

  — [Smashing Magazine: Designing a streak system](https://smashingmagazine.com/2026/02/designing-streak-system-ux-psychology/)

**Streak data (why apps keep streaks)**
- Duolingo, Jan 31, 2022:
  - More than 6 million people were on a streak of 7+ days.
  - Allowing up to 2 equipped Streak Freezes raised daily active learners by +0.38%.
  - Streak-extension and milestone animations raised the share of brand-new learners still active on day 7 by +1.7%.
  - Learners who reach a 7-day streak are 3.6× more likely to complete their course.
  - The post acknowledges that fear of losing a streak can stop learners from starting, and says losing a streak "doesn't erase the knowledge".

  — [Duolingo blog: How the streak builds habit](https://blog.duolingo.com/how-duolingo-streak-builds-habit)
- Jorge Mazal (former Duolingo CPO), Feb 28, 2023:
  - CURR (current-user retention) rose 21% over 4 years, cutting daily churn among the best users by over 40%.
  - The first big streak win was a late-night "streak saver" notification.
  - The share of DAU with a 7+ day streak rose almost 3×, to more than half of DAU.
  - Leaderboards raised learning time by 17% and tripled highly engaged learners.
  - Notification policy was to "protect the channel": raising notification volume needed CEO approval.

  — [Lenny's Newsletter: How Duolingo reignited user growth](https://lennysnewsletter.com/p/how-duolingo-reignited-user-growth)

**Broken streaks and recovery without guilt**
- Silverman & Barasch, "On or Off Track: How (Broken) Streaks Affect Consumer Decisions", *Journal of Consumer Research* 49(6), April 2023 (six studies):
  - A broken streak reduces continued behavior.
  - The effect is stronger when people blame themselves and weaker when the streak can be repaired.

  — [CU Boulder summary](https://www.colorado.edu/business/faculty-research/2023/04/19/or-track-how-broken-streaks-affect-consumer-decisions); [UDel record](https://udspace.udel.edu/items/42ce576b-8e1f-429a-8541-e29e48dbcfbb)
- Silverman (UDaily, Mar 7, 2024):
  - Breaking a streak is "especially demotivating", and "What counts as a streak is malleable".
  - Apps should avoid "Hey, you broke your streak!" notifications and offer alternative ways to keep a streak going.
  - Even artificial or repaired streaks still motivate.

  — [UDaily: The power of streaks](https://udel.edu/udaily/2024/march/power-of-streaks-motivation-jackie-silverman)
- Duolingo on returning users (2017, older but the clearest statement):
  - A user counts as "resurrected" after 30+ days inactive. These users are about 5% of DAU and are about 20% less likely than new users to be retained at day 7 and day 14.
  - Coming back is "almost like coming back to the app for the first time" and "can be intimidating and a little bit scary". Duolingo is building "a special experience to re-onboard" them.

  — [Duolingo blog: Back from the brink](https://blog.duolingo.com/back-from-the-brink-what-duolingo-learned-about-its-resurrected-users)
- In June 2026, Duolingo let users who had lost a streak of 30+ days restore it by completing three lessons in a row. The CPO framed it as "For years, learners have asked us for a way to recover lost streaks". — [Android Authority](https://androidauthority.com/duolingo-revive-broken-streak-event-3673004/); [PocketGamer.biz](https://www.pocketgamer.biz/duolingo-is-restoring-lost-streaks-for-a-limited-time-aiming-to-recover-lapsed-users/) (search summary)
- Duolingo engineering logs the timestamp of every attempted session during an outage and later freezes the affected day for each learner. — [Duolingo blog: Protecting streaks from site issues](https://blog.duolingo.com/protecting-streaks-from-site-issues) (search summary)

**Streak backlash**
- Paid streak repair has been criticized as charging users "for the anxiety the app itself created". — [Deceptive.design](https://www.deceptive.design/articles/when-a-user-uses-duolingo-on-a-series-of-consecutive-days-this-is-called-a-streak-if-users-miss-a-day-they-can-pay-to-repair-it) (search summary)
- Columnists describe "a bit of anxiety when you haven't completed it for the day and you're running out of time". — [The Independent via AOL, 2023](https://www.aol.com/m-duolingo-addict-language-app-063000890.html) (search summary)
- XP Boost rewards created "a distinct anxiety", and users avoid the app so as not to waste boosts. — [Android Authority: XP boost UX trap](https://androidauthority.com/duolingo-xp-boost-ux-trap-3674572) (search summary)
- Interviewees "felt liberated and relieved once a long streak ended". — [UX Collective: Reframing streaks on Duolingo](https://uxdesign.cc/3-reframing-streaks-on-duolingo-5-ideas-for-a-more-healthy-and-flexible-approach-to-language-8fd89545771e) (search summary; 3 interviews only)
- A Jan 2026 essay frames streak apps as manipulating users "via guilt, wielding your aspirations". — [Network Cultures](https://networkcultures.org/blog/2026/01/19/baby-please-dont-break-the-streak/) (search summary)

**Teaching mechanics in context, not by tutorial**
- NN/g (Alita Kendrick, June 21, 2020):
  - "Tutorials didn't improve task performance."
  - "Avoid creating app onboarding whenever possible." Users should "learn the interface by using it".
  - Onboarding is justified only for unique or unfamiliar features or when user data is needed.
  - Feature highlights work best at the moment a feature becomes useful, for example statistics after the user has logged enough data. Error messages are "teachable moments".
  - For complex flows, use an interactive walkthrough ("learn by doing").
  - Put feature promotion on the app-store page instead.

  — [NN/g: Mobile-App Onboarding](https://www.nngroup.com/articles/mobile-app-onboarding/)
- NN/g also says contextual help should be visible, but users should not be overwhelmed "with detail until they ask for it". — [NN/g: Onboarding tutorials](https://www.nngroup.com/articles/onboarding-tutorials/) (search summary)
- Duolingo's onboarding "begins with the product and ends with optional account creation" (gradual engagement). — [Appcues GoodUX](https://goodux.appcues.com/blog/duolingo-user-onboarding); [Taplytics on delayed sign-up A/B tests](https://taplytics.com/blog/duolingo-ab-test-onboarding) (search summary)

### Inferences
- For a hifz lesson, the home screen should show:
  - one primary button whose label states the action ("Начать урок" first, "Продолжить" mid-session);
  - the session as a short list of plainly named steps, each with a size ("3 аята", "~12 мин");
  - a completed state that literally says the day is done (Headspace's checklist return is a signal that users want a finite list).
- The streak should count the smallest meaningful unit: one step, or reviewing one portion. It should not count the whole plan, because Duolingo's goal/streak decoupling raised D14 retention. The full plan's progress belongs in a separate meter.
- Recovery copy should avoid self-blame framing ("вы пропустили 4 дня"), per Silverman & Barasch. It should offer a repair route, for example "сделайте сегодняшний урок, чтобы сохранить серию", plus a re-entry session that starts with review instead of new material (Duolingo's resurrected-user finding).
- Avoid paid repair and loss-framed nudges in a devotional app. The backlash about guilt and money is stronger there because the activity is worship, not a game. This is an inference; I found no source on religious apps specifically.
- Teach memorization mechanics (hide/peek, self-grading) at first use inside the lesson with a single inline hint, not in a pre-lesson carousel (NN/g).

### Gaps
- I couldn't reach Growth.Design's Duolingo case study (it isn't listed in their llms.txt index).
- Babbel, Memrise and Calm daily-session designs were not covered, for lack of tool budget. Headspace's June 2026 help page couldn't be fetched (403).
- I found no peer-reviewed study on "streak anxiety" as a clinical construct. Evidence is the JCR paper plus opinion pieces.
- Not researched: fiqh-sensitive "pause days", meaning days when some users don't recite. This needs a scholarly source and an owner decision before any design.

---

## 2. Spaced repetition UX: Anki complaints vs. modern SRS that hides scheduling. Which is better for beginners?

### Takeaway
Exposed SRS (Anki) fails beginners in a predictable way. Over-adding early, or missing a day or two, produces a wall of "due" cards, and users quit. Consumer apps (Duolingo, Tarteel Goals) hide intervals and present a fixed, small daily session; missed work is redistributed, not shown as debt. For beginners, the hidden-schedule approach with a capped daily load is better. Raw counts and intervals should stay optional.

### Cited Findings
- The Anki manual warns: "More than one Anki user has excitedly studied hundreds of new cards over their first few days", and they were then overwhelmed by reviews.
  - With a backlog, "it is recommended that you stop introducing new cards until you catch up".
  - FSRS desired retention defaults to 90% ("a good balance of retention and workload"), and workload rises sharply toward 100%.

  — [Anki Manual: Deck options](https://docs.ankiweb.net/deck-options.html)
- Anki has an option to hide the due count ("Disable this option to hide the card count at the bottom of the screen"). It also offers interval labels on the answer buttons ("Useful to know how far in the future your cards are being pushed"). — [Anki Manual: Preferences](https://docs.ankiweb.net/preferences.html)
- Forum reports:
  - "Not studying for just 2 days can result in 800 cards due."
  - A feature proposal says "seeing a massive, unending wall of cards causes many users to give up on Anki entirely".
  - Experts warn that a review cap below the average daily due count means "you will never catch up".
  - A rule of thumb: expect a daily workload of 8–10× the daily new-card limit.

  — [Anki Forums: Excessive amount of due cards](https://forums.ankiweb.net/t/excessive-amount-of-due-cards/26975); [Backlog Recovery Planner proposal](https://forums.ankiweb.net/t/proposal-backlog-recovery-planner-to-prevent-user-churn-burnout/70487); [Controlling number of reviews](https://forums.ankiweb.net/t/controlling-number-of-reviews/68896) (search summary)
- Anki itself moved toward smoothing workload. A native Load Balancer was merged Aug 17, 2024 (PR #3230), and "Easy Days" is built on it. It balances card counts, not time. — [GitHub PR #3230](https://github.com/ankitects/anki/pull/3230); [Anki Forums: Easy Days needs Load Balancer](https://forums.ankiweb.net/t/easy-days-settings-should-be-hidden-if-mw-col-load-balancer-enabled-is-set-to-false/55771) (search summary)
- Duolingo hides the scheduler:
  - Personalized practice uses spaced repetition plus accuracy to choose what to review. Spaced repetition was its first AI project (2013).
  - "Birdbrain" lets learners "automatically skip the topics you feel good about".

  — [Duolingo blog: Spaced repetition for learning](https://blog.duolingo.com/spaced-repetition-for-learning); [Duolingo blog: Introducing Birdbrain](https://blog.duolingo.com/learning-how-to-help-you-learn-introducing-birdbrain) (search summary)

  The path itself interleaves old and new material by spaced repetition. — [Duolingo blog: new home screen](https://blog.duolingo.com/new-duolingo-home-screen-design)
- Tarteel Goals hide scheduling behind three actions: Recite, Review and Memorize. "Review" and "Memorize" count only when ayahs are hidden.
  - Flexible goals auto-readjust "if you fall behind or move ahead"; portion-based goals stay fixed.
  - Each session is a bar coloured green (done), yellow (in progress) or "red for missed sessions".

  — [Tarteel Help: How do I use the Goals feature](https://support.tarteel.ai/en/articles/12782033-how-do-i-use-the-goals-feature)
- Quran.com's duration goal splits the target across days. The English page says shortfalls or surpluses are auto-adjusted in later days, but the Indonesian page describes equal portions, so the sources conflict. — [Quran.com: Quran reading streaks](https://quran.com/product-updates/quran-reading-streaks); [Quran.com ID](https://quran.com/id/explore/quran-reading-streaks) (search summary for ID)
- The traditional hifz cycle has three layers: new lesson (sabaq), recent review (sabqi) and old review on rotation (manzil, also called dhor).
  - Sources recommend doing revision before new memorization and warn that "the moment you skip manzil, the older material starts to fade".
  - Labels conflict between teachers, and some swap sabaq and sabqi.

  — [Qari Substack](https://qari.substack.com/p/whats-your-struggle-with-quran-revision); [QuranSheikh: revision schedule](https://www.quransheikh.com/quran-hifz-revision-schedule/); [Medium: memorising in the Subcontinent](https://medium.com/how-to-memorise-the-quran/the-way-to-memorise-the-qur%C4%81n-in-the-subcontinent-a-detailed-process-869c429ab2df) (search summary)
- Shaykh al-Uthaymin (Russian IslamQA) advises learning ayah by ayah or page by page, not moving on until the current part is solid, and repeating what was memorized daily, especially in the morning. — [IslamQA RU 11561: Практический способ заучивания Корана](https://islamqa.info/ru/answers/11561) (search summary)
- Turkey's Diyanet runs a separate "Hafızlık Tekrar Programı" (review programme, 2024). Its support programme covers reviewing the day's lessons and preparing the next day's material. — [Diyanet: Hafızlık Tekrar Programı 2024 (PDF)](https://egitimhizmetleri.diyanet.gov.tr/Documents/Hafızlık%20Tekrar%20Programı%20-%202024.pdf); [Diyanet 2025–2026 implementation rules (PDF)](https://hukukmusavirligi.diyanet.gov.tr/Documents/2025-2026%20EĞİTİM%20ÖĞRETİM%20YILI%20HAFIZLIK%20EĞİTİMPROGRAMLARI%20UYGULAMA%20ESASLARI.pdf) (search summary)

### Inferences
- Beginners should see "today: N steps, ~M minutes", never "143 due". Intervals, due counts and retention targets can live in an advanced statistics screen, the way Anki lets users hide counts.
- The traditional sabaq/sabqi/manzil structure is a ready-made, culturally native step order: review first, then new. Plain step names could be "Повторить старое", "Повторить недавнее" and "Выучить новое". Users who know the Urdu or Arabic terms are a minority among Russian speakers. I found no evidence that "сабак/сабки/манзиль" are used in Russian.
- After missed days, redistribute the overdue review over several days with a daily cap (Tarteel flexible goals, Anki Load Balancer). Don't paint missed days red: red-for-missed is exactly the self-blame cue the JCR paper links to drop-off.
- Hidden-text recitation should be the only thing that counts as "review" or "memorize". Tarteel makes the same distinction, and it keeps the mechanic honest without exposing the scheduler.

### Gaps
- I found no controlled study comparing exposed and hidden SRS scheduling for beginners. The recommendation rests on Anki's own warnings, forum attrition reports and industry practice.
- I didn't verify which Anki version first shipped Easy Days, or AnkiMobile App Store review texts.

---

## 3. How do Tarteel and Quran.com surface advanced features (follow along, memorization mode, translation-only reading, tafsir, khatm or reading goals), and do users find them?

### Takeaway
Both apps keep advanced features one tap from the reader, as contextual controls (a mic orb, "hide verses", a study mode on an ayah), and keep goals in a dashboard section. Quran.com announces new features through a public product-updates feed; Tarteel uses its blog and help center. Discoverability is imperfect: some important behaviour lives in settings and surfaces only through developer replies to reviews. Neither publishes usage data.

### Cited Findings

**Tarteel**
- Memorization mistake detection, which Tarteel calls its "flagship feature", works in four steps:
  1. "Hide the verses on any page."
  2. Tap the microphone.
  3. The app alerts you to a mistake.
  4. Mistakes are stored for review.

  The post was updated Nov 24, 2022 and links a walkthrough video. — [Tarteel blog: Memorization mistake detection](https://tarteel.ai/blog/tarteel-tutorials-memorization-mistake-detection/)
- App Store listings reportedly put "Live Memorization Mistake Detection, Peeking & Hidden Verses Mode" in Premium, while recitation follow-along, listening and voice search are free.
  - Detection flags missed, wrong or extra words.
  - One listing offers hiding ayah markers "for a true test of memory".

  — [App Store: Tarteel (US)](https://apps.apple.com/us/app/-/id1391009396) (search summary)
- Discoverability signal: in a review reply, the developer pointed a user to a setting, "Under Mistake Detection in settings, there's a 'Don't progress until mistake is fixed' toggle". Another user asked for a juz-based quiz mode and was sent to the feedback site. — [App Store: Tarteel](https://apps.apple.com/us/app/-/id1391009396) (search summary)
- Follow along and voice search: in the Quran reader, tap the green icon or orb in the bottom-left corner and recite. The app identifies and tracks the verse, and can also follow someone else's recitation, such as in prayer or a lecture. — [Tarteel Help: AI Voice Search](https://support.tarteel.ai/en/articles/12041201-ai-voice-search-feature) (search summary)
- Goals entry point: "Goals section on the dashboard", then "Start a New Goal". Actions are Recite, Review and Memorize, with flexible or portion-based plans. — [Tarteel Help: Goals](https://support.tarteel.ai/en/articles/12782033-how-do-i-use-the-goals-feature)
- Khatm content (blog updated Jan 8, 2025):
  - The article uses the spelling "khatam (full recitation of the Quran)".
  - It suggests one juz a day, or "4-5 pages after each prayer".
  - The Goals feature can "split missed portions across upcoming days".

  — [Tarteel blog: How to complete a khatam in Ramadan](https://tarteel.ai/blog/how-to-complete-a-khatam-of-the-quran-in-ramadan/)
- Tarteel's Russian App Store listing:
  - Title: «Tarteel: Коран и Заучивание»; subtitle: «Учи, Читай, Исправляй ошибки».
  - Section heading: «УКРЕПИТЕ СВОЕ ЗАУЧИВАНИЕ (ХИФЗ)».
  - Feature phrases: «Распознавание ошибок при заучивании», «Скройте аяты в Мусхафе и читайте по памяти», «Режим «Подглядывание» (Peeking)», «Слушайте любимых чтецов (Кари)», «Умные цели… для заучивания, повторения или чтения», «серий (streaks) и тепловых карт», «Следите за текстом».
  - "Follow Along" is rendered descriptively, not as a named feature.

  — [App Store RU: Tarteel](https://apps.apple.com/ru/app/id1391009396)

**Quran.com**
- "Quran Growth Journey, featuring Streaks" (May 15, 2023) offers a "Daily goal" or a "Duration-based goal", measured in Time, Pages (based on the current Mushaf) or Range (page, surah or juz). Reading at least one verse a day keeps the streak. There is no "khatm" label. — [Quran.com product update: reading streaks](https://quran.com/product-updates/quran-reading-streaks)
- The 2026 product-updates feed reports (search summary; mirror pages disagree on dates):
  - a book-style translation reading mode "for non-Arabic speakers" (about Jan 16, 2026);
  - Study Mode for exploring "any ayah or word" with word-by-word tools (about Jan 22, 2026), which later gained a Hadith tab and sharing of tafsir and reflections;
  - Learning Plans open without registration (Jan 2026), with Explore, Enrolled and Completed tabs added later (about Sep 1, 2026).

  — [Quran.com product updates](https://next.quran.com/product-updates); [Learning plans easier to browse](https://quran.com/product-updates/learning-plans-easier-to-browse-filter-and-share); [Introducing learning plans](https://quran.com/en/product-updates/introducing-learning-plans)
- The Quran.com Russian locale shows mixed terminology:
  - verse terms: "verse" → «Стих», "ayah" → «Айа», "ayahs" → «Аяты»;
  - "recitation" → «Чтение» (the same word as "reading"), "reciter" → «Чтец»;
  - other labels: «Тафсир», «Размышления», «Планы обучения», «Создать мою цель», «Джуз», «Хизб»;
  - there are no strings for khatm or hifz.

  — [quran.com-frontend-next locales/ru/common.json](https://raw.githubusercontent.com/quran/quran.com-frontend-next/production/locales/ru/common.json)

**Other reference apps and sites**
- quran-online.ru labels tafsir as «Толкование ас-Саади» next to «Эльмир Кулиев», «Абу Адель» and «Ибн Касир». It uses a contextual hint, «Большой перевод доступен только на странице аята», a display toggle «Транслит / Русский / Арабский», and a help page «Как работать с сайтом?». Reciters are listed by name, without the word «чтец». — [quran-online.ru](https://quran-online.ru/)
- e-Diyanet announces features through release notes ("Cüz okuma, Kur'an fihristi özelliklerimiz eklendi"; "Çok dilli Meal, Tefsir, Kur'an Araştırmaları bölümleri kullanıma açıldı"). Its English description lists "khatm tracking" and "Hifz". — [App Store TR: e-Diyanet](https://apps.apple.com/tr/app/e-diyanet/id6745179920)

### Inferences
- The common pattern is: memorization features attach to the reader ("hide verses" and mic), goals are a separate dashboard object, and tafsir or study is a per-ayah action.
- For a lesson-first app, the inverse works too. The lesson can host "hide verses" and self-check as steps, while the reader offers a contextual "Учить этот отрывок" entry.
- Tarteel's Russian copy shows that even a large app glosses jargon in parentheses: «заучивание (хифз)», «чтецов (Кари)», «серий (streaks)». That suggests plain Russian first and the Arabic term as a secondary gloss.
- Settings-buried behaviour, like Tarteel's "don't progress until fixed", should instead appear as an in-context choice the first time a mistake happens (NN/g "teachable moment").

### Gaps
- Neither Tarteel nor Quran.com publishes feature-discovery or usage rates, and I found no independent usability study of either.
- I didn't confirm whether Quran.com has any voice-based follow-along.
- Tarteel's support center article list (hidden verses, peek) wasn't fully browsed. Several Tarteel claims rest on store-listing summaries.

---

## 4. How do Russian-speaking Muslims, and Tajik, Uzbek and Turkish speakers, name Quran concepts?

### Takeaway
In Russian:
- «перевод смыслов» is the standard formal label for translations, used in book titles, app names and official editions;
- «тафсир» is understood and used as a section name, with «толкование» as the plain synonym;
- «хатм Корана» appears in news and muftiate contexts, and «Коран-хатым» in Kazakh and Tatar contexts. Plain descriptions such as «Коран будут читать полностью» or «полное прочитывание Корана» sit alongside it;
- «заучивание» is the everyday word, «хифз» is a named category (competition nominations, school names, apps' parenthetical glosses), and «хафиз» is common;
- «чтец» is mainstream and «кари» appears mostly as a gloss;
- «сура» and «аят» are universal.

Central Asian Cyrillic portals (QuranEnc) use «Тарҷумаи маънои Қуръони карим» (Tajik) and «Қуръони Карим маъноларининг таржимаси» (Uzbek), with «Сура» and «Оят». Turkish uses meal, tefsir, sure, ayet, cüz, hatim and hafızlık.

### Cited Findings

**Russian: «перевод смыслов» / «смыслы» / «тафсир» / «толкование»**
- Kuliev's translation is sold as «Коран. Перевод смыслов и комментарии» (Eksmo, several editions, e.g. 2014, 816 pp.), and a newer edition as «Коран. Перевод смыслов. Новый перевод Э. Кулиева». — [Eksmo: Коран. Перевод смыслов и комментарии](https://eksmo.ru/book/koran-perevod-smyslov-i-kommentarii-na-russkom-i-arabskom-ITD633940/); [Eksmo: new Kuliev translation](https://eksmo.ru/book/koran-perevod-smyslov-novyy-perevod-e-kulieva-ITD1108826/)
- umma.ru (Shamil Aliautdinov) describes the site as offering «перевод Корана» and has a section «Скачать приложение Коран: перевод смыслов». Its footer lists «Тафсир». — [umma.ru](https://umma.ru/); [App Store: «Коран. Перевод смыслов» (umma.ru)](https://apps.apple.com/us/app/%D0%BA%D0%BE%D1%80%D0%B0%D0%BD-%D0%BF%D0%B5%D1%80%D0%B5%D0%B2%D0%BE%D0%B4-%D1%81%D0%BC%D1%8B%D1%81%D0%BB%D0%BE%D0%B2/id1088964213)
- Other app names: «Коран с переводом смыслов» (Kuliev text). — [App Store](https://apps.apple.com/ru/app/id733640165)
- The King Fahd Complex's Russian edition is framed as «Священный Коран и его смысловой перевод» («Этот экземпляр Священного Корана и его смыслового перевода…»). — [archive.org PDF](https://archive.org/download/holy-quran-russian-by-king-fahd_20221222/Holy%20Quran%20Russian%20by%20king%20fahd_text.pdf) (search summary)
- The Tatarstan muftiate (ДУМ РТ) published «Калям Шариф. Перевод смыслов» (Russian, 2019). — [Business Gazeta](https://www.business-gazeta.ru/article/449291) (search summary)
- Abu Adel's translation is titled in English "The Qur'an: A Translation of the Meaning of its Verses, Accompanied by Concise Interpretation", based on al-Tafsir al-Muyassar. The first edition appeared in 2008, and the 4th edition is current. — [GloQur: Abu Adel](https://gloqur.de/quran-translation-of-the-week-51-following-the-saudi-trend-a-translation-of-the-meaning-of-the-quran-accompanied-by-concise-interpretation-by-abu-adel/) (search summary)
- Tafsir labels in use:
  - azan.ru now redirects to azan.info, whose menu uses «ТАФСИР» and «ТАФСИР КОРАНА» with an app «Скачать Тафсир Azan.info». — [azan.info](https://azan.info/)
  - App names: «Тафсир Корана» (© Azan.ru) and «Коран. Тафсир» (ДУМ РТ). — [App Store: Тафсир Корана](https://apps.apple.com/app/id1542515717); [App Store: Коран. Тафсир](https://apps.apple.com/us/app/id1551030762) (search summary)
  - quran-online.ru uses «Толкование ас-Саади». — [quran-online.ru](https://quran-online.ru/)
- Translation disclaimer phrasing: «ни один перевод Корана не передает смысла этой Книги в полной мере». — [App Store: Академия Корана](https://apps.apple.com/us/app/%D0%B0%D0%BA%D0%B0%D0%B4%D0%B5%D0%BC%D0%B8%D1%8F-%D0%BA%D0%BE%D1%80%D0%B0%D0%BD%D0%B0-%D0%BF%D0%B5%D1%80%D0%B5%D0%B2%D0%BE%D0%B4%D1%8B/id1481765206?l=ru) (search summary)

**Russian: «хатм» / «хатым» / «прочитать целиком»**
- Business Gazeta (Feb 10, 2026), on Ramadan in Tatarstan:
  - «В некоторых мечетях организуют хатм Корана, т. е. в течение 29 дней…»
  - «В прошлом году хатм прошел в 35 мечетях Казани.»
  - Also «Коран будут читать полностью».

  Note that the paper glosses хатм with «т. е.», which suggests the term isn't assumed known. — [Business Gazeta, news 694521](https://m.business-gazeta.ru/news/694521)
- A Kazakhstan muftiate interview uses «Коран-хатым», defined as «полное прочитывание Корана, от начала до конца». — [Zakon.kz](https://www.zakon.kz/sovety/4925333-koran-hatym-za-dengi-mozhno-ili-nelzya.html) (search summary)

**Russian: «хифз» / «заучивание» / «хафиз»**
- The Moscow International Quran Reciters' Competition («Московский международный конкурс чтецов Корана», ДУМ РФ) is held in the nomination «Хифз» («знание Корана наизусть»), with a jury of «чтецы-хафизы». — [Business Gazeta](https://www.business-gazeta.ru/article/613512); [Вечерняя Москва](https://vm.ru/society/516312-chtecy-iz-raznyh-stran-znayut-naizust-koran) (search summary; the term-to-article mapping isn't individually confirmed)
- Business Gazeta (2026) writes «коран-хафизов, знающих Писание наизусть». — [Business Gazeta, news 694521](https://m.business-gazeta.ru/news/694521)
- Russian IslamQA titles: «Практический способ заучивания Корана»; «Достоинство хафиза Корана в этой жизни и в Последнем мире». — [IslamQA RU 11561](https://islamqa.info/ru/answers/11561); [IslamQA RU 14035](https://islamqa.info/ru/answers/14035)
- azan.info headline: «Намаз для легкого заучивания Корана: порядок и достоверность». — [azan.info](https://azan.info/)
- Tarteel RU glosses the term: «заучивание (хифз)». — [App Store RU: Tarteel](https://apps.apple.com/ru/app/id1391009396)
- Telegram:
  - A channel for the hafiz school in Tatarstan is run by «Центр подготовки хафизов имени Усмана ибн Аффана».
  - A hifz channel named «PUT_KHIFZU» writes about the «ежедневный вирд», a daily portion.

  — [telegramadsarchive: tatarkhafiz](https://telegramadsarchive.com/channels/tatarkhafiz); [TGStat @iqrrroo](https://tgstat.ru/channel/@iqrrroo) (search summary)

**Russian: «сура», «аят», «чтец», «кари», «таджвид», «мусхаф», «таравих»**
- «Суры Корана» is a heading on quran-online.ru, with surah names like «Аль-Фатиха (Открывающая Коран)» and the hint «…на странице аята». — [quran-online.ru](https://quran-online.ru/)
- Quran.com RU uses «Сура», «Аяты», «Чтец», «Чтецы», but also «Стих» and «Айа». — [Quran.com ru locale](https://raw.githubusercontent.com/quran/quran.com-frontend-next/production/locales/ru/common.json)
- «Чтец» is standard in event names («конкурс чтецов Корана»). — [Вечерняя Москва](https://vm.ru/society/516312-chtecy-iz-raznyh-stran-znayut-naizust-koran)
- «Кари» appears as a parenthetical: «чтецов (Кари)». — [App Store RU: Tarteel](https://apps.apple.com/ru/app/id1391009396)
- «Таджвид» appears in Tarteel RU («неправильный таджвид») and in Telegram course announcements («углублённый таджвид»). — [App Store RU: Tarteel](https://apps.apple.com/ru/app/id1391009396); [TGStat: Аль-Колям](https://tgstat.ru/channel/@al_kolam) (search summary)
- «Мусхаф» appears in Tarteel RU: «Скройте аяты в Мусхафе». — [App Store RU: Tarteel](https://apps.apple.com/ru/app/id1391009396)
- «Таравих» is standard in news («во всех мечетях Казани и Татарстана пройдут таравихи»). — [Business Gazeta, news 694521](https://m.business-gazeta.ru/news/694521)
- «Серия» for streak needed an English gloss in Tarteel RU: «серий (streaks)». — [App Store RU: Tarteel](https://apps.apple.com/ru/app/id1391009396)

**Tajik (QuranEnc, Cyrillic)**
- On-page heading: «Тарҷумаи маънои Қуръони карим – Тарҷумаи тоҷикӣ – Хуҷамиров Хуҷамир».
- Page title: «Тарҷумаи маъноҳо Сура Фотиҳа…».
- Labels:
  - text units: «Сура» (not «Сӯра»), «Оят», «Саҳифа»;
  - tafsir names: «Тафсири мухтасари Қуръони Карим», «Тафсири Саъдӣ», «Тафсири осон»;
  - footnotes and translations: «Мушоҳидаи поварақ» (view footnote), «Феҳрасти тарҷумаҳо»;
  - search: «Ҷустуҷӯ».

  — [QuranEnc TG](https://quranenc.com/tg/browse/tajik_khawaja/1)
- IslamQA TG title: «Хатми Қуръон дар Рамазон». — [IslamQA TG 26327](https://islamqa.info/tg/answers/26327) (search summary)

**Uzbek**
- QuranEnc's Uzbek UI is Cyrillic.
  - Page title: «Маънолар таржимаси Сура Фотиҳа – Ўзбекча таржима…».
  - Translation names: «Қуръон Карим маъноларининг ўзбекча таржимаси»; «Қуръон Каримнинг мухтасар тафсирининг ўзбекча таржимаси».
  - Labels: «Сура», «Оят», «Оят матнини кўрсатиш», «Ҳошияни кўрсатиш» (show footnotes), «Таржималар мундарижаси», «Излаш».

  — [QuranEnc UZ](https://quranenc.com/uz/browse/uzbek_mansour/1)
- Site-wide heading: «Қуръони Карим маъноларининг таржимаси». — [QuranEnc UZ, English RWWAD page](https://quranenc.com/uz/browse/english_rwwad/1) (search result title)
- Kun.uz (Latin script, 2017–2018) describes national contest categories "Hifz" (reciting the whole Qur'an from memory) and "Tilovat" (recitation from the text), and a "qorilar musobaqasi" (qaris' contest). — [Kun.uz 2017](https://kun.uz/news/2017/04/26/korilar-musobakasi-kurik-tanlovining-goliblari-aniklandi); [Kun.uz 2018](https://kun.uz/news/2018/03/04/horazmlik-talaba-kuroni-karimni-bir-utirisda-tulik-eddan-ukib-berdi) (search summary)
- islom.uz reports a Ramadan khatm completed at a Tashkent mosque in May 2021, with taraweeh led by qaris. — [islom.uz PDF](https://islom.uz/generate/pdf/16541) (search summary; the exact Uzbek spelling of "xatm" isn't confirmed)

**Turkish**
- e-Diyanet release notes use:
  - "Cüz okuma", "Kur'an fihristi";
  - "Çok dilli Meal, Tefsir…" and "3 farklı meal kaynağından arama";
  - "Secde ayetleri, cüz ve hizbler"; "Tüm surelere ait sesler…".

  — [App Store TR: e-Diyanet](https://apps.apple.com/tr/app/e-diyanet/id6745179920)
- Diyanet programme names: "Hafızlık Eğitim Programı", "Hafızlık Tekrar Programı" (review), "Hafızlık Eğitimi Destek Programı". — [Diyanet programmes (PDF list)](https://egitimhizmetleri.diyanet.gov.tr/Documents/Hafızlık%20Eğitim%20Programı%20-%202024.pdf) (search summary)
- "Hatim" naming in Turkish apps (search summary):
  - "Hatemât – Hatim Takip Uygulama"; "Ortak Hatim" ("Hatim oluşturabilir veya mevcut bir hatime katılabilir");
  - Online Hatim (Hayrat Neşriyat): "Günlük sayfa sayısını (1,2,5,10,20) … seçerek hatme dahil olabilir";
  - "Kuranı Kerim: Türkçe Diyanet Meâli".

  — [App Store: Hatemât](https://apps.apple.com/us/app/id6446065807); [App Store: Ortak Hatim](https://apps.apple.com/ph/app/id6742418688); [App Store: Online Hatim](https://apps.apple.com/ae/app/online-hatim/id1483516912); [Tamindir: Diyanet Meali](https://www.tamindir.com/indir/kurani-kerim-turkce-diyanet-meali/amp/)

**Vocabulary table (evidence-backed forms)**

| Concept | Russian (formal / everyday) | Tajik | Uzbek | Turkish |
|---|---|---|---|---|
| Translation of meanings | «перевод смыслов» (Eksmo, umma.ru, ДУМ РТ); everyday «перевод» (Quran.com RU, umma.ru tagline) | «Тарҷумаи маънои Қуръони карим»; «тарҷума» | «Қуръони Карим маъноларининг таржимаси»; «таржима» | meal |
| Tafsir | «тафсир» (azan.info, Quran.com RU); «толкование» (quran-online.ru) | «Тафсири …» | «… тафсири» | tefsir |
| Surah / ayah | «сура», «аят» (universal); avoid «стих»/«айа» (Quran.com RU inconsistency) | «Сура», «Оят» | «Сура», «Оят» | sure, ayet |
| Full reading | «хатм Корана» (glossed «т. е.»); «Коран-хатым» (KZ/Tatar); «прочитать Коран полностью» | «Хатми Қуръон» | xatm (unconfirmed spelling) | hatim |
| Memorization | «заучивание»; «хифз» as category/gloss | — (not found) | Hifz (contest category) | hafızlık |
| Memorizer | «хафиз», «коран-хафиз» | — | hofiz (not confirmed) | hafız |
| Review | «повторение» (Tarteel RU «для заучивания, повторения или чтения») | — | — | tekrar ("Hafızlık Tekrar Programı") |
| Reciter | «чтец» (mainstream); «кари» (gloss) | — | qori, qorilar | (not researched) |
| Tajweed | «таджвид» | — | (tajwid, per Kun.uz summary) | (not researched) |
| Mushaf | «мусхаф» (Tarteel RU) | — | — | — |
| Daily portion | «вирд» (Telegram, low confidence) | — | — | (günlük sayfa) |
| Streak | «серия» needs a gloss («серий (streaks)») | — | — | — |

### Inferences
- Use «перевод смыслов» in formal labels, for example the translation picker header. Plain «Перевод» works on buttons, since both forms are attested on umma.ru itself.
- Name the tafsir feature «Тафсир». Consider «Толкование» as a subtitle or tooltip for newcomers.
- For khatm, the Russian press still glosses the word, so a label like «Хатм — прочитать Коран целиком» or «Прочитать Коран полностью (хатм)» fits better than the bare term. Tatar and Kazakh users may expect «хатым».
- For memorization, lead with «Заучивание» or «Учить наизусть» and keep «хифз» as a secondary tag. This mirrors Tarteel RU and the ДУМ РФ nomination wording.
- Standardize on «аят» and avoid «стих»/«айа». Quran.com's mixed Russian strings show how easy it is to get this wrong.
- Avoid «серия» or «стрик» without a gloss. Plain wording such as «дней подряд» is safer. This is an inference from Tarteel's gloss; I have no user test.

### Gaps
- I found no frequency data (Yandex Wordstat, corpus counts) to rank «перевод смыслов» against «перевод Корана», or «хатм» against «прочитать целиком». The rankings above are inferred from titles and headlines only.
- I didn't fetch islam.ru or muslim.ru (ДУМ РФ) pages directly. Searches returned no islam.ru pages. VK communities were not sampled.
- «Смыслы Корана» as a standalone phrase wasn't separately verified.
- For Tajik, I found no evidence for words for hifz, hafiz, reciter or tajweed (qorī, ҳофиз). For Uzbek, the Latin-script forms (ma'nolar tarjimasi, oyat, xatm, hofiz) weren't confirmed against a primary page.
- Turkish «kari/okuyucu» and «tecvid» weren't researched.
- QuranEnc's Russian pages returned 404 for the URL pattern I tried, so the exact Russian QuranEnc labels are unverified.
