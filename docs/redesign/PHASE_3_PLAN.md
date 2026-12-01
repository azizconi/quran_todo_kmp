# Этап 3 — одно чтение и «Листать» (архитектура)

> 28.11.2026. План архитектора этапа 3 [плана 3](PERSONAL_APP_PLAN_3.md) (§3, §5.2 №3 и №13–21, §9 строка 3) и [APP_SPEC](APP_SPEC.md) §6. Формат как у [PHASE_2_PLAN](PHASE_2_PLAN.md). Правила: [UX26_DESIGN_RULES](UX26_DESIGN_RULES.md), отклик — [PHASE_0_MOTION](PHASE_0_MOTION.md) §1.
>
> Ограничения владельца: никаких звёзд (значок закладки — лента `bookmark`, не звезда); нигде нет «бесплатно, без рекламы»; текст переводов QuranEnc не меняется ни на символ (только показ, обрезки нет); iOS 18 минимум, Android minSdk 26; вкладки Сегодня / Коран / Настройки.

## 0. Решения по умолчанию (владелец может поменять)

1. **Старая лента «Смыслы: аят за аятом» не остаётся рядом с «Листать».** Её экран переписывается на месте и становится «Листать». В коде имена остаются прежними: `FeedViewModel`, `Dest.Feed`, `FeedRequest`, `DeepLinkKind.FEED`. Так меньше переименований и нет сломанных ссылок. В интерфейсе везде слово «Листать».
2. **Ссылки.** Новая форма — `quranhifz://scroll`, `quranhifz://scroll/S` и `quranhifz://scroll/S/A`. Старая `quranhifz://feed/...` читается как раньше, это синоним. `DeepLink.build` теперь пишет `scroll`. Новая ссылка `quranhifz://bookmarks` открывает «Закладки».
3. **Одно место чтения (§3.8).** «Читать», «Страницы» и «Листать» пишут одно место — ключи `last_read_*` и новый `last_read_surface`. `feed_index` переносится один раз: если `last_read_*` нет, место берётся из него. После переноса `feed_index` больше не пишется. «Листать» без аргументов открывается с общего места, а не со своего: прежнее правило ленты «место чтения не берём молча» отменено.
4. **Арабский в «Листать» по умолчанию включён:** меньше, приглушённо, над переводом. Ключ `feed_show_arabic` прежний. Выключается в «⋯ → Арабский текст».
5. **Вход на «Коране».** Две большие кнопки «Читать» и «Листать», под ними одна строка «Аль-Бакара · 255» (общее место) — это заменяет `FeedEntryCard` и строку «Продолжить». Когда «Сегодня» скрыта, `QuranStrip` даёт только строку урока: строка «Продолжить» слилась с кнопками.
6. **Вход на «Сегодня».** Карточка `meaning_feed` («Листать смыслы») показывает аят общего места и «N аятов на сегодня» (мера цели «Понимать»). Касание — `openFeed(0, 0)`, то есть продолжить с общего места.
7. **«По одному аяту» — пятый пункт в «Aa», но не сохраняемый вид.** Это переход в «Листать» на текущем аяте. Сохраняются только четыре вида: `ReaderView`.
8. **Закладки хранятся только на устройстве:** `KeyValueStore`, без резервной копии и iCloud в этапе 3. В копию они попадут в пакете Z+1 через терпимое поле `BackupSettings`. Отмена удаления — 10 с.
9. **«Учить этот аят».**
   - Аят не в плане: строка открывает два действия — «Учить с этой суры» (`hifz.learnNext(surah)`: в плане есть только суры, не отдельные аяты) и «Я уже знаю этот аят» (`markKnown`).
   - Аят в плане: строка состояния, «Проверить себя отсюда» и «Убрать из выученных».
   - «Повторить аят» переезжает в лист плеера (повтор «аят»).
   - «Копировать» переезжает в «Поделиться» (пункт «Текст»).
10. **«Поделиться».**
    - iOS: «Картинка» — это существующий `WallpaperScreen` (бывшие «Обои»); плюс «Текст» и «Ссылка».
    - Android: «Текст» и «Ссылка». Карточки-картинки с 6 шаблонами на Android — этап 5.
    - Источник перевода указывается всегда.
11. **Звук в «Листать» внутри суры идёт сам и листает экран.** В конце суры звук останавливается на странице «Конец суры». «Слушать» там продолжает со следующей суры. Без касаний через суры — вне этапа.
12. **«После аята читать перевод»** — переключатель в листе плеера, общий для чтения и «Листать». Работает через новый крючок `AyahInterlude`. Голос — системный TTS (`FeedSpeaker` / `FeedSpeech`). Если голоса языка нет, строка гаснет с подписью «Нет голоса для языка».
13. **Live Activity на iPhone и «скелет» загрузки строками RTL** — вне этапа 3 (этап 5). Звук на заблокированном экране уже работает: `PlaybackService` и Now Playing.
14. **Ползунок по суре только в виде «Текст»** (три текстовых вида). В «Страницах» остаётся нижний ползунок по страницам, он уже есть. Чип «Назад к стр. N» сам уходит через 8 с или по касанию.
15. **Шапка прячется** при прокрутке вниз больше 24 pt и возвращается при прокрутке вверх больше 24 pt, касании текста или у начала суры. При VoiceOver, TalkBack или «Уменьшении движения» она не прячется.

## 1. Что есть и что меняется

### commonMain (`composeApp/src/commonMain/kotlin/tj/app/quran_todo/`)

| Есть | Где | Этап 3 |
|---|---|---|
| Позиция чтения `LastReadPosition`, `saveLastRead`, `lastRead()` | `ui/state/UiPrefs.kt` | Остаётся; поверх неё — `ReadingPlace` (одно место для трёх видов) |
| Место ленты `feedIndex()/saveFeedIndex()` (`feed_index`) | `ui/state/UiPrefs.kt`, `ui/feed/FeedBindings.kt` (`UiPrefsFeedPrefs`) | Переадресуются на `ReadingPlace`; `feed_index` только переносится |
| Вид чтения: `ReaderLayout {LIST, MUSHAF}` + `SurahReaderPreferences.showTranslation` | `ui/state/UiPrefs.kt`, `common/settings/SurahReaderPreferences.kt` | Новый `ReaderView` (4 вида), старые поля выводятся из него |
| `ReaderRouting.route(dest, layout, lastRead)` | `ui/navigation/ReaderRouting.kt` | Без изменений (читает `readerView.layout`) |
| Лента: `FeedViewModel`, `FeedMath`, `FeedUi`, пейджер по 6236 аятам | `ui/feed/*` | Страницы «Конец суры», шкала суры, непрерывный звук, закладка, подсказка первого раза |
| Один движок звука `PlaybackController` / `ReaderAudioSession` | `ui/playback/`, `common/audio/` | Крючок `AyahInterlude` (перевод вслух между аятами) |
| Три источника мини-плеера: `HomeUiViewModel.player`, `MushafViewModel` (`MiniPlayerUi`), `ReaderViewModel.player` (`PlayerUi`) | `ui/home/`, `ui/mushaf/`, `ui/reader/` | Новый `PlayerViewModel`: один мини-плеер и один лист плеера; старые потоки остаются для подсветки |
| Модель листа аята `AyahSheetModel` (только чтение и мусхаф) | `ui/reader/components/AyahSheetModel.kt` | Новый `AyahSheetViewModel(surah, ayah)` — один лист для всех экранов |
| Похожие (`SimilarStore`), заметки (`AyahNoteDao`), тафсир (`Dest.Tafsir`) | `ui/similar/`, `data/database/dao/`, `ui/tafsir/` | Используются листом аята как есть |
| Закладок нет | — | Новый `ui/bookmarks/BookmarkStore.kt` |
| Ссылки `feed/S/A`, `reader/S/A` | `ui/navigation/DeepLink.kt` | Синоним `scroll`, новый вид `BOOKMARKS` |

