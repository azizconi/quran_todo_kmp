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
    fun theDefaultOfANewInstallIsTheBundledEditionOfTheLanguage() {
        val expected = mapOf(
            AppLanguage.EN to "qc:84",
            AppLanguage.RU to "ru.muntahab",
            AppLanguage.TR to "qe:turkish_shahin",
            AppLanguage.TG to "qe:tajik_arifi",
            AppLanguage.UZ to "qe:uzbek_sadiq",
        )
        expected.forEach { (language, key) ->
            val edition = TranslationCatalog.defaultFor(language)
            assertEquals(key, edition.key)
            assertEquals(language, edition.appLanguage)
            assertTrue(edition.isDefault)
            assertEquals(1, TranslationCatalog.editionsOf(language).count { it.isDefault })
            assertTrue(edition.key in TranslationCatalog.bundledKeys)
        }
        assertEquals(expected.values.toSet(), TranslationCatalog.defaultKeys)
        // Kalam Sharif is only at Tanzil (no API for one surah): it ships inside the app too, and is no default.
        assertEquals(expected.values.toSet() + "ru.kalam", TranslationCatalog.bundledKeys)
        // The Cyrillic Uzbek edition is marked in the sheet.
        assertEquals(TranslationScript.CYRILLIC, TranslationCatalog.defaultFor(AppLanguage.UZ).script)
        assertEquals(TranslationOrigin.QURAN_COM, TranslationCatalog.defaultFor(AppLanguage.EN).origin)
        assertEquals(TranslationOrigin.ALQURAN_CLOUD, TranslationCatalog.defaultFor(AppLanguage.RU).origin)
    }

    @Test
    fun theDefaultComesFirstAndTheSecondEditionsThatPassedTheChecksFollow() {
        // Owner decision 2026-12-01: no edition with a Salafi reading of the attributes of Allah. 2026-12-06: second editions that passed
        // the four gates of AGENTS.md (docs/redesign/TRANSLATION_QUALITY.md) are offered after the default; Tajik has only one.
        val expected = mapOf(
            AppLanguage.EN to listOf("qc:84", "qc:85", "en.yusufali"),
            AppLanguage.RU to listOf("ru.muntahab", "ru.kalam"),
            AppLanguage.TR to listOf("qe:turkish_shahin", "tr"),
            AppLanguage.TG to listOf("qe:tajik_arifi"),
            AppLanguage.UZ to listOf("qe:uzbek_sadiq", "qe:uzbek_mansour"),
        )
        AppLanguage.entries.forEach { language ->
            assertEquals(expected.getValue(language), TranslationCatalog.editionsOf(language).map { it.key }, "$language")
            assertEquals(TranslationCatalog.defaultFor(language).key, TranslationCatalog.editionsOf(language).first().key, "$language: default first")
        }
    }

    @Test
    fun germanAndFrenchKeepOneEditionAfterTheOwnerDecision() {
        fun keys(code: String) = TranslationCatalog.editionsIn(TextLanguage.byCode(code)!!).map { it.key }
        // Owner decision 2026-12-06: Zaidan and Rashid Maach are in the catalog (their keys resolve) but not offered.
        assertEquals(listOf("qe:german_bubenheim"), keys("de"))
        assertEquals(listOf("qe:french_hameedullah"), keys("fr"))
        assertTrue(TranslationCatalog.isRetired(TranslationCatalog.byKey("de.zaidan")!!))
        assertTrue(TranslationCatalog.isRetired(TranslationCatalog.byKey("qe:french_rashid")!!))
        // Not added: Mita (ja) has scan artifacts and Ma Zhonggang (zh) has misplaced blocks of text (TRANSLATION_QUALITY.md, 2026-12-06).
        assertEquals(listOf("qe:japanese_saeedsato"), keys("ja"))
        assertEquals(listOf("qe:chinese_suliman"), keys("zh"))
        assertNull(TranslationCatalog.byKey("ja.japanese"))
        assertNull(TranslationCatalog.byKey("zh.mazhonggang"))
    }

    @Test
    fun theSecondEditionsComeFromTheirOwnSourcesAndHaveCoversOfTheirOwnInTheLanguage() {
        mapOf(
            "qc:85" to TranslationOrigin.QURAN_COM, "en.yusufali" to TranslationOrigin.ALQURAN_CLOUD, "tr" to TranslationOrigin.ALQURAN_CLOUD,
            "qe:uzbek_mansour" to TranslationOrigin.QURAN_ENC, "ru.kalam" to TranslationOrigin.TANZIL,
            "de.zaidan" to TranslationOrigin.ALQURAN_CLOUD, "qe:french_rashid" to TranslationOrigin.QURAN_ENC,
        ).forEach { (key, origin) -> assertEquals(origin, TranslationCatalog.byKey(key)?.origin, key) }
        // No two editions of a language share a cover.
        TranslationCatalog.offered().groupBy { it.language }.forEach { (language, editions) ->
            val covers = editions.map { TranslationPresentation.of(it).cover }
            assertEquals(covers.size, covers.toSet().size, "${language.code}: $covers")
        }
    }

    @Test
    fun kalamShowsTheFatihaOfItsSourceUnderTheStandardAyahs() {
        // docs/redesign/TRANSLATION_PICKER_PLAN.md section 7: standard 1:1 has no text, 1:2..1:6 are its 1:1..1:5, 1:7 is its 1:6 and 1:7.
        val remap = assertNotNull(TranslationCatalog.byKey("ru.kalam")?.ayahRemap)
        assertEquals(1, remap.surah)
        assertEquals(emptyList(), remap.sourcesOf(1))
        assertEquals((2..6).map { listOf(it - 1) }, (2..6).map { remap.sourcesOf(it) })
        assertEquals(listOf(6, 7), remap.sourcesOf(7))
        assertEquals(listOf(1), remap.emptyAyahs(7))
        // Only this edition and this surah are mapped.
        assertEquals(listOf("ru.kalam"), TranslationCatalog.all.filter { it.ayahRemap != null }.map { it.key })
    }

    @Test
    fun everyRetiredEditionOfTheFiveLanguagesIsKnownAndMovesToTheDefaultOfItsLanguage() {
        val retired = listOf(
            "qe:russian_rwwad", "ru", "ru.abuadel", "ru.osmanov", "ru.porokhova", "ru.krachkovsky", "ru.sablukov",
            "qe:english_saheeh", "en", "en.hilali", "en.pickthall", "en.itani", "en.asad",
            "tr.diyanet", "tr.ozturk", "tr.vakfi", "tr.ates", "tr.bulac", "tr.golpinarli", "tr.yildirim", "tr.yuksel",
            "qc:210", "qc:124", "qe:turkish_shaban", "qe:turkish_rwwad",
            "tg", "qc:139",
            "uz", "qe:uzbek_rwwad",
        )
        retired.forEach { key ->
            val edition = assertNotNull(TranslationCatalog.byKey(key), "$key still resolves")
            assertTrue(TranslationCatalog.isRetired(edition), key)
            var stored: String? = """{"${edition.appLanguage!!.code}":"$key"}"""
            val store = TranslationChoiceStore(read = { stored }, write = { stored = it })
            val moved = store.moveRetiredChoices()
            assertEquals(mapOf(edition.appLanguage!!.code to key), moved, key)
            assertEquals(TranslationCatalog.defaultFor(edition.appLanguage!!).key, store.editionFor(edition.appLanguage!!).key, key)
        }
        // Everything of the five languages that is not retired is a default or a second edition that passed the checks (2026-12-06).
        val kept = TranslationCatalog.all.filter { it.appLanguage != null && !TranslationCatalog.isRetired(it) }.map { it.key }.toSet()
        assertEquals(
            AppLanguage.entries.map { TranslationCatalog.defaultFor(it).key }.toSet() +
                setOf("qc:85", "en.yusufali", "tr", "qe:uzbek_mansour", "ru.kalam"),
            kept,
        )
    }

    @Test
    fun theSecondEditionsAreOutOfTheRetiredListAndOtherMigrationsStillWork() {
        listOf("qc:85", "en.yusufali", "tr", "qe:uzbek_mansour").forEach { key ->
            assertTrue(key !in TranslationCatalog.retiredKeys, key)
            val edition = assertNotNull(TranslationCatalog.byKey(key), key)
            assertTrue(!TranslationCatalog.isRetired(edition), key)
            assertTrue(edition in TranslationCatalog.offered(), key)
            // A saved choice of it is kept, not moved to the default.
            var stored: String? = """{"${edition.appLanguage!!.code}":"$key"}"""
            val store = TranslationChoiceStore(read = { stored }, write = { stored = it })
            assertTrue(store.moveRetiredChoices().isEmpty(), key)
            assertEquals(key, store.editionFor(edition.appLanguage!!).key)
        }
        // The retired ones next to them are moved as before.
        listOf("en.pickthall", "tr.diyanet", "uz", "ru.osmanov").forEach { key ->
            assertTrue(key in TranslationCatalog.retiredKeys, key)
        }
    }

    @Test
    fun theLegacyCacheKeysOfTheFiveLanguagesStillResolveAndMigrateToTheDefault() {
        AppLanguage.entries.forEach { language ->
            val legacy = TranslationCatalog.legacyDefaultFor(language)
            assertEquals(language.code, legacy.key)
            // Elmalili ("tr") passed the checks of 2026-12-06 and is offered again as the second Turkish edition.
            assertEquals(language != AppLanguage.TR, TranslationCatalog.isRetired(legacy), legacy.key)
            assertTrue(!legacy.isDefault)
        }
    }

    @Test
    fun bothPlatformsOfferExactlyTheSameEditions() {
        val android = TranslationCatalog.offered(tj.app.quran_todo.sources.SourceProfile.Open).map { it.key }
        val ios = TranslationCatalog.offered(tj.app.quran_todo.sources.SourceProfile(licensed = true)).map { it.key }
        assertEquals(android, ios)
        assertTrue("ru.muntahab" in ios && "qc:84" in ios)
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
                TranslationOrigin.TANZIL -> edition.remoteId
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
    fun theUzbekLegacyDefaultIsLatinAndTheOfferedEditionIsMarkedCyrillic() {
        val legacy = TranslationCatalog.legacyDefaultFor(AppLanguage.UZ)
        assertEquals(TranslationScript.LATIN, legacy.script)
        assertTrue(legacy.scriptDiffersFromInterface.not())
        val editions = TranslationCatalog.editionsOf(AppLanguage.UZ)
        assertEquals(listOf("qe:uzbek_sadiq", "qe:uzbek_mansour"), editions.map { it.key })
        editions.forEach { offered ->
            assertEquals(TranslationScript.CYRILLIC, offered.script, offered.key)
            assertTrue(offered.scriptDiffersFromInterface, "the sheet says \"Cyrillic\" next to ${offered.key}")
        }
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
                "russian_rwwad", "english_saheeh", "french_rashid",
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
    fun theRemoteIdsOfTheOfferedEditionsAreTheOnesTheSourcesKnow() {
        assertEquals(listOf("ru.muntahab", "ru.kalam"), TranslationCatalog.editionsOf(AppLanguage.RU).map { it.remoteId })
        assertEquals(listOf("turkish_shahin", "tr.yazir"), TranslationCatalog.editionsOf(AppLanguage.TR).map { it.remoteId })
        assertEquals(listOf("tajik_arifi"), TranslationCatalog.editionsOf(AppLanguage.TG).map { it.remoteId })
        assertEquals(listOf("uzbek_sadiq", "uzbek_mansour"), TranslationCatalog.editionsOf(AppLanguage.UZ).map { it.remoteId })
        assertEquals(listOf("84", "85", "en.yusufali"), TranslationCatalog.editionsOf(AppLanguage.EN).map { it.remoteId })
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
        assertNotNull(TranslationCatalog.otherLanguages(AppLanguage.RU).firstOrNull { it.key == "qc:84" }, "Taqi Usmani is offered to a Russian interface")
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
    fun diyanetOzturkAndPorokhovaAreRetired() {
        // 19:58 of Diyanet is a confirmed error; Ozturk and Porokhova are not of an authoritative body (AGENTS.md).
        listOf("tr.diyanet", "tr.ozturk", "ru.porokhova", "ru.krachkovsky", "ru.sablukov").forEach { key ->
            val edition = assertNotNull(TranslationCatalog.byKey(key), key)
            assertTrue(TranslationCatalog.isRetired(edition), key)
            assertTrue(TranslationCatalog.offered().none { it.key == key }, key)
        }
        assertEquals(TranslationOrigin.QURAN_ENC, TranslationCatalog.defaultFor(AppLanguage.TR).origin)
        assertEquals("qe:turkish_shahin", TranslationCatalog.defaultFor(AppLanguage.TR).key)
        assertEquals("ru.muntahab", TranslationCatalog.defaultFor(AppLanguage.RU).key)
    }
}
