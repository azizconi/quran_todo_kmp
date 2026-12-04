package tj.app.quran_todo.ui.mushaf.data

import java.io.File
import tj.app.quran_todo.common.audio.AudioFetch
import tj.app.quran_todo.common.audio.httpAudioFetch
import tj.app.quran_todo.common.mushaf.MushafEdition
import tj.app.quran_todo.common.mushaf.MushafLayoutFormat
import tj.app.quran_todo.common.mushaf.MushafLayoutRules
import tj.app.quran_todo.common.mushaf.MushafPage
import tj.app.quran_todo.common.utils.Constants

/**
 * Where the layout of a page (its lines and words) and the font that draws it come from. The store ([MushafPageStore]) asks this
 * interface and nothing else, so the source can be replaced (Quran Foundation has new terms for developers and OAuth keys for its Content
 * API from 2026-08-10; the open endpoint below still answers without a key, see `docs/redesign/API.md`).
 */
internal interface MushafLayoutSource {
    /** The layout of [page] (1..604) in [edition], or null when it could not be fetched or is not understood. One request. */
    suspend fun layout(page: Int, edition: MushafEdition): MushafPage?

    /** Writes the font of [page] in [edition] to [target]; false when it could not be fetched (a half-written file is the caller's to delete). */
    suspend fun font(page: Int, edition: MushafEdition, target: File): Boolean
}

/**
 * The source of quran.com: the layout from the open API (`verses/by_page`, the glyph codes and `line_number` of every word), the fonts of
 * the pages (KFGQPC, King Fahd Glorious Quran Printing Complex, `p{page}.ttf` of the [MushafEdition]) from `verses.quran.com`. A page is one request for
 * the layout and one for the font; nothing polls.
 *
 * [scratch] is a folder for the raw answer while it is read.
 */
internal class QuranComMushafSource(
    private val scratch: File,
    private val fetch: AudioFetch = ::httpAudioFetch,
    private val apiBase: String = Constants.QURAN_COM_API_BASE_URL,
    /** The folder of the fonts of [MushafEdition.V1] (the tests point it elsewhere); the other editions have their own. */
    private val fontsBase: String = FONTS_BASE_URL,
) : MushafLayoutSource {
    fun layoutUrl(page: Int, edition: MushafEdition = MushafEdition.V1): String =
        "${apiBase}verses/by_page/$page?words=true&word_fields=${edition.glyphField},line_number,page_number&per_page=50&fields=chapter_id" +
            (edition.mushafParam?.let { "&mushaf=$it" } ?: "")

    fun fontUrl(page: Int, edition: MushafEdition = MushafEdition.V1): String =
        "${if (edition == MushafEdition.V1) fontsBase else edition.fontsBaseUrl}p$page.ttf"

    override suspend fun layout(page: Int, edition: MushafEdition): MushafPage? {
        scratch.mkdirs()
        // The 1421 print takes a few ayahs from the answer of a neighbour page (see MushafLayoutRules.v2NeighbourAnswers).
        val answers = listOfNotNull(page, MushafLayoutRules.v2NeighbourAnswers[page].takeIf { edition != MushafEdition.V1 }).sorted()
        val texts = ArrayList<String>()
        for (answer in answers) {
            val raw = File(scratch, "layout_${edition.key}_p${page}_$answer.raw")
            raw.delete()
            try {
                if (!fetch(layoutUrl(answer, edition), raw)) return null
                texts += raw.readText(Charsets.UTF_8)
            } finally {
                raw.delete()
            }
        }
        return MushafLayoutFormat.parseQuranCom(texts, page, edition)
    }

    override suspend fun font(page: Int, edition: MushafEdition, target: File): Boolean = fetch(fontUrl(page, edition), target)

    companion object {
        val FONTS_BASE_URL = MushafEdition.V1.fontsBaseUrl
    }
}
