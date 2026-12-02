# Аналитика по экранам: план (Firebase Analytics, Android и iOS)

Дата: 2026-11-20. Основа: чтение кода ветки `redesign/android` (`composeApp/`, `iosApp/`), `AGENTS.md`, `docs/redesign/*`, `play_store_assets/privacy-policy-*.md`, `data-safety.md`. Это только план: код не менялся, ключей и учётных данных здесь нет. Всё, что помечено «проверить», я не запускал, а вывел из чтения кода.

Слово «аналитика» в репозитории занято: «Аналитика» в `ui/progress/analytics/*` — это экран статистики обучения, а не Firebase. Здесь везде: **телеметрия** = `AppTelemetry` + Firebase.

---

## 0. Коротко

1. **На Android основа уже есть и сделана правильно**: `expect object AppTelemetry` → `TelemetryGate` (согласие, чистка имён и значений, отсечение свободного текста) → Firebase; в debug-сборке события идут в Logcat, а не в Firebase. `screen_view` уже пишется в одном месте — в `AppNavigation()` (`QuranHifzApp.kt:410-416`) по смене текущего `Dest`. Все 19 реальных экранов Android (16 маршрутов и 3 вкладки `Home`) этим покрыты.
2. **Чего нет**: (а) на **iOS телеметрия полностью выключена** (`AppTelemetry.ios.kt` — пустая заглушка; Firebase в проект iOS не подключён; Swift вызывает `logScreen`, но он ничего не делает); (б) **нет user properties** и нет API для них; (в) **нет листов и диалогов** (их ~30), онбординг виден только событиями; (г) **ядро продукта не измеряется**: чтение, звук, действия с аятом, создание плана, хатм, тесты, тренировка, настройки (кроме темы и языка); (д) имя экрана вкладки «Урок» — `home` (путаница с `lesson` и `Dest.Home`); (е) в коде ещё ≈25 мёртвых или шумных событий старого интерфейса (`home_*`, `surah_*`); (ж) в `UX_PLAN.md` обещано `lesson_abandoned`, его в коде нет.
3. **Схема**: одно место для `screen_view` (остаётся, но укрепляется и переезжает в общий код: исчерпывающее `when` по `Dest` в `commonMain`, один источник имён для Android и iOS); листы — через одну обёртку (`QhSheet` / `qhSheet`) и **одно событие `sheet_opened{sheet}`**; общие события вместо россыпи (`ayah_action{action}`, `setting_changed{key,setting_value}`); состояние пользователя — **user properties** (`app_lang`, `reader_mode`, `goal`, `onb_state` и т. д.), а не параметры на каждом событии; платформа и версия приложения уже есть в Firebase автоматически.
4. **Режим чтения** (книга / вертикальная прокрутка / по аятам): события `reading_mode_shown`, `reading_mode_set{mode,from,source,default,changed}`, `reader_closed{reading_mode,...}` и user property `reader_mode`. Сейчас режимов два (`ReaderLayout.LIST` = прокрутка, `MUSHAF` = книга); переключение уже есть в читалке и в настройках, но **не измеряется**. Это можно сделать сразу, не дожидаясь экрана выбора при онбординге.
5. **Приватность**: на Android всё соответствует политике (включено по умолчанию, раскрытие в онбординге и тумблер в настройках, режим «ничего не уходит до чтения выбора»). **Менять нужно при выходе iOS-телеметрии**: политика (§10), тексты `TrustCopyIos`, заметки для проверяющих, метка «Конфиденциальность приложения», `PrivacyInfo.xcprivacy` сейчас везде говорят «ничего не собираем». Подключать Firebase к iOS-сборке, которая сейчас на проверке (2.0.0), **нельзя** — только в 2.1, одним пакетом с обновлением этих текстов. Отдельное решение владельца: включено по умолчанию или явное согласие для ЕЭЗ/Великобритании (§5).
6. **Объём**: фундамент и Android — около 4-5 рабочих дней в нескольких PR; iOS — ещё 3-4 дня плюс правка документов; настройка консоли Firebase и дашбордов — 1 день. Порядок и риски — в §7.

---

## 1. Инвентарь экранов и навигации

### 1.1 Android: маршруты (`ui/navigation/Dest.kt` в `commonMain`, граф — `ui/QuranHifzApp.kt`)

Пути относительно `composeApp/src/androidMain/kotlin/tj/app/quran_todo/ui/`, если не сказано иное. Навигация — Navigation Compose с типобезопасными `Dest`, одна `MainActivity`, одна `NavHost`. Нижняя панель — три вкладки внутри одного `Dest.Home` (`navigation/MainTabs.kt`, `MainTabBar.kt`, `MainTab` в `commonMain`).

| Экран | Dest / вкладка | Файл | Имя в `logScreen` сейчас | Откуда открывается |
|---|---|---|---|---|
| Онбординг (4 шага: язык, пресет, известное, готово) | `Onboarding` | `onboarding/OnboardingScreen.kt`, `LanguageStep.kt`, `PresetStep.kt`, `KnownStep.kt`, `ReadyStep.kt` | `onboarding` | старт, пока не пройден |
| Вкладка «Коран» (список сур, поиск, фильтры, джузы) | `Home`, `MainTab.Quran` | `home/QuranTab.kt`, `navigation/MainTabs.kt` | `quran` | старт по умолчанию |
| Вкладка «Урок» | `Home`, `MainTab.Lesson` | `home/LessonTab.kt` | **`home`** (путаница) | нижняя панель |
| Вкладка «Прогресс» | `Home`, `MainTab.Progress` | `progress/ProgressScreen.kt` | `progress` | нижняя панель |
| Читалка (список аятов; в ней же режимы «проверь себя» и «диапазон») | `Reader(surah, ayah, origin, hifz, rangeStart, rangeEnd)` | `reader/ReaderScreen.kt`, `reader/components/*` (плеер: `PlayerDock*.kt`) | `reader` | список сур, поиск, мини-плеер, напоминание, онбординг, план, хатм, аналитика, заметки |
| Мусхаф (страницы) | `Mushaf(page, ayahKey)` | `mushaf/MushafScreen.kt`, `MushafChrome.kt`, `PageCanvas.kt`, `MushafCheckUi.kt` | `mushaf` | `ReaderRouting.route` при режиме «Страницы», хатм |
| Урок дня (карточки: новое, повторение, вспомнить, итог; «С возвращением» внутри) | `Lesson` | `lesson/LessonScreen.kt`, `LessonNewCard.kt`, `LessonReviewCard.kt`, `LessonRecall.kt`, `LessonSummary.kt`, `LessonWelcomeBack.kt` | `lesson` | карточка урока, напоминание, виджет, онбординг, «Что нового» |
| Мой план | `Plan` | `plan/PlanScreen.kt`, `PlanComponents.kt`, `PlanPause.kt` | `plan` | строка плана, настройки, урок |
| Тест «Проверка» | `Quiz` | `quiz/QuizScreen.kt`, `QuizPages.kt` | `quiz` | строка теста, итог урока |
| Тест «Различи» | `TellApart(surah, ayah)` | `quiz/QuizScreen.kt` (тот же экран, другой режим) | `tell_apart` | лист «Похожие аяты», итог теста |
| Подробная статистика | `ProgressDetails` | `progress/analytics/AnalyticsScreen.kt` | `progress_details` | вкладка «Прогресс» |
| Заметки | `Notes` | `notes/NotesScreen.kt` | `notes` | настройки, прогресс |
| Хатм / план чтения | `Khatm(pickTarget)` | `khatm/KhatmScreen.kt`, `KhatmCards.kt` | `khatm` | карточка хатма |
| Тренировка трудных мест | `HardDrill` | `drill/DrillScreen.kt` | `hard_drill` | «Прогресс», итог урока, статистика |
| Настройки | `Settings` | `settings/SettingsScreen.kt` (+ `SettingsSheets.kt`, `SoundSettings.kt`, `ThemeSegments.kt` …) | `settings` | шестерёнка на вкладках |
| Загрузки и память | `Downloads` | `downloads/DownloadsScreen.kt` | `downloads` | настройки |
| Конфиденциальность | `Privacy` | `about/PrivacyScreen.kt` | `privacy` | настройки |
| Источники и лицензии | `Sources` | `about/SourcesScreen.kt` | `sources` | настройки |
| Тафсир аята | `Tafsir(surah, ayah, tafsirId)` | `tafsir/TafsirScreen.kt` | `tafsir` | лист аята (читалка, мусхаф) |
| Каталог компонентов | `Catalog` | `catalog/CatalogScreen.kt` | `catalog` | **только debug**, в аналитику не нужен |
| (нет экрана) | `Progress` | — | — | объявлен в `Dest`, но не показывается как экран (это вкладка) |

