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
            for (name in listOf("title", "allDoneLine", "tipText", "emptyBody", "goalsFooter", "edit", "addCard")) {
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
        assertEquals("Урок: 6 мин", ru.lessonMinutes(6))
    }

    @Test
    fun ringValuesReadAsTheStripShowsThem() {
        val ru = todayCopy(AppLanguage.RU)
        val reading = GoalRingUi(Goal.READ, 0.5f, current = 1, target = 2, state = RingState.ACTIVE)
        assertEquals("1 из 2 стр.", ru.ringValue(reading))
        assertEquals("Готово", ru.ringValue(reading.copy(state = RingState.DONE)))
        assertEquals("пауза", ru.ringValue(reading.copy(goal = Goal.MEMORIZE, state = RingState.PAUSED)))
        assertEquals("Составить план", ru.ringValue(reading.copy(goal = Goal.MEMORIZE, state = RingState.NO_PLAN)))
        assertEquals("1 из 2 мин", ru.ringValue(reading.copy(goal = Goal.MEMORIZE)))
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

    private fun phase4(language: AppLanguage): Map<String, String> {
        val c = todayCopy(language)
        val out = linkedMapOf<String, String>()
        out["pathMakeKhatm"] = c.pathMakeKhatm
        out["pathNoPlan"] = c.pathNoPlan
        out["measureLess"] = c.measureLess
        out["measureMore"] = c.measureMore
        out["changePlanLink"] = c.changePlanLink
        out["reviewNothing"] = c.reviewNothing
        out["reviewListenOld"] = c.reviewListenOld
        out["reviewHard"] = c.reviewHard
        out["mySurahsTitle"] = c.mySurahsTitle
        out["mySurahsLearning"] = c.mySurahsLearning
        out["mySurahsLearned"] = c.mySurahsLearned
        out["mySurahsEmpty"] = c.mySurahsEmpty
        out["listenPlay"] = c.listenPlay
        out["listenPause"] = c.listenPause
        out["dayAyahMeaning"] = c.dayAyahMeaning
        out["resetCards"] = c.resetCards
        out["resetCardsTitle"] = c.resetCardsTitle
        out["resetCardsBody"] = c.resetCardsBody
        out["resetCardsConfirm"] = c.resetCardsConfirm
        out["cancel"] = c.cancel
        out["goalsEdit"] = c.goalsEdit
        out["goalMeasureCaption"] = c.goalMeasureCaption
        out["goalTodayCaption"] = c.goalTodayCaption
        out["goalPathCaption"] = c.goalPathCaption
        out["sectionGoalsAndScreen"] = c.sectionGoalsAndScreen
        for (n in listOf(1, 2, 5, 11, 21)) {
            out["pathKhatm.$n"] = c.pathKhatm(n, n * 20)
            out["pathWholeQuran.$n"] = c.pathWholeQuran(n * 40, n)
            out["pathMeaning.$n"] = c.pathMeaning(n)
            out["pathMemorize.$n"] = c.pathMemorize(n, 564, "14.03") + c.pathMemorize(n, 564, null)
            out["newPerDay.$n"] = c.newPerDay(n)
            out["byDatePerDay.$n"] = c.byDatePerDay(n)
            out["reviewSummary.$n"] = c.reviewSummary(n, n + 3)
            out["mySurahsSummary.$n"] = c.mySurahsSummary(n, n + 1)
            out["mySurahRow.$n"] = c.mySurahRow(n, 40)
            out["listenFrom.$n"] = c.listenFrom("Al-Baqarah $n")
            out["listenPlaying.$n"] = c.listenPlaying("Al-Baqarah $n")
            for (goal in Goal.entries) {
                out["measureLine.$goal.$n"] = c.measureLine(goal, n)
                out["stepper.$goal.$n"] = c.stepperDescription(up = n % 2 == 0, goal = goal, value = n)
            }
        }
        return out
    }

    @Test
    fun theStringsOfPhase4AreInAllFiveLanguagesWithoutBannedWordsOrStars() {
        val banned = Regex("(?i)\\bfree\\b|no ads|бесплатно|без рекламы|[\u2605\u2606\u2726\u2727\u2728]")
        for (language in AppLanguage.entries) {
            for ((name, text) in phase4(language)) {
                assertTrue(text.isNotBlank(), "$language: $name is blank")
                assertTrue('{' !in text && '}' !in text, "$language: $name has an unfilled placeholder: $text")
                assertTrue(!banned.containsMatchIn(text), "$language: $name has a banned word or a star: $text")
            }
        }
    }

    @Test
    fun theNewTextsDifferBetweenLanguages() {
        val ru = phase4(AppLanguage.RU)
        for (language in AppLanguage.entries - AppLanguage.RU) {
            val other = phase4(language)
            for (name in listOf("resetCards", "resetCardsBody", "mySurahsEmpty", "reviewListenOld", "pathMakeKhatm", "dayAyahMeaning")) {
                assertNotEquals(ru.getValue(name), other.getValue(name), "$language: $name equals the Russian one")
            }
        }
    }

    @Test
    fun theRussianTextsOfPhase4AreExact() {
        val ru = todayCopy(AppLanguage.RU)
        assertEquals("Карточки по умолчанию", ru.resetCards)
        assertEquals("Учу 3 · Выучено 12", ru.mySurahsSummary(3, 12))
        assertEquals("12 из 40 аятов", ru.mySurahRow(12, 40))
        assertEquals("41 из 564 аятов · к 14.03", ru.pathMemorize(41, 564, "14.03"))
        assertEquals("Смысл всего Корана: 3 %", ru.pathMeaning(3))
        assertEquals("Читать: 2 стр.", ru.measureLine(Goal.READ, 2))
        assertEquals("Понимать: 5 аятов", ru.measureLine(Goal.MEANING, 5))
        assertEquals("Учить: 6 мин", ru.measureLine(Goal.MEMORIZE, 6))
        assertEquals("≈ 5 новых аятов в день", ru.newPerDay(5))
        assertEquals("3 отрывка ≈ 8 мин", ru.reviewSummary(3, 8))
        assertEquals("Слушать: Аль-Бакара 255", ru.listenFrom("Аль-Бакара 255"))
        assertEquals("Играет · Аль-Бакара 255", ru.listenPlaying("Аль-Бакара 255"))
        assertEquals("Мои суры", ru.cardTitle(TodayCardId.MY_SURAHS))
        assertEquals("Слушать", ru.cardTitle(TodayCardId.LISTEN))
    }

    @Test
    fun aGoalHasOneNameOnEveryLineThatNamesIt() {
        for (language in AppLanguage.entries) {
            val copy = todayCopy(language)
            for (goal in Goal.entries) {
                assertTrue(copy.measureLine(goal, 3).startsWith(copy.goalName(goal) + ": "), "$language $goal: ${copy.measureLine(goal, 3)}")
            }
        }
        val ru = todayCopy(AppLanguage.RU)
        assertEquals(listOf("Читать", "Понимать", "Учить"), Goal.displayOrder.map { ru.goalName(it) })
    }

    @Test
    fun theOnboardingNamesAndTheTodayNamesOfTheGoalsAgree() {
        for (language in AppLanguage.entries) {
            val today = todayCopy(language)
            val onboarding = onboardingCopy(language)
            assertTrue(onboarding.measureReadLabel.startsWith(today.goalName(Goal.READ)), "$language read")
            assertTrue(onboarding.measureMeaningLabel.startsWith(today.goalName(Goal.MEANING)), "$language meaning")
            assertTrue(onboarding.measureMemorizeLabel.startsWith(today.goalName(Goal.MEMORIZE)), "$language memorize")
            assertTrue(onboarding.goalReadTitle.startsWith(today.goalName(Goal.READ)), "$language read card")
            assertTrue(onboarding.goalMeaningTitle.startsWith(today.goalName(Goal.MEANING)), "$language meaning card")
            assertTrue(onboarding.goalMemorizeTitle.startsWith(today.goalName(Goal.MEMORIZE)), "$language memorize card")
        }
        assertEquals("Чем хотите заниматься: читать, понимать, учить?", onboardingCopy(AppLanguage.RU).goalsTitle)
    }

    @Test
    fun theSubtitleWithoutThePictureDoesNotPointAtOne() {
        for (language in AppLanguage.entries) {
            val copy = onboardingCopy(language)
            assertTrue(copy.screenSubtitleNoPreview.isNotBlank(), "$language")
            assertNotEquals(copy.screenSubtitle, copy.screenSubtitleNoPreview, "$language")
        }
    }

    @Test
    fun theUndoBarAndTheMenuReadAsWholePhrases() {
        val ru = todayCopy(AppLanguage.RU)
        assertEquals("Карточка «Повторение» убрана", ru.cardRemoved("Повторение"))
        assertEquals("Отменить", ru.undo)
        assertEquals("Переместить выше", ru.moveUpAction)
        assertEquals("Переместить в начало", ru.moveFirstAction)
        assertEquals("Аль-Фатиха, аят 1", ru.listenPlaceLabel("Аль-Фатиха", 1))
        assertEquals("Мухаммад · 47:7", ru.dayAyahReference("Мухаммад", 47, 7))
        // A learned surah says its ayahs once ("7 аятов"), not "7 из 7".
        assertEquals("7 аятов", ru.mySurahRow(7, 7))
        assertEquals("3 из 7 аятов", ru.mySurahRow(3, 7))
    }
}
