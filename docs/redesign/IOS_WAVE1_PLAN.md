# План волны 1 для iOS (сборка 2.0.1)

Источник: `docs/redesign/IOS_REVIEW.md` (§4 находки, §6 волна 1, §8 решения владельца от 25.11.2026). Ниже итоговая версия: учтены спецификации кластеров A–E, все правки проверяющих (fix/wrong/move) и замечания критика. Где спецификация и проверка расходились, взята версия проверки.

---

## 1. Коротко

**Цель.** Выпустить iOS 2.0.1: исправить найденные баги, выровнять входы с Android (скрытые функции), выполнить обязательные решения владельца, поправить тексты и описание App Store, сделать замеры, которые определяют работу волны 2.

**Что входит:**
- баги: подсказки «Вспомнить» (3 уровня), мини-плеер в мусхафе, deep link с дублями экранов, строка «Оценить приложение», английские метки VoiceOver, образец виджета;
- выравнивание с Android: `IosFeatures.swift`; убраны «План чтения» для новых, «Подробно», тренировка из итогов урока, шестерёнка на «Уроке», иконка отчёта в шапке «Прогресса»;
- решения владельца: 2 (хатм), 4 («Помню / Ошибся»), 8 (шестерёнка), 9 (отчёт), 10 (карта по «пройдено»), 11 (без Tanzil на iOS), 12 (круг вместо розетки);
- тексты и VoiceOver: «+N», «пройдено», «Слушать», «Вы читали», подсказка «Недавнее», «Готово», контраст `inkTertiary`, порог «Забыл»;
- мелкий визуал: дата в карточке урока, строки под кольцом, контур медальона в тёмной теме, «Автопереход» в режиме отрывка;
- техника: удаление мёртвого кода, закрытая Kotlin-отладка в релизе, дешёвая чистка Compose-входов, замеры звука и таджвида, чек-лист на устройстве;
- выпуск: версия 2.0.1, «Что нового», описание, review notes, скриншоты, документы.

**Сверх §6 (владелец должен знать):** A8 (решение 12); B5 — фильтр Tanzil: в §6 он стоял в волне 3, но решение 11 и первая на iOS миграция переводов переносят его в 2.0.1; C5 (решение 4, GAP-6 по §6 был в волне 2); удаление иконки отчёта (IA-9 по §6 — волна 2); настройки по deep link в стек «Корана» (часть IA-11 по §6 — волна 2, нужна из-за решения 8).

**Что НЕ входит** (подробно — раздел 6):
- решения 1 (телеметрия), 6 (paywall Hifz+), 7 (iPad) — волна 3; здесь только записаны предусловия;
- решение 3 (урок как fullScreenCover) — волна 2;
- решение 5 (повторы ×3/×2) — ждём данных;
- переключатель «Суры / Джузы» (D3b), полный плеер в мусхафе, контраст `gold`, вход в план после завершения плана — волна 2.

**Когда начинать:**
- Пакет 0 (замеры, письмо, коммит документов) — сразу.
- Работу в worktree можно начинать сразу. Сливать в `redesign/android` — только после того, как владелец поставит метку на коммит сборки iOS 2.0.0 (действие владельца 1). Иначе, если 2.0.0 отклонят, чистой базы для пересборки не будет.
- Загрузка в App Store Connect — только после того, как 2.0.0 одобрена и выпущена. До этого нельзя создать версию 2.0.1 и менять описание.

---

## 2. Действия владельца

Пометка **[БЛОК: …]** — что именно не может идти дальше без этого действия.

1. **Поставить метку на коммит iOS 2.0.0**, например `git tag ios-2.0.0 2ba79d1`. 2ba79d1 — последний коммит перед переотправкой; от 802c8fb он отличается только review notes. Сейчас есть только `play-console-demo-2.0.0`. **[БЛОК: слияние любой задачи волны 1 в `redesign/android`]**
2. **Android 2.0.1 (code 9).** Решить: выпускать его до слияния волны 1 (от текущего HEAD или метки) или принять в Android изменения C1, C2, C4, C5. Они общие и попадут в любую Android-сборку из `redesign/android` после слияния. **[БЛОК: слияние C1, C2, C4, C5]**
3. **Подтвердить, что C4 (порог «Забыл») и C5 («Ошибся») идут и в Android** — в следующую Android-сборку. C4 меняет расписание повторений на Android (урок, лист оценки, проверка страницы мусхафа). **[БЛОК: слияние C4, C5]**
4. **Подтвердить по B5:** издания quran.com (`qc:*`) на iOS остаются, скрывается только Tanzil. В русском на iOS останется одно издание («Руввод»). По умолчанию план считает, что `qc:*` остаются. **[БЛОК: слияние B5]**
5. **Отправить письмо QuranEnc** со своей почты (черновик в `docs/redesign/TRANSLATION_LETTERS.md` после E8; имя и e-mail вставить при отправке, в репозиторий их не писать). По желанию — письмо Tanzil только про Android. Ответ нужен до 2.1 (Hifz+). Не блокирует 2.0.1.
6. **GA4:** зарегистрировать параметр фазы урока (listen/read/recall), см. IOS_REVIEW §4 LOOP-4. Это предусловие волны 2, на 2.0.1 не влияет.
7. **Замеры на своём iPhone** (агент этого не может):
   - E3 — звук при заблокированном экране, Console.app;
   - E4 — Instruments на Release;
   - части E6 — TestFlight-обновление 2.0.0 → 2.0.1, авиарежим, виджеты на экране блокировки;
   - A5 — строка «Оценить» открывает App Store;
   - E2 — App Thinning Size Report, если для экспорта нужна ваша подпись.

   E3 и E4 можно делать сразу на TestFlight 2.0.0. E6 **[БЛОК: загрузка 2.0.1 на ревью]**.
8. **Решения без срочности** (не блокируют 2.0.1):
   - менять ли круг вместо розетки и на Android (A8);
   - 12-лопастной медальон номера суры `MedallionShape`: D4 делает его контур заметнее в тёмной теме — оставить или упростить; показать скриншот до/после;
   - паритет Android по карте «пройдено» (D3a) и иконке отчёта (B3);
   - Рамадан 2027 — решить до января: на iOS карточка Рамадана сама появится примерно за неделю до Рамадана, в феврале 2027;
   - отдать строки TG/UZ/TR носителям (C1, C2, C5, A6, A7).
9. **App Store Connect** — после выпуска 2.0.0, по разделу 5. **[БЛОК: выпуск 2.0.1]**
10. **Play Console:** обновить описание из `play_store_assets/listing/*.md` (после C5) при ближайшем Android-релизе.
11. **Разрешить коммит неотслеживаемых документов** (`IOS_REVIEW.md`, `TRANSLATION_LETTERS.md`, этот план) в `redesign/android` — задача P0. **[БЛОК: агенты в worktree не увидят IOS_REVIEW.md и не смогут сделать E8]**

---

## 3. Задачи

### Общие правила для каждого агента

- Worktree создаётся от старого коммита. **Первым делом `git rebase redesign/android`.** После слияния любой задачи с Kotlin-правками следующие iOS-задачи снова делают rebase: меняется заголовок SKIE.
- Номера строк — ориентир. Искать по тексту. В `build.gradle.kts` — только по тексту.
- Не рисовать звёзд. Не писать «бесплатно», «без рекламы», «free», «no ads» в заголовках, баннерах и коротких текстах магазина.
- Не использовать `UIScreen.main.bounds` и новые фиксированные ширины в pt для раскладки (готовим iPad в 2.1). Такое место уже есть в `AnalyticsScreen.swift:297`, его не трогать.
- Не больше 2 симуляторов одновременно. После работы выключить и удалить свой симулятор. DerivedData держать вне репозитория.
- В `docs/redesign/ios/FIXLIST.md` каждая задача дописывает свой раздел **в конец файла**.
- Поведение Android не меняется, если в задаче явно не сказано иное.
- Тесты: `./gradlew :composeApp:testDebugUnitTest`; Android-сборка: `./gradlew :composeApp:assembleDebug`; Kotlin для iOS: `./gradlew :composeApp:compileKotlinIosSimulatorArm64`.

### Схема пакетов

Внутри пакета задачи не делят файлы и идут параллельно. Пакеты идут по порядку.

| Пакет | Задачи | Условие начала |
|---|---|---|
| 0 | P0, E3, E4, E8 | сразу |
| 1 | A1, A2, R1, A5, A6, A7, A8, B5, C1, C2, C6, D2, D5, E1 | после P0 |
| 2 | B2, B3, B4, C4, D1, D4, E2 | B2/B3/B4 после R1; C4 после A1; D1 после C1; D4 после A8 и C6; B3 после D2; E2 после E1 |
| 3 | C3, C5, D3a | C3 после B4; C5 после A1 и B3; D3a после B3 |
| 4 | E7, S1 | после пакетов 1–3 (и итогов E2–E4 для E7) |
| 5 | E9, затем E6 | после всего остального |

---

### Пакет 0

#### P0. Закоммитить документы ревью
- **Зачем:** `IOS_REVIEW.md` и `TRANSLATION_LETTERS.md` есть только в основной рабочей копии (`??`). Без коммита агенты в worktree их не увидят.
- **Меняем:** в основной копии на `redesign/android` один коммит с `docs/redesign/IOS_REVIEW.md`, `docs/redesign/TRANSLATION_LETTERS.md`, `docs/redesign/IOS_WAVE1_PLAN.md`. Делает оркестратор с OK владельца (действие 11).
- **Android:** нет. **Усилие:** XS. **Риск:** нет.

#### W1-E3. Замер: обрывается ли звук при заблокированном экране
- **Находки:** ENG-3.
- **Зачем:** слушание по кругу с паузами и эхо — главный сценарий «в дороге». Если iOS усыпляет приложение в тишине между аятами, очередь встаёт.
- **Сейчас:** пауза между аятами — корутина `delay` в `ReaderAudioSession.kt:299-317` (`waitForNext`); в это время AVPlayer ничего не играет. Следующий аят грузится заново: `IosPlayerEngine.kt:116-124` → `attach()` :195-222. `Info.plist:50-54` — UIBackgroundModes audio. На устройстве не проверялось (FIXLIST.md:57). Аудиокод с 802c8fb не менялся (+11 строк аналитики), поэтому мерить можно сейчас.
- **Меняем:** код не меняется.
  1. Сборка: TestFlight 2.0.0 (2) или Release текущей ветки на iPhone, **без отладчика Xcode**: с ним iOS не усыпляет процесс.
  2. Console.app: фильтр `process:runningboardd` + `Quran Hifz` (suspended / running-active) и `process:"Quran Hifz"`.
  3. Сценарии по 10 минут на заблокированном экране, в наушниках и через динамик:
     - A — сура 2, пауза 5 с;
     - B — пауза 10 с;
     - C — эхо ×3, пауза 0;
     - D — эхо ×3 и пауза 10 с на 2:282;
     - E — «Слушать старое» с паузой 5 с;
     - F — C в режиме энергосбережения;
     - G — звонок или Siri во время паузы.
  4. Для каждого записать: аят при блокировке и через 10 мин (фактический и ожидаемый), был ли suspended, самую долгую тишину.
  5. Результат — таблицей в новом разделе в конце `docs/redesign/ios/FIXLIST.md` «2.0.1: звук при заблокированном экране». `IOS_PRO_PLAN.md` не трогать, его обновит E7.
  6. Если хоть в одном сценарии очередь встала — завести задачу волны 2 (M) «тишина через плеер»: тихий сэмпл в AVPlayer на время паузы на стороне `IosPlayerEngine`, логику commonMain не трогать.
- **Файлы:** `docs/redesign/ios/FIXLIST.md`.
- **Android:** нет.
- **Приёмка:** таблица сценариев A–G (модель iPhone, iOS, сборка, ожидаемый и фактический аят, suspended да/нет) и вывод со ссылкой на задачу волны 2, если она нужна.
- **Усилие:** S (прогон делает владелец). **Риск:** нет; главная ловушка — замер под отладчиком.

#### W1-E4. Замер первой раскраски таджвида в Release
- **Находки:** ENG-4.
- **Зачем:** если после включения таджвида текст 10–20 с остаётся чёрным, кажется, что функция сломана. Нужна реальная цифра в Release. ~20 с в debug почти наверняка даёт неоптимизированный debug-фреймворк Kotlin.
- **Сейчас:** FIXLIST.md:56 `[ ]` ~20 с на 2:255 в debug. `TajweedService.swift` (`@MainActor`, :19): `load(surah:)` :85-95 разбирает всю суру в `Task.detached` (:90); `tajweedDisplay(for:)` :115 выравнивает на главном акторе (:125). Индикаторы «загрузка» и «нужен интернет» уже есть (`TajweedViews.swift:20-36`), нет индикатора только для фазы разбора.
- **Меняем:**
  1. В `TajweedService.swift`: `import os`; `nonisolated private static let signposter = OSSignposter(subsystem: "tj.app.quran-todo", category: "tajweed")`. Интервал `parse` начинать на главном акторе до `Task.detached`, `state` передать в замыкание, `endInterval` вызывать в `MainActor.run` перед `finishLoad`. Вокруг `TajweedAlignment.align` — интервал `align`.
  2. Замер на iPhone, Product → Profile (Release), Time Profiler + os_signpost. Разметка заранее скачана, приложение выгружено. Суры 2 (2:255), 18, 112.
  3. Цифры записать в FIXLIST (пункт :56 закрыть).
  4. Больше 2 с на телефоне — задача волны 2 «индикатор „Готовим цвета таджвида…“ + фоновый разбор суры урока». Меньше 2 с — закрыть.

  Если владелец против кода в 2.0.1, signposts не сливать: замер делается одним Time Profiler.
- **Файлы:** `iosApp/iosApp/Features/Tajweed/TajweedService.swift`, `docs/redesign/ios/FIXLIST.md`.
- **Android:** нет.
- **Приёмка:** в Instruments видны интервалы `tajweed/parse` и `tajweed/align`; в FIXLIST цифры для 2, 18, 112 (устройство, iOS, Release) и вывод; в симуляторе 112-я сура окрашивается как раньше.
- **Усилие:** XS. **Риск:** минимальный.

