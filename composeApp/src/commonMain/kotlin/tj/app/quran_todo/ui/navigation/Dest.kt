package tj.app.quran_todo.ui.navigation

import kotlinx.serialization.Serializable

/** Type-safe destinations of the Android app. See docs/redesign/ANDROID_REDESIGN.md, section 4.1. */
sealed interface Dest {
    @Serializable
    data object Onboarding : Dest

    @Serializable
    data object Home : Dest

    @Serializable
    data class Reader(
        val surah: Int,
        /** Ayah number inside the surah to scroll to and highlight. */
        val ayah: Int? = null,
        /** Where the reader was opened from; part of shared element keys (see SharedKeys). */
        val origin: String = Origin.LIST,
        /** Open directly in memorize mode. */
        val hifz: Boolean = false,
        val rangeStart: Int? = null,
        val rangeEnd: Int? = null,
        /**
         * The person comes for the translation of this ayah (the ayah notification, the day-ayah widget, the ayah of the day): this visit
         * shows the translation whatever the saved view is, and stays in the text reader in the mode "Pages" too. Nothing is saved: the
         * next opening follows the saved view again. A saved view that already shows the translation is kept as it is.
         */
        val withTranslation: Boolean = false,
    ) : Dest

    /**
     * The mushaf as pages (task F3a): the page of the Madani mushaf [page] (1..604) in the layout of quran.com. [ayahKey] ("112:3") is the
     * ayah to mark for a moment, the one a search result or "continue" pointed at.
     */
    @Serializable
    data class Mushaf(
        val page: Int,
        val ayahKey: String? = null,
        /** «По памяти» on exactly this range, started on opening: `"surah:ayah-surah:ayah"` (a passage of the lesson), or null. */
        val memory: String? = null,
    ) : Dest

    /** Today's lesson: new, recent and old passages, then the summary (task B2). */
    @Serializable
    data object Lesson : Dest

    /** "My plan": what is memorized, in which order and at what pace (task B3). */
    @Serializable
    data object Plan : Dest

    /** The quiz "Check": five questions on what is memorized; nothing goes to the review log (task F2b). */
    @Serializable
    data object Quiz : Dest

    /**
     * "Tell apart" (task F6): the quiz with only the question about similar places. [surah] and [ayah] name one ayah: the drill of its group
     * (opened from the sheet "Similar verses"); 0 for both: every pair the person has memorized (the line of the quiz result).
     */
    @Serializable
    data class TellApart(
        val surah: Int = 0,
        val ayah: Int = 0,
    ) : Dest

    /**
     * "Memorize" (phase 2): the lesson world as a goal, a pushed screen over the home tab: today's lesson, "My plan", the quiz, how
     * the lesson works, and a row that pushes [Progress].
     */
    @Serializable
    data object Memorize : Dest

    @Serializable
    data object Progress : Dest

    /** "My surahs" (phase 4): the system lists "Learning" and "Learned" behind the card of the same name; pushed over the home tab. */
    @Serializable
    data object MySurahs : Dest

    /** "My goals and screen" (phase 2): the goals and their measure, the tabs, and the way to "Memorize"; the first row of the settings. */
    @Serializable
    data object MyGoals : Dest

    /** The reading plan (khatm): the plan, the days, a new end date, a manual mark, delete (task F5b). */
    @Serializable
    data class Khatm(
        /** Open the sheet of a new end date at once (the card of an overdue plan). */
        val pickTarget: Boolean = false,
    ) : Dest
    /** The Ramadan section: the day of the month, the juz of the day, the khatm and the entries to the rest (package J). */
    @Serializable
    data object Ramadan : Dest

    /** The last ten nights: a short set of readings and prayers from the Quran for each night. */
    @Serializable
    data object RamadanNights : Dest

    /** "Ramadan in review": what the person read and learned in the month. */
    @Serializable
    data object RamadanSummary : Dest

    /** The khatm by prayers: the pages left spread over the prayers of the days left in Ramadan. */
    @Serializable
    data object KhatmByPrayers : Dest

    /**
     * The translation feed (task L): one ayah per screen, translation first, a vertical khatm indicator at the edge. [surah] and [ayah]
     * (both above 0) open it on that ayah; otherwise it goes on from where the person stopped.
     */
    @Serializable
    data class Feed(
        val surah: Int = 0,
        val ayah: Int = 0,
        /** UX26: open the surah and ayah picker first («Выбрать суру» on the card of the Quran tab). */
        val pick: Boolean = false,
    ) : Dest

    /** «Закладки» (stage 3): the ayahs marked with the ribbon, newest first; opened from «Коран → ⋯». */
    @Serializable
    data object Bookmarks : Dest

    /** "Taraweeh with me" (Android parity P7.1): mark what the imam read tonight; opened from the Ramadan hub, the khatm and the link `tarawih`. */
    @Serializable
    data object Tarawih : Dest

    /** "Wallpaper" (Android parity P7.2): an ayah (up to eight) as a phone picture; opened from the ayah sheet and the link `wallpaper`. */
    @Serializable
    data class Wallpaper(val surah: Int, val ayah: Int = 1) : Dest

    /** "My notes": every note of an ayah with a search; opened from the progress and the settings (task F5a). */
    @Serializable
    data object Notes : Dest

    /**
     * The settings. Since UX26 they are the root of the fourth tab ([tj.app.quran_todo.ui.today.TabId.SETTINGS]), so nothing on Android pushes this destination any
     * more; it stays for the iOS router, which maps it to `Route.settings`.
     */
    @Serializable
    data object Settings : Dest

    /**
     * Android: a page pushed over the Settings tab ("Reading and translation", "Text and look", "Reminders", "Data and backup", "About",
     * the list of features). The first sixth page of the root, "My goals and screen", is [MyGoals].
     */
    @Serializable
    data class SettingsPage(val page: SettingsPageId) : Dest

    /** "Text and font": the size of the text of the app, of the Arabic and of the translation, with a live preview (UX26). */
    @Serializable
    data object TextSize : Dest

    /** "Downloads and storage": audio and translations on the phone, the download queue, the listening cache; opened from the settings (task D3). */
    @Serializable
    data object Downloads : Dest

    /** The drill of the difficult ayahs: the ayahs marked as hard, one by one, at most 20 at a time (task F2a); opened from "Progress" and the end of the lesson. */
    @Serializable
    data object HardDrill : Dest

    /** Short privacy summary, opened from the settings. */
    @Serializable
    data object Privacy : Dest

    /** Sources and licenses of the text, translations, audio, fonts and libraries; opened from the settings. */
    @Serializable
    data object Sources : Dest

    /**
     * The commentary (tafsir) of one ayah as a full screen (task F4b), opened from the ayah sheet of the text reader and of the pages.
     * [tafsirId] is a `TafsirSource.key` to open on (null: the one the person chose last, else the one of the language of the app).
     */
    @Serializable
    data class Tafsir(
        val surah: Int,
        val ayah: Int,
        val tafsirId: String? = null,
    ) : Dest

    /** Debug-only component catalog. */
    @Serializable
    data object Catalog : Dest
}

object Origin {
    const val HERO = "hero"
    const val LIST = "list"
    const val RECENT = "recent"
    const val TODAY = "today"
    const val SEARCH = "search"
    const val MAP = "map"
    const val PLAYER = "player"
    const val NEXT = "next"
    const val SCROLL = "scroll"
}

/** The pages of [Dest.SettingsPage]. */
@Serializable
enum class SettingsPageId { Reading, Look, Reminders, Data, About, Features }
