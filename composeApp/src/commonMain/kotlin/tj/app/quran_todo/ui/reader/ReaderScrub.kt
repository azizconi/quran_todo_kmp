package tj.app.quran_todo.ui.reader

import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.data.bundled.QuranFacts
import kotlin.math.roundToInt

/** What the scrubber ticks for between two ayahs: nothing, an ayah (selection) or the start of a juz (a stronger tick). */
enum class ScrubTick { NONE, AYAH, JUZ }

/** The bubble over the thumb of the scrubber: «Аят 255 · стр. 42 · джуз 3». */
data class ScrubBubble(val ayah: Int, val page: Int, val juz: Int)

/** The page the person was on before a jump (the chip «Назад к стр. N»); [ayah] is where the chip returns to. */
data class JumpBack(val surah: Int, val ayah: Int, val page: Int)

/** The pure rules of the scrubber along a surah (text views): ayah <-> fraction, the bubble, the ticks and the chip. */
object SurahScrubber {
    /** The chip «Назад к стр. N» goes away by itself after this many seconds. */
    const val CHIP_SECONDS = 8
    const val TICK_MIN_INTERVAL_MS = 40L

    /** The 1-based ayah at [fraction] (0..1) of a surah of [ayahCount] ayahs, clamped. */
    fun ayahAt(fraction: Float, ayahCount: Int): Int {
        if (ayahCount <= 1) return 1
        return (fraction.coerceIn(0f, 1f) * (ayahCount - 1)).roundToInt() + 1
    }

    /** The place of [ayah] along the scrubber, 0..1; the inverse of [ayahAt]. */
    fun fractionOf(ayah: Int, ayahCount: Int): Float {
        if (ayahCount <= 1) return 0f
        return (ayah.coerceIn(1, ayahCount) - 1).toFloat() / (ayahCount - 1)
    }

    fun bubble(surah: Int, ayah: Int): ScrubBubble {
        val s = surah.coerceIn(1, QuranFacts.SURAH_COUNT)
        val a = ayah.coerceIn(1, QuranFacts.ayahCount(s))
        val page = MushafPages.pageOf(s, a)
        return ScrubBubble(ayah = a, page = page, juz = MushafPages.juzOf(page))
    }

    /** A move between two ayahs: [ScrubTick.JUZ] when a juz starts in between, [ScrubTick.AYAH] for any other new ayah. */
    fun tick(surah: Int, previousAyah: Int, nextAyah: Int): ScrubTick {
        if (previousAyah == nextAyah) return ScrubTick.NONE
        return if (juzOf(surah, previousAyah) != juzOf(surah, nextAyah)) ScrubTick.JUZ else ScrubTick.AYAH
    }

    /** The fractions of the surah where a new juz starts inside it (not at its first ayah). */
    fun juzMarks(surah: Int): List<Float> {
        val count = QuranFacts.ayahCount(surah)
        return (2..count).filter { juzOf(surah, it) != juzOf(surah, it - 1) }.map { fractionOf(it, count) }
    }

    /** The chip «Назад к стр. N» after a jump from [fromAyah] to [toAyah]; null when the jump stayed on the same page. */
    fun jumpBack(surah: Int, fromAyah: Int, toAyah: Int): JumpBack? {
        val fromPage = MushafPages.pageOf(surah, fromAyah)
        if (fromPage == MushafPages.pageOf(surah, toAyah)) return null
        return JumpBack(surah = surah, ayah = fromAyah, page = fromPage)
    }

    private fun juzOf(surah: Int, ayah: Int): Int = MushafPages.juzOf(MushafPages.pageOf(surah, ayah))
}

/** When the header of the reader goes away while the person scrolls down and comes back when they scroll up. */
object HeaderAutoHide {
    const val THRESHOLD_DP = 24f

    /**
     * Next visibility of the reader header; [accumulatedDy] is the scroll since the last change of direction (positive = down).
     * [locked] = VoiceOver/TalkBack, reduce motion, the sheet or the recall mode: the header then stays on screen.
     */
    fun next(visible: Boolean, accumulatedDy: Float, atTop: Boolean, locked: Boolean): Boolean = when {
        locked -> true
        atTop -> true
        accumulatedDy > THRESHOLD_DP -> false
        accumulatedDy < -THRESHOLD_DP -> true
        else -> visible
    }
}
