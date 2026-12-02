# Этап 4 — первый запуск и редакторы (архитектура)

> 28.11.2026. План архитектора этапа 4 [плана 3](PERSONAL_APP_PLAN_3.md) (§1 цели, §2.3 пять мест, §2.4 библиотека карточек, §6 первый запуск, движения №7 и №8) плюс отложенное (шаговик минут «Учить», карточки «Мои суры» и «Слушать») и хвост этапа 2. Формат как у [PHASE_3_PLAN](PHASE_3_PLAN.md). Правила: [UX26_DESIGN_RULES](UX26_DESIGN_RULES.md), отклик — [PHASE_0_MOTION](PHASE_0_MOTION.md) §1.
>
> Ограничения владельца: никаких звёзд; нигде нет «бесплатно, без рекламы» / "free, no ads"; текст переводов QuranEnc не меняется ни на символ (обрезка только `lineLimit`); iOS 18+, Android minSdk 26; вкладки Сегодня / Коран / Настройки; 5 языков ru/en/tg/uz/tr.

## Что уже есть (сверено с f1e66a8)

- Шаг 1 первого запуска (язык + размер на живом аяте 1:2 с переводом) — готов на обеих платформах.
- Движения №7 (покачивание в «Изменить») и №8 (перетаскивание) — есть; доводим отклик.
- Режим «Изменить», «+ Добавить карточку», меню долгого нажатия, пустой экран, «Мои цели и экран», «Вкладки» — есть (этап 2).
- **Нет:** шаги «Цели», «Мера на день», «Ваш экран готов»; путь каждой цели; шаговик минут; «Мои суры», «Слушать»; «Вернуть как было»; общий HomeModel на iOS; текст «Аята дня»; содержание «Повторения»; TipKit на iOS.

## 0. Решения по умолчанию