### Android (`composeApp/src/androidMain/kotlin/tj/app/quran_todo/ui/`)

| Есть | Этап 3 |
|---|---|
| `reader/ReaderScreen.kt` (1149 строк), `ReaderTopBar.kt`, `ReaderHeader.kt` (общий элемент с `SurahListRow` — движение №3 по сути готово) | Шапка прячется; ползунок с пузырём; чип «Назад к стр. N»; «⋯» как `DropdownMenu`; касание аята открывает лист |
| `reader/components/AppearanceSheet.kt` («Aa»: размер, шрифт, перевод вкл/выкл, тема) | Сверху выбор вида из 5 пунктов; размеры арабского и перевода отдельно (уже есть); ссылка «Шрифт и оформление» |
| `reader/components/AyahSheet.kt` (чтение и мусхаф) + встроенная строка `AyahActionRow.kt` (U19) | Заменяются одним `ui/ayah/AyahSheet.kt`; строка U19 уходит (касание = лист) |
| `reader/components/PlayerDock*.kt` (док 76 dp с раскрытием до 72 %), `ReaderActionStrip.kt` («Слушать») | Заменяются кнопкой «Слушать с аята N», мини-плеером и листом плеера (`ui/player/*`) |
| `home/components/MiniPlayer.kt` (`MiniPlayerHost` — вкладки и мусхаф) | Касание раскрывает лист плеера (№18), а не открывает чтение; подпись прежняя |
| `feed/FeedScreen.kt`, `FeedSpeaker.kt`, `FeedEntryCard.kt` | `FeedScreen` переписывается в «Листать»; `FeedEntryCard` заменяют кнопки на «Коране» |
| `mushaf/MushafScreen.kt`, `MushafChrome.kt` | «Aa» с выбором вида, общий лист аята, общий мини-плеер |
| `home/QuranTab.kt`, `home/components/TopBarActions.kt` | Кнопки «Читать / Листать», «⋯ → Закладки» |
| `QuranHifzApp.kt` (`composable<Dest.Feed>` и прочие) | Добавляется `composable<Dest.Bookmarks>` |

### iOS (`iosApp/iosApp/`)

| Есть | Этап 3 |
|---|---|
| `Features/Reader/ReaderScreen.swift`, `ReaderParts.swift`, `ReaderRows.swift`, `ReaderModel.swift` | Шапка прячется, ползунок, чип, `Menu` «⋯», касание = лист |
| `Features/Reader/ReaderSheets.swift`: `AyahSheetContent` (общий с мусхафом через `MushafAyahSheet`), `AppearanceSheetContent`, `GoToSheetContent`, `SurahSheetContent` | `AyahSheetContent` удаляется, его место занимает `Features/Ayah/AyahSheet.swift`; в «Aa» — выбор вида |
| `Features/Player/PlayerDock.swift`, `PlayerDockBody.swift` (`PlayerDockSheet` — лист плеера чтения) | Один `PlayerSheet` для всех экранов, кнопка `ListenButton` |
| `Features/Shell/MiniPlayerSlot.swift` (`MiniPlayerPill` — вкладки и мусхаф) | Касание раскрывает `PlayerSheet` с зумом (№18) |
| `Features/Feed/FeedScreen.swift` (`fullScreenCover` `router.feed`), `FeedModel.swift`, `FeedSpeech.swift`, `FeedEntryRow.swift` (`FeedEntryCard`) | `FeedScreen` переписывается в «Листать», остаётся обложкой на весь экран; `FeedEntryCard` уходит |
| `Features/Mushaf/*` (`MushafCheck.swift: MushafAyahSheet`, `MushafContent+Toolbar.swift`) | Общий лист и «Aa» |
| `App/Router.swift` (`FeedRequest`, `open(url:)`) | `Route.bookmarks`, разбор `scroll`/`bookmarks` |

**Дубли, которые объединяются:**
- Лист аята: Android `AyahSheet` + `AyahActionRow`, iOS `AyahSheetContent` + `MushafAyahSheet`, ряд действий ленты → один `AyahSheet` на платформу и один `AyahSheetViewModel`.
- Плеер: Android `PlayerDock` + `MiniPlayerHost` + плей в `MushafChrome`, iOS `PlayerDock`/`PlayerDockSheet` + `MiniPlayerSlot` → один мини-плеер и один `PlayerSheet` на платформу и один `PlayerViewModel`.
- Место: `feed_index` + `last_read_*` → `ReadingPlace`.

## 2. Общая модель (commonMain) — замороженный контракт

Всё ниже пишет пакет K. Остальные пакеты только вызывают этот API и не меняют его.

### 2.1 Одно место — `ui/reading/ReadingPlace.kt` (новый)

```kotlin
package tj.app.quran_todo.ui.reading

enum class ReadingSurface(val key: String) {
    TEXT("text"), PAGES("pages"), SCROLL("scroll");
    companion object { fun fromKey(key: String?): ReadingSurface? }
}

/** Where the person stopped, whatever they read with. [ayah] is the number inside [surah], always valid. */
data class ReadingPlace(val surah: Int, val ayah: Int, val surface: ReadingSurface) {
    val feedIndex: Int get() = FeedMath.indexOf(surah, ayah)
}

object ReadingPlaces {
    /** First read of the store: last_read_* wins; else feed_index (SCROLL); else null (the legacy playback stays in LastReadPosition). */
    fun migrate(lastSurah: Int?, lastAyah: Int?, lastSurface: String?, feedIndex: Int?): ReadingPlace?
    /** Clamps a place that does not exist to the nearest one (surah 1..114, ayah 1..count). */
    fun clamp(surah: Int, ayah: Int, surface: ReadingSurface): ReadingPlace
}
```

Что добавляется в `UiPrefs`:
- `val readingPlace: StateFlow<ReadingPlace?>`;
- `fun saveReadingPlace(surah: Int, ayah: Int, surface: ReadingSurface)` — сохраняет без задержки; задержку (debounce) делает вызывающий код, как сейчас;
- `saveLastRead(surah, ayah)` теперь означает `saveReadingPlace(surah, ayah, TEXT)`;
- `lastReadPosition` и `lastRead()` выводятся из `readingPlace` (с прежним запасным путём legacy);
- `feedIndex()` и `saveFeedIndex(i)` получают `@Deprecated` и читают / пишут `readingPlace` (SCROLL);
- новый ключ `KEY_LAST_READ_SURFACE = "last_read_surface"`.

Кто пишет место:
- `MushafViewModel.commitPage` — PAGES, первый аят страницы или выделенный аят;
- `ReaderViewModel.commitVisibleAyah` — TEXT;
- `FeedViewModel.persist` — SCROLL, через `UiPrefsFeedPrefs`.

### 2.2 Вид чтения — `ui/reader/ReaderView.kt` (новый)