Правила стека, важные для аналитики: читалка и мусхаф заменяют сами себя (`popUpTo inclusive`) при «Перейти к суре» и при переключении «Текст ↔ Страницы». При переходе к другой суре в читалке имя экрана не меняется, и `LaunchedEffect(screenName)` второй `screen_view` не пишет — это нормально. Напоминание и виджет открывают урок или читалку поверх `Home` (`openFromReminder`).

### 1.2 Android: листы, диалоги, постоянные оверлеи

| Что | Тип | Файл | Где живёт |
|---|---|---|---|
| Действия с сурой (слушать, статус, закрепить, удалить) | лист + диалог | `home/components/SurahSheet.kt` | вкладка «Коран» |
| Закрыть/сменить план («Продолжить раньше?») | диалог | `home/components/LessonCard.kt` | вкладка «Урок» |
| Лист аята (слушать отсюда, повтор, проверить, знаю/забыл, заметка, копировать, поделиться, тафсир, похожие) | лист | `reader/components/AyahSheet.kt` | читалка, мусхаф |
| Перейти к… (сура, аят, джуз, страница) | лист | `reader/components/GoToSheet.kt` | читалка, мусхаф |
| Вид (шрифт, перевод, подсветка, легенда меток) | лист | `reader/components/AppearanceSheet.kt` | читалка |
| Лист суры в читалке | лист | `reader/components/SurahSheet.kt` | читалка |
| Выбор перевода | лист | `translation/TranslationPicker.kt`, `TranslationSearchTab.kt` | читалка, настройки |
| Выбор чтеца | лист | `settings/SoundSettings.kt` (`ReciterPickerSheet`) | настройки, плеер |
| Легенда таджвида | лист | `tajweed/TajweedLegend.kt` | читалка |
| Подсказка слова (значение) | всплывающее | `words/WordMeaningPopup.kt` | читалка |
| Похожие аяты | лист (один хост на всё приложение) | `similar/SimilarSheet.kt` (`SimilarSheetHost` в `QuranHifzApp.kt`) | поверх любого экрана |
| «Послушать старое» | лист | `listen/ListenOldSheet.kt` | карточка урока |
| Подсказка при вспоминании | лист | `hifz/HintSheet.kt` | читалка, урок, тренировка |
| Оценка вспоминания | лист | `hifz/RecallGradeSheet.kt` | читалка, урок |
| Выход из проверки | лист | `hifz/HifzOverlays.kt` (`LeaveSheet`), `mushaf/MushafCheckUi.kt` (`CheckLeaveSheet`, `PageGradeSheet`) | читалка, мусхаф |
| Выход из урока | лист | `lesson/LessonScreen.kt` (`ExitSheet`) | урок |
| Настройки прослушивания в уроке | лист | `lesson/LessonNewCard.kt` (`ListenSettingsSheet`) | урок |
| Напоминание после урока (карточка и выбор времени) | карточка + диалог | `lesson/LessonReminderAsk.kt`, `reminder/ReminderTimeDialog.kt` | итог урока |
| Пауза плана, добавить суру, дата цели, три диалога (сбросить, возобновить, несохранённое) | листы + диалоги | `plan/PlanPause.kt`, `PlanComponents.kt`, `PlanScreen.kt` | план |
| Дата и удаление хатма | лист + диалог | `khatm/KhatmScreen.kt` | хатм |
| Отчёт для учителя (период, диапазон) | лист + диалог | `progress/components/ReportSection.kt` | «Прогресс» |
| Шрифт, язык, копия данных, импорт | листы + диалог | `settings/SettingsSheets.kt` | настройки |
| Напоминание (время, дни) | раздел + диалог | `reminder/ReminderSection.kt`, `ReminderTimeDialog.kt` | настройки |
| 5 подтверждений удаления | диалоги | `downloads/DownloadsScreen.kt` | загрузки |
| «Что нового» | лист | `whatsnew/WhatsNewSheet.kt` (`WhatsNewHost`) | поверх «Home» после обновления |
| Баннер «обновление готово» | баннер | `store/UpdateReadyBanner.kt` | корень |
| Уведомление, виджет «Урок дня» | вне приложения | `common/reminder/*`, `widget/*` | — |

Все листы строятся через один компонент `components/Sheets.kt` (`QhSheet`): это удобная единая точка для учёта.

### 1.3 iOS (нативный SwiftUI, `iosApp/iosApp/`)

Маршруты те же (`App/Router.swift`, `enum Route`, у каждого есть `screenName`): `reader, mushaf, lesson, plan, quiz, tellApart, khatm, progressDetails, notes, settings, downloads, hardDrill, privacy, sources, tafsir`; вкладки `AppTab` (quran, lesson, progress) берут `screenName` из общего `MainTab`. Журнал экранов уже есть в `Features/Shell/MainTabs.swift` (`log(...)` на смену вкладки и `topRoute`). Отличия:

- **Онбординг** — корень, а не маршрут (`App/QuranHifzApp.swift`, `AppRoot`, `Features/Onboarding/OnboardingView.swift`, `OnboardingSteps.swift`), `MainTabs` не показан, поэтому **`screen_view` для онбординга на iOS не пишется вообще**. Шаги логируются в общем `OnboardingViewModel` (`onboarding_step`), но у iOS-актуала `AppTelemetry` пустой.
- Листы на SwiftUI `.sheet` / `.qhSheet` / `.confirmationDialog` / `.alert` (список мест — `grep "\.sheet(\|\.qhSheet(\|confirmationDialog\|\.alert("`): читалка (`ReaderScreen.swift`, `ReaderSheets.swift`), `QuranTab.swift`, `SurahSheetView.swift`, `SettingsScreen.swift`, `ReportSheet.swift`, `ProgressTab.swift`, `PlanScreen.swift`, `KhatmScreen.swift`, `MushafContent+Actions.swift`, `SimilarSheet.swift`, `TranslationViews.swift`, `TajweedViews.swift`, `PlayerDockBody.swift` (выбор чтеца), `ReminderSection.swift`, `ReminderAskCard.swift`, `WhatsNewSheet.swift`, `WelcomeBackView.swift`, `LessonScreen.swift`, `LessonNewCard.swift`, `LessonCardView.swift`, `ListenOldSheet.swift`, `OnboardingSteps.swift` (добавление сур). Единой обёртки нет: `.qhSheet` (`DesignSystem/Components/Sheets.swift`) используют не все.
- Нет баннера обновления, нет каталога на Release; виджет — WidgetKit (`QuranHifzWidget/`).
- **Подписки/пейвола в коде нет** (ни на одной платформе): только планы `MONETIZATION.md` §6 и `IOS_PRO_PLAN.md` с зарезервированными именами `hp_*`, `voice_*`.
- Отладочные экраны (`Features/Debug/*`, `DesignCatalogView`) в аналитику не входят.

---

## 2. Аудит текущей аналитики

### 2.1 Абстракция

| Часть | Файл | Что делает |
|---|---|---|
| `expect object AppTelemetry { initialize, setEnabled, logScreen, logEvent, logError }` | `commonMain/.../common/analytics/AppTelemetry.kt` | единый вход, параметры только `Map<String,String>` |
| Android `actual` | `androidMain/.../common/analytics/AppTelemetry.android.kt` | `TelemetryGate` + приёмник: в debuggable-сборке `LogcatTelemetrySink` (тег `AppTelemetry`), в release `FirebaseTelemetrySink`; очередь `PendingCalls` держит события до чтения выбора человека; `initialize()` в `QuranTodoApplication.onCreate` |
| Ворота | `androidMain/.../TelemetryGate.kt` | пока выключено — ничего не уходит; приводит имена к `[a-z0-9_]`, ≤40 символов; значения ≤100; ≤25 параметров; **отсекает ключи со свободным текстом** (`message, error, note, text, body, title, query, search…`); при выключении — `resetAnalyticsData()` и удаление несданных отчётов Crashlytics |
| iOS `actual` | `iosMain/.../AppTelemetry.ios.kt` | **все методы пустые** |
| Тест | `androidUnitTest/.../common/analytics/TelemetryGateTest.kt` | ворота |
| Манифест | `androidMain/AndroidManifest.xml` | `firebase_analytics_collection_enabled=false` (включает код после чтения выбора), `..._deactivated=${analyticsDeactivated}` (в debug — `true`), рекламный ID и персонализация выключены |
| Gradle | `composeApp/build.gradle.kts`, `gradle/libs.versions.toml` | Firebase BoM 32.7.4, `firebase-analytics-ktx`, `firebase-crashlytics-ktx` — только `androidMain`; в iOS-проекте Firebase нет (`GoogleService-Info.plist` лежит в `iosApp/iosApp/`, исключён из цели сборки, в нём `IS_ANALYTICS_ENABLED=false`) |

