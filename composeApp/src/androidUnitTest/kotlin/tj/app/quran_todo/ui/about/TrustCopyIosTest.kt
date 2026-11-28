package tj.app.quran_todo.ui.about

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.i18n.consentCopy
import tj.app.quran_todo.ui.i18n.trustCopy
import tj.app.quran_todo.ui.i18n.trustCopyIos

class TrustCopyIosTest {
    @Test
    fun iosCopyNeverMentionsAndroidOrGoogle() {
        AppLanguage.entries.forEach { language ->
            val copy = trustCopyIos(language)
            copy.privacyPoints.forEach { point ->
                assertFalse(point.text.contains("Android", ignoreCase = true), "$language: ${point.title} names Android")
                assertFalse(point.text.contains("Google", ignoreCase = true), "$language: ${point.title} names Google")
            }
        }
    }

    @Test
    fun iosCopyKeepsTheShapeOfTheSharedCopy() {
        AppLanguage.entries.forEach { language ->
            val shared = trustCopy(language)
            val ios = trustCopyIos(language)
            assertEquals(shared.privacyPoints.size, ios.privacyPoints.size)
            // Only the "statistics" point has another title: iOS says that nothing is collected.
            assertEquals(1, ios.privacyPoints.zip(shared.privacyPoints).count { it.first.title != it.second.title })
            assertTrue(ios.privacyPoints.zip(shared.privacyPoints).count { it.first != it.second } == 3)
        }
    }

    @Test
    fun iosCopyDoesNotPromiseWhatTheIosAppDoesNot() {
        // The iOS build has no Firebase, no statistics and no data eraser in the iPhone settings.
        AppLanguage.entries.forEach { language ->
            val text = trustCopyIos(language).privacyPoints.joinToString("\n") { it.title + " " + it.text }
            assertFalse(text.contains("Firebase", ignoreCase = true), "$language names Firebase")
            assertFalse(text.contains("microphone", ignoreCase = true) || text.contains("микрофон", ignoreCase = true), "$language names the microphone")
        }
    }

    @Test
    fun consentTextIsTheSameEverywhereAndIosPromisesNoCrashReports() {
        AppLanguage.entries.forEach { language ->
            val consent = consentCopy(language)
            listOf(trustCopy(language), trustCopyIos(language)).forEach {
                assertEquals(consent.toggle, it.analyticsTitle)
                assertEquals(consent.body, it.analyticsDescription)
            }
        }
        val en = trustCopyIos(AppLanguage.EN)
        assertFalse(en.analyticsDescription.contains("crash", ignoreCase = true))
        val statistics = en.privacyPoints[3].text
        assertTrue(statistics.contains("off by default") && statistics.contains("only if you turn them on"))
    }
}
