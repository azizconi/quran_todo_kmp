package tj.app.quran_todo.season

import kotlinx.datetime.LocalDate
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.prayer.PrayerName
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.hifz.model.ReviewGrade
import tj.app.quran_todo.hifz.model.ReviewKind
import tj.app.quran_todo.hifz.model.ReviewLogEntry
import tj.app.quran_todo.khatm.HijriConverter
import tj.app.quran_todo.khatm.HijriDate
import tj.app.quran_todo.khatm.KhatmPlan
import tj.app.quran_todo.khatm.KhatmProgress
import tj.app.quran_todo.khatm.KhatmState
import tj.app.quran_todo.ui.i18n.SeasonUiCopy
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A Hijri calendar without ICU for the tests: months of 30 (odd) and 29 (even) days, with 1 Ramadan 1448 on Monday 8 February 2027.
 * Close enough to Umm al-Qura to check the logic of the seasons.
 */
internal object SyntheticHijri : HijriConverter {
    val ramadanFirst: Int = LocalDate(2027, 2, 8).toEpochDays()

    private fun length(month: Int) = if (month % 2 == 1) 30 else 29

    /** The epoch day of the first of [month] of the year 1448 (months may run over 12 into the next year). */
    override fun toHijri(epochDay: Int): HijriDate {
        var year = 1448
        var month = 9
        var start = ramadanFirst
        while (epochDay < start) {
            month--
            if (month == 0) { month = 12; year-- }
            start -= length(month)
        }
        while (epochDay >= start + length(month)) {
            start += length(month)
            month++
            if (month == 13) { month = 1; year++ }
        }
        return HijriDate(year, month, epochDay - start + 1)
    }

    fun day(month: Int, day: Int, year: Int = 1448): Int {
        var found = ramadanFirst
        // Walk by days from 1 Ramadan 1448; the range covers two years either side.
        for (offset in -800..800) {
            val date = toHijri(ramadanFirst + offset)
            if (date.year == year && date.month == month && date.day == day) { found = ramadanFirst + offset; break }
        }
        return found
    }
}

class SeasonSourceTest {
    private val source = IslamicCalendar(SyntheticHijri)
    private val ramadan1 = SyntheticHijri.ramadanFirst

    @Test
    fun fakeCalendarPutsRamadanWhereExpected() {
        assertEquals(HijriDate(1448, 9, 1), SyntheticHijri.toHijri(ramadan1))
        assertEquals(HijriDate(1448, 8, 29), SyntheticHijri.toHijri(ramadan1 - 1))
        assertEquals(HijriDate(1448, 10, 1), SyntheticHijri.toHijri(ramadan1 + 30))
    }

    @Test
    fun ramadanDaysAndLastTenNights() {
        assertTrue(Season.Ramadan(1) in source.seasonsOn(ramadan1))
        assertTrue(Season.Ramadan(20) in source.seasonsOn(ramadan1 + 19))
        assertTrue(source.seasonsOn(ramadan1 + 19).none { it is Season.LastTenNights })
        assertTrue(Season.LastTenNights(21) in source.seasonsOn(ramadan1 + 20))
        assertTrue(Season.Ramadan(30) in source.seasonsOn(ramadan1 + 29))
    }

    @Test
    fun shaabanCountsDaysToRamadan() {
        assertTrue(Season.Shaaban(1) in source.seasonsOn(ramadan1 - 1))
        assertTrue(Season.Shaaban(7) in source.seasonsOn(ramadan1 - 7))
        assertTrue(Season.Shaaban(29) in source.seasonsOn(ramadan1 - 29))
    }

    @Test
    fun eidAndShawwal() {
        val eid = ramadan1 + 30
        assertTrue(Season.EidFitr in source.seasonsOn(eid))
        assertTrue(Season.Shawwal(1) in source.seasonsOn(eid))
        assertTrue(Season.EidFitr in source.seasonsOn(eid + 2))
        assertTrue(Season.EidFitr !in source.seasonsOn(eid + 3))
        assertTrue(Season.Shawwal(2) in source.seasonsOn(eid + 1))
    }

