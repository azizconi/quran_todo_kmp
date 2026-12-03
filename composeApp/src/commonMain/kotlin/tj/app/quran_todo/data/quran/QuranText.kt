package tj.app.quran_todo.data.quran

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import tj.app.quran_todo.data.bundled.BundledQuranSource
import tj.app.quran_todo.data.database.dao.QuranDao
import tj.app.quran_todo.data.database.entity.quran.AyahEntity
import tj.app.quran_todo.data.database.entity.quran.SurahEntity
import tj.app.quran_todo.data.database.entity.quran.SurahWithAyahs
import tj.app.quran_todo.domain.repository.QuranRemoteRepository
import kotlin.concurrent.Volatile

/**
 * The Arabic text by the piece a screen needs (docs/redesign/STARTUP_LOADING_PLAN.md): one surah, one ayah, one page, the 114 surah
 * rows. A screen never waits for the whole Quran (`HomeViewModel.completeQuran`, loaded later in the background).
 *
 * Each call answers from memory when the whole Quran is already there ([offerFull]), otherwise with one short query. The first call
 * after an install waits for the bundled text to be written ([QuranRemoteRepository.ensureQuranInstalled], a no-op once done).
 * Ayahs come sorted by their number in the surah.
 */
class QuranText(
    private val dao: QuranDao,
    private val repository: QuranRemoteRepository,
) {
    @Volatile
    private var full: Map<Int, SurahWithAyahs>? = null

    @Volatile
    private var surahRows: List<SurahEntity>? = null

    /** The last surahs read one by one (copy on write: a lost update only costs one more query). */
    @Volatile
    private var recent: Map<Int, SurahWithAyahs> = emptyMap()

    /** The whole Quran once it is loaded: later calls answer from it. */
    fun offerFull(quran: List<SurahWithAyahs>) {
        if (quran.size < SURAH_COUNT) return
        full = quran.associateBy { it.surah.number }.mapValues { (_, s) -> s.sorted() }
    }

    /** The surah from memory without any disk work, or null (for code that must not suspend). */
    fun surahNow(number: Int): SurahWithAyahs? = full?.get(number) ?: recent[number]

    suspend fun surah(number: Int): SurahWithAyahs? {
        surahNow(number)?.let { return it }
        return io {
            repository.ensureQuranInstalled()
            dao.getSurahWithAyahs(BundledQuranSource.EDITION_ID, number)?.sorted()
        }?.also { loaded ->
            recent = (recent - number + (number to loaded)).entries.toList().takeLast(RECENT_LIMIT).associate { it.key to it.value }
        }
    }

    suspend fun ayah(surah: Int, ayah: Int): AyahEntity? {
        surahNow(surah)?.let { s -> return s.ayahs.firstOrNull { it.numberInSurah == ayah } }
        return io {
            repository.ensureQuranInstalled()
            dao.getAyah(surah, ayah)
        }
    }

    /** The last ayah of [surah]; null for a surah number out of range. */
    suspend fun lastAyahOf(surah: Int): AyahEntity? {
        if (surah !in 1..SURAH_COUNT) return null
        surahNow(surah)?.let { return it.ayahs.lastOrNull() }
        return io {
            repository.ensureQuranInstalled()
            dao.getLastAyahOfSurah(surah)
        }
    }

    /** The ayahs printed on mushaf [page], in reading order. */
    suspend fun page(page: Int): List<AyahEntity> {
        full?.let { quran ->
            return quran.values.asSequence().flatMap { it.ayahs }.filter { it.page == page }.sortedBy { it.number }.toList()
        }
        return io {
            repository.ensureQuranInstalled()
            dao.getAyahsOfPage(page)
        }
    }

    /** The 114 surah rows (names, revelation type), without ayahs. */
    suspend fun surahs(): List<SurahEntity> {
        full?.let { quran -> return quran.values.map { it.surah }.sortedBy { it.number } }
        surahRows?.let { return it }
        return io {
            repository.ensureQuranInstalled()
            dao.getSurahs(BundledQuranSource.EDITION_ID)
        }.also { if (it.size == SURAH_COUNT) surahRows = it }
    }

    private fun SurahWithAyahs.sorted(): SurahWithAyahs = copy(ayahs = ayahs.sortedBy { it.numberInSurah })

    private suspend fun <T> io(block: suspend () -> T): T = withContext(Dispatchers.IO) { block() }

    private companion object {
        const val SURAH_COUNT = 114
        const val RECENT_LIMIT = 8
    }
}
