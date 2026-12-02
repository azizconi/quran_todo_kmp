package tj.app.quran_todo.common.analytics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.today.TabId
import tj.app.quran_todo.ui.today.TodayCardId
import tj.app.quran_todo.ui.onboarding.FlowPosition
import tj.app.quran_todo.ui.onboarding.OnboardingStep
import tj.app.quran_todo.ui.quiz.QuizMode
import tj.app.quran_todo.ui.quiz.quizModeName
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.navigation.SettingsPageId
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.state.analyticsName

/** The names in [AnalyticsCatalog.kt][AnalyticsScreens] obey the Firebase rules, so a bad name fails here and not in production. */
class AnalyticsCatalogTest {
    private val snakeCase = Regex("^[a-z][a-z0-9_]*$")

    // Names Firebase reserves for its automatic events (screen_view is allowed: the app writes it itself).
    private val reservedEvents = setOf(
        "ad_activeview", "ad_click", "ad_exposure", "ad_impression", "ad_query", "ad_reward", "adunit_exposure", "app_background",
        "app_clear_data", "app_exception", "app_remove", "app_store_refund", "app_store_subscription_cancel",
        "app_store_subscription_convert", "app_store_subscription_renew", "app_update", "app_upgrade", "dynamic_link_app_open",
        "dynamic_link_first_open", "error", "first_open", "first_visit", "in_app_purchase", "notification_dismiss",
        "notification_foreground", "notification_open", "notification_receive", "os_update", "session_start", "session_start_with_rt",
        "user_engagement",
    )

    // Parameter names with a meaning of their own in GA4 (revenue, items, search ...) or that the gate strips as free text.
    private val reservedParams = setOf(
        "value", "currency", "items", "level", "score", "method", "content_type", "item_id", "search_term", "title", "text", "query",
        "price", "quantity", "transaction_id", "coupon", "affiliation",
    )

    private val reservedUserProps = setOf(
        "first_open_time", "first_open_after_install", "last_deep_link_referrer", "user_id", "first_visit_time", "ga_session_id",
    )

    private val reservedPrefixes = listOf("firebase_", "google_", "ga_")

    private fun assertNoDuplicates(kind: String, names: List<String>) {
        val duplicates = names.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        assertTrue(duplicates.isEmpty(), "$kind has duplicates: $duplicates")
    }

    private fun assertWellFormed(kind: String, names: List<String>, maxLength: Int) {
        for (name in names) {
            assertTrue(snakeCase.matches(name), "$kind '$name' is not snake_case")
            assertTrue(name.length <= maxLength, "$kind '$name' is longer than $maxLength characters")
            assertTrue(reservedPrefixes.none { name.startsWith(it) }, "$kind '$name' starts with a reserved prefix")
            // The gate cleans every name; a catalog name it would change is a name that never reaches Firebase as written.
            assertEquals(name, normalizeTelemetryName(name, fallback = "x", maxLength = maxLength), "$kind '$name' is changed by the gate")
        }
    }

    @Test
    fun screensAreWellFormedAndUnique() {
        assertNoDuplicates("screens", AnalyticsScreens.all)
        assertWellFormed("screen", AnalyticsScreens.all, MaxTelemetryNameLength)
    }

    @Test
    fun eventsAreWellFormedUniqueAndNotReserved() {
        val names = AnalyticsEvents.all.map { it.name }
        assertNoDuplicates("events", names)
        assertWellFormed("event", names, MaxTelemetryNameLength)
        assertTrue(names.none { it in reservedEvents }, "reserved event names: ${names.filter { it in reservedEvents }}")
    }

    @Test
    fun eventBudgetIsKept() {
        // Firebase allows 500 event names per app; the plan keeps the catalog far below it (about 70 after the clean-up).
        assertTrue(AnalyticsEvents.all.size <= 120, "too many events: ${AnalyticsEvents.all.size}")
        for (event in AnalyticsEvents.all) {
            assertTrue(event.params.size <= MaxTelemetryParams, "event '${event.name}' has ${event.params.size} parameters")
            assertNoDuplicates("parameters of '${event.name}'", event.params)
        }
    }

