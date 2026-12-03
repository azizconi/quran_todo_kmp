package tj.app.quran_todo.bridge

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.database.entity.quran.SurahWithAyahs
import tj.app.quran_todo.domain.repository.QuranReferenceRepository
import tj.app.quran_todo.ui.state.HomeViewModel
import tj.app.quran_todo.ui.reader.cutBismillah
import tj.app.quran_todo.ui.reminder.ReminderSurahNames

/** One ayah as the wallpaper and the widgets draw it: the Arabic text (without the bismillah line) and the chosen translation, if any. */
class IosAyahText(val surah: Int, val ayah: Int, val arabic: String, val translation: String?)

/**
 * Door of the SwiftUI wallpapers and widgets into the text of any ayah (no view model): the Arabic text of the loaded Quran and the
 * translation edition the person chose for the language. Never throws; a failure gives an empty list or names without text.
 */
object IosAyahBridge {
    private val koin get() = KoinPlatform.getKoin()

    private suspend fun quran(): List<SurahWithAyahs> {
        val home = koin.get<HomeViewModel>()
        home.uiState.value.completeQuran.takeIf { it.isNotEmpty() }?.let { return it }
        home.ensureFullQuran()
        return withTimeoutOrNull(8_000L) { home.uiState.map { it.completeQuran }.first { it.isNotEmpty() } } ?: emptyList()
    }

    /** Ayahs [from]..[to] of [surah] (clamped to the surah), in order; an empty list when the Quran is not loaded. */
    suspend fun texts(surah: Int, from: Int, to: Int, language: AppLanguage): List<IosAyahText> = try {
        val complete = quran().firstOrNull { it.surah.number == surah }
        if (complete == null) {
            emptyList()
        } else {
            val ayahs = complete.ayahs.sortedBy { it.numberInSurah }
            val translations = try {
                koin.get<QuranReferenceRepository>().getAyahTranslations(surah, language, ayahs.size)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyMap()
            }
            val low = from.coerceIn(1, ayahs.size)
            val high = to.coerceIn(low, ayahs.size)
            ayahs.filter { it.numberInSurah in low..high }.map {
                IosAyahText(
                    surah = surah,
                    ayah = it.numberInSurah,
                    arabic = cutBismillah(surah, it.numberInSurah, it.text).trim(),
                    translation = translations[it.number]?.trim()?.takeIf { text -> text.isNotEmpty() },
                )
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        emptyList()
    }

    /** The names of the 114 surahs in the language (index 0 is Al-Fatihah), by the naming rule of the app; "№ n" where there is none. */
    suspend fun surahNames(language: AppLanguage): List<String> = try {
        val name = ReminderSurahNames(koin.get(), koin.get()).forLanguage(language)
        (1..114).map(name)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        (1..114).map { "№ $it" }
    }
}
