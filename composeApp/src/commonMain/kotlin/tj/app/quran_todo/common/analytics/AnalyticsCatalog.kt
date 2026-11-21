package tj.app.quran_todo.common.analytics

/**
 * The one place where the names of the telemetry live (docs/redesign/ANALYTICS_SCREENS_PLAN.md, 3.1 and 3.10): screens, events and
 * their parameters, user properties and the closed lists of values. Code asks this catalog for a name instead of typing a string.
 *
 * Every name is registered when it is declared (see [register]), so `AnalyticsCatalogTest` sees all of them without reflection and
 * checks the Firebase rules: format, lengths, reserved names, no duplicates, the budget. A new name that breaks a rule fails the
 * test, not the production dashboard.
 *
 * Only values from closed lists are ever sent: no free text, no ids of people, no note or search text (the `TelemetryGate` strips the
 * keys that usually carry free text as a second line of defence).
 */

/** A declared event: its [name] and the parameter names it may carry. */
class AnalyticsEventSpec internal constructor(val name: String, val params: List<String>)

private fun <T> MutableList<T>.register(item: T): T {
    add(item)
    return item
}

/** The `screen_name` values of `screen_view`. The names of the tabs are as they were: renaming them is the owner's open decision. */
object AnalyticsScreens {
    private val registered = mutableListOf<String>()
    val all: List<String> get() = registered

    // The onboarding: one screen_view per step (the container below is not logged: the steps say where the person is).
    val ONBOARDING = registered.register("onboarding")
    val ONBOARDING_LANGUAGE = registered.register("onboarding_language")
    val ONBOARDING_READING_MODE = registered.register("onboarding_reading_mode")
    val ONBOARDING_PRESET = registered.register("onboarding_preset")
    val ONBOARDING_KNOWN = registered.register("onboarding_known")
    val ONBOARDING_READY = registered.register("onboarding_ready")

    // The three tabs of the bottom bar. "home" is the lesson tab (a historic name, kept so the old reports still match).
    val TAB_QUARAN = registered.register("quran")
    val TAB_LESSON = registered.register("home")
    val TAB_PROGRESS = registered.register("progress")

    val READER = registered.register("reader")
    val MUSHAF = registered.register("mushaf")
    val LESSON = registered.register("lesson")
    val PLAN = registered.register("plan")
    val QUIZ = registered.register("quiz")
    val TELL_APART = registered.register("tell_apart")
    val KHATM = registered.register("khatm")
    val PROGRESS_DETAILS = registered.register("progress_details")
    val NOTES = registered.register("notes")
    val HARD_DRILL = registered.register("hard_drill")
    val SETTINGS = registered.register("settings")
    val DOWNLOADS = registered.register("downloads")
    val PRIVACY = registered.register("privacy")
    val SOURCES = registered.register("sources")
    val TAFSIR = registered.register("tafsir")

    /** The debug catalog of components: only debug builds open it, and they never reach Firebase. */
    val CATALOG = registered.register("catalog")
}

/** The names of the event parameters. One name means one thing everywhere, so it is registered once as a custom dimension. */
object AnalyticsParams {
    private val registered = mutableListOf<String>()
    val all: List<String> get() = registered

    val SCREEN_NAME = registered.register("screen_name")
    val SCREEN_CLASS = registered.register("screen_class")
    val STEP = registered.register("step")
    val MODE = registered.register("mode")
    val FROM = registered.register("from")
    val TO = registered.register("to")
    val SOURCE = registered.register("source")
    val KIND = registered.register("kind")
    val GOAL = registered.register("goal")
    val PRESET = registered.register("preset")
    val PACE = registered.register("pace")
    val KNOWN = registered.register("known")
    val REMINDER = registered.register("reminder")
    val ACTION = registered.register("action")
    val PALETTE = registered.register("palette")
    val FONT = registered.register("font")
    val STYLE = registered.register("style")
    val FIELDS = registered.register("fields")
    val BLOCK = registered.register("block")
    val MINUTES = registered.register("minutes")
    val MINUTES_BUCKET = registered.register("minutes_bucket")
    val MISSED_DAYS = registered.register("missed_days")
    val CHOICE = registered.register("choice")
    val ANSWER = registered.register("answer")
    val GRADE = registered.register("grade")
    val DAYS = registered.register("days")
    val TYPES = registered.register("types")
    val COUNT_BUCKET = registered.register("count_bucket")
    val JUZ = registered.register("juz")
    val PERIOD = registered.register("period")
    val VIA = registered.register("via")
    val HOUR = registered.register("hour")
    val DAYS_AWAY = registered.register("days_away")
    val SIZE_MB_BUCKET = registered.register("size_mb_bucket")
    val RESULT = registered.register("result")
    val TYPE = registered.register("type")
    val CONTEXT = registered.register("context")
    val LESSON_DAYS = registered.register("lesson_days")
    val COUNT = registered.register("count")