#### W1-E8. Письма о переводах с учётом решения 11
- **Находки:** ENG-11.
- **Зачем:** без подтверждения QuranEnc нельзя спокойно запускать Hifz+ с вшитыми переводами. После решения 11 письмо Tanzil для iOS не нужно.
- **Сейчас:** `TRANSLATION_LETTERS.md`: §1 QuranEnc с :13 (абзац про подписку :37, заглушки [Имя]/[e-mail] :43/:45); §2 Tanzil с :49, тема :51, на :65 «If the answer is no, we will remove Tanzil translations from the app version that has a subscription». `TRANSLATION_LICENSES.md:28` — «на обеих платформах 22 перевода Tanzil»; раздел писем :57-60.
- **Меняем:**
  1. `TRANSLATION_LETTERS.md`: под заголовком блок «Решение владельца 25.11.2026 (№11): в iOS переводы Tanzil не показываются независимо от ответа. Обязательное письмо — только QuranEnc. Письмо Tanzil — по желанию, ради Android». §1 не менять. В §2 абзац :65 заменить на «The iOS version does not show Tanzil translations. The question concerns only the free Android app: please confirm that showing them there, with the link to tanzil.net/trans, follows your terms.»; тема — «Use of Tanzil translations in a free Android app».
  2. `TRANSLATION_LICENSES.md:28` дописать: «С 2.0.1 iOS издания Tanzil не показывает (решение 11), на Android они остаются.» В разделе писем п.2 переписать по решению 11, добавить «Ответ QuranEnc: ждём (отправлено [дата])».
  3. Заглушки имени и почты не заполнять.
- **Файлы:** `docs/redesign/TRANSLATION_LETTERS.md`, `docs/redesign/TRANSLATION_LICENSES.md`.
- **Android:** нет (документы).
- **Приёмка:** блок про решение 11 есть; письмо Tanzil не обещает «remove … from the subscription version»; в репозитории нет личных данных владельца.
- **Усилие:** XS. **Риск:** нет.

---

### Пакет 1

#### W1-A1. Подсказки в «Вспомнить»: 3 уровня вместо 5
- **Находки:** USAGE-6, LOOP-2.
- **Зачем:** в листе «Подсказка» 5 пунктов. Если выбрать «Каждое второе слово» или «Постепенно скрывать», Kotlin молча сохраняет «Первые буквы», и галочка перескакивает. Нужно оставить те же 3 уровня, что на Android.
- **Сейчас:**
  - `QuranModels.swift:11-18`: `enum HifzHintMode { none, firstWord, firstLetters, everyOther, progressive }`, `sheetOrder` — все 5.
  - `RecallSheets.swift:41` — `ForEach(sheetOrder)`; :3 — шапка «the five hint levels».
  - Kotlin `UiPrefs.kt:38-70, 388-394` нормализует EVERY_OTHER и PROGRESSIVE в FIRST_LETTERS.
  - Мёртвые ветки progressive: `RecallBottomBar.swift:104-142`, `RecallControls.swift:46-86`.
  - Маппинг: `RecallAdapters.swift:11-30, 102-105`; `ReaderRecall.swift:117-131`.
  - Копия для превью: `RecallSupport.swift:103-108, 125-130`.
  - Расчёт: `QuranModels.swift:257-263`; `HifzAyahContent.swift:99-103`.
- **Меняем (только Swift):**
  1. `QuranModels.swift`: enum из 3 кейсов, `sheetOrder = [.none, .firstWord, .firstLetters]`. Doc: «three levels; Kotlin EVERY_OTHER/PROGRESSIVE are retired and map to firstLetters». В `shownWords` (:257-263) удалить `case .everyOther` и `case .progressive`. `progressiveSteps`, `hiddenCount`, `nextStep`, `canHideMore`, `percent`, `hidingMore` оставить: их использует `QuranDemoView`.
  2. `RecallAdapters.swift`: в `init(_ kotlin:)` — `case .firstLetters, .everyOther, .progressive: self = .firstLetters`; из `var kotlin` убрать 2 кейса. Из `hintNames`/`hintInfos` убрать ключи `.everyOther`/`.progressive`.
  3. `ReaderRecall.swift:117-124` `swiftHint`: `case "FIRST_LETTERS", "EVERY_OTHER", "PROGRESSIVE": return .firstLetters`. `kotlinHint` (:126) не менять: `allCases` идёт в порядке Kotlin, FIRST_LETTERS совпадёт первым.
  4. `RecallSupport.swift:103-108, 125-130`: убрать записи `.everyOther`/`.progressive`. `hideMore`, `hiddenShareFmt` и протокол `RecallActions` оставить.
  5. `RecallBottomBar.swift` `RevealBar`: удалить `step`, `hidesMore`, блок `hiddenShare`, ветку `hidesMore`. Главная кнопка всегда `QhButton(copy.reveal, size: .l, icon: "eye", fullWidth: true) { host.reveal() }`. Doc :6 — убрать «(or "Hide more" …)».
  6. `RecallControls.swift` `RevealControls`: то же, плюс убрать `AnswerPills(early: true)` в ветке hidesMore. Комментарии :108 (параметр `early` оставить) и :167 («three levels»).
  7. `HifzAyahContent.swift:99-102`: комментарий про progressive удалить, `let step = s.hideStep`.
  8. `RecallSheets.swift:3`: «the three hint levels».
  9. Kotlin `HifzCopy` (`hintEveryOther`, `hintProgressive`, `hideMore`, `hiddenShareFmt`) не трогать.
- **Файлы:** `iosApp/iosApp/Features/Common/{QuranModels,RecallSheets,RecallBottomBar,RecallControls,RecallSupport,HifzAyahContent}.swift`, `iosApp/iosApp/Features/Lesson/RecallAdapters.swift`, `iosApp/iosApp/Features/Reader/ReaderRecall.swift`.
- **Android:** нет.
- **Приёмка:**
  - `grep -rn "everyOther\|\.progressive\b" iosApp/iosApp` находит только литералы `"EVERY_OTHER"`/`"PROGRESSIVE"` и кейсы Kotlin-enum в `RecallAdapters.init`.
  - В уроке, ридере («Проверьте себя») и «Трудных местах» ровно 3 пункта; выбор держится при повторном открытии.
  - Нет «Скрыть ещё» и «Скрыто N %».
  - `Features/Debug/QuranDemoView.swift` собирается.
- **Усилие:** S. **Риск:** низкий. C4 и C5 правят соседние файлы и идут позже.

#### W1-A2. Мини-плеер в мусхафе не открывает второй мусхаф
- **Находки:** READ-3 (немедленная часть).
- **Зачем:** тап по мини-плееру на страницах мусхафа кладёт в стек ещё один мусхаф, и стек растёт с каждым тапом.
- **Сейчас:** `MiniPlayerSlot.swift:29-90` `MiniPlayerPill`: тап (:69-72) и действие VoiceOver (:88) вызывают `router.openReader(…, origin: "player")`. `MushafScreen.swift:76-77` создаёт пилюлю без своей реакции на тап. Шаблон перехода — `MushafContent+Actions.swift:34-35`; `followSound` :84-89.
- **Меняем:**
  1. `MiniPlayerPill`: `var onOpen: (() -> Void)? = nil` после `onStop`; `private func open() { if let onOpen { onOpen() } else { router.openReader(Int(player.surah), ayah: Int(player.ayah), origin: "player") } }`. Тап (haptic остаётся) и `accessibilityAction` вызывают `open()`. `MiniPlayerSlot` (:17) не трогать.
  2. `MushafScreen.swift:76-77`: передать `onOpen: { goToPlaying(mini) }`.
  3. `MushafContent+Actions.swift`: `func goToPlaying(_ mini: MiniPlayerUi) { let ref = AyahRef(Int(mini.surah), Int(mini.ayah)); let target = Int(MushafPages.shared.pageOf(surah: Int32(ref.surah), ayah: Int32(ref.ayah))); lastManualTurn = .distantPast; withQhAnimation(QhMotion.gentle) { current = target; flash = ref } }`.
  4. Подпись VoiceOver «Открыть плеер» пока остаётся. Она неточна (действие листает страницу) до листа звука для мусхафа в волне 2 — записать в FIXLIST как известное.
- **Файлы:** `iosApp/iosApp/Features/Shell/MiniPlayerSlot.swift`, `iosApp/iosApp/Features/Mushaf/MushafScreen.swift`, `iosApp/iosApp/Features/Mushaf/MushafContent+Actions.swift`.
- **Android:** нет.
- **Приёмка:**
  - Режим «Страницы», воспроизведение, перелистнуть, тап по пилюле: мусхаф возвращается к звучащему аяту, подсветка около 1,5 с, «Назад» ведёт туда же, куда до тапа.
  - На корне «Корана» тап открывает ридер, как раньше.
  - VoiceOver-действие листает и ничего не кладёт в стек.
  - Во время «Проверьте себя» пилюли нет.
- **Усилие:** XS–S. **Риск:** низкий.

#### W1-R1. Router: deep link очищает все стеки, IosFeatures, настройки в стеке «Корана»
Объединяет A3, A4 и B1: все трое правят `Router.open(url:)`. Сюда же перенесены комментарии Router из E1 и C3, чтобы `Router.swift` правила одна задача.
- **Находки:** IA-4, ENG-10, IA-7, USAGE-3, USAGE-4, PROGRESS-8, IA-11 (часть), решение 8.
- **Зачем:**
  - Ссылки plan/quiz/khatm/settings меняют только свой стек, и урок остаётся висеть на «Коране» (два экрана урока).
  - У iOS нет файла скрытых входов, как `Features.kt`.
  - Ссылки не должны открывать скрытые экраны.
  - Настройки после решения 8 живут только на «Коране».
- **Сейчас:**
  - `Router.swift:247-283` `open(url:)`: комментарий :248 обещает сброс всего, а код этого не делает.
  - `openStack` :238-245 ставит `lessonPath`.
  - khatm :275, drill :276, analytics :278.
  - :111 — комментарий про `ComingSoon`; :211 — комментарий goHome «Lesson "To home"».
  - Swift-флагов нет. Отправителей ссылок khatm/analytics/settings в релизе нет: виджет шлёт lesson, напоминания — lesson/reader. `capture_ios.sh` их не использует.
- **Меняем:**
  1. **Новый файл** `iosApp/iosApp/App/IosFeatures.swift` (синхронизированные группы, pbxproj не трогать):
     ```swift
     /// Switches for parts of the iOS interface that are hidden, not deleted: the iOS mirror of
     /// composeApp/src/androidMain/kotlin/tj/app/quran_todo/ui/Features.kt (same names in camelCase). Routes, view models, Room data and
     /// the backup format stay; turning a switch on brings the entrance back. Keep the two files in step.
     /// AYAH_CARD_STYLE has no iOS counterpart. Notes are under no switch on either platform.
     /// The Tanzil translation editions are hidden on iOS in Kotlin, see
     /// composeApp/src/iosMain/kotlin/tj/app/quran_todo/data/translation/TranslationPlatform.ios.kt (owner decision 11).
     enum IosFeatures {
         /// READING_PLAN. Off: no quiet row "Reading plan" on the Lesson tab, and quranhifz://khatm opens the Lesson tab.
         /// Unlike Android, the khatm card stays for a person who already has a khatm (owner decision 2, 25.11.2026),
         /// and the seasonal Ramadan card is not touched (decision pending).
         static let readingPlanEntry = false
         /// HARD_DRILL_FROM_LESSON. Off: the lesson summary offers "Check yourself" and the main button only.
         static let hardDrillFromLesson = false
         /// HARD_DRILL_FROM_ANALYTICS. Off: the hardest places of "In detail" have no "Train" button.
         static let hardDrillFromAnalytics = false
         /// PROGRESS_DETAILS. Off: no row "In detail" on Progress; quranhifz://analytics opens the Progress tab.
         static let progressDetails = false
     }
     ```
  2. `Router.swift`: `private func clearAllStacks() { quranPath = []; lessonPath = []; progressPath = [] }` с комментарием «A deep link drops every stack (and, once the lesson is a fullScreenCover, the lesson cover too).»
  3. `open(url:)`: `clearAllStacks()` — первой строкой каждого распознанного case. В `reader` — после `guard let surah = numbers.first else { return false }`. Затем:
     - lesson → `selectedTab = .quran; quranPath = [.lesson]` (лишний `lessonPath = []` убрать);
     - reader → `openReader(…, in: .quran)` (лишний `quranPath = []` убрать);
     - quran / progress → выбрать вкладку;
     - plan, quiz → `selectedTab = .lesson; lessonPath = [...]`;
     - khatm → `selectedTab = .lesson; lessonPath = IosFeatures.readingPlanEntry ? [.khatm(pickTarget: false)] : []`;
     - analytics → `selectedTab = .progress; progressPath = IosFeatures.progressDetails ? [.progressDetails] : []`;
     - drill → без флага, как на Android: вход из «Трудных мест» остаётся. Это расхождение с текстом IOS_REVIEW.md:132 записать в комментарии;
     - settings/downloads/about/sources → `openStack(...)`;
     - DEBUG tafsir → тоже `clearAllStacks()`.
  4. `openStack`: `selectedTab = .quran; quranPath = routes`, в asyncAfter `if quranPath != routes { quranPath = routes }`. Комментарий: «Settings and its children live on the Quran tab (owner decision 8): pushed after the tab stacks exist (a path set during launch is dropped).»
  5. Комментарий :111 → `/// THE routing table: every route maps to its screen here; nothing else needs to change to plug a new screen in.`
  6. Комментарий :211 → «Lesson "Done": … (wave 2 will return to where the lesson was opened)». Само поведение `goHome()` не менять.
  7. `composeApp/src/androidMain/kotlin/tj/app/quran_todo/ui/Features.kt:5`: «iOS has its own screens» → «iOS has its own screens; their switches are mirrored in iosApp/iosApp/App/IosFeatures.swift (keep both in step)». Только комментарий.