    @Test
    fun parametersAreWellFormedUniqueAndNotReserved() {
        val params = AnalyticsParams.all
        assertNoDuplicates("parameters", params)
        assertWellFormed("parameter", params, MaxTelemetryNameLength)
        assertTrue(params.none { it in reservedParams }, "reserved parameter names: ${params.filter { it in reservedParams }}")
        assertTrue(params.none { it in FreeTextTelemetryKeys }, "parameters that the gate strips as free text")
        // Firebase allows 25 parameters per event, and 25 event-scoped custom dimensions in a free GA4 property.
        assertTrue(params.size <= 75, "too many distinct parameters: ${params.size}")
    }

    @Test
    fun everyParameterOfAnEventIsInTheParameterList() {
        val known = AnalyticsParams.all.toSet()
        for (event in AnalyticsEvents.all) {
            for (param in event.params) assertTrue(param in known, "event '${event.name}' uses an unlisted parameter '$param'")
        }
    }

    @Test
    fun userPropertiesFitFirebaseLimits() {
        val props = AnalyticsUserProps.all
        assertNoDuplicates("user properties", props)
        assertWellFormed("user property", props, MaxUserPropertyNameLength)
        assertTrue(props.none { it in reservedUserProps }, "reserved user property names")
        assertTrue(props.size <= 25, "too many user properties: ${props.size}")
    }

    @Test
    fun valuesAreShortSnakeCaseAndUnique() {
        assertNoDuplicates("values", AnalyticsValues.all)
        // A user property value is at most 36 characters, a parameter value at most 100: the shorter limit holds for both.
        assertWellFormed("value", AnalyticsValues.all, MaxUserPropertyValueLength)
        assertTrue(AnalyticsValues.all.none { it.length > MaxTelemetryParamValueLength })
    }

    @Test
    fun noNameIsSharedBetweenKindsThatMustStayApart() {
        // A parameter named like an event, or a user property named like a parameter, would be confusing in the reports.
        val events = AnalyticsEvents.all.map { it.name }.toSet()
        assertTrue(AnalyticsParams.all.none { it in events })
        assertTrue(AnalyticsUserProps.all.none { it in events })
    }

    @Test
    fun everyOnboardingStepHasItsScreenInTheCatalog() {
        val positions = OnboardingStep.entries.map { FlowPosition(it) }
        assertEquals(6, positions.size)
        for (position in positions) {
            assertTrue(position.screenName in AnalyticsScreens.all, "'${position.screenName}' is not in the catalog")
        }
        assertEquals("onboarding_language", FlowPosition.First.screenName)
    }

    @Test
    fun theEditorsOfPhase4AreDeclaredWithClosedWords() {
        val events = AnalyticsEvents.all.associate { it.name to it.params }
        assertEquals(listOf("goals", "source"), events.getValue("goals_changed"))
        assertEquals(listOf("goal", "setting_value", "source"), events.getValue("goal_measure_set"))
        assertEquals(listOf("action", "card", "source"), events.getValue("today_card_edit"))
        assertEquals(listOf("setting_value"), events.getValue("today_edit_mode"))
        assertEquals(listOf("today_tab", "source"), events.getValue("today_tab_visibility"))
        // The first run says which goals were chosen and whether the Today tab is on.
        assertTrue("goals" in events.getValue("onboarding_completed"))
        assertTrue("today_tab" in events.getValue("onboarding_completed"))
        assertTrue(events.getValue("onboarding_completed").size <= MaxTelemetryParams)
        // The screens of the new steps and of "My surahs".
        for (screen in listOf("onboarding_goals", "onboarding_measures", "my_surahs")) assertTrue(screen in AnalyticsScreens.all, screen)
        // Every card of the Today library has its word, so `today_card_edit.card` is never an open list.
        for (card in TodayCardId.entries) assertTrue(card.key in AnalyticsValues.all, "card '${card.key}'")
        // Every set of goals is one of the closed words.
        val sets = listOf<Set<Goal>>(emptySet()) + Goal.entries.map { setOf(it) } +
            listOf(setOf(Goal.READ, Goal.MEANING), setOf(Goal.READ, Goal.MEMORIZE), setOf(Goal.MEANING, Goal.MEMORIZE), Goal.entries.toSet())
        val words = sets.map { Goal.analyticsValue(it) }
        assertEquals(words.size, words.toSet().size)
        assertTrue(words.all { it in AnalyticsValues.all })
        assertEquals("read_meaning_memorize", Goal.analyticsValue(Goal.entries.toSet()))
        assertTrue("shown" in AnalyticsValues.all && "hidden" in AnalyticsValues.all)
    }

