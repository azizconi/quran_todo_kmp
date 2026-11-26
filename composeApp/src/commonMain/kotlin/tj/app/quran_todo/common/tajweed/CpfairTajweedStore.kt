package tj.app.quran_todo.common.tajweed

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import qurantodo.composeapp.generated.resources.Res
import tj.app.quran_todo.data.bundled.QuranFacts

/**
 * The tajweed of `cpfair/quran-tajweed` that ships inside the app (`composeResources/files/tajweed/cpfair-v1.tsv`, see [CpfairTajweed]):
 * the file is read once and kept as text, a surah is cut out and parsed when it is asked for. No network, no download.
 *
 * [readBytes] is a parameter so that it can be tested without the resources machinery.
 */
class CpfairTajweedStore(
    private val readBytes: suspend (String) -> ByteArray = { path -> Res.readBytes(path) },
) {
    private val lock = Mutex()
    private var file: String? = null

    /** The ayahs of [surah] (their text and rules, ready for [TajweedAlignment.align]), or null when the file is missing or damaged. */
    suspend fun surah(surah: Int): List<TajweedAyah>? = withContext(Dispatchers.Default) {
        if (surah !in 1..QuranFacts.SURAH_COUNT) return@withContext null
        val text = lock.withLock {
            file ?: try {
                readBytes(PATH).decodeToString().also { file = it }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        } ?: return@withContext null
        CpfairTajweed.decodeSurah(text, surah, QuranFacts.ayahCount(surah))
    }

    companion object {
        const val PATH = "files/tajweed/cpfair-v1.tsv"

        /** The line that credits the author (CC BY 4.0 asks for it); shown in the legend of the tajweed sheet and in the sources. */
        const val CREDIT = "Tajweed: cpfair/quran-tajweed, CC BY 4.0"

        /** The store the app uses. */
        val shared: CpfairTajweedStore by lazy { CpfairTajweedStore() }
    }
}