1. Шаг 1 не меняется.
2. Путь первого запуска: `Language → Goals → Measures → [Known] → Ready`. `Known` (существующий шаг) — только при цели «Учить». 4 или 5 делений.
3. «Goals»: три карточки, можно несколько, сначала ничего не выбрано, «Далее» выключена без цели. Значки `book`, `text.quote`, `graduationcap` (без `sparkles`/`AutoAwesome`).
4. «Measures»: строка на выбранную цель — «Читать: N стр.», «Смысл: N аятов», «Учить: N мин»; под «Учить» меню «Что учить» (Джуз Амма по умолчанию / Табарак / С начала / Свои суры → существующий выбор сур). `PresetStep` удаляется; ссылка «Только читать» уходит.
5. Шкалы `GoalMeasure.steps`: страницы 1..10, 12, 15, 20; аяты 1..10, 15, 20, 25, 30, 40, 50; минуты 3..10, 12, 15, 20, 25, 30. Умолчания 2 / 5 / 6.
6. Минуты → новых аятов в день: `MemorizePace.perDayFor(minutes)` бинарным поиском через `hifz.estimateMinutes(…, isNew = true)`, 1..`DAILY_NEW_MAX`. Подпись «≈ N новых аятов в день». На «Сегодня» шаговик меняет `dailyNewAyahs` через `hifz.setPlan` (начало плана не сдвигается). План с целевой датой: шаговика нет, строка «По дате: N аятов в день · Изменить план ›».
7. «Ваш экран готов»: мини-«Сегодня» (кольца выбранных целей с нулём + названия первых 3 карточек `TodayLayout.default(goals)`), `TabBarPreview`, переключатель «Показывать вкладку «Сегодня»» (выкл → предпросмотр «Коран» со строками `QuranStrip`), подпись «Карточки и вкладки можно менять в любой момент». На AX5/2× предпросмотр «Сегодня» скрыт, панель остаётся. Аналитика на Android — строкой ниже, на iOS нет.
8. Одна кнопка, приоритет Учить > Читать > Понимать: «Начать первый урок» (`Exit.Lesson`), «Начать с Аль-Фатихи» / «Продолжить с 2:255» (`Exit.Reader`), «Листать с Аль-Фатихи» (новый `Exit.Scroll`). «Позже» убирается.
9. `OnboardingFinisher` пишет всё в одном проходе до `markPassed`: известные суры и план (только «Учить», `dailyNewAyahs` из п. 6), `TodayPrefs.saveGoals`, `setPages/Ayahs/Minutes`, `setTodayVisible`, `resetCards`; старое `UiPrefs.onboardingGoals` (memorize→MEMORIZE, read/meaning→READ).
10. Старые пользователи: `OnboardingGate` не меняется; цели из `GoalsResolver`; минуты из оценки урока, пока `goal_minutes` не сохранён; карточки по умолчанию не меняются. Сохранённый шаг `Preset` → `Language`.
11. Путь цели: Читать — с хатмом «осталось N стр., ≈ M мес.», без хатма «Весь Коран ≈ M мес. при N стр. в день» + «Составить хатм ›»; Понимать — «Смысл всего Корана: X %» (новый накопительный `meaning_seen`, отсчёт с этапа 4); Учить — «41 из 564 аятов · к <дате>» (`hifz.forecast`).
12. «Мои цели» (лист): сначала сводка (мера, сегодня, путь), «Изменить» в панели → форма `GoalsSections`. Экран «Мои цели и экран» — сразу форма, путь в подписи раздела, плюс «Вернуть карточки как было» с подтверждением.
13. «Мои суры»: карточка «Учу N · Выучено M» → новый экран `Dest.MySurahs` / `Route.mySurahs` (системный список «Учу» / «Выучено», строка «12 из 40 аятов», касание → чтение суры). Ссылка `quranhifz://memorize/surahs`.
14. «Слушать»: карточка «Слушать с места · Аль-Бакара 255» / «Играет · …», плей/пауза через `PlayerViewModel.listenFrom` / `toggle`.
15. Метки Hifz+ нет ни на одной карточке.
16. Подсказка третьего дня на iOS → TipKit (`Tip` с `@Parameter` из `tipVisible`, без своих правил TipKit), `TipView` в списке; закрытие → `dismissTip()`. Android — карточка как есть.
17. Хвост этапа 2: один `HomeModel` в окружении; «Аят дня» — арабский шрифтом мусхафа + перевод до 3 строк (`lineLimit`, текст не режется) + источник + «Смысл и тафсир ›»; «Повторение» — «N отрывков ≈ M мин», до урока открывает урок, после — «Послушать старое» (`ListenOldSheet`) и при трудных аятах «Трудные аяты» (`HardDrill`).

## 2. Общий контракт Kotlin (пишет K, остальные только вызывают)

