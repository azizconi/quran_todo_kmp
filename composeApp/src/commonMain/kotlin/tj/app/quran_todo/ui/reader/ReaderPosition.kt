package tj.app.quran_todo.ui.reader

import tj.app.quran_todo.data.database.entity.quran.AyahEntity
import tj.app.quran_todo.ui.state.LastReadPosition

/**
 * Index (in ayah order) of the ayah a reader opens on, decided before the first composition so the list
 * starts in the right place with no visible scroll:
 * the requested ayah, else the start of the requested range, else where the person stopped reading this
 * surah, else the beginning (0 means the header is shown).
 *
 * [ayahs] must be sorted by number in the surah. A legacy position only has the global ayah number.
 */
fun resolveInitialAyahIndex(
    surahNumber: Int,
    requestedAyah: Int?,
    rangeStart: Int?,
    lastRead: LastReadPosition?,
    ayahs: List<AyahEntity>,
): Int {
    fun byNumberInSurah(number: Int?): Int? =
        number?.let { n -> ayahs.indexOfFirst { it.numberInSurah == n }.takeIf { it >= 0 } }

    byNumberInSurah(requestedAyah)?.let { return it }
    byNumberInSurah(rangeStart)?.let { return it }
    if (lastRead != null && lastRead.surah == surahNumber) {
        byNumberInSurah(lastRead.ayahInSurah)?.let { return it }
        lastRead.legacyGlobalAyah?.let { global ->
            ayahs.indexOfFirst { it.number == global }.takeIf { it >= 0 }?.let { return it }
        }
    }
    return 0
}

/**
 * Text that copy and share put out for one ayah: Arabic, translation (when there is one) and the reference
 * "Al-Baqarah, Quran 2:255" ([surahName] is left out when null), then the signature "— Quran Hifz" and the link of the app.
 */
fun ayahShareText(
    arabic: String,
    translation: String?,
    quranLabel: String,
    surahNumber: Int,
    ayahNumberInSurah: Int,
    surahName: String? = null,
    /** The line of the translation source ("Translation: ..."), put after the reference and before the signature; null for none. */
    sourceLine: String? = null,
): String = buildString {
    append(arabic.trim())
    translation?.trim()?.takeIf { it.isNotEmpty() }?.let {
        append("\n\n")
        append(it)
    }
    append("\n\n— ")
    surahName?.trim()?.takeIf { it.isNotEmpty() }?.let {
        append(it)
        append(", ")
    }
    append(quranLabel)
    append(' ')
    append(surahNumber)
    append(':')
    append(ayahNumberInSurah)
    sourceLine?.trim()?.takeIf { it.isNotEmpty() }?.let {
        append('\n')
        append(it)
    }
    // The signature and the link: a shared ayah tells where it came from.
    append("\n— ")
    append(ShareLinks.APP_NAME)
    append("\n")
    append(ShareLinks.APP_URL)
}

/** What a shared text and card say about the app. The https link of the app is one place: it changes here when the domain of App Links / Universal Links is chosen. */
object ShareLinks {
    const val APP_NAME = "Quran Hifz"

    /** The store page of the app; opens on any phone (the Play page offers the app to Android, and is the one known listing for now). */
    const val APP_URL = "https://play.google.com/store/apps/details?id=tj.app.quran_todo"
}

/** "1:05" style time of the audio position. */
fun formatAudioTime(totalSeconds: Int): String {
    val seconds = totalSeconds.coerceAtLeast(0)
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