- **Файлы:** `iosApp/iosApp/App/IosFeatures.swift` (новый), `iosApp/iosApp/App/Router.swift`, `composeApp/src/androidMain/kotlin/tj/app/quran_todo/ui/Features.kt`.
- **Android:** нет (только комментарий).
- **Приёмка (симулятор, `xcrun simctl openurl booted …`):**
  - Урок открыт на «Коране», затем `quranhifz://plan` → «Урок» → «Мой план»; «Коран» на корне.
  - `quranhifz://settings`, `quranhifz://sources`, `quranhifz://downloads` → настройки во вкладке «Коран», «Назад» на корень, стек «Урока» не меняется.
  - `quranhifz://reader/2/255` → ридер на «Коране», другие стеки пусты.
  - `quranhifz://reader` без номера → false, стеки не тронуты.
  - `quranhifz://khatm` → корень «Урока».
  - `quranhifz://analytics` → корень «Прогресса».
  - `quranhifz://drill` → тренировка.
  - `quranhifz://lesson` и напоминания работают, как раньше.
  - Временное включение флагов возвращает прежнее поведение.
  - Debug и Release собираются без новых предупреждений.
- **Усилие:** S. **Риск:**
  - Ссылки plan/quiz/khatm/settings посреди урока или проверки мусхафа закрывают их без вопроса. В 2.0.x такие ссылки никто не отправляет.
  - У человека с активным хатмом `quranhifz://khatm` открывает корень «Урока» (там его карточка), а не экран хатма. Это осознанное отступление.
  - Защита от двойного push 0,35 с сохраняется.

#### W1-A5. Строка «Оценить приложение»
- **Находки:** GAP-4.
- **Зачем:** сейчас строки в настройках нет, потому что id пустой. Появится ручной путь к отзыву.
- **Сейчас:** `SettingsSupport.swift:34-35` `static let appStoreId = ""`; :47-49 `reviewURL`. `SettingsScreen.swift:173-178` показывает строку только при `reviewURL != nil`; комментарий :173 «appears once the app has an App Store id».
- **Меняем:**
  - `SettingsSupport.swift:35` → `static let appStoreId = "6797550498"`; комментарий :34 → `/// The App Store id of the app (App Store Connect); the rate row opens its write-review page.`
  - `SettingsScreen.swift:173` → «The rate row opens the App Store write-review page.»
  - По желанию: в `SettingsLinks.open` использовать `UIApplication.shared.open(url, options: [:]) { ok in … }` и показывать `storeUnavailable` при неудаче. Только если это около одной строки.
- **Файлы:** `iosApp/iosApp/Features/Settings/SettingsSupport.swift`, `iosApp/iosApp/Features/Settings/SettingsScreen.swift`.
- **Android:** нет.
- **Приёмка:** в «О приложении» видна строка «Оценить приложение»; на устройстве или в TestFlight открывается страница отзыва (id 6797550498); `grep appStoreId` показывает одно значение.
- **Усилие:** XS. **Риск:** страница существует только после публикации 2.0.0.

#### W1-A6. Английские метки VoiceOver: Loading, Close
- **Находки:** COPY-10. Удаление `ComingSoon.swift` и `MushafReactions.swift` перенесено в E1.
- **Зачем:** при загрузке «Корана» VoiceOver на любом языке восемь раз говорит «Loading»; закрытие листа «Добавить суру» в онбординге озвучивается «Close».
- **Сейчас:** `Skeleton.swift:50-64` `SkeletonRow` с `.accessibilityLabel("Loading")`; `QuranTab.swift:139` — 8 строк. `Sheets.swift:54` `closeLabel ?? "Close"`; единственный вызов без метки — `OnboardingSteps.swift:431`. В `A11yCopy.kt:9-49` есть `sheetClose`, ключа загрузки нет.
- **Меняем:**
  1. `A11yCopy.kt` (общий Kotlin): последнее поле `/** VoiceOver (read by iOS only): a list that is still loading, one element for the whole placeholder. */ val loading: String`. RU «Загрузка», EN «Loading», TG «Бор карда мешавад», UZ «Yuklanmoqda», TR «Yükleniyor».
  2. `SkeletonRow`: `var label: String? = nil`. Если label есть — `.accessibilityElement(children: .ignore).accessibilityLabel(label)`, иначе `.accessibilityHidden(true)`. Литерал `"Loading"` удалить.
  3. `QuranTab.swift:139`: `SkeletonRow(label: i == 0 ? copy.a11y.loading : nil)`.
  4. `OnboardingSteps.swift:431`: `closeLabel: copy.a11y.sheetClose`.
  5. `Sheets.swift`: `@Environment(Copy.self) private var copy: Copy?`, метка `closeLabel ?? copy?.a11y.sheetClose ?? ""`. Если не соберётся — сделать `closeLabel` обязательным при `onClose`.
- **Файлы:** `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/i18n/A11yCopy.kt`, `iosApp/iosApp/DesignSystem/Components/Skeleton.swift`, `iosApp/iosApp/Features/Home/QuranTab.swift`, `iosApp/iosApp/DesignSystem/Components/Sheets.swift`, `iosApp/iosApp/Features/Onboarding/OnboardingSteps.swift`.
- **Android:** общий Kotlin, новое поле; Android его не читает, поведение не меняется.
- **Приёмка:**
  - `compileKotlinIosSimulatorArm64`, `testDebugUnitTest`, `assembleDebug` проходят.
  - `grep -rn '"Loading"\|"Close"' iosApp/iosApp` пуст вне DesignCatalog и превью.
  - VoiceOver (RU): «Загрузка» один раз; кнопка xmark в «Добавить суру» — «Закрыть панель».
- **Усилие:** S. **Риск:** низкий; TG/UZ показать носителям.

#### W1-A7. Образец виджета на языке устройства
- **Находки:** GAP-5.
- **Зачем:** в галерее виджет «Урок дня» показывает английский образец на любом языке, и даже он расходится с текстами приложения.
- **Сейчас:** `WidgetModel.swift:30-35` `static let sample` с обычными String; `QuranHifzWidget.swift:12, :15` отдают `.sample`; в `Localizable.xcstrings` 2 ключа.
- **Меняем:**
  1. `static var sample: LessonSnapshot { LessonSnapshot(title: String(localized: "Today’s lesson · ~12 min"), detail: String(localized: "New: An-Naba 1–5 · 2 reviews"), streak: String(localized: "7 days in a row"), action: String(localized: "Start lesson")) }`.
  2. `Localizable.xcstrings` — 4 ключа, state translated:

     | Ключ | ru | tg | uz | tr |
     |---|---|---|---|---|
     | Today’s lesson · ~12 min | Урок дня · ~12 мин | Дарси рӯз · ~12 дақ. | Kunlik dars · ~12 daq | Günün dersi · ~12 dk |
     | New: An-Naba 1–5 · 2 reviews | Новое: Ан-Наба 1–5 · 2 повторения | Нав: Набаъ 1–5 · 2 такрор | Yangi: Naba’ 1–5 · 2 ta takror | Yeni: An-Naba 1–5 · 2 tekrar |
     | 7 days in a row | 7 дней подряд | 7 рӯз пай дар пай | 7 kun ketma-ket | 7 gün üst üste |
     | Start lesson | Начать урок | Оғози дарс | Darsni boshlash | Derse başla |

     Палитру и `configurationDisplayName` не трогать.
- **Файлы:** `iosApp/QuranHifzWidget/WidgetModel.swift`, `iosApp/QuranHifzWidget/Localizable.xcstrings`.
- **Android:** нет.
- **Приёмка:** галерея виджета на ru/en/tr/uz/tg показывает переведённый образец; записанный приложением снимок показывается как раньше; в xcstrings 6 ключей, виджет собирается.
- **Усилие:** S. **Риск:** язык образца — язык устройства, а не приложения; это ожидаемо.

#### W1-A8. Номер аята в простом круге
- **Находки:** VISUAL-1, решение 12.
- **Сейчас:** `Ornaments.swift:280-326` `AyahRosette`: Canvas рисует 8 круглых лепестков и центральный круг. Мест вызова 8 (ридер, лист аята, плеер, «Новое», `HifzRosette`, отладка).
- **Меняем:** только тело `AyahRosette`, имя и параметры те же.
  - `let r = radius * 0.82`; `gc.fill(circle(center, r), with: .color(c.goldContainer))`; `gc.stroke(circle(center, r), with: .color(c.gold.opacity(0.7)), lineWidth: 1)`.
  - Цикл лепестков удалить.
  - Точку weak, кольцо статуса, Text, анимацию и accessibility не трогать.
  - Doc: `/// An ayah number in a plain circle, ringed by the ayah's status (gold: memorizing, emerald: memorized). A terracotta dot marks a weak ayah.`
- **Файлы:** `iosApp/iosApp/DesignSystem/Components/Ornaments.swift`.
- **Android:** нет. Android-розетка в `androidMain/.../Ornaments.kt:680` остаётся; это расхождение платформ, решает владелец.
- **Приёмка:**
  - Превью и DesignCatalog: 1, 12, 255 в круге без лепестков.
  - Симулятор: ридер, лист аята, док плеера, «Новое», «Проверьте себя» (`AnswerMark` не съехала) — везде круг, трёхзначные номера помещаются.
  - Светлая и тёмная тема × 3 палитры.
  - В `AyahRosette` нет цикла по 8.
- **Усилие:** XS. **Риск:** низкий.

#### W1-B5. Переводы Tanzil не показывать на iOS
- **Находки:** ENG-11, решение 11.
- **Зачем:** Tanzil разрешает только некоммерческое использование, и владелец решил не показывать его на iOS. 2.0.1 — первая iOS-сборка, где пойдёт миграция переводов (в коде с 23.11, а 2.0.0 подана 17.11). Без фильтра миграция закрепит Tanzil как выбор.
- **Сейчас:**
  - `TranslationCatalog.kt`: `TranslationOrigin.ALQURAN_CLOUD` (:9) — 23 издания `aq(...)` (RU 7, TR 9, TG 1, EN 6); `all` :323, `editionsOf` :330, `defaultFor` :345 (вшитый QuranEnc), `legacyDefaultFor` :348.
  - Выбор: `TranslationChoice.kt` `TranslationChoiceStore.editionFor` (:52-53) — через него читают все экраны.
  - Миграция: `TranslationMigration.kt:58-63` `pinOldDefaults` закрепляет legacy-умолчания (для ru/en/tr/tg это Tanzil); запуск `TranslationMigrationStartup.kt:20-32`.
  - На iOS издания видны в `TranslationViews.swift:60, :75`, «Источники» `SourcesData.kt:66`, «Загрузки» `DownloadsViewModel.kt:397`.
  - Тесты `TranslationCatalogTest.kt:165-187` проверяют полный состав `editionsOf`/`otherLanguages`: их семантику менять нельзя.
- **Меняем:**
  1. Новые файлы:
     - commonMain `data/translation/TranslationPlatform.kt`: `internal expect val hiddenTranslationOrigins: Set<TranslationOrigin>`. KDoc: «Sources whose editions this build does not offer. iOS: Tanzil (alquran.cloud), owner decision 11 of 25.11.2026 — non-commercial use only. Android: none.»
     - androidMain `TranslationPlatform.android.kt` = `emptySet()`.
     - iosMain `TranslationPlatform.ios.kt` = `setOf(TranslationOrigin.ALQURAN_CLOUD)`.
  2. `TranslationCatalog.kt` (после :351), не меняя `all`/`editionsOf`/`otherLanguages`: `val hiddenOrigins`, `fun isOffered(edition)`, `fun offeredEditionsOf(language)` (без параметра hidden — SKIE не раскрывает значения по умолчанию), `val offered`, `fun replacementFor(edition, hidden = hiddenOrigins)` — при скрытом источнике возвращает `defaultFor(edition.language)`.
  3. `TranslationChoice.kt`: последний параметр `TranslationChoiceStore` — `private val hidden: Set<TranslationOrigin> = emptySet()`. `editionFor` → `byKey(stored()[language.code])?.let { replacementFor(it, hidden) } ?: defaultFor(language)`. `choices()`, `select()`, `restore()` не менять: в копии остаётся настоящий выбор, и Android его восстановит. `TranslationChoice.store` передаёт `hidden = TranslationCatalog.hiddenOrigins`.
  4. `TranslationMigration.kt`: последний параметр `hidden = emptySet()`. В `pinOldDefaults`: `if (legacy.origin !in hidden) choices.select(language, legacy)`.
  5. **Очистка не в одноразовой миграции.** Отдельный публичный `suspend fun removeHidden()` (в `TranslationMigration` или `object HiddenTranslationsCleanup`) вызывается в `TranslationMigrationStartup.start` после `runQuietly` **на каждом старте, вне флага isDone**.
     - При пустом `hidden` сразу `return`, до вызова `dao.countsByEdition()`.
     - Иначе `countsByEdition()` → ключи с `byKey(key)?.origin in hidden` → `deleteByLanguage`, `deleteNotesByEdition`, `versions.forget`.
     - Если в очереди загрузок висит задание Tanzil, удалить и его.
     - Ошибки ловить, как в `runQuietly`.
  6. `TranslationMigrationStartup.kt` передаёт `hidden = TranslationCatalog.hiddenOrigins`.
  7. `SourcesData.kt:66` и `DownloadsViewModel.kt:397`: `TranslationCatalog.all` → `TranslationCatalog.offered`. Строка «Tanzil Quran Text» и заметка TanzilTerms остаются: это арабский текст, условия другие.
  8. Тесты:
     - `TranslationChoiceTest`: store с `hidden = setOf(ALQURAN_CLOUD)` и `{"ru":"ru.abuadel","en":"en","tr":"qc:210"}` даёт `qe:russian_rwwad`, `qe:english_saheeh`, `qc:210`; `choices()` возвращает исходные ключи.
     - `TranslationCatalogTest`: `replacementFor` для каждого aq-издания даёт `defaultFor` того же языка.
     - `BundledEditionsRepositoryTest`: aq-языки не закреплены, uz закреплён **ключом `"uz"`** (legacy qc:55 Sodiq), строки Room `"ru"` и `"ru.abuadel"` удалены через `removeHidden`.
  9. Swift `TranslationViews.swift:60, :75`: `editionsOf(language:)` → `offeredEditionsOf(language:)`.
