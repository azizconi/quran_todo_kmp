# Этап 5: чистка и красота (архитектура)

> 28.11.2026. Что входит:
> - [план 3](PERSONAL_APP_PLAN_3.md): §9, строка 5; движения №28–30;
> - [план 2](PERSONAL_APP_PLAN_2.md): §2.1–2.4;
> - [DESIGN_DIRECTION_RESEARCH §3](research/DESIGN_DIRECTION_RESEARCH.md);
> - хвосты [этапа 3](PHASE_3_PLAN.md) и [этапа 4](PHASE_4_PLAN.md);
> - три дополнения владельца (28.11):
>   - **A** — приветствие для тех, кто обновился;
>   - **B** — аналитика: чем на самом деле пользуются;
>   - **C** — переводы у обновившихся (таджикский Аяти с ошибками) и проверка строк носителями.
>
> Ограничения:
> - никаких звёзд и розеток;
> - нигде нет «бесплатно, без рекламы» / "free, no ads";
> - текст QuranEnc не меняется ни на символ;
> - 5 языков;
> - Android полностью бесплатный;
> - контент поклонения не закрывается.

## 1. Что есть и чего нет (сверено с 1053b4b)

- **Иллюстрации.** Есть только `MihrabCalligraphy`: арка рисуется, слово набрано шрифтом. Библиотеки рисунков нет.
  - `Medallion` / `MedallionShape` — это 12-лепестковая **розетка, она запрещена**. Используется в: iOS `DesignSystem/Celebration.swift:95`; Android `home/components/TopBarActions.kt:97`, `settings/ReaderPreviewCard.kt:91`.
  - Эскизы в стиле брифа лежат в scratchpad `design3/project/*.dc.html`: `Main`, `EmptyNotes`, `Offline`, `LessonDone`, `PlusModule`, `ScrollEnd`. Старые из `design/` не годятся: там полумесяц, «звёздные» точки и заливки. Нажима (переменной толщины) в эскизах нет.
- **Пустые состояния.**
  - iOS: `QhEmptyState` (`DesignSystem/Components/EmptyState.swift`). Голый `ContentUnavailableView` стоит в Bookmarks, MySurahs и Features.
  - Android: `EmptyState` (`ui/components/EmptyState.kt`).
  - **Нет вообще:** «Загрузки: пусто»; тафсир «нет комментария» и «нет сети»; общий «нет сети»; «Сегодня: первый раз»; «С возвращением». У «Закладок» пустое состояние без действия.
- **Скелеты.** Есть `Skeleton` / `SkeletonRow` / `qhShimmer` и Android `shimmer`. **Скелета в форме аятов нет:** блоки идут слева направо, кружка-номера нет. Правила «0,3 с / 5 с» нет. У тафсира и «Листать» скелета нет.
- **«Отменить».**
  - Сейчас три разные полосы на каждой платформе: «Сегодня», «Закладки», «Заметки». Отклик `longPress`, а нужен лёгкий.
  - Без «Отменить»: загрузки (сейчас подтверждение), сура из плана, ночь таравиха.
- **Загрузка суры.** Сейчас линейный прогресс и галочка с текстом. В VM нет события «только что докачано».
- **«Поделиться».**
  - iOS — картинка через `ImageRenderer`, 6 шаблонов (`WallpaperStyle`). **`withoutFootnoteMarks` вырезает сноски `[n]`: это нарушает правило о QuranEnc.**
  - Android — только «Текст» и «Ссылка».
- **Виджеты.** iOS: 3; Android: 1. **Live Activity нет.**
- **«Что нового» и старые пользователи.** `OnboardingGate` старым пользователям ничего не показывает. Лист `WhatsNewSheet` есть на обеих платформах.
- **Мёртвое и лишнее:**
  - каталог «Возможности» (`FeatureCatalog`, `FeaturesCopy`, `FeatureFinderCopy`, `Dest.Features`, `.features`);
  - «Показать подсказки снова», «Синхронизировать сейчас»;
  - `OnboardingExit.Later`, `later`, `presetReadOnly`;
  - `Medallion`;
  - дубли полос «Отменить».