- `ui/onboarding/OnboardingFlow.kt`: `enum OnboardingStep { Language, Goals, Measures, Known, Ready }`; `OnboardingFlow.path(goals)`, `segmentCount`, `segmentIndex`, `next`, `back`, `restoreStep(name, goals)` ("Preset"/неизвестное → Language); `analyticsName` language|goals|measures|known|ready; `enum OnboardingExit { Lesson, Reader, Scroll, Later /* Z */ }`.
- Новый `ui/onboarding/OnboardingScreenPreview.kt`: `enum FirstAction { LESSON, READ_FROM_START, CONTINUE_READING, SCROLL }` (+ `exit`); `ScreenPreviewUi(rings, cards, tabs, quranStrip)`; `OnboardingPreview.of(goals, pages, ayahs, minutes, todayVisible, lastRead)`, `firstAction(goals, lastRead)`.
- `OnboardingUi` + `goals: Set<Goal>`, `pages`, `ayahs`, `minutes`, `perDayForMinutes: Int?`, `todayVisible = true`, `preview`, `firstAction`, `continuePlace`.
- `OnboardingViewModel`: параметр `todayPrefs: TodayPrefs`; `toggleGoal`, `setPages/Ayahs/Minutes` (по `steps`), `setTodayVisible`, `finish()` (по `firstAction`), `finish(exit)` остаётся. SavedStateHandle: `goals`, `pages`, `ayahs`, `minutes`, `today_visible`.
- `OnboardingFinisher`: `OnboardingCommit(known, plan, screen: ScreenCommit(goals, pages, ayahs, minutes, todayVisible))`, колбэк `writeScreen` после плана и до `markPassed`, повтор безопасен.
- Новый `ui/today/MemorizePace.kt`: `suspend fun perDayFor(minutes, range: (Int) -> AyahRange?, estimate: suspend (AyahRange) -> Int?): Int`.
- `Goal.kt`: `GoalMeasure.steps(goal)`, `stepUp`, `stepDown` (пределы 1..20, 1..50, 3..30).
- Новый `ui/today/GoalPaths.kt`: `sealed GoalPathUi { Khatm(pagesLeft, daysLeft), WholeQuran(daysAtPace), Meaning(seen, total = 6236, percent), Memorize(covered, total, finishEpochDay?, targetEpochDay?), NoPlan }`; `GoalPaths.of(...)`.
- `TodayPrefs`/`DailyActivity`: ключ `meaning_seen` (битовый набор 6236 в base64), `recordMeaning*` ставит бит, `meaningSeenTotal`.
- `TodayLayout`: `MY_SURAHS("my_surahs", MEMORIZE)`, `LISTEN("listen", null)` — только в `addable`, не в `default`.
- `TodayUi` + `paths`, `memorize: MemorizeMeasureUi(minutes, perDay, editable, noPlan, dateMode)`, `review: ReviewCardUi(passages, minutes, lessonDone, hasHard)`, `mySurahs: MySurahsSummary(learning, learned)`, `listenPlace`, `dayAyahText: DayAyahText(arabic, translation, source)?`.
- `TodayViewModel`: необязательные `reference`, `language`; `setLessonMinutes(v)`, `stepMeasure(goal, up)`; у изменений карточек/целей/вкладки — `source: String`.
- Новый `ui/today/MySurahsViewModel.kt`: `MySurahsUi(learning, learned)`, `MySurahRow(surah, name, covered, total)`.
- Навигация: `Dest.MySurahs`; `DeepLinkKind.MY_SURAHS` ↔ `memorize/surahs`, home = TODAY.
- Аналитика: экраны `onboarding_goals`, `onboarding_measures`, `my_surahs`; события `goals_changed`, `goal_measure_set`, `today_card_edit`, `today_edit_mode`, `today_tab_visibility`; `onboarding_completed` + `goals`, `today_tab`.
- Тексты 5 языков в `OnboardingCopy` и `TodayCopy`.
- Контракты платформ: Android `TodayActions.kt` и iOS `TodayContract.swift` + `openMySurahs`, `openListenOld`, `openHardDrill`.
- `TabBarPreview` выносится: Android `ui/today/TabBarPreview.kt` (internal), iOS `Features/Today/TabBarPreview.swift`.
- Заглушки K: Android `DeepLinkNavigation.kt` (MY_SURAHS → пустой стек), `QuranHifzApp.kt` (`Exit.Scroll` → `Dest.Feed(1,1)`); iOS `Router.swift` (`case .mySurahs: break`, `.scroll` → `openFeed`).

## 3. Пакеты (строгое владение файлами)