- **Файлы:**
  - `composeApp/src/commonMain/kotlin/tj/app/quran_todo/data/translation/{TranslationPlatform,TranslationCatalog,TranslationChoice,TranslationMigration,TranslationMigrationStartup}.kt`
  - `composeApp/src/androidMain/kotlin/tj/app/quran_todo/data/translation/TranslationPlatform.android.kt`
  - `composeApp/src/iosMain/kotlin/tj/app/quran_todo/data/translation/TranslationPlatform.ios.kt`
  - `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/about/SourcesData.kt`
  - `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/downloads/DownloadsViewModel.kt`
  - `composeApp/src/commonTest/kotlin/tj/app/quran_todo/data/translation/{TranslationChoiceTest,TranslationCatalogTest}.kt`
  - `composeApp/src/androidUnitTest/kotlin/tj/app/quran_todo/data/BundledEditionsRepositoryTest.kt`
  - `iosApp/iosApp/Features/Translation/TranslationViews.swift`
- **Android:** общий код, поведение не меняется: множество пустое, новые параметры по умолчанию пустые, очистка сразу выходит.
- **Приёмка:**
  - `testDebugUnitTest` зелёный (старые и новые тесты), `compileKotlinIosSimulatorArm64` собирается.
  - iOS (RU), лист «Перевод»: в «Русском» только «Руввод»; English — Saheeh (QuranEnc), Abdel Haleem, Taqi Usmani; Türkçe — 5 изданий; Тоҷикӣ — 2; O‘zbek — 4. Нет Кулиева, Абу Аделя, Elmalılı, Оятӣ, Yusuf Ali.
  - «Источники»: нет строк api.alquran.cloud у переводов, «Tanzil Quran Text» на месте.
  - Обновление с 2.0.0, где выбран «Абу Адель»: под аятом «Руввод», отмечен «Руввод», в «Загрузках» нет Tanzil.
  - Копия с iOS восстанавливает «Абу Аделя» на Android.
  - Android-эмулятор: все издания на месте.
- **Усилие:** M. **Риск:**
  - Видимая потеря выбора (в русском одно издание).
  - Удаление строк Room необратимо, но эти данные скачаны из сети и больше не показываются. Поэтому нужен поэтапный выпуск и проверка обновления (E6).
  - Текст приватности `TrustCopy.kt:73/131/189` («переводы … api.alquran.cloud») на iOS становится неточным — задача волны 2, не блокер.

#### W1-C1. HomeCopy: «+N» словами, «пройдено», «Слушать», «Вы читали»
- **Находки:** COPY-3, COPY-4, COPY-9.
- **Зачем:**
  - «Старое: Аль-Филь 1–5 +1» склеивается вне Copy, и VoiceOver читает «плюс один». Склейка есть в двух местах: карточка «Урока» и полоса урока на «Коране».
  - «Учу, выучено 40%» называет «выученным» то, что по коду «пройдено».
  - Мини-плеер говорит «Играть».
  - Раздел истории «Недавние» путается с термином урока «Недавнее».
- **Сейчас:** `HomeCopy.kt` — `lessonOldPattern` :39, `lessonOld` :140, `passageCountLabel` :231-237; значения RU :283/:301/:326/:334, EN :361/:379/:404/:412, TG, UZ, TR. `LessonCardView.swift:145-157` (склейка :152, метка :142). `LessonStrip.kt:53` — вторая склейка; полоса показывается в `QuranTabParts.swift` (около :31-60). Тест `FinalQaFixesTest.kt:24, :29`.
- **Меняем:**
  1. `HomeCopy.kt`: поле `lessonOldMorePattern` после `lessonOldPattern` (KDoc: «`{range}` is the first old passage, `{passages}` how many more: the full phrase for screen readers»). Значения: RU «Старое: {range} и ещё {passages}», EN «Old: {range} and {passages} more», TG «Кӯҳна: {range} ва боз {passages}», UZ «Eski: {range} va yana {passages}», TR «Eski: {range} ve {passages} daha». Функции `lessonOldShort(range, more)` (видимая строка «… +N») и `lessonOldMore(range, more)` (через `passageCountLabel`).
  2. `learningPercentPattern`: RU «Учу, пройдено {n}%», EN «Learning, {n}% covered», TG «Аз бар мекунам, {n}% гузашта», UZ «Yodlayapman, {n}% o‘tilgan», TR «Ezberliyorum, %{n} geçildi». KDoc :93 — «covered».
  3. `play`: RU «Слушать», UZ «Tinglash»; EN/TG/TR не менять.
  4. `recent`: RU «Вы читали», EN «Recently read»; TG/UZ/TR не менять.
  5. `LessonStrip.kt:53` → `copy.lessonOldShort(range, line.count - 1)`. В `LessonStripUi` поле `val spoken: String` (по умолчанию = text; для строки `.old` — `lessonOldMore`).
  6. `LessonCardView.swift`: видимая строка через `h.lessonOldShort(range:more:)`; `static func spoken(_:copy:)` для `.old` даёт `lessonOldMore` (+ « · listenedBadge»); `.accessibilityLabel(Self.spoken(...))`. Комментарий :127.
  7. `QuranTabParts.swift` (полоса урока): `.accessibilityLabel(strip.spoken)` на `Text(strip.text)`.
  8. Тесты: `FinalQaFixesTest` :24 «Учу, пройдено 40%», :29 «Learning, 40% covered», тест переименовать в `…CoveredShare`. Новые проверки: `lessonOldMore("Аль-Филь 1–5", 1) == "Старое: Аль-Филь 1–5 и ещё 1 отрывок"`, «3 отрывка», `lessonOldShort("X", 0) == "Старое: X"`, нет `{`/`}` ни в одном языке. Обновить `LessonStripTest`, если нужно.
  9. Записи в GLOSSARY делает E7.
- **Файлы:** `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/i18n/HomeCopy.kt`, `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/home/LessonStrip.kt`, `iosApp/iosApp/Features/Home/LessonCardView.swift`, `iosApp/iosApp/Features/Home/QuranTabParts.swift`, `composeApp/src/androidUnitTest/kotlin/tj/app/quran_todo/ui/home/FinalQaFixesTest.kt`, `composeApp/src/androidUnitTest/kotlin/tj/app/quran_todo/ui/home/LessonStripTest.kt`.
- **Android:** **намеренно общее.** На Android меняются заголовок истории (RU «Вы читали», EN «Recently read»), TalkBack-метка мини-плеера (RU «Слушать», UZ «Tinglash») и значение строки суры («пройдено»). Видимая строка «Старое … +N» на Android та же. Нужно действие владельца 2.
- **Приёмка:**
  - В Swift нет склейки `"+\("`.
  - Тесты `*FinalQaFixesTest*`, `*LessonStripTest*`, `*GlossaryCopyTest*` зелёные.
  - VoiceOver (RU): на карточке «Урока» и на полосе «Корана» — «Старое: … и ещё 1 отрывок»; строка суры — «Учу, пройдено N%»; мини-плеер — «Слушать»/«Пауза»; раздел — «Вы читали».
- **Усилие:** S. **Риск:** низкий. TG `passageCountLabel` = «қисм», а по GLOSSARY отрывок — «порча»: отдать носителям.

#### W1-C2. Подсказка «Недавнее» без «выучили»
- **Находки:** COPY-2.
- **Сейчас:** `LessonCardCopy.kt` `recentHint` RU :33 «Недавнее — то, что вы выучили за последние дни», EN :41, TG :49, UZ :57, TR :65; KDoc :19-20.
- **Меняем:**
  - RU «Недавнее — новые отрывки, пока их повторяют по графику»;
  - EN «Recent — new passages, reviewed on a schedule until they settle»;
  - TG «Навакак — порчаҳои нав, ки то мустаҳкам шудан аз рӯи ҷадвал такрор мешаванд»;
  - UZ «Yaqinda — yangi parchalar, ular jadval bo‘yicha takrorlanadi»;
  - TR «Yakın zamanda — yeni bölümler, programa göre tekrar edilir».

  KDoc: «what "Recent" means (new passages on the review ladder)». `oldHint` не трогать. GLOSSARY:42 правит E7.
- **Файлы:** `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/i18n/LessonCardCopy.kt`.
- **Android:** **намеренно общее**: `LessonCard.kt:232` покажет новый текст.
- **Приёмка:** `grep "выучили за последние" composeApp` пуст; `*GlossaryCopyTest*` зелёный; на iOS строка не обрезается при Dynamic Type XXL.
- **Усилие:** XS. **Риск:** минимальный.

#### W1-C6. inkTertiary в светлой теме: контраст 4,6:1
- **Находки:** COPY-11 (часть про inkTertiary; часть про gold — волна 2).
- **Сейчас:** `QhColors.swift:100` `inkTertiary: pick(0xFF8B938E, 0xFF76837C)` — 2,8–3,1:1 на светлых фонах; комментарий :55.
- **Меняем:**
  - `pick(0xFF68706B, 0xFF76837C)`: 4,56–5,02 на bg/surface/readerBg; тёмная тема не меняется.
  - Комментарий: «Metadata, placeholders, icons; ≥4.5:1 on bg and surface in light mode».
  - Если найдётся текст `inkTertiary` на `surfaceMuted` (4,25), `surfaceStrong` (3,87) или `goldContainer` (4,15) — такие места перевести на `inkSecondary`.
  - Запись в `docs/redesign/A11Y_FINDINGS.md` (iOS): старое и новое значение, контраст по палитрам.
- **Файлы:** `iosApp/iosApp/DesignSystem/QhColors.swift`, `docs/redesign/A11Y_FINDINGS.md`.
- **Android:** нет (Android `QhColors.kt:82` не трогать).
- **Приёмка:** значения в :100 как выше; светлая тема × 3 палитры — иерархия ink > inkSecondary > inkTertiary различима; Accessibility Inspector показывает ≥4,5:1 на подписи в ридере; CheckDot и чипы не стали тяжёлыми (скриншот до/после).
- **Усилие:** S. **Риск:** третий уровень серого ближе ко второму.

#### W1-D2. Строки под кольцом: без второго процента
- **Находки:** PROGRESS-2, VISUAL-7.
- **Сейчас:** `RingHero.swift:106` `planRingLine(...)` («Джуз Амма: 75 из 564 · 13 %»), :108 `wholeQuranLine` («Весь Коран: 17 из 6236 · выучено 13»); комментарии :92-93, :105. Шаблоны в `ProgressCopy.kt:119-125`; их использует и Android.
- **Меняем:**
  1. `ProgressCopy.kt` после :125 добавить две функции через `when (language)`, старые не трогать:
     - `planRingCoveredLine(scope, covered, total)`: RU «$s: пройдено $covered из $total», EN «$s: $covered of $total covered», TG «$s: $covered аз $total гузашт», UZ «$s: $total ta oyatdan $covered tasi o‘tildi», TR «$s: $covered / $total geçildi».
     - `wholeQuranCoveredLine(covered, total, learned)`: голова RU «Весь Коран: пройдено $covered из $total», EN «Whole Quran: $covered of $total covered», TG «Тамоми Қуръон: $covered аз $total гузашт», UZ «Butun Qur‘on: $total ta oyatdan $covered tasi o‘tildi», TR «Bütün Kur'an: $covered / $total geçildi». Хвост « · выучено $learned» / «memorized» / «аз бар шуд» / «yodlangan» / «ezberlenen» только при learned > 0.
  2. `RingHero.swift:106, :108` → новые функции; комментарии без «· 2 %».
  3. `ProgressCopyTest.kt`: нет «%» ни в одном языке; RU «Джуз Амма: пройдено 10 из 564»; `(17, 6236, 0)` без « · »; RU `(17, 6236, 13)` = «Весь Коран: пройдено 17 из 6236 · выучено 13»; UZ содержит «ta oyatdan».
- **Файлы:** `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/i18n/ProgressCopy.kt`, `iosApp/iosApp/Features/Progress/RingHero.swift`, `composeApp/src/androidUnitTest/kotlin/tj/app/quran_todo/ui/progress/ProgressCopyTest.kt`.
- **Android:** общий код только добавлен, Android его не вызывает. Строки под кольцом на iOS и Android теперь разные — осознанное расхождение до решения о паритете.
- **Приёмка:** `*ProgressCopyTest*` зелёный; на симуляторе «Джуз Амма: пройдено 75 из 564» без процента и «Весь Коран: …» (без «выучено», пока 0); строка без плана не изменилась; на Android строки прежние.
- **Усилие:** S. **Риск:** низкий.

#### W1-D5. «Автопереход» скрыт, пока повторяется отрывок
- **Находки:** READ-2 (немедленная часть).
- **Сейчас:** `PlayerDockBody.swift:30-34` переключатель виден всегда, а в режиме отрывка он не работает (`ReaderPlaybackSequence.kt:85-94`).
- **Меняем:** `if !practice.rangeEnabled { QhCard(padding: 0) { QhSwitchRow(...) } }`. На VStack — `.qhAnimation(QhMotion.gentle, value: practice.rangeEnabled)` (или `.transition(.opacity)` на карточке). Doc :4-5 дополнить. Сохранённое значение не трогать.
- **Файлы:** `iosApp/iosApp/Features/Player/PlayerDockBody.swift`.
- **Android:** нет.
- **Приёмка:**
  - В режимах «Нет» и «Аят» строка видна.
  - «Отрывок» без «Начать повтор» — видна.
  - После «Начать повтор» плавно скрывается.
  - «Остановить» — возвращается с прежним значением.
  - «Повторить этот аят» тоже скрывает строку.
  - Reduce Motion — без анимации.
- **Усилие:** XS. **Риск:** минимальный.

#### W1-E1. Удалить мёртвый код, закрыть Kotlin-отладку в релизе
- **Находки:** ENG-8, COPY-10 (ComingSoon), ENG-1 (Kotlin-часть).
- **Сейчас:**
  - `Features/Shell/ComingSoon.swift` (английское «Coming in …») и `Features/Mushaf/MushafReactions.swift` нигде не используются.
  - `IosDebugSeed.kt`, `IosServicesDebug.kt` (в том числе отдаёт DownloadsService с удалением), `IosPlaybackDebug.kt` — без защиты в релизе.
  - Устаревшие `TODO(IOS-S2)`: `IosPlatformStubs.kt:59, :76`, `IosUiPlatformModule.kt:25-26`.
  - Образец защиты — `DatabaseBuilder.kt:6, :25, :27`.