    @Test
    fun theReadingModeStepIsMeasured() {
        val events = AnalyticsEvents.all.associate { it.name to it.params }
        assertEquals(listOf("mode"), events.getValue("reading_mode_shown"))
        assertTrue("reader" in events.getValue("onboarding_completed"))
        assertTrue(events.getValue("onboarding_completed").size <= MaxTelemetryParams)
        assertTrue("reader" in AnalyticsParams.all)
        assertTrue(AnalyticsValues.SOURCE_ONBOARDING in AnalyticsValues.all)
        assertEquals("onboarding", AnalyticsValues.SOURCE_ONBOARDING)
        // The `reader` parameter carries the same names as the `reader_mode` user property.
        assertEquals(setOf("book", "scroll"), ReaderLayout.entries.map { it.analyticsName }.toSet())
    }

    @Test
    fun readingAndAudioEventsAreDeclaredWithTheirParameters() {
        val events = AnalyticsEvents.all.associate { it.name to it.params }
        assertEquals(listOf("reading_mode", "duration_bucket", "ayahs_bucket", "played_audio", "duration_sec", "surah"), events.getValue("reader_closed"))
        assertEquals(listOf("action", "from"), events.getValue("ayah_action"))
        assertEquals(listOf("kind"), events.getValue("reader_goto"))
        assertEquals(listOf("source"), events.getValue("audio_play_started"))
        assertEquals(listOf("option", "setting_value"), events.getValue("audio_option_changed"))
        assertEquals(listOf("feature"), events.getValue("feature_used"))
        // The names the plan fixed (docs/redesign/ANALYTICS_SCREENS_PLAN.md, 3.5) and none that GA4 reserves or the gate strips.
        for (param in listOf("reading_mode", "duration_bucket", "ayahs_bucket", "played_audio", "option", "setting_value", "feature")) {
            assertTrue(param in AnalyticsParams.all, "'$param' is not registered")
            assertTrue(param !in reservedParams && param !in FreeTextTelemetryKeys)
        }
    }

    @Test
    fun readingAndAudioValuesAreClosedLists() {
        val known = AnalyticsValues.all.toSet()
        val lists = mapOf(
            "ayah actions" to listOf(
                "listen_from_here", "repeat", "check_from_here", "mark_known", "forget", "note_saved", "copy", "share", "tafsir", "similar", "report_translation",
            ),
            "places" to listOf("reader", "mushaf"),
            "audio sources" to listOf("reader", "mushaf", "lesson", "listen_old", "quran_tab", "khatm", "miniplayer"),
            "goto kinds" to listOf("surah", "ayah", "juz", "page"),
            "audio options" to listOf("repeat_mode", "repeat_count", "speed", "sleep_timer", "auto_advance", "pause", "echo"),
            "features" to listOf("word_meaning", "translation_search", "tajweed_open"),
            "buckets" to listOf("le1m", "le5m", "le15m", "gt15m", "le5", "le20", "le50", "gt50", "yes", "no"),
        )
        for ((name, values) in lists) {
            for (value in values) assertTrue(value in known, "$name: '$value' is not in the catalog")
        }
        // The reading mode of `reader_closed` is the one of the `reader_mode` user property.
        assertEquals("scroll", ReaderLayout.LIST.analyticsName)
        assertEquals("book", ReaderLayout.MUSHAF.analyticsName)
    }

    @Test
    fun tabNamesAreTheHistoricOnes() {
        // Renaming the tabs is the owner's open decision: the names stay as the old reports know them.
        assertEquals(listOf("today", "quran", "tab_settings"), TabId.entries.map { it.screenName })
        assertTrue(TabId.entries.all { it.screenName in AnalyticsScreens.all })
    }