| Пакет | Владеет | Готово, когда |
|---|---|---|
| **K** общий Kotlin и контракты (первым) | commonMain `ui/onboarding/{OnboardingFlow,OnboardingViewModel,OnboardingFinisher,OnboardingPlanMath,OnboardingScreenPreview}.kt`, `ui/today/{Goal,TodayLayout,TodayPrefs,DailyActivity,TodayViewModel,GoalPaths,MemorizePace,MySurahsViewModel}.kt`, `ui/i18n/{TodayCopy,OnboardingCopy}.kt`, `ui/navigation/{Dest,DeepLink}.kt`, `AnalyticsCatalog.kt`, `SharedUiModule.kt`; iosMain `bridge/{IosUi,IosCopy}.kt`, `IosUiPlatformModule.kt`; Android `UiModules.kt`, `TodayActions.kt`, `TabBarPreview.kt`, заглушки; iOS `TodayContract.swift`, `TabBarPreview.swift`, заглушки в `Router.swift`; тесты | тесты, assemble, iOS compile/link, xcodebuild проходят; поведение не изменилось |
| **AO** Android первый запуск | `ui/onboarding/{OnboardingScreen,OnboardingParts,KnownStep,ReadyStep,LanguageStep}.kt`, новые `GoalsStep.kt`, `MeasuresStep.kt`; удалить `PresetStep.kt` | любое сочетание целей даёт верный путь; «Сегодня» после завершения с выбранными кольцами, мерами, вкладкой; «Назад» и убийство процесса; 2×, тёмная |
| **AT** Android редакторы и «Сегодня» | `ui/today/*` (кроме `TodayActions.kt`, `TabBarPreview.kt`), `ui/QuranHifzApp.kt`, `navigation/{DeepLinkNavigation,MainTabs}.kt`, `DeepLinkRoutesTest.kt`, `settings/SettingsScreen.kt`, новый `ui/memorize/MySurahsScreen.kt` | минуты меняют `dailyNewAyahs`; новые карточки через «+»; ссылка `memorize/surahs` |
| **IO** iOS первый запуск | `Features/Onboarding/*`, новые `GoalsStep.swift`, `MeasuresStep.swift`, `ScreenReadyStep.swift` | как AO + AX5 и VoiceOver |
| **IT** iOS редакторы и «Сегодня» | `Features/Today/*` (кроме `TodayContract.swift`, `TabBarPreview.swift`), `Shell/MainTabs.swift`, `App/Router.swift`, `Home/HomeModel.swift`, `Settings/SettingsScreen.swift`, новый `Features/Memorize/MySurahsScreen.swift` | как AT + один `HomeModel`, TipKit, `Route.mySurahs`, №8 `.step` |
| **Z** чистка и паритет | `WhatsNewSheet.swift` и Android-лист «Что нового»; удаления `GoalChoice`, `Exit.Later`, `presetReadOnly`, `later` | «Что нового» на AX5/2×; поиск запретов пуст; паритет |

Порядок слияния: K → AO, AT, IO, IT (параллельно) → Z.

## 4. Движения и отклик

| № | Что | iOS | Android | Отклик | Уменьшение движения |
|---|---|---|---|---|---|
| 7 | «Изменить» | `TodayEditChrome`; «−» через `.scale+opacity` | `TodayReorder` | tick при входе | рамка |
| 8 | Перетаскивание | `List.onMove`, **`.step` при отпускании**, меню — `.step` | масштаб 1,03, тень, `animateItem` | longPress старт (Android), step на сдвиг | без масштаба, 150 мс |
| — | Карточка цели | `scaleEffect` 0,97→1 `QhMotion.snappy`, `.symbolEffect(.bounce)` | `graphicsLayer`, `AnimatedContent` | segment | без пружины |
| — | Шаговик мер | `.contentTransition(.numericText)` | `AnimatedCounter` | step, на пределе ничего | без прокрутки цифр |
| 9 мини | Переключатель вкладки | значок уезжает `QhMotion.snappy` | `AnimatedVisibility` | tick | затухание |
| — | Первое действие | tick для урока | Tick | tick | — |
| — | Ошибка записи | всплывающее | всплывающее | нет (reject молчит) | — |

## 5. Риски

1. SKIE-имена новых типов (`TodayUi_` уже есть) — K проверяет xcodebuild.
2. Асинхронная оценка минут — пауза 150 мс на шаге мер.
3. «Смысл %» считается с этапа 4 — сказать владельцу.
4. `setPlan` при смене темпа не должен сдвигать начало и сбрасывать перерыв.
5. Сбой между планом и `writeScreen` → «пройдено» не стоит, повтор безопасен (тест).
6. TipKit — только `@Parameter`.
7. Новые карточки только в «+» (тест).
8. iOS `List` — отклика на каждый сдвиг нет (ограничение платформы).