- **Меняем:**
  1. Удалить оба Swift-файла (pbxproj не трогать). Комментарий `Router.swift:111` правит R1.
  2. `IosDebugSeed.kt`: `import kotlin.native.Platform`, `@OptIn(kotlin.experimental.ExperimentalNativeApi::class)`; первая строка `passOnboarding()` и `seed()` — `if (!Platform.isDebugBinary) return`.
  3. `IosPlaybackDebug.kt`: то же. `play()` → `return false`, `status()` → `return ""`, остальные — `return` (однострочники переписать в блочную форму).
  4. `IosServicesDebug.kt`: `private val koin get() = KoinPlatform.getKoin().also { check(Platform.isDebugBinary) { "debug only" } }`; тот же `check` в начале `surahRequest()`.
  5. `IosPlatformStubs.kt:58-59` → `// The iOS side of the platform interfaces of the UI layer that need no Swift service: Hijri dates and backup files.`; :76 удалить TODO. `IosUiPlatformModule.kt:25-26` → `/** The iOS bindings of the platform interfaces that sharedUiModule needs; the Swift services are registered by ServicesBootstrap. */`.
- **Файлы:** `iosApp/iosApp/Features/Shell/ComingSoon.swift`, `iosApp/iosApp/Features/Mushaf/MushafReactions.swift`, `composeApp/src/iosMain/kotlin/tj/app/quran_todo/bridge/IosDebugSeed.kt`, `composeApp/src/iosMain/kotlin/tj/app/quran_todo/ui/playback/IosPlaybackDebug.kt`, `composeApp/src/iosMain/kotlin/tj/app/quran_todo/ui/platform/IosServicesDebug.kt`, `composeApp/src/iosMain/kotlin/tj/app/quran_todo/ui/platform/IosPlatformStubs.kt`, `composeApp/src/iosMain/kotlin/tj/app/quran_todo/di/IosUiPlatformModule.kt`.
- **Android:** нет.
- **Приёмка:**
  - `grep -rn "ComingSoon\|MushafReactions\|TODO(IOS-S2)" iosApp composeApp/src` пуст (кроме комментария Router до слияния R1).
  - Debug с `-qhSeedDemo YES` заполняет данные: `isDebugBinary` в Debug-сборке Xcode = true, иначе сломается E9.
  - Release-симулятор собирается, мусхаф листается, «Перейти» работает.
  - `assembleDebug` проходит.
- **Усилие:** XS. **Риск:** низкий.

---

### Пакет 2

#### W1-B2. «Урок»: без шестерёнки и без «Плана чтения» для новых
- **Находки:** IA-7, USAGE-3, PROGRESS-11, LOOP-9, IA-11, решения 2 и 8. **Зависит от R1.**
- **Сейчас:** `LessonTab.swift:17-19` `actions:` с шестерёнкой, doc :4-5. `KhatmHomeCards.swift:19-24` — KhatmCard при `state != nil`; :25-29 — RamadanCard по сезону; :30-32 — `ReadingPlanEntry` при `state == nil`.
- **Меняем:**
  1. `LessonTab.swift`: удалить аргумент `actions:` целиком (по умолчанию `EmptyView`, `TopBars.swift:84-87`). Doc: «greeting + "Lesson of the day" (settings live on the Quran tab only, owner decision 8), the lesson card, the plan row, the "Check" row and the khatm card of a person who has one».
  2. `KhatmHomeCards.swift:30`: `if ui.state == nil && IosFeatures.readingPlanEntry {`. KhatmCard (в том числе завершённый хатм с «новой целью») и RamadanCard не трогать. Doc: «The quiet row is hidden by IosFeatures.readingPlanEntry; the card of an existing khatm stays.»
  3. Вызов `KhatmHomeCards` и его VStack не менять, **из body не возвращать EmptyView**: на EmptyView не выполняются `.task` и `.animation`. Если на SE или 16 Pro заметен зазор x2 внизу — в `KhatmHomeCards` сделать `VStack(spacing: QhSpacing.x3)` без внешнего отступа.
- **Файлы:** `iosApp/iosApp/Features/Home/LessonTab.swift`, `iosApp/iosApp/Features/Khatm/KhatmHomeCards.swift`.
- **Android:** нет. На Android READING_PLAN=false скрывает и активную карточку, и Рамадан; на iOS по решению 2 карточка остаётся у тех, у кого хатм есть. Осознанное расхождение.
- **Приёмка:**
  - Чистая установка: на «Уроке» нет шестерёнки и «Плана чтения», вне Рамадана нет карточек.
  - Debug-сид `qhSeedKhatm = true`: карточка хатма видна, «Читать», «Отметить» и переход работают.
  - На «Коране» шестерёнка на месте.
  - PlanRow «Изменить» ведёт в «Мой план»; при noPlan, паузе и завершённом плане — кнопка карточки.
  - Нет пустого зазора (SE, 16 Pro).
  - VoiceOver не находит «Настройки» на «Уроке».
- **Усилие:** XS. **Риск:** если план пройден, а повторения идут, видимого входа в план на «Уроке» нет (остаются «Прогресс» и настройки на «Коране»). Закрыть в волне 2 вместе с IA-6.

#### W1-B3. «Прогресс»: без «Подробно» и иконки отчёта, строка «Слабее всего»
- **Находки:** USAGE-4, PROGRESS-8, IA-9, PROGRESS-9, решение 9. **Зависит от R1 и D2** (оба правят `ProgressCopy.kt`).
- **Сейчас:**
  - `ProgressTab.swift:36-40` — иконка share в шапке; :112-113 и :117-135 — `ReportRows` («Подробно» и «Отчёт для устаза»); doc :19-21.
  - Лог повторений за 30 дней есть в `ProgressSources.log` (`ProgressBuilder.kt:36-37`).
  - Чистая функция `Analytics.retentionBySurah(log, today)` (`Analytics.kt:101-102`, MinRepetitions = 3, слабые первыми).
  - `AnalyticsViewModel` на вкладке брать нельзя: он читает весь лог и логирует `progress_details_opened`.
- **Меняем:**
  1. `ProgressModels.kt`: `@Immutable data class WeakSurahUi(val surah: Int, val name: String, val percent: Int, val repetitions: Int)` с KDoc; в `ProgressUi` после `hard` — `val weakestSurah: WeakSurahUi? = null`.
  2. `ProgressBuilder.kt`: в `build()` `weakestSurah = weakestSurah(s)`; `fun weakestSurah(s: ProgressSources): WeakSurahUi? = Analytics.retentionBySurah(s.log, s.today).firstOrNull()?.takeIf { it.percent < 100 }?.let { WeakSurahUi(it.id, s.nameOf(it.id), it.percent, it.repetitions) }`.
  3. `ProgressCopy.kt` после `percentText` (:149):
     - `fun weakestSurah(name, percent)`: RU «Слабее всего: $name, ${percentText(percent)}», EN «Weakest: …», TG «Аз ҳама заиф: …», UZ «Eng zaifi: …», TR «En zayıf: …»;
     - `fun weakestSurahBody()`: RU «Вспомнили с первого раза за 30 дней», EN «Recalled first time, last 30 days», TG «Бори аввал ба ёд омад, дар 30 рӯз», UZ «30 kunda birinchi marta esga tushdi», TR «Son 30 günde ilk seferde hatırlanan».
  4. `ProgressBuilderTest.kt`: null без повторений, null при 100%, выбор суры с наименьшим процентом при ≥3 повторениях.
  5. `ProgressTab.swift`:
     - удалить `actions:` (иконку); `reportOpen` и `.qhSheet` оставить;
     - `ReportRows` → `BottomRows(weakest:onOpenWeakest:onDetails:onShare:)`;
     - внутри: строка «Подробно» только `if IosFeatures.progressDetails`; затем `if let w = weakest` — `QhNavRow(title: copy.progress.weakestSurah(name: w.name, percent: w.percent), description: copy.progress.weakestSurahBody(), icon: "chart.bar", iconTint: qh.colors.primary)` → `router.openReader(Int(w.surah), origin: "progress_weakest", in: .progress)`; последней — строка отчёта;
     - doc: «the weakest surah of 30 days and the report for the teacher (its only entrance, owner decision 9); "In detail" behind IosFeatures.progressDetails».
- **Файлы:** `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/progress/ProgressModels.kt`, `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/progress/ProgressBuilder.kt`, `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/i18n/ProgressCopy.kt`, `composeApp/src/androidUnitTest/kotlin/tj/app/quran_todo/ui/progress/ProgressBuilderTest.kt`, `iosApp/iosApp/Features/Progress/ProgressTab.swift`.
- **Android:** общий код, поле и функции; Android их не читает. Иконка отчёта в шапке Android остаётся.
- **Приёмка:**
  - `testDebugUnitTest` зелёный.
  - Сид с повторениями: внизу «Слабее всего: <сура>, N%» с подписью и «Отчёт для устаза», «Подробно» нет.
  - Тап открывает суру (ридер или страницы) во вкладке «Прогресс».
  - При 100% или меньше 3 повторений строки нет.
  - В шапке нет иконки, строка отчёта открывает лист.
  - TR показывает «%58».
  - Android-экран не изменился.
- **Усилие:** M. **Риск:** окно 30 дней против 90 в «Подробно» — подпись говорит «за 30 дней».

#### W1-B4. Тренировка только из «Трудных мест»
- **Находки:** USAGE-5, IA-8, LOOP-9, PROGRESS-5. **Зависит от R1.**
- **Сейчас:** `LessonSummary.swift:25` `hardCount`, :72-82 — кнопка «Тренировать · N»; `AnalyticsScreen.swift:503-505` — кнопка «Тренировать», комментарий :22-23.
- **Меняем:**
  - `LessonSummary.swift`: `let showDrill = IosFeatures.hardDrillFromLesson && hardCount > 0` (комментарий «The drill of the hard ayahs is offered from Progress → Hard spots only (IosFeatures.hardDrillFromLesson, as Features.HARD_DRILL_FROM_LESSON)»); :72 `if showDrill || quizReady {`, :74 `if showDrill {`.
  - `AnalyticsScreen.swift:503`: `if IosFeatures.hardDrillFromAnalytics && …`; комментарий :22-23.
- **Файлы:** `iosApp/iosApp/Features/Lesson/LessonSummary.swift`, `iosApp/iosApp/Features/Progress/Analytics/AnalyticsScreen.swift`.
- **Android:** нет (на Android уже так).
- **Приёмка:** в итогах нет «Тренировать», «Проверить себя» и главная кнопка на месте; без теста нет пустой строки; «Прогресс» → «Трудные места» → «Тренировать» работает; при временно включённом `progressDetails` в «Подробно» нет кнопки.
- **Усилие:** XS. **Риск:** нет. C3 позже правит соседнюю строку :83.

#### W1-C4. Порог «Забыл»: только если трудных больше половины
- **Находки:** LOOP-1 (порог). **После A1** (`QuranModels.swift`).
- **Зачем:** в отрывке из 2 аятов одно «Трудно» даёт «Отрывок: Забыл» и откат к первому шагу.
- **Сейчас:** Kotlin `RecallGrading.kt:20` `hard * 2 >= total -> FORGOT` (KDoc :11-14); Swift `QuranModels.swift:394, :397`. iOS-проверка страницы мусхафа идёт через Kotlin `PageCheck.suggestedGrade`, поэтому вариант «только Swift» не годится.
- **Меняем:**
  1. `RecallGrading.kt:20` → `hard * 2 > total`; KDoc: «more than half hard: FORGOT; exactly half is HARD; a single hard ayah of one is FORGOT».
  2. `QuranModels.swift:397` → `hard * 2 > total`; комментарий :394 «Nothing hard: good; some (up to half): hard; more than half: forgot».
  3. Тесты:
     - `RecallGradingTest`: (4,2), (2,1), (10,5) → HARD; `moreThanHalfHardIsForgot`: (5,3), (5,5), (4,3), (2,2); `aSingleHardAyahOfOneIsForgot` (1/1); tipping point 7/3 HARD, 7/4 FORGOT, (4,2) HARD.
     - `HifzSessionTest:168` → `answerAll(hard, hard, hard, ok)` FORGOT плюс `(hard, hard, ok, ok)` HARD.
     - `RecallResultTest:43` → `session(hard, ok, hard, hard)` → `RecallResult(FORGOT, setOf(1,3,4))` плюс случай 2 из 4 → HARD.
     - `PageCheckTest` не меняется.
  4. `HardDrill.kt:32-34` KDoc: «keeps the half-or-more rule (RecallGrading.suggest now needs more than half); aligning them is a separate decision». Код не менять.
- **Файлы:** `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/hifz/RecallGrading.kt`, `iosApp/iosApp/Features/Common/QuranModels.swift`, `composeApp/src/androidUnitTest/kotlin/tj/app/quran_todo/ui/hifz/{RecallGradingTest,HifzSessionTest,RecallResultTest}.kt`, `composeApp/src/commonMain/kotlin/tj/app/quran_todo/hifz/drill/HardDrill.kt`.
- **Android:** **намеренно общее изменение логики**: урок, лист оценки, проверка страницы мусхафа. Нужны действия владельца 2 и 3.
- **Приёмка:**
  - Тесты `*RecallGradingTest*`, `*HifzSessionTest*`, `*RecallResultTest*`, `*PageCheckTest*` зелёные.
  - suggest(2,1)=HARD, (4,2)=HARD, (1,1)=FORGOT, (3,2)=FORGOT.
  - Симулятор: отрывок из 2 аятов, одно «Ошибся» → «Отрывок: Трудно»; оба → «Забыл».
- **Усилие:** S. **Риск:** мягче расписание при ровно половине. Редкий случай: сессия, сохранённая до обновления с авто-FORGOT, после обновления покажется выбранной вручную.

#### W1-D1. Карточка урока: дата вместо повтора «Урок дня», без долгого нажатия
- **Находки:** VISUAL-4, COPY-8, VISUAL-8, IA-6 (только long press). **После C1** (тот же файл).
- **Сейчас:** `LessonCardView.swift:63` `onLongPress: { router.push(.plan) }`; :65 `Text(h.lessonTitle.uppercased())` под заголовком «Урок дня»; doc :7.
- **Меняем:** :63 убрать `onLongPress`; :65 → `Text(copy.day(EpochDay.day(Date())).uppercased())` (`LessonSupport.swift:33`, `EpochDay.swift:22`); doc :7 → «The overline is today's date (the screen title already says "Today's lesson"); "My plan" is the plan row under the card.» `LessonTab.swift`, `QuranTabParts.swift:46` и `pausedCard` не трогать.
- **Файлы:** `iosApp/iosApp/Features/Home/LessonCardView.swift`.
- **Android:** нет.
- **Приёмка:** в карточке «25 НОЯБРЯ» и «~N мин»; дата на языке приложения; долгое нажатие не открывает план; строка плана открывает «Мой план»; VoiceOver читает дату; `grep onLongPress LessonCardView.swift` пуст.
- **Усилие:** XS. **Риск:** минимальный.