    /** The way of reading the person ended up with (`book` or `scroll`, see [AnalyticsValues]). */
    val READER = registered.register("reader")

    // Reading, listening and the ayah sheet (wave C2). The names are new; none of them is `value`, `title`, `text` or `query`.
    /** `scroll` or `book` ([AnalyticsValues.MODE_SCROLL], [AnalyticsValues.MODE_BOOK]) of the screen that was left. */
    val READING_MODE = registered.register("reading_mode")
    val DURATION_BUCKET = registered.register("duration_bucket")
    val AYAHS_BUCKET = registered.register("ayahs_bucket")

    /** `yes` or `no`. */
    val PLAYED_AUDIO = registered.register("played_audio")

    /** Which setting of the player dock changed (the `option` of `audio_option_changed`). */
    val OPTION = registered.register("option")

    /** What the setting was changed to: a word from a closed list or a small number as text. Not `value` (reserved by GA4). */
    val SETTING_VALUE = registered.register("setting_value")
    val FEATURE = registered.register("feature")
}

/** The events. The parameters listed are the ones the event may carry (the plan's table, 3.5). Dead events of the old UI are not listed. */
object AnalyticsEvents {
    private val registered = mutableListOf<AnalyticsEventSpec>()
    val all: List<AnalyticsEventSpec> get() = registered

    private fun event(name: String, vararg params: String): String {
        registered.register(AnalyticsEventSpec(name, params.toList()))
        return name
    }

    /** The one place that writes it is `AppTelemetry.logScreen`; it is listed to keep its parameters in the budget. */
    val SCREEN_VIEW = event("screen_view", AnalyticsParams.SCREEN_NAME, AnalyticsParams.SCREEN_CLASS)

    val APP_OPENED = event("app_opened")
    val TELEMETRY_INITIALIZED = event("telemetry_initialized")
    val NON_FATAL_ERROR = event("non_fatal_error", AnalyticsParams.CONTEXT, AnalyticsParams.TYPE)
    val APP_UPDATE_OFFERED = event("app_update_offered", AnalyticsParams.TYPE)
    val REVIEW_PROMPT_REQUESTED = event("review_prompt_requested", AnalyticsParams.LESSON_DAYS)

    val ONBOARDING_STEP = event("onboarding_step", AnalyticsParams.STEP)
    val ONBOARDING_COMPLETED = event(
        "onboarding_completed",
        AnalyticsParams.GOAL, AnalyticsParams.PRESET, AnalyticsParams.PACE, AnalyticsParams.KNOWN,
        AnalyticsParams.REMINDER, AnalyticsParams.ACTION, AnalyticsParams.READER,
    )

    /** The onboarding step "How do you want to read?" came on screen; `mode` is the preselected way of reading. Once per entry. */
    val READING_MODE_SHOWN = event("reading_mode_shown", AnalyticsParams.MODE)

    /** The reader changed the way of reading. [AnalyticsValues] has the modes and the sources. */
    val READING_MODE_SET = event("reading_mode_set", AnalyticsParams.MODE, AnalyticsParams.FROM, AnalyticsParams.SOURCE)

