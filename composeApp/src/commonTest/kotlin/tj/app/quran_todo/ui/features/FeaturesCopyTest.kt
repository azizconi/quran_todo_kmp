package tj.app.quran_todo.ui.features

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.i18n.featuresCopy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The words of the first-visit intros (the catalog screen is gone; the intros stay). */
class FeaturesCopyTest {
    @Test
    fun keysAreUniqueAndFindable() {
        val keys = FeatureId.entries.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        FeatureId.entries.forEach { assertEquals(it, FeatureId.fromKey(it.key)) }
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
            listOf(copy.howItWorks, copy.start, copy.gotIt).forEach { assertTrue(it.isNotBlank(), "$language word") }
        }
    }

    @Test
    fun theVoiceFeaturesCarryTheHonestNote() {
        AppLanguage.entries.forEach { language ->
            val copy = featuresCopy(language)
            listOf(FeatureId.FOLLOW, FeatureId.VOICE_CHECK, FeatureId.RECITE_ALOUD, FeatureId.MEMORY_MODE).forEach {
                assertNotNull(copy.note(it), "$language $it")
            }
        }
        assertTrue(featuresCopy(AppLanguage.RU).note(FeatureId.FOLLOW)!!.contains("не заменяет учителя"))
    }

    @Test
    fun requiredPhrasesAreThere() {
        val ru = featuresCopy(AppLanguage.RU)
        assertEquals("Как это работает", ru.howItWorks)
        assertEquals("Начать", ru.start)
        assertEquals("Листать", ru.title(FeatureId.MEANINGS))
        val lesson = ru.steps(FeatureId.LESSON).joinToString(" ")
        assertTrue("Новое" in lesson && "Недавнее" in lesson && "Повторение" in lesson)
    }

    @Test
    fun noStarsAndNoFreeNoAdsCopy() {
        val forbidden = Regex("[★☆✦-✵۞⭐٭✩-✯✶-✹✡]")
        AppLanguage.entries.forEach { language ->
            val copy = featuresCopy(language)
            FeatureId.entries.forEach { id ->
                val all = listOf(copy.title(id), copy.oneLine(id)) + copy.steps(id) + listOfNotNull(copy.note(id))
                all.forEach {
                    assertFalse(forbidden.containsMatchIn(it), "$language: $it")
                    assertFalse(it.contains("без рекламы", ignoreCase = true) || it.contains("no ads", ignoreCase = true), "$language: $it")
                }
            }
        }
    }
    @Test
    fun noLineSendsPeopleToTabsThatAreGone() {
        // The app has three tabs: Today, Quran, Settings. «Урок» and «Прогресс» are pushed screens now.
        val gone = listOf(
            "вкладку «Урок»", "вкладку «Прогресс»", "вкладка «Урок»", "вкладка «Прогресс»",
            "Lesson tab", "Progress tab",
            "Бахши «Дарс»", "Бахши «Пешрафт»",
            "“Dars” bo‘limi", "“Natija” bo‘limi",
            "Ders sekmesi", "İlerleme sekmesi",
        )
        AppLanguage.entries.forEach { language ->
            val copy = featuresCopy(language)
            FeatureId.entries.forEach { id ->
                val all = listOf(copy.title(id), copy.oneLine(id)) + copy.steps(id) + listOfNotNull(copy.note(id))
                all.forEach { text ->
                    gone.forEach { assertFalse(text.contains(it, ignoreCase = true), "$language $id: $text") }
                }
            }
        }
    }

    @Test
    fun theSelfCheckMarkIsCalledWithMistake() {
        val check = featuresCopy(AppLanguage.RU).steps(FeatureId.CHECK).joinToString(" ")
        assertTrue("«С ошибкой»" in check && "Ошибся" !in check)
    }
}