#### W1-D4. Контур «не начатой» суры виден в тёмной теме
- **Находки:** VISUAL-10. **После A8 и C6** (те же файлы).
- **Сейчас:** `Ornaments.swift:177` `… : c.hairline` (1,4:1 в тёмной теме); комментарий :160-161. `struct QhColors` заканчивается на :123.
- **Меняем:**
  - В `QhColors.swift` после конца struct (около :123, до `BrandTokens`): `extension QhColors { /// … var ornamentLine: Color { isDark ? inkTertiary.opacity(0.75) : hairline } }`.
  - `Ornaments.swift:177` → `c.ornamentLine`; комментарий «no status is a quiet outline (`ornamentLine`)».
- **Файлы:** `iosApp/iosApp/DesignSystem/QhColors.swift`, `iosApp/iosApp/DesignSystem/Components/Ornaments.swift`.
- **Android:** нет.
- **Приёмка:** тёмная тема × 3 палитры: контур виден, золото «учу» ярче; светлая тема без изменений; формы не меняются; скриншот до/после показать владельцу (медальон 12-лопастной).
- **Усилие:** XS. **Риск:** минимальный.

#### W1-E2. Дешёвая чистка Compose-входов и замер размера
- **Находки:** ENG-7 (дешёвая часть). **После E1.**
- **Сейчас:** публичный `MainViewController.kt` и мёртвые `NativeSettingsBridge.kt`, `NativeSurahReaderBridge.kt`, `IosAppChrome.kt` в iosMain. В `build.gradle.kts`: `export(libs.calf.ui)` (сейчас :36), пара `-framework`/`Speech` (:38-39), **пара `-framework`/`UserNotifications` (:40-41) — НЕ трогать**.
- **Меняем:**
  1. Базовый замер: Archive (Release) → App Thinning Size Report (iPhone arm64). Если нужна подпись владельца — действие владельца 7 или `xcodebuild -exportArchive` с development-профилем.
  2. Удалить 4 файла: `MainViewController.kt`, `presentation/settings/NativeSettingsBridge.kt`, `presentation/surah/NativeSurahReaderBridge.kt`, `common/theme/IosAppChrome.kt`. `AppTheme.kt` и `AppChromeAppearanceTest` не трогать.
  3. В `build.gradle.kts` удалить **по тексту** ровно строку `export(libs.calf.ui)` и ровно две строки `linkerOpts.add("-framework")` + `linkerOpts.add("Speech")`. `api(libs.calf.ui)` оставить.
  4. Пустые тела actual-composable — не делать (волна 3).
  5. Повторный замер; в конец FIXLIST раздел «2.0.1: размер» (до и после) с выводом. Compose останется в бинарнике, пока экспортируются публичные composable commonMain; результат «около 0» не считается провалом. Фреймворк статический, удаление Speech — гигиена.
- **Файлы:** `composeApp/src/iosMain/kotlin/tj/app/quran_todo/MainViewController.kt`, `composeApp/src/iosMain/kotlin/tj/app/quran_todo/presentation/settings/NativeSettingsBridge.kt`, `composeApp/src/iosMain/kotlin/tj/app/quran_todo/presentation/surah/NativeSurahReaderBridge.kt`, `composeApp/src/iosMain/kotlin/tj/app/quran_todo/common/theme/IosAppChrome.kt`, `composeApp/build.gradle.kts`, `docs/redesign/ios/FIXLIST.md`.
- **Android:** нет (iOS-блок gradle и iosMain).
- **Приёмка:**
  - `./gradlew :composeApp:linkReleaseFrameworkIosArm64` и `:composeApp:assembleDebug` проходят.
  - В `ComposeApp.h` нет `ComposeAppMainViewControllerKt`, `ComposeAppNativeSettingsBridge*`, `ComposeAppNativeSurahReaderBridge*`, `ComposeAppIosAppChrome`, `ComposeAppAdaptive*State`. `Ui_text*` остаются — это ожидаемо.
  - Release-симулятор: онбординг, урок, ридер со звуком, мусхаф, настройки, PDF-отчёт работают.
  - В FIXLIST записаны размеры.
- **Усилие:** S. **Риск:** если Swift неявно использует тип calf — вернуть export и записать причину.

---

### Пакет 3

#### W1-C3. «На главную» после урока → «Готово» (только iOS)
- **Находки:** IA-5. **После B4** (`LessonSummary.swift`).
- **Сейчас:** `LessonCopy.kt` `toHome` :64 (RU :175, EN :206, TG :237, UZ :268, TR :299). iOS: `LessonSummary.swift:83`, `LessonScreen.swift:101, :118`. Android использует `toHome` (там есть главный экран).
- **Меняем:**
  - `LessonCopy.kt`: поле `/** The button that closes a finished or empty lesson on iOS ("Done"): it names no destination. */ val finish: String` после `toHome`. RU «Готово», EN «Done», TG «Тайёр», UZ «Tayyor», TR «Bitti».
  - iOS: `c.toHome` → `c.finish` в трёх местах.
  - Поведение `goHome()` не менять (комментарий Router сделан в R1).
- **Файлы:** `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/i18n/LessonCopy.kt`, `iosApp/iosApp/Features/Lesson/LessonSummary.swift`, `iosApp/iosApp/Features/Lesson/LessonScreen.swift`.
- **Android:** нет (только новый ключ).
- **Приёмка:** `grep -rn toHome iosApp/iosApp` пуст; `testDebugUnitTest` зелёный; итоги урока, пауза и «На сегодня заданий нет» показывают «Готово»/«Done», нажатие ведёт на «Коран».
- **Усилие:** XS. **Риск:** минимальный.

#### W1-C5. Кнопка аята «Трудно» → «Ошибся» на обеих платформах
- **Находки:** LOOP-1 п.3, решение 4, GAP-6 (часть). **После A1 и B3** (`RecallSupport.swift`, `ProgressCopy.kt`). Тексты App Store (description :10, review_notes :9) делает S1. GLOSSARY — E7.
- **Сейчас:**
  - `HifzCopy.kt` `hardMark` :34; значения RU :147 «Трудно», EN :175 «Hard», TG :203 «Душвор», UZ :233 «Qiyin», TR :262 «Zor».
  - Используется: iOS `RecallControls.swift:129`, `MushafCheck.swift:25`, `RecallAdapters.swift:87`, `ReaderRecall.swift:139`; Android `HifzControls.kt:389`, `MushafCheckUi.kt:101`, `HifzRosette.kt:74`.
  - Заглушки `RecallSupport.swift:98, :119`. `RecallCopy.ru` используется в `Features/Debug/QuranDemoView.swift:172` — не удалять.
  - Старое слово также в `ProgressCopy.hardNoneBody` (:317/:386/:455/:524/:593; iOS `ActivitySection.swift:275`), `ListenCopy.notRecallNote` (:125/:159/:193/:227/:261; в UZ ещё и «Eslayman» вместо «Esimda»), возможно `AnalyticsCopy.hardPlacesHint` (:140/…/:244).
- **Меняем:**
  1. `hardMark`: RU «Ошибся», EN «I made a mistake», TG «Хато кардам», UZ «Xato qildim», TR «Hata yaptım». Оценки отрывка (forgot/hard/good/easy), `remembered`, `answeredFmt`, `hardAyahsTitle` не трогать. Комментарий :31: «The two answers to an ayah: remembered / made a mistake (marks the ayah hard)».
  2. `RecallSupport.swift:98` → «I made a mistake», :119 → «Ошибся». `RecallCopy.ru` не удалять.
  3. `ProgressCopy.hardNoneBody` (5 языков): «Аяты с отметкой «Ошибся» появятся здесь после повторений.», EN «Ayahs marked “I made a mistake” …», TG «Хато кардам», UZ «Xato qildim», TR «Hata yaptım».
  4. `ListenCopy.notRecallNote` (5 языков): «Помню / Ошибся», «I remember / I made a mistake», «Дар ёд дорам / Хато кардам», «Esimda / Xato qildim» (исправить «Eslayman»), «Hatırlıyorum / Hata yaptım».
  5. `AnalyticsCopy.hardPlacesHint`: проверить в `Analytics.kt` (около :64/:218), что считается промахом. Если отметки HARD у аятов — заменить слово на «Ошибся» (5 языков); если оценки отрывка — оставить.
  6. `HifzCopyTest.kt:69-74` → `theTwoAnswersAreRememberedAndMistake`, RU «Ошибся», EN «I made a mistake». Плюс проверка: во всех языках `hardMark != hard`.
  7. Play: `listing/ru-RU.md:21`, `en-US.md:21`, `tg.md:23`, `uz.md:23`, `tr-TR.md:23` — замена слова. В `tr-TR.md` переписать и второе предложение («Zor ayetler…» → «Hatalı ayetler oturana kadar geri gelir»). «Бесплатно» не добавлять.
  8. `play_store_assets/capture/capture.py:46-55`: hard = «Ошибся» / «I made a mistake» / «Хато кардам» / «Xato qildim» / «Hata yaptım».
  9. EN: если «I made a mistake» на iPhone SE при обычном размере шрифта обрезается в кнопке на половину ширины — везде использовать «Made a mistake» (код, тексты магазина, review_notes) и сообщить S1.
  10. Мужской род «Ошибся» — известный компромисс решения 4; вопрос владельцу не задавать.
- **Файлы:** `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/i18n/{HifzCopy,ProgressCopy,ListenCopy,AnalyticsCopy}.kt`, `iosApp/iosApp/Features/Common/RecallSupport.swift`, `composeApp/src/androidUnitTest/kotlin/tj/app/quran_todo/ui/hifz/HifzCopyTest.kt`, `play_store_assets/listing/{ru-RU,en-US,tg,uz,tr-TR}.md`, `play_store_assets/capture/capture.py`.
- **Android:** **намеренно общее**: кнопки урока и проверки мусхафа, метка ответа, тексты «Трудных мест» и прослушивания, описание Play, скрипт скриншотов. Нужны действия владельца 2, 3 и 10.
- **Приёмка:**
  - `grep -rn 'hardMark: "Трудно"\|hardMark = "Трудно"' composeApp iosApp` пуст.
  - Тесты `*HifzCopyTest*`, `*GlossaryCopyTest*` зелёные.
  - iOS (RU): «Вспомнить» → «Помню»/«Ошибся»; метка и VoiceOver «Ответ: Ошибся»; аят в «Трудных аятах».
  - Мусхаф → проверка страницы → «Ошибся»/«Помню».
  - EN на SE помещается; при размерах Accessibility кнопки встают столбиком.
  - Android-эмулятор: «Ошибся».
- **Усилие:** S–M. **Риск:** TG/UZ/TR показать носителям.

#### W1-D3a. Карта и джузы считают «пройдено» (только iOS)
- **Находки:** PROGRESS-6, решение 10. **После B3** (`ProgressModels`, `ProgressBuilder`, тест). Переключатель «Суры / Джузы» (D3b) — в волну 2.
- **Сейчас:** `ProgressBuilder.kt:83` `juz = juz(s.learned)`; `cells()` :156-171 читает `s.learned` в переменную `covered`; `juz()` :249-259. Кольцо считает по `s.covered`. `MapCellUi` (`ProgressModels.kt:42-53`) и `JuzUi` (:116-135) работают по learned. `QuranMap.kt:539` (androidMain) вызывает `MapCellUi` позиционно. `ProgressReport` cells/juz не использует (проверено).
- **Меняем:**
  1. `MapCellUi`: **последним параметром** (после `state`) `val coveredAyahs: Int = learnedAyahs` с KDoc «Covered ("gone through") ayahs, the measure of the ring; iOS fills the cell by it. learnedAyahs stays for Android (decision 10 is iOS-only for now)»; computed `coveredFraction`.
  2. `JuzUi`: последним параметром (после `startAyah`) `coveredAyahs = learnedAyahs`, плюс `coveredFraction` и `coveredPercent` (0 только при 0, 100 только при всём, иначе 1..99).
  3. `cells()`: локальную переменную назвать `learned`, добавить `covered` из `s.covered`, передавать оба. `juz(learned, covered = learned)`; :83 → `juz(s.learned, s.covered)`. Поправить doc :155, :249.
  4. `ProgressBuilderTest`: NEW-запись 114:1-3 без повторения → `cells[113].coveredAyahs == 3`, `learnedAyahs == 0`; `juz[29]` аналогично. Старые ассерты зелёные.
  5. `QuranMapSection.swift`: `MapCell` :155 → `cell.coveredFraction`, :183 и :232 → `p.ayahsOf(learned: cell.coveredAyahs, …)`; `JuzCell` :344/:353/:354/:362 → `coveredFraction`/`coveredPercent`; комментарии :63-64 и :304.
- **Файлы:** `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/progress/ProgressModels.kt`, `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/progress/ProgressBuilder.kt`, `composeApp/src/androidUnitTest/kotlin/tj/app/quran_todo/ui/progress/ProgressBuilderTest.kt`, `iosApp/iosApp/Features/Progress/QuranMapSection.swift`.
- **Android:** общий код только расширен, значения по умолчанию сохраняют поведение. Android по-прежнему показывает карту по learned — осознанное расхождение до решения владельца.
- **Приёмка:**
  - Тесты `*ProgressBuilderTest*`, `*ListenProgressTest*`, `*PlanRingTest*` зелёные.
  - Новый пользователь, 5 аятов ан-Набы без 7-дневного повтора: кольцо больше 0%; клетка 78 частично залита, пузырь «Учу · 5 из 40 аятов» — при условии, что урок ставит суре статус LEARNING (заливка рисуется только в `case .learning`, :153).
  - «Джуз 30» больше 0%.
  - Полностью залитая клетка «Учу» не выглядит как «Выучено» (скриншот).
  - Android: числа прежние.