```kotlin
enum class ReaderView(val key: String) {
    ARABIC_TRANSLATION("arabic_translation"), TRANSLATION("translation"), ARABIC("arabic"), PAGES("pages");
    val layout: ReaderLayout            // PAGES -> MUSHAF, else LIST
    val showsArabic: Boolean            // false only for TRANSLATION (tap reveals)
    val showsTranslation: Boolean       // false for ARABIC and PAGES
    companion object {
        fun fromKey(key: String?): ReaderView?
        fun derive(layout: ReaderLayout, showTranslation: Boolean): ReaderView
        /** The five rows of «Aa», the 5th is «По одному аяту» (not a stored view). */
        val Offered: List<ReaderView>
    }
}
```

Что добавляется в `UiPrefs`:
- `val readerView: StateFlow<ReaderView>`;
- `fun setReaderView(value: ReaderView, source: String = AnalyticsValues.SOURCE_READER)`.
  - Пишет ключ `reader_view`, вызывает `setReaderLayout(value.layout, source)` и `UserSettingsStorage.saveShowAyahTranslation(value != ARABIC)`.
  - Прямой `setReaderLayout` (старые пути, резервная копия) пересчитывает вид через `derive` и не сбрасывает TRANSLATION, пока раскладка остаётся LIST.

Что добавляется в `ReaderViewModel`:
- `val view: StateFlow<ReaderView>`;
- `fun setView(value: ReaderView)` — PAGES только пишет; переход в мусхаф делает экран через `ReaderRouting.pagesFor`;
- `val revealedArabic: StateFlow<Set<Int>>` и `fun toggleArabic(index: Int)` — для вида TRANSLATION, сбрасывается при смене суры;
- `val currentAyah: StateFlow<Int>` — номер аята на линии чтения, для «Слушать с аята N» и «По одному аяту»;
- `fun listenFromCurrent()`.

### 2.3 Ползунок и шапка — `ui/reader/ReaderScrub.kt` (новый, чистый)

```kotlin
enum class ScrubTick { NONE, AYAH, JUZ }
data class ScrubBubble(val ayah: Int, val page: Int, val juz: Int)
data class JumpBack(val surah: Int, val ayah: Int, val page: Int)

object SurahScrubber {
    fun ayahAt(fraction: Float, ayahCount: Int): Int              // 1-based, clamped
    fun fractionOf(ayah: Int, ayahCount: Int): Float
    fun bubble(surah: Int, ayah: Int): ScrubBubble                // MushafPages.pageOf / juzOf
    fun tick(surah: Int, previousAyah: Int, nextAyah: Int): ScrubTick
    fun juzMarks(surah: Int): List<Float>                         // fractions where a juz starts inside the surah
    /** The chip «Назад к стр. N» after a jump; null when the jump stayed on the same page. */
    fun jumpBack(surah: Int, fromAyah: Int, toAyah: Int): JumpBack?
    const val CHIP_SECONDS = 8
    const val TICK_MIN_INTERVAL_MS = 40L
}

object HeaderAutoHide {
    const val THRESHOLD_DP = 24f
    /** Next visibility of the reader header; [locked] = VoiceOver/TalkBack, reduce motion, the sheet or the recall mode. */
    fun next(visible: Boolean, accumulatedDy: Float, atTop: Boolean, locked: Boolean): Boolean
}
```

### 2.4 «Листать» — дополнения в `ui/feed/` (`FeedMath.kt`, `FeedViewModel.kt`)

```kotlin
sealed interface ScrollItem {
    data class Ayah(val index: Int) : ScrollItem
    data class SurahEnd(val surah: Int, val next: Int?) : ScrollItem   // next = null after 114
}
object ScrollPages {
    const val COUNT = FeedMath.TOTAL + 114            // one end page after every surah
    fun itemAt(page: Int): ScrollItem
    fun pageOfIndex(index: Int): Int
    fun indexOfPage(page: Int): Int                    // SurahEnd -> the last ayah of that surah
}
data class SurahProgress(val ayah: Int, val total: Int, val juz: Int)  // «Аят 255 из 286 · джуз 3»
```

Что добавляется в `FeedUi`:
- `page: Int` и `item: ScrollItem`;
- `surahProgress: SurahProgress` и `surahFraction: Float`;
- `bookmarked: Boolean`;
- `playingIndex: Int?` — экран листает за звуком;
- `listening: Boolean`;
- `readTranslation: Boolean`;
- `hintVisible: Boolean` — первый раз;
- `nextSurahName: String?` — для страницы конца суры.

Поля `quranFraction`, `planFraction` и `khatmOfferPage` остаются. Предложение «Отметить хатм до стр. N» показывается на странице конца суры.

Что добавляется в `FeedViewModel`:
- `fun onPagerPage(page: Int)` — основной вход пейджера; `onPage(index)` становится `internal`;
- `fun toggleBookmark(): Boolean` — возвращает новое состояние, отклик «Успех» только на `true`;
- `fun listenFromCurrent()`, `fun stopListening()`, `fun setReadTranslation(on: Boolean)`;
- `fun hintDone()` — ключ `scroll_hint_done`;
- `fun openInReader(): Dest.Reader` — на текущем аяте, `origin = "scroll"`.

У `FeedPrefs` появляются `place(): ReadingPlace?` и `savePlace(index: Int)`, а у `FeedAudio` — `listenFrom(surah, ayah)` (весь остаток суры), `stop()` и `val playing: StateFlow<Pair<Int, Int>?>`.

### 2.5 Закладки — `ui/bookmarks/BookmarkStore.kt` (новый)

```kotlin
data class Bookmark(val surah: Int, val ayah: Int, val savedAtMs: Long)
class BookmarkStore(private val prefs: KeyValueStore, private val nowMs: () -> Long = ::currentTimeMs) {
    val bookmarks: StateFlow<List<Bookmark>>                // newest first, at most 2000
    fun isBookmarked(surah: Int, ayah: Int): Boolean
    fun toggle(surah: Int, ayah: Int): Boolean              // true = now bookmarked
    fun remove(surah: Int, ayah: Int): Bookmark?
    fun restore(bookmark: Bookmark)                         // undo within 10 s
}
class BookmarksViewModel(store: BookmarkStore, home: HomeViewModel, uiPrefs: UiPrefs) : ViewModel() {
    val ui: StateFlow<BookmarksUi>                          // rows: surah name, «2:255», first words of the translation
    fun remove(surah: Int, ayah: Int); fun undo()
}
```

Ключ — `bookmarks`, формат `"s:a:ms,s:a:ms"`. Регистрируется синглтоном в `SharedUiModule`, `UiModules.kt` и `IosUiPlatformModule`.

### 2.6 Лист аята — `ui/ayah/AyahSheetViewModel.kt` (новый)

```kotlin
enum class LearnState { NOT_IN_PLAN, LEARNING, LEARNED }
@Immutable data class AyahSheetUi(
    val loaded: Boolean, val surah: Int, val ayah: Int, val surahName: String,
    val arabic: String, val translation: String?, val translationSource: String?,   // QuranEnc text verbatim
    val bookmarked: Boolean, val note: String, val similarCount: Int,
    val learn: LearnState, val stateLine: String?, val stateDue: Boolean,           // «Повторение через 3 дня»
)
class AyahSheetViewModel(
    surah: Int, ayah: Int,
    home: HomeViewModel, surahViewModel: SurahViewModel, hifz: HifzRepository, ticker: EpochDayTicker,
    notes: AyahNoteDao, bookmarks: BookmarkStore, similar: SimilarStore, uiPrefs: UiPrefs,
) : ViewModel() {
    val ui: StateFlow<AyahSheetUi>
    fun toggleBookmark(): Boolean
    fun saveNote(text: String)
    fun learnFromSurah()                 // hifz.learnNext(surah)
    fun markKnown(); fun forget()
    fun shareText(language: AppLanguage): String     // ayahShareText(...) + translation source
    fun shareLink(): String                          // DeepLink.build(READER surah/ayah)
    fun log(action: String)                          // ReadingTelemetry.logAyahAction
}
```

