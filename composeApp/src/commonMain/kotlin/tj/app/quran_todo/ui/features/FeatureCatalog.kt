package tj.app.quran_todo.ui.features

import tj.app.quran_todo.ui.navigation.DeepLinkKind
import tj.app.quran_todo.ui.navigation.DeepLinkTarget

/** The sections of the "Features" catalog (UX26), in the order they are shown. */
enum class FeatureSection { LEARN, READ, KHATM_SEASONS, SOUND, DATA }

/**
 * Every feature the catalog explains. [key] is the stable id that [tj.app.quran_todo.ui.state.UiPrefs.featureIntrosSeen] stores; never
 * change a key once it has shipped.
 */
enum class FeatureId(val key: String) {
    LESSON("lesson"),
    PLAN("plan"),
    LISTEN_OLD("listen_old"),
    QUIZ("quiz"),
    HARD_PLACES("hard_places"),
    CHECK("check"),
    RECITE_ALOUD("recite_aloud"),
    SIMILAR("similar"),
    REPORT("report"),

    READER("reader"),
    MUSHAF("mushaf"),
    FOLLOW("follow"),
    VOICE_CHECK("voice_check"),
    MEANINGS("meanings"),
    TAFSIR("tafsir"),
    TAJWEED("tajweed"),
    WORD_MEANINGS("word_meanings"),
    NOTES("notes"),
    WALLPAPER("wallpaper"),

    KHATM("khatm"),
    RAMADAN("ramadan"),
    TEN_NIGHTS("ten_nights"),
    KHATM_PRAYERS("khatm_prayers"),
    RAMADAN_SUMMARY("ramadan_summary"),
    TARAWIH("tarawih"),
    SEASONS("seasons"),

    RECITERS("reciters"),
    DOWNLOADS("downloads"),

    REMINDERS("reminders"),
    BACKUP("backup"),
    ICLOUD("icloud"),
    WIDGETS("widgets"),
    ;

    companion object {
        fun fromKey(key: String): FeatureId? = entries.firstOrNull { it.key == key }
    }
}

/**
 * One row of the catalog. [ios] and [android] say where the feature exists; [iosPlus] marks the features of iOS that go beyond a daily
 * free use only with Hifz+. [link] is where "Open" leads (a `quranhifz://` target, opened by the same code as a link), or null when the
 * feature is a switch or a gesture inside another screen and has no place of its own to open.
 */
data class FeatureInfo(
    val id: FeatureId,
    val section: FeatureSection,
    val ios: Boolean,
    val android: Boolean,
    val iosPlus: Boolean,
    val link: DeepLinkTarget?,
)

object FeatureCatalog {
    private fun both(id: FeatureId, section: FeatureSection, link: DeepLinkTarget?) =
        FeatureInfo(id, section, ios = true, android = true, iosPlus = false, link = link)

    private fun iosOnly(id: FeatureId, section: FeatureSection, link: DeepLinkTarget?, plus: Boolean = false) =
        FeatureInfo(id, section, ios = true, android = false, iosPlus = plus, link = link)

    private fun target(kind: DeepLinkKind, surah: Int? = null, ayah: Int? = null, page: Int? = null) = DeepLinkTarget(kind, surah, ayah, page)