    @Test
    fun dhulHijjahArafahAndEidAdha() {
        val first = SyntheticHijri.day(12, 1)
        assertTrue(Season.DhulHijjahTen(1) in source.seasonsOn(first))
        assertTrue(Season.Arafah in source.seasonsOn(first + 8))
        assertTrue(Season.DhulHijjahTen(9) in source.seasonsOn(first + 8))
        assertTrue(Season.EidAdha in source.seasonsOn(first + 9))
        assertTrue(source.seasonsOn(first + 10).none { it is Season.DhulHijjahTen })
    }

    @Test
    fun newYearAndAshura() {
        val newYear = SyntheticHijri.day(1, 1, 1449)
        assertTrue(Season.HijriNewYear(1) in source.seasonsOn(newYear))
        assertTrue(Season.HijriNewYear(9) in source.seasonsOn(newYear + 8))
        assertTrue(source.seasonsOn(newYear + 9).none { it is Season.HijriNewYear })
        assertTrue(Season.Ashura in source.seasonsOn(newYear + 9))
        assertTrue(Season.Ashura !in source.seasonsOn(newYear + 10))
    }

    @Test
    fun fridayIsFridayAndEpochDayZeroIsThursday() {
        // 8 February 2027 is a Monday, so the 12th is a Friday.
        assertTrue(Season.Friday in source.seasonsOn(ramadan1 + 4))
        assertTrue(Season.Friday !in source.seasonsOn(ramadan1))
        assertFalse(source.isFriday(0))
        assertTrue(source.isFriday(LocalDate(2026, 11, 27).toEpochDays()))
    }

    @Test
    fun offerWindowRunsFromSevenDaysBeforeToThreeDaysAfterEid() {
        assertFalse(source.isRamadanOfferWindow(ramadan1 - 8))
        assertTrue(source.isRamadanOfferWindow(ramadan1 - 7))
        assertTrue(source.isRamadanOfferWindow(ramadan1))
        assertTrue(source.isRamadanOfferWindow(ramadan1 + 29))
        val eid = ramadan1 + 30
        assertTrue(source.isRamadanOfferWindow(eid))
        assertTrue(source.isRamadanOfferWindow(eid + 3))
        assertFalse(source.isRamadanOfferWindow(eid + 4))
        assertFalse(source.isRamadanOfferWindow(eid + 100))
    }

    @Test
    fun spansFindTheMonthBeforeDuringAndAfter() {
        val span = RamadanSpan(ramadan1, ramadan1 + 29)
        assertEquals(span, RamadanSpans.around(ramadan1 + 10, SyntheticHijri))
        assertEquals(span, RamadanSpans.around(ramadan1 - 7, SyntheticHijri))
        assertNull(RamadanSpans.around(ramadan1 - 8, SyntheticHijri))
        assertEquals(span, RamadanSpans.around(ramadan1 + 30 + 10, SyntheticHijri))
        assertNull(RamadanSpans.around(ramadan1 + 30 + 20, SyntheticHijri))
        assertEquals(30, span.length)
    }
}

class SeasonCardsTest {
    private val none = emptySet<String>()

    private fun pick(vararg seasons: Season, minute: Int = 600, khatm: Boolean = false, dismissed: Set<String> = none) =
        SeasonCards.pick(seasons.toList(), minute, khatm, dismissed)

    @Test
    fun ordinaryDayHasNoCardUntilEvening() {
        assertNull(pick())
        assertEquals(SeasonCardKind.NIGHT_MULK, pick(minute = SeasonCards.EVENING_MINUTE)?.kind)
        assertEquals(67, pick(minute = 20 * 60)?.surah)
    }

    @Test
    fun fridayOpensKahfAtOne() {
        val card = pick(Season.Friday)
        assertEquals(SeasonCardKind.FRIDAY_KAHF, card?.kind)
        assertEquals(SeasonActionKind.OPEN_READER, card?.action)
        assertEquals(18, card?.surah)
        assertEquals(1, card?.ayah)
    }