DI — `viewModel { (s: Int, a: Int) -> AyahSheetViewModel(s, a, get(), …) }`. На iOS — `IosUi.ayahSheet(surah:ayah:)`. Строки состояния берутся из текущей логики `AyahSheetData.of` и `MushafAyahSheet.stateLine`, перенесённой в Kotlin (`AyahSheetLines.of(schedule, hard, copy)`).

### 2.7 Плеер — `ui/player/PlayerViewModel.kt` (новый) и крючок в движке

```kotlin
@Immutable data class PlayerSheetUi(
    val surah: Int, val ayah: Int, val total: Int, val surahName: String,
    val playing: Boolean, val preparing: Boolean, val error: Boolean,
    val speed: Float, val repeatMode: RepeatMode, val ayahRepeat: Int,
    val passage: IntRange?, val repeatProgress: RepeatProgress?,
    val sleep: SleepTimer, val sleepRemainingSeconds: Int,
    val reciterName: String, val readTranslation: Boolean, val voiceMissing: Boolean,
)
class PlayerViewModel(playback: PlaybackController, home: HomeViewModel, uiPrefs: UiPrefs, voice: TranslationVoice) : ViewModel() {
    val mini: StateFlow<MiniPlayerUi?>          // the same type as now; replaces HomeUiViewModel.player for the pill
    val sheet: StateFlow<PlayerSheetUi?>
    val progress: StateFlow<Float>
    fun listenFrom(surah: Int, ayah: Int)       // the one rule: always from the given (current) ayah
    fun toggle(); fun next(); fun previous(); fun stop()
    fun setSpeed(speed: Float); fun selectRepeat(mode: RepeatMode); fun setAyahRepeat(count: Int)
    fun setPassage(from: Int, to: Int, count: Int); fun setSleep(timer: SleepTimer)
    fun setReciter(id: String); fun setReadTranslation(on: Boolean)
    fun readerRoute(): Dest.Reader?              // «Открыть в чтении»
}
```

`HomeUiViewModel.player`, `togglePlayback` и `stopPlayback` остаются в этапе 3 и уходят в Z. Новый код берёт мини-плеер из `PlayerViewModel`.

**Крючок `AyahInterlude`** (`common/audio/AyahInterlude.kt`):

```kotlin
fun interface AyahInterlude { suspend fun afterAyah(surah: Int, ayahInSurah: Int) }
interface TranslationVoice {            // Android: TextToSpeech, iOS: AVSpeechSynthesizer; the text is read as stored
    fun available(language: AppLanguage): Boolean
    suspend fun speak(text: String, language: AppLanguage): Boolean
    fun stop()
}
```

- `ReaderAudioSession` в `finishedAyah()` ждёт `interlude?.afterAyah(...)` перед паузой или эхом.
- `PlaybackController.setInterlude(AyahInterlude?)` ставит крючок.
- Пауза и стоп прерывают `speak`.
- В эхо-режиме и в последовательности урока (`playSequence`) крючок не зовётся.
- Где лежат реализации `TranslationVoice`:
  - Android: `androidMain/.../ui/playback/TtsTranslationVoice.kt` — K переносит логику из `FeedSpeaker.kt`;
  - iOS: Swift-класс `Services/SpeechTranslationVoice.swift`, отдаётся через `IosUi.setTranslationVoice(...)`; основа — `FeedSpeech.swift`.

### 2.8 Ссылки, маршруты, тексты, аналитика

- `DeepLinkKind.BOOKMARKS`. Разбор `scroll` → FEED, `bookmarks` → BOOKMARKS; `build(FEED)` → `scroll/...`; `home` для BOOKMARKS — `TabId.QURAN`.
- `Dest.Bookmarks` (data object). Строка `Origin.SCROLL = "scroll"`.
- `ui/i18n/ReadingCopy.kt` — 5 языков, `readingCopy(lang)` и `rememberReadingCopy()`. Группы строк:
  - виды и «Aa»: `viewTitle`, `view(ReaderView)`, `viewOneByOne`, `arabicSize`, `translationSize`, `fontLink`, `tapToShowArabic`;
  - ползунок: `scrubBubble(ScrubBubble)`, `backToPage(n)`;
  - звук: `listenFrom(n)`, `playerSpeed`, `playerRepeat`, `repeatAyah`, `repeatPassage`, `repeatTimes(n)`, `sleepTimer`, `reciter`, `readTranslationAfter`, `voiceMissing`, `openInReader`;
  - «⋯» чтения: `menuGoTo`, `menuCheck`, `menuReadAlong`, `menuSurahTafsir`, `menuBookmark`;
  - лист аята: `listenHere`, `bookmark`, `bookmarked`, `share`, `shareImage`, `shareText`, `shareLink`, `meaningTafsir`, `learnThis`, `learnFromSurah`, `alreadyKnow`, `checkFromHere`, `removeLearned`, `note`, `similar(n)`, `scrollFrom`;
  - «Листать»: `scrollTitle`, `scrollHint` («Листайте вверх»), `scrollListen`, `scrollSave`, `scrollShare`, `scrollArabic`, `scrollTextSize`, `surahEnd(next)`, `ayahOf(a, total, juz)`;
  - закладки: `bookmarksTitle`, `bookmarksEmpty`, `bookmarkRemoved`, `undo`;
  - кнопки «Корана»: `quranRead`, `quranScroll`, `quranFrom(name, ayah)`.
- В `IosCopy.kt` и `Bridge/Copy.swift` добавляется `copy.reading`.
- `AnalyticsScreens.BOOKMARKS` и `SCROLL`. События: `reader_view_set(view)`, `bookmark_set(on, place)`, `scrub_used`, `player_sheet_open`, `translation_voice(on)`.

### 2.9 Тесты commonTest (K)

- `ReadingPlaceTest`:
  - перенос (`last_read` выигрывает; `feed_index` переносится; ничего нет → null);
  - запись из трёх видов: `lastReadPosition` и `FeedPrefs.place` согласованы;
  - `clamp`.
- `ReaderViewTest`:
  - `derive` для каждой пары;
  - `setReaderView` пишет `layout` и `showTranslation`;
  - `setReaderLayout(LIST)` сохраняет TRANSLATION;
  - `Offered` содержит 4 вида.
- `ReaderScrubTest`:
  - `ayahAt` и `fractionOf` в обе стороны (1, 7, 286 аятов);
  - `tick` на границе джуза, например 2:142 → 2:141;
  - `juzMarks(2)`;
  - `jumpBack` на той же странице даёт null;
  - `HeaderAutoHide` (порог, верх, locked).
- `ScrollPagesTest`:
  - `COUNT`;
  - `itemAt` и `pageOfIndex` по кругу для 0, 6, 7, 6235;
  - `SurahEnd(114, null)`.