    val LANGUAGE_CHANGED = event("language_changed", AnalyticsParams.FROM, AnalyticsParams.TO)
    val THEME_MODE_CHANGED = event("theme_mode_changed", AnalyticsParams.MODE)
    val THEME_PALETTE_CHANGED = event("theme_palette_changed", AnalyticsParams.PALETTE)
    val READING_FONT_CHANGED = event("reading_font_changed", AnalyticsParams.FONT)
    val AYAH_CARD_STYLE_CHANGED = event("ayah_card_style_changed", AnalyticsParams.STYLE)
    val APP_SETTINGS_CHANGED = event("app_settings_changed", AnalyticsParams.FIELDS)

    val LESSON_STARTED = event("lesson_started")
    val LESSON_BLOCK_DONE = event("lesson_block_done", AnalyticsParams.BLOCK)
    val LESSON_COMPLETED = event("lesson_completed", AnalyticsParams.MINUTES_BUCKET, AnalyticsParams.MINUTES)
    val WELCOME_BACK_SHOWN = event("welcome_back_shown", AnalyticsParams.MISSED_DAYS)
    val WELCOME_BACK_CHOICE = event("welcome_back_choice", AnalyticsParams.CHOICE)
    val REMINDER_ASK_SHOWN = event("reminder_ask_shown")
    val REMINDER_ASK_ANSWER = event("reminder_ask_answer", AnalyticsParams.ANSWER)
    val CHECK_COMPLETED = event("check_completed", AnalyticsParams.GRADE)
    val PLAN_PAUSED = event("plan_paused", AnalyticsParams.DAYS)
    val PLAN_RESUMED_EARLY = event("plan_resumed_early")
    val QUIZ_COMPLETED = event("quiz_completed", AnalyticsParams.TYPES)
    val DRILL_COMPLETED = event("drill_completed", AnalyticsParams.COUNT_BUCKET)
    val RAMADAN_JUZ_LISTEN = event("ramadan_juz_listen", AnalyticsParams.JUZ)

    val PROGRESS_OPENED = event("progress_opened")
    val PROGRESS_DETAILS_OPENED = event("progress_details_opened")
    val NOTES_OPENED = event("notes_opened")
    val NOTE_DELETED_FROM_LIST = event("note_deleted_from_list")
    val REPORT_SHARED = event("report_shared", AnalyticsParams.PERIOD)

    val BACKUP_EXPORTED = event("backup_exported", AnalyticsParams.VIA)
    val BACKUP_IMPORTED = event("backup_imported")

    val REMINDER_ENABLED = event("reminder_enabled", AnalyticsParams.HOUR)
    val REMINDER_SHOWN = event("reminder_shown", AnalyticsParams.KIND, AnalyticsParams.DAYS_AWAY)
    val REMINDER_OPENED = event("reminder_opened", AnalyticsParams.KIND)
    val WIDGET_OPENED = event("widget_opened", AnalyticsParams.KIND)
    val REMINDER_SNOOZED = event("reminder_snoozed")
    val REMINDER_TIMEOUT = event("reminder_timeout")
    val REMINDERS_PLANNED = event("reminders_planned", AnalyticsParams.COUNT)

    val DOWNLOAD_STARTED = event("download_started", AnalyticsParams.KIND, AnalyticsParams.SIZE_MB_BUCKET)
    val DOWNLOAD_FINISHED = event("download_finished", AnalyticsParams.RESULT)
    val DOWNLOADS_DELETED = event("downloads_deleted")

    val WHATS_NEW_SHOWN = event("whats_new_shown")
    val WHATS_NEW_ACTION = event("whats_new_action", AnalyticsParams.ACTION)
    val TRANSLATION_OFFER_ANSWER = event("translation_offer_answer", AnalyticsParams.ANSWER)

    // Reading, mushaf and audio (wave C2). The values of the parameters are in [AnalyticsValues]; never an ayah number, a note or a query.

    /** The person left the reader or the mushaf (once per exit, never under 3 seconds). See `ReadingSessionTracker`. */
    val READER_CLOSED = event(
        "reader_closed",
        AnalyticsParams.READING_MODE, AnalyticsParams.DURATION_BUCKET, AnalyticsParams.AYAHS_BUCKET, AnalyticsParams.PLAYED_AUDIO,
    )

