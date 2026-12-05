package tj.app.quran_todo.ui.mushaf

import tj.app.quran_todo.common.mushaf.AyahKey
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.common.voice.live.AyahSpan
import tj.app.quran_todo.common.voice.live.LocatePlan
import tj.app.quran_todo.common.voice.live.LocatePrior
import tj.app.quran_todo.ui.home.QuranMeta

/**
 * How far a voice session of the mushaf goes: the page, the end of the surah, the end of the juz, or until the person stops it (over
 * the surahs and pages). The same choice for «Текст виден» (reading along) and «По памяти».
 */
enum class FollowScope { Page, Surah, Juz, UntilStop }

/** Where a reading-along session ends: (end surah, end ayah or null = to the end of that surah), or null for no end. */
fun followEnd(from: AyahKey, scope: FollowScope): Pair<Int, Int?>? = when (scope) {
    FollowScope.UntilStop -> null
    FollowScope.Surah -> from.surah to null
    FollowScope.Page, FollowScope.Juz -> {
        val last = MemoryPass.ayahsFrom(from, if (scope == FollowScope.Page) MemoryEnd.Page else MemoryEnd.Juz).lastOrNull()
        if (last == null) from.surah to null else last.surah to last.ayah
    }
}

/** Where to look for what is read when the place is not given: the page of [from] first (it may end in the next surah), then its surah. */
fun followLocatePlan(from: AyahKey): LocatePlan {
    val count = QuranMeta.ayahCount(from.surah)
    val whole = AyahSpan.surah(from.surah, count)
    val page = MushafPages.pageOf(from.surah, from.ayah)
    val first = MushafPages.firstAyahOf(page)
    var toSurah = 114
    var toAyah = QuranMeta.ayahCount(114)
    if (page < MushafPages.COUNT) {
        val next = MushafPages.firstAyahOf(page + 1)
        if (next.ayah > 1) {
            toSurah = next.surah
            toAyah = next.ayah - 1
        } else {
            toSurah = next.surah - 1
            toAyah = QuranMeta.ayahCount(next.surah - 1)
        }
    }
    val onPage = AyahSpan(first.surah, first.ayah, toSurah, toAyah)
    val sameAsWhole = first.surah == from.surah && first.ayah == 1 && toSurah == from.surah && toAyah == count
    return LocatePlan(
        tiers = if (sameAsWhole) listOf(whole) else listOf(onPage, whole),
        priors = listOf(LocatePrior(onPage, 0.03)),
        timeoutSeconds = 10.0,
    )
}
