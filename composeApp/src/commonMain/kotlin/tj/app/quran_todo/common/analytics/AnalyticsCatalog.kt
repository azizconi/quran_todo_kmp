package tj.app.quran_todo.common.analytics

import kotlin.experimental.ExperimentalObjCName
import kotlin.native.ObjCName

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

/** For a value that the same word means in several lists (`done`, `new`): it is registered the first time only. */
private fun MutableList<String>.registerOnce(item: String): String {
    if (item !in this) add(item)
    return item
}

/** The `screen_name` values of `screen_view`. The names of the tabs are as they were: renaming them is the owner's open decision. */
object AnalyticsScreens {
    private val registered = mutableListOf<String>()
    val all: List<String> get() = registered

    // The onboarding: one screen_view per step (the container below is not logged: the steps say where the person is).
    val ONBOARDING = registered.register("onboarding")
    val ONBOARDING_LANGUAGE = registered.register("onboarding_language")
    val ONBOARDING_TEXT_SIZE = registered.register("onboarding_text_size")
    val ONBOARDING_READING_MODE = registered.register("onboarding_reading_mode")
    val ONBOARDING_GOALS = registered.register("onboarding_goals")
    val ONBOARDING_MEASURES = registered.register("onboarding_measures")
    val ONBOARDING_KNOWN = registered.register("onboarding_known")
    val ONBOARDING_READY = registered.register("onboarding_ready")

    // The three tabs of the bottom bar. "home" is the lesson tab (a historic name, kept so the old reports still match).
    val TAB_QUARAN = registered.register("quran")
    val TAB_LESSON = registered.register("home")
    val TAB_PROGRESS = registered.register("progress")

    /** The fourth tab (UX26): the settings as a tab root. The pushed settings screens keep [SETTINGS]. */
    val TAB_SETTINGS = registered.register("tab_settings")

    /** Phase 2 (plan 3): the "Today" tab, the pushed "Memorize" screen (the lesson world as a goal) and "My goals and screen". */
    val TAB_TODAY = registered.register("today")
    val MEMORIZE = registered.register("memorize")
    val MY_GOALS = registered.register("my_goals")

    /** Phase 4: the list of surahs "Learning" / "Learned" behind the card "My surahs". */
    val MY_SURAHS = registered.register("my_surahs")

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
    val SETTINGS_PAGE = registered.register("settings_page")
    val DOWNLOADS = registered.register("downloads")
    val PRIVACY = registered.register("privacy")
    val SOURCES = registered.register("sources")
    val TAFSIR = registered.register("tafsir")
    val FEED = registered.register("feed")

    /** Stage 3: «Листать» (the feed rewritten as the scroll) and the list of bookmarks. */
    val SCROLL = registered.register("scroll")
    val BOOKMARKS = registered.register("bookmarks")

    /** Phase 5: the four steps of the welcome for people who updated, and the card "Share an ayah". */
    val UPDATE_WELCOME_CHANGES = registered.register("update_welcome_changes")
    val UPDATE_WELCOME_GOALS = registered.register("update_welcome_goals")
    val UPDATE_WELCOME_SCREEN = registered.register("update_welcome_screen")
    val UPDATE_WELCOME_READY = registered.register("update_welcome_ready")
    val SHARE_CARD = registered.register("share_card")

    /** Screens that had no name until every `Dest` got one (`Dest.analyticsName`). */
    val TEXT_SIZE = registered.register("text_size")
    val RAMADAN = registered.register("ramadan")
    val RAMADAN_NIGHTS = registered.register("ramadan_nights")
    val RAMADAN_SUMMARY = registered.register("ramadan_summary")
    val KHATM_BY_PRAYERS = registered.register("khatm_by_prayers")
    val WALLPAPER = registered.register("wallpaper")
    val TARAWIH = registered.register("tarawih")

    /** The iOS paywall cover (wallpaper and Taraweeh above serve both apps). */
    val PAYWALL = registered.register("paywall")

    /** The iOS Hifz+ showcase the Hifz+ banner opens before the paywall. */
    val PLUS_TOUR = registered.register("plus_tour")

    /** The debug catalog of components: only debug builds open it, and they never reach Firebase. */
    val CATALOG = registered.register("catalog")
}

/** The names of the event parameters. One name means one thing everywhere, so it is registered once as a custom dimension. */
object AnalyticsParams {
    private val registered = mutableListOf<String>()
    val all: List<String> get() = registered

    /** Stage 3: the way to read the person picked in «Aa» (`reader_view_set`): a word of [AnalyticsValues] `VIEW_*`. */
    val VIEW = registered.register("view")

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

    /** Phase 4: the goals as one word of [AnalyticsValues] `GOALS_*`; the card of the Today screen (`CARD_*` words); the Today tab (`shown` / `hidden`). */
    val GOALS = registered.register("goals")
    val CARD = registered.register("card")
    val TODAY_TAB = registered.register("today_tab")

    /** The way of reading the person ended up with (`book` or `scroll`, see [AnalyticsValues]). */
    val READER = registered.register("reader")

    // Wave C1 (the funnels that were blind spots): a state of a card, the plan.
    /** The face of a card: the lesson card of the lesson tab (`lesson_card_tap`). */
    val STATE = registered.register("state")
    val SCOPE = registered.register("scope")
    val PER_DAY = registered.register("per_day")
    val PACE_MODE = registered.register("pace_mode")
    val IS_NEW = registered.register("is_new")

    /** How far the card in hand had got when the lesson was left: [AnalyticsValues.PHASE_BEFORE_RECALL] or `recall` (`lesson_abandoned`). */
    val PHASE = registered.register("phase")

    /** The part of a new passage a lesson step belongs to: `1`..`5`, `6+` ([AnalyticsBuckets.lessonPart], `lesson_part_step`). */
    val PART = registered.register("part")

    // Reading, listening and the ayah sheet (wave C2). The names are new; none of them is `value`, `title`, `text` or `query`.
    /** `scroll` or `book` ([AnalyticsValues.MODE_SCROLL], [AnalyticsValues.MODE_BOOK]) of the screen that was left. */
    val READING_MODE = registered.register("reading_mode")
    val DURATION_BUCKET = registered.register("duration_bucket")
    val AYAHS_BUCKET = registered.register("ayahs_bucket")

    /** Bulk "I know it" (`hifz/known`): `strength` is `solid` or `shaky`; `circle_days` the length of the circle set ([AnalyticsBuckets.circleDays]). */
    val STRENGTH = registered.register("strength")
    val CIRCLE_DAYS = registered.register("circle_days")

    /** `yes` or `no`. */
    val PLAYED_AUDIO = registered.register("played_audio")

    /** Which setting of the player dock changed (the `option` of `audio_option_changed`). */
    val OPTION = registered.register("option")

    /** What the setting was changed to: a word from a closed list or a small number as text. Not `value` (reserved by GA4). */
    val SETTING_VALUE = registered.register("setting_value")
    val FEATURE = registered.register("feature")

    // Wave C3a: the sheets and the settings.
    /** Which sheet was opened (`sheet_opened`): a word of [AnalyticsValues] `SHEET_*`. */
    val SHEET = registered.register("sheet")

    /** Which setting changed (`setting_changed`): a word of [AnalyticsValues] `SETTING_KEY_*`. Not `value`, `title` or `text`. */
    val KEY = registered.register("key")

