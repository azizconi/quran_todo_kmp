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
        val text = lines(sourceGroupsFor(ios))
        listOf("islamic.network", "alquran.cloud", "quranicaudio", "Islamic Network").forEach { banned ->
            assertFalse(text.any { banned in it }, "'$banned' is still in the list of the licensed platform")
        }
        assertFalse(text.any { "translation " in it }, "a translation of quran.com is still listed")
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
