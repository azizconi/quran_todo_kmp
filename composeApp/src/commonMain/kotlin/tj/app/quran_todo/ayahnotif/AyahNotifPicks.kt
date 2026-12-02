package tj.app.quran_todo.ayahnotif

/**
 * The theme of a place of [AyahNotifPicks]. It picks the order (no two of a theme in a row, Fridays and Ramadan first) and is the only thing
 * analytics learns about a notification ([analyticsName]); it is never written in the notification. [special] themes are used only on their
 * days: [FRIDAY] on Fridays, [RAMADAN] in Ramadan.
 */
enum class AyahTheme(val analyticsName: String, val special: Boolean = false) {
    RELIEF("relief"),
    PATIENCE("patience"),
    HOPE("hope"),
    MERCY("mercy"),
    GRATITUDE("gratitude"),
    DUA("dua"),
    REPENTANCE("repentance"),
    COMFORT("comfort"),
    PARENTS("parents"),
    KNOWLEDGE("knowledge"),
    CHARACTER("character"),
    FRIDAY("friday", special = true),
    RAMADAN("ramadan", special = true),
}

/** One place: ayahs [from]..[to] of [surah] (at most three in a row). [key] is stable across versions: it is what the history stores. */
data class AyahPick(val surah: Int, val from: Int, val to: Int, val theme: AyahTheme) {
    val key: String get() = "$surah:$from"
    val ayahs: IntRange get() = from..to

    /** `94:5` or `94:5–6` (an en dash). */
    val reference: String get() = if (from == to) "$surah:$from" else "$surah:$from–$to"
}

/**
 * The places of the ayah notifications (docs/redesign/AYAH_NOTIFICATIONS_PLAN.md, §1). References only: the text always comes from the
 * bundled QuranEnc edition of the person's language, unchanged ([AyahNotifContent]).
 *
 * Chosen for a short notification that comforts, gives hope or reminds of a good deed. Left out on purpose: ayahs of punishment, ayahs that
 * sound like a threat or a legal ruling without their context. **To be reviewed by the owner or a teacher before release**: change the lists
 * here, nothing else; a place that is removed simply stops coming, the history keeps working.
 *
 * Per language only the places whose bundled text has no footnote marks `[n]` and is at most [AyahNotifContent.MAX_CHARS] long are used
 * ([AyahNotifContent.eligible]); so English and Uzbek (whose editions have many footnotes) use fewer places than Russian.
 */
object AyahNotifPicks {
    // Pending teacher review (docs/redesign/RELEASE_REVIEW_2026-11-29.md §1.3): 3:186, 3:147, 2:250, 71:28. They stay in the lists below until the
    // teacher answers; if he rejects one, delete it here.
    private val byTheme: Map<AyahTheme, String> = mapOf(
        AyahTheme.RELIEF to "94:5-6 94:7-8 65:3 2:286 21:87-88 26:62 20:46 12:86 6:17 10:107 35:2 27:62 2:214",
        AyahTheme.PATIENCE to
            "2:153 2:155-157 3:200 16:127 39:10 103:1-3 11:115 70:5 31:17 40:55 52:48 2:45 16:96 41:34-35 8:46 3:186 12:18 12:90",
        AyahTheme.HOPE to "12:87 15:56 3:139 29:69 93:3-5 30:60 10:62-64 3:160 47:7 40:51",
        AyahTheme.MERCY to "7:156 6:54 21:107 40:7 12:92 11:90 85:14 33:43 39:53 15:49-50 9:128 4:28",
        AyahTheme.GRATITUDE to "14:7 2:152 16:18 31:12 27:40 93:11 16:53 55:13 34:13 27:19 4:147 39:66 16:114",
        AyahTheme.DUA to
            "2:186 40:60 2:201 3:8 3:193 14:40 20:25-28 21:83 21:89 23:118 25:74 28:24 59:10 7:23 3:147 7:55-56 23:97-98 3:38 2:250 66:8",
        AyahTheme.REPENTANCE to "39:54 4:110 25:71 11:3 3:135-136 42:25 20:82 71:10-12 4:17 11:52 3:133 57:21 24:22",
        AyahTheme.COMFORT to
            "9:51 3:173 13:28 50:16 57:22-23 64:11 33:3 39:36 6:59 11:6 29:60 2:255 8:2 20:1-3 15:97-99 41:30 89:27-30 16:97 " +
            "2:112 10:57 17:82",
        AyahTheme.PARENTS to "17:23-24 31:14 29:8 14:41 71:28 19:14 4:36 2:83 19:32 31:15",
        AyahTheme.KNOWLEDGE to
            "20:114 96:1-5 39:9 58:11 35:28 54:17 2:269 47:24 38:29 3:190-191 17:9 16:43 4:82 59:21 29:49 55:1-4 2:151 62:2",
        AyahTheme.CHARACTER to "3:134 25:63 49:10 49:13 16:90 17:53 7:199 4:86 3:159 31:18-19 5:8 23:1-3 33:70-71 49:12 76:8-9",
        AyahTheme.FRIDAY to "18:10 18:28 18:46 18:109 18:110 18:39 18:30 18:107 62:9 62:10 18:1-2",
        AyahTheme.RAMADAN to "2:183 2:185 97:1-3 97:4-5 44:3 35:29-30",
    )

    /** Every place, in the order of the lists above. */
    val all: List<AyahPick> = byTheme.flatMap { (theme, list) ->
        list.split(' ').filter { it.isNotBlank() }.map { parse(it, theme) }
    }

    private fun parse(text: String, theme: AyahTheme): AyahPick {
        val surah = text.substringBefore(':').toInt()
        val range = text.substringAfter(':')
        val from = range.substringBefore('-').toInt()
        val to = range.substringAfter('-', range).toInt()
        return AyahPick(surah, from, to, theme)
    }
}
