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
            // Since 2026-12-01 statistics are always on on both platforms: the titles are the same, the texts of three points differ.
            assertEquals(0, ios.privacyPoints.zip(shared.privacyPoints).count { it.first.title != it.second.title })
            assertTrue(ios.privacyPoints.zip(shared.privacyPoints).count { it.first != it.second } == 3)
        }
    }

    @Test
    fun iosCopyDoesNotPromiseWhatTheIosAppDoesNot() {
        // The iOS build uses Firebase (always on since 2026-12-01) and never the microphone.
        AppLanguage.entries.forEach { language ->
            val text = trustCopyIos(language).privacyPoints.joinToString("\n") { it.title + " " + it.text }
            assertTrue(text.contains("Firebase", ignoreCase = true), "$language does not name Firebase")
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
        assertFalse(statistics.contains("off by default") || statistics.contains("only if you turn them on"))
    }
}