- **Сбой xcodebuild на generic simulator.** Причина — `BaseTypeConverter<T>` с `@TypeConverter` на обобщённых методах: Room KSP для iosX64 их не понимает. Исправление: конкретные `@TypeConverter` в `SajdaConverter`.
- **Аналитика.**
  - Android: Firebase, согласие **по умолчанию выключено**.
  - **iOS: `AppTelemetry.ios.kt` ничего не делает, SDK нет.** План подключения — [ANALYTICS_SCREENS_PLAN](ANALYTICS_SCREENS_PLAN.md) §5–6.
  - В каталоге не хватает экранов: Рамадан, таравих, обои/«поделиться», пейвол, «что нового», слова, таджвид, recitation, лист аята, плеер, add_card, text_size.
  - iOS шлёт `source`, которых нет в каталоге.
- **Переводы.** `TranslationMigration` v1 записал старое значение по умолчанию **как выбор**, поэтому «выбрано явно» неотличимо от «закреплено при переносе». Признак один: `isLegacyDefault`. У tg это `tg.ayati`.

## 0. Решения по умолчанию

**Иллюстрации и состояния**

1. **Библиотека из 9 рисунков:**
   - I-01 — михраб и рехаль;
   - I-10 — книга с лентой;
   - I-11 — книга и калам;
   - I-12 — раскрытая книга;
   - I-20 — рехаль под аркой с золотой дугой;
   - I-21 — полка;
   - I-40 — фонарь в окне;
   - I-41 — ларец;
   - HORIZON.

   Линия ровная, без нажима: нажим — работа иллюстратора.
2. **Один источник — строки путей в commonMain** (`ui/ink`). Kotlin нормализует их в M/L/C/Z, платформы рисуют сами: SwiftUI `Shape` + `trim`, Compose `PathMeasure`. Цвета берутся из токенов ролей.
3. **№28.** Линии прорисовываются по очереди за 0,8 с, золотая — последней; затем 0,2 с проявляется заливка. Один раз на появление. При уменьшении движения — затухание за 150 мс.
4. **Крупный текст.** До AX2 рисунок 120–160 pt; на AX3–AX4 — 64 pt; на AX5 / fontScale ≥ 2,0 рисунок скрыт. Начиная с AX3 кнопка во всю ширину.
5. **Где не рисунок:** в поиске, на пустом «Сегодня» и в ошибках чтения — символ. В чтении рисунков нет.
6. **Охват состояний:** Сегодня (первый раз, с возвращением), Коран (список, закладки, заметки, поиск), чтение и мушаф, «Листать», тафсир (пусто, нет сети, загрузка), Заучивание и «Мои суры», «Мой план», «Прогресс», «Загрузки» (пусто, идёт, ошибка).
7. **Скелет аятов:** справа налево, 3–5 строк, кружок-номер, на «бумаге». Появляется через 300 мс, через 5 с добавляется строка «Загружаем…». В тафсире — 5 строк абзаца.

**«Отменить» и загрузки**

8. **№29** — везде, где удаляется одна строка: закладки, заметки, карточки «Сегодня», сура из плана, загрузка, ночь таравиха.
   - Окно 10 с; с VoiceOver или TalkBack — до следующего действия.
   - Отклик `tick`.
   - Хатм и «Карточки по умолчанию» остаются с подтверждением.
9. **Загрузка удаляется физически только после окна отмены.** Если процесс убит в этом окне, файлы удаляются при следующем старте.
10. **Одна полоса на платформу.** Android — M3 Snackbar через `QhUndoHost`. iOS — `UndoBar` в `DesignSystem/Components/UndoBar.swift`.
11. **№30.** Кольцо прогресса превращается в галочку. Отклик «Успех» — один раз, только по событию VM.

**«Поделиться» и Live Activity**

12. **Карточки «Поделиться» на Android:** 6 шаблонов (ключи как в `WallpaperStyle`), все бесплатны. PNG передаётся через FileProvider в `ACTION_SEND`. На карточке: арабский текст шрифтом мусхафа, перевод как есть, источник.
13. Правило iOS «4 из 6 с Hifz+» не трогаем.
14. **Сноски `[n]` на картинке iOS не вырезаем:** этого требует правило о QuranEnc. Их можно сделать меньше и бледнее.
15. **Live Activity (iOS) — только для прослушивания:** сура, аят, плей/пауза, «Открыть». Обновления локальные. Если не успевает, переносим, а A сдаём.

**Чистка**

16. **Удаляем:**
    - каталог «Возможности» (ссылка `features` ведёт в Настройки);
    - «Показать подсказки снова»;
    - «Синхронизировать сейчас»;
    - `Exit.Later`, `later`, `presetReadOnly`;
    - `Medallion` (заменяем простым кругом);
    - дубли полос «Отменить»;
    - лист «Что нового» (его заменяет A).
