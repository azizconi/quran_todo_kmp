package tj.app.quran_todo.ayahnotif

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.mp.KoinPlatform
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.database.dao.AyahTranslationDao
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.data.translation.TranslationEdition
import tj.app.quran_todo.data.translation.TranslationVersions
import tj.app.quran_todo.data.translation.TranslationCommentary
import tj.app.quran_todo.data.translation.TranslationFootnotes
import tj.app.quran_todo.ui.navigation.DeepLink
import tj.app.quran_todo.ui.navigation.DeepLinkKind
import tj.app.quran_todo.ui.navigation.DeepLinkTarget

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

    /** Usable in a notification: no footnote mark (the note could not be shown), no translator's commentary `[[...]]`, and short enough. */
    fun eligible(text: String?): Boolean =
        text != null && text.length <= MAX_CHARS && TranslationFootnotes.markerNumbers(text).isEmpty() &&
            !TranslationCommentary.has(text)

    /** The places usable in [language], each with its text, in the order of [AyahNotifPicks.all]. */
    fun poolOf(picks: List<AyahPick>, ayahText: (Int, Int) -> String?): List<Pair<AyahPick, String>> =
        picks.mapNotNull { pick -> textOf(pick, ayahText)?.takeIf(::eligible)?.let { pick to it } }

    /**
     * The texts of an edition that came by a download (rows of Room), the same ones the reader prefers over the bundled file
     * (`QuranReferenceRepositoryImpl.getAyahTranslations`). [count] is a cheap fingerprint (the number of rows); [load] gives global ayah
     * number → text, only for the surahs stored whole.
     */
    interface StoredTexts {
        suspend fun count(editionKey: String): Int
        suspend fun load(editionKey: String): Map<Int, String>
    }

    private val mutex = Mutex()
    private val pools = HashMap<AppLanguage, Pair<String, List<Pair<AyahPick, String>>>>()

    /**
     * [poolOf] over the text of [edition] the way the reader gets it: the downloaded version when there is one ([stored], a surah only when
     * stored whole), otherwise the bundled file. Kept per language; the cache is dropped when the edition, its installed version
     * ([versionTag]) or the number of stored rows changes (a new download).
     */
    suspend fun pool(
        language: AppLanguage,
        bundled: BundledTranslations = BundledTranslations.shared,
        edition: TranslationEdition = TranslationCatalog.defaultFor(language),
        versionTag: String? = null,
        stored: StoredTexts? = null,
    ): List<Pair<AyahPick, String>> = mutex.withLock {
        val storedCount = stored?.let { runCatching { it.count(edition.key) }.getOrDefault(0) } ?: 0
        val fingerprint = "${edition.key}|$versionTag|$storedCount"
        pools[language]?.takeIf { it.first == fingerprint }?.let { return@withLock it.second }
        val texts = mergeTexts(
            bundled = bundled.all(edition.key),
            stored = if (storedCount > 0) runCatching { stored!!.load(edition.key) }.getOrDefault(emptyMap()) else emptyMap(),
        )
        val pool = poolOf(AyahNotifPicks.all) { surah, ayah ->
            if (ayah < 1 || ayah > QuranFacts.ayahCount(surah)) null else texts[QuranFacts.firstAyahNumber(surah) + ayah - 1]
        }
        if (pool.isNotEmpty()) pools[language] = fingerprint to pool else pools.remove(language)
        pool
    }

    /** The downloaded text wins over the bundled one for every ayah it has (both by global ayah number). */
    fun mergeTexts(bundled: Map<Int, String>, stored: Map<Int, String>): Map<Int, String> =
        if (stored.isEmpty()) bundled else bundled + stored.filterValues { it.isNotBlank() }

    /** [pool] with what this phone has: the edition the person chose for [language] (like the reader), its installed version and Room. */
    fun editionOfApp(language: AppLanguage): TranslationEdition = TranslationChoice.selection.editionFor(language)

    suspend fun poolForApp(language: AppLanguage): List<Pair<AyahPick, String>> {
        val edition = editionOfApp(language)
        return pool(
            language = language,
            edition = edition,
            versionTag = TranslationVersions.shared.installed(edition.key),
            stored = RoomStoredTexts,
        )
    }

    /** Room, through Koin (the receivers have no module of their own). */
    private object RoomStoredTexts : StoredTexts {
        private fun dao() = KoinPlatform.getKoin().get<AyahTranslationDao>()

        override suspend fun count(editionKey: String): Int = dao().countByLanguage(editionKey)

        override suspend fun load(editionKey: String): Map<Int, String> = buildMap {
            dao().getAllByLanguage(editionKey).groupBy { it.surahNumber }.forEach { (surah, rows) ->
                if (rows.size == QuranFacts.ayahCount(surah)) rows.forEach { put(it.ayahNumber, it.text) }
            }
        }
    }

    fun editionKey(language: AppLanguage): String = TranslationCatalog.defaultFor(language).key

    /** "Ash-Sharh · 94:5–6". */
    fun title(pick: AyahPick, surahName: String): String = "$surahName · ${pick.reference}"

    /**
     * The reader at the first ayah of the place, with the translation on this visit (`?view=translation`): the notification is the
     * translation, so the person must find it again whatever view they saved (the pages and "Arabic" have none).
     */
    fun link(pick: AyahPick): String =
        DeepLink.build(DeepLinkTarget(DeepLinkKind.READER, surah = pick.surah, ayah = pick.from, withTranslation = true))

    /** The text, "— Ash-Sharh, 94:5–6" and the source of the translation. No link to a store. */
    fun shareText(
        pick: AyahPick,
        text: String,
        surahName: String,
        language: AppLanguage,
        edition: TranslationEdition = TranslationCatalog.defaultFor(language),
    ): String {
        return "$text\n— $surahName, ${pick.reference}\n${ayahNotifCopy(language).shareSource(edition.author.of(language))}"
    }

    fun notice(
        pick: AyahPick,
        text: String,
        surahName: String,
        language: AppLanguage,
        edition: TranslationEdition = TranslationCatalog.defaultFor(language),
    ): AyahNotice = AyahNotice(
        pick = pick,
        title = title(pick, surahName),
        body = text,
        link = link(pick),
        shareText = shareText(pick, text, surahName, language, edition),
    )
}
