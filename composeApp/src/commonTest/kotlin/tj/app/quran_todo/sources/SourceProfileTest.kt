package tj.app.quran_todo.sources

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import tj.app.quran_todo.common.audio.Reciters
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationOrigin

class SourceProfileTest {
    private val releaseNoKeys = SourceProfile.ios(debug = false, clientId = "", clientSecret = "")
    private val debugNoKeys = SourceProfile.ios(debug = true, clientId = null, clientSecret = null)
    private val releaseKeys = SourceProfile.ios(debug = false, clientId = "id", clientSecret = "secret")

    @AfterTest
    fun back() = DataSources.configure(SourceProfile.Open)

    @Test
    fun androidKeepsEverySourceItHadAndTheDefaultProfileIsOpen() {
        assertFalse(DataSources.profile.licensed)
        assertEquals(Reciters.catalog, Reciters.all)
        assertEquals(ContentOrigin.QuranComPublic, SourceProfile.Open.contentOrigin)
        assertEquals(TajweedOrigin.AlQuranCloudDownload, SourceProfile.Open.tajweedOrigin)
        Reciters.catalog.forEach { assertEquals(AudioOrigin.Legacy, SourceProfile.Open.audioOrigin(it)) }
        assertEquals(TranslationCatalog.all.filter { it.approved && !TranslationCatalog.isRetired(it) }, TranslationCatalog.offered(SourceProfile.Open))
        assertEquals("https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3", Reciters.Alafasy.audioUrl(1))
        assertNull(SourceProfile.Open.audioCredit(Reciters.Alafasy))
    }

    @Test
    fun iosReleaseWithoutCredentialsPlaysFromVersesQuranComAndHasNoWordData() {
        assertTrue(releaseNoKeys.licensed)
        assertFalse(releaseNoKeys.hasQuranFoundationCredentials)
        assertEquals(ContentOrigin.Unavailable, releaseNoKeys.contentOrigin)
        assertEquals(TajweedOrigin.CpfairBundled, releaseNoKeys.tajweedOrigin)
        assertEquals(AudioOrigin.QuranFoundation, releaseNoKeys.audioOrigin(Reciters.Alafasy))
        // The recitations that the Quran Foundation lists on quranicaudio.com mirrors are not offered.
        listOf(Reciters.Husary, Reciters.Tablawi, Reciters.HusaryMuallim).forEach {
            assertEquals(AudioOrigin.Unavailable, releaseNoKeys.audioOrigin(it), it.id)
            assertFalse(releaseNoKeys.reciterAvailable(it))
        }
        assertEquals("Quran Foundation", releaseNoKeys.audioCredit(Reciters.Alafasy))
    }

    @Test
    fun iosDebugWithoutCredentialsFallsBackToTheCurrentSources() {
        assertEquals(ContentOrigin.QuranComPublic, debugNoKeys.contentOrigin)
        assertEquals(AudioOrigin.QuranFoundation, debugNoKeys.audioOrigin(Reciters.Sudais))
        assertEquals(AudioOrigin.Legacy, debugNoKeys.audioOrigin(Reciters.Husary))
        Reciters.catalog.forEach { assertTrue(debugNoKeys.reciterAvailable(it)) }
        assertNull(debugNoKeys.audioCredit(Reciters.Husary))
        // Translations are the same on both platforms (owner decision 2026-12-01), with or without credentials.
        assertEquals(TranslationCatalog.offered(SourceProfile.Open), TranslationCatalog.offered(debugNoKeys))
    }

    @Test
    fun credentialsSwitchTheContentToTheFoundationApi() {
        assertEquals(ContentOrigin.QuranFoundationApi, releaseKeys.contentOrigin)
        assertEquals(ContentOrigin.QuranFoundationApi, SourceProfile.ios(true, "id", "secret").contentOrigin)
    }

    @Test
    fun aValueXcodeDidNotSubstituteCountsAsNoCredential() {
        val profile = SourceProfile.ios(false, "\$(QF_CLIENT_ID)", "\$(QF_CLIENT_SECRET)", "\$(QF_ENV)")
        assertFalse(profile.hasQuranFoundationCredentials)
        assertFalse(SourceProfile.ios(false, "id", "  ").hasQuranFoundationCredentials)
        assertTrue(SourceProfile.ios(false, " id ", "s", "prelive").quranFoundation!!.prelive)
        assertFalse(SourceProfile.ios(false, "id", "s", "").quranFoundation!!.prelive)
    }

    @Test
    fun theSecretNeverShowsInToString() {
        val text = SourceProfile.ios(false, "the-id", "the-secret").quranFoundation.toString()
        assertFalse("the-secret" in text)
    }

    @Test
    fun theProfileInForceChangesTheUrlsAndTheListOfReciters() {
        DataSources.configure(releaseNoKeys)
        assertEquals("https://verses.quran.com/Alafasy/mp3/001001.mp3", Reciters.Alafasy.audioUrl(1))
        assertEquals("https://verses.quran.com/Alafasy/mp3/002255.mp3", Reciters.Alafasy.audioUrl(2, 255))
        assertEquals("https://verses.quran.com/AbdulBaset/Murattal/mp3/112001.mp3", Reciters.AbdulBasit.audioUrl(112, 1))
        assertEquals("https://verses.quran.com/Minshawi/Mujawwad/mp3/001007.mp3", Reciters.MinshawiMujawwad.audioUrl(7))
        assertEquals(Reciters.catalog.size - 3, Reciters.all.size)
        assertEquals(Reciters.Alafasy, Reciters.byId("husary_muallim"), "a saved choice that is gone falls back to the default")
        Reciters.all.forEach { assertTrue(it.audioUrl(1).startsWith("https://verses.quran.com/"), it.id) }

        DataSources.configure(debugNoKeys)
        assertEquals("https://cdn.islamic.network/quran/audio/128/ar.husary/1.mp3", Reciters.Husary.audioUrl(1))
        DataSources.configure(SourceProfile.Open)
        assertEquals("https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3", Reciters.Alafasy.audioUrl(1))
    }

    @Test
    fun everyHostedReciterPathIsAWholeVersesQuranComTemplate() {
        Reciters.catalog.mapNotNull { it.qfAudioPath }.forEach {
            assertTrue("{sss}" in it && "{aaa}" in it && !it.startsWith("//") && !it.startsWith("http"), it)
        }
        assertEquals(9, Reciters.catalog.count { it.qfAudioPath != null })
    }

    @Test
    fun bothPlatformsOfferTheSameTranslations() {
        val offered = TranslationCatalog.offered(releaseNoKeys)
        assertEquals(TranslationCatalog.offered(SourceProfile.Open).map { it.key }, offered.map { it.key })
        assertTrue(offered.any { it.origin == TranslationOrigin.ALQURAN_CLOUD && it.key == "ru.muntahab" })
        assertTrue(offered.any { it.origin == TranslationOrigin.QURAN_COM && it.key == "qc:84" })
        DataSources.configure(releaseNoKeys)
        AppLanguage.entries.forEach { language ->
            // The default of the language is the first one offered (second editions follow it since 2026-12-06), the same on both platforms.
            assertEquals(TranslationCatalog.defaultFor(language).key, TranslationCatalog.editionsOf(language).first().key)
        }
        assertTrue(TranslationCatalog.bundledKeys.all { key -> offered.any { it.key == key } })
    }
}