    private val all: List<FeatureInfo> = listOf(
        // LEARN
        both(FeatureId.LESSON, FeatureSection.LEARN, target(DeepLinkKind.LESSON)),
        both(FeatureId.PLAN, FeatureSection.LEARN, target(DeepLinkKind.PLAN)),
        // the repetition of the old circle is a step of the lesson
        both(FeatureId.LISTEN_OLD, FeatureSection.LEARN, target(DeepLinkKind.LESSON)),
        both(FeatureId.QUIZ, FeatureSection.LEARN, target(DeepLinkKind.QUIZ)),
        both(FeatureId.HARD_PLACES, FeatureSection.LEARN, target(DeepLinkKind.DRILL)),
        // "Check yourself" is a mode of the reader and the lesson: it has no screen of its own
        both(FeatureId.CHECK, FeatureSection.LEARN, null),
        // the daily free use is shared with VOICE_CHECK; more needs Hifz+
        iosOnly(FeatureId.RECITE_ALOUD, FeatureSection.LEARN, target(DeepLinkKind.LESSON), plus = true),
        both(FeatureId.SIMILAR, FeatureSection.LEARN, null),
        both(FeatureId.REPORT, FeatureSection.LEARN, target(DeepLinkKind.PROGRESS)),

        // READ
        both(FeatureId.READER, FeatureSection.READ, target(DeepLinkKind.QURAN)),
        both(FeatureId.MUSHAF, FeatureSection.READ, target(DeepLinkKind.MUSHAF, page = 1)),
        // free without a limit; opens Al-Fatihah with the listening panel
        iosOnly(FeatureId.FOLLOW, FeatureSection.READ, target(DeepLinkKind.FOLLOW, surah = 1)),
        iosOnly(FeatureId.VOICE_CHECK, FeatureSection.READ, null, plus = true),
        both(FeatureId.MEANINGS, FeatureSection.READ, target(DeepLinkKind.FEED)),
        both(FeatureId.TAFSIR, FeatureSection.READ, target(DeepLinkKind.TAFSIR, surah = 1, ayah = 1)),
        both(FeatureId.TAJWEED, FeatureSection.READ, null),
        both(FeatureId.WORD_MEANINGS, FeatureSection.READ, null),
        both(FeatureId.NOTES, FeatureSection.READ, target(DeepLinkKind.NOTES)),
        iosOnly(FeatureId.WALLPAPER, FeatureSection.READ, target(DeepLinkKind.WALLPAPER, surah = 1, ayah = 1)),

        // KHATM_SEASONS
        both(FeatureId.KHATM, FeatureSection.KHATM_SEASONS, target(DeepLinkKind.KHATM)),
        both(FeatureId.RAMADAN, FeatureSection.KHATM_SEASONS, target(DeepLinkKind.RAMADAN)),
        both(FeatureId.TEN_NIGHTS, FeatureSection.KHATM_SEASONS, target(DeepLinkKind.RAMADAN_NIGHTS)),
        both(FeatureId.KHATM_PRAYERS, FeatureSection.KHATM_SEASONS, target(DeepLinkKind.RAMADAN_PRAYERS)),
        both(FeatureId.RAMADAN_SUMMARY, FeatureSection.KHATM_SEASONS, target(DeepLinkKind.RAMADAN_SUMMARY)),
        iosOnly(FeatureId.TARAWIH, FeatureSection.KHATM_SEASONS, target(DeepLinkKind.TARAWIH)),
        both(FeatureId.SEASONS, FeatureSection.KHATM_SEASONS, target(DeepLinkKind.SEASON)),

        // SOUND
        both(FeatureId.RECITERS, FeatureSection.SOUND, target(DeepLinkKind.SETTINGS)),
        both(FeatureId.DOWNLOADS, FeatureSection.SOUND, target(DeepLinkKind.DOWNLOADS)),

        // DATA
        both(FeatureId.REMINDERS, FeatureSection.DATA, target(DeepLinkKind.SETTINGS)),
        both(FeatureId.BACKUP, FeatureSection.DATA, target(DeepLinkKind.SETTINGS)),
        // the sync is part of Hifz+ (the backup file stays free)
        iosOnly(FeatureId.ICLOUD, FeatureSection.DATA, target(DeepLinkKind.SETTINGS), plus = true),
        // Android has one widget (the lesson); iOS has two
        both(FeatureId.WIDGETS, FeatureSection.DATA, null),
    )

    /** Every feature, with the flags of both platforms. */
    fun all(): List<FeatureInfo> = all

    /** The features present on iOS, in the order of the catalog. */
    fun forIos(): List<FeatureInfo> = all.filter { it.ios }

    /** The features present on Android, in the order of the catalog. */
    fun forAndroid(): List<FeatureInfo> = all.filter { it.android }

    fun info(id: FeatureId): FeatureInfo = all.first { it.id == id }
}
