package tj.app.quran_todo.season

/** What to read in a night: only ayahs of the Quran, shown by the reader (no text of ours). */
enum class NightItemKind { READ, DUA }

data class NightItem(val kind: NightItemKind, val surah: Int, val startAyah: Int, val endAyah: Int)

/** The set of one of the last ten nights: [night] 21..30, a short reading and two prayers taken from the Quran. */
data class NightPack(val night: Int, val items: List<NightItem>) {
    /** The odd nights 21, 23, 25, 27 and 29, when the night of power is looked for. */
    val isOdd: Boolean get() = night % 2 == 1
}

/** The ten packs of the last ten nights. Pure data; the tests check every range against the number of ayahs of the surah. */
object LastTenNights {
    const val FIRST_NIGHT = 21
    const val LAST_NIGHT = 30

    private fun read(surah: Int, from: Int, to: Int) = NightItem(NightItemKind.READ, surah, from, to)
    private fun dua(surah: Int, from: Int, to: Int = from) = NightItem(NightItemKind.DUA, surah, from, to)

    val packs: List<NightPack> = listOf(
        NightPack(21, listOf(read(97, 1, 5), dua(2, 285, 286), dua(3, 8, 9))),
        NightPack(22, listOf(read(44, 1, 8), dua(3, 191, 194), dua(7, 23))),
        NightPack(23, listOf(read(97, 1, 5), dua(21, 87), dua(23, 118))),
        NightPack(24, listOf(read(55, 1, 13), dua(2, 201), dua(14, 40, 41))),
        NightPack(25, listOf(read(67, 1, 15), dua(25, 74), dua(59, 10))),
        NightPack(26, listOf(read(73, 1, 10), dua(40, 7, 9), dua(46, 15))),
        NightPack(27, listOf(read(97, 1, 5), dua(3, 193, 194), dua(20, 25, 28))),
        NightPack(28, listOf(read(87, 1, 19), dua(18, 10), dua(71, 28))),
        NightPack(29, listOf(read(94, 1, 8), dua(17, 80), dua(60, 4, 5))),
        NightPack(30, listOf(read(110, 1, 3), dua(66, 8), dua(2, 127, 128))),
    )

    fun pack(night: Int): NightPack? = packs.firstOrNull { it.night == night }

    /** The night to look at on the day [day] of Ramadan at [minuteOfDay], inside 21..30; null before the last ten nights. */
    fun currentNight(day: Int, minuteOfDay: Int): Int? =
        SeasonCards.nightOf(day, minuteOfDay).takeIf { it in FIRST_NIGHT..LAST_NIGHT }
}