## 6. Проверка

Юнит-тесты K: OnboardingFlow, OnboardingFinisher, OnboardingPreview (7 сочетаний), MemorizePace, GoalMeasureSteps, GoalPaths, DailyActivity (битовый набор), TodayLayout, TodayDeepLink, MySurahsViewModel, TodayCopy/OnboardingCopy (5 языков, запреты), AnalyticsCatalog.

Вручную: чистая установка для {Учить}, {Читать}, {Понимать}, {все}; убийство процесса; обновление со старой сборки; «Мои цели» сводка → «Изменить»; новые карточки; ссылки; подсказка третьего дня; светлая/тёмная, AX5/2×, уменьшение движения, VoiceOver/TalkBack; поиск запретов `rg -n "бесплатно|без рекламы|free, no ads|star\.|sparkles|AutoAwesome|★|☆" composeApp/src iosApp/iosApp`.

## Итог (2026-11-28)

Слито локально в `redesign/android` (не отправлено): K d8242d9, AO, AT, IO, IT 75b2ba7, проверка 5918ed7, исправления дизайнера (iOS f5d8599, общее + Android ff8dd62), доводка f5fad14, 376f2dd, 1053b4b. Gradle: тесты (≈2540), assembleDebug, iOS link; xcodebuild build — проходят. Тесты iOS (xcodebuild test) в этом этапе не запускались.

**Сделано:**
- Первый запуск на обеих платформах: язык → «Что вы хотите делать с Кораном?» (Учить / Читать / Понимать, можно несколько) → «Сколько в день?» (шаговики по шкалам, «Что учить») → «Что уже знаете?» (только с «Учить») → «Ваш экран готов» (предпросмотр, переключатель вкладки «Сегодня», одна кнопка первого действия). «Позже» и шаг выбора набора убраны.
- Минуты → новых аятов в день: одна функция в секундах для шага мер, листа «Мои цели» и плана; короткая первая сура больше не даёт 20 в день; шкала монотонна. Кольцо «Урок» теперь «N из M мин» к цели.
- «Мои цели»: сводка (мера, сегодня, путь) → «Изменить» → форма; путь цели (хатм / весь Коран / смысл % / заучено к дате); «Карточки по умолчанию» с подтверждением.
- Карточки «Мои суры» (экран + `quranhifz://memorize/surahs`) и «Слушать» (только через «+»); «Повторение» с содержанием; «Аят дня» с текстом (арабский целиком, без многоточия).
- «Отменить» после удаления карточки (общий `restoreCard`), подсказка третьего дня на iOS через TipKit, один HomeModel на iOS, ссылки на Android работают сразу после первого запуска.
- Одно имя на цель и один порядок (Учить, Читать, Понимать); «≈» везде; «Табарак».

**Ревью дизайнера:** docs/redesign/audit-2026-11-27/PHASE_4_DESIGN_REVIEW.md — 20 находок (2 блокера iOS AX5 и «Аят дня»), все исправлены; при повторной проверке найдено и исправлено ещё: двойное «мин» на шаге мер (Android), подсказка внизу закрывала карточки целей на AX5 (iOS), порядок целей на iOS.

**Сказать владельцу:** «Смысл всего Корана %» считается с этапа 4, старая история не восстанавливается. Новые строки tg/uz/tr — на проверку носителям.

**Не проверено вживую:** подсказка третьего дня (TipKit), VoiceOver/TalkBack на устройстве, обновление со старой сборки, Android «Изменить» с «Отменить» на эмуляторе.

**Перенесено в Z/этап 5:** «Что нового» на AX5, удаление `GoalChoice`/`Exit.Later`/старых строк, регистрация всех `source` аналитики в каталоге, сбой kspKotlinIosX64 при сборке Xcode на «generic iOS Simulator» (arm64 проходит).