17. **«Меньше анимаций» оставляем.** Это функция доступности; удалим только с согласия владельца.

**A. Приветствие после обновления**

18. **Кому показываем:** `completed && !goalsExplicit && !updateWelcomeShown && launchGate != Show`. Показываем один раз. Новые установки его не видят.
19. **Шаги:**
    1. «Что изменилось»: три строки — три вкладки, «Сегодня» — ваш экран, «Листать».
    2. Цели, заполненные из `GoalsResolver`, и меры.
    3. Главная вкладка «Сегодня» или «Коран» и «Показывать «Сегодня»». Если снять «Учить», карточки заучивания уйдут, а план останется.
    4. Готово: предпросмотр, строка перевода (C), честная строка согласия (B), одна кнопка.

    На каждом шаге есть «Оставить как есть». Закрыть — значит оставить как есть.
20. **Карточки:** если цели не менялись, карточки не сбрасываются. Если менялись — `TodayLayout.default(goals)`, закреплённые сохраняются.

**B. Аналитика**

21. **iOS** подключаем по ANALYTICS_SCREENS_PLAN §5–6: по умолчанию выключено, без IDFA. Политику, PrivacyInfo, метки ASC и `IS_ANALYTICS_ENABLED` в GoogleService-Info меняет владелец.
22. **`primary_use`** считается на устройстве по счётчикам за 28 дней. Отправляется только при согласии. Без идентификаторов и текстов.

**C. Переводы**

23. **Перенос v2.** Выбор с `isLegacyDefault` заменяется на `defaultFor(language)`, прежний ключ сохраняется.
    - «Оставить прежний» предлагаем в приветствии, если редакция разрешена на платформе. На iOS Tanzil не разрешён.
    - **tg → tajik_arifi без возврата.**
    - Кэш Room не удаляем.

## 2. Общий контракт Kotlin (пишет K)

- **`ui/ink/`**
  - `InkDrawing.kt`:
    - `InkId` — 9 рисунков, у каждого `catalogCode`;
    - `InkRole { INK, INK_SOFT, GOLD, GREEN_FILL, PAPER }`;
    - `InkStroke(role, d, widthPt = 1.4f, alpha = 1f, closedFill = false)`;
    - `InkDrawing(id, width, height, strokes)`;
    - `InkSegments(commands: IntArray /*0=M 1=L 2=C 3=Z*/, points: FloatArray)`.
  - `InkPath.kt` — `normalize(d)`: все команды SVG, Q и A переводятся в кубики; `length`.
  - `InkLibrary.kt` — `drawing(id)`, `all`.
  - `InkMotion.kt`:
    - `DRAW_MS = 800`, `FILL_MS = 200`, `REDUCED_FADE_MS = 150`;
    - `schedule(drawing)` — по длине, золото последним;
    - `sizeFor(textScale) → FULL | COMPACT_64 | HIDDEN`.
- **`ui/states/`**
  - `ScreenStates.kt`:
    - `StateScreen`;
    - `StateKind { EMPTY, LOADING, FIRST_TIME, SUCCESS, OFFLINE, ERROR, PLUS, SEASON, RETURNING }`;
    - `StateSpec(screen, kind, ink, symbol, materialSymbol, action)`;
    - `StateAction`;
    - `StateCatalog.spec`.
  - `LoadingGate.kt` — 300 / 5000 мс, `phase(elapsed)`.
- **`ui/i18n/StateCopy.kt`** (5 языков):
  - строка «нет сети» берётся в точности из PLAN_2 §2.2;
  - `undoRemoved(kind)`, `undo`, `downloadDone(name)`, `loadingSlow`.
