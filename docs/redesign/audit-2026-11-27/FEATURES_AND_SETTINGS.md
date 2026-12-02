# Feature and settings inventory, with cuts (audit 2026-11-27)

Answers the owner's points #2–#9, #11–#15, #17–#21 of `docs/redesign/OWNER_FEEDBACK_2026-11-27.md`. Read-only audit of branch
`redesign/android` at `d777ae9`; nothing in the source was changed. Usage numbers are from `docs/redesign/FEATURE_USAGE_REPORT.md`
(Android 2.0.0, 98 users, 2026-11-20; iOS has no analytics at all).

Path prefixes used below:

- `i/` = `iosApp/iosApp/`
- `a/` = `composeApp/src/androidMain/kotlin/tj/app/quran_todo/ui/`
- `c/` = `composeApp/src/commonMain/kotlin/tj/app/quran_todo/`

Telemetry names are Android only: `AppTelemetry.ios.kt:7-9` (`composeApp/src/iosMain/...`) is an empty stub. `sv:x` means
`screen_view` with `screen_name = x` (`c/common/analytics/AnalyticsCatalog.kt:40-72`).

---

## 0. In short

- **29 full screens on iOS, 26 on Android, and about 30 feature sheets.** One person cannot know them all. The target below is
  **12 screens**.
- The app has **four ways to read** (text, pages, «Смыслы», tafsir), each with its own switches. It keeps **two "where I stopped"**
  places: `lastReadPosition` (`c/ui/state/UiPrefs.kt:341-353`) and `feed_index` (`UiPrefs.kt:221-223`). The only way to read the
  translation without the Arabic is a hidden «⋯» item in «Смыслы». The surah reader cannot hide the Arabic at all.
- **Five «Слушать» buttons on the surah screen follow three different start rules** (§4).
- **Settings: 12 sections and up to 40 rows on iOS; 11 sections and 33 rows on Android.** Proposed: **7 rows on iOS, 6 on Android.**
- **The back button on the Settings tab** has a single cause: the router pushes a *second* `SettingsScreen` on top of the tab root
  (§2.3).
- **The lesson loses almost everyone.** 43 people opened it, 7 finished one block, 4 finished the whole lesson. The method under it
  is a spaced ladder of 5-ayah chunks. It is not a working sabaq/sabqi/manzil routine (§6).

Verdict counts over the 70 rows of §1:

- **8 CORE**, **7 MODULE**, **16 IN CONTEXT ONLY**, **30 MERGE**, **7 REMOVE**; two rows (A7, A15) are simply kept.
- The 7 rows removed outright: «Смыслы» screen, word meanings, translation offer, «Подробно», «Как устроен урок» on roots,
  «Возможности», «Показать подсказки снова».
- MERGE rows also remove 7 pieces:
  - the taraweeh voice beta;
  - iOS «Меньше анимаций»;
  - «Синхронизировать сейчас»;
  - the separate iCloud Drive copy;
  - the 4-grade sheet;
  - the drill screen;
  - the «Сравнить» screen.

---

## 1. Feature inventory

Verdict key:

- **CORE**: on the home screen by default for that goal.
- **MODULE**: the person can add it to the home screen («Сегодня», §7).
- **IN CONTEXT ONLY**: reached only from the place it belongs to.
- **MERGE INTO X**: becomes part of X.
- **REMOVE**: deleted; hide it with a flag first, then delete the code one release later.

### 1.1 Read and listen