    @Test
    fun readingModesHaveDistinctAnalyticNames() {
        assertEquals("scroll", ReaderLayout.LIST.analyticsName)
        assertEquals("book", ReaderLayout.MUSHAF.analyticsName)
        val names = ReaderLayout.entries.map { it.analyticsName }
        assertEquals(names.size, names.toSet().size)
        assertTrue(names.all { it in AnalyticsValues.all })
    }

    @Test
    fun screenClassIsPascalCaseNotCompose() {
        assertEquals("ReaderScreen", analyticsScreenClass("reader"))
        assertEquals("TellApartScreen", analyticsScreenClass("tell_apart"))
        assertEquals("OnboardingLanguageScreen", analyticsScreenClass("onboarding_language"))
        for (screen in AnalyticsScreens.all) {
            assertTrue(analyticsScreenClass(screen).length <= MaxTelemetryParamValueLength)
        }
    }

    @Test
    fun theFunnelEventsOfWaveC1AreDeclaredWithClosedParameters() {
        val events = AnalyticsEvents.all.associate { it.name to it.params }
        assertEquals(listOf("step", "phase"), events.getValue("lesson_abandoned"))
        assertEquals(listOf("state"), events.getValue("lesson_card_tap"))
        assertEquals(listOf("from"), events.getValue("check_started"))
        assertEquals(listOf("from"), events.getValue("check_abandoned"))
        assertEquals(listOf("scope", "per_day", "pace_mode", "is_new"), events.getValue("plan_saved"))
        assertEquals(emptyList(), events.getValue("plan_cleared"))
        assertEquals(listOf("mode"), events.getValue("quiz_started"))
        assertEquals(listOf("count_bucket"), events.getValue("drill_started"))
        assertEquals(listOf("mode"), events.getValue("khatm_created"))
        assertEquals(listOf("via"), events.getValue("khatm_progress_marked"))
        assertEquals(emptyList(), events.getValue("khatm_deleted"))
        // The old events keep their names and parameters, so the old reports still match.
        assertEquals(listOf("grade"), events.getValue("check_completed"))
        assertEquals(listOf("count_bucket"), events.getValue("drill_completed"))
        assertEquals(listOf("days"), events.getValue("plan_paused"))
        assertTrue("plan_resumed_early" in events)
    }

    @Test
    fun theUserPropertiesOfWaveC1AreDeclared() {
        for (name in listOf("lessons_done", "plan_state", "plan_pace")) assertTrue(name in AnalyticsUserProps.all, name)
    }

    @Test
    fun theValuesOfWaveC1AreInTheClosedLists() {
        val values = AnalyticsValues.all.toSet()
        val used = listOf(
            "new", "recent", "old", "before_recall", "recall", // lesson_abandoned.step (the blocks) and .phase
            "start", "continue", "done", "returning", "no_plan", "paused", "plan_finished", // lesson_card_tap.state
            "lesson", "reader", "mushaf", // check_started / check_abandoned .from
            "juz_30", "juz_29", "from_start", "custom", "per_day", "by_date", "yes", "no", // plan_saved
            "none", "active", // plan_state (paused and done are above)
            "check", "tell_apart", // quiz_started.mode
            "preset", "date", "ramadan_month", "portion", "up_to", // khatm
        )
        for (value in used) assertTrue(value in values, "'$value' is not in AnalyticsValues")
    }

    @Test
    fun theSheetsAndSettingsEventsOfWaveC3aAreDeclared() {
        val events = AnalyticsEvents.all.associate { it.name to it.params }
        assertEquals(listOf("sheet"), events.getValue("sheet_opened"))
        assertEquals(listOf("key", "setting_value"), events.getValue("setting_changed"))
        assertEquals(emptyList(), events.getValue("rate_app_tapped"))
        assertEquals(listOf("to"), events.getValue("analytics_consent_changed"))
        // `key` and `sheet` are not reserved by GA4 and not stripped by the gate as free text.
        for (param in listOf("key", "sheet", "setting_value")) {
            assertTrue(param in AnalyticsParams.all, "'$param' is not registered")
            assertTrue(param !in reservedParams && param !in FreeTextTelemetryKeys, "'$param' is reserved or stripped")
        }
        assertTrue("reciter" in AnalyticsUserProps.all)
    }