Чего **не умеет** абстракция: user properties (нет `setUserProperty`), числовые параметры (всё строки, в GA4 их нельзя суммировать и усреднять — поэтому в коде корзины `minutes_bucket`, `count_bucket`), единый реестр имён (имена — строки в 60 местах), `screen_class` всегда `"Compose"`.

### 2.2 Что уже логируется (активный код)

Экраны: `screen_view` с `screen_name` из `Dest.screenName()` (Android, `QuranHifzApp.kt:761`) и `MainTab.screenName` (`quran`, `home`, `progress`).

События (активные, `ui/`, `androidMain`, `iosMain`, общая `common/`):

| Область | События (параметры) | Где |
|---|---|---|
| Приложение | `app_opened`, `telemetry_initialized`, `non_fatal_error{context,type,...}` (все `logError`; десятки контекстов), `app_update_offered{type}`, `review_prompt_requested{lesson_days}` | `QuranHifzApp.kt`, `AppTelemetry.android.kt`, `AppUpdates.kt`, `InAppReview.kt`, `IosPlatformServices.kt` |
| Онбординг | `onboarding_step{step}`, `onboarding_completed{goal,preset,pace,known,reminder,action}` | `OnboardingViewModel.kt` |
| Настройки приложения | `language_changed{from,to}`, `theme_mode_changed{mode}`, `theme_palette_changed{palette}`, `reading_font_changed{font}`, `ayah_card_style_changed{style}`, `app_settings_changed{fields}` | `QuranHifzApp.kt` (только Android) |
| Урок | `lesson_started`, `lesson_block_done{block}`, `lesson_completed{minutes_bucket,minutes}`, `welcome_back_shown{missed_days}`, `welcome_back_choice{choice}`, `reminder_ask_shown`, `reminder_ask_answer{answer}`, `plan_resumed_early` | `LessonViewModel.kt`, `LessonReminderAsk.kt`, `HomeUiViewModel.kt` |
| Проверка | `check_completed{grade}` | `HifzViewModel.kt`, `MushafViewModel.kt` |
| План | `plan_paused{days}`, `plan_resumed_early` | `PlanViewModel.kt` |
| Тесты, тренировка, хатм | `quiz_completed{known,types}`, `drill_completed{count_bucket}`, `ramadan_juz_listen{juz}` | `QuizViewModel.kt`, `DrillViewModel.kt`, `KhatmViewModel.kt` |
| Прогресс | `progress_opened`, `progress_details_opened`, `notes_opened`, `note_deleted_from_list`, `report_shared{period}` | `ProgressViewModel.kt`, `AnalyticsViewModel.kt`, `NotesViewModel.kt` |
| Копия данных | `backup_exported{via}`, `backup_imported` | `SettingsViewModel.kt` |
| Напоминания | `reminder_enabled{hour}`, `reminder_shown{kind,days_away}`, `reminder_opened{kind}`/`widget_opened{kind}`, `reminder_snoozed`, `reminder_timeout`, `reminders_planned{count}` (iOS) | `ReminderController.kt`, `ReminderNotifier.kt`, `ReminderReceiver.kt`, `MainActivity.kt`, `IosReminderPlanner.kt` |
| Загрузки | `download_started{kind,size_mb_bucket}`, `download_finished{result}`, `downloads_deleted` | `DownloadsManager.kt`, `IosDownloadsManager.kt` |
| Прочее | `whats_new_shown`, `whats_new_action{action}`, `translation_offer_answer{answer}` | `WhatsNewViewModel.kt`, `ReaderScreen.kt` / `ReaderScreen.swift` |

Всего в активном коде ≈45 имён событий. **Мёртвые или устаревшие** (`commonMain/.../presentation/*`, остаток старого интерфейса; `IOS_PRO_PLAN.md` §10.5 уже велит их убрать): `home_*` (≈15: `home_quran_refresh_started|success|failed`, `home_cloud_*`, `home_surah_*`, `home_filter_changed`, `home_focus_session_completed`, `home_bulk_status_changed` …), `surah_*` (5), `stats_report_window_changed`, `settings_reading_size_changed`, а также `onboarding_completed` с `step=language|font|goals` из старого `App.kt`. Часть из них (загрузка Корана `home_quran_refresh_*`, `surah_translations_loaded`) **может стрелять и сейчас**: старый `HomeViewModel` остаётся в Koin и внедряется в новые модели. Это нужно проверить логом до удаления.

### 2.3 Согласие и опт-аут (как устроено)

- Хранение: `UiPrefs.analyticsEnabled` (`ui/state/UiPrefs.kt:372-382`), **по умолчанию `true`**. Сеттер сразу вызывает `AppTelemetry.setEnabled`.
- Старт: при запуске Android читает выбор прямо из SharedPreferences (`UiPrefs.readAnalyticsEnabled`), только после этого включает сбор; до этого события ждут в `PendingCalls`.
- Раскрытие и выбор: переключатель на 4-м шаге онбординга (`ReadyStep.kt`: «Анонимная статистика и отчёты о сбоях») и в «Настройки → Конфиденциальность» (`SettingsScreen.kt:605`); отдельный экран `Privacy` (`TrustCopy.kt`).
- Выключение: сбор остановлен, локальные данные SDK очищены, неотправленные отчёты о сбоях удалены.
- Политика (`play_store_assets/privacy-policy-en.md` §1.3, `-ru.md`): подробно описывает Firebase Analytics и Crashlytics, «включено по умолчанию», тумблер, список собираемого (события вроде «какие экраны открыты, технические значения вроде номера суры или языка, но не тексты заметок и поисков»), без рекламного ID. **§10: iOS «не собирает ни аналитики, ни данных о сбоях … переключатель существует только в Android»**.
- iOS: переключателя нет ни в настройках, ни в онбординге; `TrustCopyIos` говорит «ничего не собирается»; `play_store_assets/app_store/review_notes.txt:17` — «no analytics»; `PrivacyInfo.xcprivacy` — `NSPrivacyCollectedDataTypes` пуст.

### 2.4 Дыры (что не покрыто)

| Дыра | Последствие |
|---|---|
| iOS не шлёт ничего | нет данных по половине аудитории (если iOS выйдет) |
| Онбординг на iOS без `screen_view`; на Android — один экран `onboarding` на 4 шага (шаги только событием) | воронка онбординга не видна в отчёте «Страницы и экраны» |
| Листы и диалоги (≈30) не учитываются | не видно, какими функциями пользуются (перевод, тафсир, похожие, переход, вид) |
| Читалка: нет событий открытия по назначению, закрытия, звука, действий с аятом, перехода, перевода, тафсира, слов | неизвестно, читают ли, слушают ли, чем |
| Режим чтения (`ReaderLayout`) не измеряется: ни выбор, ни смена, ни время в режиме | нельзя ответить на вопрос, ради которого затеян выбор режима в онбординге |
| План: нет `plan_saved`/`plan_cleared`; хатм: нет создания, отметки, удаления; тесты: нет `quiz_started`; тренировка: нет `drill_started` | не видно воронку «начал → закончил» |
| `lesson_abandoned` не реализовано (было в плане `UX_PLAN.md`) | нельзя сказать, на каком шаге бросают урок |
| Настройки: только тема, язык, шрифт, стиль карточки; нет звука, чтеца, перевода, таджвида, подсказок, повторов, напоминаний-выключения | неизвестны умолчания, которые стоит менять |
| Нет user properties | нельзя разрезать удержание по режиму чтения, языку, цели, наличию плана |
| Имя вкладки «Урок» = `home` | путаница в отчётах |
| `screen_class` всегда `Compose`; на Android автоматический экран `MainActivity` Firebase пишет дополнительно (автоотчёт экранов не отключён в манифесте) | лишние строки в «Страницах и экранах» |
| Старые `home_*`, `surah_*` | шум и счёт в 500 имён |
| iOS: напоминания — только `reminders_planned`; нет `reminder_opened` из `NotificationRouter`, нет `app_opened` | |