    @Test
    fun dismissedCardGivesWayToTheNextOneOfTheDay() {
        val seasons = arrayOf(Season.Friday)
        val evening = SeasonCards.EVENING_MINUTE
        assertEquals(SeasonCardKind.FRIDAY_KAHF, pick(*seasons, minute = evening)?.kind)
        assertEquals(SeasonCardKind.NIGHT_MULK, pick(*seasons, minute = evening, dismissed = setOf("friday_kahf"))?.kind)
        assertNull(pick(*seasons, minute = evening, dismissed = setOf("friday_kahf", "night_mulk")))
    }

    @Test
    fun ramadanBeatsFridayAndOpensTheHub() {
        val card = pick(Season.Friday, Season.Ramadan(5))
        assertEquals(SeasonCardKind.RAMADAN, card?.kind)
        assertEquals(SeasonActionKind.OPEN_RAMADAN, card?.action)
        assertEquals(5, card?.number)
    }

    @Test
    fun lastTenNightsStartAtSunsetOfTheTwentiethDay() {
        assertEquals(SeasonCardKind.RAMADAN, pick(Season.Ramadan(20), minute = 12 * 60)?.kind)
        val evening = pick(Season.Ramadan(20), minute = 19 * 60)
        assertEquals(SeasonCardKind.LAST_TEN, evening?.kind)
        assertEquals(21, evening?.number)
        assertEquals(SeasonCardKind.LAST_TEN, pick(Season.Ramadan(25), Season.LastTenNights(25), minute = 9 * 60)?.kind)
        assertEquals(30, pick(Season.Ramadan(30), minute = 22 * 60)?.number)
    }

    @Test
    fun greetingsBeatEverythingElse() {
        assertEquals(SeasonCardKind.EID_FITR, pick(Season.EidFitr, Season.Shawwal(1), Season.Friday)?.kind)
        assertEquals(SeasonActionKind.OPEN_SUMMARY, pick(Season.EidFitr)?.action)
        assertEquals(SeasonCardKind.ARAFAH, pick(Season.Arafah, Season.DhulHijjahTen(9))?.kind)
        assertEquals(SeasonCardKind.EID_ADHA, pick(Season.EidAdha, Season.DhulHijjahTen(10))?.kind)
    }

    @Test
    fun yearlyAndTenDayGoalsCreateAKhatmOnlyWithoutOne() {
        val newYear = pick(Season.HijriNewYear(1))
        assertEquals(SeasonCardKind.NEW_YEAR, newYear?.kind)
        assertEquals(SeasonActionKind.CREATE_KHATM, newYear?.action)
        assertEquals(354, newYear?.days)
        assertNull(pick(Season.HijriNewYear(1), khatm = true))
        assertEquals(SeasonCardKind.NEW_YEAR, pick(Season.HijriNewYear(5))?.kind)
        val ten = pick(Season.DhulHijjahTen(3))
        assertEquals(SeasonCardKind.DHUL_HIJJAH, ten?.kind)
        assertEquals(10, ten?.days)
        assertNull(pick(Season.DhulHijjahTen(3), khatm = true))
    }

    @Test
    fun shaabanReviewsAndTheLastWeekPointsToRamadan() {
        assertEquals(SeasonCardKind.SHAABAN, pick(Season.Shaaban(20))?.kind)
        assertEquals(SeasonActionKind.OPEN_LESSON, pick(Season.Shaaban(20))?.action)
        assertEquals(SeasonCardKind.RAMADAN_SOON, pick(Season.Shaaban(7))?.kind)
        assertEquals(SeasonCardKind.SHAABAN, pick(Season.Shaaban(7), dismissed = setOf("ramadan_soon"))?.kind)
    }

    @Test
    fun shawwalKeepsTheHabitAndAshuraOpensTheLesson() {
        assertEquals(SeasonCardKind.SHAWWAL, pick(Season.Shawwal(5))?.kind)
        assertEquals(SeasonActionKind.OPEN_LESSON, pick(Season.Ashura)?.action)
    }
}