    @Test
    fun sheetNamesAreAClosedSnakeCaseList() {
        val sheets = listOf(
            AnalyticsValues.SHEET_SURAH_ACTIONS, AnalyticsValues.SHEET_AYAH_ACTIONS, AnalyticsValues.SHEET_GO_TO,
            AnalyticsValues.SHEET_APPEARANCE, AnalyticsValues.SHEET_TRANSLATION_PICKER, AnalyticsValues.SHEET_RECITER_PICKER,
            AnalyticsValues.SHEET_TAJWEED_LEGEND, AnalyticsValues.SHEET_SIMILAR, AnalyticsValues.SHEET_LISTEN_OLD,
            AnalyticsValues.SHEET_RECALL_HINT, AnalyticsValues.SHEET_RECALL_GRADE, AnalyticsValues.SHEET_LESSON_EXIT,
            AnalyticsValues.SHEET_REPORT, AnalyticsValues.SHEET_PAUSE_PLAN, AnalyticsValues.SHEET_ADD_SURAH,
            AnalyticsValues.SHEET_TARGET_DATE, AnalyticsValues.SHEET_TYPOGRAPHY,
            AnalyticsValues.SHEET_LANGUAGE, AnalyticsValues.SHEET_BACKUP, AnalyticsValues.SHEET_REMINDER_TIME,
        )
        assertEquals(20, sheets.size)
        assertNoDuplicates("sheets", sheets)
        assertWellFormed("sheet", sheets, MaxTelemetryParamValueLength)
        val known = AnalyticsValues.all.toSet()
        assertTrue(sheets.all { it in known })
    }

    @Test
    fun settingKeysAndTheirValuesAreClosedLists() {
        val keys = listOf(
            AnalyticsValues.SETTING_KEY_HAPTICS, AnalyticsValues.SETTING_KEY_REDUCE_MOTION, AnalyticsValues.SETTING_KEY_KEEP_SCREEN_ON,
            AnalyticsValues.SETTING_KEY_TRANSLATION, AnalyticsValues.SETTING_KEY_HIGHLIGHT_AYAH, AnalyticsValues.SETTING_KEY_AUTOPLAY,
            AnalyticsValues.SETTING_KEY_TAJWEED, AnalyticsValues.SETTING_KEY_WORD_MEANINGS, AnalyticsValues.SETTING_KEY_SIMILAR_MARKS,
            AnalyticsValues.SETTING_KEY_TAFSIR_SOURCE, AnalyticsValues.SETTING_KEY_HINT_MODE,
            AnalyticsValues.SETTING_KEY_LESSON_AYAH_REPEATS, AnalyticsValues.SETTING_KEY_LESSON_PASSAGE_REPEATS,
            AnalyticsValues.SETTING_KEY_LESSON_ECHO, AnalyticsValues.SETTING_KEY_LISTEN_ECHO,
            AnalyticsValues.SETTING_KEY_THEME_FOLLOWS_SYSTEM, AnalyticsValues.SETTING_KEY_RECITER, AnalyticsValues.SETTING_KEY_REMINDER_OFF,
        )
        assertEquals(18, keys.size)
        assertNoDuplicates("setting keys", keys)
        assertWellFormed("setting key", keys, MaxTelemetryParamValueLength)
        val known = AnalyticsValues.all.toSet()
        assertTrue(keys.all { it in known })
        // Every value that a setter can send is a word of the catalog or an id of a closed list, never longer than a user property value.
        for (tafsir in tj.app.quran_todo.common.tafsir.TafsirSource.entries) {
            assertTrue(tafsir.key in known, "tafsir source '${tafsir.key}' is not in the catalog")
        }
        for (reciter in tj.app.quran_todo.common.audio.Reciters.all) {
            assertTrue(snakeCase.matches(reciter.id) && reciter.id.length <= MaxUserPropertyValueLength, "reciter id '${reciter.id}'")
        }
        for (hint in tj.app.quran_todo.ui.state.HifzHintMode.Offered) {
            assertTrue(hint.analyticsName in known, "hint mode '${hint.analyticsName}' is not in the catalog")
        }
    }

    @Test
    fun quizModesHaveTheirNames() {
        assertEquals("check", quizModeName(QuizMode.Mixed))
        assertEquals("tell_apart", quizModeName(QuizMode.TellApart()))
    }

