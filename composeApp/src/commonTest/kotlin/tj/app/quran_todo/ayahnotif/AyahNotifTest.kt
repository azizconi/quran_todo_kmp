package tj.app.quran_todo.ayahnotif

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore

class AyahNotifTest {
    /** Every place with a made-up text: the pool of a language where all places are usable. */
    private val fullPool = AyahNotifPicks.all.map { it to "text ${it.key}" }

    // 2026-11-30 is a Monday.
    private val monday = kotlinx.datetime.LocalDate(2026, 11, 30).toEpochDays()

    private fun planner(
        settings: AyahNotifSettings = AyahNotifSettings(enabled = true, frequency = AyahFrequency.DAILY),
        pool: List<Pair<AyahPick, String>> = fullPool,
        ramadan: (Int) -> Boolean = { false },
        seasonFriday: Boolean = false,
        minute: Int = AyahNotifSchedule.MORNING_MINUTE,
    ) = AyahNotifPlanner(AyahNotifPicker(pool, seed = 42L), settings, ramadan, seasonFriday) { minute }

    // -- the places ---------------------------------------------------------------------------------------------------------

    @Test
    fun everyPlaceExistsIsShortAndComesOnce() {
        val keys = AyahNotifPicks.all.map { it.key }
        assertEquals(keys.size, keys.toSet().size, "a place is listed twice: ${keys.groupBy { it }.filter { it.value.size > 1 }.keys}")
        AyahNotifPicks.all.forEach { pick ->
            assertTrue(pick.surah in 1..114, pick.key)
            assertTrue(pick.from >= 1 && pick.to <= QuranFacts.ayahCount(pick.surah), pick.key)
            assertTrue(pick.to - pick.from in 0..4, "too long: ${pick.reference}")
        }
        assertTrue(AyahNotifPicks.all.size in 150..220, "size ${AyahNotifPicks.all.size}")
        AyahTheme.entries.forEach { theme -> assertTrue(AyahNotifPicks.all.any { it.theme == theme }, theme.name) }
    }

    @Test
    fun theReferenceUsesAnEnDashForARange() {
        assertEquals("94:5–6", AyahNotifPicks.all.first { it.key == "94:5" }.reference)
        assertEquals("2:153", AyahNotifPicks.all.first { it.key == "2:153" }.reference)
    }

    // -- the text -----------------------------------------------------------------------------------------------------------

    @Test
    fun theTextOfARangeIsTheAyahsJoinedUnchanged() {
        val pick = AyahPick(94, 5, 6, AyahTheme.RELIEF)
        assertEquals("a  [x] b", AyahNotifContent.textOf(pick) { _, ayah -> if (ayah == 5) "a " else "[x] b" })
        assertNull(AyahNotifContent.textOf(pick) { _, ayah -> if (ayah == 5) "a" else "" })
    }

    @Test
    fun aTextWithAFootnoteMarkOrTooLongIsNotUsed() {
        assertTrue(AyahNotifContent.eligible("Поистине, за тягостью наступает облегчение."))
        assertFalse(AyahNotifContent.eligible("Аллах[1] Милостивый"))
        assertTrue(AyahNotifContent.eligible("[и] слова переводчика"), "a bracket that is not a number is plain text")
        assertFalse(AyahNotifContent.eligible("а".repeat(AyahNotifContent.MAX_CHARS + 1)))
        assertFalse(AyahNotifContent.eligible(null))
    }

    @Test
    fun theNoticeLinksToTheReaderAndNamesThePlace() {
        val pick = AyahPick(94, 5, 6, AyahTheme.RELIEF)
        val notice = AyahNotifContent.notice(pick, "text", "Аш-Шарх", AppLanguage.RU)
        assertEquals("Аш-Шарх · 94:5–6", notice.title)
        assertEquals("text", notice.body)
        assertEquals("quranhifz://reader/94/5?view=translation", notice.link)
        assertTrue(notice.shareText.startsWith("text\n— Аш-Шарх, 94:5–6\nПеревод смыслов: "), notice.shareText)
        assertTrue("…" !in notice.shareText)
    }