- **Усилие:** S. **Риск:** средне-низкий; новые параметры строго последними.

---

### Пакет 4

#### W1-E7. Документы: план Pro, задачи, словарь, старые скриншоты
- **Находки:** ENG-2, GAP-9, IA-2, COPY-1; записи в словарь из C1, C2, C5; правки `IOS_PRO_PLAN` из B6 и E3. `IOS_REVIEW.md` закоммичен в P0.
- **Меняем:**
  1. `docs/redesign/IOS_PRO_PLAN.md`:
     - §1 :44 убрать «(хотя iPad заявлен)»;
     - :46-48 → «Блокеры App Store закрыты в e3569c8 и b552b01 (манифест, тексты без Firebase, ключ Фото, Info.plist, только iPhone, отладка только в Debug); 2.0.0 (сборка 2) отправлена 2026-11-15.»;
     - :49 → «2.0.0 (2), дальше 2.0.1 (3); appStoreId 6797550498»;
     - §9 :348 — « — сделано (b552b01)» и строка «Остаётся: в 2.1 вернуть NSMicrophoneUsageDescription (§7.6) и при необходимости -framework Speech (убран в 2.0.1)»;
     - §10.1: строки 1–5 — «✓ сделано (e3569c8 / b552b01)» (в 5 — «Kotlin-отладка закрыта ранним выходом в 2.0.1»); строку 8 помечать сделанной только после проверки в коде трёх пунктов (NextSurahCardView в режиме страниц, двойное открытие из уведомления, запрос разрешения в «Загрузках»), иначе оставить открытой; строки 6/7 — ссылки на разделы FIXLIST из E3/E4; строка 10 — «iPad — в 2.1 (решение 7 от 25.11.2026); в 2.0.x только iPhone (TARGETED_DEVICE_FAMILY = 1)»; строка 11 — ссылка на чек-лист E6; строка 12 — ссылка на `play_store_assets/app_store` и E9;
     - :412 «2.2» → «2.1»;
     - §10.5 вычеркнуть удалённое в E1/E2;
     - §15 решение 8 :600 → «iPad. В 2.0 только iPhone (e3569c8). Решение владельца 25.11.2026: iPad в 2.1»;
     - :122 — после «хатм, Рамадан» и «аналитика» дописать «(вход скрыт флагом IosFeatures, функция бесплатна)», после «переводы» — «(без изданий Tanzil, решение 11)»;
     - :416 — «(вход скрыт флагом IosFeatures.readingPlanEntry, карточка у тех, у кого хатм идёт)»;
     - в §10.4 подпункт «Предусловия телеметрии (решение 1, волна 3)» — текст из раздела 6 ниже.
  2. `docs/redesign/IOS_PRO_TASKS.md`:
     - :42 → «(8) iPhone-only в 2.0 (e3569c8); iPad — в 2.1 (решение 25.11.2026)»;
     - T0.1 :55 и T1.1 :63 — сделано в части версий, Info.plist и отладки;
     - T1.5 :67 и iPad-часть T1.7 :69 — «→ 2.1»;
     - новая T0.4 «Права на переводы: письмо QuranEnc (владелец), ответ в TRANSLATION_LICENSES.md; Tanzil в iOS скрыт (решение 11)».
  3. `docs/redesign/GLOSSARY.md`:
     - :3 путь → `composeApp/src/commonMain/kotlin/tj/app/quran_todo/ui/i18n/*.kt` (и `common/i18n`), тест → `composeApp/src/androidUnitTest/kotlin/tj/app/quran_todo/ui/i18n/GlossaryCopyTest.kt`;
     - новые строки (порядок столбцов EN | RU | UZ | TG | TR):
       - хатм — khatm | хатм | xatm | хатм | hatim | «План чтения» только как подзаголовок;
       - хифз — hifz | хифз | hifz | ҳифз | ezber | не «заучка»;
       - устаз — teacher | устаз | ustoz | устод | hoca | не «учитель/преподаватель» в отчёте;
       - хизб — Hizb | Хизб | hizb | ҳизб | Hizb;
       - ответ на аят — I remember / I made a mistake | Помню / Ошибся | Esimda / Xato qildim | Дар ёд дорам / Хато кардам | Hatırlıyorum / Hata yaptım; где НЕ использовать: «Трудно» (это оценка отрывка);
       - раздел истории — Recently read | Вы читали (не «Недавние»);
       - кнопка плеера — Слушать (не «Играть»);
     - :42 — цитата «Недавнее — новые отрывки, пока их повторяют по графику» и пояснение «в Недавнее входят и ещё не выученные отрывки (R1–R7), поэтому не „выучили“»;
     - в «Решения»: «Кнопка аята „Трудно“ стала „Ошибся“ (решение 4, 25.11.2026); аят с ответом „Ошибся“ попадает в „Трудные аяты“».
  4. Новый `docs/redesign/ios/SCREENSHOTS_OUTDATED.md`: «Папки s1, s2b, s3, s4, s5, s6, s7, f1, f2, f3 сняты до 55deef6 (14.11.2026, Коран — первая вкладка). Для витрины и ревью не использовать; актуальные кадры — quran-first и play_store_assets/app_store_screenshots после W1-E9.» Ссылка на него — в начале `SCREEN_INVENTORY.md`.
- **Файлы:** `docs/redesign/IOS_PRO_PLAN.md`, `docs/redesign/IOS_PRO_TASKS.md`, `docs/redesign/GLOSSARY.md`, `docs/redesign/ios/SCREENSHOTS_OUTDATED.md`, `docs/redesign/ios/SCREEN_INVENTORY.md`.
- **Android:** нет. `GlossaryCopyTest` md не разбирает.
- **Приёмка:** в GLOSSARY нет пути `androidMain/…/ui/i18n`; строки хатм/хифз/устаз/хизб/ответ на аят — на 5 языках; `IOS_PRO_PLAN` говорит «iPad в 2.1».
- **Усилие:** S. **Риск:** не перенести из ревью устаревшую рекомендацию «убрать iPad 13″» — решение 7 её отменило.

#### W1-S1. Тексты магазина, версия 2.0.1, «Что нового», review notes
Объединяет E5, B6 и магазинную часть C5, плюс непокрытую строку :16. Делать **после слияния пакетов 1–3**: тексты сверяются с тем, что реально слито.
- **Находки:** ENG-6, IA-7, USAGE-3, PROGRESS-11, PROGRESS-8, ENG-11, USAGE-6, решения 2, 4, 11.
- **Сейчас:**
  - `project.pbxproj`: `MARKETING_VERSION = 2.0.0` и `CURRENT_PROJECT_VERSION = 2` на строках 430/431, 460/461, 484/485, 508/509; `TARGETED_DEVICE_FAMILY = 1`.
  - `play_store_assets/app_store/{ru,en-US,tr}/description.txt`: :10 «Помню»/«Трудно»; :16 режимы подсказок («первые буквы, через слово или постепенное скрытие»); :28 «Несколько переводов на каждый язык…»; :33 «…как хорошо вы помните каждую суру…»; :37 «Хатм за 30 дней или к нужной дате. В Рамадан — …»; :39 «…звук и переводы можно скачать заранее».
  - `review_notes.txt`: :9 «I remember»/«Hard»; :14 «only the first time audio or a translation is opened»; :18 alquran.cloud «(translations, tafsir, timings)»; :19 приписывает quran.com разметку таджвида; :21.
  - `release_notes.txt` нет.
- **Меняем:**
  1. **Версия:** во всех четырёх местах `MARKETING_VERSION = 2.0.1;`, `CURRENT_PROJECT_VERSION = 3;`. Сначала проверить `asc builds list` / TestFlight для 6797550498: если 3 занят, взять следующий. `TARGETED_DEVICE_FAMILY` не трогать.
  2. **description.txt** (ru / en-US / tr), менять только эти строки:
     - :10:
       - ru «После каждого аята отметьте «Помню» или «Ошибся». Аяты с ошибкой возвращаются, пока не закрепятся.»
       - en-US «After each ayah, mark "I remember" or "I made a mistake". Ayahs with a mistake come back until they stick.»
       - tr «Her ayetten sonra «Hatırlıyorum» ya da «Hata yaptım» seçin. Hatalı ayetler oturana kadar geri gelir.»
       - EN — по итогу C5 п.9.
     - :16: из перечня режимов подсказок оставить только «первое слово или первые буквы» (en «first word or first letters», tr «ilk kelime ya da ilk harfler»), остальной текст строки сохранить.
     - :28:
       - ru «• Переводы на пяти языках и тафсир к каждому аяту.»
       - en-US «• Translations in five languages and tafsir for every ayah.»
       - tr «• Beş dilde meal ve her ayet için tefsir.»
     - :33, только предложение:
       - ru «Видно, какая сура держится слабее всего и где труднее всего.»
       - en-US «See which surah is weakest and where it is hardest.»
       - tr «En zayıf sureyi ve en zor yerleri görün.»
     - :37 — убрать «Хатм за 30 дней или к нужной дате», оставить Рамадан (карточка Рамадана в B2 остаётся):
       - ru «• В Рамадан — хатм за месяц одной кнопкой и «Джуз ночи» для таравиха.»
       - en-US «• In Ramadan: a one-month khatm in one tap and "Juz of the night" for taraweeh.»
       - tr «• Ramazan’da tek dokunuşla aylık hatim ve teravih için «Gecenin cüzü».»
       - Если к этому моменту RamadanCard для новых скрыт — строку удалить целиком.
     - :39:
       - ru «• Работает без интернета: арабский текст и основной перевод на каждом языке уже внутри, звук и страницы мусхафа можно скачать заранее.»
       - en-US «• Works offline: the Arabic text and a main translation for each language are built in; audio and mushaf pages can be downloaded ahead.»
       - tr «• İnternetsiz çalışır: Arapça metin ve her dil için bir meal uygulamanın içinde; ses ve mushaf sayfaları önceden indirilebilir.»
     - «без аналитики / No analytics / analitik yok» (:42) **не менять** — это волна 3.
  3. **review_notes.txt:**
     - :9 → «answer "I remember" or "I made a mistake"»;
     - :14 → «The Arabic text and one translation for each interface language (from QuranEnc) are built in and work offline. Internet is needed the first time audio, other translations, tafsir, tajweed colours or mushaf pages are opened.»;
     - :18 → «• api.alquran.cloud and api.islamic.network (tajweed markup, tafsir, recitation timings)» — список сверить с кодом после B5;
     - :19 → «• api.quran.com and quran.com resources (translations, word meanings, mushaf page layout)»;
     - :21 → «• quranenc.com (translations: bundled in the app, updates are checked online)»;
     - пункт про видеозапись оставить; новая запись нужна, если урок заметно изменился (решение владельца).
  4. **release_notes.txt** (новые файлы, 3 локали) — по разделу 5. Убрать пункты о том, что не слито.
  5. Сверка (чек-лист в описании PR): решения 2, 4, 8, 9, 11, 12, GAP-4, GAP-5, READ-3, USAGE-6 — каждое слито, и каждый текст ему соответствует.
- **Файлы:** `iosApp/iosApp.xcodeproj/project.pbxproj`, `play_store_assets/app_store/{ru,en-US,tr}/description.txt`, `play_store_assets/app_store/{ru,en-US,tr}/release_notes.txt` (новые), `play_store_assets/app_store/review_notes.txt`.
- **Android:** нет.
- **Приёмка:**
  - «О приложении» в симуляторе: 2.0.1 (3); у виджета та же версия.
  - `grep -c "Хатм за 30\|Khatm plan for 30\|30 günde ya da" play_store_assets/app_store/*/description.txt` = 0 (строка :8 «14 и 30 дней» остаётся законно).
  - `wc -m` каждого description и release_notes < 4000.
  - Нет «бесплатно / без рекламы / free / no ads / ücretsiz / reklam».
  - `grep "only the first time" review_notes.txt` пуст.
  - `git diff` description — только перечисленные строки.
- **Усилие:** S. **Риск:** если 2.0.0 потребует новой сборки, номер 3 уйдёт на неё. Обещание без функции нарушит правило 2.3.1, поэтому сверка обязательна.

---

### Пакет 5

#### W1-E9. Переснять скриншоты App Store
- **Находки:** IA-2, IA-7. **После всех визуальных задач** (A1, A8, B2, B3, C1, C2, C5, C6, D1–D4) и E1.
- **Сейчас:** `play_store_assets/app_store_screenshots/{ru,en,tg,uz,tr}/{6.9,6.5}/01-lesson … 08-quiz.png` из 4681fc0 (до 55deef6): «Урок» первой вкладкой, шестерёнка, «План чтения», «+1», старая подсказка, розетка, иконка отчёта.
- **Меняем:**
  1. Debug на iPhone 17 Pro Max; `capture_ios.sh <udid> tj.app.quran-todo <raw>`; `python3 build_app_store.py all --raw <raw>`.
  2. Проверить все 80 файлов глазами: нет «Плана чтения» и шестерёнки на «Уроке», нет звёзд, нет английского в tg/uz/tr, новые тексты, круг вместо розетки.
  3. Пауза кадра таджвида 25 с — увеличить, если кадр пустой.
  4. Удалить `iphone-6.5/`, `iphone-home.png`, `iphone-reader.png`, `iphone-settings.png`.
  5. Подписи в `build_app_store.py` сверить с описанием, без «бесплатно».
  6. Симулятор выключить и удалить.
- **Файлы:** `play_store_assets/app_store_screenshots/{ru,en,tg,uz,tr}/`, `build_app_store.py`, `capture_ios.sh` (если нужно), устаревшие файлы.
- **Android:** нет.
- **Приёмка:** 80 PNG 1320×2868 и 1242×2688; на 01 «Коран» — первая вкладка; нет звёзд.
- **Усилие:** S. **Риск:** снять до слияния всех визуальных задач — придётся переснимать.