    @Test
    fun lessonsDoneBuckets() {
        assertEquals("0", AnalyticsBuckets.lessonsDone(0))
        assertEquals("0", AnalyticsBuckets.lessonsDone(-5))
        assertEquals("1-3", AnalyticsBuckets.lessonsDone(1))
        assertEquals("1-3", AnalyticsBuckets.lessonsDone(3))
        assertEquals("4-9", AnalyticsBuckets.lessonsDone(4))
        assertEquals("4-9", AnalyticsBuckets.lessonsDone(9))
        assertEquals("10-29", AnalyticsBuckets.lessonsDone(10))
        assertEquals("10-29", AnalyticsBuckets.lessonsDone(29))
        assertEquals("30+", AnalyticsBuckets.lessonsDone(30))
        assertEquals("30+", AnalyticsBuckets.lessonsDone(5_000))
    }

    @Test
    fun perDayBucketsStayInAShortClosedList() {
        assertEquals((1..10).map { it.toString() }, (1..10).map(AnalyticsBuckets::perDay))
        assertEquals("11+", AnalyticsBuckets.perDay(11))
        assertEquals("11+", AnalyticsBuckets.perDay(20))
        assertEquals("1", AnalyticsBuckets.perDay(0))
        // A user property value is at most 36 characters.
        assertTrue((0..100).all { AnalyticsBuckets.perDay(it).length <= MaxUserPropertyValueLength })
    }

    @Test
    fun everyDestHasASnakeCaseScreenNameInTheCatalog() {
        // The `when` behind `Dest.analyticsName` has no `else`, so a new Dest does not compile without a name; this lists today's ones.
        val dests = listOf<Dest>(
            Dest.Onboarding, Dest.Home, Dest.Reader(1), Dest.Mushaf(1), Dest.Lesson, Dest.Plan, Dest.Quiz, Dest.TellApart(),
            Dest.Memorize, Dest.Progress, Dest.MySurahs, Dest.MyGoals, Dest.Khatm(), Dest.Ramadan, Dest.RamadanNights,
            Dest.RamadanSummary, Dest.KhatmByPrayers, Dest.Feed(), Dest.Bookmarks, Dest.Notes, Dest.Settings,
            Dest.SettingsPage(SettingsPageId.Look), Dest.TextSize, Dest.Downloads, Dest.HardDrill, Dest.Privacy, Dest.Sources, Dest.Tafsir(1, 1),
            Dest.Wallpaper(1), Dest.Tarawih, Dest.Catalog,
        )
        assertEquals(31, dests.size)
        assertEquals(dests.map { it::class }.toSet(), destScreenNames.keys, "every Dest has exactly one screen name")
        val names = dests.map { it.analyticsName }
        for (name in names) {
            assertTrue(snakeCase.matches(name), "'$name' is not snake_case")
            assertTrue(name in AnalyticsScreens.all, "'$name' is not in AnalyticsScreens")
        }
        // The parameters of a route do not change its name.
        assertEquals(Dest.Reader(1).analyticsName, Dest.Reader(114, ayah = 3, hifz = true).analyticsName)
        // No two destinations share a name, so a report row is one screen.
        assertNoDuplicates("dest names", names)
        assertEquals("home", Dest.Home.analyticsName)
        assertEquals("progress", Dest.Progress.analyticsName)
        assertEquals("tell_apart", Dest.TellApart().analyticsName)
    }

    @Test
    fun theUsageSummaryPropertiesAreDeclaredWithinTheBudget() {
        val props = AnalyticsUserProps.all
        for (name in listOf(
            "primary_use", "goals", "first_tab", "today_visible", "text_size", "translation_origin", "audio_user",
            "reading_7d", "listening_7d", "meaning_7d", "memorising_7d", "active_days_28d",
        )) assertTrue(name in props, name)
        // GA4 (free) allows 25 user-scoped custom dimensions; the list is the one the owner registers.
        assertTrue(props.size <= 25, "${props.size} user properties")
        val known = AnalyticsValues.all.toSet()
        assertTrue(PrimaryUse.entries.all { it.analyticsName in known && snakeCase.matches(it.analyticsName) })
    }
}