---

## 3. Предлагаемая схема

### 3.1 Принципы

1. **Один источник имён.** Все имена экранов, событий, параметров и user properties — константы в `commonMain` (`common/analytics/AnalyticsNames.kt` или `Analytics.kt`), доступные из Swift через SKIE как `Analytics.shared…`. В коде нет «магических» строк; тест проверяет формат и бюджет (§3.9).
2. **Один путь на каждое событие.** Экран — навигация. Лист — обёртка листа. Настройка — `UiPrefs`. Результат действия — модель (ViewModel), а не Composable/SwiftUI-вид: тогда событие одно на обе платформы.
3. **Минимум имён, максимум пользы**: общие события с параметром из закрытого списка (`ayah_action`, `sheet_opened`, `setting_changed`) вместо 30 отдельных. Параметр — только перечисление, корзина или число суры; **никогда** свободный текст, номер аята, id заметки, время с точностью до минуты.
4. **Состояние человека — user property**, поведение — событие. Платформа, версия приложения, страна, модель, язык устройства Firebase уже добавляет сам.
5. **Событие считается рабочим, если на него есть вопрос** (§8). Нет вопроса — нет события.

### 3.2 Единое место для `screen_view`

Сейчас оно уже единое на Android (`AppNavigation`) и на iOS (`MainTabs`). Предлагается не переписывать, а укрепить:

1. **Имена из общего кода.** Добавить в `commonMain` `fun Dest.analyticsName(): String` — исчерпывающее `when` по запечатанному `Dest` (новый экран без имени не скомпилируется) и `Dest.analyticsParams()` (для читалки: `origin`, `kind=read|check|range`; для мусхафа и тафсира: `origin`, если есть). Android убирает цепочку `hasRoute<...>` (`QuranHifzApp.kt:761`), iOS `Route.screenName` берёт значение из `dest.analyticsName()`. Так имена Android и iOS не разойдутся.
2. **Дедупликация** в `AppTelemetry`/фасаде: тот же `screen_name` подряд не пишется (защита от повторной композиции и от восстановления после убийства процесса).
3. **Явный `screen_class`** = имя экрана в PascalCase (`ReaderScreen`, `LessonScreen`), а не `Compose`.
4. **Отключить автоэкраны Firebase**: Android — `google_analytics_automatic_screen_reporting_enabled=false` в манифесте; iOS — `FirebaseAutomaticScreenReportingEnabled=NO` в `Info.plist` (иначе для SwiftUI появятся события с именем контроллера-обёртки).
5. **Онбординг как экраны шагов.** Для воронки удобнее, чтобы каждый шаг был виден и в «Страницах и экранах». Предлагаю: оставить событие `onboarding_step` (уже есть, продолжит копить историю) и **добавить** `screen_view` с именами `onboarding_language`, `onboarding_preset`, `onboarding_reading_mode` (после появления), `onboarding_known`, `onboarding_ready` из общего `OnboardingViewModel` (одна точка для Android и iOS; на iOS это заодно решает отсутствие `screen_view` в онбординге). Через два релиза `onboarding_step` можно снять как дубль.
6. **Листы — одной обёрткой.** Android: необязательный параметр `analyticsName: String?` у `QhSheet` (`components/Sheets.kt`) и `LaunchedEffect(Unit)`. iOS: модификатор `.trackSheet("name")` (или поле в `qhSheet`) и перевод прямых `.sheet(...)` из списка §1.3 на него. Событие листа — `sheet_opened{sheet}`, **не `screen_view`**: лист не меняет экран, а `screen_view` в Firebase сдвигает «текущий экран» для всех следующих событий.
7. **Диалоги** — отдельно не логируем. Их исход уже виден по событию действия (удалил — `downloads_deleted`, сбросил — `plan_cleared`). Исключение — выбор в `exit_prompt` урока и проверки: `lesson_abandoned` / `check_abandoned`.
8. **Хост-листы поверх всего** (`SimilarSheetHost`, `WhatsNewHost`): учитываются обёрткой листа, экран под ними не меняется.

### 3.3 Имена экранов (snake_case, стабильные)

Правило: имя = роль экрана, не название класса. Сохраняю текущие имена везде, кроме одного.

| Имя | Что | Заметка |
|---|---|---|
| `onboarding_language`, `onboarding_preset`, `onboarding_reading_mode`, `onboarding_known`, `onboarding_ready` | шаги онбординга | `onboarding` оставить как родительский контейнер не нужно; на переходный период можно писать оба |
| `home_quran` (было `quran`), `home_lesson` (было **`home`**), `home_progress` (было `progress`) | вкладки | **единственное переименование**: сейчас `home` означает вкладку «Урок», а не «Home»; единый префикс сортирует их в отчётах рядом. Если 2.x уже в Play, в отчётах будет разрыв на дату релиза: либо принять его, либо оставить `quran`/`progress` как есть и переименовать только `home` → `home_lesson` |
| `reader` | читалка (прокрутка). Параметры `origin`, `kind` | при появлении режима «по аятам» — `reader_ayah_scroll`; режим «книга» — `mushaf` |
| `mushaf` | страницы (книга) | параметр `origin` |
| `lesson` | урок дня | вспомогательные: события `lesson_*` |
| `plan`, `quiz`, `tell_apart`, `khatm`, `hard_drill`, `notes` | как есть | |
| `progress_details` | подробная статистика | |
| `tafsir` | тафсир | параметр `origin` |
| `settings`, `downloads`, `privacy`, `sources` | как есть | |
| `catalog` | debug, не логировать | |

Итого ≈24 имени экранов (без debug-`catalog`). Допустимые значения `origin`: уже существующий `Origin` (`hero|list|recent|today|search|map|player|next`) плюс `reminder`, `onboarding`, `goto`, `mushaf`, `khatm`, `plan`, `notes`, `analytics` — закрытый список.

### 3.4 Листы: `sheet_opened{sheet}`

Закрытый список значений `sheet` (≈20; параметр один, поэтому лишних имён событий нет):

`surah_actions`, `ayah_actions`, `go_to`, `appearance`, `translation_picker`, `reciter_picker`, `tajweed_legend`, `similar`, `listen_old`, `recall_hint`, `recall_grade`, `exit_prompt` (читалка/мусхаф/урок: отдельное значение `lesson_exit`), `report`, `pause_plan`, `add_surah`, `target_date`, `whats_new`, `typography`, `language`, `backup`, `reminder_time`.

Не логируем: подтверждения удаления, баннеры, всплывающие подсказки слов (их считает `feature_used{feature=word_meaning}`).

### 3.5 Ключевые события по экранам (минимум)

Обозначения: **есть** — уже в коде, **новое** — добавить, **убрать** — дубль после запуска `screen_view` с параметрами. «Модель» = в какой ViewModel ставить, чтобы платформы не расходились. Числовые значения — корзины (`bucket`), а не точные числа.

**Общие (не привязаны к экрану)**

| Событие | Параметры | Состояние |
|---|---|---|
| `screen_view` | `screen_name`, `screen_class`, + `origin`/`kind` для читалки, мусхафа, тафсира | есть, расширить |
| `sheet_opened` | `sheet` | новое |
| `setting_changed` | `key` (закрытый список), `setting_value` (`on|off` или значение из списка) | новое, ставится в сеттерах `UiPrefs` (общий код, оба платформы): `haptics, reduce_motion, keep_screen_on, translation, highlight_ayah, autoplay, tajweed, word_meanings, similar_marks, tafsir_source, hint_mode, lesson_ayah_repeats, lesson_passage_repeats, lesson_echo, listen_echo, theme_follows_system, reciter, reminder_off`. Не `value` (в GA4 — зарезервирован под выручку) |
| `language_changed`, `theme_mode_changed`, `theme_palette_changed`, `reading_font_changed`, `ayah_card_style_changed`, `app_settings_changed` | как сейчас | есть (только Android; перенести в `UiPrefs`/корневой слой, чтобы шли и с iOS) |
| `feature_used` | `feature` (`copy_ayah|share_ayah|tafsir_open|word_meaning|similar_open|goto|translation_search`) | новое, для мелких функций без собственных событий |
| `non_fatal_error` | `context`, `type` | есть |
| `app_opened`, `telemetry_initialized` | — | `app_opened` оставить (на iOS добавить); `telemetry_initialized` убрать после проверки в DebugView |
| `analytics_consent_changed` | `to=on` | новое, **только при включении** (при выключении уже ничего не уходит) |