    // -- choosing -----------------------------------------------------------------------------------------------------------

    @Test
    fun aYearOfDailyNotificationsNeverRepeatsWithinSixtyDaysNorTheThemeInARow() {
        val planned = planner().plan(monday, 0, openedToday = false, history = emptyList(), horizonDays = 365, maxItems = 365)
        assertEquals(365, planned.size)
        planned.forEachIndexed { index, item ->
            val window = planned.subList(maxOf(0, index - 59), index)
            assertTrue(window.none { it.pick.key == item.pick.key }, "${item.pick.key} repeats on day ${item.epochDay - monday}")
            if (index > 0) assertNotEquals(planned[index - 1].pick.theme, item.pick.theme, "same theme twice in a row at $index")
        }
    }

    @Test
    fun theSmallestRealPoolStillDoesNotRepeat() {
        // About the size of the Uzbek pool: a hundred places.
        val pool = fullPool.filter { !it.first.theme.special }.take(95) + fullPool.filter { it.first.theme.special }.take(5)
        val planned = planner(pool = pool).plan(monday, 0, false, emptyList(), 200, 200)
        planned.forEachIndexed { index, item ->
            assertTrue(planned.subList(maxOf(0, index - 59), index).none { it.pick.key == item.pick.key }, item.pick.key)
        }
    }

    @Test
    fun specialThemesComeOnlyOnTheirDaysAndFirstThere() {
        val planned = planner().plan(monday, 0, false, emptyList(), 120, 120)
        planned.forEach { item ->
            val friday = AyahNotifSchedule.isFriday(item.epochDay)
            if (item.pick.theme == AyahTheme.FRIDAY) assertTrue(friday, "Friday ayah on ${item.epochDay}")
            assertNotEquals(AyahTheme.RAMADAN, item.pick.theme, "no Ramadan ayah outside Ramadan")
        }
        val fridays = planned.filter { AyahNotifSchedule.isFriday(it.epochDay) }
        assertEquals(AyahTheme.FRIDAY, fridays.first().pick.theme)
        // Twelve Friday places within 60 days: enough for every Friday of the window.
        assertTrue(fridays.take(8).all { it.pick.theme == AyahTheme.FRIDAY })
    }

    @Test
    fun ramadanDaysTakeRamadanAyahsWhileThereAreFreshOnesThenTheUsualThemes() {
        val planned = planner(ramadan = { true }).plan(monday, 0, false, emptyList(), 30, 30)
        val ramadanCount = AyahNotifPicks.all.count { it.theme == AyahTheme.RAMADAN }
        val nonFriday = planned.filter { !AyahNotifSchedule.isFriday(it.epochDay) }
        assertTrue(nonFriday.take(ramadanCount - 2).all { it.pick.theme == AyahTheme.RAMADAN || it.pick.theme == AyahTheme.FRIDAY })
        assertEquals(30, planned.size, "after the Ramadan places run out the usual themes go on")
        assertEquals(planned.size, planned.map { it.pick.key }.toSet().size)
    }

    @Test
    fun theOrderDependsOnTheSeed() {
        val a = AyahNotifPicker(fullPool, 1L).pick(monday, emptyList(), emptySet())
        val b = (2L..20L).map { AyahNotifPicker(fullPool, it).pick(monday, emptyList(), emptySet()) }
        assertTrue(b.any { it != a })
        assertEquals(a, AyahNotifPicker(fullPool, 1L).pick(monday, emptyList(), emptySet()))
    }

    // -- the days and the time ----------------------------------------------------------------------------------------------

    @Test
    fun threeTimesAWeekIsMondayWednesdayFriday() {
        val week = (monday until monday + 7).filter { AyahNotifSchedule.isDayOn(AyahFrequency.THREE_A_WEEK, it) }
        assertEquals(listOf(monday, monday + 2, monday + 4), week)
        assertEquals(7, (monday until monday + 7).count { AyahNotifSchedule.isDayOn(AyahFrequency.DAILY, it) })
    }