- **`ui/undo/UndoWindow.kt`**: `UNDO_WINDOW_MS = 10_000`, `PendingUndo<T>` (`offer`, `undo`, `commitNow`, `state`), `windowFor(screenReaderOn)`.
- **Загрузки** (`DownloadsViewModel` и модели): удаление через `PendingUndo`, `completed: SharedFlow<rowId>` (только переход active → Complete), `DownloadRowUi.ring`.
- **`ui/share/ShareCards.kt`**: `ShareTemplate` (ключи = `WallpaperStyle.rawValue`), `ShareCardContent` (перевод как хранится, источник; `MAX_AYAHS = 8`). Тексты — `ShareCardCopy`.
- **`ui/update/`**:
  - `UpdateWelcomeGate`;
  - `UpdateStep { Changes, Goals, Screen, Ready }`;
  - `UpdateWelcomeViewModel` — начальные значения из `GoalsResolver` и `TodayPrefs`; `toggleGoal`, меры, `setTodayFirst`, `setTodayVisible`, `keepPreviousTranslation`, `setAnalytics`, `preview` через `OnboardingPreview.of`, `skip`, `finish`. `finish` выполняется одним проходом и ставит флаги приветствия и «что нового».
  - Тексты — `UpdateWelcomeCopy`.
- **`UiPrefs`**: `update_welcome_v3_shown`.
- **`data/translation/TranslationUpgrade.kt`**:
  - `TranslationUpgradeOffer(language, newEditionKey, newEditionName, previousKey?, canKeepPrevious)`;
  - `TranslationUpgradeSource` (заглушка K возвращает null, реализует T).
- **`AnalyticsCatalog`** — K заранее регистрирует:
  - экраны: `update_welcome_*`, `share_card`;
  - события:
    - `update_welcome_shown`, `update_welcome_step_skipped`, `update_welcome_completed`;
    - `item_deleted` / `item_restored{kind}`;
    - `download_completed`;
    - `share_card{template}`;
    - `translation_migrated`, `translation_kept_previous`;
    - `live_activity`;
  - значения `source`: `edit|menu|sheet|undo|update_welcome`.
- **`ConsentCopy`** (5 языков): «Помогите понять, чем пользуются в приложении. Анонимно: без заметок, текста и вашего имени. Выключить — в Настройках.» Переключатель по умолчанию выключен.
- **Исправление KSP:** `SajdaConverter` / `BaseTypeConverter`.
- **Мосты:** `IosUi`, `IosCopy`, `SharedUiModule`, `UiModules`.
- **Примитивы платформ:**
  - Android `InkIllustration.kt`, `AyahSkeleton.kt`, `QhUndoHost.kt`;
  - iOS `InkIllustration.swift`, `AyahSkeleton.swift`, `UndoBar.swift`;
  - `EmptyState` (обе платформы) получает параметр `ink`;
  - заглушки места под приветствие.

## 3. Пакеты

Порядок: K → {AS, IS, AW, IW, B, T} параллельно → Z.

| Пакет | Владеет | Готово, когда |
|---|---|---|
| **K** — общий код и примитивы | всё из §2 | тесты `InkPath`, `InkLibrary` (одна золотая линия, зелень ≤ 15 %, нет арабского, нет `star`/`rosette`/`crescent`), `InkMotion`, `LoadingGate`, `PendingUndo`, `StateCopy`, `UpdateWelcomeGate`, `ShareCards`; сборки; xcodebuild по id **и** generic; поведение экранов не меняется |
| **AS** — Android: состояния, скелеты, №29, №30 | `bookmarks/`, `notes/`, `home/QuranTab` + `SearchSection` + `HomeSkeleton`, `reader/ReaderScreen`, `mushaf/`, `tafsir/`, `memorize/`, `plan/`, `progress/`, `today/TodayScreen`, `downloads/` | все состояния из §0 п. 6; «Отменить» в местах из п. 8; «Успех» один раз; светлая и тёмная тема, шрифт 2,0, без анимаций |
| **IS** — iOS: то же | `Bookmarks/`, `Notes/`, `Home/QuranTab*`, `Reader/ReaderScreen`, `Mushaf/MushafPageView`, `Feed/` (только скелет), `Tafsir/`, `Memorize/`, `Plan/PlanScreen` + `PlanSections`, `Progress/ProgressTab`, `Today/TodayScreen`, `Downloads/`, `Tarawih/TarawihScreen`, `Common/AdaptiveParts` | как AS + AX3 (64 pt) и AX5 (рисунок скрыт), VoiceOver; Bookmarks и MySurahs на `QhEmptyState` |
| **AW** — Android: приветствие и «Поделиться» | новые `ui/update/*`; `onboarding/{GoalsStep,MeasuresStep,ReadyStep}` (только параметризация); `QuranHifzApp.kt`; `ayah/{AyahShare,AyahSheet}` + новый `ShareCards.kt`; `feed/FeedScreen` (только share); `res/xml/transfer_file_paths.xml` | приветствие ровно один раз после обновления, никогда у новых установок; убийство процесса безопасно; карточка уходит в Telegram; перевод посимвольно совпадает |
| **IW** — iOS: приветствие и Live Activity | новые `Features/Update/*`; `Onboarding/{GoalsStep,MeasuresStep,ScreenReadyStep}`; корень показа; `Wallpaper/WallpaperStyle` (сноски остаются); `Services/LiveActivity/*`, `QuranHifzWidget/ListeningLiveActivity.swift`, `ListeningAttributes.swift`, pbxproj, Info.plist | как AW + AX5 и VoiceOver; Live Activity от старта звука до паузы или остановки |
| **B** — аналитика | `AnalyticsCatalog` (после K), новые `UsageLedger`, `PrimaryUse`, `UsageSummary`, `ScreenNames`; iOS-мост телеметрии + `FirebaseTelemetryBackend.swift` (SPM — отдельный коммит после IW); подключение счётчиков (плеер, урок, «Листать», `DailyActivity`); `Dest.analyticsName` | тесты `UsageLedger`, `PrimaryUse` (границы), `UsageSummary` (раз в 7 дней, без согласия ничего не шлёт), `AnalyticsCatalog`; у каждого `Dest` есть имя |
| **T** — переводы и строки | `TranslationMigration` (+v2), `TranslationMigrationStartup`, `TranslationUpgrade`, `UserSettingsStorage` (флаг v2, `translation_previous_v2`), `scripts/i18n/export_review.py`, `check_consistency.py` | тесты: явный выбор не трогается, legacy → встроенная, tg без возврата, профиль iOS, повтор безопасен; таблицы tg/uz/tr в `docs/redesign/review/` |
| **Z** — чистка (последним) | удаления из §0 п. 16 | поиск запретов (+`Medallion`) пуст; все сборки + `xcodebuild test` |