- `FeedViewModelTest` (дополнения): страница конца суры; закладка; место пишется в `ReadingPlace`; `playingIndex` двигает страницу; подсказка показывается один раз.
- `BookmarkStoreTest`: toggle, порядок, предел 2000, remove и restore, разбор битой строки.
- `AyahSheetViewModelTest` с фейками: три состояния `LearnState`, перевод без изменений (равен исходной строке), `shareText` с источником, `toggleBookmark`.
- `AyahInterludeTest`: сессия на фейковом выходе ждёт крючок, пауза его прерывает, в эхо-режиме он не зовётся.
- `DeepLinkTest`: `scroll`/`feed`/`bookmarks`, round-trip, `home`.
- `ReadingCopyTest`: 5 языков без пустых строк; нет «бесплатно / без рекламы / free / no ads»; нет слова «star» и символов ★☆✦✧✩✪✫✬✭✮✯✰.
- Обновляются `DeepLinkRoutesTest` (androidUnitTest, пакет E) и `TodayStateTest` (`QuranStrip` без строки «Продолжить»).

## 3. Пакеты (строгое владение файлами)

Перед стартом каждый агент делает rebase своей worktree на `redesign/android`: база worktree устаревшая. Симуляторы и эмуляторы — не больше двух за раз; после работы агент выключает и удаляет свой симулятор. Derived data — вне репозитория.

### K — общий Kotlin и контракты (первый, один)

**Владеет:**
- commonMain:
  - новые: `ui/reading/*`, `ui/reader/ReaderView.kt`, `ui/reader/ReaderScrub.kt`, `ui/ayah/*`, `ui/player/*`, `ui/bookmarks/*`, `common/audio/AyahInterlude.kt`, `ui/i18n/ReadingCopy.kt`;
  - правки: `ui/state/UiPrefs.kt`, `ui/reader/ReaderViewModel.kt`, `ui/mushaf/MushafViewModel.kt`, `ui/feed/FeedViewModel.kt`, `FeedMath.kt`, `FeedBindings.kt`, `common/audio/ReaderAudioSession.kt`, `ui/playback/PlaybackController.kt`, `ui/navigation/DeepLink.kt`, `Dest.kt`, `ui/today/QuranStrip*`, `common/analytics/AnalyticsCatalog.kt`, `ui/di/SharedUiModule.kt`;
  - тесты commonTest.
- iosMain: `bridge/IosUi.kt`, `bridge/IosCopy.kt`, `di/IosUiPlatformModule.kt`.
- androidMain: `ui/di/UiModules.kt`, новый `ui/playback/TtsTranslationVoice.kt`.

**Контракты-заглушки** (компилируются, рисуют минимум; дальше файлы переходят к пакету-владельцу):
- Android:
  - `ui/ayah/AyahSheetContract.kt` (заморожен): `AyahSheetActions(onListenFrom: (Int, Int) -> Unit, onScrollFrom: (Int, Int) -> Unit, onOpenTafsir: (Int, Int) -> Unit, onOpenSimilar: (Int, Int) -> Unit, onCheckFromHere: ((Int, Int) -> Unit)? = null, onOpenLesson: () -> Unit = {})`;
  - `ui/ayah/AyahSheet.kt`: заглушка `AyahSheet(surah: Int, ayah: Int, actions: AyahSheetActions, onDismiss: () -> Unit, viewModel: AyahSheetViewModel = koinViewModel(key = "ayah-$surah-$ayah") { parametersOf(surah, ayah) })` → **S**;
  - `ui/player/ListenDock.kt`: заглушка `ListenDock(surah: Int, currentAyah: Int, onOpenReader: (Dest.Reader) -> Unit, modifier: Modifier = Modifier, bottomInset: Dp = 0.dp)` — кнопка, а во время звука мини-плеер с раскрытием в лист → **P**;
  - `ui/feed/ScrollEntry.kt`: `ScrollEntryButtons(place: ReadingPlace?, onRead: () -> Unit, onScroll: () -> Unit)` → **E**.
- iOS:
  - `Features/Ayah/AyahSheetContract.swift` (заморожен): `struct AyahSheetActions { var listenFrom, scrollFrom, openTafsir, openSimilar: (Int, Int) -> Void; var checkFromHere: ((Int, Int) -> Void)?; var openLesson: () -> Void }`;
  - `Features/Ayah/AyahSheet.swift`: заглушка `AyahSheet(surah: Int, ayah: Int, actions: AyahSheetActions)` → **S**;
  - `Features/Player/ListenDock.swift`: заглушка `ListenDock(surah: Int, currentAyah: Int)` → **P**; `PlayerSheet.swift` → **P**;
  - `Bridge/Copy.swift` (+`reading`) — остаётся за K;
  - `Services/SpeechTranslationVoice.swift` — остаётся за K.

**Проверки K:** gradle-тесты, `assembleDebug`, `compileKotlinIosSimulatorArm64`, `linkDebugFrameworkIosSimulatorArm64` и `xcodebuild build`.

### После K — шесть пакетов параллельно

