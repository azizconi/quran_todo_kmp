package tj.app.quran_todo.ui.about

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import tj.app.quran_todo.sources.SourceProfile

class SourcesLicensedTest {
    private val ios = SourceProfile.ios(debug = false, clientId = "", clientSecret = "")

    private fun lines(groups: List<SourceGroup>) =
        groups.flatMap { group -> group.items.flatMap { listOfNotNull(it.title, it.author, it.provider, it.url) } }

    @Test
    fun androidKeepsTheListAsItIs() {
        assertEquals(SourceGroups, sourceGroupsFor(SourceProfile.Open))
    }

    @Test
    fun theLicensedListNamesNoSourceThatAPaidAppMayNotUse() {
        val groups = sourceGroupsFor(ios)
        // The translations are the same on both platforms (owner decision 2026-12-01): ru.muntahab (alquran.cloud, the list of Tanzil)
        // and Taqi Usmani (quran.com) are named on iOS too, with their source.
        val text = lines(groups.filter { it.id != SourceGroupId.Translations })
        listOf("islamic.network", "alquran.cloud", "quranicaudio", "Islamic Network").forEach { banned ->
            assertFalse(text.any { banned in it }, "'$banned' is still in the list of the licensed platform")
        }
        val translations = lines(groups.filter { it.id == SourceGroupId.Translations })
        assertFalse(translations.any { "islamic.network" in it || "quranicaudio" in it })
        assertTrue(translations.any { "api.alquran.cloud" in it && "ru.muntahab" in it }, "Al-Muntakhab is listed with its source")
        assertTrue(translations.any { "api.quran.com" in it && "translation 84" in it }, "Taqi Usmani is listed with its source")
        assertTrue(translations.any { it == "https://tanzil.net/trans/" }, "the link to the Tanzil translations stays")
    }

    @Test
    fun theTranslationsOfBothPlatformsAreListedAlike() {
        fun translations(groups: List<SourceGroup>) =
            groups.first { it.id == SourceGroupId.Translations }.items.filterNot { it.title.startsWith("Word meanings") }
        assertEquals(translations(SourceGroups), translations(sourceGroupsFor(ios)))
    }

    @Test
    fun theLicensedListCreditsCpfairQuranFoundationAndQuranEnc() {
        val groups = sourceGroupsFor(ios)
        val tajweed = groups.first { it.id == SourceGroupId.QuranText }.items.single { "quran-tajweed" in it.title }
        assertEquals("CC BY 4.0", tajweed.license)
        assertEquals("https://github.com/cpfair/quran-tajweed", tajweed.url)

        val audio = groups.first { it.id == SourceGroupId.Audio }.items
        assertTrue(audio.size >= 2)
        assertTrue(audio.all { "Quran Foundation" in (it.provider ?: "") })

        val translations = groups.first { it.id == SourceGroupId.Translations }.items
        assertTrue(translations.any { "QuranEnc.com" in (it.provider ?: "") && "v1" in (it.provider ?: "") }, "QuranEnc editions with their version")
        assertTrue(translations.any { it.title.startsWith("Word meanings") && it.author == "Quran Foundation" })
    }

    @Test
    fun everyGroupIsStillThereAndTheOthersAreUntouched() {
        val groups = sourceGroupsFor(ios)
        assertEquals(SourceGroupId.entries.toSet(), groups.map { it.id }.toSet())
        listOf(SourceGroupId.SurahNames, SourceGroupId.Fonts, SourceGroupId.Libraries).forEach { id ->
            assertEquals(SourceGroups.first { it.id == id }, groups.first { it.id == id })
        }
    }
}