| # | Feature (RU UI) | What it does | Platforms | Entry points (file:line) | Goal | Telemetry | Access | Verdict, reason |
|---|---|---|---|---|---|---|---|---|
| R1 | Вкладка «Коран»: суры / джузы, поиск «Сура, аят или слово», «В переводе» | The index of the Quran and search. | both | Tab: `i/Features/Shell/MainTabs.swift:19`, `a/navigation/MainTabs.kt:137-143`. Segments: `i/Features/Home/QuranTab.swift:212,219`, `a/home/QuranTab.kt:450-462`. Search: `QuranTab.swift:30-31`, `QuranTab.kt:464-497`. Translation search: `QuranTab.swift:226` | read | `sv:quran`, `feature_used{translation_search}` | free | **CORE.** It stays the «Коран» tab: the index plus search. Its home cards (lesson strip, continue, «Смыслы») move to «Сегодня». |
| R2 | Фильтр «Фильтр: Все / Учу / Выучено» | Filters surahs by memorizing status. | both | `i/Features/Home/QuranTab.swift:37,64-78`; `a/home/components/SearchSection.kt:140-146,173-212` | memorize | – | free | **MERGE INTO «Заучивание»** as «Мои суры». A reader has no statuses, so «Все» means nothing to them (owner #4). In the list a status shows as a row badge only. |
| R3 | «Продолжить · <сура аят>» + «Слушать» | One tap opens the reader at the saved place, or plays it. | both | `i/Features/Home/QuranTab.swift:188-195`, `QuranTabParts.swift:79,106`; `a/home/components/HeroCard.kt:87,142-159` | read | `audio_play_started{quran_tab}` | free | **CORE** (read) as the module «Продолжить чтение» on «Сегодня». |
| R4 | «Вы читали» (recent surahs) | Chips of the last surahs read. | both | `i/Features/Home/QuranTab.swift:198`; `a/home/components/RecentSection.kt:55,90-91` | read | – | free | **MERGE INTO R3**: two or three recent places under «Продолжить» in one card. |
| R5 | Закрепить / Открепить суру | Pins a surah at the top of the list. | both | `i/Features/Home/QuranTabParts.swift:172`; `a/home/components/SurahSheet.kt:196-201` | read | – | free | **MODULE** «Мои суры для чтения» (Al-Kahf on Friday, Al-Mulk at night). That serves every Muslim. The pin moves from the row menu to the module's edit. |
| R6 | Чтение (текст): the surah reader | Arabic, optional translation, player dock, ayah actions. | both | `i/App/Router.swift:299-306` (`openReader`, used by every list row, search, map, notes, mini player); `a/QuranHifzApp.kt:556-578,807-809` | read | `sv:reader`, `reader_closed`, `ayah_action`, `reader_goto` | free | **CORE.** It becomes the one reader with a «Вид» choice (§3). |
| R7 | «Страницы»: the 604-page mushaf | The fixed Madani pages, zoom, page check. | both | Strip: `i/Features/Reader/ReaderActionStrip.swift:23`. ⋯ menu: `i/Features/Reader/ReaderScreen.swift:538`. Khatm: `i/Features/Khatm/KhatmScreen.swift:35`. Ramadan: `i/Features/Season/RamadanScreens.swift:54,310`. Android: `a/reader/components/ReaderActionStrip.kt:56`, `SurahSheet.kt:213`, `a/khatm/KhatmCards.kt:175-181,203-209`. Sticky mode: `c/ui/navigation/ReaderRouting.kt:26-27` | read | `sv:mushaf` (28%) | free | **MERGE INTO R6** as the view «Страницы». Today it is a hidden sticky mode: one tap on «Страницы» sends every later list tap to the pages (`ReaderRouting.route`). |
| R8 | «Смыслы: аят за аятом» (the vertical feed, "scroll to Quran") | One ayah per screen, translation first, up/down buttons, its own saved place. | both | Quran tab card: `i/Features/Feed/FeedEntryRow.swift:42-46`, `a/feed/FeedEntryCard.kt:62-75`. Reader ⋯: `i/Features/Reader/ReaderScreen.swift:540`, `a/reader/components/SurahSheet.kt:215`. Ayah sheet: `i/Features/Reader/ReaderSheets.swift:350-352`, `a/reader/components/AyahSheet.kt:154-159`. Mushaf: `a/mushaf/MushafScreen.kt:562-563`. Cover: `i/Features/Shell/MainTabs.swift:45-54` | understand | `sv:feed` | free | **REMOVE as a screen; MERGE its value into R6** (§3.3). The owner dislikes it (#5). It duplicates the reader with a second place and a second set of switches. |
| R9 | «Перевод вслух» (TTS of the translation, continuous) | The phone's voice reads the translation, ayah after ayah, with the screen locked. | both | `i/Features/Feed/FeedScreen.swift:237,293-299`; `a/feed/FeedScreen.kt:370-377` | understand | – | iOS **Hifz+** (`FeedScreen.swift:295`), Android free | **MERGE INTO the player** as «Перевод вслух: после аята / только перевод». It is the one real value of R8. |
| R10 | Тафсир (full screen, ayah by ayah, source chips) | Commentary of one ayah, with ‹ › to read on. | both | Ayah sheet: `i/Features/Reader/ReaderSheets.swift:354-356`, `a/reader/components/AyahSheet.kt:160-168`. Deep link and catalog: `i/App/Router.swift:424` | understand | `sv:tafsir` (6%, 3 min/person), `setting_changed{tafsir_source}` | free | **IN CONTEXT ONLY**: ayah sheet, the ayah row in «Понимать» mode, the lesson passage. It must also be reachable from R8's replacement and from the lesson, which it is not today (§5). |
| R11 | Значения слов (англ.) | Tap a word to see its English meaning. | both | Switch: `i/Features/Reader/ReaderSheets.swift:611-614`, `a/reader/components/AppearanceSheet.kt:272`. Tap: `a/reader/components/AyahRow.kt:225-236` | understand | `feature_used{word_meaning}` | free | **REMOVE** until a ru/tr/uz source exists. English only, hidden behind a switch, and on iOS shown only with QF credentials (`ReaderSheets.swift:610`). |
| R12 | Таджвид (colours) + «Что значат цвета» | Colours the Arabic by tajweed rule. | both | `i/Features/Reader/ReaderSheets.swift:608`; `a/reader/components/AppearanceSheet.kt:270`, `TajweedSettings.kt:56,77-78` | read | `setting_changed{tajweed}`, `feature_used{tajweed_open}` | free | **MERGE INTO «Вид»** of R6 as one switch, shown for the Arabic views only. |
| R13 | Подсветка слов при слушании + «Подсвечивать играющий аят» | Two separate highlight switches, in the Aa sheet and in Settings. | both | `i/Features/Reader/ReaderSheets.swift:606`; `i/Features/Settings/SettingsScreen.swift:123-124`; `a/reader/components/AppearanceSheet.kt:263-267`; `a/settings/SettingsScreen.kt:515-522` | read | `setting_changed{highlight_ayah}` | free | **MERGE** into one «Подсветка за чтецом» (word by word, on by default) in «Чтение и звук». |
| R14 | Плеер: чтец, повтор, пауза между аятами, автопереход, эхо, скорость, таймер сна | The dock under the reader, which expands into a sheet. | both | `i/Features/Reader/ReaderScreen.swift:196-197`; `i/Features/Player/PlayerDockBody.swift:25-41`; `a/playback/PlayerDockBody.kt:134-163` | read / memorize | `audio_play_started`, `audio_option_changed` | free | **CORE** inside the reader. It becomes the only «Слушать» of the surah screen (§4). |
| R15 | Мини-плеер | Keeps playing across tabs; tap opens the reader. | both | `i/Features/Shell/MainTabs.swift:33`, `MiniPlayerSlot.swift:71,174`; `a/navigation/MainTabs.kt:183-197` | read | `audio_play_started{miniplayer}` | free | **CORE**, global. Keep. |
| R16 | Повторять этот аят / «Повтор» (inline row) | Loops one ayah. | both | Inline: `i/Features/Reader/ReaderParts.swift:238`, `ReaderScreen.swift:366`. Sheet: `ReaderSheets.swift:348`. Android: `a/reader/components/AyahActionRow.kt:73-75`, `AyahSheet.kt:146` | memorize | `audio_option_changed{repeat_mode}` | free | **IN CONTEXT ONLY.** One entry: keep the ayah sheet and the inline row, not both «Слушать»s next to them (§4). |
| R17 | «Следить за чтением» (the microphone follows your voice) | The highlight follows the person reading aloud. | iOS | Strip: `i/Features/Reader/ReaderActionStrip.swift:21`. ⋯: `ReaderScreen.swift:536`. Mushaf: `i/Features/Mushaf/MushafContent+Toolbar.swift:28-31,42`. Link: `i/App/Router.swift:422` | read / memorize | – | free | **MERGE INTO the player bar** as its second mode, «Читаю сам». The bar becomes «Слушать чтеца» \| «Читаю сам». |
| R18 | «Проверьте себя» (hide the text, reveal ayah by ayah) | Self-check in the reader and in the mushaf. | both | Strip: `i/Features/Reader/ReaderActionStrip.swift:22`. ⋯: `ReaderScreen.swift:537`. Ayah sheet: `ReaderSheets.swift:349`. Mushaf: `MushafContent+Toolbar.swift:44`. Android: `ReaderActionStrip.kt:55`, `a/mushaf/MushafChrome.kt:172-178`, `AyahSheet.kt:150` | memorize | `check_started`, `check_completed` (4 users), `check_abandoned` | free | **IN CONTEXT ONLY**, in the «Заучивать» profile only: an ayah-sheet row «Проверьте себя отсюда» plus one ⋯ item. Remove it from the strip. |
| R19 | «Проверьте себя голосом» | Voice self-check: words open as read, mistakes are marked. | iOS | Inside R18: `i/Features/Reader/ReaderRecall+Voice.swift:17,102` | memorize | – | **Hifz+**, 1 a day free | **IN CONTEXT ONLY** (inside R18 and M6). Keep: this is what Hifz+ sells. |
| R20 | Обои | Saves an ayah as a 9:16 lock-screen picture. | iOS | Ayah sheet: `i/Features/Reader/ReaderSheets.swift:364-366`. Feed bar: `i/Features/Feed/FeedScreen.swift:239`. Link: `i/App/Router.swift:417` | other | – | 2 styles free, 4 **Hifz+** (`i/Features/Wallpaper/WallpaperStyle.swift:12`) | **MERGE INTO «Поделиться»** of the ayah sheet as an option «Картинкой / Как обои». The ayah *can* be changed (`WallpaperScreen.swift:141,197`); owner #10 only needs the white icon fixed (`WallpaperScreen.swift:158`). |
| R21 | Метки похожих аятов (rings on the ayah number) | Marks ayahs that have look-alikes. | both | `i/Features/Reader/ReaderSheets.swift:616`; `a/reader/components/AppearanceSheet.kt:274`, `SimilarMark.kt:49,88-92` | memorize | `setting_changed{similar_marks}` | free | **MERGE INTO the memorize profile**: on for «Заучивать», off for readers. Drop the switch. |
| R22 | «Похожие аяты (N)» sheet, «Сравнить» (TellApart quiz) | Lists look-alikes, then a quiz to tell them apart. | both | `i/Features/Reader/ReaderSheets.swift:358-362`; `i/Features/Similar/SimilarSheet.swift:84`; `a/reader/components/AyahSheet.kt:170-180`; `a/similar/SimilarSheet.kt:191-200`; `a/quiz/QuizPages.kt:635-643` | memorize | `sv:tell_apart` (3%) | free | **IN CONTEXT ONLY** for the sheet. «Сравнить» becomes a question type inside the lesson's look-alike hint (M6), not its own screen. |
| R23 | Заметка к аяту + «Мои заметки» (list, search) | Writes a note under an ayah; the list opens the reader there. | both | Note: `i/Features/Reader/ReaderSheets.swift:373-381`, `a/reader/components/AyahSheet.kt:196-204`. List: `i/Features/Settings/SettingsScreen.swift:42-44`, `a/settings/SettingsScreen.kt:620-626`; the list opens the reader at `i/Features/Notes/NotesScreen.swift:107` | understand | `sv:notes` (2%), `notes_opened`, `note_deleted_from_list` | free | **IN CONTEXT ONLY.** The note stays in the ayah sheet. The list leaves Settings (it is content, not a setting) and becomes a «Заметки» segment of the «Коран» tab, shown only when notes exist. |
| R24 | «Знаю этот аят» / «Убрать из выученных» | Marks one ayah as memorized. | both | `i/Features/Reader/ReaderSheets.swift:369`; `a/reader/components/AyahSheet.kt:183-194` | memorize | `ayah_action{mark_known}` | free | **MERGE INTO «Учить с этого аята / Уже знаю»** (memorize profile only). |
| R25 | Статус суры (Не начато / Учу / Выучено) | «Учу» moves the surah to the front of the plan (`c/ui/home/SurahStatusChange.kt:13-14`); «Выучено» adds it to the old circle. | both | `i/Features/Home/QuranTabParts.swift:174-184`; `i/Features/Reader/ReaderScreen.swift:542`; `a/home/components/SurahSheet.kt:158-186`; `a/reader/components/SurahSheet.kt:218-224` | memorize | – | free | **MERGE INTO the action «Учить эту суру» / «Уже знаю наизусть»**: a verb, not a status sheet, and in the memorize profile only. |
| R26 | «Перейти к аяту» (Go to sheet; the reader title) | Jumps to a surah:ayah. | both | `i/Features/Reader/ReaderScreen.swift:541,603`; `a/reader/components/ReaderHeader.kt:132` | read | `reader_goto` | free | **IN CONTEXT ONLY.** It gets a draggable scrubber at the edge (owner #9, §3.2). |
| R27 | Предложение «Показать перевод под аятами?» | An inline question in the reader header. | both | iOS `offerVisible` in `i/Features/Reader/ReaderScreen.swift:171-172`; `a/reader/components/AyahActionRow.kt:171-211` | understand | `translation_offer_answer` | free | **REMOVE.** The goal chosen in onboarding decides the view. |
| R28 | Виджеты: «Урок дня», «Продолжить чтение», «Аят дня» (iOS); «Урок дня» (Android) | Home and lock screen widgets. | iOS 3, Android 1 | `iosApp/QuranHifzWidget/QuranHifzWidget.swift:41`, `ReadingWidgets.swift:180,308`; Android `a/widget/` | read / memorize | `widget_opened` (1 tap) | free | Keep (system surfaces). «Аят дня» (`i/Features/Widgets/DayAyah.swift`) is reused as a home **MODULE** for «Понимать». |
| R29 | Загрузки и хранилище | Audio and translations on the phone. | both | `i/Features/Settings/SettingsScreen.swift:38-40`; `a/settings/SettingsScreen.kt:617` | read | `sv:downloads` (4%), `download_started/finished` | free | **IN CONTEXT ONLY**: a row inside «Данные и место», plus «Скачать суру» in the surah ⋯ (missing today). |

### 1.2 Memorize

| # | Feature (RU UI) | What it does | Platforms | Entry points (file:line) | Goal | Telemetry | Access | Verdict, reason |
|---|---|---|---|---|---|---|---|---|
| M1 | Вкладка «Урок» (lesson card, plan row, test row, khatm, season, «Как устроен урок») | The day: three blocks with ranges and minutes. | both | `i/Features/Shell/MainTabs.swift:22`; `i/Features/Home/LessonTab.swift:30-59`; `a/home/LessonTab.kt` | memorize | `sv:home` (tab), `lesson_card_tap` | free | **MERGE INTO the «Заучивание» tab** (§7), holding the lesson, the plan, «Мои суры» and «Прогресс». Khatm and season leave it: they are reading, not hifz. |
| M2 | Полоска «Урок дня · 3 шага · ≈15 мин» on the Quran tab | A second lesson entry above the surah list. | both | `i/Features/Home/QuranTabParts.swift:38`, `QuranTab.swift:182`; `a/home/QuranTab.kt:386-399` | memorize | – | free | **MERGE INTO «Сегодня»** as the module «Урок дня» (CORE for memorize). |
| M3 | Урок (the full-screen lesson) | New: Слушать › Читать › Вспомнить; then Recent and Old, recall plus grade; summary. | both | `i/App/Router.swift:266-270`; `i/Features/Home/LessonCardView.swift:111-118`; `a/home/components/LessonCard.kt:283-297`; `a/QuranHifzApp.kt:593-607`; widget, reminders, `i/Features/WhatsNew/WhatsNewSheet.swift:24` | memorize | `sv:lesson` (44%), `lesson_started` 43, `lesson_block_done` 7, `lesson_completed` 4, `lesson_abandoned` | free core; voice Hifz+ | **CORE** (memorize). It needs rework (§6). |
| M4 | «Короткий урок» / «Полный урок» / «Итоги урока» | Lesson variants on the card. | both | `i/Features/Home/LessonCardView.swift:98,111,116`; `a/home/components/LessonCard.kt:264-297` | memorize | – | free | **IN CONTEXT ONLY** (the lesson card). |
| M5 | «Слушать старое · ≈N мин» (listen to the old circle, echo) | Plays the Old portion for listening on the go. | both | `i/Features/Home/LessonCardView.swift:124`, `LessonTab.swift:75`; `a/home/components/LessonCard.kt:347-356` | memorize | `audio_play_started{listen_old}` | free | **MODULE** «Повторение на слух». Commuters use it. Today it hides on the lesson card. |
| M6 | Recall: hints (5 levels), peeking, «Помню / Ошибся», the grade sheet (4 grades), «С возвращением», reminder ask | The inside of the lesson. | both | `i/Features/Lesson/LessonRecall.swift:8-60`; `i/Features/Common/RecallSheets.swift:92-146,192-230`; `i/Features/WhatsNew/WelcomeBackView.swift` | memorize | `sv`/sheet `recall_grade`, `recall_hint`, `welcome_back_*` | free | **IN CONTEXT ONLY.** The 4-grade sheet contradicts UX26 §2 ("two buttons, no scale"): **REMOVE** the scale; keep the grade suggested from the answers. |
| M7 | «Прочитать вслух» in «Вспомнить» | Voice recall inside the lesson. | iOS | `i/Features/Lesson/LessonRecall.swift:104-130` | memorize | – | **Hifz+**, 1 a day free | **IN CONTEXT ONLY.** Keep. |
| M8 | «Мой план» (what, pace, old circle, forecast, pause, save/delete) | The hifz plan editor. | both | iOS 7 entries: `i/Features/Home/LessonTab.swift:33`, `LessonCardView.swift:28,31,35,50`, `i/Features/Progress/ProgressTab.swift:70,85`, `Analytics/AnalyticsScreen.swift:401`, `WhatsNewSheet.swift:25`. Android 8 entries: `a/home/LessonTab.kt:195-201`, `LessonCard.kt:110-138,164`, `a/progress/ProgressScreen.kt:365-391`, `PlanSection.kt:68-85`, `AnalyticsScreen.kt:505` | memorize | `sv:plan` (19%), `plan_saved`, `plan_cleared` | free | **CORE inside «Заучивание»**, with **one** entry there; onboarding creates the plan. Cut the other six entries. |
| M9 | Пауза плана / «Облегчённая неделя» | Stops lessons for N days without a backlog. | both | inside Plan (`a/plan/PlanScreen.kt:183,232`; `i/Features/Plan/PlanSheets.swift`); paused card `a/home/components/LessonCard.kt:151-183` | memorize | `plan_paused` (0 uses), `plan_resumed_early` | free | **IN CONTEXT ONLY** (inside the plan). |
| M10 | «Тест» (5 questions on what is covered) | Continue-the-ayah and similar questions. | both | `i/Features/Home/LessonTab.swift:35`, `i/Features/Lesson/LessonSummary.swift:78`; `a/home/LessonTab.kt:203-210`, `a/lesson/LessonSummary.kt:195-202` | memorize | `sv:quiz` (19%), `quiz_started`, `quiz_completed` (14 users) | free | **MODULE** (memorize). It is the one used "deep" feature. |
| M11 | «Трудные места» list + «Тренировать» (drill screen) | Ayahs marked hard, then a drill of up to 20. | both | `i/Features/Progress/ProgressTab.swift:92-96`, `i/Features/Lesson/LessonSummary.swift:75`, `i/Features/Progress/Analytics/AnalyticsScreen.swift:504`; `a/progress/HardSpots.kt:113-118` (lesson and analytics entries off by flags: `a/Features.kt:27`) | memorize | `sv:hard_drill` (2%), `drill_started`, `drill_completed` (1 user) | free | **MERGE INTO the lesson.** Hard ayahs get extra repetitions inside «Недавнее»/«Старое». The drill screen goes. iOS still shows the drill on the lesson summary while Android hides it: drift. |
| M12 | «Прогресс» tab (ring, plan, week, hard places, map, report, Ramadan summary, weakest surah) | The hifz dashboard. | both | `i/Features/Shell/MainTabs.swift:25`, `i/Features/Progress/ProgressTab.swift:24-127`; `a/progress/ProgressScreen.kt:292-361` | memorize | `sv:progress` (20%, 22 s/person), `progress_opened` | free | **MERGE INTO «Заучивание»** as a summary row that opens the full screen. «Дней подряд» becomes a home **MODULE** (§7). |
| M13 | «Подробно» (analytics: retention, heat map, forecast) | Detailed analytics. | both | deep link only: `i/App/Router.swift:415`, `a/navigation/DeepLinkNavigation.kt:66`; the row is hidden (`a/Features.kt:40`) | memorize | `sv:progress_details` (2%) | free | **REMOVE.** Already unreachable from the UI. |
| M14 | «Карта Корана» (surah / juz grid) | Coloured map of what is learned. | both | `i/Features/Progress/ProgressTab.swift:102-108`; `a/progress/QuranMapBlock.kt:60` | memorize | – | free | **IN CONTEXT ONLY** (inside «Прогресс»). |
| M15 | «Отчёт для устаза» (picture, PDF, text, period) | Shares a weekly or monthly report. | both | `i/Features/Progress/ProgressTab.swift:111`; `a/progress/report/ReportSection.kt:88-94` | memorize | `report_shared` (1 user) | free | **IN CONTEXT ONLY** («Прогресс» ⋯ «Поделиться отчётом»). Later it is the output of a teacher mode (§6). |
| M16 | «Как устроен урок» | The intro sheet of the lesson. | both | `i/Features/Home/LessonTab.swift:59`; `i/Features/Settings/SettingsScreen.swift:167`; `i/Features/Lesson/LessonScreen.swift:65`; `a/home/LessonTab.kt:253-261`; `a/settings/SettingsScreen.kt:649-654` | memorize | – | free | **REMOVE** from the tab root and from Settings. Keep only in the lesson's ⋯ (UX26 §5). |
| M17 | Онбординг (Язык → Пресет плана, link «Читать» → Что уже знаете → Готово) | First run. | both | `i/Features/Onboarding/OnboardingView.swift:69-72`; `c/ui/onboarding/OnboardingFlow.kt:9-20` (`GoalChoice.Memorize/Read`) | all | `onboarding_step`, `onboarding_completed` (73%) | free | **CORE, rebuilt as the goal assistant** (owner #18): «Читать», «Понимать смысл», «Заучивать» (several allowed). The answer sets the reader view, the home modules and the plan. |

### 1.3 Seasons and khatm

| # | Feature (RU UI) | What it does | Platforms | Entry points (file:line) | Goal | Telemetry | Access | Verdict, reason |
|---|---|---|---|---|---|---|---|---|
| S1 | Хатм (read the whole Quran by a date) | Daily norm, «Читать» opens the pages, «Прочитано», new date. | both | `i/Features/Home/LessonTab.swift:39-41`, `i/Features/Season/RamadanScreens.swift:43,97`; `a/khatm/KhatmCards.kt:97-118,160-209`; feed ⋯ «Отметить хатм до страницы N» `i/Features/Feed/FeedScreen.swift:215-221` | read / season | `sv:khatm` (1%), `khatm_created`, `khatm_progress_marked` | free | **MODULE** «Хатм» for «Читать». It leaves the Lesson tab. Progress comes from the reader's place (offer «Отметить до стр. N» when the reader closes), not from a feed menu. |
| S2 | Рамадан (hub: day, juz of the day «Слушать / Читать», khatm of the month, entries) | Ramadan section. | both | `i/Features/Home/LessonTab.swift:43-54`; `a/home/LessonTab.kt:225-251`; reminders `a/QuranHifzApp.kt:842` | season | `ramadan_juz_listen` (0) | free | **MODULE that appears by itself** in its window on «Сегодня» (UX26 §5), then one screen «Рамадан». Ramadan 2027 is about 10 weeks away: keep, but as **one** screen. |
| S3 | Последние десять ночей | Readings and prayers from the Quran for each night. | both | `i/Features/Season/RamadanScreens.swift:68`; `a/season/RamadanScreens.kt:166` | season | – | iOS **Hifz+** | **MERGE INTO S2** as a section shown in the last ten nights. |
| S4 | Хатм по намазам | The pages left, spread over the prayers. | both | `i/Features/Season/RamadanScreens.swift:69`; `a/season/RamadanScreens.kt:167` | season | – | iOS **Hifz+** | **MERGE INTO S1** as an option «По намазам» when a khatm is set in Ramadan. |
| S5 | Итоги Рамадана | What was read and learned in the month. | both | `i/Features/Season/RamadanScreens.swift:71`, `i/Features/Progress/ProgressTab.swift:113`; `a/progress/report/ReportSection.kt:78-86`, `a/home/LessonTab.kt:236-251` | season | – | free | **MERGE INTO «Прогресс»** as a card after Ramadan. Not its own screen. |
| S6 | «Таравих со мной» (mark what the imam read; «Слушать имама» beta) | Logs taraweeh nights; the voice follows the imam. | iOS | `i/Features/Khatm/KhatmScreen.swift:31`, `i/Features/Season/RamadanScreens.swift:65`, cover `i/Features/Shell/MainTabs.swift:55-64` | season | – | marking free, «Слушать имама» **Hifz+** (`i/Features/Tarawih/TarawihScreen.swift:171,247`) | **MERGE INTO S2** as one row «Отметить, что прочитал имам». **REMOVE** the beta voice following: iOS only, beta, used a few days a year. |
| S7 | Сезоны: сезонная карточка + 5 сезонных напоминаний | Ramadan, Shaban, Dhul-Hijjah/Arafah, Hijri new year/Ashura, Friday Al-Kahf. | both | Card: `i/Features/Home/LessonTab.swift:43`, `a/season/SeasonHomeCard.kt:65-103`. Switches: `i/Features/Season/SeasonSettingsSection.swift:16-18`, `a/season/SeasonSection.kt:38-55` | season | `reminder_shown{kind}` | free; iOS `SeasonPlusGate` `i/Features/Season/SeasonModels.swift:41-62` | Card: **MODULE** (automatic). Switches: **MERGE INTO «Напоминания»** (one screen). |
| S8 | Поправка хиджры (−2…+2) | Shifts the Hijri date for the seasons. | both | `i/Features/Settings/SettingsScreen.swift:35`, `HijriOffsetRow.swift:24`; `a/settings/SettingsScreen.kt:547-563` | season | – | free | **MERGE INTO «Напоминания»**: it only matters for the season dates. |

### 1.4 App, data, help

| # | Feature (RU UI) | What it does | Platforms | Entry points (file:line) | Telemetry | Access | Verdict, reason |
|---|---|---|---|---|---|---|---|
| A1 | «Текст и шрифт» (presets, app text, Arabic, translation, font, pinned preview) | One place for all text sizes. | both | `i/Features/Settings/SettingsScreen.swift:103-106`; from Aa as a sheet `i/Features/Reader/ReaderSheets.swift:525-535`; `a/settings/SettingsScreen.kt:477-483`; `a/reader/components/AppearanceSheet.kt:251-260` | `sheet_opened{typography}` | free | **MERGE INTO «Оформление»** and into the reader «Вид»: one component, two doors. The preview is pinned and up to 320 pt tall (`i/Features/Settings/TextSizeScreen.swift:28,44`), which is owner #1. Make it 2 lines that fade, as `d9015a8` did for the Aa sheet. |
| A2 | «Вид текста» (the reader's Aa sheet: Text / Дополнительно) | Arabic size, font, translation on/off, edition, size, highlight, tajweed, words, similar marks, screen on, theme, legend. | both | `i/Features/Reader/ReaderScreen.swift:521`, `ReaderSheets.swift:458-641`; `a/reader/components/ReaderTopBar.kt:161-166`, `AppearanceSheet.kt:158-305` | `sheet_opened{appearance}` | free | **MERGE INTO «Вид»** (§3). Drop the second tab, the theme (it is in Settings), «Не гасить экран» (Settings) and the legend (show marks only where they are used). |
| A3 | Язык | App language. | both | `i/Features/Settings/SettingsScreen.swift:107`; `a/settings/SettingsScreen.kt:485-491`; onboarding | `language_changed` | free | **MERGE INTO «Язык и перевод».** |
| A4 | Перевод смыслов (edition) | Chooses the translation edition. | both | `i/Features/Settings/SettingsScreen.swift:111`; Aa `TranslationEditionRow`; `a/translation/TranslationPicker.kt:79-94` | `sheet_opened{translation_picker}` | free | **MERGE INTO «Язык и перевод»**, also in «Вид». |
| A5 | Чтец | Chooses the reciter. | both | `i/Features/Settings/SettingsScreen.swift:119`; player `i/Features/Player/PlayerDockBody.swift:25`; `a/settings/SoundSettings.kt:91-101` | `setting_changed{reciter}` | free | **IN CONTEXT ONLY** (the player) plus a row in «Чтение и звук». |
| A6 | Показывать перевод / Не гасить экран / Включать звук при открытии суры | Reader switches. | both | `i/Features/Settings/SettingsScreen.swift:121-129`; `a/settings/SettingsScreen.kt:506-540` | `setting_changed{translation,keep_screen_on,autoplay}` | free | «Показывать перевод»: **MERGE INTO «Вид»**. The other two go into «Чтение и звук». |
| A7 | Звук при выключенном экране (Android) | Opens the system battery screen. | Android | `a/settings/SoundSettings.kt:107-121`; in-context card `a/playback/BackgroundSound.kt:101` | – | free | Keep, in «Чтение и звук». |
| A8 | Напоминать об уроке + время | Daily reminder. | both | `i/Features/Reminder/ReminderSection.swift:20-36`; `a/reminder/ReminderSection.kt:84-150`; lesson summary ask | `reminder_enabled` (30%) | free | **MERGE INTO «Напоминания»** (one screen with S7 and S8). |
| A9 | Тема, палитра, тактильный отклик, меньше анимаций | Look. | both | `i/Features/Settings/SettingsScreen.swift:136-157`; theme also in Aa `ReaderSheets.swift:513-517`; `a/settings/SettingsScreen.kt:567-608` | `theme_mode_changed` 15%, `theme_palette_changed` 29% | free | **MERGE INTO «Оформление».** **REMOVE** «Меньше анимаций» on iOS: follow the system Reduce Motion (HIG). |
| A10 | Резервная копия (file: save / share / restore) | Manual backup. | both | `i/Features/Settings/SettingsScreen.swift:46-48`; `a/settings/SettingsSheets.kt:160-196` | `backup_exported`, `backup_imported` (0) | free | **MERGE INTO «Данные и место».** |
| A11 | iCloud: Синхронизация, «Синхронизировать сейчас», «Копия в iCloud Drive», «Восстановить из iCloud» | Sync plus a Drive file. | iOS | `i/Services/Sync/ICloudSettingsSection.swift:24-40` | – | sync **Hifz+** (`i/Services/Sync/SyncCenter.swift:40,190`), Drive copy free | **MERGE INTO «Данные и место».** **REMOVE** «Синхронизировать сейчас» (sync is automatic; keep a status line) and the separate Drive copy (A10's «Сохранить в файл» already saves to iCloud Drive). |
| A12 | «Возможности» (catalog of 33 features) | Lists every feature with «Открыть». | both | `i/Features/Settings/SettingsScreen.swift:164-166`, `i/Features/WhatsNew/WhatsNewSheet.swift:27`; `a/settings/SettingsScreen.kt:641-647`; data `c/ui/features/FeatureCatalog.kt:80-128` | – | free | **REMOVE.** A 33-row catalog proves there are too many features. The home editor «Добавить на главную» replaces it. It also causes the back-button bug (§2.3). |
| A13 | «Показать подсказки снова» | Resets tips and intros. | both | `i/Features/Settings/SettingsScreen.swift:168-171`; `a/settings/SettingsScreen.kt:656-667` | `tips_reset` | free | **REMOVE.** UX26 removed the tips; intros reopen from «Как это работает». |
| A14 | «Что нового» sheet | Release notes with links. | both | `i/Features/Shell/MainTabs.swift:34`; `a/QuranHifzApp.kt:755-762` | `whats_new_shown/action` | free | **IN CONTEXT ONLY**, for big releases. Its «Возможности» link goes with A12. |
| A15 | Hifz+ (paywall; Settings rows: status, «Восстановить покупки», «Управление подпиской», «Ввести код», «Номер для поддержки») | The subscription. | iOS | `i/Features/Subscription/HifzPlusSettingsSection.swift:14-35`; `PaywallView.swift`; the gates listed in this table | – | – | One Settings row that opens the **Hifz+** screen with the four actions. |
| A16 | Конфиденциальность, Источники, Версия, Оценить приложение, «Помочь улучшать приложение» (Android) | About. | both | `i/Features/Settings/SettingsScreen.swift:53-59,176-187`; `a/settings/SettingsScreen.kt:672-718` | `rate_app_tapped`, `analytics_consent_changed` | free | **MERGE INTO «О приложении».** |

### 1.5 Screen count

**iOS: 29 full screens.**

- 4 tab roots (`i/Features/Shell/MainTabs.swift:19-30`).
- 20 distinct pushed routes (`i/App/Router.swift:17-38`; `.settings` is a duplicate of the tab and is not counted): reader, mushaf, lesson, plan,
  quiz, tellApart, khatm, ramadan, ramadanNights, ramadanSummary, khatmByPrayers, progressDetails, notes, downloads, hardDrill,
  privacy, sources, tafsir, features, textSize.
- 5 covers: «Смыслы», Обои, «Таравих со мной», Hifz+, onboarding.

**Android: 26 full screens.** 4 tabs, 21 `Dest` screens and onboarding (`a/QuranHifzApp.kt:518-745`). There is no wallpaper, taraweeh
or paywall.

**About 30 sheets on both**, among them:

- reading: ayah, surah status, Go to, Aa, player, listening panel, similar, footnote, word meaning;
- lesson: listen old, hint, grade, lesson exit, listen settings, welcome back, intros, what's new;
- plan and khatm: target date, add surah, pause, khatm date, report;
- pickers and data: translation, reciter, language, backup, iCloud restore, reminder time, wallpaper ayah picker, home surah sheet.

**Target: 12 screens.**

1. «Сегодня»
2. «Коран» (list and search)
3. «Чтение» (one reader, pages included)
4. «Тафсир»
5. «Урок»
6. «Заучивание» (tab)
7. «Мой план»
8. «Прогресс»
9. «Рамадан» (in season only)
10. «Настройки», with 6–7 sub-screens
11. Hifz+ (iOS)
12. Onboarding

---

## 2. Settings

### 2.1 iOS now (`i/Features/Settings/SettingsScreen.swift:29-61`): 12 sections, up to 40 rows

| # | Section | Row | Kind | file:line |
|---|---|---|---|---|
| 1 | (untitled) | Текст и шрифт (summary) | nav → `.textSize` | `SettingsScreen.swift:103-106` |
| 2 | | Язык | value → sheet | `:107-109` |
| 3 | | Перевод смыслов (edition on line 2) | nav → sheet | `:111-112` |
| 4 | Hifz+ | Hifz+ (status «Подключить Hifz+» / «Hifz+ включён») | nav → paywall | `i/Features/Subscription/HifzPlusSettingsSection.swift:15` |
| 5 | | Восстановить покупки | button | `:18` |
| 6 | | Управление подпиской (only with Hifz+) | button | `:23` |
| 7 | | Ввести код | button | `:27` |
| 8 | | Номер для поддержки (when an id exists) | value, copies | `:29` |
| 9 | Чтение и звук | Чтец | value → sheet | `SettingsScreen.swift:119` |
| 10 | | Показывать перевод | switch | `:121` |
| 11 | | Подсвечивать играющий аят | switch | `:123` |
| 12 | | Не гасить экран | switch | `:125` |
| 13 | | Включать звук при открытии суры | switch | `:128` |
| 14 | Напоминания | Напоминать об уроке | switch | `i/Features/Reminder/ReminderSection.swift:21` |
| 15 | | Время (when on) | value → time sheet | `:23` |
| 16 | | «Уведомления выключены» + «Открыть настройки» (when blocked) | notice + button | `:27-33` |
| 17–21 | Сезонные напоминания | Рамадан: вечера и нечётные ночи · Шаабан: за неделю до Рамадана · Зуль-хиджжа и день Арафа · Новый год хиджры и Ашура · Пятница: сура Аль-Кахф | 5 switches | `i/Features/Season/SeasonSettingsSection.swift:16-18` |
| 22 | Календарь | Поправка хиджры | stepper −2…+2 | `SettingsScreen.swift:35`, `HijriOffsetRow.swift:24` |
| 23 | Оформление | Тема | menu picker | `SettingsScreen.swift:136-146` |
| 24 | | Палитра (Лес / Песок / Океан) | swatches | `:147-153` |
| 25 | | Тактильный отклик | switch | `:154` |
| 26 | | Меньше анимаций | switch | `:156` |
| 27 | Данные | Загрузки и хранилище (size) | value → `.downloads` | `:38-41` |
| 28 | | Мои заметки | nav → `.notes` | `:42-45` |
| 29 | | Резервная копия (last copy date) | nav → backup sheet | `:46-48` |
| 30 | iCloud | Синхронизация через iCloud (Hifz+) | switch | `i/Services/Sync/ICloudSettingsSection.swift:25` |
| 31 | | Синхронизировать сейчас (Hifz+ and on) | button | `:28` |
| 32 | | Копия в iCloud Drive | button | `:33` |
| 33 | | Восстановить из iCloud | nav → sheet | `:38` |
| 34 | Помощь | Возможности | nav → `.features` | `SettingsScreen.swift:164` |
| 35 | | Как устроен урок | sheet | `:167` |
| 36 | | Показать подсказки снова | button | `:168` |
| 37 | Конфиденциальность и источники | Политика конфиденциальности | nav → `.privacy` | `:54` |
| 38 | | Источники | nav → `.sources` | `:57` |
| 39 | О приложении | Версия | value | `:179` |
| 40 | | Оценить приложение (only with an App Store id) | button | `:183` |

### 2.2 Android now (`a/settings/SettingsScreen.kt`): 11 sections, 33 rows

| # | Section | Row | file:line |
|---|---|---|---|
| 1–3 | (untitled) | Текст и шрифт · Язык · Перевод смыслов | `SettingsScreen.kt:477-499` |
| 4–9 | Чтение и звук | Чтец · Звук при выключенном экране (+ vendor hint) · Показывать перевод · Подсвечивать играющий аят · Не гасить экран · Включать звук при открытии суры | `SoundSettings.kt:91-121`; `SettingsScreen.kt:506-540` |
| 10–12 | Напоминание | Напоминать об уроке · Время · «Уведомления выключены» + «Открыть настройки» | `a/reminder/ReminderSection.kt:84-150` |
| 13–17 | Сезонные напоминания | the same 5 switches | `a/season/SeasonSection.kt:38-55` |
| 18 | Календарь | Поправка хиджры | `SettingsScreen.kt:547-563` |
| 19–22 | Оформление | Тема · Палитра · Тактильный отклик · Меньше анимаций | `:567-608` |
| 23–25 | Данные | Загрузки и хранилище · Мои заметки · Резервная копия | `:612-637` |
| 26–28 | Помощь | Возможности · Как устроен урок · Показать подсказки снова | `:641-667` |
| 29–31 | Конфиденциальность и источники | Помочь улучшать приложение (switch) · Политика конфиденциальности · Источники | `:672-695` |
| 32–33 | О приложении | Версия · Оценить приложение | `:700-718` |

Dead or stale code:

- `onOpenPlan` is declared but unused (`SettingsScreen.kt:167,422`).
- The comment at `:541` about «Звук при выключенном экране» is stale.

### 2.3 Why the iOS Settings tab shows a back button (owner #3), and the fix

`SettingsScreen` itself adds no back button. The tab root is `stack(.settings) { SettingsScreen() }`
(`i/Features/Shell/MainTabs.swift:28`). The bug is in the router: every settings deep link builds the stack **with a second
`SettingsScreen` on it**:

```swift
// i/App/Router.swift:398-403
case .settingsText: openStack([.settings, .textSize], in: .settings)
case .features:     openStack([.settings, .features], in: .settings)
case .downloads:    openStack([.settings, .downloads], in: .settings)
case .about:        openStack([.settings, .privacy], in: .settings)
case .sources:      openStack([.settings, .sources], in: .settings)
case .notes:        openStack([.settings, .notes], in: .settings)
```

`Route.settings` maps to `SettingsScreen()` (`Router.swift:156`), so the stack becomes:

> root `SettingsScreen` → pushed `SettingsScreen` → sub-screen

Back from the sub-screen lands on the pushed copy, which shows «‹ Настройки».

These links fire from:

- **«Возможности» → «Открыть»** (`i/Features/Settings/FeaturesScreen.swift:109-110`, `router.open(url:)` for every catalog row,
  e.g. Notes and Downloads);
- **«Что нового» → all features** (`i/Features/WhatsNew/WhatsNewSheet.swift:27`, `quranhifz://features`);
- notifications and widgets.

The owner most likely came through the catalog.

**The fix (package for iOS Shell):**

1. In `Router.route(to:)`, drop `.settings` from the six stacks, e.g. `openStack([.textSize], in: .settings)`; the tab root is
   already Settings.
2. Delete `case settings` from `Route` (`Router.swift:31,62,91,120,156,176`). Map `DestSettings` to
   `selectedTab = .settings; settingsPath = []`, as `push(.settings)` already does at `Router.swift:287`.
3. In `setPath`, filter out any route equal to the tab's own root, so no future caller can stack it again.
4. With A12 (the catalog) removed, the path goes away completely.

### 2.4 Proposed compact Settings

The root is a plain inset-grouped `List` with 7 rows on iOS and 6 on Android. Each row opens its own screen; the root holds no
switches. Every row shows its current value in one line, e.g. «Оформление · Светлая, Лес, крупный текст».

| # | Root row | Opens a screen with | Comes from |
|---|---|---|---|
| 1 | **Hifz+** (iOS only, status in the row) | Status and plan, «Восстановить покупки», «Управление подпиской», «Ввести код», «Номер для поддержки» | iOS 4–8 |
| 2 | **Оформление** | «Текст и шрифт» (presets, app text, Arabic, translation, font, **compact 2-line preview**), Тема, Палитра, Тактильный отклик | iOS 1, 23–25; Android 1, 19–21 |
| 3 | **Язык и перевод** | Язык приложения, Перевод смыслов (edition), Тафсир по умолчанию (today chosen by chips in the tafsir screen) | iOS 2–3; Android 2–3 |
| 4 | **Чтение и звук** | Чтец, «Подсветка за чтецом» (one switch instead of two), Не гасить экран, Включать звук при открытии суры, Android: Звук при выключенном экране | iOS 9, 11–13; Android 4–5, 7–9 |
| 5 | **Напоминания** | Урок: switch + time + blocked notice; «По датам» (5 season switches); Поправка хиджры | iOS 14–22; Android 10–18 |
| 6 | **Данные и место** | Загрузки и хранилище; Резервная копия (save to file or iCloud Drive / share / restore); Синхронизация iCloud (iOS, Hifz+) with a status line | iOS 27, 29–33; Android 23, 25 |
| 7 | **О приложении** | Версия, Оценить, Политика конфиденциальности (+ Android «Помочь улучшать приложение»), Источники | iOS 37–40; Android 29–33 |

**Removed:**

- «Возможности» (A12);
- «Как устроен урок» (it stays in the lesson's ⋯);
- «Показать подсказки снова»;
- «Меньше анимаций» on iOS (follow the system);
- «Синхронизировать сейчас»;
- the separate «Копия в iCloud Drive».

**Moved out of Settings:**

- «Мои заметки» → a «Коран» tab segment;
- «Показывать перевод» → reader «Вид»;
- the theme in the reader's Aa sheet goes (Settings only);
- goals and home modules are edited on «Сегодня» itself («Изменить главную», like iOS widgets edit mode), and re-run from onboarding.

**About the seventh root row «Мои цели»:** it would make 8 on iOS. Instead, the «Сегодня» editor carries the goal switch.

---

## 3. Reading paths

### 3.1 Every way to read today

| # | Path | Screen | What the person sees | Its own switches and places |
|---|---|---|---|---|
| 1 | Surah list → «Текст» | `ReaderScreen` (push) | Arabic + translation (if on), labelled strip, dock | «Перевод» in Settings **and** in Aa **and** the header offer (R27); tajweed, words, similar marks, word highlight; place = `lastReadPosition` |
| 2 | «Страницы» | `MushafScreen` (push, replaces the reader) | 15-line Madani pages, zoom, «Текстом» | **sticky** `ReaderLayout.MUSHAF` (`c/ui/navigation/ReaderRouting.kt:26-27`): later list taps open pages without saying so |
| 3 | «Смыслы: аят за аятом» | `FeedScreen` (cover) | One ayah per screen, translation first, ‹ › buttons, bottom bar of 4 (owner #8) | «Арабский текст» hidden in ⋯ (`i/Features/Feed/FeedScreen.swift:223-225`); **own place `feed_index`** (`UiPrefs.kt:221`); «Перевод вслух» (iOS Hifz+); «Обои»; «Отметить хатм до стр. N» |
| 4 | Тафсир | `TafsirScreen` (push) | Ayah + commentary, ‹ › to the next ayah, source chips | its own source choice |
| 5 | Lesson «Читать» / «Вспомнить» | `LessonScreen` (cover) | The passage only | its own Arabic size (`LessonArabic.lessonSize`), translation by a ⋯ toggle (`i/Features/Lesson/LessonScreen.swift:59-60`) |
| 6 | «Следить за чтением» (iOS) | reader or mushaf + listening panel | Highlight follows the voice | mic permission; replaces the dock (`ReaderScreen.swift:193-198`) |
| 7 | «Проверьте себя» (+ voice, Hifz+) | reader or mushaf in recall mode | Hidden text, reveal by ayah | hint level, peeking |
| 8 | Khatm / Ramadan juz / nights / by prayers | open the pages or the reader at a place | — | the khatm has its own progress, marked by hand |
| 9 | Listening only | mini player, «Слушать суру», «Слушать старое» | — | the player's repeat, echo, speed |
| 10 | Translation search | list → reader at the ayah | — | — |

**What a person who only wants translations must do today:**

1. Find the «Смыслы» card, a second «Продолжить» on the same Quran tab under the first one.
2. Open it.
3. Find «⋯ → Арабский текст» to hide the Arabic.
4. Accept that it starts from its own place, not from where they read last.

In the normal reader they cannot hide the Arabic at all; `showArabic` exists only in the feed (`c/ui/feed/FeedViewModel.kt:91-92`).
Every one of these steps contradicts owner points #6, #7 and #17.

### 3.2 One reader, «Чтение», with four views

- **The toolbar** has the title (opens «Перейти к аяту»), **«Вид»** (text button) and «⋯». The «Aa» icon goes.
- **«Вид»** opens a medium sheet. On top, a segmented choice of 4:
  - **«Арабский и перевод»**: the default for «Понимать»;
  - **«Только перевод»**: no Arabic; translation at the reading size; ayah numbers kept; the default when the person says in
    onboarding they do not read Arabic;
  - **«Только арабский»**: the default for «Читать» and «Заучивать»;
  - **«Страницы»**: the fixed mushaf, never re-flowed (UX26 §3).
- **Under the segments:** two size steppers (Arabic and translation, separate, as UX26 §3 requires), the font, the edition and
  «Таджвид» (Arabic views only). Nothing else.
- **One saved place** for all views (`lastReadPosition`). Retire `feed_index`: on migration use it once if it is newer.
- **A scrubber (owner #9):** a draggable thumb at the trailing edge in every view. While dragging it shows a bubble
  «Аль-Бакара 2:255 · стр. 42 · джуз 3». It replaces the feed's ‹ › buttons and gives the list a real position indicator.
  This follows the system pattern of Contacts' index and Books' page scrubber. VoiceOver gets the same as an adjustable action.
- **The setup comes from onboarding** (owner #17): the goal answer writes the view, the edition and the home modules. The person
  never chooses a mode again unless they want to.

**The flow of a translation-only reader:**

1. Onboarding: «Понимать смысл» → «Читаете по-арабски?» «Нет».
2. «Сегодня» shows «Продолжить чтение».
3. One tap opens the reader in «Только перевод».

No extra steps.

### 3.3 What "scroll to Quran" does, and what survives

**What it does** (`i/Features/Feed/FeedScreen.swift:3-15`, `c/ui/feed/FeedViewModel.kt`; the catalog line «Листайте вверх, как ленту:
один аят и его смысл на экране», `c/ui/i18n/FeaturesCopy.kt:261`):

- a vertical pager over all 6,236 ayahs;
- one ayah per screen, translation first, Arabic optional;
- the title «2:255 · джуз 3 · 12 %» opens the picker;
- ‹ › buttons do what the swipe does;
- a bottom bar «Слушать», «Перевод вслух» (TTS, goes on with the screen locked), «Обои» (iOS) / «Поделиться» (Android), «В тексте»;
- ⋯ holds «Отметить хатм до стр. N», «Арабский текст», «Как это работает».

| Unique value | Survives as | Why |
|---|---|---|
| One ayah per screen (focus) | **Drop** | The owner finds it badly working and unclear (#5). «Только перевод» at a large size gives the same calm reading without a second screen. If people later ask for focus, add «Крупно: по одному аяту» as a fifth view, not a separate feature. |
| Translation first, no Arabic | View «Только перевод» | |
| Перевод вслух (TTS, continuous) | Player option «Перевод вслух: после аята / только перевод» in the reader dock | The only feature nobody else gives the reader. It works with the screen locked; keep that. iOS Hifz+ / Android free stays the owner's decision. |
| Обои | Ayah sheet «Поделиться → Как обои» | |
| Отметить хатм до стр. N | Automatic: on closing the reader, «Отметить хатм до стр. N?» when a khatm is active | |
| Its own place `feed_index` | Drop | One place for everything. |

---

## 4. The surah screen action row (owner #11, #12)

**iOS** strip under the header, `i/Features/Reader/ReaderActionStrip.swift:20-23`, wired at `ReaderScreen.swift:173-174`:

| Chip | Does | Duplicates |
|---|---|---|
| «Слушать» / «Пауза» | `listenAction()` (`ReaderScreen.swift:555-563`): toggles if playing, else starts from **the top visible ayah** | The dock play button `ReaderScreen.swift:196-197` → `vm.togglePlayback()`, which starts from **`readyIndex`** (`c/ui/reader/ReaderViewModel.kt:689-701`), a different ayah. Also ⋯ «Слушать» (`:535`), the inline ayah row «Слушать» (`ReaderParts.swift:238`, `ReaderScreen.swift:365` → `listenFrom(index)`, a third rule) and the ayah sheet «Слушать отсюда» (`ReaderSheets.swift:347`). **Five buttons, three start rules.** |
| «Следить за чтением» | Starts the mic follow from the top ayah (`:565-569`); the dock is replaced by the listening panel | ⋯ (`:536`); mushaf toolbar (`MushafContent+Toolbar.swift:28,42`) |
| «Проверьте себя» | Hides the text from the top | ⋯ (`:537`); ayah sheet «Проверьте себя отсюда» (`ReaderSheets.swift:349`); mushaf ⋯ (`MushafContent+Toolbar.swift:44`) |
| «Страницы» | `openPages()` (`:672`) replaces the reader with the mushaf and makes it sticky | ⋯ (`:538`) |

**Android** (`a/reader/components/ReaderActionStrip.kt:54-56`) has «Слушать» / «Пауза», «Проверьте себя» and «Страницы». They are
duplicated by the ⋯ menu (`SurahSheet.kt:205-213`), by the dock prev / play / next (`a/playback/PlayerDock.kt:393-409`) and by the
inline «Слушать · Повтор · Ещё» row (`AyahActionRow.kt:73-75`).

**Proposal: delete the strip on both platforms.**

1. **«Слушать» lives only in the player bar.** One start rule in `ReaderViewModel`: the selected ayah if one is selected, else
   the ayah at the top of the screen. Delete `listenAction()` and the inline row's own «Слушать». The ayah sheet keeps
   «Слушать отсюда», an explicit place.
2. **The player bar gets a second mode on iOS: «Читаю сам»** (mic) next to play. It replaces «Следить за чтением» in the strip, ⋯
   and the mushaf toolbar.
3. **«Страницы»** moves into «Вид» (§3.2).
4. **«Проверьте себя»** stays as one ⋯ item and the ayah-sheet row, shown only when the goal includes «Заучивать».
5. **The ⋯ menu then has:**
   - «Проверьте себя» (memorize);
   - «Учить эту суру» / «Уже знаю наизусть» (memorize, R25);
   - «Скачать суру»;
   - «Перейти к аяту».

   «Смыслы с этого места» goes with R8.
6. **The toolbar** has the title, «Вид» and «⋯»: three groups, as UX26 §1 requires. The bottom has the player bar only. That frees
   the header for the text.

---

## 5. Connections (owner #20)

✓ means it exists today, one tap away; ✗ means it is missing. Lines refer to iOS unless marked.

| Place | Should be one tap away | Today |
|---|---|---|
| **Ayah** (reader, mushaf) | Смысл (перевод) · Тафсир · Слушать отсюда · Повторять · Учить с этого аята · Заметка · Поделиться (текст / картинка / обои) | ✓ translation when on; ✓ Тафсир (`ReaderSheets.swift:354`); ✓ Слушать отсюда (`:347`); ✓ Повторять (`:348`); ✗ **Учить с этого аята** (only «Знаю этот аят», which marks it known, `:369`); ✓ Заметка (`:373`); ✓ Копировать / Поделиться (`:384-399`); Обои separate (`:364`); ✓ Похожие (`:358`); ✗ «Отметить трудным» |
| **Ayah in «Смыслы»** | Тафсир · Слушать · Поделиться | ✗ **no Тафсир** in the feed on either platform; ✓ Слушать; iOS ✗ Поделиться (`FeedScreen.swift:234-245`), Android ✓ (`a/feed/FeedScreen.kt:378`) |
| **After reading up to an ayah** (owner's example) | «Смысл прочитанного» (tafsir of the last ayah read) · «Отметить хатм» · «Учить это» · «Следующая сура» | ✓ only «Следующая сура» (`ReaderScreen.swift:180-182`); the khatm mark exists only in the feed ⋯ |
| **Surah** (list row, reader ⋯) | Читать · Слушать · Учить эту суру · О суре (intro tafsir) · Скачать | ✓ Читать; ✓ «Слушать суру» (`QuranTabParts.swift:170`); ✓ «Учить» hidden as the status «Учу» (`:174-176`, `c/ui/home/SurahStatusChange.kt:13-14`); ✗ О суре; ✗ Скачать (only in Settings → Загрузки) |
| **Lesson passage** | Перевод · Тафсир of the passage · Слушать · Открыть в тексте / странице · Похожие · Заметка | ✓ Перевод (⋯ toggle, `LessonScreen.swift:59`); ✗ **Тафсир**; ✓ Слушать (step); ✗ open in reader; ✓ similar hint (`a/lesson/LessonNewCard.kt:770`, iOS similar); ✗ Заметка |
| **Note** | Открыть аят · Слушать · Тафсир · Поделиться | ✓ open (`NotesScreen.swift:107`); ✗ the rest |
| **Progress** (hard spot, map cell) | Открыть · Повторить сейчас · Тренировать | ✓ open (`ProgressTab.swift:94,104`); ✓ Тренировать (`:95`); ✗ «Повторить сейчас» (start a review of that surah) |
| **Khatm** | Читать с места · Слушать норму · Отметить | ✓ Читать opens the pages (`KhatmScreen.swift:35`); ✓ mark; ✗ listen |

**Rule for the plan:** every place offers three verbs: **«Слушать», «Понять» (translation and tafsir), «Учить»**. The last appears
only in the memorize profile. They use the same words on every screen.

---

## 6. The lesson (owner #13). For later discussion

### 6.1 What it does now

**Data:**

- `HifzPlan` (`c/hifz/model/HifzModel.kt:73-84`): scope, surah order, `dailyNewAyahs` 1–20 (default 5), target day, start day,
  `manzilDays` 3–30 (default 7).
- `Passage`: stage R1 / R3 / R7 / R14 / R30 / OLD, `nextDueEpochDay`, lapses, hard ayahs.
- The review log (kind NEW / RECENT / OLD / LISTEN, grade). Only today's log feeds the builder.
- `PlanPause`, the lighter week, `TextMetrics` (characters).

**The builder** (`c/hifz/schedule/Lesson.kt:131-280`) makes three blocks:

- **«Новое»**: the next passage of the plan (`NewPassagePlanner`). It is deferred only behind a cut review.
- **«Недавнее»**: ladder passages due today, most overdue first, capped at **25 minutes**
  (`c/hifz/schedule/HifzConstants.kt:40`). The rest moves to later days.
- **«Старое»**: the manzil portion. Quota = all OLD characters / `manzilDays`, taken whole (`c/hifz/schedule/Manzil.kt`).

**The ladder** (`c/hifz/schedule/Ladder.kt:25-39`) moves a passage after each grade:

- «Легко»: +2 stages;
- «Хорошо»: +1;
- «Трудно»: the same stage;
- «Забыл»: back to R1.

After R30 the passage becomes OLD. A hard ayah clears after 2 good reviews (`HifzConstants.kt:17`).

**The flow** (`c/ui/lesson/LessonFlow.kt`):

- Order: New → Recent → Old; review first after a break.
- A new card goes **Слушать** → **Читать** → **Вспомнить**.
  - «Слушать» plays each ayah ×3, then the passage ×2. The ranges are 1–5 and 1–4 (`c/ui/state/UiPrefs.kt:782-785`).
  - «Вспомнить» hides the text and opens it ayah by ayah, with «Помню / Ошибся», 5 hint levels and peeking. The grade is
    suggested from the answers and can be changed on a 4-grade sheet (`i/Features/Common/RecallSheets.swift:92-146`).
- A review card goes Intro («сначала послушайте») → «Вспомнить».
- The summary shows days in a row, the forecast, tomorrow, drill and quiz links (iOS), and the reminder ask.
- iOS Hifz+: «Прочитать вслух» in «Вспомнить», 1 a day free.

### 6.2 Where it fails a real hifz student

1. **The new passage (sabaq) is too thin.**
   - At most 5 listens per ayah and 4 passes. Common methods ask for 10–20 readings per ayah from the mushaf, then 10–20 from
     memory.
   - There is no linking (1, 1–2, 1–3…).
   - «Вспомнить» is one pass, so nobody leaves the new passage "fluent".
2. **The recent block (sabqi) is a scatter of 5-ayah chunks on a spaced ladder.** A teacher asks for the recent part (the last
   7–20 days, or the current juz) recited **in one stretch**, joined to today's new passage. After a month the app holds about 30
   tiny cards in shuffled order.
3. **The old circle (manzil) is measured in characters.** It is chosen by an algorithm and recited ayah by ayah with reveal, which
   is slow for a page. Students think in pages and juz («джуз в день», «круг за неделю»). The page check of the mushaf
   (`i/Features/Mushaf/MushafCheck.swift`, page grades) exists, but the lesson does not use it.
4. **No teacher in the loop.** Most students recite to a teacher; the app is only self-graded. The «Отчёт для устаза» is a
   separate export used by 1 person.
5. **No meaning.** There is no translation or tafsir of the passage before memorizing, only a translation toggle in ⋯. Hard and
   similar ayahs go to separate screens (drill 2%, «Сравнить» 3%) instead of back into the lesson.
6. **The result:**
   - 43 opened the lesson, 7 finished a block, 4 finished it (`FEATURE_USAGE_REPORT.md` §3.4);
   - the average session is 13:28;
   - on day 1 there is nothing to review, so the first lesson feels like an empty form;
   - the 4-grade sheet breaks UX26 §2.

### 6.3 Changes that would make it useful (for later discussion)

1. **Sabaq «до уверенности».**
   - Steps: «Слушать ×N», then «Читать ×N» (counter «Повтор 7 из 10»), then «По памяти со связкой» (1, 1–2, 1–3…).
   - The passage is done after **two clean recitations from memory**.
   - Defaults by goal and age (10 / 10 / 2), up to 20. Before «Слушать», one screen with the passage's translation and a short
     tafsir.
2. **Sabqi as one stretch.**
   - «Недавнее» is the continuous range of the last N days (plan setting: 7 / 15 / 30 days, or «текущий джуз»), recited once from
     memory and joined to the new passage.
   - Mistakes are marked by tapping words.
   - The ladder stays underneath only to bring weak passages back more often.
3. **Manzil in pages, on the mushaf page.**
   - The plan asks «Сколько старого в день: ½ джуза / 1 джуз / круг за 7 дней».
   - «Старое» runs in the page view with the existing page check: hide the page, recite, tap a word to mark a mistake.
   - «Слушать старое» counts as review only when the person says so.
4. **«Сдал устазу».**
   - One button records a session with the teacher (what was recited, mistakes) and adjusts tomorrow.
   - The report for the teacher becomes the weekly view of these sessions plus the app's own log.
   - For iOS, voice review (Hifz+) is the "teacher at home" between sessions.
5. **One loop, no side screens.**
   - Hard ayahs and look-alikes from today come back inside tomorrow's «Недавнее» with extra repeats and a «Сравнить» question at
     the right moment.
   - The drill screen, «Подробно» and the 4-grade sheet go.
   - Day 1 is «Новое» only, about 5 minutes, so the first lesson ends with something learned.

---

## 7. Progress (owner #14) and the freed tab

### 7.1 What «Прогресс» shows now

The rows, from `i/Features/Progress/ProgressTab.swift:79-126` and `a/progress/ProgressScreen.kt:292-361`:

1. Ring (covered / memorized) + «Мой план»
2. «Неделя занятий» with «N дней подряд» and a chart
3. «Трудные места» + «Тренировать»
4. «Карта Корана» (collapsed; Суры / Джузы)
5. «Отчёт для устаза»
6. «Итоги Рамадана» (after Ramadan)
7. The weakest surah (one line)

Empty state: «Составить план». Hidden: «Подробно» (deep link only).

Usage: 20% of users, **22 seconds** a person (`FEATURE_USAGE_REPORT.md` §3.2). It is a place to look, not to act. Almost all of
it is about memorizing.

### 7.2 Where it should live

- **Inside «Заучивание»:** one summary row at the top («Выучено 3 суры · 12 дней подряд ›») opens the full «Прогресс» screen. That
  screen holds ring, week, map, hard places (list only) and the report in ⋯.
- **On «Сегодня»:** an optional module «Дней подряд».
- Reading progress (khatm) lives in the «Хатм» module, not here.

### 7.3 Candidates for the freed tab

| Candidate | For | Against |
|---|---|---|
| **«Сегодня»** (the home) | The owner's customizable home (#19) needs a place. Every module on it is an action («Продолжить», «Начать урок», «Слушать», «Хатм: 4 стр.»). It serves every goal (#21). It absorbs the lesson strip, continue, recents and the «Смыслы» card that crowd the «Коран» tab now. | One more concept; it must stay short (3–5 modules by default). |
| «Читать» | Clear verb. | It duplicates «Коран», which is already the reading index. |
| «Заучивать» | Clear verb for hifz students. | It is just the «Урок» tab renamed; it does nothing for readers. |

**Recommendation:** the tabs become **«Сегодня» · «Коран» · «Заучивание» · «Настройки»**.

- **«Сегодня»** is the home. Default modules come from the onboarding answer:
  - «Читать»: Продолжить чтение, Хатм;
  - «Понимать»: Продолжить чтение («Только перевод» or with translation), Аят дня;
  - «Заучивать»: Урок дня, Продолжить чтение, Дней подряд.

  «Изменить» at the bottom adds or removes modules: Мои суры (pinned), Слушать старое, Тест, Хатм, Аят дня, Дней подряд. The
  season card adds itself in its window. Customizing the home should stay **free**: it is basic comfort, Android is free, and UX26
  keeps the core free. Hifz+ shows inside modules (voice review), not as a lock on the home.
- **«Коран»** is the index, search and «Заметки». It has no cards on top.
- **«Заучивание»** replaces «Урок». It holds:
  - the lesson card with its one button;
  - «Мой план» (its only entry);
  - «Мои суры» (Учу / Выучено, the filter from R2);
  - «Прогресс ›».

  For a person without the memorize goal, it shows one calm state «Хотите учить наизусть? Составить план». The owner may instead
  hide the tab until the goal is chosen. That is acceptable because it follows the person's own choice; decide it in the plan.