    // Phase 5 (cleaning and beauty): closed words only.
    /** The look of a share card (`share_card`): the `analyticsName` of a `ShareTemplate` (`dark`, `paper`, `emerald`, `arabic_only`, `blur`, `minimal`). */
    val TEMPLATE = registered.register("template")

    /** The language of the app as its code (`translation_migrated`, `translation_kept_previous`): `ru`, `tg`, `uz`, `en`, `tr`. */
    val LANGUAGE = registered.register("language")

    /** The key of a translation edition in the catalog (`qe:tajik_arifi`, `ru.muntahab`): a fixed list, never typed by a person. */
    val EDITION = registered.register("edition")

    /** Where a translation came from before the migration: `legacy_default` or `chosen`. */
    val FROM_ORIGIN = registered.register("from_origin")

    /** Whether the person changed anything in the welcome: `yes` or `no`. */
    val CHANGED = registered.register("changed")

    // The ayah notifications (docs/redesign/AYAH_NOTIFICATIONS_PLAN.md §6): closed words only, never the place or the text.
    /** How often (`ayah_notif_enabled`): the `analyticsName` of `AyahNotifFrequency`. */
    val FREQUENCY = registered.register("frequency")

    /** The time of day (`ayah_notif_enabled`): the `analyticsName` of `AyahNotifSlot`. */
    val SLOT = registered.register("slot")

    /** The theme of the ayah (`ayah_notif_shown`, `ayah_notif_opened`): the `analyticsName` of `AyahTheme`. */
    val AYAH_THEME = registered.register("ayah_theme")

    // Full coverage (owner decision 2026-12-01, docs/redesign/ANALYTICS_FULL_PLAN.md).

    /** `ui_tap` / `ui_gesture`: the control, a snake_case id fixed in code (`play`, `tab_quran`, `font_plus`), never free text. */
    val ELEMENT = registered.register("element")

    /** `ui_gesture`: `swipe_left`, `swipe_right`, `swipe_up`, `swipe_down`, `pinch_in`, `pinch_out`, `long_press`, `double_tap`, `drag`. */
    val GESTURE = registered.register("gesture")

    /** The surah number 1..114 as text (`surah_opened`, `surah_read`, `reader_closed`). Not personal: the same for every reader. */
    val SURAH = registered.register("surah")

    /** Exact foreground seconds of a visit (`reader_closed`), next to the coarse `duration_bucket`. */
    val DURATION_SEC = registered.register("duration_sec")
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

    /** The app came to the front: `kind` cold (a new process) or warm (back from the background). [AppSessionTelemetry]. */
    val APP_OPENED = event("app_opened", AnalyticsParams.KIND)

    /** The app went to the background: `duration_sec` it was in front since its `app_opened`. [AppSessionTelemetry]. */
    val APP_CLOSED = event("app_closed", AnalyticsParams.DURATION_SEC)

    /** How long a screen was in front: sent when the person leaves it or the app goes to the background ([TelemetryGate]). */
    val SCREEN_TIME = event("screen_time", AnalyticsParams.SCREEN_NAME, AnalyticsParams.DURATION_SEC)
    val TELEMETRY_INITIALIZED = event("telemetry_initialized")
    val NON_FATAL_ERROR = event("non_fatal_error", AnalyticsParams.CONTEXT, AnalyticsParams.TYPE)
    val APP_UPDATE_OFFERED = event("app_update_offered", AnalyticsParams.TYPE)
    val REVIEW_PROMPT_REQUESTED = event("review_prompt_requested", AnalyticsParams.LESSON_DAYS, AnalyticsParams.SOURCE)