## 4. Движения и отклик

| № | Что | iOS | Android | Отклик | Уменьшение движения |
|---|---|---|---|---|---|
| 28 | Рисунок | `Shape.trim` по расписанию | `PathMeasure.getSegment` + `Animatable` | — | затухание 150 мс |
| 29 | Удаление | `.transition(.move(edge:.trailing)+.opacity)`, `UndoBar` `.move(edge:.bottom)` | `animateItem`, Snackbar | лёгкий при удалении | затухание |
| 30 | Загрузка | `Circle().trim` → `symbolEffect(.replace)` галочка | `CircularProgressIndicator` → `AnimatedContent` | «Успех» один раз | сразу галочка |
| — | Скелет | `qhShimmer` справа налево | `shimmer` | — | статичный |
| — | Шаги приветствия | `.push(from:.trailing)` | `slideInHorizontally` | выбор | затухание |

## 5. Риски и что сказать владельцу

1. Пути эскизов нарисованы «на глаз», нажима нет. Иллюстратор нужен позже (смета в PLAN_2 §2.1).
2. Сегменты через SKIE передаются медленно: путь строим один раз и кэшируем.
3. Удаление загрузок отложено. Нужен тест на убийство процесса.
4. Приветствие не увидят те, у кого уже стоит `goalsExplicit`. Нужен тест обновления с реальной базы 2.0.0.
5. Перенос переводов затронет и тех, кто когда-то сам выбрал прежнее значение по умолчанию. Для них в приветствии есть возврат (кроме tg).
6. **Аналитика только по согласию на обеих платформах, по умолчанию выключена.** Реально увидим примерно 20–40 % людей, со смещением к вовлечённым. Покрыть 90–100 % *функций* среди согласившихся можно; 90–100 % *людей* — нельзя без нарушения согласия. iOS начнёт работать только после действий владельца (политика, PrivacyInfo, ASC, GoogleService-Info).
7. Владельцу зарегистрировать измерения GA4:
   - уровень пользователя: `primary_use`, `goals`, `first_tab`, `today_visible`, `text_size`, `translation_origin`, `audio_user`;
   - уровень события: `source`, `action`, `kind`, `template`, `step`, `language`, `from_origin`, `changed`;
   - метрики `*_7d` и `active_days_28d`.
8. Новые строки tg/uz/tr нужно отдать носителям — таблицы сделает пакет T.

## Итог (2026-11-29)

Всё слито локально в `redesign/android`, без push. Последний HEAD — 92f8033.