**Онбординг** (`onboarding_*`, модель `OnboardingViewModel`)

| Событие | Параметры | Состояние |
|---|---|---|
| `onboarding_step` | `step` (`language|preset|reading_mode|known|ready`), `step_index`, `direction` (`forward|back`) | есть, расширить |
| `onboarding_choice` | `step`, `choice` (язык `ru|tg|uz|en|tr`; пресет `juz_amma|juz_tabarak|from_start|custom|read_only`) | новое (только язык и пресет: пресет уже есть в `completed`, но не виден для ушедших раньше) |
| `onboarding_completed` | `goal, preset, pace, known, reminder, action` + `reading_mode`, `lang` | есть, расширить |
| `onboarding_finish_failed` | — | уже как `non_fatal_error` |

Режим чтения — отдельно в §3.8.

**Вкладка «Коран»** (`home_quran`)

| Событие | Параметры | Состояние |
|---|---|---|
| `quran_search_used` | `scope=surah`, `has_results` (`yes|no`) — текст запроса не передаётся (ключ `query` всё равно вырезается воротами) | новое, раз за посещение |
| `quran_filter_changed` | `filter` | новое, опционально |
| `surah_status_set` | `status`, `via=sheet|reader|bulk` | новое (модель `HomeUiViewModel.applyStatus`) |
| `plan_resumed_early` | — | есть |

**Вкладка «Урок»** (`home_lesson`)

| Событие | Параметры | Состояние |
|---|---|---|
| `lesson_card_tap` | `state` (`start|continue|done|returning|no_plan|paused`) | новое |
| `sheet_opened{sheet=listen_old}` | — | через обёртку |

**Урок** (`lesson`)

| Событие | Параметры | Состояние |
|---|---|---|
| `lesson_started`, `lesson_block_done{block}`, `lesson_completed{minutes_bucket,minutes}` | как сейчас | есть |
| `lesson_abandoned` | `step` (`new|recent|old|recall|summary`) | **новое** (по выбору «Уйти» в `ExitSheet`) |
| `welcome_back_shown`, `welcome_back_choice` | как сейчас | есть |
| `reminder_ask_shown`, `reminder_ask_answer` | как сейчас | есть |
| `check_started` / `check_completed{grade}` / `check_abandoned` | `from=lesson|reader|mushaf` (+ `grade`) | `check_completed` есть; `started` и `abandoned` новые (одни и те же модели `HifzViewModel`, `MushafViewModel`) |

**Читалка и мусхаф** (`reader`, `mushaf`)

| Событие | Параметры | Состояние |
|---|---|---|
| `reader_closed` | `reading_mode` (`scroll|book|ayah_scroll`), `duration_bucket`, `ayahs_bucket`, `played_audio` (`yes|no`) | новое (модели `ReaderViewModel`, `MushafViewModel`; одно событие на выход) |
| `ayah_action` | `action` (`listen_from_here|repeat|check_from_here|mark_known|forget|note_saved|copy|share|tafsir|similar`), `from` (`reader|mushaf`) | новое (по `onXxx` листа аята; без номера аята и без текста заметки) |
| `reader_goto` | `kind` (`surah|ayah|juz|page`) | новое |
| `audio_play_started` | `source` (`reader|mushaf|lesson|listen_old|quran_tab|khatm|miniplayer`) | новое (`PlaybackController`/модели) |
| `audio_option_changed` | `option` (`repeat_mode|repeat_count|speed|sleep_timer|auto_advance|pause|echo`), `setting_value` | новое |
| `translation_offer_answer{answer}` | — | есть (и на iOS) |
| `check_*` | см. урок | |

**План, хатм, тесты, тренировка**

| Событие | Параметры | Состояние |
|---|---|---|
| `plan_saved` | `scope`, `per_day`, `pace_mode`, `is_new` (`yes|no`) | новое (`PlanViewModel.save`) |
| `plan_cleared` | — | новое |
| `plan_paused{days}`, `plan_resumed_early` | — | есть |
| `khatm_created` | `days_bucket` или `mode` | новое |
| `khatm_progress_marked` | `via` (`portion|up_to`) | новое |
| `khatm_deleted` | — | новое |
| `ramadan_juz_listen{juz}` | — | есть |
| `quiz_started` | `mode` (`check|tell_apart`) | новое (`QuizViewModel.begin`) |
| `quiz_completed{known,types}` | — | есть |
| `drill_started` | `count_bucket` | новое |
| `drill_completed{count_bucket}` | — | есть |

**Прогресс и заметки**

| Событие | Параметры | Состояние |
|---|---|---|
| `report_shared{period}` | — | есть (открытие листа видно через `sheet_opened{sheet=report}`) |
| `progress_opened`, `progress_details_opened`, `notes_opened` | — | **убрать** после запуска `screen_view` (дубль) |
| `note_deleted_from_list` | — | есть |

**Настройки и данные**

| Событие | Параметры | Состояние |
|---|---|---|
| `setting_changed` | см. выше | новое |
| `reminder_enabled{hour}` | — | есть; добавить `setting_changed{key=reminder_off}` для выключения |
| `backup_exported{via}`, `backup_imported` | — | есть |
| `download_started`, `download_finished`, `downloads_deleted` | — | есть (обе платформы) |
| `rate_app_tapped` | — | новое (строка «Оценить»), `review_prompt_requested` есть |
| `tips_reset` | — | опционально |

**Вне экранов**: `reminder_shown/opened/snoozed/timeout`, `widget_opened`, `app_update_offered` — есть; на iOS добавить `reminder_opened`/`widget_opened` из `NotificationRouter` (`iosApp/iosApp/Services/NotificationRouter.swift`).

**Зарезервировано под Hifz+ (не делать сейчас)**: `hp_paywall_shown{source}`, `hp_paywall_dismissed{source}`, `hp_locked_feature_tap{feature}`, `hp_free_limit_reached{feature}`, `hp_plan_selected{package}`, `hp_purchase_completed{package}`, `hp_purchase_failed{reason}`, `hp_restore{result}`, `voice_session{...}`, `voice_permission{result}` (имена из `MONETIZATION.md` §6 и `IOS_PRO_PLAN.md`). Новые user properties `tier`. Выручку не логируем (RevenueCat).

Итого после изменений ≈ 45 существующих − 4 убранных + ≈28 новых = **≈70 имён событий** (бюджет Firebase 500).

### 3.6 Общие параметры

Отдельных «общих параметров на каждом событии» **не вводим**, потому что:

- `platform`, `app_version`, `app_build`, модель, ОС, страна, язык устройства — **встроенные измерения Firebase**;
- `firebase_screen` и `firebase_screen_class` Firebase сам добавляет на каждое следующее событие после `screen_view` — это и есть «на каком экране это произошло», без своих параметров;
- «режим чтения», «язык приложения», «цель» — **user properties** (§3.7): они прикрепляются к каждому событию автоматически, а параметр на каждом событии съел бы лимит в 25 и память.

Своих повторяющихся параметров только три, и называть их надо одинаково везде, чтобы зарегистрировать как одно пользовательское измерение: `source`/`origin` (откуда пришли), `kind` (вид), `setting_value`. Нельзя называть параметры `value`, `currency`, `items`, `level`, `score`, `method`, `content_type`, `item_id`, `search_term`, `title`, `text`, `query` (последние три ещё и вырезаются воротами).

### 3.7 User properties

Нужен новый метод `AppTelemetry.setUserProperty(name, value)` (в `TelemetryGate`: тоже за воротами и с очисткой имён: имя ≤24 символа, значение ≤36). Ставятся при старте из сохранённых настроек и при каждом изменении. Лимит Firebase — 25; предлагается 11:

| Property | Значения | Когда обновляется |
|---|---|---|
| `app_lang` | `ru|tg|uz|en|tr` | старт, смена языка |
| `reader_mode` | `book|scroll|ayah_scroll` | старт, смена режима (§3.8) |
| `goal` | `memorize|read|none` | конец онбординга |
| `onb_state` | `none|in_progress|done|existing_user` | старт, шаги онбординга |
| `plan_state` | `none|active|paused|done` | старт, `plan_saved/cleared/paused` |
| `plan_pace` | `1`…`10` | сохранение плана |
| `reminder` | `on|off` | настройки |
| `reciter` | id чтеца | смена чтеца |
| `theme` | `light|dark|system` | смена темы |
| `lessons_done` | корзина `0|1-3|4-9|10-29|30+` | `lesson_completed` |
| `tier` | `free|plus` | заготовка под Hifz+ |