class OfferingChoiceTest {
    @Test
    fun ramadanOfferingInsideTheWindow() {
        assertEquals("ramadan", OfferingChoice.choose(true, listOf("default", "ramadan"), "default"))
        assertEquals("ramadan", OfferingChoice.choose(true, listOf("default", "ramadan"), "ramadan"))
    }

    @Test
    fun windowWithoutARamadanOfferingFallsBackToCurrentOrDefault() {
        assertEquals("promo", OfferingChoice.choose(true, listOf("default", "promo"), "promo"))
        assertEquals("default", OfferingChoice.choose(true, listOf("default"), null))
    }

    @Test
    fun outsideTheWindowTheRamadanOfferingIsNotOfferedEvenWhenCurrent() {
        assertEquals("default", OfferingChoice.choose(false, listOf("default", "ramadan"), "ramadan"))
        assertEquals("default", OfferingChoice.choose(false, listOf("ramadan", "default"), null))
        assertEquals("promo", OfferingChoice.choose(false, listOf("default", "promo"), "promo"))
    }

    @Test
    fun noOfferingsGivesNull() {
        assertNull(OfferingChoice.choose(true, emptyList(), null))
        assertNull(OfferingChoice.choose(false, listOf("ramadan"), "ramadan"))
        assertEquals("other", OfferingChoice.choose(false, listOf("ramadan", "other"), null))
    }
}

class SeasonNotificationsTest {
    private val source = IslamicCalendar(SyntheticHijri)
    private val ramadan1 = SyntheticHijri.ramadanFirst

    private fun plan(enabled: Set<SeasonNotifyKind>, from: Int = ramadan1 - 10, days: Int = 60) =
        SeasonNotifications.plan(from, days, enabled, source)

    @Test
    fun nothingIsPlannedWhenEverythingIsOff() {
        assertTrue(plan(emptySet()).isEmpty())
    }

    @Test
    fun ramadanDefaultCoversTheEveTheDaysTheOddNightsAndEid() {
        val notices = plan(setOf(SeasonNotifyKind.RAMADAN))
        assertEquals(SeasonNoticeTopic.RAMADAN_EVE, notices.first().topic)
        assertEquals(ramadan1 - 1, notices.first().epochDay)
        val odd = notices.filter { it.topic == SeasonNoticeTopic.ODD_NIGHT }
        assertEquals(listOf(21, 23, 25, 27, 29), odd.map { it.number })
        // The night 21 begins in the evening of the 20th day.
        assertEquals(ramadan1 + 19, odd.first().epochDay)
        assertTrue(odd.all { it.minuteOfDay == SeasonNotifications.LATE_EVENING && it.link == SeasonLink.NIGHTS })
        // Days of Ramadan without an odd night: 30 days minus the 5 odd-night evenings.
        assertEquals(25, notices.count { it.topic == SeasonNoticeTopic.RAMADAN_DAY })
        assertEquals(1, notices.count { it.topic == SeasonNoticeTopic.EID_FITR })
        assertEquals(ramadan1 + 30, notices.first { it.topic == SeasonNoticeTopic.EID_FITR }.epochDay)
        assertTrue(notices.none { it.kind != SeasonNotifyKind.RAMADAN })
    }

    @Test
    fun allAreOnByDefault() {
        val store = MemoryKeyValueStore()
        val prefs = SeasonPrefs(store)
        assertEquals(SeasonNotifyKind.entries.toSet(), prefs.notify.value)
        prefs.setNotify(SeasonNotifyKind.FRIDAY, false)
        prefs.setNotify(SeasonNotifyKind.RAMADAN, false)
        assertEquals(SeasonNotifyKind.entries.toSet() - SeasonNotifyKind.FRIDAY - SeasonNotifyKind.RAMADAN, SeasonPrefs(store).notify.value)
    }

