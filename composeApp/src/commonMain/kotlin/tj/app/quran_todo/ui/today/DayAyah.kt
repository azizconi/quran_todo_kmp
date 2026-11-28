package tj.app.quran_todo.ui.today

/**
 * The "Ayah of the day": one ayah per calendar day, the same for everyone on that day. The list and the stride are the copy of
 * `iosApp/iosApp/Features/Widgets/DayAyah.swift`; a golden test keeps the two in step (change both together, or neither).
 */
object DayAyah {
    data class Ref(val surah: Int, val ayah: Int)

    val refs: List<Ref> = listOf(
        1 to 5, 1 to 6, 2 to 45, 2 to 152, 2 to 153, 2 to 186, 2 to 201, 3 to 8, 3 to 139, 3 to 173,
        3 to 200, 4 to 28, 6 to 162, 7 to 56, 7 to 199, 8 to 46, 9 to 51, 10 to 62, 13 to 28, 14 to 7,
        14 to 40, 15 to 99, 16 to 128, 17 to 9, 17 to 80, 18 to 10, 18 to 46, 20 to 25, 20 to 114, 23 to 118,
        25 to 74, 28 to 24, 29 to 69, 33 to 41, 35 to 10, 36 to 58, 39 to 10, 39 to 53, 40 to 60, 41 to 34,
        42 to 43, 47 to 7, 49 to 10, 49 to 13, 50 to 16, 51 to 56, 54 to 17, 55 to 13, 64 to 11, 65 to 3,
        67 to 2, 73 to 4, 76 to 9, 87 to 14, 91 to 9, 93 to 3, 93 to 5, 94 to 5, 94 to 6, 94 to 7, 103 to 3, 112 to 1,
    ).map { Ref(it.first, it.second) }

    /** Coprime with `refs.size`: consecutive days jump across the list, and every ayah comes once before any repeats. */
    const val STRIDE = 11

    /** The ayah of [epochDay] (days since 1 January 1970 of the person's calendar day). */
    fun pick(epochDay: Int): Ref {
        val n = refs.size
        val day = ((epochDay % n) + n) % n
        return refs[(day * STRIDE) % n]
    }
}