Все значения — из закрытых перечислений; никаких идентификаторов и имён. Не использовать зарезервированные имена Firebase (`first_open_time`, `last_deep_link_referrer`, `user_id` и т. п.). Выключение сбора очищает свойства вместе с `resetAnalyticsData()`.

### 3.8 Режим чтения: что измерять

Сегодня два режима (`UiPrefs.readerLayout`: `LIST` и `MUSHAF`), будущий выбор в онбординге добавит третий. Единые аналитические имена, не зависящие от имён enum (чтобы переименование в коде не ломало отчёты):

| Режим | Что это | Сейчас | Экран |
|---|---|---|---|
| `scroll` | вертикальная прокрутка, список аятов | `ReaderLayout.LIST` | `reader` |
| `book` | страницы мусхафа, листание как в книге | `ReaderLayout.MUSHAF` | `mushaf` |
| `ayah_scroll` | «скролл по аятам» (аят на экран, как в Scroll to Quran) | будущий | `reader_ayah_scroll` |

Нужны `ReaderLayout.analyticsName` (в `commonMain`) и расширение под третий режим.

События:

| Событие | Параметры | Когда | Для чего |
|---|---|---|---|
| `reading_mode_shown` | `context` (`onboarding|onboarding_read|settings`), `default` (предвыбранный режим или `none`) | показан шаг/раздел | знаменатель воронки |
| `reading_mode_preview` | `mode` | пользователь открыл предпросмотр режима (если он будет в дизайне) | кто «примерял» несколько |
| `reading_mode_set` | `mode`, `from` (прежний режим или `none`), `source` (`onboarding|onboarding_read|settings|reader_toggle|mushaf_toggle|backup_import`), `default`, `changed` (`yes|no`: отличается ли выбор от предвыбранного) | **явный** выбор или смена; ставится в `UiPrefs.setReaderLayout(value, source)` (общий код: сейчас сеттер зовут из `ReaderScreen.kt:211`, `MushafScreen.kt:357`, `SettingsViewModel`, `TransferSettings` — всем нужно передавать `source`) | что выбирают, как часто меняют, откуда |
| `reader_closed` | `reading_mode`, `duration_bucket`, `ayahs_bucket`, `played_audio` | выход из читалки/мусхафа | реальное использование режима, а не заявленное |
| (свойство) `reader_mode` | см. выше | старт и каждая смена | разрез удержания, прохождения уроков и т. д. по режиму |

Замечания по методике:

1. **Предвыбор искажает результат.** Если один режим выбран заранее, большинство нажмёт «Далее». Фиксируем `default` и `changed`; на экране выбора лучше не предвыбирать (или показывать порядок карточек случайно и записывать `order` в `reading_mode_shown`).
2. **Ветка «Просто читать и слушать»** (ссылка на шаге пресета) — именно та аудитория, которой режим важнее всего. Выбор режима должен быть и на ней (`context=onboarding_read`), иначе мы измерим только заучивающих.
3. **Смена режима** — это `reading_mode_set` с `from != none` и `source != onboarding`. Для «меняют ли в первую неделю» добавить корзину `day_bucket` (`d0|d1-3|d4-7|d8-30|d30+`) по сохранённой дате первого запуска (одно новое поле в `UiPrefs`; без неё делается в BigQuery по `first_open_time`).
4. **Существующие пользователи** получат `reader_mode` при следующем запуске; событие `reading_mode_set` у них не придёт, пока они не сменят режим (это нормально: свойство даёт их распределение).

### 3.9 Воронка онбординга

Шаги сейчас: язык → пресет → известное → готово (+ ссылка «просто читать и слушать» на шаге пресета). Будущий порядок: язык → пресет → **режим чтения** → известное → готово.

Воронка GA4 (Исследование → Воронка, открытая):

1. `first_open` (автоматическое)
2. `onboarding_step` `step=language`
3. `onboarding_step` `step=preset`
4. `onboarding_step` `step=reading_mode`
5. `onboarding_step` `step=known` (только ветка «учить»)
6. `onboarding_step` `step=ready`
7. `onboarding_completed` (разрез по `goal`, `preset`, `action`, `reading_mode`)
8. `lesson_started` в тот же день
9. `lesson_completed` в тот же день
10. возврат на 2-й день и 7-й (удержание по когортам; разрез по `reader_mode`, `app_lang`, `goal`)

Отваливающиеся места: между 2 и 7 (шаг, на котором бросили) и между 7 и 9 (человек прошёл онбординг и не начал урок). `direction=back` показывает шаги, где путаются. Дополнительно: разрез `onboarding_completed.action` (`lesson|later|reader`) говорит, сколько ушло «просто читать» (для них воронка урока не нужна: для ветки `goal=read` отдельная воронка «читалка открыта → `reader_closed` с ненулевой длительностью»).

Замечание: переключатель аналитики стоит на **последнем** шаге (`ReadyStep`), поэтому события первых трёх шагов уходят до того, как человек увидел выбор. Это согласуется с текущей политикой («включено по умолчанию»), но не с правилом «сначала согласие» (§5). Одно следствие для данных: те, кто выключил аналитику на шаге «готово», остаются в данных первых шагов, но не в `onboarding_completed`.

### 3.10 Код как каталог и тесты

- `common/analytics/AnalyticsNames.kt` (`commonMain`): `object Screens`, `object Events`, `object Params`, `object UserProps`, перечисления с `analyticsName` (как уже сделано для `ReportPeriod`, `GoalChoice`, `DownloadKind`), а поверх — тонкий фасад `Analytics.logSheet(...)`, `Analytics.settingChanged(...)`, чтобы вызывающий код не собирал `Map` вручную и не мог передать `title`/`query`.
- `AnalyticsCatalogTest` (`commonTest` / `androidUnitTest`): все имена соответствуют `^[a-z][a-z0-9_]{0,39}$`; user property ≤24 символов; нет зарезервированных префиксов (`firebase_`, `google_`, `ga_`) и имён (`value`, `currency`…); число событий ≤ бюджета (напр. 120); у каждого `Dest` есть `analyticsName` (гарантирует исчерпывающий `when`); никакой параметр не пересекается с `FreeTextTelemetryKeys`.
- Фейковый приёмник (как уже в `TelemetryGateTest`) для проверки, что `setUserProperty` и `logScreen` не пропускают данных при выключенном согласии.

---

## 4. Ограничения Firebase Analytics и как мы в них укладываемся

| Лимит | Значение | Наш расклад |
|---|---|---|
| Различных имён событий на приложение | 500 | ≈70 (после уборки старых ≈25) |
| Имя события / параметра | ≤40 символов, `[A-Za-z][A-Za-z0-9_]*`, префиксы `firebase_`, `google_`, `ga_` зарезервированы | `normalizeTelemetryName` уже режет до 40 и чистит; плюс тест каталога |
| Параметров на событие | ≤25 | у самых широких (`onboarding_completed`) ≈8 |
| Значение параметра | ≤100 символов | значения короткие, из перечислений |
| User properties | ≤25 на проект; имя ≤24, значение ≤36 | 11 |
| Пользовательские измерения GA4 (для отчётов по параметрам) | 50 на событие + 25 на пользователя (стандартный уровень) | параметры повторно используют имена (`source`, `kind`, `step`, `setting_value`…) ≈ 25 измерений на событие + 11 на пользователя. **Измерение работает только с момента регистрации, историю не восстанавливает** — зарегистрировать до выхода сборки |
| Все параметры — строки | числа нельзя суммировать | поэтому корзины (`*_bucket`); если понадобится среднее — расширить API числовыми параметрами |
| Высокая кардинальность | >500 значений в день на измерение сворачивается в `(other)` | не отправляем номера аятов и идентификаторы; номер суры/джуза — допустим |
| Хранение детальных данных | по умолчанию 2 месяца для исследований | в Admin → Data retention поставить 14 месяцев |
| Задержка | Realtime/DebugView — секунды-минуты; обычные отчёты — до 24-48 ч | не паниковать, что «пусто» в первый день |
| Реальный объём | до 500 событий на сессию без ограничения числа, но события из очереди могут схлопываться | не вставлять события в цикл прокрутки (`onVisibleAyah` и т. п.) |

---

## 5. Приватность и согласие: что менять