    @Test
    fun quietHoursAreTenAtNightToSixInTheMorning() {
        assertTrue(AyahNotifSchedule.isQuiet(22 * 60))
        assertTrue(AyahNotifSchedule.isQuiet(3 * 60))
        assertTrue(AyahNotifSchedule.isQuiet(5 * 60 + 59))
        assertFalse(AyahNotifSchedule.isQuiet(6 * 60))
        assertFalse(AyahNotifSchedule.isQuiet(21 * 60 + 59))
    }

    @Test
    fun theMorningFollowsFajrInsideSixToNine() {
        assertEquals(7 * 60 + 30, AyahNotifSchedule.minuteOfDay(AyahSlot.MORNING))
        assertEquals(6 * 60, AyahNotifSchedule.minuteOfDay(AyahSlot.MORNING, fajrMinute = 3 * 60))
        assertEquals(6 * 60 + 50, AyahNotifSchedule.minuteOfDay(AyahSlot.MORNING, fajrMinute = 6 * 60 + 20))
        assertEquals(9 * 60, AyahNotifSchedule.minuteOfDay(AyahSlot.MORNING, fajrMinute = 8 * 60 + 50))
        assertEquals(20 * 60 + 30, AyahNotifSchedule.minuteOfDay(AyahSlot.EVENING, fajrMinute = 5 * 60))
    }

    @Test
    fun theAyahMovesAnHourAwayFromTheLessonReminder() {
        assertEquals(19 * 60, AyahNotifSchedule.minuteOfDay(AyahSlot.EVENING, lessonReminderMinute = 20 * 60))
        assertEquals(20 * 60 + 30, AyahNotifSchedule.minuteOfDay(AyahSlot.EVENING, lessonReminderMinute = 18 * 60))
        // An hour earlier would be quiet (5:00 is before 6:00): an hour later.
        assertEquals(7 * 60, AyahNotifSchedule.minuteOfDay(AyahSlot.MORNING, fajrMinute = 4 * 60, lessonReminderMinute = 6 * 60))
    }

    @Test
    fun nothingTodayWhenTheAppWasOpenedOrTheTimeHasPassed() {
        val p = planner()
        assertEquals(monday + 1, p.plan(monday, 0, openedToday = true, history = emptyList(), horizonDays = 3, maxItems = 1).single().epochDay)
        assertEquals(monday + 1, p.plan(monday, 8 * 60, openedToday = false, history = emptyList(), horizonDays = 3, maxItems = 1).single().epochDay)
        assertEquals(monday, p.plan(monday, 7 * 60, openedToday = false, history = emptyList(), horizonDays = 3, maxItems = 1).single().epochDay)
    }

    @Test
    fun theSeasonalFridayNoticeTakesTheFriday() {
        val planned = planner(seasonFriday = true).plan(monday, 0, false, emptyList(), 14, 14)
        assertTrue(planned.none { AyahNotifSchedule.isFriday(it.epochDay) })
        assertEquals(12, planned.size)
    }

    @Test
    fun offOrAQuietMinutePlansNothing() {
        assertTrue(planner(settings = AyahNotifSettings(enabled = false)).plan(monday, 0, false, emptyList(), 30, 30).isEmpty())
        assertTrue(planner(minute = 23 * 60).plan(monday, 0, false, emptyList(), 30, 30).isEmpty())
    }

    @Test
    fun theIosWindowIsCappedAndNeverQuiet() {
        val planned = planner().plan(monday, 0, false, emptyList(), horizonDays = 28, maxItems = 20)
        assertEquals(20, planned.size)
        assertTrue(planned.none { AyahNotifSchedule.isQuiet(it.minuteOfDay) })
    }

    @Test
    fun aPlannedNotificationThatDidNotComeYetIsPlannedAgain() {
        val p = planner()
        val first = p.plan(monday, 0, false, emptyList(), 10, 10)
        val history = first.map { AyahShown(it.epochDay, it.minuteOfDay, it.pick.key, it.pick.theme) }
        // Two days later: the first two stay in the history, the rest is chosen again, the same way.
        val again = p.plan(monday + 2, 0, false, history, 8, 8)
        assertEquals(first.drop(2).map { it.pick.key }, again.map { it.pick.key })
        assertEquals(2, AyahNotifHistory.past(history, monday + 2, 0).size)
    }