    /** An action of the ayah sheet (and of the row under a tapped ayah): `action` and `from` are `AnalyticsValues.AYAH_*` and `PLACE_*`. */
    val AYAH_ACTION = event("ayah_action", AnalyticsParams.ACTION, AnalyticsParams.FROM)

    /** The sheet "Go to": `kind` is surah, ayah, juz or page. */
    val READER_GOTO = event("reader_goto", AnalyticsParams.KIND)

    /** The person started a listening session; `source` says where from (`AUDIO_SOURCE_*`, `PLACE_*`). */
    val AUDIO_PLAY_STARTED = event("audio_play_started", AnalyticsParams.SOURCE)

    /** The person changed a setting of the player dock: `option` (`AUDIO_OPTION_*`) and its new `setting_value`. */
    val AUDIO_OPTION_CHANGED = event("audio_option_changed", AnalyticsParams.OPTION, AnalyticsParams.SETTING_VALUE)

    /** A small feature without an event of its own (`FEATURE_*`). */
    val FEATURE_USED = event("feature_used", AnalyticsParams.FEATURE)
}

/**
 * The user properties: the state of the person, set at the start of the app and on every change (so Firebase attaches them to each
 * event). Names up to 24 characters, values up to 36, all from closed lists, never an id or a name. At most 25 in the project.
 */
object AnalyticsUserProps {
    private val registered = mutableListOf<String>()
    val all: List<String> get() = registered

    /** The language of the app: `ru`, `tg`, `uz`, `en`, `tr`. */
    val APP_LANG = registered.register("app_lang")

    /** How the person reads: [AnalyticsValues.MODE_BOOK] or [AnalyticsValues.MODE_SCROLL]. */
    val READER_MODE = registered.register("reader_mode")

    /** `light`, `dark` or `system`. */
    val THEME = registered.register("theme")

    /** Where the person is in the onboarding: `in_progress`, `done` or `existing_user`. */
    val ONB_STATE = registered.register("onb_state")

    /** The daily reminder: `on` or `off`. */
    val REMINDER = registered.register("reminder")
}

/** The closed lists of values that parameters and user properties take. A value is at most 36 characters, in snake_case. */
object AnalyticsValues {
    private val registered = mutableListOf<String>()
    val all: List<String> get() = registered

    // Reading modes (analytic names, independent of the enum names in code).
    /** The pages of the Mushaf, turned like a book: [tj.app.quran_todo.ui.state.ReaderLayout.MUSHAF]. */
    val MODE_BOOK = registered.register("book")

    /** The text of a surah in a vertical scroll: [tj.app.quran_todo.ui.state.ReaderLayout.LIST]. */
    val MODE_SCROLL = registered.register("scroll")

    // Where the reading mode was changed from (the `source` of `reading_mode_set`).
    /** The "Pages" button of the text reader. */
    val SOURCE_READER_BUTTON = registered.register("reader_button")

    /** The "Text" button of the Mushaf. */
    val SOURCE_MUSHAF_SWITCH = registered.register("mushaf_switch")

    /** The settings screen. */
    val SOURCE_SETTINGS = registered.register("settings")

    /** A backup restored the settings. */
    val SOURCE_RESTORE = registered.register("restore")

    /** The onboarding step "How do you want to read?", written by the last screen of the onboarding. */
    val SOURCE_ONBOARDING = registered.register("onboarding")

    /** A caller that does not say where it comes from (the iOS app's own calls until it sends the source). */
    val SOURCE_UNKNOWN = registered.register("unknown")

    // Theme.
    val THEME_LIGHT = registered.register("light")
    val THEME_DARK = registered.register("dark")
    val THEME_SYSTEM = registered.register("system")

    // Onboarding state.
    val ONB_IN_PROGRESS = registered.register("in_progress")
    val ONB_DONE = registered.register("done")
    val ONB_EXISTING_USER = registered.register("existing_user")

    // On and off.
    val ON = registered.register("on")
    val OFF = registered.register("off")