    @Test
    fun othersPlanOnlyWhenSwitchedOn() {
        val fridays = plan(setOf(SeasonNotifyKind.FRIDAY), days = 14)
        assertEquals(2, fridays.size)
        assertTrue(fridays.all { it.topic == SeasonNoticeTopic.FRIDAY_KAHF && it.link == SeasonLink.SEASON })

        val shaaban = plan(setOf(SeasonNotifyKind.SHAABAN), from = ramadan1 - 20, days = 20)
        assertEquals(listOf(ramadan1 - 7), shaaban.map { it.epochDay })

        val dhul = SyntheticHijri.day(12, 1)
        val hijjah = SeasonNotifications.plan(dhul - 2, 14, setOf(SeasonNotifyKind.DHUL_HIJJAH), source)
        assertEquals(listOf(SeasonNoticeTopic.DHUL_HIJJAH, SeasonNoticeTopic.ARAFAH), hijjah.map { it.topic })

        val newYear = SyntheticHijri.day(1, 1, 1449)
        val muharram = SeasonNotifications.plan(newYear - 1, 12, setOf(SeasonNotifyKind.MUHARRAM), source)
        assertEquals(listOf(SeasonNoticeTopic.NEW_YEAR, SeasonNoticeTopic.ASHURA), muharram.map { it.topic })
    }

    @Test
    fun idsAreUniquePerNotice() {
        val notices = plan(SeasonNotifyKind.entries.toSet(), days = 400)
        assertEquals(notices.size, notices.map { it.id }.toSet().size)
    }
}

class LastTenNightsTest {
    @Test
    fun tenPacksOfThreeItemsInsideTheSurahs() {
        assertEquals((21..30).toList(), LastTenNights.packs.map { it.night })
        for (pack in LastTenNights.packs) {
            assertEquals(3, pack.items.size, "night ${pack.night}")
            assertEquals(NightItemKind.READ, pack.items.first().kind)
            assertTrue(pack.items.drop(1).all { it.kind == NightItemKind.DUA })
            for (item in pack.items) {
                val ayahs = QuranFacts.ayahCount(item.surah)
                assertTrue(item.surah in 1..114, "night ${pack.night}")
                assertTrue(item.startAyah in 1..item.endAyah && item.endAyah <= ayahs, "night ${pack.night}: ${item.surah}:${item.startAyah}-${item.endAyah}")
            }
        }
        assertEquals(listOf(21, 23, 25, 27, 29), LastTenNights.packs.filter { it.isOdd }.map { it.night })
    }

    @Test
    fun currentNightFollowsTheSunset() {
        assertNull(LastTenNights.currentNight(19, 20 * 60))
        assertEquals(21, LastTenNights.currentNight(20, 20 * 60))
        assertNull(LastTenNights.currentNight(20, 10 * 60))
        assertEquals(21, LastTenNights.currentNight(21, 10 * 60))
        assertEquals(30, LastTenNights.currentNight(30, 22 * 60))
    }
}

class SeasonPrefsTest {
    @Test
    fun dismissIsForTheDayOnly() {
        val prefs = SeasonPrefs(MemoryKeyValueStore())
        prefs.dismiss(100, "friday_kahf")
        prefs.dismiss(100, "night_mulk")
        assertEquals(setOf("friday_kahf", "night_mulk"), prefs.dismissedOn(100))
        assertTrue(prefs.dismissedOn(101).isEmpty())
        prefs.dismiss(101, "ramadan")
        assertEquals(setOf("ramadan"), prefs.dismissedOn(101))
    }

    @Test
    fun nightsAreKeptPerRamadan() {
        val store = MemoryKeyValueStore()
        val prefs = SeasonPrefs(store)
        prefs.toggleNight(500, 23)
        prefs.toggleNight(500, 25)
        prefs.toggleNight(500, 23)
        assertEquals(setOf(25), SeasonPrefs(store).nightsDone(500))
        assertTrue(SeasonPrefs(store).nightsDone(900).isEmpty())
    }