#### W1-E6. Чек-лист 2.0.1 перед загрузкой
- **Находки:** ENG-14, ENG-1, ENG-6. Последний шаг.
- **Меняем:** раздел «Чек-лист 2.0.1» в конце `docs/redesign/ios/FIXLIST.md`. У каждого пункта дата, устройство, iOS, итог.
  1. Обновление с данными: worktree на `ios-2.0.0` (2ba79d1/802c8fb, Room 11). Онбординг, урок, отметить суру, перевод не по умолчанию, таджвид. Поверх поставить 2.0.1 (Room 12).
     - 1a. Отдельно: до обновления выбран «Кулиев» или «Абу Адель» → после обновления «Руввод», без пустого перевода и падения, в «Загрузках» нет Tanzil.

     Прогресс, серия, план сохранились. На iPhone то же через TestFlight.
  2. Авиарежим: урок, ридер с вшитым переводом и сносками, мусхаф (понятный текст вместо вечной загрузки), тест, прогресс, отчёт. Записать, что требует сети.
  3. Звук при заблокированном экране — минимум сценарии A и C из E3 на сборке 2.0.1.
  4. Reduce Motion: итоги урока, переходы, плеер.
  5. Виджеты: малый и средний, два на экране блокировки, обновление после урока, образец на языке телефона.
  6. `strings ".../Quran Hifz.app/Quran Hifz" | grep -E "QuranDemo|DesignCatalog|qhSeedDemo|-qhOpen"` пусто; `QuranDemo.json` нет в .app. Kotlin-имена `IosDebugSeed` — ожидаемо.
  7. «Источники»: нет Tanzil-изданий, QuranEnc назван.
  8. Переписать пункт FIXLIST:57.
- **Файлы:** `docs/redesign/ios/FIXLIST.md`.
- **Android:** нет.
- **Приёмка:** раздел заполнен; обновление сохраняет план, серию и выбор (или корректно заменяет Tanzil); `strings` пусто.
- **Усилие:** S. **Риск:** нет. VoiceOver-проход и покупки — чек-лист перед 2.1.

---

## 4. Проверка

### Сборка и тесты
```bash
./gradlew :composeApp:testDebugUnitTest
./gradlew :composeApp:assembleDebug
./gradlew :composeApp:compileKotlinIosSimulatorArm64
./gradlew :composeApp:linkReleaseFrameworkIosArm64          # после E2
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -sdk iphonesimulator -destination 'platform=iOS Simulator,name=iPhone 17 Pro' \
  -derivedDataPath ~/Library/Developer/qh-derived build
xcodebuild … -configuration Release -sdk iphonesimulator … build   # E1, E2, E6
```
DerivedData — вне репозитория.

### Симулятор 1 (Debug, ветка после слияния пакетов 1–3)
- **A1:** подсказки в уроке, ридере и «Трудных местах» — 3 пункта, выбор держится.
- **A2:** мусхаф, мини-плеер, стек не растёт.
- **R1:** `xcrun simctl openurl booted quranhifz://{plan,settings,sources,downloads,reader/2/255,reader,khatm,analytics,drill,lesson}` при открытом уроке на «Коране».
- **A6:** Accessibility Inspector — «Загрузка» один раз, «Закрыть панель».
- **A7:** галерея виджета (ru/en/tr/uz/tg — отдельный прогон со сменой языка устройства).
- **A8:** ридер, лист аята, плеер, «Новое», «Проверьте себя» с `AnswerMark`.
- **B2:** нет шестерёнки и «Плана чтения»; с `qhSeedKhatm` карточка на месте; зазор на SE и 16 Pro.
- **B3:** «Слабее всего», нет «Подробно» и иконки.
- **B4:** итоги без «Тренировать».
- **B5:** лист перевода без Tanzil, «Источники».
- **C1–C5:** VoiceOver «и ещё 1 отрывок» на карточке и полосе; «пройдено»; «Слушать»; «Вы читали»; новая подсказка «Недавнее»; «Готово»; порог 2/1 → «Трудно»; «Ошибся»; EN-кнопка на SE.
- **C6, D4:** светлая и тёмная тема × 3 палитры.
- **D1:** дата в карточке, нет long press.
- **D2, D3a:** строки под кольцом; клетка 78 и «Джуз 30» больше 0.
- **D5:** «Автопереход» скрыт при запуске повтора.
- Reduce Motion, Dynamic Type XXL.

### Симулятор 2 (обновление и Release)
- 2.0.0 из worktree на метке → данные, Кулиев/Абу Адель, таджвид → поверх 2.0.1: прогресс, серия, план; «Руввод»; нет падения на Room 12; нет Tanzil в «Загрузках».
- Release: онбординг, урок, ридер со звуком, мусхаф, PDF-отчёт; `strings` по архиву.

Скриншоты E9 — отдельный прогон на iPhone 17 Pro Max после закрытия обоих симуляторов. Не больше 2 симуляторов одновременно; после работы выключить и удалить.

### Только на устройстве (владелец)
A5 (строка отзыва), E3 (звук A–G), E4 (Instruments), E6 (TestFlight-обновление, авиарежим, виджеты на экране блокировки).

### Регрессия Android
Общий код меняют A6, B3, B5, C1, C2, C3, C4, C5, D2, D3a; комментарий — R1.
- `testDebugUnitTest` и `assembleDebug` после каждого слияния Kotlin-задачи.
- Эмулятор, один запуск перед push:
  - **ожидаемые изменения:** «Вы читали» на главной; новая подсказка «Недавнее»; кнопка «Ошибся» в уроке и проверке мусхафа; ровно половина «Ошибся» в отрывке → «Трудно»; тексты «Трудных мест» и прослушивания с «Ошибся»;
  - **без изменений:** экран «Прогресс» (строки под кольцом, карта, джузы, иконка отчёта); лист перевода и «Источники» со всеми изданиями Tanzil; кнопка «На главную» после урока; карточка урока.
- `capture.py` (Android) после C5 находит кнопку «Ошибся».

### Скриншоты, которые обновить
- App Store: 80 кадров (E9).
- Play: перед Android-релизом переснять кадры урока («Ошибся», «Вы читали», подсказка) через `capture.py` — отдельно, при Android-релизе.

---

## 5. Выпуск 2.0.1

**Нужен OK владельца** на каждый шаг загрузки и отправки.

**Порядок:**
1. Пакеты 0–3 слиты, Android-регрессия пройдена.
2. E7 и S1 (версия 2.0.1 (3) — номер проверить через `asc builds list`; тексты).
3. E9 (скриншоты), E6 (чек-лист) — всё зелёное.
4. 2.0.0 одобрена и выпущена (иначе версию 2.0.1 не создать, метаданные заблокированы).
5. ASC (владелец):
   - создать версию 2.0.1;
   - Archive Release → загрузить сборку 3 с ручной подписью приложения и виджета, как у 2.0.0; выбрать её в версии;
   - «Что нового» ru, en-US, tr из `release_notes.txt` — вставить вручную: `asc` CLI txt не читает, его формат — JSON из `asc metadata init/pull`, поле `whatsNew`;
   - описание из `description.txt` (ru, en-US, tr); промотекст, ключевые слова и подзаголовок не меняются;
   - App Review Notes из `review_notes.txt`; видео — новое, если урок заметно изменился;
   - скриншоты из E9 (ru, en-US, tr; tg и uz App Store не поддерживает);
   - App Privacy **не менять** — «Data Not Collected»;
   - шифрование отвечено ключом `ITSAppUsesNonExemptEncryption = false`;
   - **поэтапный выпуск (phased release, 7 дней)** — из-за Room 11→12 и необратимой очистки Tanzil;
   - отправить на ревью.
6. После одобрения — тег `ios-2.0.1`.

**«Что нового»** — черновик; пункты о несделанном убрать. tr вычитать носителю, подпись строки «Оценить» сверить с `SettingsCopy`.

ru:
```
• Переводы теперь внутри приложения: на каждом из пяти языков перевод QuranEnc открывается без интернета, со сносками.
• Если у вас был выбран перевод, которого больше нет в списке, приложение переключило вас на перевод QuranEnc на вашем языке.
• После аята на шаге «Вспомнить» теперь кнопки «Помню» и «Ошибся».
• Подсказки стали проще: первое слово или первые буквы, и выбор сохраняется.
• На «Прогрессе» видно, какая сура держится слабее всего; карта Корана считает пройденные аяты, как кольцо.
• Исправлен мини-плеер на страницах мусхафа; образец виджета показывается на языке телефона.
• В настройках появилась строка «Оценить приложение».
• Мелкие улучшения текстов, контраста и доступности.
```
en-US:
```
• Translations are now built into the app: a QuranEnc translation in each of the five languages works offline, with footnotes.
• If the translation you had chosen is no longer in the list, the app has switched you to the QuranEnc translation in your language.
• After each ayah in the Recall step you now answer "I remember" or "I made a mistake".
• Simpler hints: first word or first letters, and your choice is saved.
• Progress shows which surah is weakest; the Quran map now counts ayahs gone through, like the ring.
• Fixed the mini player on mushaf pages; the widget preview is shown in your phone's language.
• Settings now have a "Rate the app" row.
• Smaller fixes to texts, contrast and accessibility.
```
tr:
```
• Mealler artık uygulamanın içinde: beş dilin her birinde bir QuranEnc meali internetsiz ve dipnotlarıyla açılır.
• Seçtiğiniz meal artık listede yoksa uygulama sizi kendi dilinizdeki QuranEnc mealine geçirdi.
• «Hatırlayın» adımında her ayetten sonra «Hatırlıyorum» ya da «Hata yaptım» seçersiniz.
• Daha sade ipuçları: ilk kelime ya da ilk harfler; seçiminiz kaydedilir.
• İlerleme ekranı en zayıf sureyi gösterir; Kur'an haritası artık halka gibi geçilen ayetleri sayar.
• Mushaf sayfalarındaki mini oynatıcı düzeltildi; widget önizlemesi telefonunuzun dilinde gösterilir.
• Ayarlara «Uygulamayı değerlendir» satırı eklendi.
• Metin, kontrast ve erişilebilirlikte küçük düzeltmeler.
```

**Android 2.0.1 (code 9)** — отдельно, по действию владельца 2. Если его собирают после слияния волны 1, в его release notes добавить «Помню / Ошибся», мягкий порог «Забыл», «Вы читали», и обновить Play listing из `listing/*.md`.

---

## 6. Перенесено в волну 2/3

| Что | Куда | Почему |
|---|---|---|
| Решение 1: телеметрия opt-in (Firebase Analytics + Crashlytics) | 3 | Решение владельца. Предусловия, которые надо поменять в одном релизе: `PrivacyInfo.xcprivacy` NSPrivacyCollectedDataTypes (Crash Data, Performance Data, Product Interaction, без связи с личностью и без слежки); метка App Privacy в ASC; `TrustCopyIos.kt:22, :54`; описание :42 «без аналитики / No analytics / analitik yok»; `review_notes.txt:17`; политика на сайте (раздел iOS); SPM Firebase; фаза загрузки dSYM для Crashlytics; **дефолт согласия на iOS = false** (сейчас общий `UiPrefs.kt:476` = true; нужна платформенная развилка, Android не менять); согласие до первого события. Уже готово: пустой actual `AppTelemetry.ios.kt`, `GoogleService-Info.plist` нужного проекта исключён из цели. |
| Решение 3: урок как fullScreenCover, «Готово» возвращает туда, откуда открыт | 2 | Решение владельца. `clearAllStacks()` (R1) должен будет закрывать и обложку урока. Текст «Готово» (C3) уже нейтральный. |
| Решение 5: повторы ×3/×2 | ждём данных | Решение владельца. |
| Решение 6: paywall Hifz+ после первого законченного блока урока | 3 | Решение владельца; всё в 2.0 остаётся бесплатным. |
| Решение 7: iPad | 3 (2.1) | Решение владельца. В 2.0.x не включать `TARGETED_DEVICE_FAMILY = 1,2` и не добавлять `UIRequiresFullScreen`. Для 2.1: `UISupportedInterfaceOrientations~ipad`, семейство виджета (pbxproj :490/:514), замена `UIScreen.main.bounds` в `AnalyticsScreen.swift:297`, скриншоты iPad 13″ (`capture_ios.sh` умеет только iPhone). Задачи волны 1 iPad не усложняют. |
| D3b: переключатель «Суры / Джузы», одна картинка, `wavePlayed` в `QuranMapBlock` | 2 | По §6 PROGRESS-7 — волна 2, вместе с PROGRESS-3, который перестраивает тот же экран; 2.0.1 держим минимальной. |
| Контраст `gold` 0xFFA97B2C на фоне (3,41:1, это и токен learning) | 2 | Брендовый цвет, нужен отдельный проход по мелкому тексту. |
| READ-3 шаг 2: лист настроек звука в мусхафе (повтор, эхо, скорость) | 2 | Вместе с READ-1; тогда же исправить подпись VoiceOver «Открыть плеер». |
| Вход в «Мой план» на «Уроке», когда план пройден, а повторения идут (IA-6) | 2 | Пробел после D1 и B2; пока остаются «Прогресс» и настройки. |
| LOOP-1: ResultBar, чипы | 2 | В волну 1 взят только порог (C4). |
| LOOP-4: событие фазы урока | 2 | Нужен параметр в GA4 (действие владельца 6). |
| READ-2: перестановка блоков плеера | 3 | По данным `logAudioOption` (READ-13). |
| Текст приватности `TrustCopy.kt:73/131/189` (переводы с alquran.cloud) | 2 | На iOS после B5 неточен для переводов; не блокер. |
| Исправление звука при блокировке («тишина через плеер») | 2 | Только если E3 подтвердит сбой. |
| Индикатор и фоновый разбор таджвида | 2 | Только если E4 покажет больше 2 с. |
| Вынос Compose из commonMain, пустые тела actual-composable | 3 | Дорого (L); E2 делает только дешёвую часть. |
| VoiceOver-проход, покупки | перед 2.1 | Чек-лист 2. |
| `HardDrill.gradeOf` выровнять с новым порогом | отдельное решение | В C4 только KDoc. |
| Паритет Android: круг вместо розетки, карта «пройдено», иконка отчёта, дата и long press в карточке, «Автопереход», строки под кольцом, контраст | отдельные Android-задачи | Только после OK владельца. |
| Ссылка политики `SettingsLinks.policyBase` (github.io/quran_todo_kmp) | после переименования репозитория | Вместе с переименованием в quran-hifz. |
| Рамадан 2027 | решение до января | Пока RamadanCard не трогаем; фраза в описании остаётся. |