| Пакет | Что | Владеет (только эти файлы) |
|---|---|---|
| **AR** — Android чтение | Шапка прячется (`HeaderAutoHide`); ползунок `SurahScrubber` + пузырь (№16) + чип «Назад к стр. N»; «Aa» с видами; вид «Только перевод» с раскрытием арабского; «⋯» `DropdownMenu` (Перейти, Проверьте себя, Тафсир суры, Закладка); касание аята → `AyahSheet`; `ListenDock` вместо `PlayerDock` / `ReaderActionStrip`; подсветка при звуке (№17); №3 проверить и довести до шапки; то же в мусхафе («Aa», лист, `MiniPlayerHost` без изменений) | `ui/reader/ReaderScreen.kt`, `ui/reader/components/{ReaderTopBar,ReaderHeader,AppearanceSheet,GoToSheet,ReaderFloaters,AyahRow,SurahSheet,NextSurahCard,ReaderEnter,LabeledAction,MushafMarkViews}.kt`, новые `ui/reader/components/{SurahScrubber,BackToPageChip,ReaderMenu}.kt`, `ui/mushaf/{MushafScreen,MushafChrome,MushafCheckUi}.kt`, `home/components/SurahListRow.kt` (только ключи №3) |
| **AS** — Android лист аята | Лист: 3 круглые кнопки (Слушать отсюда, Закладка №21, Поделиться), строки (Смысл и тафсир, Учить этот аят, Заметка, Похожие аяты, Листать отсюда); каскад появления (№20); меню «Поделиться» (Текст / Ссылка) | `ui/ayah/AyahSheet.kt`, новые `ui/ayah/{AyahSheetParts,AyahLearnSheet,AyahShare}.kt`, `res/drawable/avd_bookmark_fill.xml` |
| **AP** — Android плеер | `ListenDock`: «Слушать с аята N» → мини-плеер (живая цифра, пауза, следующий) → лист плеера (скорость, повтор аят/отрывок/N раз, таймер сна, чтец, «После аята читать перевод», «Открыть в чтении») внутри окна на `AnchoredDraggable` (№18, №19); `MiniPlayerHost` раскрывает тот же лист; подпись `MiniPlayerHost` не меняется | `ui/player/ListenDock.kt`, новые `ui/player/{MiniPlayerBar,PlayerSheet,PlayerSheetRows}.kt`, `home/components/MiniPlayer.kt` |
| **AL** — Android «Листать» | Экран §3.3–3.7 на `VerticalPager` по `ScrollPages`: таблетка «Аль-Бакара · 255 ▾» → `GoToSheet` (только вызов), шкала суры справа с касанием, стеклянная панель «Слушать / Сохранить / Поделиться», «⋯», конец суры, подсказка, двойное касание, долгое нажатие, касание для чистого экрана; №13, 14, 15 | `ui/feed/FeedScreen.kt`, `ui/feed/FeedSpeaker.kt`, новые `ui/feed/{ScrollPage,ScrollChrome,SurahEndPage,BookmarkPen}.kt` |
| **AE** — Android входы | Кнопки «Читать / Листать» + строка места на «Коране» (вместо `FeedEntryCard`); «⋯ → Закладки»; экран «Закладки» с отменой; карточка «Листать смыслы» на «Сегодня»; маршруты `Dest.Bookmarks`, ссылки `scroll`/`bookmarks` | `ui/QuranHifzApp.kt`, `ui/navigation/{DeepLinkNavigation,MainTabs}.kt`, `androidUnitTest/.../DeepLinkRoutesTest.kt`, `ui/home/QuranTab.kt`, `ui/home/components/{TopBarActions,FeedEntryRow,HeroCard}.kt`, `ui/feed/FeedEntryCard.kt`, `ui/feed/ScrollEntry.kt`, новый `ui/bookmarks/BookmarksScreen.kt`, `ui/today/TodayCards.kt` |
| **IR** — iOS чтение | То же, что AR: шапка, ползунок (`DragGesture` + пузырь + `sensoryFeedback`), чип, «Aa» с видами, «Только перевод», `Menu` «⋯», касание → `AyahSheet`, `ListenDock` вместо `PlayerDock` в чтении, подсветка (№17), то же в мусхафе; удаляет `AyahSheetContent` и `MushafAyahSheet` | `Features/Reader/*` (все файлы), `Features/Mushaf/*` (все файлы). №3 на iOS уже даёт зум со строки — только проверить |
| **IS** — iOS лист аята | Как AS; «Поделиться»: `ShareLink` (текст, ссылка) и «Картинка» → `WallpaperScreen` | `Features/Ayah/AyahSheet.swift`, новые `Features/Ayah/{AyahSheetParts,AyahLearnSheet}.swift`, `Features/Wallpaper/*` |
| **IP** — iOS плеер | Как AP: `ListenDock`, `PlayerSheet` (зум из мини-плеера, №18), №19; мини-плеер вкладок раскрывает лист; `tabViewBottomAccessory` на iOS 26 — только если системный вид не хуже, иначе `MiniPlayerSlot` | `Features/Player/*` (кроме удаления старых файлов — это Z), `Features/Shell/MiniPlayerSlot.swift` |
| **IL** — iOS «Листать» | Как AL: `ScrollView(.vertical)` + `.scrollTargetBehavior(.paging)` + `scrollPosition(id:)` + `scrollTransition`; обложка `router.feed` прежняя | `Features/Feed/{FeedScreen,FeedModel,FeedSpeech}.swift`, новые `Features/Feed/{ScrollPage,ScrollChrome,SurahEndPage,BookmarkPen}.swift` |
| **IE** — iOS входы | Как AE: кнопки на «Коране», «⋯ → Закладки», `Route.bookmarks` + экран, `open(url:)` для `scroll`/`bookmarks`, карточка «Сегодня» | `App/Router.swift`, `Features/Shell/MainTabs.swift`, `Features/Home/{QuranTab,QuranTabParts,HomeModel}.swift`, `Features/Feed/FeedEntryRow.swift`, новый `Features/Bookmarks/BookmarksScreen.swift`, `Features/Today/TodayCards.swift` |

Все десять пакетов после K идут параллельно: их файлы не пересекаются. Правила:
- **AR / IR** только вставляют `AyahSheet` и `ListenDock` по замороженным подписям. Они не правят файлы S/P.
- **S / P / L** не трогают `Router`, `NavController` и `QuranHifzApp`: навигация — только через замыкания контрактов (`AyahSheetActions`, `onOpenReader`). Существующие колбэки `onOpenFeed(surah, ayah)` у `ReaderScreen` и `MushafScreen` уже ведут в `Dest.Feed`, поэтому «По одному аяту» и «Листать отсюда» новой навигации не требуют.
- **L** берёт закладку и место только из `FeedViewModel`.
- Новые Swift-файлы не требуют правок pbxproj: папки синхронизируются сами.

**Порядок слияния:** K → AS → AP → AL → AR → AE → IS → IP → IL → IR → IE → **Z**. Пакеты-хозяева (AR, IR) идут после S и P, чтобы на ревью было видно настоящий лист и плеер.

### Z — чистка (после всех)

- **Этап 3.** Удалить:
  - Android: `reader/components/{AyahSheet,AyahActionRow,PlayerDock,PlayerDockBody,PlayerDockState,ReaderActionStrip}.kt`, `ui/reader/AyahActionRowState.kt`, `ui/reader/components/AyahSheetModel.kt`;
  - iOS: `Features/Player/PlayerDock.swift`, `PlayerDockBody.swift` (оставить `ReciterPickerSheet`, если его взял `PlayerSheet`);
  - общий Kotlin: `HomeUiViewModel.player/togglePlayback/stopPlayback`, `MushafViewModel`-мини-плеер, `UiPrefs.feedIndex/saveFeedIndex`.
  - Закладки добавить в `BackupSettings` терпимым полем.
- **Хвост этапа 2.**
  - Убрать `MainTab.Lesson/Progress` и `DeepLinkTarget.tab`; обновить `MainTabTest`, `LessonStripTest`, `AnalyticsCatalogTest`.
  - Общий HomeModel для оболочки и «Сегодня» на iOS.
  - «Что нового» на самом крупном тексте.
  - «Аят дня» — только ссылка.
  - Карточка «Повторение» открывает урок.

## 4. Движение и отклик

Отклик — только по грамматике этапа 0 (`QhHaptics` / `LocalHaptics`). Переключатель «Вибрация» выключает всё. Во время чтения Корана рядом с аятом ничего не прыгает.