    @Test
    fun theHistoryIsStoredAndReadBack() {
        val history = listOf(AyahShown(monday, 450, "94:5", AyahTheme.RELIEF), AyahShown(monday + 2, 1230, "18:10", AyahTheme.FRIDAY))
        assertEquals(history, AyahNotifHistory.decode(AyahNotifHistory.encode(history)))
        assertTrue(AyahNotifHistory.decode("broken,1:2").isEmpty())
        val long = (0 until 300).map { AyahShown(it, 0, "1:1", AyahTheme.MERCY) }
        assertEquals(AyahNotifHistory.KEEP, AyahNotifHistory.decode(AyahNotifHistory.encode(long)).size)
    }

    // -- settings and the offer ---------------------------------------------------------------------------------------------

    @Test
    fun thePrefsAreOnByDefaultAndKeepTheChoices() {
        val store = MemoryKeyValueStore()
        val prefs = AyahNotifPrefs(store)
        assertEquals(AyahNotifSettings(enabled = true), prefs.settings.value)
        prefs.setEnabled(false)
        assertEquals(false, AyahNotifPrefs(store).settings.value.enabled)
        prefs.setEnabled(true)
        prefs.setFrequency(AyahFrequency.DAILY)
        prefs.setSlot(AyahSlot.EVENING)
        assertEquals(AyahNotifSettings(true, AyahFrequency.DAILY, AyahSlot.EVENING), AyahNotifPrefs(store).settings.value)
        val seed = prefs.seed()
        assertEquals(seed, AyahNotifPrefs(store).seed())
        prefs.recordOpenDay(10)
        prefs.recordOpenDay(10)
        prefs.recordOpenDay(11)
        assertEquals(2, prefs.openDays)
    }

    @Test
    fun theOfferComesOnceToSomeoneWhoCameBack() {
        val off = AyahNotifSettings()
        val ru = AppLanguage.RU
        assertTrue(AyahNotifOffer.shouldOffer(off, false, 3, justFinished = true, onboardingDone = true, lessonReminderAskedToday = false, language = ru))
        assertFalse(AyahNotifOffer.shouldOffer(off, false, 2, true, true, false, ru))
        assertFalse(AyahNotifOffer.shouldOffer(off, true, 9, true, true, false, ru))
        assertFalse(AyahNotifOffer.shouldOffer(off, false, 9, false, true, false, ru))
        assertFalse(AyahNotifOffer.shouldOffer(off, false, 9, true, false, false, ru))
        assertFalse(AyahNotifOffer.shouldOffer(off, false, 9, true, true, true, ru))
        assertFalse(AyahNotifOffer.shouldOffer(AyahNotifSettings(enabled = true), false, 9, true, true, false, ru))
    }

    @Test
    fun theOfferIsOnlyInLanguagesWhoseTextsWereReadByANativeSpeaker() {
        assertEquals(setOf(AppLanguage.RU, AppLanguage.EN), AyahNotifOffer.NATIVE_REVIEWED)
        val off = AyahNotifSettings()
        AppLanguage.entries.forEach { language ->
            val expected = language in AyahNotifOffer.NATIVE_REVIEWED
            assertEquals(expected, AyahNotifOffer.shouldOffer(off, false, 9, true, true, false, language), language.name)
        }
    }