    // Reading, listening and the ayah sheet (wave C2).
    val YES = registered.register("yes")
    val NO = registered.register("no")

    // Time on screen (`duration_bucket`): at most a minute, 5, 15 minutes, or longer.
    val DURATION_LE_1M = registered.register("le1m")
    val DURATION_LE_5M = registered.register("le5m")
    val DURATION_LE_15M = registered.register("le15m")
    val DURATION_GT_15M = registered.register("gt15m")

    // Ayahs shown (`ayahs_bucket`).
    val AYAHS_LE_5 = registered.register("le5")
    val AYAHS_LE_20 = registered.register("le20")
    val AYAHS_LE_50 = registered.register("le50")
    val AYAHS_GT_50 = registered.register("gt50")

    // The screens that the `from` of `ayah_action` and the `source` of `audio_play_started` name.
    /** The text reader. */
    val PLACE_READER = registered.register("reader")

    /** The pages of the Mushaf. */
    val PLACE_MUSHAF = registered.register("mushaf")

    // `action` of `ayah_action`.
    val AYAH_LISTEN_FROM_HERE = registered.register("listen_from_here")
    val AYAH_REPEAT = registered.register("repeat")
    val AYAH_CHECK_FROM_HERE = registered.register("check_from_here")
    val AYAH_MARK_KNOWN = registered.register("mark_known")
    val AYAH_FORGET = registered.register("forget")
    val AYAH_NOTE_SAVED = registered.register("note_saved")
    val AYAH_COPY = registered.register("copy")
    val AYAH_SHARE = registered.register("share")
    val AYAH_TAFSIR = registered.register("tafsir")
    val AYAH_SIMILAR = registered.register("similar")

    // `kind` of `reader_goto` (`ayah` is also the repeat mode "every ayah").
    val GOTO_SURAH = registered.register("surah")
    val GOTO_AYAH = registered.register("ayah")
    val GOTO_JUZ = registered.register("juz")
    val GOTO_PAGE = registered.register("page")

    // `source` of `audio_play_started` besides [PLACE_READER] and [PLACE_MUSHAF].
    val AUDIO_SOURCE_LESSON = registered.register("lesson")
    val AUDIO_SOURCE_LISTEN_OLD = registered.register("listen_old")
    val AUDIO_SOURCE_QURAN_TAB = registered.register("quran_tab")
    val AUDIO_SOURCE_KHATM = registered.register("khatm")
    val AUDIO_SOURCE_MINIPLAYER = registered.register("miniplayer")

    // `option` of `audio_option_changed`.
    val OPTION_REPEAT_MODE = registered.register("repeat_mode")
    val OPTION_REPEAT_COUNT = registered.register("repeat_count")
    val OPTION_SPEED = registered.register("speed")
    val OPTION_SLEEP_TIMER = registered.register("sleep_timer")
    val OPTION_AUTO_ADVANCE = registered.register("auto_advance")
    val OPTION_PAUSE = registered.register("pause")
    val OPTION_ECHO = registered.register("echo")

    // Words of the `setting_value` of those options (the rest are small numbers as text: "1.25", "3", "15"; `on` and `off` are above).
    val SETTING_NONE = registered.register("none")
    val SETTING_PASSAGE = registered.register("passage")
    val SETTING_FOREVER = registered.register("forever")
    val SETTING_END_OF_SURAH = registered.register("end_of_surah")

    // `feature` of `feature_used`.
    val FEATURE_WORD_MEANING = registered.register("word_meaning")
    val FEATURE_TRANSLATION_SEARCH = registered.register("translation_search")
    val FEATURE_TAJWEED_OPEN = registered.register("tajweed_open")
}

/** The name of a screen class for `screen_view`: the screen name in PascalCase plus `Screen` (`tell_apart` gives `TellApartScreen`). */
fun analyticsScreenClass(screenName: String): String =
    screenName.split('_').filter { it.isNotEmpty() }.joinToString(separator = "") { part -> part.replaceFirstChar { it.uppercase() } } +
        "Screen"
