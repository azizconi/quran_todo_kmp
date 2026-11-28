package tj.app.quran_todo.ui.i18n

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.khatm.HijriDate
import tj.app.quran_todo.ui.today.Goal
import tj.app.quran_todo.ui.today.GoalRingUi
import tj.app.quran_todo.ui.today.HorizonPhase
import tj.app.quran_todo.ui.today.RingState
import tj.app.quran_todo.ui.today.TodayCardId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class TodayCopyTest {
    /** Every string of the copy in [language], by name. */
    private fun all(language: AppLanguage): Map<String, String> {
        val c = todayCopy(language)
        val out = linkedMapOf<String, String>()
        out["title"] = c.title
        out["continueFresh"] = c.continueFresh
        out["pausedWord"] = c.pausedWord
        out["makePlan"] = c.makePlan
        out["doneWord"] = c.doneWord
        out["allDoneLine"] = c.allDoneLine
        out["welcomeBack"] = c.welcomeBack
        out["welcomeBackBody"] = c.welcomeBackBody
        out["stripHint"] = c.stripHint
        out["edit"] = c.edit
        out["done"] = c.done
        out["editScreen"] = c.editScreen
        out["addCard"] = c.addCard
        out["removeCard"] = c.removeCard
        out["move"] = c.move
        out["moveUp"] = c.moveUp
        out["moveDown"] = c.moveDown
        out["moveFirst"] = c.moveFirst
        out["showTabToggle"] = c.showTabToggle
        out["addSheetEmpty"] = c.addSheetEmpty
        out["addGroupAny"] = c.addGroupAny
        out["addSheetGoalsLink"] = c.addSheetGoalsLink
        out["emptyTitle"] = c.emptyTitle
        out["emptyBody"] = c.emptyBody
        out["emptyHide"] = c.emptyHide
        out["tipText"] = c.tipText
        out["tipClose"] = c.tipClose
        out["myGoalsTitle"] = c.myGoalsTitle
        out["myGoalsScreenTitle"] = c.myGoalsScreenTitle
        out["changePlan"] = c.changePlan
        out["goalsFooter"] = c.goalsFooter
        out["tabsSection"] = c.tabsSection
        out["firstTab"] = c.firstTab
        out["tabsHint"] = c.tabsHint
        out["memorizeTitle"] = c.memorizeTitle
        out["quranStripLessonDone"] = c.quranStripLessonDone
        out["whatsNewTabsLine"] = c.whatsNewTabsLine
        out["lessonCardTitle"] = c.lessonCardTitle
        out["tabsPreviewCaption"] = c.tabsPreviewCaption
        out["goalsRowSummary"] = c.goalsRowSummary("A, B", todayFirst = true, todayVisible = true) + c.goalsRowSummary("A", false, false)
        out["meaningProgress"] = c.meaningProgress(3, 5)
        for (weekday in 0..6) out["weekday$weekday"] = c.weekdayName(weekday)
        for (month in 1..12) out["month$month"] = c.hijriMonthName(month)
        out["dateLine"] = c.dateLine(4, HijriDate(1448, 6, 7))
        for (phase in HorizonPhase.entries) out["horizon.$phase"] = c.horizonDescription(phase)
        for (card in TodayCardId.entries) {
            out["card.$card"] = c.cardTitle(card)
            out["hint.$card"] = c.cardHint(card)
            out["remove.$card"] = c.removeCardDescription(c.cardTitle(card))
        }
        for (goal in Goal.entries) {
            out["goal.$goal"] = c.goalName(goal)
            out["ring.$goal"] = c.ringName(goal)
            for (state in RingState.entries) {
                val ring = GoalRingUi(goal, fraction = 0.5f, current = 1, target = 2, state = state, minutesLeft = 4)
                out["ringValue.$goal.$state"] = c.ringValue(ring)
                out["ringDescription.$goal.$state"] = c.ringDescription(ring)
            }
        }
        for (n in listOf(1, 2, 5, 11, 21, 25)) {
            out["pagesPerDay.$n"] = c.pagesPerDay(n)
            out["ayahsPerDay.$n"] = c.ayahsPerDay(n)
            out["meaningToday.$n"] = c.meaningToday(n)
            out["lessonMinutes.$n"] = c.lessonMinutes(n)
            out["minutesShort.$n"] = c.minutesShort(n)
            out["quranStripLesson.$n"] = c.quranStripLesson(n)
        }
        out["quranStripLesson.0"] = c.quranStripLesson(0)
        return out
    }

    @Test
    fun everyStringIsFilledInAllFiveLanguages() {
        for (language in AppLanguage.entries) {
            for ((name, text) in all(language)) {
                assertTrue(text.isNotBlank(), "$language: $name is blank")
                assertTrue('{' !in text && '}' !in text, "$language: $name has an unfilled placeholder: $text")
            }
        }
    }

    @Test
    fun noLanguageFallsBackToAnother() {
        val ru = all(AppLanguage.RU)
        for (language in AppLanguage.entries - AppLanguage.RU) {
            val other = all(language)
            // the long texts differ between languages (short words and numbers may coincide)
            for (name in listOf("title", "allDoneLine", "tipText", "emptyBody", "goalsFooter", "whatsNewTabsLine", "edit", "addCard")) {
                assertNotEquals(ru.getValue(name), other.getValue(name), "$language: $name equals the Russian one")
            }
        }
    }

    @Test
    fun theRequiredRussianTextsAreExact() {
        val ru = todayCopy(AppLanguage.RU)
        assertEquals("Сегодня", ru.title)
        assertEquals("На сегодня всё — да благословит Аллах ваш труд", ru.allDoneLine)
        assertEquals("С возвращением", ru.welcomeBack)
        assertEquals("Скрыть вкладку «Сегодня»?", ru.emptyTitle)
        assertEquals("Приложение будет открываться на «Коране»", ru.emptyBody)
        assertEquals("Показывать вкладку «Сегодня»", ru.showTabToggle)
        assertEquals("Пятница · 7 джумада-ль-ахира", ru.dateLine(4, HijriDate(1448, 6, 7)))
        assertEquals("Это ваш экран. Уберите лишнее или скройте вкладку", ru.tipText)
    }

    @Test
    fun russianPluralsAgree() {
        val ru = todayCopy(AppLanguage.RU)
        assertEquals("1 страница в день", ru.pagesPerDay(1))
        assertEquals("2 страницы в день", ru.pagesPerDay(2))
        assertEquals("5 страниц в день", ru.pagesPerDay(5))
        assertEquals("11 страниц в день", ru.pagesPerDay(11))
        assertEquals("21 страница в день", ru.pagesPerDay(21))
        assertEquals("1 аят со смыслом в день", ru.ayahsPerDay(1))
        assertEquals("3 аята со смыслом в день", ru.ayahsPerDay(3))
        assertEquals("5 аятов на сегодня", ru.meaningToday(5))
        assertEquals("Урок ≈6 мин", ru.lessonMinutes(6))
    }

    @Test
    fun ringValuesReadAsTheStripShowsThem() {
        val ru = todayCopy(AppLanguage.RU)
        val reading = GoalRingUi(Goal.READ, 0.5f, current = 1, target = 2, state = RingState.ACTIVE)
        assertEquals("1 из 2 стр.", ru.ringValue(reading))
        assertEquals("✓", ru.ringValue(reading.copy(state = RingState.DONE)))
        assertEquals("пауза", ru.ringValue(reading.copy(goal = Goal.MEMORIZE, state = RingState.PAUSED)))
        assertEquals("Составить план", ru.ringValue(reading.copy(goal = Goal.MEMORIZE, state = RingState.NO_PLAN)))
        assertEquals("≈4 мин", ru.ringValue(reading.copy(goal = Goal.MEMORIZE, minutesLeft = 4)))
        assertEquals("3 из 5 аятов", ru.ringValue(GoalRingUi(Goal.MEANING, 0.6f, current = 3, target = 5, state = RingState.ACTIVE)))
        assertEquals("3 из 5 аятов сегодня", ru.meaningProgress(3, 5))
        assertEquals("1 из 21 аята сегодня", ru.meaningProgress(1, 21))
        assertEquals("Урок на сегодня · ≈5 мин", ru.quranStripLesson(5))
        assertEquals("Читать, Учить · «Сегодня» первая", ru.goalsRowSummary("Читать, Учить", todayFirst = true, todayVisible = true))
        assertEquals("Читать · «Сегодня» скрыта", ru.goalsRowSummary("Читать", todayFirst = false, todayVisible = false))
    }

    @Test
    fun noPromiseOfFreeOrNoAdsAndNoStars() {
        val banned = listOf("бесплатно", "без рекламы", "free", "no ads")
        val stars = listOf('★', '☆', '✦', '✧', '✩', '✪', '✫', '✬', '✭', '✮', '✯', '✰', '⭐', '✨', '⭑', '⭒', '*', '✡', '☪', '﹡')
        for (language in AppLanguage.entries) {
            for ((name, text) in all(language)) {
                val lower = text.lowercase()
                banned.forEach { assertTrue(it !in lower, "$language: $name says '$it': $text") }
                stars.forEach { assertTrue(it !in text, "$language: $name has a star shape '$it': $text") }
                assertTrue(!Regex("\\bstars?\\b").containsMatchIn(lower), "$language: $name mentions a star: $text")
            }
        }
    }

    @Test
    fun theTabIsNamedInTheTabsCopy() {
        val names = AppLanguage.entries.map { tabsCopy(it).tabToday }
        names.forEach { assertTrue(it.isNotBlank()) }
        assertEquals("Сегодня", tabsCopy(AppLanguage.RU).tabToday)
        assertEquals("Today", tabsCopy(AppLanguage.EN).tabToday)
        assertEquals(5, names.toSet().size)
    }
}
