package tj.app.quran_todo.ayahnotif

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationFootnotes

/** What one notification says and where it leads. [body] is exactly the bundled translation of the place. */
data class AyahNotice(
    val pick: AyahPick,
    val title: String,
    val body: String,
    val link: String,
    val shareText: String,
)

/**
 * The text of the notifications (plan §2). The translation is the bundled QuranEnc edition of the language of the app
 * ([TranslationCatalog.defaultFor]), never the network and never altered: a place of several ayahs is their texts joined by one space, each
 * as it is. A place whose text has a footnote mark `[n]` or is longer than [MAX_CHARS] is not used in that language ([eligible]); the
 * system shortens a long text in the shade, the app never adds its own "…".
 */
object AyahNotifContent {
    const val MAX_CHARS = 420

    /** The text of [pick] from [ayahText] (surah, ayah → text), or null when an ayah of it is missing or empty. */
    fun textOf(pick: AyahPick, ayahText: (Int, Int) -> String?): String? {
        val parts = pick.ayahs.map { ayahText(pick.surah, it)?.takeIf(String::isNotBlank) ?: return null }
        return parts.joinToString(" ")
    }

    /** Usable in a notification: no footnote mark (the note could not be shown) and short enough. */
    fun eligible(text: String?): Boolean =
        text != null && text.length <= MAX_CHARS && TranslationFootnotes.markerNumbers(text).isEmpty()

    /** The places usable in [language], each with its text, in the order of [AyahNotifPicks.all]. */
    fun poolOf(picks: List<AyahPick>, ayahText: (Int, Int) -> String?): List<Pair<AyahPick, String>> =
        picks.mapNotNull { pick -> textOf(pick, ayahText)?.takeIf(::eligible)?.let { pick to it } }

    private val mutex = Mutex()
    private val pools = HashMap<AppLanguage, List<Pair<AyahPick, String>>>()

    /** [poolOf] over the bundled edition of [language]; read once per language and kept (a few kilobytes). */
    suspend fun pool(language: AppLanguage, bundled: BundledTranslations = BundledTranslations.shared): List<Pair<AyahPick, String>> =
        mutex.withLock {
            pools[language]?.let { return@withLock it }
            val texts = bundled.all(editionKey(language))
            val pool = poolOf(AyahNotifPicks.all) { surah, ayah ->
                if (ayah < 1 || ayah > QuranFacts.ayahCount(surah)) null else texts[QuranFacts.firstAyahNumber(surah) + ayah - 1]
            }
            if (pool.isNotEmpty()) pools[language] = pool
            pool
        }

    fun editionKey(language: AppLanguage): String = TranslationCatalog.defaultFor(language).key

    /** "Ash-Sharh · 94:5–6". */
    fun title(pick: AyahPick, surahName: String): String = "$surahName · ${pick.reference}"

    /** The reader at the first ayah of the place. */
    fun link(pick: AyahPick): String = "quranhifz://reader/${pick.surah}/${pick.from}"

    /** The text, "— Ash-Sharh, 94:5–6" and the source of the translation. No link to a store. */
    fun shareText(pick: AyahPick, text: String, surahName: String, language: AppLanguage): String {
        val edition = TranslationCatalog.defaultFor(language)
        return "$text\n— $surahName, ${pick.reference}\n${ayahNotifCopy(language).shareSource(edition.author.of(language))}"
    }

    fun notice(pick: AyahPick, text: String, surahName: String, language: AppLanguage): AyahNotice = AyahNotice(
        pick = pick,
        title = title(pick, surahName),
        body = text,
        link = link(pick),
        shareText = shareText(pick, text, surahName, language),
    )
}