Что хорошо и менять **не нужно** (Android):

- сбор по умолчанию выключен в манифесте и включается кодом только после чтения выбора; выключение очищает данные SDK; рекламный ID и персонализация отключены; в политике §1.3 (RU и EN) описаны Firebase, события, крэши, установочный идентификатор, примерное место по IP, выключатель.
- Ворота не пропускают ключи со свободным текстом (`note`, `text`, `title`, `query`, `search`, `message`, …) и режут значения до 100 символов. Это даёт страховку, но **нельзя на неё полагаться**: новые параметры придумываем из закрытых списков.

Правила для новых событий (записать в код-ревью):

1. Никаких заметок, поисковых запросов, имён, e-mail, id устройства, точного времени, номеров аятов, названий файлов, текстов ошибок (`logError` уже не передаёт `message`).
2. Числа только корзинами, где возможно. Номер суры/джуза допустим только как общая статистика контента (`content_opened`, опционально, см. §9, вопрос 5): само приложение религиозное, и связь «человек + что читает» — чувствительная область; Firebase-идентификатор установки не связан с личностью, но политика должна оставаться правдивой.
3. User properties — только перечисления из §3.7.
4. Новое: `analytics_consent_changed{to=on}` пишется только при включении; факт выключения аналитикой не измерить, и это нормально (оценка по разнице Play Console и Firebase).

Что **нужно** менять:

| Что | Где | Когда |
|---|---|---|
| iOS: политика §10 («не собирает ни аналитики, ни сбоев; переключатель только в Android») | `play_store_assets/privacy-policy-en.md`, `-ru.md`, страницы на `gh-pages` (`make_policy_pages.py`) | **в том же релизе, где iOS получит Firebase** |
| iOS: `TrustCopyIos` («Ничего не собирается», 5 языков) | `composeApp/src/commonMain/.../ui/i18n/TrustCopyIos.kt`, тест `TrustCopyIosTest` | то же |
| iOS: `review_notes.txt` («no analytics»), метка «Конфиденциальность приложения» в App Store Connect, `PrivacyInfo.xcprivacy` (`NSPrivacyCollectedDataTypes`: «Взаимодействие с продуктом», «Данные о сбоях», «Другие диагностические данные», цель «Аналитика», не связано с личностью, без слежки) | `play_store_assets/app_store/review_notes.txt`, ASC, `iosApp/iosApp/PrivacyInfo.xcprivacy` | то же; **не раньше окончания проверки 2.0.0** |
| iOS: переключатель согласия | в настройках и на шаге «Готово» онбординга (в Kotlin-копирайте уже есть `trust.analyticsTitle`/`analyticsDescription`) | в том же релизе |
| iOS-SDK без IDFA: подключать продукт `FirebaseAnalytics` **без** `IdentitySupport`/AdSupport; в `Info.plist`: `FIREBASE_ANALYTICS_COLLECTION_ENABLED=NO` (включает код после чтения выбора, как на Android), `GOOGLE_ANALYTICS_DEFAULT_ALLOW_AD_PERSONALIZATION_SIGNALS=NO` | `iosApp/iosApp/Info.plist`, SPM | то же |
| Текст политики §1.3 и `TrustCopy`: добавить «настройки приложения (язык, режим чтения) как свойства устройства-установки»; указать срок хранения Google (если в консоли поставите 14 месяцев — так и написать) | политика, `TrustCopy.kt` | вместе с PR1 |
| Data safety (Play) — тип «Взаимодействие с приложением» и «Идентификаторы» уже отмечены; пересмотреть только вопрос про «Приблизительное местоположение» (он помечен «решить владельцу») | `play_store_assets/data-safety.md` | по желанию |
| Консоль GA4: выключить Google signals, поставить срок хранения, при необходимости фильтр «Developer traffic» | Firebase/GA4 Admin | перед первым дашбордом |
| Решение владельца: **включено по умолчанию или явное согласие** для ЕЭЗ/Великобритании. Сейчас: включено, раскрытие на 4-м шаге; для ЕЭЗ (ePrivacy/GDPR) это спорно, потому что идентификатор установки пишется до выбора. Варианты: (а) оставить; (б) для региона ЕЭЗ/UK по региону системы показывать согласие в начале онбординга и стартовать с «выкл»; (в) везде явное согласие в начале (воронка онбординга тогда видна только по согласившимся) | `PRODUCT_PLAN.md` §решение 5 | до расширения аудитории в ЕС |
| Если среди целевой аудитории есть дети (медресе): проверить раздел «Целевая аудитория» в Play Console и политику Families | Play Console | владельцу |

Чего **не нужно** делать: подключать рекламные идентификаторы, Google signals, рекламные отчёты, передавать данные в Remote Config/AB без согласия.

---

## 6. Как это сделать технически (кратко)

- `AppTelemetry` (expect) получает: `setUserProperty(name: String, value: String?)`; остальное прежнее. `TelemetrySink` получает `setUserProperty`. Ворота пропускают его только при включённом согласии и очищают имя/значение.
- Android: `FirebaseAnalytics.setUserProperty`; Logcat-приёмник печатает `userprop name=value`.
- iOS: `AppTelemetry.ios.kt` делегирует **интерфейсу-мосту** `IosTelemetryBackend` (в `commonMain`/`iosMain`, по образцу `IosPlatformHooks` и `IosServices.hooks` из `Services/SwiftPlatformHooks.swift`); Swift-реализация вызывает `Analytics.logEvent`, `setUserProperty`, `setAnalyticsCollectionEnabled`; регистрируется в `ServicesBootstrap.swift` до первого события; очередь `PendingCalls` (она общая) нужна и на iOS. Выбор согласия читается из `UiPrefs` (на iOS это `NSUserDefaults`). Пакеты Firebase — через SPM, `project.pbxproj` правит только один исполнитель (правило `IOS_PRO_PLAN.md`). Crashlytics на iOS — отдельным шагом (нужен скрипт загрузки dSYM); для воронки он не обязателен.
- Копия `GoogleService-Info.plist` уже есть, но **выпущена для iOS-приложения с выключенной аналитикой** (`IS_ANALYTICS_ENABLED=false`): владельцу нужно включить Analytics для iOS-приложения в консоли и перескачать файл (это учётные данные: я их не трогаю и не вношу). Файл сейчас в git; решить, оставлять ли.

---

## 7. Этапы и объём

Размеры: S = до полудня, M = 1-2 дня, L = 3 дня и больше. Каждый этап — отдельный PR с тестами; порядок важен.

| # | Этап | Что входит | Размер | Зависимости |
|---|---|---|---|---|
| 0 | Решения владельца и консоль | решения §9; в консоли GA4: срок хранения, Google signals выкл., подписка на DebugView; **регистрация пользовательских измерений заранее** (список в §3.5/§3.7) | S | — |
| 1 | Фундамент (Android + общий код) | `AnalyticsNames`, фасад, `setUserProperty` в `AppTelemetry`/ворота/приёмники, `Dest.analyticsName()` + `analyticsParams()` и перевод `AppNavigation` и iOS `Route.screenName`, дедупликация, `screen_class`, отключение автоэкранов в манифесте, переименование вкладок, `AnalyticsCatalogTest`, синхронизация user properties на старте | M | 0 |
| 2 | Листы и настройки | `analyticsName` у `QhSheet` (+ `sheet_opened`), `setting_changed` и `reading_mode_set`/`reader_mode` в `UiPrefs` (передача `source`), перенос `language_changed`/`theme_*` из корня в общий слой | M | 1 |
| 3 | Покрытие экранов Android | `lesson_abandoned`, `check_started/abandoned`, `plan_saved/cleared`, `quiz_started`, `drill_started`, `khatm_*`, `ayah_action`, `reader_goto`, `audio_play_started`, `audio_option_changed`, `reader_closed`, `lesson_card_tap`, `surah_status_set`, `quran_search_used`, `rate_app_tapped`, `analytics_consent_changed`; `onboarding_step` расширить; шаги онбординга как `screen_view` | L (≈2-3 дня) | 1, 2 |
| 4 | Уборка | удалить мёртвые `home_*`, `surah_*`, `stats_*`, `settings_reading_size_changed`, старый `App.kt`/`presentation/*` события; снять `progress_opened`, `progress_details_opened`, `notes_opened`, `telemetry_initialized` после проверки в DebugView; Проверить логом, что `home_quran_refresh_*` не нужны | S | 3 |
| 5 | Режим чтения при онбординге | `reading_mode_shown/preview/set` на новом шаге (когда будет сделан экран), `onboarding_choice`, `reader_ayah_scroll` в именах экранов; ветка «просто читать» | S (поверх самой фичи) | 1-3, дизайн шага |
| 6 | iOS | после одобрения 2.0.0: Firebase через SPM, мост `IosTelemetryBackend`, Info.plist-ключи, переключатель согласия (настройки и онбординг), `screen_view` онбординга, `.trackSheet` для листов §1.3, `reminder_opened`/`widget_opened`/`app_opened`, проверка на симуляторе; Crashlytics — отдельно | L (≈3-4 дня) | 1-3; решение 14 (`IOS_PRO_PLAN.md`) |
| 7 | Документы | политика (EN/RU, `gh-pages`), `TrustCopyIos`, `review_notes.txt`, `data-safety.md`, `PrivacyInfo.xcprivacy`, метка App Store | S-M | вместе с 6 |
| 8 | Отчёты и дашборд | ключевые события (`onboarding_completed`, `lesson_completed`, `reading_mode_set`), 3 исследования GA4 (воронка, удержание, путь), коллекция отчётов, при желании Looker Studio и экспорт в BigQuery | M | данные за 1-2 недели |

