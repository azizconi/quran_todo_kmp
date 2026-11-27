package tj.app.quran_todo.ui.features

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.i18n.featuresCopy
import tj.app.quran_todo.ui.navigation.DeepLink

class FeatureCatalogTest {
    @Test
    fun everyFeatureIsInTheCatalogOnceAndKeysAreUnique() {
        val ids = FeatureCatalog.all().map { it.id }
        assertEquals(FeatureId.entries.toSet(), ids.toSet())
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(FeatureId.entries.size, FeatureId.entries.map { it.key }.toSet().size)
        FeatureId.entries.forEach { assertEquals(it, FeatureId.fromKey(it.key)) }
    }

    @Test
    fun theSectionsHoldTheFeaturesOfThePlan() {
        fun of(section: FeatureSection) = FeatureCatalog.all().filter { it.section == section }.map { it.id }
        assertEquals(
            listOf(
                FeatureId.LESSON, FeatureId.PLAN, FeatureId.LISTEN_OLD, FeatureId.QUIZ, FeatureId.HARD_PLACES, FeatureId.CHECK,
                FeatureId.RECITE_ALOUD, FeatureId.SIMILAR, FeatureId.REPORT,
            ),
            of(FeatureSection.LEARN),
        )
        assertEquals(10, of(FeatureSection.READ).size)
        assertEquals(7, of(FeatureSection.KHATM_SEASONS).size)
        assertEquals(listOf(FeatureId.RECITERS, FeatureId.DOWNLOADS), of(FeatureSection.SOUND))
        assertEquals(listOf(FeatureId.REMINDERS, FeatureId.BACKUP, FeatureId.ICLOUD, FeatureId.WIDGETS), of(FeatureSection.DATA))
    }

    @Test
    fun theVoiceAndPlatformFeaturesAreFlaggedAsInTheBrief() {
        val androidIds = FeatureCatalog.forAndroid().map { it.id }.toSet()
        val iosIds = FeatureCatalog.forIos().map { it.id }.toSet()
        val iosOnly = setOf(
            FeatureId.RECITE_ALOUD, FeatureId.FOLLOW, FeatureId.VOICE_CHECK, FeatureId.WALLPAPER, FeatureId.TARAWIH, FeatureId.ICLOUD,
        )
        assertEquals(iosOnly, iosIds - androidIds)
        assertTrue((androidIds - iosIds).isEmpty())
        assertEquals(FeatureId.entries.size - iosOnly.size, androidIds.size)
        // Android is fully free: nothing there needs Hifz+
        assertTrue(FeatureCatalog.forAndroid().none { it.iosPlus })
        assertFalse(FeatureCatalog.info(FeatureId.FOLLOW).iosPlus, "following the reading is free without a limit")
        assertTrue(FeatureCatalog.info(FeatureId.VOICE_CHECK).iosPlus)
        assertTrue(FeatureCatalog.info(FeatureId.RECITE_ALOUD).iosPlus)
        assertFalse(FeatureCatalog.info(FeatureId.BACKUP).iosPlus, "the file copy stays free")
    }

    @Test
    fun everyLinkIsAValidLinkThatParsesBack() {
        FeatureCatalog.all().forEach { feature ->
            val link = feature.link ?: return@forEach
            assertEquals(link, DeepLink.parse(DeepLink.build(link)), feature.id.name)
        }
    }

    @Test
    fun everyFeatureHasThreeStepsAndALineInAllFiveLanguages() {
        AppLanguage.entries.forEach { language ->
            val copy = featuresCopy(language)
            FeatureId.entries.forEach { id ->
                assertTrue(copy.title(id).isNotBlank(), "$language $id title")
                assertTrue(copy.oneLine(id).isNotBlank(), "$language $id line")
                assertEquals(3, copy.steps(id).size, "$language $id steps")
                assertTrue(copy.steps(id).all { it.isNotBlank() }, "$language $id steps text")
            }
            FeatureSection.entries.forEach { assertTrue(copy.sectionTitle(it).isNotBlank(), "$language $it") }
            listOf(
                copy.catalogTitle, copy.catalogSubtitle, copy.howItWorks, copy.start, copy.open, copy.showTipsAgain, copy.tipsReset,
                copy.gotIt, copy.iosOnly, copy.plusBadge,
            ).forEach { assertTrue(it.isNotBlank(), "$language word") }
        }
    }

    @Test
    fun theVoiceFeaturesCarryTheHonestNote() {
        AppLanguage.entries.forEach { language ->
            val copy = featuresCopy(language)
            listOf(FeatureId.FOLLOW, FeatureId.VOICE_CHECK, FeatureId.RECITE_ALOUD).forEach {
                assertNotNull(copy.note(it), "$language $it")
            }
        }
        assertTrue(featuresCopy(AppLanguage.RU).note(FeatureId.FOLLOW)!!.contains("не заменяет учителя"))
    }

    @Test
    fun requiredPhrasesAreThere() {
        val ru = featuresCopy(AppLanguage.RU)
        assertEquals("Возможности", ru.catalogTitle)
        assertEquals("Как это работает", ru.howItWorks)
        assertEquals("Начать", ru.start)
        assertEquals("Открыть", ru.open)
        assertEquals("Показать подсказки снова", ru.showTipsAgain)
        assertEquals("Отмечайте каждую ночь, что прочитал имам, — приложение ведёт хатм за Рамадан.", ru.oneLine(FeatureId.TARAWIH))
        assertTrue(ru.steps(FeatureId.TARAWIH).any { it.contains("Слушать имама (бета)") })
        assertEquals("Листайте вверх, как ленту: один аят и его смысл на экране.", ru.oneLine(FeatureId.MEANINGS))
        assertEquals("Смыслы: аят за аятом", ru.title(FeatureId.MEANINGS))
        val lesson = ru.steps(FeatureId.LESSON).joinToString(" ")
        assertTrue("Новое" in lesson && "Недавнее" in lesson && "Старое" in lesson)
    }

    @Test
    fun noStarsAndNoFreeNoAdsCopy() {
        // U+2605..U+2606 stars, U+2726..U+2735 star dingbats, U+06DE rub el hizb, U+2B50 star emoji, U+066D arabic star
        val forbidden = Regex("[★☆✦-✵۞⭐٭✩-✯✶-✹✡]")
        AppLanguage.entries.forEach { language ->
            val copy = featuresCopy(language)
            val all = buildList {
                FeatureId.entries.forEach { id ->
                    add(copy.title(id)); add(copy.oneLine(id)); addAll(copy.steps(id)); copy.note(id)?.let(::add)
                }
                add(copy.catalogSubtitle)
            }
            all.forEach {
                assertFalse(forbidden.containsMatchIn(it), "$language: $it")
                assertFalse(it.contains("без рекламы", ignoreCase = true) || it.contains("no ads", ignoreCase = true), "$language: $it")
            }
        }
    }

    @Test
    fun anAndroidCopyNeverPromisesAPlusOnlyThing() {
        // the Android catalog is the same words: the ones with Hifz+ in them are iOS only
        val ru = featuresCopy(AppLanguage.RU)
        FeatureCatalog.forAndroid().forEach { feature ->
            val text = ru.steps(feature.id).joinToString(" ") + ru.oneLine(feature.id)
            assertFalse(text.contains("Hifz+"), "${feature.id} mentions Hifz+ but exists on Android")
        }
    }
}