    val ONBOARDING_STEP = event("onboarding_step", AnalyticsParams.STEP)
    val ONBOARDING_COMPLETED = event(
        "onboarding_completed",
        AnalyticsParams.GOAL, AnalyticsParams.PRESET, AnalyticsParams.PACE, AnalyticsParams.KNOWN,
        AnalyticsParams.REMINDER, AnalyticsParams.ACTION, AnalyticsParams.READER, AnalyticsParams.GOALS, AnalyticsParams.TODAY_TAB,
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
    val QUIZ_COMPLETED = event("quiz_completed", AnalyticsParams.KNOWN, AnalyticsParams.TYPES)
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

    val TRANSLATION_OFFER_ANSWER = event("translation_offer_answer", AnalyticsParams.ANSWER)

    // The sheet "Translation" (docs/redesign/TRANSLATION_PICKER_PLAN.md section 4). `edition` is a catalog key, `language` the code of the text language.
    /** The live example showed another edition (a tap on a card). */
    val TRANSLATION_PREVIEW = event("translation_preview", AnalyticsParams.EDITION, AnalyticsParams.LANGUAGE)

    /** An edition was chosen. */
    val TRANSLATION_SELECT = event("translation_select", AnalyticsParams.EDITION, AnalyticsParams.LANGUAGE)

    /** "About the translation" was opened. */
    val TRANSLATION_INFO_OPEN = event("translation_info_open", AnalyticsParams.EDITION, AnalyticsParams.LANGUAGE)

    /** A language chip, or a language of the full list, was opened. */
    val TRANSLATION_LANGUAGE_OPEN = event("translation_language_open", AnalyticsParams.LANGUAGE)

    // Wave C1: the funnel events (docs/redesign/ANALYTICS_SCREENS_PLAN.md, 3.5). All values come from the closed lists of
    // [AnalyticsValues] or from a bucket helper; never an ayah, a surah, a note or an id.

    /** The person left the unfinished lesson (exit sheet or plain back); `step` is the block of the card in hand, `phase` how far it had got. */
    val LESSON_ABANDONED = event("lesson_abandoned", AnalyticsParams.STEP, AnalyticsParams.PHASE)

    /** A step of a part of a new passage was reached (`part` the number of the part, `step` one of the lesson step values: listen, read, recall, whole). */
    val LESSON_PART_STEP = event("lesson_part_step", AnalyticsParams.PART, AnalyticsParams.STEP)

    /** A tap on the main card of the lesson tab; `state` is the face of the card at the moment of the tap. */
    val LESSON_CARD_TAP = event("lesson_card_tap", AnalyticsParams.STATE)

    /** "Check yourself" began / ended without a result; `from` is where it was started. `check_completed` is above. */
    val CHECK_STARTED = event("check_started", AnalyticsParams.FROM)
    val CHECK_ABANDONED = event("check_abandoned", AnalyticsParams.FROM)

    /** The plan was saved; `per_day` is a bucket (`1`..`10`, `11+`), `is_new` is `yes` for the first plan. */
    val PLAN_SAVED = event(
        "plan_saved",
        AnalyticsParams.SCOPE, AnalyticsParams.PER_DAY, AnalyticsParams.PACE_MODE, AnalyticsParams.IS_NEW,
    )
    val PLAN_CLEARED = event("plan_cleared")

    val QUIZ_STARTED = event("quiz_started", AnalyticsParams.MODE)
    val DRILL_STARTED = event("drill_started", AnalyticsParams.COUNT_BUCKET)

    val KHATM_CREATED = event("khatm_created", AnalyticsParams.MODE)
    val KHATM_PROGRESS_MARKED = event("khatm_progress_marked", AnalyticsParams.VIA)
    val KHATM_DELETED = event("khatm_deleted")

    // Reading, mushaf and audio (wave C2). The values of the parameters are in [AnalyticsValues]; never a note or a query (the surah number is sent since 2026-12-01; an ayah number never).

    /** The person left the reader or the mushaf (once per exit, never under 3 seconds). See `ReadingSessionTracker`. */
    val READER_CLOSED = event(
        "reader_closed",
        AnalyticsParams.READING_MODE, AnalyticsParams.DURATION_BUCKET, AnalyticsParams.AYAHS_BUCKET, AnalyticsParams.PLAYED_AUDIO,
        AnalyticsParams.DURATION_SEC, AnalyticsParams.SURAH,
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

    // Wave C3a: the last blind spots (sheets, settings, three small taps).

    /** A sheet came on screen (once per opening): `sheet` is one of `AnalyticsValues.SHEET_*`. It is not a `screen_view`. */
    val SHEET_OPENED = event("sheet_opened", AnalyticsParams.SHEET)

    /** A setting changed to a new value (never at load, never by a restore of a backup): `key` is `SETTING_KEY_*`, `setting_value` its new value. */
    val SETTING_CHANGED = event("setting_changed", AnalyticsParams.KEY, AnalyticsParams.SETTING_VALUE)

    /** The "Rate the app" row of the settings was tapped. */
    val RATE_APP_TAPPED = event("rate_app_tapped")

    /** The person turned the anonymous statistics ON (`to` is `on`). Turning them off is not measurable: nothing is sent any more. */
    val ANALYTICS_CONSENT_CHANGED = event("analytics_consent_changed", AnalyticsParams.TO)

    // Stage 3 (one reading and «Листать»). Never an ayah number: only the closed words below.

    /** The person picked a way to read in «Aa»: `view` is one of `AnalyticsValues.VIEW_*`. */
    val READER_VIEW_SET = event("reader_view_set", AnalyticsParams.VIEW)

    /** A bookmark was set or removed: `setting_value` is `on` or `off`, `source` the screen (`reader`, `mushaf`, `scroll`). */
    val BOOKMARK_SET = event("bookmark_set", AnalyticsParams.SETTING_VALUE, AnalyticsParams.SOURCE)

    /** The scrubber along a surah was dragged. */
    val SCRUB_USED = event("scrub_used")

    /** The sheet of the player was opened from the mini player or the listen button. */
    val PLAYER_SHEET_OPEN = event("player_sheet_open")

    /** «After an ayah read the translation» was switched: `setting_value` is `on` or `off`. */
    val TRANSLATION_VOICE = event("translation_voice", AnalyticsParams.SETTING_VALUE)

    // Phase 4 (first run and editors). Closed words only: no card text, no number of ayahs.

    /** The set of goals changed after the first run; `goals` is the new set (`GOALS_*`), `source` the place (`today`, `my_goals`). */
    val GOALS_CHANGED = event("goals_changed", AnalyticsParams.GOALS, AnalyticsParams.SOURCE)

    /** The measure of a goal was stepped: `goal` is `read`, `meaning` or `memorize`, `setting_value` the new number as text. */
    val GOAL_MEASURE_SET = event("goal_measure_set", AnalyticsParams.GOAL, AnalyticsParams.SETTING_VALUE, AnalyticsParams.SOURCE)

    /** A card of the Today screen was added, removed, moved or the cards were reset: `action` (`add`, `remove`, `move`, `reset`), `card` (`TODAY_CARD_*`). */
    val TODAY_CARD_EDIT = event("today_card_edit", AnalyticsParams.ACTION, AnalyticsParams.CARD, AnalyticsParams.SOURCE)

    /** The edit mode of the Today screen was entered or left: `setting_value` is `on` or `off`. */
    val TODAY_EDIT_MODE = event("today_edit_mode", AnalyticsParams.SETTING_VALUE)

    /** The Today tab was shown or hidden: `today_tab` is `shown` or `hidden`, `source` the place. */
    val TODAY_TAB_VISIBILITY = event("today_tab_visibility", AnalyticsParams.TODAY_TAB, AnalyticsParams.SOURCE)

    // Phase 5: the welcome for people who updated, "Undo", downloads, share cards, the translation upgrade, the Live Activity.
    // Registered by package K so the packages that write them do not touch the catalog at the same time.

    /** The welcome came on screen (once). */
    val UPDATE_WELCOME_SHOWN = event("update_welcome_shown")

    /** "Keep as it is" was pressed (or the welcome was closed) on [AnalyticsParams.STEP]: `changes`, `goals`, `screen` or `ready`. */
    val UPDATE_WELCOME_STEP_SKIPPED = event("update_welcome_step_skipped", AnalyticsParams.STEP)

    /** The last button of the welcome; `changed` is `yes` when anything differs from what was filled in; `goals` the set after it. */
    val UPDATE_WELCOME_COMPLETED = event("update_welcome_completed", AnalyticsParams.CHANGED, AnalyticsParams.GOALS, AnalyticsParams.TODAY_TAB)

    /** A row was removed (`kind`: `bookmark`, `note`, `card`, `plan_surah`, `download`, `tarawih_night`); `source` says where: `edit`, `menu`, `sheet`. */
    val ITEM_DELETED = event("item_deleted", AnalyticsParams.KIND, AnalyticsParams.SOURCE)

    /**
     * Bulk "I know it" (docs/redesign/BULK_MARK_PLAN.md): the sheet that marks known ayahs was opened. `from`: [AnalyticsValues] `KNOWN_FROM_*`
     * (`ayah_sheet`, `surah_sheet`, `juz_sheet`, `progress`, `my_surahs`, `today`, `onboarding`).
     */
    val KNOWN_SHEET_OPENED = event("known_sheet_opened", AnalyticsParams.FROM)

    /**
     * Ayahs were marked as known. `from` as above; `mode`: `KNOWN_MODE_*` (`ayah`, `up_to_ayah`, `surah`, `surah_part`, `juz`, `range`,
     * `mixed`); `strength`: `solid` / `shaky`; `ayahs_bucket`: [AnalyticsBuckets.knownAyahs]; `circle_days`: [AnalyticsBuckets.circleDays].
     */
    val KNOWN_ADDED = event(
        "known_added",
        AnalyticsParams.FROM, AnalyticsParams.MODE, AnalyticsParams.STRENGTH, AnalyticsParams.AYAHS_BUCKET, AnalyticsParams.CIRCLE_DAYS,
    )

    /** "Undo" took a bulk mark back. */
    val KNOWN_UNDONE = event("known_undone", AnalyticsParams.FROM)

    /** "Undo" brought the row back; `source` is `undo`. */
    val ITEM_RESTORED = event("item_restored", AnalyticsParams.KIND, AnalyticsParams.SOURCE)

    /** A download finished in this session; `kind` is the kind of the request (`surah`, `juz`, `plan`, `pages`, `translation`). */
    val DOWNLOAD_COMPLETED = event("download_completed", AnalyticsParams.KIND)

    /** A share card was sent; `template` is the `analyticsName` of the look. */
    val SHARE_CARD = event("share_card", AnalyticsParams.TEMPLATE)

    /** Every goal of the day was done (once per day, when the Today screen celebrates it). No parameters. */
    val GOAL_DAY_COMPLETED = event("goal_day_completed")

    /** The first of: a lesson finished, two pages read, five ayahs in "Scroll" on the day of install. Once per install; `source` is `lesson`, `pages` or `feed`. */
    val FIRST_VALUE_REACHED = event("first_value_reached", AnalyticsParams.SOURCE)

    /** A link of the app that came from a share was opened; `kind` is the closed word of the place (`reader`, `feed`, ...). */
    val SHARE_LINK_OPENED = event("share_link_opened", AnalyticsParams.KIND)

    /** The migration changed the translation of a language: `language`, and where it came from (`from_origin`). */
    val TRANSLATION_MIGRATED = event("translation_migrated", AnalyticsParams.LANGUAGE, AnalyticsParams.FROM_ORIGIN)

    /** The person kept the previous edition in the welcome. */
    val TRANSLATION_KEPT_PREVIOUS = event("translation_kept_previous", AnalyticsParams.LANGUAGE)

    /** The Live Activity of listening (iOS): `action` is `start`, `end` or `open`. */
    val LIVE_ACTIVITY = event("live_activity", AnalyticsParams.ACTION)

    /** Ayah notifications turned on, with how often and when. */
    val AYAH_NOTIF_ENABLED = event("ayah_notif_enabled", AnalyticsParams.FREQUENCY, AnalyticsParams.SLOT)

    /** Ayah notifications turned off. */
    val AYAH_NOTIF_DISABLED = event("ayah_notif_disabled")

    /** An ayah notification was shown; `ayah_theme` is its theme. */
    val AYAH_NOTIF_SHOWN = event("ayah_notif_shown", AnalyticsParams.AYAH_THEME)

    /** An ayah notification was opened: `action` is `tap`, `read` or `share`. */
    val AYAH_NOTIF_OPENED = event("ayah_notif_opened", AnalyticsParams.AYAH_THEME, AnalyticsParams.ACTION)

    /** The one offer of the ayah notifications: `answer` is `shown`, `yes` or `no`. */
    val AYAH_NOTIF_OFFER = event("ayah_notif_offer", AnalyticsParams.ANSWER)

    // Full coverage (owner decision 2026-12-01, docs/redesign/ANALYTICS_FULL_PLAN.md). Written through [UiTelemetry].

    /** Any tap on a button, row, tab, chip or switch: `screen_name` where, `element` what. */
    val UI_TAP = event("ui_tap", AnalyticsParams.SCREEN_NAME, AnalyticsParams.ELEMENT)

    /** A gesture: page swipe, pinch zoom, long press, drag of a card. */
    val UI_GESTURE = event("ui_gesture", AnalyticsParams.SCREEN_NAME, AnalyticsParams.GESTURE, AnalyticsParams.ELEMENT)

    /** A surah was opened in the reader or the mushaf: `source` says from where (list, search, today, plan, deep link ...). */
    val SURAH_OPENED = event("surah_opened", AnalyticsParams.SURAH, AnalyticsParams.SOURCE, AnalyticsParams.READING_MODE)

    /** Sent with `reader_closed`, once per surah seen in the visit: `count` distinct ayahs of it were on screen. */
    val SURAH_READ = event("surah_read", AnalyticsParams.SURAH, AnalyticsParams.COUNT, AnalyticsParams.READING_MODE)

    /**
     * Every notification of the app, whatever it is (`kind`: the reminder kinds, `ayah`, `trial`, `season`, `download` ...):
     * shown, opened by a tap (`action`: `open` or the id of its button) and swiped away. [NotificationTelemetry].
     */
    val NOTIFICATION_SHOWN = event("notification_shown", AnalyticsParams.KIND)
    val NOTIFICATION_OPENED = event("notification_opened", AnalyticsParams.KIND, AnalyticsParams.ACTION)
    val NOTIFICATION_DISMISSED = event("notification_dismissed", AnalyticsParams.KIND)

    // M4: the screen "Similar places in a juz / surah" (`SimilarStudyStore`). It is no `Dest`, so it logs its own opening.

    /** The screen was opened: `kind` is `juz` or `surah` with its number in `juz` / `surah`, `source` one of `SIMILAR_SOURCE_*`. */
    val SIMILAR_STUDY_OPENED = event("similar_study_opened", AnalyticsParams.KIND, AnalyticsParams.JUZ, AnalyticsParams.SURAH, AnalyticsParams.SOURCE)

    /** The segmented control: `mode` is `SIMILAR_MODE_*`. */
    val SIMILAR_STUDY_MODE = event("similar_study_mode", AnalyticsParams.MODE)

    /** "Listen" / "Stop" of a group: `action` is `play` or `stop`, `kind` the kind of the group (`SIMILAR_KIND_*`). */
    val SIMILAR_STUDY_PLAY = event("similar_study_play", AnalyticsParams.ACTION, AnalyticsParams.KIND)

    /** "Compare" of a group (it opens the drill "Tell apart"); `kind` the kind of the group. */
    val SIMILAR_STUDY_COMPARE = event("similar_study_compare", AnalyticsParams.KIND)

    /** A place was opened in the reader: `source` is `group` or `rule`. */
    val SIMILAR_STUDY_OPEN_AYAH = event("similar_study_open_ayah", AnalyticsParams.SOURCE)

    /** "More places" / "Collapse" of a group: `action` is `expand` or `collapse`. */
    val SIMILAR_STUDY_EXPAND = event("similar_study_expand", AnalyticsParams.ACTION)

    // M5, the mode "Color" (`SimilarColorStore`): the sheet of similar ayahs was opened from the colours of a page.

    /** The sheet was opened from a coloured ayah: `source` is one of `SIMILAR_COLOR_FROM_*`. */
    val SIMILAR_COLOR_OPEN = event("similar_color_open", AnalyticsParams.SOURCE)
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

    /** How many days the person did a lesson: a bucket `0`, `1-3`, `4-9`, `10-29`, `30+` ([AnalyticsBuckets.lessonsDone]). */
    val LESSONS_DONE = registered.register("lessons_done")

    /** The plan: `none`, `active`, `paused` or `done`. */
    val PLAN_STATE = registered.register("plan_state")

    /** New ayahs a day of the plan: `1`..`10` or `11+` ([AnalyticsBuckets.perDay]); cleared without a plan. */
    val PLAN_PACE = registered.register("plan_pace")

    /** The reciter: an id of `Reciters.all` (`alafasy`, `husary` ...), at most 36 characters. */
    val RECITER = registered.register("reciter")

    // The weekly summary of what the app is used for (`UsageSummary`, phase 5): once in 7 days, only with consent, from counters that
    // never leave the device. Values are words of [AnalyticsValues] or the buckets of [AnalyticsBuckets].

    /** `reading`, `listening`, `meaning`, `memorising`, `mixed` or `none` ([PrimaryUse]). */
    val PRIMARY_USE = registered.register("primary_use")

    /** The goals as one word (`GOALS_*`, `GOAL_*`): the same words as the `goals` parameter. */
    val GOALS = registered.register("goals")

    /** The tab that opens first: `today` or `quran`. */
    val FIRST_TAB = registered.register("first_tab")

    /** The Today tab is on the bar: `yes` or `no`. */
    val TODAY_VISIBLE = registered.register("today_visible")

    /** The size of the translation text: `small`, `default`, `large` or `xlarge` ([AnalyticsBuckets.textSize]). */
    val TEXT_SIZE = registered.register("text_size")

    /** Where the translation in use comes from: `legacy_default` or `chosen`. */
    val TRANSLATION_ORIGIN = registered.register("translation_origin")

    /** Audio was listened to in the last 28 days: `yes` or `no`. */
    val AUDIO_USER = registered.register("audio_user")

    /** What the person did in the last 7 days, as buckets ([AnalyticsBuckets.count7d], [AnalyticsBuckets.minutes7d]). */
    val READING_7D = registered.register("reading_7d")
    val LISTENING_7D = registered.register("listening_7d")
    val MEANING_7D = registered.register("meaning_7d")
    val MEMORISING_7D = registered.register("memorising_7d")

    /** Days with any activity in the last 28 days ([AnalyticsBuckets.activeDays]). */
    val ACTIVE_DAYS_28D = registered.register("active_days_28d")
}

/** The closed lists of values that parameters and user properties take. A value is at most 36 characters, in snake_case. */
object AnalyticsValues {
    /** `kind` of `app_opened`: a new process, or back from the background. */
    val APP_OPEN_COLD = "cold"
    val APP_OPEN_WARM = "warm"

    /** `action` of `notification_opened` when the notification itself was tapped (not one of its buttons). */
    val NOTIFICATION_ACTION_OPEN = "open"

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

    /** «Aa» of the reader or the pages (the default `source` of `setReaderView`). */
    val SOURCE_READER = registered.registerOnce("reader")

    // The words of `reader_view_set{view}`.
    val VIEW_ARABIC_TRANSLATION = registered.registerOnce("arabic_translation")
    val VIEW_TRANSLATION = registered.registerOnce("translation")
    val VIEW_ARABIC = registered.registerOnce("arabic")
    val VIEW_PAGES = registered.registerOnce("pages")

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

    // Phase 4: the goals of a person as one word (`onboarding_completed.goals`, `goals_changed.goals`), in the order read, meaning, memorize.
    val GOAL_READ = registered.registerOnce("read")
    val GOAL_MEANING = registered.registerOnce("meaning")
    val GOAL_MEMORIZE = registered.registerOnce("memorize")
    val GOALS_NONE = registered.registerOnce("none")
    val GOALS_READ_MEANING = registered.register("read_meaning")
    val GOALS_READ_MEMORIZE = registered.register("read_memorize")
    val GOALS_MEANING_MEMORIZE = registered.register("meaning_memorize")
    val GOALS_ALL = registered.register("read_meaning_memorize")

    // The Today tab (`today_tab`).
    val TAB_SHOWN = registered.register("shown")
    val TAB_HIDDEN = registered.register("hidden")

    // The places of the Today editors (`source` of the events above).
    val SOURCE_TODAY = registered.registerOnce("today")
    val SOURCE_MY_GOALS = registered.registerOnce("my_goals")

    // What was done to a card (`today_card_edit.action`).
    val EDIT_ADD = registered.registerOnce("add")
    val EDIT_REMOVE = registered.registerOnce("remove")
    val EDIT_MOVE = registered.registerOnce("move")
    val EDIT_RESET = registered.registerOnce("reset")

    // The cards of the Today screen (`today_card_edit.card`): the keys of `TodayCardId`.
    val TODAY_CARD_CONTINUE = registered.registerOnce("continue")
    val TODAY_CARD_KHATM = registered.registerOnce("khatm")
    val TODAY_CARD_MEANING_FEED = registered.registerOnce("meaning_feed")
    val TODAY_CARD_DAY_AYAH = registered.registerOnce("day_ayah")
    val TODAY_CARD_LESSON = registered.registerOnce("lesson")
    val TODAY_CARD_PLAN = registered.registerOnce("plan")
    val TODAY_CARD_REVIEW = registered.registerOnce("review")
    val TODAY_CARD_PROGRESS = registered.registerOnce("progress")
    val TODAY_CARD_NOTES = registered.registerOnce("notes")
    val TODAY_CARD_MY_SURAHS = registered.registerOnce("my_surahs")
    val TODAY_CARD_LISTEN = registered.registerOnce("listen")

    // `primary_use` ([PrimaryUse.analyticsName]); `none` is above.
    val USE_READING = registered.registerOnce("reading")
    val USE_LISTENING = registered.registerOnce("listening")
    val USE_MEANING = registered.registerOnce("meaning")
    val USE_MEMORISING = registered.registerOnce("memorising")
    val USE_MIXED = registered.registerOnce("mixed")

    // `first_tab` (`today` is above) and the sizes of the translation text (`text_size`).
    val TAB_QURAN = registered.registerOnce("quran")
    val SIZE_SMALL = registered.registerOnce("small")
    val SIZE_DEFAULT = registered.registerOnce("default")
    val SIZE_LARGE = registered.registerOnce("large")
    val SIZE_XLARGE = registered.registerOnce("xlarge")

    // Onboarding state.
    val ONB_IN_PROGRESS = registered.register("in_progress")
    val ONB_DONE = registered.register("done")
    val ONB_EXISTING_USER = registered.register("existing_user")

    // On and off.
    val ON = registered.register("on")
    val OFF = registered.register("off")
    // YES and NO are Objective-C macros: under these names the iOS framework header does not compile.
    @OptIn(ExperimentalObjCName::class)
    @ObjCName("VALUE_YES")
    val YES = registered.registerOnce("yes")
    @OptIn(ExperimentalObjCName::class)
    @ObjCName("VALUE_NO")
    val NO = registered.registerOnce("no")

    // The step a lesson was left in (`lesson_abandoned`): the blocks of the lesson in the order they are done. A finished lesson (the
    // summary) is never "abandoned", so there is no value for it.
    val STEP_NEW = registered.registerOnce("new")
    val STEP_RECENT = registered.registerOnce("recent")
    val STEP_OLD = registered.registerOnce("old")

    // How far the card had got when the lesson was left (`lesson_abandoned.phase`): Listen / Read / Intro, or Recall.
    val PHASE_BEFORE_RECALL = registered.registerOnce("before_recall")
    val PHASE_RECALL = registered.registerOnce("recall")

    // The phases of a card, one by one (`lesson_abandoned.phase`, `lesson_part_step.step`).
    val PHASE_LISTEN = registered.registerOnce("listen")
    val PHASE_READ = registered.registerOnce("read")
    val PHASE_INTRO = registered.registerOnce("intro")
    val PHASE_WHOLE = registered.registerOnce("whole")

    // The face of the lesson card (`lesson_card_tap`).
    val CARD_START = registered.registerOnce("start")
    val CARD_CONTINUE = registered.registerOnce("continue")
    val CARD_DONE = registered.registerOnce("done")
    val CARD_RETURNING = registered.registerOnce("returning")
    val CARD_NO_PLAN = registered.registerOnce("no_plan")
    val CARD_PAUSED = registered.registerOnce("paused")
    val CARD_PLAN_FINISHED = registered.registerOnce("plan_finished")

    // Where a check was started (`check_started`, `check_abandoned`).
    val FROM_LESSON = registered.registerOnce("lesson")
    val FROM_READER = registered.registerOnce("reader")
    val FROM_MUSHAF = registered.registerOnce("mushaf")

    // The plan: the scope and the way of setting the pace (`plan_saved`).
    val SCOPE_JUZ_30 = registered.registerOnce("juz_30")
    val SCOPE_JUZ_29 = registered.registerOnce("juz_29")
    val SCOPE_FROM_START = registered.registerOnce("from_start")
    val SCOPE_CUSTOM = registered.registerOnce("custom")
    val PACE_PER_DAY = registered.registerOnce("per_day")
    val PACE_BY_DATE = registered.registerOnce("by_date")

    // The state of the plan (the `plan_state` user property).
    val PLAN_NONE = registered.registerOnce("none")
    val PLAN_ACTIVE = registered.registerOnce("active")
    val PLAN_PAUSED = registered.registerOnce("paused")
    val PLAN_DONE = registered.registerOnce("done")

    // The kind of a quiz (`quiz_started`) and of a reading plan (`khatm_created`, `khatm_progress_marked`).
    val QUIZ_CHECK = registered.registerOnce("check")
    val QUIZ_TELL_APART = registered.registerOnce("tell_apart")
    val KHATM_PRESET = registered.registerOnce("preset")
    val KHATM_DATE = registered.registerOnce("date")
    val KHATM_RAMADAN_MONTH = registered.registerOnce("ramadan_month")
    val VIA_PORTION = registered.registerOnce("portion")
    val VIA_UP_TO = registered.registerOnce("up_to")

    // Reading, listening and the ayah sheet (wave C2).

    // Time on screen (`duration_bucket`): at most a minute, 5, 15 minutes, or longer.
    val DURATION_LE_1M = registered.registerOnce("le1m")
    val DURATION_LE_5M = registered.registerOnce("le5m")
    val DURATION_LE_15M = registered.registerOnce("le15m")
    val DURATION_GT_15M = registered.registerOnce("gt15m")

    // Ayahs shown (`ayahs_bucket`).
    val AYAHS_LE_5 = registered.registerOnce("le5")
    val AYAHS_LE_20 = registered.registerOnce("le20")
    val AYAHS_LE_50 = registered.registerOnce("le50")
    val AYAHS_GT_50 = registered.registerOnce("gt50")

    // The screens that the `from` of `ayah_action` and the `source` of `audio_play_started` name.
    /** The text reader. */
    val PLACE_READER = registered.registerOnce("reader")

    /** The pages of the Mushaf. */
    val PLACE_MUSHAF = registered.registerOnce("mushaf")

    /** «Листать». */
    val PLACE_SCROLL = registered.registerOnce("scroll")

    // `action` of `ayah_action`.
    val AYAH_LISTEN_FROM_HERE = registered.registerOnce("listen_from_here")
    val AYAH_REPEAT = registered.registerOnce("repeat")
    val AYAH_CHECK_FROM_HERE = registered.registerOnce("check_from_here")
    val AYAH_MARK_KNOWN = registered.registerOnce("mark_known")
    val AYAH_FORGET = registered.registerOnce("forget")
    val AYAH_NOTE_SAVED = registered.registerOnce("note_saved")
    val AYAH_COPY = registered.registerOnce("copy")
    val AYAH_SHARE = registered.registerOnce("share")
    val AYAH_TAFSIR = registered.registerOnce("tafsir")
    val AYAH_SIMILAR = registered.registerOnce("similar")
    val AYAH_REPORT_TRANSLATION = registered.registerOnce("report_translation")
    val AYAH_COMPARE_TRANSLATIONS = registered.registerOnce("compare_translations")
    val AYAH_COMPARE_USE = registered.registerOnce("compare_use")

    // `kind` of `reader_goto` (`ayah` is also the repeat mode "every ayah").
    val GOTO_SURAH = registered.registerOnce("surah")
    val GOTO_AYAH = registered.registerOnce("ayah")
    val GOTO_JUZ = registered.registerOnce("juz")
    val GOTO_PAGE = registered.registerOnce("page")

    // `source` of `audio_play_started` besides [PLACE_READER] and [PLACE_MUSHAF].
    val AUDIO_SOURCE_LESSON = registered.registerOnce("lesson")
    val AUDIO_SOURCE_LISTEN_OLD = registered.registerOnce("listen_old")
    val AUDIO_SOURCE_QURAN_TAB = registered.registerOnce("quran_tab")
    val AUDIO_SOURCE_KHATM = registered.registerOnce("khatm")
    val AUDIO_SOURCE_MINIPLAYER = registered.registerOnce("miniplayer")

    // `option` of `audio_option_changed`.
    val OPTION_REPEAT_MODE = registered.registerOnce("repeat_mode")
    val OPTION_REPEAT_COUNT = registered.registerOnce("repeat_count")
    val OPTION_SPEED = registered.registerOnce("speed")
    val OPTION_SLEEP_TIMER = registered.registerOnce("sleep_timer")
    val OPTION_AUTO_ADVANCE = registered.registerOnce("auto_advance")
    val OPTION_PAUSE = registered.registerOnce("pause")
    val OPTION_ECHO = registered.registerOnce("echo")

    // Words of the `setting_value` of those options (the rest are small numbers as text: "1.25", "3", "15"; `on` and `off` are above).
    val SETTING_NONE = registered.registerOnce("none")
    val SETTING_PASSAGE = registered.registerOnce("passage")
    val SETTING_FOREVER = registered.registerOnce("forever")
    val SETTING_END_OF_SURAH = registered.registerOnce("end_of_surah")

    // `feature` of `feature_used`.
    val FEATURE_WORD_MEANING = registered.registerOnce("word_meaning")
    val FEATURE_TRANSLATION_SEARCH = registered.registerOnce("translation_search")
    val FEATURE_TAJWEED_OPEN = registered.registerOnce("tajweed_open")

    // The `sheet` of `sheet_opened` (wave C3a). A word of this list is written only for a sheet that exists.
    val SHEET_SURAH_ACTIONS = registered.registerOnce("surah_actions")
    val SHEET_AYAH_ACTIONS = registered.registerOnce("ayah_actions")
    val SHEET_GO_TO = registered.registerOnce("go_to")
    val SHEET_APPEARANCE = registered.registerOnce("appearance")
    val SHEET_TRANSLATION_PICKER = registered.registerOnce("translation_picker")
    val SHEET_RECITER_PICKER = registered.registerOnce("reciter_picker")
    val SHEET_TAJWEED_LEGEND = registered.registerOnce("tajweed_legend")
    val SHEET_SIMILAR = registered.registerOnce("similar")
    val SHEET_LISTEN_OLD = registered.registerOnce("listen_old")
    val SHEET_RECALL_HINT = registered.registerOnce("recall_hint")
    val SHEET_RECALL_GRADE = registered.registerOnce("recall_grade")
    val SHEET_LESSON_EXIT = registered.registerOnce("lesson_exit")
    val SHEET_REPORT = registered.registerOnce("report")
    val SHEET_PAUSE_PLAN = registered.registerOnce("pause_plan")
    val SHEET_ADD_SURAH = registered.registerOnce("add_surah")
    val SHEET_TARGET_DATE = registered.registerOnce("target_date")
    val SHEET_TYPOGRAPHY = registered.registerOnce("typography")
    val SHEET_LANGUAGE = registered.registerOnce("language")
    val SHEET_BACKUP = registered.registerOnce("backup")
    val SHEET_REMINDER_TIME = registered.registerOnce("reminder_time")

    // Phase 5: the `source` of `item_deleted` / `item_restored` and the places the welcome writes goals from.
    val SOURCE_EDIT = registered.registerOnce("edit")
    val SOURCE_MENU = registered.registerOnce("menu")
    val SOURCE_SHEET = registered.registerOnce("sheet")
    val SOURCE_UNDO = registered.registerOnce("undo")
    val SOURCE_UPDATE_WELCOME = registered.registerOnce("update_welcome")

    // The `kind` of `item_deleted` / `item_restored`: the names of `UndoKind`.
    val ITEM_BOOKMARK = registered.registerOnce("bookmark")
    val ITEM_NOTE = registered.registerOnce("note")
    val ITEM_CARD = registered.registerOnce("card")
    val ITEM_PLAN_SURAH = registered.registerOnce("plan_surah")
    val ITEM_DOWNLOAD = registered.registerOnce("download")
    val ITEM_TARAWIH_NIGHT = registered.registerOnce("tarawih_night")
    val ITEM_KNOWN_ADDED = registered.registerOnce("known_added")

    // Bulk "I know it": `known_sheet_opened.from` / `known_added.from` / `known_undone.from` ...
    val KNOWN_FROM_AYAH_SHEET = registered.registerOnce("ayah_sheet")
    val KNOWN_FROM_SURAH_SHEET = registered.registerOnce("surah_sheet")
    val KNOWN_FROM_JUZ_SHEET = registered.registerOnce("juz_sheet")
    val KNOWN_FROM_PROGRESS = registered.registerOnce("progress")
    val KNOWN_FROM_MY_SURAHS = registered.registerOnce("my_surahs")
    val KNOWN_FROM_TODAY = registered.registerOnce("today")
    val KNOWN_FROM_ONBOARDING = registered.registerOnce("onboarding")

    // ... and `known_added.mode`, `known_added.strength`.
    val KNOWN_MODE_AYAH = registered.registerOnce("ayah")
    val KNOWN_MODE_UP_TO_AYAH = registered.registerOnce("up_to_ayah")
    val KNOWN_MODE_SURAH = registered.registerOnce("surah")
    val KNOWN_MODE_SURAH_PART = registered.registerOnce("surah_part")
    val KNOWN_MODE_JUZ = registered.registerOnce("juz")
    val KNOWN_MODE_RANGE = registered.registerOnce("range")
    val KNOWN_MODE_MIXED = registered.registerOnce("mixed")
    val KNOWN_STRENGTH_SOLID = registered.registerOnce("solid")
    val KNOWN_STRENGTH_SHAKY = registered.registerOnce("shaky")

    // The steps of the welcome (`update_welcome_step_skipped.step`).
    val STEP_CHANGES = registered.registerOnce("changes")
    val STEP_GOALS = registered.registerOnce("goals")
    val STEP_SCREEN = registered.registerOnce("screen")
    val STEP_READY = registered.registerOnce("ready")

    // Where a migrated translation came from (`translation_migrated.from_origin`) and the actions of the Live Activity.
    val ORIGIN_LEGACY_DEFAULT = registered.registerOnce("legacy_default")
    val ORIGIN_CHOSEN = registered.registerOnce("chosen")
    val ORIGIN_RETIRED = registered.registerOnce("retired")

    // The sources of `first_value_reached` and of `review_prompt_requested.source`.
    val FIRST_VALUE_LESSON = registered.registerOnce("lesson")
    val FIRST_VALUE_PAGES = registered.registerOnce("pages")
    val FIRST_VALUE_FEED = registered.registerOnce("feed")
    val REVIEW_LESSON = registered.registerOnce("lesson")
    val REVIEW_STREAK_7 = registered.registerOnce("streak_7")
    val REVIEW_JUZ_DONE = registered.registerOnce("juz_done")
    val REVIEW_RAMADAN_SUMMARY = registered.registerOnce("ramadan_summary")
    val REVIEW_READING = registered.registerOnce("reading")

    // The places of `share_link_opened.kind`.
    val SHARE_KIND_READER = registered.registerOnce("reader")
    val SHARE_KIND_FEED = registered.registerOnce("feed")
    val SHARE_KIND_MUSHAF = registered.registerOnce("mushaf")
    val SHARE_KIND_OTHER = registered.registerOnce("other")
    val LIVE_START = registered.registerOnce("start")
    val LIVE_END = registered.registerOnce("end")
    val LIVE_OPEN = registered.registerOnce("open")

    // The kinds of a download request (`download_completed.kind`): the `analyticsName` of `DownloadKind`.
    val DOWNLOAD_SURAH = registered.registerOnce("surah")
    val DOWNLOAD_JUZ = registered.registerOnce("juz")
    val DOWNLOAD_PLAN = registered.registerOnce("plan")
    val DOWNLOAD_PAGES = registered.registerOnce("pages")
    val DOWNLOAD_TRANSLATION = registered.registerOnce("translation")

    // The looks of a share card (`share_card.template`): the `analyticsName` of `ShareTemplate`.
    val TEMPLATE_DARK = registered.registerOnce("dark")
    val TEMPLATE_PAPER = registered.registerOnce("paper")
    val TEMPLATE_EMERALD = registered.registerOnce("emerald")
    val TEMPLATE_ARABIC_ONLY = registered.registerOnce("arabic_only")
    val TEMPLATE_BLUR = registered.registerOnce("blur")
    val TEMPLATE_MINIMAL = registered.registerOnce("minimal")

    // The `key` of `setting_changed` (wave C3a).
    val SETTING_KEY_HAPTICS = registered.registerOnce("haptics")
    val SETTING_KEY_REDUCE_MOTION = registered.registerOnce("reduce_motion")
    val SETTING_KEY_KEEP_SCREEN_ON = registered.registerOnce("keep_screen_on")
    val SETTING_KEY_TRANSLATION = registered.registerOnce("translation")
    val SETTING_KEY_HIGHLIGHT_AYAH = registered.registerOnce("highlight_ayah")
    val SETTING_KEY_AUTOPLAY = registered.registerOnce("autoplay")
    val SETTING_KEY_TAJWEED = registered.registerOnce("tajweed")
    val SETTING_KEY_WORD_MEANINGS = registered.registerOnce("word_meanings")
    val SETTING_KEY_SIMILAR_MARKS = registered.registerOnce("similar_marks")
    val SETTING_KEY_SIMILAR_COLOR_EASY_ONLY = registered.registerOnce("similar_color_easy_only")
    val SETTING_KEY_TAFSIR_SOURCE = registered.registerOnce("tafsir_source")
    val SETTING_KEY_HINT_MODE = registered.registerOnce("hint_mode")
    val SETTING_KEY_LESSON_AYAH_REPEATS = registered.registerOnce("lesson_ayah_repeats")
    val SETTING_KEY_LESSON_PASSAGE_REPEATS = registered.registerOnce("lesson_passage_repeats")
    val SETTING_KEY_LESSON_ECHO = registered.registerOnce("lesson_echo")
    val SETTING_KEY_LISTEN_ECHO = registered.registerOnce("listen_echo")
    val SETTING_KEY_THEME_FOLLOWS_SYSTEM = registered.registerOnce("theme_follows_system")
    val SETTING_KEY_RECITER = registered.registerOnce("reciter")
    val SETTING_KEY_REMINDER_OFF = registered.registerOnce("reminder_off")
    val SETTING_KEY_MUSHAF_ZOOM = registered.registerOnce("mushaf_zoom")
    val SETTING_KEY_MUSHAF_FOCUS = registered.registerOnce("mushaf_focus")
    val SETTING_KEY_MUSHAF_FONT = registered.registerOnce("mushaf_font")
    val SETTING_KEY_MUSHAF_FULL_WIDTH = registered.registerOnce("mushaf_full_width")
    val SETTING_KEY_TRANSLATION_TEXT_SIZE = registered.registerOnce("translation_text_size")
    val SETTING_KEY_FEED_SHOW_ARABIC = registered.registerOnce("feed_show_arabic")
    val SETTING_KEY_HIGHLIGHT_WORDS = registered.registerOnce("highlight_words")
    val SETTING_KEY_LESSON_READ_REPEATS = registered.registerOnce("lesson_read_repeats")
    val SETTING_KEY_LESSON_TRANSLATION = registered.registerOnce("lesson_translation")
    val SETTING_KEY_REMINDER_TIME = registered.registerOnce("reminder_time")
    val SETTING_KEY_REMINDER_DAYS = registered.registerOnce("reminder_days")
    val SETTING_KEY_HIJRI_OFFSET = registered.registerOnce("hijri_offset")
    val SETTING_KEY_UI_TEXT_STEP = registered.registerOnce("ui_text_step")
    val SETTING_KEY_READING_FONT_SIZE = registered.registerOnce("reading_font_size")

    // Words of the `setting_value` of `hint_mode`: the three levels a person can pick (`none` is above).
    val HINT_FIRST_WORD = registered.registerOnce("first_word")
    val HINT_FIRST_LETTERS = registered.registerOnce("first_letters")

    // Words of the `setting_value` of `tafsir_source`: the keys of `TafsirSource`.
    val TAFSIR_SAADI_RU = registered.registerOnce("saadi_ru")
    val TAFSIR_IBN_KATHIR_EN = registered.registerOnce("ibn_kathir_en")
    val TAFSIR_MUYASSAR_AR = registered.registerOnce("muyassar_ar")
    val TAFSIR_MOKHTASAR_RU = registered.registerOnce("mokhtasar_ru")
    val TAFSIR_MOKHTASAR_EN = registered.registerOnce("mokhtasar_en")
    val TAFSIR_MOKHTASAR_TR = registered.registerOnce("mokhtasar_tr")
    val TAFSIR_MOKHTASAR_UZ = registered.registerOnce("mokhtasar_uz")

    // Words of the ayah notifications: `action` of `ayah_notif_opened` and `answer` of `ayah_notif_offer`.
    val AYAH_NOTIF_TAP = registered.registerOnce("tap")
    val AYAH_NOTIF_READ = registered.registerOnce("read")
    val AYAH_NOTIF_SHARE = registered.registerOnce("share")
    val AYAH_NOTIF_SHOWN = registered.registerOnce("shown")

    // M4, "Similar places": `source` of `similar_study_opened`, `mode` of `similar_study_mode`, `kind` of the group, `action` of play and expand.
    val SIMILAR_SOURCE_JUZ_SHEET = registered.registerOnce("juz_sheet")
    val SIMILAR_SOURCE_SURAH_SHEET = registered.registerOnce("surah_sheet")
    val SIMILAR_SOURCE_READER_MENU = registered.registerOnce("reader_menu")
    val SIMILAR_MODE_INSIDE = registered.registerOnce("inside")
    val SIMILAR_MODE_WITH_QURAN = registered.registerOnce("with_quran")
    val SIMILAR_KIND_WORDS = registered.registerOnce("words")
    val SIMILAR_KIND_CONTINUATION = registered.registerOnce("continuation")
    val SIMILAR_KIND_BEGINNING = registered.registerOnce("beginning")
    val SIMILAR_KIND_REPEAT = registered.registerOnce("repeat")
    val SIMILAR_KIND_WHOLE_AYAH = registered.registerOnce("whole_ayah")
    val SIMILAR_ACTION_PLAY = registered.registerOnce("play")
    val SIMILAR_ACTION_STOP = registered.registerOnce("stop")
    val SIMILAR_ACTION_EXPAND = registered.registerOnce("expand")
    val SIMILAR_ACTION_COLLAPSE = registered.registerOnce("collapse")
    val SIMILAR_OPEN_FROM_GROUP = registered.registerOnce("group")
    val SIMILAR_OPEN_FROM_RULE = registered.registerOnce("rule")

    // M5: the values of `similar_marks` (`setting_changed`) and the `source` of `similar_color_open`.
    val SIMILAR_MARKS_OFF = registered.registerOnce("off")
    val SIMILAR_MARKS_MARKS = registered.registerOnce("marks")
    val SIMILAR_MARKS_COLOR = registered.registerOnce("color")
    val SIMILAR_COLOR_FROM_BADGE = registered.registerOnce("badge")
    val SIMILAR_COLOR_FROM_CHIP = registered.registerOnce("chip")
    val SIMILAR_COLOR_FROM_WORD = registered.registerOnce("word")
    val SIMILAR_COLOR_FROM_STRIP = registered.registerOnce("strip")
}

/**
 * The buckets of the numbers that go to analytics as strings (a number is never sent as it is). The values are not in
 * [AnalyticsValues]: `1-3` and `11+` are not snake_case, and they are produced here, so the test of this file is their list.
 */
object AnalyticsBuckets {
    /** Days with a lesson so far: `0`, `1-3`, `4-9`, `10-29`, `30+`. */
    fun lessonsDone(days: Int): String = when {
        days <= 0 -> "0"
        days <= 3 -> "1-3"
        days <= 9 -> "4-9"
        days <= 29 -> "10-29"
        else -> "30+"
    }

    /** The size of the translation text in sp (13..40, 18 is the default): `small` up to 16, `default` 17..20, `large` 21..28, `xlarge` above. */
    fun textSize(sp: Int): String = when {
        sp <= 16 -> AnalyticsValues.SIZE_SMALL
        sp <= 20 -> AnalyticsValues.SIZE_DEFAULT
        sp <= 28 -> AnalyticsValues.SIZE_LARGE
        else -> AnalyticsValues.SIZE_XLARGE
    }

    /** A count of things in 7 days (ayahs, meanings, lesson steps): `0`, `1-9`, `10-49`, `50-199`, `200+`. */
    fun count7d(count: Long): String = when {
        count <= 0 -> "0"
        count <= 9 -> "1-9"
        count <= 49 -> "10-49"
        count <= 199 -> "50-199"
        else -> "200+"
    }

    /** Seconds of listening in 7 days as minutes: `0` (under a minute), `1-9`, `10-29`, `30-119`, `120+`. */
    fun minutes7d(seconds: Long): String {
        val minutes = seconds / 60
        return when {
            minutes <= 0 -> "0"
            minutes <= 9 -> "1-9"
            minutes <= 29 -> "10-29"
            minutes <= 119 -> "30-119"
            else -> "120+"
        }
    }

    /** Days with any activity out of the last 28: `0`, `1-3`, `4-9`, `10-19`, `20+`. */
    fun activeDays(days: Int): String = when {
        days <= 0 -> "0"
        days <= 3 -> "1-3"
        days <= 9 -> "4-9"
        days <= 19 -> "10-19"
        else -> "20+"
    }

    /** The number of a part of a new passage: `1`..`5`, `6+` above. */
    fun lessonPart(part: Int): String = if (part > 5) "6+" else part.coerceAtLeast(1).toString()

    /** Ayahs marked as known in one go: `1`, `2-20`, `21-100`, `101-500`, `500+`. */
    fun knownAyahs(count: Int): String = when {
        count <= 1 -> "1"
        count <= 20 -> "2-20"
        count <= 100 -> "21-100"
        count <= 500 -> "101-500"
        else -> "500+"
    }

    /** The length of the manzil circle: `7` up to a week, `14` up to two weeks, `30` above. */
    fun circleDays(days: Int): String = when {
        days <= 7 -> "7"
        days <= 14 -> "14"
        else -> "30"
    }

    /** New ayahs a day: the number itself up to 10 (a small closed list), `11+` above. */
    fun perDay(count: Int): String = if (count > 10) "11+" else count.coerceAtLeast(1).toString()
}

/** The name of a screen class for `screen_view`: the screen name in PascalCase plus `Screen` (`tell_apart` gives `TellApartScreen`). */
fun analyticsScreenClass(screenName: String): String =
    screenName.split('_').filter { it.isNotEmpty() }.joinToString(separator = "") { part -> part.replaceFirstChar { it.uppercase() } } +
        "Screen"
