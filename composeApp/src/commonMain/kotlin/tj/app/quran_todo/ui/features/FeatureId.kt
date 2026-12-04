package tj.app.quran_todo.ui.features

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

    /** «По памяти» on the mushaf: the ayahs hide and open by voice (banners 2026-12-03). */
    MEMORY_MODE("memory_mode"),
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
