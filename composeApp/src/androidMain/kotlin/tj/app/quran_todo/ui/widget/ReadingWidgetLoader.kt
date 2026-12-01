package tj.app.quran_todo.ui.widget

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.reminder.ReminderChannel
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.database.dao.QuranDao
import tj.app.quran_todo.domain.repository.QuranReferenceRepository
import tj.app.quran_todo.hifz.EpochDays
import tj.app.quran_todo.ui.i18n.widgetCopy
import tj.app.quran_todo.ui.reader.cutBismillah
import tj.app.quran_todo.ui.reminder.ReminderSurahNames
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.today.DayAyah

/** What the widget "Continue reading" shows: where the person stopped (null [surah]: nothing was read yet), with the words already in the language of the app. */
internal data class ContinueWidgetModel(
    val label: String,
    val title: String,
    /** "ayah 12 / 40"; null when there is no reading place. */
    val place: String?,
    /** "2:255"; null when there is no reading place. */
    val reference: String?,
    val progress: Float,
    val surah: Int,
    val ayah: Int,
)

/** What the widget "Ayah of the day" shows; the texts are the ones the reader shows, never cut or changed. */
internal data class AyahWidgetModel(
    val label: String,
    val reference: String,
    val arabic: String,
    val translation: String?,
    val surah: Int,
    val ayah: Int,
)

/**
 * Reads what the two reading widgets show, once per draw: the one saved reading place ([UiPrefs.readingPlace], the place the Today card and
 * the reader share) and the ayah of the day (the rule of [DayAyah], the same as iOS), with the translation of the edition the person chose
 * (bundled QuranEnc files, the way the card of Today reads it). The widget may be drawn in a process that was just started for it: the
 * singletons come from Koin, which the application class starts first.
 */
internal object ReadingWidgetLoader {
    private const val TRANSLATION_TIMEOUT_MS = 4_000L

    suspend fun loadContinue(@Suppress("UNUSED_PARAMETER") context: Context): ContinueWidgetModel? =
        try {
            val koin = KoinPlatform.getKoin()
            val language = ReminderChannel.currentLanguage()
            val copy = widgetCopy(language)
            val place = koin.get<UiPrefs>().readingPlace.value
            if (place == null) {
                // Nothing read yet: the same invitation as iOS, a tap opens Al-Fatihah.
                ContinueWidgetModel(copy.continueTitle, copy.startReading, null, null, 0f, 1, 1)
            } else {
                val names = ReminderSurahNames(koin.get(), koin.get()).forLanguage(language)
                val count = QuranFacts.ayahCount(place.surah)
                ContinueWidgetModel(
                    label = copy.continueTitle,
                    title = names(place.surah),
                    place = "${copy.ayahWord} ${place.ayah} / $count",
                    reference = "${place.surah}:${place.ayah}",
                    progress = if (count > 0) (place.ayah.toFloat() / count).coerceIn(0f, 1f) else 0f,
                    surah = place.surah,
                    ayah = place.ayah,
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppTelemetry.logError(throwable = error, context = "reading_widget_continue_failed")
            null
        }

    suspend fun loadAyah(@Suppress("UNUSED_PARAMETER") context: Context): AyahWidgetModel? =
        try {
            val koin = KoinPlatform.getKoin()
            val language = ReminderChannel.currentLanguage()
            val ref = DayAyah.pick(EpochDays.now())
            val entity = koin.get<QuranDao>().getAyah(ref.surah, ref.ayah)
            val arabic = entity?.let { cutBismillah(ref.surah, ref.ayah, it.text).trim() }?.takeIf { it.isNotEmpty() }
            if (entity == null || arabic == null) {
                null
            } else {
                val translation = try {
                    withTimeoutOrNull(TRANSLATION_TIMEOUT_MS) {
                        koin.get<QuranReferenceRepository>()
                            .getAyahTranslations(ref.surah, language, QuranFacts.ayahCount(ref.surah))[entity.number]
                            ?.takeIf { it.isNotBlank() }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                val names = ReminderSurahNames(koin.get(), koin.get()).forLanguage(language)
                AyahWidgetModel(
                    label = widgetCopy(language).ayahOfDay,
                    reference = "${names(ref.surah)} ${ref.surah}:${ref.ayah}",
                    arabic = arabic,
                    translation = translation,
                    surah = ref.surah,
                    ayah = ref.ayah,
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppTelemetry.logError(throwable = error, context = "reading_widget_ayah_failed")
            null
        }
}
