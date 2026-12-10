package tj.app.quran_todo.common.similar

import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.data.bundled.QuranFacts

/**
 * An ayah that is coloured (M5, section 14 of `MUTASHABIHAT_ALGORITHM.md`): the group [number] (1, 2, 3 ... on its mushaf page, in the order
 * the groups first appear), its [colorIndex] (`(number - 1) % 6`, see [SimilarPalette]) and the family it was coloured by.
 * [differingWords] are the words of THIS ayah to tint, as ranges of word indices (both ends inclusive) in the words of `similarWords(text)`,
 * that is of the ayah as the screens draw it (the Bismillah of the first ayah cut off); the same indices as `SimilarMember`. They are
 * measured against the closest other place of the family. [others] are the other ayahs of the family, the closest first (as the sheet lists them).
 */
class AyahColor(
    val number: Int,
    val colorIndex: Int,
    val familyId: Int,
    val differingWords: List<IntRange>,
    val others: List<AyahKey>,
)

/** A group of a page: the ayahs of [page] that share the family [familyId], in the order of the page ([ayahsOnPage] has one or more). */
class ColorGroup(val number: Int, val colorIndex: Int, val familyId: Int, val ayahsOnPage: List<AyahKey>)

/** The colours of one mushaf page: [groups] in order (1..n) and the colour of each coloured ayah. No group: nothing to colour on the page. */
class PageColoring(val page: Int, val groups: List<ColorGroup>, val byAyah: Map<AyahKey, AyahColor>) {
    val isEmpty: Boolean get() = groups.isEmpty()

    /** The colour of [key], or null when the ayah is not coloured. */
    operator fun get(key: AyahKey): AyahColor? = byAyah[key]

    companion object {
        fun empty(page: Int) = PageColoring(page, emptyList(), emptyMap())
    }
}

/**
 * The pure logic of the mode "Color". An ayah is coloured by its family: the most confusable family that is [SimilarFamily.shown], is not a
 * refrain and has another ayah, and, when `easyOnly`, has confusability of [EASY_FROM] or more (the same bar as "easy to mix up" of the
 * screen M4). The groups are numbered per mushaf page ([MushafPages.pageOf]), in the order they first appear going down the page.
 */
object SimilarColoring {
    /** The confusability from which a family is "easy to mix up" (shared with [SimilarStudyBuilder]). */
    const val EASY_FROM = SimilarStudyBuilder.EASY_FROM

    /** The family that colours [key], or null when the ayah is not coloured. */
    fun familyOf(index: SimilarIndex, key: AyahKey, easyOnly: Boolean): SimilarFamily? =
        index.familiesOf(key).firstOrNull {
            it.shown && it.kind != FamilyKind.Refrain && it.ayahs.size >= 2 && (!easyOnly || it.confusability >= EASY_FROM)
        }

    /** The colours of mushaf [page] (1..604). Pure and quick (a page has at most 15 ayahs); callers may cache it. */
    fun page(index: SimilarIndex, page: Int, easyOnly: Boolean): PageColoring {
        if (!MushafPages.isPage(page)) return PageColoring.empty(page)
        val families = ArrayList<Pair<AyahKey, SimilarFamily>>()
        val range = MushafPages.ayahNumbersOf(page)
        var key: AyahKey? = MushafPages.firstAyahOf(page)
        var left = range.last - range.first + 1
        while (key != null && left > 0) {
            familyOf(index, key, easyOnly)?.let { families += key!! to it }
            key = nextAyah(key)
            left--
        }
        val numbers = LinkedHashMap<Int, Int>() // family id -> group number
        for ((_, family) in families) if (family.id !in numbers) numbers[family.id] = numbers.size + 1
        val byAyah = LinkedHashMap<AyahKey, AyahColor>()
        val members = LinkedHashMap<Int, MutableList<AyahKey>>()
        for ((ref, family) in families) {
            members.getOrPut(family.id) { ArrayList() } += ref
            byAyah[ref] = colorOf(ref, family, numbers.getValue(family.id))
        }
        val groups = numbers.map { (familyId, number) -> ColorGroup(number, colorIndexOf(number), familyId, members.getValue(familyId)) }
        return PageColoring(page, groups, byAyah)
    }

    /** The colour of one ayah, with the numbering of its own page; null when it is not coloured. */
    fun ayah(index: SimilarIndex, key: AyahKey, easyOnly: Boolean): AyahColor? =
        page(index, MushafPages.pageOf(key.surah, key.ayah), easyOnly)[key]

    private fun colorOf(ref: AyahKey, family: SimilarFamily, number: Int): AyahColor {
        val mine = family.memberOf(ref)!!
        val closest = family.closestTo(mine).filter { it.ref != ref }
        val words = closest.firstOrNull()?.let { family.differingWords(mine, it) }.orEmpty()
        return AyahColor(number, colorIndexOf(number), family.id, words, closest.map { it.ref }.distinct())
    }

    private fun colorIndexOf(number: Int): Int = (number - 1) % SimilarPalette.size

    private fun nextAyah(key: AyahKey): AyahKey? = when {
        key.ayah < QuranFacts.ayahCount(key.surah) -> AyahKey(key.surah, key.ayah + 1)
        key.surah < QuranFacts.SURAH_COUNT -> AyahKey(key.surah + 1, 1)
        else -> null
    }
}