Что можно сделать **первым и независимо**: этап 1 + `reading_mode_set`/`reader_mode` (этап 2) — тогда по новой версии Android через 1-2 недели уже есть первое распределение режимов у реальных пользователей, ещё до экрана выбора. iOS и политику вести отдельной веткой после одобрения.

Риски: (1) переименование экранов даёт разрыв в истории; (2) регистрация измерений поздно потеряет данные; (3) iOS-Firebase и метка конфиденциальности должны выйти одним релизом; (4) слишком много событий — шум, держимся списка; (5) `lesson_abandoned` и `reader_closed` требуют аккуратной работы со временем жизни ViewModel (событие один раз, при выходе, не при повороте).

---

## 8. Как проверять (DebugView)

**Особенность проекта**: в debug-сборке Android Firebase **нарочно выключен** (манифест `analyticsDeactivated=true` в `build.gradle.kts`, приёмник — Logcat), чтобы не засорять продакшен-проект. Поэтому DebugView не покажет события debug-сборки. Варианты:

- **Быстрая проверка без Firebase (каждый день):** `adb logcat -s AppTelemetry` на debug-сборке: видны уже очищенные воротами имена и параметры, `screen ...`, `event ...`, `userprop ...` (после этапа 1).
- **DebugView — вариант А (рекомендуемый):** завести в консоли отдельное приложение Android (например, `tj.app.quran_todo.debug`) в этом же проекте или в отдельном dev-проекте, положить его `google-services.json` в `composeApp/src/debug/`, дать debug-сборке `applicationIdSuffix=".debug"` и снять `analyticsDeactivated` только там. Данные не смешиваются с продакшеном. (Действие владельца: создание приложения в консоли; ключи и файлы я не создаю.)
- **Вариант Б (разовая проверка):** release-подобная сборка (`./gradlew :composeApp:assembleRelease`, подпись из `local.properties` `release.*`) на эмуляторе: она шлёт в продакшен-проект. По документации GA4 события отладочных устройств попадают и в обычные отчёты, если не включён фильтр «Developer traffic» (Admin → Data filters) — проверить при настройке.

Android, после установки подходящей сборки (согласие должно быть включено):

```text
adb shell setprop debug.firebase.analytics.app tj.app.quran_todo          # для варианта А — tj.app.quran_todo.debug
adb shell setprop log.tag.FA VERBOSE
adb shell setprop log.tag.FA-SVC VERBOSE
adb logcat -v time -s FA FA-SVC                                           # события в логе
# выключить режим:
adb shell setprop debug.firebase.analytics.app .none.
```

Затем Firebase Console → Analytics → DebugView, выбрать устройство.

iOS (после этапа 6): Xcode → Product → Scheme → Edit Scheme → Run → Arguments Passed On Launch: `-FIRAnalyticsDebugEnabled` (и `-FIRDebugEnabled` для подробного лога в консоли Xcode; в консоли фильтр `[FirebaseAnalytics]`). Выключить: `-FIRAnalyticsDebugDisabled`. Работает на симуляторе (соблюдать лимит «не более 2 симуляторов», агент убирает свои симуляторы).

Что проверять по списку (чек-лист этапа):

1. После очистки данных: `first_open` → `screen_view onboarding_language` → … → `onboarding_completed`; значения `step_index`, `direction` корректны при «назад».
2. Каждый экран из §1.1 даёт ровно один `screen_view` с нужным `screen_name` (вкладки, читалка с `origin`, переключение «Текст ↔ Страницы»); `screen_class` не `Compose`; нет события `MainActivity`.
3. Каждый лист из §3.4 даёт один `sheet_opened`.
4. Переключатель аналитики выключен: в DebugView тишина; включён: события идут, `analytics_consent_changed` пишется один раз.
5. `user properties`: `reader_mode`, `app_lang` и т. д. видны в DebugView у пользователя и меняются при смене настроек.
6. В событиях нет `title`/`text`/`query`/номера аята; значения ≤100 символов.
7. Расхождение Android/iOS: те же имена и значения для тех же действий.

---

## 9. Вопросы владельца (какие ответы даст аналитика) и открытые решения

### 9.1 На что должен отвечать дашборд

| Вопрос | Событие / измерение |
|---|---|
| Сколько новых пользователей доходит от установки до первого урока, и где отваливаются? | воронка §3.9 |
| Какой режим чтения выбирают при онбординге; меняют ли его и когда? | `reading_mode_set` (`source`, `changed`), `reader_mode` |
| Какой режим реально используют (время, длина сессии)? | `reader_closed` по `reading_mode` |
| Читающие по режиму лучше возвращаются на 2-й и 7-й день? | удержание с разрезом `reader_mode` |
| Заканчивают ли урок; на каком шаге бросают? | `lesson_started/completed/abandoned{step}` |
| Какие функции вообще используются (перевод, тафсир, звук, похожие, мусхаф, заметки, тесты, тренировка, хатм)? | `sheet_opened`, `ayah_action`, `feature_used`, `quiz_started`, `drill_started`, `khatm_created`, `audio_play_started` |
| Создают ли план; какой темп выбирают; ставят ли на паузу? | `plan_saved`, `plan_paused`, `plan_pace` |
| Работают ли напоминания: сколько включили, сколько открывают? | `reminder_ask_*`, `reminder_enabled`, `reminder_shown/opened`, `widget_opened` |
| Какие настройки меняют чаще всего (значит, умолчание неудачное)? | `setting_changed{key}` |
| Какие языки интерфейса, какие чтецы и переводы популярны? | `app_lang`, `reciter`, `translation_offer_answer`, `setting_changed` |
| Где ошибки и сбои? | `non_fatal_error{context}`, Crashlytics |
| Есть ли «живой» ежедневный пользователь (DAU/WAU/MAU) и удержание? | стандартные отчёты GA4 |
| (Позже) Кто видит пейвол и покупает? | `hp_*`, дашборд RevenueCat |

### 9.2 Решения, которые нужны от владельца

1. **Переименование вкладок** (`home_*`) и принять разрыв в истории, или переименовать только `home`.
2. **Согласие**: оставить «включено по умолчанию» (как сейчас) или для ЕЭЗ/UK стартовать с «выкл» (§5).
3. **iOS-телеметрия в 2.1** (решение 14 в `IOS_PRO_PLAN.md`): да/нет; если да — владелец включает Analytics для iOS-приложения в Firebase и перескачивает файл (я ключей не вношу).
4. **Отладочное приложение в Firebase** (вариант А в §8) или разовые проверки (вариант Б).
5. **`content_opened{type,id}`** (какие суры, джузы и страницы читают): полезно для контента, но «человек + что читает» чувствительно для религиозного приложения. По умолчанию не добавляю; если хотите — только суммарно (номер суры, без дат и последовательностей).
6. **Предвыбор режима чтения** на шаге онбординга: без предвыбора (чище для измерения) или с предвыбором (меньше трения).
7. **Срок хранения в GA4** (рекомендую 14 месяцев) и экспорт в BigQuery (нужен, если захотите считать «меняют ли режим в первую неделю» точнее, чем GA4-отчёты).
8. **Числовые параметры** в API (`Long`/`Double`) или остаёмся на корзинах (я рекомендую корзины, это дешевле и приватнее).