    @Test
    fun cityPrayersAndCaptionSurviveRestart() {
        val store = MemoryKeyValueStore()
        val prefs = SeasonPrefs(store)
        assertFalse(prefs.summaryCaption.value)
        assertEquals(5, prefs.prayers.value.size)
        prefs.setCity("dushanbe")
        prefs.setPrayers(listOf(PrayerName.MAGHRIB, PrayerName.FAJR))
        prefs.setSummaryCaption(true)
        val again = SeasonPrefs(store)
        assertEquals("dushanbe", again.cityId.value)
        assertEquals(listOf(PrayerName.FAJR, PrayerName.MAGHRIB), again.prayers.value)
        assertTrue(again.summaryCaption.value)
        again.setPrayers(emptyList())
        assertEquals(5, again.prayers.value.size)
    }
}

class RamadanSummaryTest {
    private val span = RamadanSpan(1000, 1029)

    private fun entry(day: Int, kind: ReviewKind, from: Int = 1, to: Int = 5) =
        ReviewLogEntry(0, null, 1, from, to, kind, ReviewGrade.GOOD, day, 0L)

    @Test
    fun countsOnlyTheMonthAndOnlyStudy() {
        val log = listOf(
            entry(999, ReviewKind.NEW),
            entry(1001, ReviewKind.NEW, 1, 5),
            entry(1001, ReviewKind.OLD),
            entry(1002, ReviewKind.LISTEN),
            entry(1003, ReviewKind.NEW, 6, 7),
            entry(1030, ReviewKind.NEW),
        )
        val summary = RamadanSummaries.build(span, null, log)
        assertEquals(2, summary.lessonDays)
        assertEquals(7, summary.newAyahs)
        assertEquals(0, summary.pagesRead)
        assertFalse(summary.isEmpty)
        assertTrue(RamadanSummaries.build(span, null, emptyList()).isEmpty)
    }

    @Test
    fun khatmOfTheMonthCounts() {
        val state = KhatmState(KhatmPlan(998, 1029), KhatmProgress(lastPage = 604, readDays = setOf(998, 1000, 1001)))
        val summary = RamadanSummaries.build(span, state, emptyList())
        assertEquals(604, summary.pagesRead)
        assertTrue(summary.khatmComplete)
        assertEquals(2, summary.readDays)
        val old = KhatmState(KhatmPlan(500, 600), KhatmProgress(lastPage = 300))
        assertEquals(0, RamadanSummaries.build(span, old, emptyList()).pagesRead)
    }
}

class PrayersPlansTest {
    private val dushanbe = assertNotNull(PrayerCities.byId("dushanbe"))
    private val day = LocalDate(2027, 2, 12).toEpochDays()

    /** 2027-02-12 at [hour]:00 in Dushanbe (UTC+5). */
    private fun millis(date: Int, hour: Int): Long = (date * 86_400L + hour * 3_600L - 5 * 3_600L) * 1000L

    @Test
    fun slotsOfTodayHoldTheRemainingPagesEvenly() {
        val end = day + 19
        val plan = assertNotNull(PrayersPlans.build(dushanbe, day, millis(day, 3), end, pagesRead = 0))
        assertFalse(plan.isTomorrow)
        assertEquals(5, plan.slots.size)
        assertEquals(1, plan.slots.first().startPage)
        assertEquals(20, plan.daysLeft)
        assertEquals(604, plan.pagesLeft)
        // 604 pages over 100 slots: 6 each with 4 left over.
        assertEquals(7, plan.pagesPerSlot)
        for (pair in plan.slots.zipWithNext()) assertEquals(pair.first.endPage + 1, pair.second.startPage)
        assertTrue(plan.slots.map { it.minuteOfDay }.zipWithNext().all { it.first < it.second })
    }

    @Test
    fun missedPrayersAreNotADebt() {
        val end = day + 19
        val morning = assertNotNull(PrayersPlans.build(dushanbe, day, millis(day, 3), end, 0))
        // After Maghrib only Isha is left today; the pages left are spread again over what is ahead.
        val evening = assertNotNull(PrayersPlans.build(dushanbe, day, millis(day, 18) + 30 * 60_000L, end, 0))
        assertTrue(evening.slots.size < morning.slots.size)
        assertEquals(PrayerName.ISHA, evening.next?.prayer)
        assertEquals(604, evening.pagesLeft)
        assertTrue(evening.pagesPerSlot >= morning.pagesPerSlot)
    }