| № | Что | iOS | Android | Отклик | «Уменьшение движения» |
|---|---|---|---|---|---|
| 3 | Строка суры → чтение: номер и название в шапку | Уже есть: `qhZoomSource(QhZoomID.surah(n))` + `navigationTransition(.zoom)`. `matchedGeometryEffect` через push не работает, поэтому зум остаётся | Уже есть: `sharedBoundsKey(surahContainer)`, `sharedElementKey(surahBadge)` в `SurahListRow` ↔ `ReaderHeader`; AR добавляет `surahTitle` в шапке при свёрнутом заголовке | — | Затухание 150 мс (помощники уже выключаются) |
| 13 | «Листать»: смена аята, арабский чуть отстаёт | `ScrollView` + `LazyVStack` + `.scrollTargetBehavior(.paging)` + `.scrollTransition { $0.offset(y: phase.value * 24) }` только у арабского | `VerticalPager(beyondViewportPageCount = 1)`; `graphicsLayer { translationY = pageOffset * 0.15f * size.height }` у арабского; пружина `QhMotion` в `snapAnimationSpec` | **Выбор**, когда страница встала (`settledPage`), не во время жеста | Без отставания, щелчок затуханием 150 мс |
| 14 | Двойное касание: закладка рисуется пером | `Path` ленты + `.trim(from: 0, to: t)` 0,45 с, затем `bookmark.fill` | `PathMeasure.getSegment` в `Canvas`, `Animatable(0f..1f)` 450 мс | **Успех** только при `toggleBookmark() == true`; снятие закладки без отклика | Готовый значок появляется затуханием |
| 15 | Первый раз: следующий аят подпрыгивает | `PhaseAnimator([0, -24, 0])`, один раз через 0,8 с, `trigger: hintVisible` | `Animatable` translationY 0 → −24 dp → 0 (spring), один раз | — | Без прыжка, только надпись «Листайте вверх» |
| 16 | Ползунок: пузырь «Аят · стр. · джуз» | Пузырь `.transition(.scale(0.9).combined(with: .opacity))` с `QhMotion.snappy`; `.sensoryFeedback(.selection, trigger: ayah)`; на границе джуза `.impact(.light)` | `animateDpAsState(spring)` для смещения пузыря, `AnimatedVisibility`; `SEGMENT_TICK` / `CLOCK_TICK` на `ScrubTick.AYAH`, `CONTEXT_CLICK` на `JUZ`; не чаще 40 мс | **Выбор** на аяте, **Лёгкий** на джузе | Пузырь без пружины, затухание |
| 17 | Подсветка аята при звуке | `.background(playing ? highlight : .clear)` + `.animation(.easeInOut(duration: 0.2), value:)`; прокрутка `scrollTo(anchor: 0.3)` с `withAnimation(QhMotion.gentle)` | `animateColorAsState(tween(200))`; `animateScrollToItem` | — | Подсветка 150 мс, прокрутка без анимации |
| 18 | Мини-плеер → лист плеера | `.matchedTransitionSource(id: "player", in: ns)` на мини-плеере + `.navigationTransition(.zoom(sourceID: "player", in: ns))` на `.sheet`; на iOS 26 на вкладках — `tabViewBottomAccessory`, если не хуже | Одна поверхность в окне: `AnchoredDraggable` (механика `PlayerDock`) + `SharedTransitionLayout`/`sharedBounds(SharedKeys.PlayerDock)` между полоской и листом. `ModalBottomSheet` не берём: он в другом окне, общий элемент туда не долетит | — (раскрытие листа: **Лёгкий** по этапу 0) | Обычный лист и затухание |
| 19 | Плей / пауза перетекают | `.contentTransition(.symbolEffect(.replace))` у кнопок `ListenDock`, `PlayerSheet` и мини-плеера (этап 0) | `AnimatedContent` (затухание + масштаб) — уже `AnimatedGlyph`; проверить в новых кнопках | **Лёгкий** на плей/пауза | Затухание |
| 20 | Лист аята: кнопки по очереди | `.sheet` + три кнопки `.transition(.opacity.combined(with: .offset(y: 8)))` с задержкой 0 / 40 / 80 мс | `ModalBottomSheet` + `AnimatedVisibility(enter = fadeIn + slideInVertically { it / 4 })` с `delayMillis` 0 / 40 / 80 | — | Всё сразу, затухание |
| 21 | Закладка в листе заполняется | `Image(systemName: bookmarked ? "bookmark.fill" : "bookmark").contentTransition(.symbolEffect(.replace)).symbolEffect(.bounce, value: bookmarked)` | `AnimatedImageVector` из `avd_bookmark_fill.xml` (контур → заливка), `rememberAnimatedVectorPainter` | **Успех** при установке, снятие без отклика | Мгновенная замена значка |

Без номера: шапка прячется — iOS `.toolbarVisibility(.hidden, for: .navigationBar)` с `withAnimation(QhMotion.snappy)`, Android `AnimatedVisibility(slideInVertically + fadeIn)`. Без отклика.

Нажатие (№6) — через `pressable` / `QhPressStyle`, без отклика по умолчанию.

Тишина:
- ошибки звука и сети без отклика (`reject`);
- `segment` не звучит на каждой странице при автопрокрутке за звуком в «Листать» — только при жесте человека.

## 5. Проверка

**Сборки и тесты:**
- `./gradlew :composeApp:testDebugUnitTest :composeApp:assembleDebug :composeApp:compileKotlinIosSimulatorArm64` (каждый пакет и после каждого слияния).
- iOS: `./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64` и `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -destination 'generic/platform=iOS Simulator' -derivedDataPath <вне репозитория> build`; после Z — `xcodebuild test` (51+ тест).
- Поиск запретов по изменённым файлам: `rg -n "бесплатно|без рекламы|free, no ads|star\.|★|☆|✦" composeApp/src iosApp/iosApp` — пусто.

**Ручная проверка** (iPhone 17 / iOS 26 и iPhone на iOS 18; эмулятор Android 15 и API 26; не больше двух устройств сразу):
1. **Одно место.** В «Листать» дойти до 2:260 → «Сегодня»: «Продолжить» открывает 2:260 в чтении; в «Страницах» — страницу этого аята; строка на «Коране» — «Аль-Бакара · 260». Перезапуск приложения место сохраняет. Старый `feed_index` на обновлённой установке переносится.
2. **«Aa».** Пять видов; «Только перевод» и касание показывает арабский; «Страницы» уводит в мусхаф на том же аяте; «По одному аяту» — в «Листать» на том же аяте; размеры арабского и перевода раздельные.
3. **Ползунок.** Тянуть: пузырь, щелчки, сильнее на джузе (2:142); после прыжка чип «Назад к стр. N» возвращает. Касание по номеру страницы открывает «Перейти».
4. **Шапка.** Прячется и возвращается; с VoiceOver / TalkBack не прячется.
5. **Звук.**
   - «Слушать с аята N» всегда с текущего.
   - Мини-плеер: живая цифра, пауза, следующий.
   - Лист: скорость, повтор (аят / отрывок / N раз, «Повтор 3 из 10» видно), таймер, чтец, «После аята читать перевод» (RU, EN; язык без голоса гаснет).
   - Экран заблокирован — звук идёт.
   - Мини-плеер на вкладках раскрывает тот же лист.
6. **Лист аята** один и тот же из чтения, «Страниц» и «Листать» (⋯ → «Открыть в чтении» → касание). Работают:
   - Слушать отсюда, Закладка, Поделиться (текст и ссылка; на iOS картинка);
   - Смысл и тафсир; Учить этот аят (оба состояния);
   - Заметка (несохранённая сохраняется при закрытии); Похожие аяты; Листать отсюда.
   Текст перевода QuranEnc совпадает с источником.
7. **«Листать».** Пружина и отставание арабского; двойное касание рисует закладку; долгое нажатие показывает «Поделиться»; касание прячет панели; подсказка один раз; страница «Конец суры» и «Следующая: Аль-Имран»; «Слушать» листает сам; таблетка открывает выбор суры; шкала суры показывает «Аят 255 из 286 · джуз 3».
8. **Закладки.** «Коран → ⋯ → Закладки», удаление с отменой 10 с. Ссылки `quranhifz://scroll/2/255`, `quranhifz://feed/2/255`, `quranhifz://bookmarks` работают (`xcrun simctl openurl`, `adb shell am start -d`).
9. **Каждый экран** в светлой и тёмной теме, на самом крупном тексте (AX5 / шрифт 2×), с «Уменьшением движения» вкл/выкл (табл. §4), с «Понижением прозрачности» (у стекла сплошная подложка).
10. **Звёзд нет:** значки закладки — лента.

**После этапа:** проход дизайнера-ревьюера по всем экранам, запись экрана для владельца, раздел «Итог» в этом файле.

## 6. Риски

1. `ReaderScreen.kt` (1149 строк) и `ReaderScreen.swift` — самые большие правки. AR и IR — главные пакеты по времени; лист и плеер у них только вставляются.
2. Крючок `AyahInterlude` в движке может сбить подсчёт повторов и эхо. Тест обязателен; в последовательностях урока крючок выключен.
3. Пейджер на 6350 страниц с окном загрузки ±3. iOS `LazyVStack` с `.paging` и id-позицией нужно проверить на 120 Гц и iPhone 12.
4. Общий элемент на Android между полоской и листом работает только внутри одного окна: лист плеера не `ModalBottomSheet`.
5. `tabViewBottomAccessory` есть только на iOS 26; на iOS 18 остаётся `MiniPlayerSlot`.
6. Закладки вне резервной копии до Z.
7. «Учить этот аят» стартует с суры, а не с аята: в модели плана нет начала с аята. Если владелец хочет аят, нужен этап 6 (урок).

