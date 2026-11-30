package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.code
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TranslationCatalogTest {
    /** The editions written by hand in the catalog; the generated ones of more languages have their own test. */
    private val handWritten = TranslationCatalog.all - GeneratedEditions.all.toSet()

    @Test
    fun everyLanguageHasExactlyOneLegacyDefaultEditionWhoseKeyIsTheOldCacheKey() {
        AppLanguage.entries.forEach { language ->
            val defaults = TranslationCatalog.all.filter { it.appLanguage == language && it.isLegacyDefault }
            assertEquals(1, defaults.size, "$language has ${defaults.size} legacy defaults")
            // The cache of everybody who has the app already is under the code of the language: it stays valid.
            assertEquals(language.code, defaults.single().key)
            assertEquals(defaults.single().key, TranslationCatalog.legacyDefaultFor(language).key)
        }
    }

    @Test
    fun theDefaultOfANewInstallIsTheBundledQuranEncEditionOfTheLanguage() {
        val expected = mapOf(
            AppLanguage.EN to "qe:english_saheeh",
            AppLanguage.RU to "qe:russian_rwwad",
            AppLanguage.TR to "qe:turkish_shahin",
            AppLanguage.TG to "qe:tajik_arifi",
            AppLanguage.UZ to "qe:uzbek_sadiq",
        )
        expected.forEach { (language, key) ->
            val edition = TranslationCatalog.defaultFor(language)
            assertEquals(key, edition.key)
            assertEquals(language, edition.appLanguage)
            assertEquals(TranslationOrigin.QURAN_ENC, edition.origin)
            assertTrue(edition.isDefault)
            assertEquals(1, TranslationCatalog.editionsOf(language).count { it.isDefault })
            assertTrue(edition.key in TranslationCatalog.bundledKeys)
        }
        assertEquals(expected.values.toSet(), TranslationCatalog.bundledKeys)
        // The Cyrillic Uzbek edition is marked in the sheet, the legacy Latin one is not.
        assertEquals(TranslationScript.CYRILLIC, TranslationCatalog.defaultFor(AppLanguage.UZ).script)
    }

    @Test
    fun theLegacyDefaultsAreTheEditionsTheAppHasAlwaysUsed() {
        val expected = mapOf(
            AppLanguage.EN to ("en.sahih" to TranslationOrigin.ALQURAN_CLOUD),
            AppLanguage.RU to ("ru.kuliev" to TranslationOrigin.ALQURAN_CLOUD),
            AppLanguage.TG to ("tg.ayati" to TranslationOrigin.ALQURAN_CLOUD),
            AppLanguage.TR to ("tr.yazir" to TranslationOrigin.ALQURAN_CLOUD),
            // Uzbek: the Latin translation of Muhammad Sodiq, quran.com resource 55.
            AppLanguage.UZ to ("55" to TranslationOrigin.QURAN_COM),
        )
        expected.forEach { (language, pair) ->
            val edition = TranslationCatalog.legacyDefaultFor(language)
            assertEquals(pair.first, edition.remoteId, "$language")
            assertEquals(pair.second, edition.origin, "$language")
        }
    }

    @Test
    fun keysAreUniqueAndFindable() {
        val keys = TranslationCatalog.all.map { it.key }
        assertEquals(keys.size, keys.toSet().size, "duplicate keys: ${keys.groupBy { it }.filter { it.value.size > 1 }.keys}")
        TranslationCatalog.all.forEach { assertEquals(it.key, TranslationCatalog.byKey(it.key)?.key) }
        assertNull(TranslationCatalog.byKey("xx.nobody"))
        assertNull(TranslationCatalog.byKey(null))
    }

    @Test
    fun theSameRemoteEditionIsNotListedTwice() {
        val sources = TranslationCatalog.all.map { it.origin to it.remoteId }
        assertEquals(sources.size, sources.toSet().size)
    }

    @Test
    fun nonDefaultKeysNameTheirSource() {
        TranslationCatalog.all.filterNot { it.isLegacyDefault }.forEach { edition ->
            val expected = when (edition.origin) {
                TranslationOrigin.ALQURAN_CLOUD -> edition.remoteId
                TranslationOrigin.QURAN_COM -> "qc:${edition.remoteId}"
                TranslationOrigin.QURAN_ENC -> "qe:${edition.remoteId}"
            }
            assertEquals(expected, edition.key)
        }
    }

    @Test
    fun everyNameAndAuthorIsFilledInAllFiveLanguages() {
        TranslationCatalog.all.forEach { edition ->
            AppLanguage.entries.forEach { language ->
                assertTrue(edition.name.of(language).isNotBlank(), "${edition.key} name $language")
                assertTrue(edition.author.of(language).isNotBlank(), "${edition.key} author $language")
            }
        }
    }

    @Test
    fun theNamesFollowTheScriptOfTheLanguage() {
        // The generated editions are named once, as QuranEnc names the translator (MORE_LANGUAGES_PLAN.md).
        handWritten.forEach { edition ->
            listOf(AppLanguage.RU, AppLanguage.TG).forEach { cyrillic ->
                assertTrue(edition.name.of(cyrillic).any { it.code in 0x0400..0x04FF }, "${edition.key} name in $cyrillic is not Cyrillic")
            }
            listOf(AppLanguage.EN, AppLanguage.UZ, AppLanguage.TR).forEach { latin ->
                assertTrue(edition.name.of(latin).none { it.code in 0x0400..0x04FF }, "${edition.key} name in $latin has Cyrillic")
            }
        }
    }

    @Test
    fun uzbekLegacyDefaultIsLatinAndTheCyrillicEditionsAreMarked() {
        val uzbek = TranslationCatalog.editionsOf(AppLanguage.UZ)
        val legacy = uzbek.single { it.isLegacyDefault }
        assertEquals(TranslationScript.LATIN, legacy.script)
        val cyrillic = uzbek.filter { it.script == TranslationScript.CYRILLIC }
        assertEquals(setOf("qe:uzbek_sadiq", "qe:uzbek_mansour"), cyrillic.map { it.key }.toSet())
        assertTrue(cyrillic.all { it.scriptDiffersFromInterface }, "the sheet says \"Cyrillic\" next to them")
        assertTrue(legacy.scriptDiffersFromInterface.not())
        // quran.com 101 and 127 are Cyrillic too, and 101 is uzbek_mansour of QuranEnc: they are not offered a second time.
        assertNull(TranslationCatalog.byKey("qc:101"))
        assertNull(TranslationCatalog.byKey("qc:127"))
    }

    @Test
    fun russianAndTajikAreCyrillicTheRestIsLatinExceptTheMarkedUzbek() {
        handWritten.forEach { edition ->
            val cyrillic = edition.appLanguage == AppLanguage.RU || edition.appLanguage == AppLanguage.TG || edition.key.startsWith("qe:uzbek")
            assertEquals(if (cyrillic) TranslationScript.CYRILLIC else TranslationScript.LATIN, edition.script, edition.key)
        }
    }

    @Test
    fun quranEncEditionsNameTheirVersionTheOthersHaveNone() {
        val quranEnc = handWritten.filter { it.origin == TranslationOrigin.QURAN_ENC }
        assertEquals(
            setOf(
                "tajik_arifi", "uzbek_rwwad", "uzbek_mansour", "uzbek_sadiq", "turkish_rwwad", "turkish_shaban", "turkish_shahin",
                "russian_rwwad", "english_saheeh",
            ),
            quranEnc.map { it.remoteId }.toSet(),
        )
        // The list of QuranEnc names no version for these two (the label has no number until it does).
        val unversioned = setOf("russian_rwwad", "uzbek_sadiq")
        quranEnc.filter { it.remoteId !in unversioned }.forEach {
            assertTrue(Regex("\\d+\\.\\d+\\.\\d+").matches(it.version.orEmpty()), "${it.key}: ${it.version}")
        }
        quranEnc.filter { it.remoteId in unversioned }.forEach { assertNull(it.version, it.key) }
        TranslationCatalog.all.filter { it.origin != TranslationOrigin.QURAN_ENC }.forEach { assertNull(it.version, it.key) }
    }

    @Test
    fun anEditionOfBothQuranEncAndQuranComIsTakenFromQuranEnc() {
        // tajik_arifi = quran.com 223, turkish_shaban = quran.com 112: only the QuranEnc ones are in the list.
        assertNull(TranslationCatalog.byKey("qc:223"))
        assertNull(TranslationCatalog.byKey("qc:112"))
        assertEquals(TranslationOrigin.QURAN_ENC, TranslationCatalog.byKey("qe:tajik_arifi")?.origin)
        assertEquals(TranslationOrigin.QURAN_ENC, TranslationCatalog.byKey("qe:turkish_shaban")?.origin)
    }

    @Test
    fun popularEditionsComeFirst() {
        // The bundled default first, then the editions the app used before, the popular ones first.
        assertEquals(listOf("russian_rwwad", "ru.kuliev", "ru.abuadel", "ru.muntahab"), TranslationCatalog.editionsOf(AppLanguage.RU).take(4).map { it.remoteId })
        assertEquals(listOf("turkish_shahin", "tr.yazir"), TranslationCatalog.editionsOf(AppLanguage.TR).take(2).map { it.remoteId })
        assertEquals(listOf("tajik_arifi", "139"), TranslationCatalog.editionsOf(AppLanguage.TG).take(2).map { it.remoteId })
        assertEquals(listOf("uzbek_sadiq", "55"), TranslationCatalog.editionsOf(AppLanguage.UZ).take(2).map { it.remoteId })
        assertEquals(listOf("english_saheeh", "en.sahih", "85"), TranslationCatalog.editionsOf(AppLanguage.EN).take(3).map { it.remoteId })
    }

    @Test
    fun whereBothSourcesHaveAnEditionAlquranCloudIsUsed() {
        // en.pickthall, en.yusufali and en.hilali exist at alquran.cloud: quran.com 19, 22 and 203 are not used.
        listOf("19", "22", "203", "78", "79", "45", "77", "52").forEach { id ->
            assertTrue(TranslationCatalog.all.none { it.origin == TranslationOrigin.QURAN_COM && it.remoteId == id }, "quran.com $id")
        }
    }

    @Test
    fun otherLanguagesAreEveryEditionOfTheOtherLanguages() {
        AppLanguage.entries.forEach { language ->
            val others = TranslationCatalog.otherLanguages(language)
            assertTrue(others.none { it.appLanguage == language })
            assertEquals(TranslationCatalog.offered().size, others.size + TranslationCatalog.editionsOf(language).size)
        }
        assertNotNull(TranslationCatalog.otherLanguages(AppLanguage.RU).firstOrNull { it.key == "en" }, "en Saheeh is offered to a Russian interface")
    }

    @Test
    fun theDownloadSizeIsKnown() {
        TranslationCatalog.all.forEach { edition ->
            assertTrue(edition.wireKb in 100..3_000, "${edition.key}: ${edition.wireKb} KB")
            assertEquals(edition.wireKb * 1024L, edition.wireBytes)
        }
    }

    @Test
    fun ayatiIsRetiredAndNeverOffered() {
        // Ayati (Tanzil) says "Isroil" instead of "Ismoil" in 2:127: docs/redesign/TRANSLATION_QUALITY.md.
        val ayati = assertNotNull(TranslationCatalog.byKey("tg"), "the old key still resolves for the migration and the welcome")
        assertEquals("tg.ayati", ayati.remoteId)
        assertTrue(TranslationCatalog.isRetired(ayati))
        assertTrue(TranslationCatalog.offered().none { it.key == "tg" })
        AppLanguage.entries.forEach { language ->
            assertTrue(TranslationCatalog.editionsOf(language).none(TranslationCatalog::isRetired), "$language")
            assertTrue(TranslationCatalog.otherLanguages(language).none(TranslationCatalog::isRetired), "$language")
        }
        // No default is retired.
        AppLanguage.entries.forEach { assertTrue(!TranslationCatalog.isRetired(TranslationCatalog.defaultFor(it)), "$it") }
    }

    @Test
    fun rowwadTurkishAndUzbekAreRetired() {
        // Rowwad: Salafi literal reading of the attributes, owner decision 2026-11-30.
        listOf("qe:turkish_rwwad", "qe:uzbek_rwwad").forEach { key ->
            val edition = assertNotNull(TranslationCatalog.byKey(key), key)
            assertTrue(TranslationCatalog.isRetired(edition), key)
            assertTrue(TranslationCatalog.offered().none { it.key == key }, key)
        }
    }

    @Test
    fun diyanetOzturkAndPorokhovaAreRetiredAndTheDefaultsAreQuranEnc() {
        // 19:58 of Diyanet is a confirmed error; Ozturk and Porokhova are not of an authoritative body (AGENTS.md).
        listOf("tr.diyanet", "tr.ozturk", "ru.porokhova", "ru.krachkovsky", "ru.sablukov").forEach { key ->
            val edition = assertNotNull(TranslationCatalog.byKey(key), key)
            assertTrue(TranslationCatalog.isRetired(edition), key)
            assertTrue(TranslationCatalog.offered().none { it.key == key }, key)
        }
        assertEquals(TranslationOrigin.QURAN_ENC, TranslationCatalog.defaultFor(AppLanguage.TR).origin)
        assertEquals(TranslationOrigin.QURAN_ENC, TranslationCatalog.defaultFor(AppLanguage.RU).origin)
        assertEquals("qe:turkish_shahin", TranslationCatalog.defaultFor(AppLanguage.TR).key)
        assertEquals("qe:russian_rwwad", TranslationCatalog.defaultFor(AppLanguage.RU).key)
    }
}