    @Test
    fun afterIshaThePlanLooksAtTomorrow() {
        val plan = assertNotNull(PrayersPlans.build(dushanbe, day, millis(day, 23), day + 19, 100))
        assertTrue(plan.isTomorrow)
        assertEquals(day + 1, plan.dayEpochDay)
        assertEquals(PrayerName.FAJR, plan.next?.prayer)
        assertEquals(101, plan.next?.startPage)
        assertEquals(504, plan.pagesLeft)
    }

    @Test
    fun chosenPrayersOnlyAndFinishedMushaf() {
        val plan = assertNotNull(PrayersPlans.build(dushanbe, day, millis(day, 3), day + 9, 0, listOf(PrayerName.FAJR, PrayerName.MAGHRIB)))
        assertEquals(listOf(PrayerName.FAJR, PrayerName.MAGHRIB), plan.slots.map { it.prayer })
        assertNull(PrayersPlans.build(dushanbe, day, millis(day, 3), day + 9, 604))
    }

    @Test
    fun everyCityHasATimeZoneAndCoordinates() {
        for (city in PrayerCities.all) {
            val plan = PrayersPlans.build(city, day, millis(day, 3), day + 9, 0)
            assertNotNull(plan, city.id)
            assertTrue(plan.slots.isNotEmpty(), city.id)
        }
        assertEquals(PrayerCities.all.size, PrayerCities.all.map { it.id }.toSet().size)
    }
}

class SeasonUiCopyTest {
    @Test
    fun everyTextExistsInEveryLanguage() {
        for (language in AppLanguage.entries) {
            val copy = SeasonUiCopy(language)
            val texts = mutableListOf(copy.dismiss, copy.hubTitle, copy.hubDay(3), copy.hubBefore(2), copy.hubAfter, copy.nightsRow, copy.prayersRow,
                copy.summaryRow, copy.settingsTitle, copy.channelName, copy.channelDescription, copy.cityHint, copy.perPrayer(5),
                copy.pagesLeft(300, 10), copy.captionToggle, copy.shareText(RamadanSummary(10, false, 2, 3, 4), true))
            SeasonCardKind.entries.forEach { kind ->
                val card = SeasonCard(kind, number = 5)
                texts += copy.cardTitle(card)
                texts += copy.cardBody(card)
            }
            SeasonNoticeTopic.entries.forEach { texts += copy.noticeTitle(it, 21); texts += copy.noticeBody(it, 21) }
            SeasonNotifyKind.entries.forEach { texts += copy.notifyLabel(it) }
            PrayerName.entries.forEach { texts += copy.prayerName(it) }
            texts.forEach { text ->
                assertTrue(text.isNotBlank(), "$language: blank text")
                assertFalse(text.contains("{"), "$language: placeholder left in «$text»")
            }
        }
    }

    @Test
    fun noTextPromisesFreeOrAdFree() {
        val banned = listOf("бесплатно", "без рекламы", "free", "no ads")
        for (language in AppLanguage.entries) {
            val copy = SeasonUiCopy(language)
            val all = SeasonCardKind.entries.map { copy.cardBody(SeasonCard(it, number = 3)) } +
                SeasonNoticeTopic.entries.map { copy.noticeBody(it, 3) } + copy.summaryEmpty + copy.needPlus
            for (text in all) banned.forEach { assertFalse(text.lowercase().contains(it), "$language: «$text»") }
        }
    }

    @Test
    fun nightsNumberIsInTheTexts() {
        val copy = SeasonUiCopy(AppLanguage.EN)
        assertTrue(copy.cardBody(SeasonCard(SeasonCardKind.LAST_TEN, number = 27)).contains("27"))
        assertEquals("Night 25", copy.noticeTitle(SeasonNoticeTopic.ODD_NIGHT, 25))
    }
}