## Приложение: как K сделан на самом деле (слито в 5f97986) — читать вместе с §2

Отступления от §2 (они главнее §2):
1. `FeedUi.page` теперь страница пейджера. Прежний `page` (страница мусхафа текущего аята) называется `mushafPage`.
2. `FeedViewModel.onPage(index)` остаётся публичным и пересылает в `onPagerPage(ScrollPages.pageOfIndex(index))`. Новые экраны вызывают `onPagerPage`.
3. Добавки `FeedAudio`/`FeedPrefs` (`listenFrom`, `stop`, `playing`, `place`, `savePlace`, `readTranslation`, `setReadTranslation`, `hintDone`, `markHintDone`) имеют реализации по умолчанию. У `FeedViewModel` последний необязательный параметр — `bookmarks: BookmarkStore? = null`.
4. У `UiPrefs` второй необязательный параметр — `legacy: LegacyReaderSettings`, нужен только тестам.
5. `UiPrefs.setReaderView(PAGES)` не трогает флаг перевода.
6. Новые члены `UiPrefs`: `readTranslationAfter`/`setReadTranslationAfter`, `scrollHintDone()`/`setScrollHintDone()`.
7. `BookmarksViewModel(..., reference: QuranReferenceRepository? = null)` и `setLanguage(AppLanguage)`. `BookmarkRow.preview` содержит перевод целиком: экран ограничивает строки (`lineLimit`/`maxLines`), но текст не обрезает. Добавлена функция `currentTimeMs()`.
8. `AyahSheetViewModel.log(action, from)` — перегрузка метода `log`.
9. `ScrollEntryButtons(..., modifier)` — необязательный последний параметр.
10. iOS-голос перевода: Swift реализует `IosSpeechBackend` (`available(languageTag:)`, `speak(text:languageTag:onDone:)`, `stop()`). Регистрация: `IosUi.shared.setTranslationVoice(backend: SpeechTranslationVoice.shared)` в `ServicesBootstrap`.
11. Временные заглушки, которые заменят пакеты:
    - `DeepLinkNavigation.kt`: BOOKMARKS даёт пустой стек, настоящий маршрут сделает пакет экранов входа Android;
    - `Router.swift`: `case .bookmarks: break`, настоящий маршрут сделает пакет экранов входа iOS.
12. RU: «Проверьте себя отсюда».
13. `quranhifz://feed/2` (только сура) теперь разбирается.

Имена в Swift совпадают с Kotlin, суффикса `_` нет. Особенности:
- `ScrollItem`: `onEnum(of:)` → `.ayah(index)` / `.surahEnd(surah, next: KotlinInt?)`;
- `ScrubTick.none` может путаться с `Optional.none`;
- `PlayerSheetUi.passage` имеет тип `KotlinIntRange?`;
- заглушка листа на iOS — `AyahSheetStateModel` (не `AyahSheetModel`);
- тексты: `copy.reading` (`ReadingCopy`), например `listenFrom(ayah:)`, `scrubBubble(bubble:)`, `backToPage(page:)`, `repeatTimes(count:)`, `similar(count:)`, `surahEnd(next:)`, `ayahOf(ayah:total:juz:)`, `quranFrom(name:ayah:)`, `view(value:)`.

Пакеты после K объединены в шесть, чтобы меньше сборок шло одновременно:

| Пакет | Объединяет |
|---|---|
| **A1** | AR + AS: чтение, мусхаф и лист аята на Android |
| **A2** | AP + AL: плеер и «Листать» на Android |
| **A3** | AE: экраны входа и закладки на Android |
| **I1** | IR + IS: чтение, мусхаф и лист аята на iOS |
| **I2** | IP + IL: плеер и «Листать» на iOS |
| **I3** | IE: экраны входа и закладки на iOS |

Владение файлами — объединение владений из §3. Порядок слияния: A1, A2, A3, I1, I2, I3, потом Z.

## Итог (2026-11-28)

**Слито в `redesign/android`** (локально, не отправлено): все пакеты K, AS, AP, AL, AR, AE, IS, IP, IL, IR, IE, затем Z и правки дизайнера.

**Проверено:**
- Android: `testDebugUnitTest` (2481+ тестов), `assembleDebug` и `compileKotlinIosSimulatorArm64` проходят.
- iOS: `xcodebuild build` проходит; `test` — во временном worktree.
- Симулятор iPhone 17: «Коран», «Листать», читалка, «Aa», лист аята, плеер и лист плеера, закладки. Проверены светлая и тёмная тема и AX5.
- Эмулятор: «Листать», читалка, лист аята, мини-плеер.

**Найдено при проверке и исправлено:**
- **iOS:**
  - «Листать» при открытии стоял между страницами. Теперь пейджер на весь экран, без безопасной зоны; отступы заданы явно.
  - Над читалкой и мусхафом было два мини-плеера: аксессуар таб-бара виден и при скрытом таб-баре. Добавлен `ownsMiniPlayer()`.
  - Пунктирный кружок в листе аята: нет `QuranGlyphs.prepare`.
  - Заголовок листа плеера был «Открыть плеер», теперь «Играет сейчас»; крестик нейтральный.
  - У закладок было два заголовка.
  - Панели «Листать» на AX5 ломали слова. Теперь они растут только до accessibility1, есть просмотр крупного текста.
- **Android:**
  - Ссылка уводила на сохранённое место, а страница оставалась пустой: гонка между стартом пейджера и VM.
  - Длинный аят залезал под пилюлю.
  - Порог листания снижен до 0,25.
  - Отклик только на свайп человека.
- **Дизайнер (15 пунктов, сделаны все; №7 — после решения владельца):**
  - Длинный аят: затухание, полоса прокрутки, «⌄ Аят продолжается»; следующий аят виден только в конце.
  - iOS: передача свайпа на краях внутренней прокрутки.
  - Арабский не растёт сверх xxxLarge.
  - Двойное касание только добавляет закладку.
  - Лист аята iOS открывается на 0,75 высоты, со сносками.
  - Тексты «Смыслы» заменены на «Листать».
  - Android: короткий аят по центру, панели до шрифта 1,3.
  - Мягкий край под плеером в читалке.
  - «2:255» цветом inkSecondary.
  - Предпросмотр «Вида текста».
  - «Продолжим с: …».
  - Паритет подписей и значков.
  - «· 1×» скрыто при обычной скорости.
- **Z:**
  - Удалены старые AyahSheet, AyahActionRow, PlayerDock*, ReaderActionStrip, FeedSpeaker/FeedSpeech, MainTab, `DeepLinkTarget.tab`.
  - Старые API плеера в Home и Mushaf, `UiPrefs.feedIndex`.
  - Закладки добавлены в резервную копию: поле терпимое, при импорте слияние.
  - Новые тексты: «Конец суры», «Удалить закладку».

**Открыто:**
- №7 сделан по решению владельца: везде «Закладка / В закладках», «Сохранить» убрано.
- Носители tg/uz/tr: новые строки этапа 3.
- Хвост этапа 2, не сделано: общий HomeModel, «Что нового» на AX5, «Аят дня» только ссылкой, «Повторение» открывает урок.
- VoiceOver в «Листать» не читает арабский (скрыт из озвучки).
- Лист аята iOS на самом маленьком iPhone не проверен.