**Сделано:**
- **Пакет K: общий контракт Kotlin.**
  - Каталог состояний.
  - `PendingUndo`: запись в `NonCancellable`.
  - Шаг текста для приветствия.
  - Перенос переводов v2: таджикский Аяти снят без возврата.
  - `UsageLedger`, `PrimaryUse`, `UsageSummary`.
  - Тексты.
- **T:** таблицы строк tg/uz/tr для носителей (`docs/redesign/review/*.csv`).
- **AS / IS: состояния, обе платформы.**
  - Пустые экраны с рисунками «Тушь и калам».
  - Скелеты аятов и ленты.
  - Одна панель отмены, которая называет удалённое.
  - Кольцо загрузки, которое переходит в галочку.
  - Движения №28–30.
- **AW / IW + W2 + W3: приветствие для обновившихся с 2.0.0.**
  - 8 коротких анимированных демо: точка пальца, нет текста внутри, неподвижный кадр при «меньше анимаций».
  - Цели плитками.
  - «Что открывать первым?» — по умолчанию «Коран».
  - Экран «Готово» с миниатюрой выбранной вкладки и согласием в одну строку.
  - У обновившихся первая вкладка — «Коран» (`TodayPrefs.defaultQuranFirst`).
- **B: аналитика по согласию на обеих платформах.**
  - Недельная сводка «для чего пользуются».
  - Имена экранов.
  - iOS-бэкенд под `#if canImport(FirebaseAnalytics)`.
- **Z: зачистка.**
  - Live Activity выключена; файлы оставлены.
  - Общий `ConsentCopy`.
- **Кнопки по платформенным высотам (8fb0bdd).**
  - iOS: system controlSize, ≈50 pt.
  - Android: 48/40/32 dp.
  - Раньше было ≈74 pt.
- **Ревью дизайнера** (`audit-2026-11-27/PHASE_5_DESIGN_REVIEW.md`, 20 замечаний) и раунды исправлений FI / FK / FA:
  - 12 пустых экранов iOS потеряли главную кнопку — исправлено;
  - переносы посреди слова на AX5 — исправлено;
  - отмена прерывалась — исправлено;
  - превью «Поделиться» с названием суры;
  - рисунки на весь кадр.

**Проверено:**
- Kotlin: 2716 тестов, 0 падений.
- iOS `xcodebuild test`: TEST SUCCEEDED, 51 тест, 18 пропущено.
- Приветствие на эмуляторе Android (ru) пройдено от начала до конца; после «Готово» открывается «Коран».
- Приветствие на iPhone 17 открывается: демо «Три вкладки», кнопки обычной высоты.

**Не проверено вживую:**
- тёмная тема и крупный текст нового приветствия на обеих платформах;
- TalkBack и VoiceOver;
- превью «Поделиться» в светлых видах.

**Не слито:** ветка `refs/heads/feat/ayah-notifications` (600b773, «Аят на каждый день») — ждёт решения владельца.

**За владельцем:**
1. iOS-аналитика:
   - пакет Firebase SPM (только FirebaseAnalytics);
   - новый GoogleService-Info;
   - флаги Info.plist (сбор выключен по умолчанию, без персонализации рекламы и IDFV);
   - политика §10 и сайт;
   - PrivacyInfo и метка в ASC;
   - review_notes.
2. Измерения GA4 (§5 п. 7).
3. Решить, оставлять ли «Меньше анимаций» в настройках.
4. Вычитка tg/uz/tr носителями.
5. Иллюстратор для нажима линий — позже.

**Уроки:**
- Пользовательская схема в `xcuserdata` перекрывает общую и не имеет test action. Для `xcodebuild test` её нужно временно переименовать.
- Сборка iOS после Android падает в KSP с «must be marked actual». Лечение: `./gradlew --stop`, удалить `build/generated/ksp/iosSimulatorArm64`, линковать отдельно.

**Дополнение (2026-11-29):** по слову владельца ветка «Аят в уведомлении» слита (11a0f98) и подключена (891e44d):
- раздел в Настройках под напоминанием об уроке;
- отметка дня открытия;
- одно предложение на «Сегодня» после выполненной цели дня;
- имена событий в каталоге аналитики.

Проверка:
- Android: 2741 тест, 0 падений; iOS: тесты прошли.
- На эмуляторе: «Показать пример» присылает аят 50:16 с переводом, «Прочитать» открывает Каф:16.
