package tj.app.quran_todo.ui.feed

import androidx.compose.runtime.Immutable
import tj.app.quran_todo.common.utils.currentLocalDate
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.ui.home.SearchItem
import tj.app.quran_todo.ui.home.SurahSearch
import tj.app.quran_todo.ui.today.DayAyah

/** A place of the picker «Перейти» of «Листать»: a surah and an ayah inside it. */
@Immutable
data class PickerTarget(val surah: Int, val ayah: Int) {
    /** "2:255". */
    val reference: String get() = "$surah:$ayah"
}

/**
 * The pure rules of the picker «Перейти» of «Листать» (mockup ScrollPicker): the two wheels (surah, ayah), the three chips and the
 * search field. Shared by Android and iOS; the sheets only draw and keep the chosen values.
 */
object FeedPicker {
    fun ayahCount(surah: Int): Int = QuranFacts.ayahCount(surah.coerceIn(1, QuranFacts.SURAH_COUNT))

    /** [ayah] limited to 1..ayah count of [surah] (a change of the surah pulls the ayah back inside the new surah). */
    fun clampAyah(surah: Int, ayah: Int): Int = ayah.coerceIn(1, ayahCount(surah).coerceAtLeast(1))

    /** The juz of [surah]:[ayah] for the info line "Al-Baqarah · 286 ayahs · juz 3". */
    fun juzOf(surah: Int, ayah: Int): Int {
        val s = surah.coerceIn(1, QuranFacts.SURAH_COUNT)
        return FeedMath.juzOf(FeedMath.indexOf(s, clampAyah(s, ayah)))
    }

    /** The chip «Начало суры»: the first ayah of [surah]. */
    fun startOf(surah: Int): PickerTarget = PickerTarget(surah.coerceIn(1, QuranFacts.SURAH_COUNT), 1)

    /** The chip «Где остановились»: the place of reading ([FeedUi.resumeIndex]); null on a first use (the chip is off). */
    fun placeOf(resumeIndex: Int?): PickerTarget? =
        resumeIndex?.let { FeedMath.positionOf(it) }?.let { PickerTarget(it.surah, it.ayah) }

    /** The chip «Аят дня»: the ayah of the day of the person's calendar day (the same as on the Today tab). */
    fun dayAyah(): PickerTarget = DayAyah.pick(currentLocalDate().toEpochDays()).let { PickerTarget(it.surah, it.ayah) }

    /**
     * What the search field points at: `2:255` is that ayah; a surah number or a name (in any script) is the first ayah of the first
     * surah that matches. Null when the text is empty or points nowhere.
     */
    fun resolve(query: String, names: List<FeedSurahName>): PickerTarget? {
        if (query.isBlank()) return null
        SurahSearch.parseAyahReference(query)?.let { return PickerTarget(it.surah, it.ayah) }
        val items = names.ifEmpty { (1..QuranFacts.SURAH_COUNT).map { FeedSurahName(it, "№ $it") } }.map {
            SearchItem(number = it.number, names = listOf(it.name) + it.alternatives, arabic = listOfNotNull(it.arabic.takeIf(String::isNotBlank)))
        }
        val found = SurahSearch.Index.build(items).search(query).firstOrNull() ?: return null
        return PickerTarget(found, 1)
    }
}