    @Test
    fun thePlacesThatTheTeacherRemovedAreGoneAndTheReplacementsAreThere() {
        val removed = listOf("2:216", "2:222", "4:104", "2:218", "18:58", "6:12", "73:4", "18:24", "65:7", "93:1", "2:156", "25:70", "41:35", "65:2")
        val keys = AyahNotifPicks.all.map { it.key }.toSet()
        removed.forEach { assertFalse(it in keys, "$it must not be a place any more") }
        assertTrue(AyahNotifPicks.all.none { it.surah == 93 && it.from < 3 })
        assertTrue(AyahNotifPicks.all.none { it.surah == 2 && it.from == 156 })
        val references = AyahNotifPicks.all.map { it.reference }.toSet()
        listOf("25:71", "41:34–35", "15:49–50", "65:3", "93:3–5", "2:155–157").forEach { assertTrue(it in references, it) }
        assertEquals(1, AyahNotifPicks.all.count { it.surah == 41 && it.from == 34 }, "41:34 is not kept twice")
        // The four on review stay until the teacher answers.
        listOf("3:186", "3:147", "2:250", "71:28").forEach { assertTrue(it in keys, it) }
        // No ayah is in two places.
        val covered = AyahNotifPicks.all.flatMap { pick -> pick.ayahs.map { pick.surah to it } }
        assertEquals(covered.size, covered.toSet().size, "an ayah is in two places")
    }

    @Test
    fun theMorningIsNeverBeforeFajrNorBeforeSix() {
        for (fajr in 0 until 24 * 60 step 5) {
            val minute = AyahNotifSchedule.minuteOfDay(AyahSlot.MORNING, fajrMinute = fajr)
            assertTrue(minute >= fajr, "fajr $fajr, got $minute")
            assertTrue(minute >= AyahNotifSchedule.QUIET_UNTIL, "fajr $fajr, got $minute")
            for (lesson in listOf(fajr + 20, fajr + 60, fajr + 90, fajr - 30)) {
                if (lesson !in 0 until 24 * 60) continue
                val moved = AyahNotifSchedule.minuteOfDay(AyahSlot.MORNING, fajrMinute = fajr, lessonReminderMinute = lesson)
                assertTrue(moved >= fajr, "fajr $fajr, lesson $lesson, got $moved")
            }
        }
        // Without a prayer city: the fixed 07:30, after 06:00.
        assertEquals(AyahNotifSchedule.MORNING_MINUTE, AyahNotifSchedule.minuteOfDay(AyahSlot.MORNING))
        // A later Fajr (northern winter) moves the ayah with it.
        assertEquals(7 * 60 + 40 + 30, AyahNotifSchedule.minuteOfDay(AyahSlot.MORNING, fajrMinute = 7 * 60 + 40))
    }

    @Test
    fun theLockScreenSettingIsOffByDefaultAndStored() {
        val store = MemoryKeyValueStore()
        val prefs = AyahNotifPrefs(store)
        assertFalse(prefs.settings.value.hideOnLockScreen)
        prefs.setHideOnLockScreen(true)
        assertTrue(AyahNotifPrefs(store).settings.value.hideOnLockScreen)
    }

    // -- the words ----------------------------------------------------------------------------------------------------------

    @Test
    fun everyLanguageHasEveryWordAndNoForbiddenOnes() {
        val forbidden = listOf("бесплатно", "без рекламы", "free", "no ads", "reklam", "bepul", "ройгон", "ücretsiz", "★", "⭐")
        AppLanguage.entries.forEach { language ->
            val copy = ayahNotifCopy(language)
            val words = listOf(
                copy.featureTitle, copy.channelName, copy.channelDescription, copy.readAction, copy.shareAction,
                copy.frequencyLabel, copy.threeAWeek, copy.daily, copy.timeLabel, copy.morning, copy.morningAfterFajr, copy.evening,
                copy.offerTitle, copy.offerBody, copy.offerYes, copy.offerNo, copy.sample, copy.blocked, copy.openSettings, copy.note,
                copy.shareSource("X"),
            )
            words.forEach { word ->
                assertTrue(word.isNotBlank(), language.name)
                forbidden.forEach { bad -> assertFalse(bad in word.lowercase(), "$language: «$word» has «$bad»") }
            }
            assertTrue(copy.shareSource("X").endsWith("X"))
            if (language != AppLanguage.EN) assertNotEquals(ayahNotifCopy(AppLanguage.EN).featureTitle, copy.featureTitle)
        }
    }
}
