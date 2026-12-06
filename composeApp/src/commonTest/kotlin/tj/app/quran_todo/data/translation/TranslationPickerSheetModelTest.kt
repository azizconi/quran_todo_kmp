package tj.app.quran_todo.data.translation

import kotlinx.coroutines.test.runTest
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.i18n.translationPickerCopy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The new sheet "Translation": chips, the data of the cards, the live example of one ayah, the words. */
class TranslationPickerSheetModelTest {
    private val languages = TextLanguage.all
    private fun editionsIn(language: TextLanguage) = TranslationCatalog.all.filter { it.language == language && !TranslationCatalog.isRetired(it) }

    private fun chips(ui: AppLanguage, chosen: TranslationEdition? = null, tags: List<String> = emptyList(), region: String? = null) =
        TranslationPickerModel.chips(ui, chosen, tags, region, languages, ::editionsIn)

    @Test
    fun chipsStartWithTheInterfaceLanguageThenTheChosenOneThenThePhone() {
        val german = TranslationCatalog.byKey("qe:german_bubenheim")!!
        val result = chips(AppLanguage.TR, chosen = german, tags = listOf("fr-FR"))
        assertEquals(listOf("tr", "de", "fr"), result.chips.map { it.language.code })
        assertEquals("de", result.active.code, "the language of the chosen edition is open")
        assertEquals(languages.size, result.allCount)
    }

    @Test
    fun theInterfaceLanguageIsOpenWhenNothingElseIsChosen() {
        val result = chips(AppLanguage.RU)
        assertEquals(listOf("ru"), result.chips.map { it.language.code })
        assertEquals("ru", result.active.code)
        assertTrue(result.chips.all { it.editionCount > 0 })
    }

    @Test
    fun everyOfferedEditionHasPresentationData() {
        val styles = EditionStyle.entries.toSet()
        for (edition in TranslationCatalog.offered()) {
            val data = TranslationPresentation.of(edition)
            assertTrue(data.style in styles)
            assertTrue(data.cover ushr 24 == 0xFFL, "opaque cover of ${edition.key}")
            for (ui in AppLanguage.entries) {
                assertTrue(TranslationPresentation.styleLabel(data.style, ui).isNotBlank())
                assertTrue(data.madeBy.of(ui).isNotBlank(), "${edition.key} made by")
                assertTrue(data.reviewedBy.of(ui).isNotBlank(), "${edition.key} reviewed by")
                assertTrue(data.reads.of(ui).isNotBlank(), "${edition.key} reads")
                assertTrue(TranslationPresentation.initial(edition, ui).isNotBlank())
            }
        }
    }

    @Test
    fun theFiveBundledEditionsHaveEntriesOfTheirOwn() {
        val green = 0xFF0E6B52L
        TranslationCatalog.defaultKeys.forEach { key ->
            assertEquals(green, TranslationPresentation.of(TranslationCatalog.byKey(key)!!).cover, key)
        }
        // A catalog edition without an entry gets the same cover every time.
        val wave = TranslationCatalog.byKey("qe:german_bubenheim")!!
        assertEquals(TranslationPresentation.of(wave).cover, TranslationPresentation.of(wave).cover)
    }

    @Test
    fun theReportGoesToQuranEncForItsEditionsAndByMailForTheOthers() {
        val enc = TranslationCatalog.byKey("qe:tajik_arifi")!!
        assertEquals("https://quranenc.com/en/browse/tajik_arifi/1/5", TranslationPresentation.reportUrl(enc, 1, 5, AppLanguage.EN))
        val usmani = TranslationCatalog.byKey("qc:84")!!
        val mail = TranslationPresentation.reportUrl(usmani, 1, 5, AppLanguage.EN)
        assertNotNull(mail)
        assertTrue(mail.startsWith("mailto:"))
        assertTrue("qc%3A84" in mail && "1%3A5" in mail)
    }

    @Test
    fun theLineOfTheExampleLeavesOutFootnoteMarksAndNothingElse() {
        assertEquals("[Парвардигоро] Танҳо Туро", AyahPreviewSource.withoutMarks("[Парвардигоро] Танҳо Туро[1]"))
        assertEquals("Allah, the Lord", AyahPreviewSource.withoutMarks("Allah[12], the Lord"))
        assertEquals("a [and] b", AyahPreviewSource.withoutMarks("a [and] b"))
    }

    @Test
    fun theThreeSourcesAnswerInTheirOwnShapes() {
        assertEquals("T1", AyahPreviewSource.parseQuranEnc("""{"result":{"id":"5","sura":"1","aya":"5","translation":"T1","footnotes":""}}"""))
        assertEquals("T2", AyahPreviewSource.parseAlquranCloud("""{"code":200,"data":{"number":5,"text":"T2","edition":{}}}"""))
        assertEquals("T3 x", AyahPreviewSource.parseQuranCom("""{"translations":[{"resource_id":84,"text":"T3<sup foot_note=\"1\">1</sup> x"}]}"""))
        assertNull(AyahPreviewSource.parseQuranEnc("not json"))
        assertNull(AyahPreviewSource.parseQuranCom("""{"translations":[]}"""))
    }

    @Test
    fun theExampleComesFromThePhoneFirstAndIsKeptInMemory() = runTest {
        var remoteCalls = 0
        val source = AyahPreviewSource(
            local = { edition, _, _ -> if (edition.key == "qc:84") "local text" else null },
            remote = { _, _, _ -> remoteCalls++; "remote text" },
        )
        val bundled = TranslationCatalog.byKey("qc:84")!!
        val other = TranslationCatalog.byKey("qe:german_bubenheim")!!
        assertEquals("local text", source.load(bundled, 1, 5).text)
        assertEquals(0, remoteCalls)
        assertEquals("remote text", source.load(other, 1, 5).text)
        assertEquals("remote text", source.load(other, 1, 5).text)
        assertEquals(1, remoteCalls, "the second time it is from memory")
        assertEquals("remote text", source.load(other, 1, 6).text)
        assertEquals(2, remoteCalls, "another ayah is another request")
    }

    @Test
    fun withoutNetworkTheExampleSaysSoAndAsksAgainNextTime() = runTest {
        var online = false
        val source = AyahPreviewSource(local = { _, _, _ -> null }, remote = { _, _, _ -> if (online) "text" else error("offline") })
        val edition = TranslationCatalog.byKey("qe:german_bubenheim")!!
        val first = source.load(edition, 1, 5)
        assertTrue(first.offline)
        assertNull(first.text)
        online = true
        assertFalse(source.load(edition, 1, 5).offline, "a failure is not remembered")
    }

    @Test
    fun editionCountsFollowTheGrammarOfTheLanguage() {
        val ru = translationPickerCopy(AppLanguage.RU)
        assertEquals("1 издание", ru.editionCount(1))
        assertEquals("3 издания", ru.editionCount(3))
        assertEquals("5 изданий", ru.editionCount(5))
        assertEquals("11 изданий", ru.editionCount(11))
        assertEquals("21 издание", ru.editionCount(21))
        assertEquals("1 edition", translationPickerCopy(AppLanguage.EN).editionCount(1))
        assertEquals("2 editions", translationPickerCopy(AppLanguage.EN).editionCount(2))
        assertEquals("Все языки · 24", ru.allLanguagesLabel(24))
        assertEquals("3 издания · выбран", ru.tileCount(3, true))
    }

    @Test
    fun everyLanguageOfTheInterfaceHasEveryWord() {
        AppLanguage.entries.forEach { ui ->
            val copy = translationPickerCopy(ui)
            listOf(
                copy.title, copy.close, copy.done, copy.back, copy.noNetwork, copy.inApp, copy.downloaded, copy.downloading, copy.selected,
                copy.aboutButton, copy.aboutTitle, copy.selectedNow, copy.madeBy, copy.reviewedBy, copy.reads, copy.source, copy.readWith,
                copy.report, copy.languagesTitle, copy.languageSearch, copy.forYou, copy.allLanguages, copy.selectedMark,
            ).forEach { assertTrue(it.isNotBlank(), "$ui") }
            assertTrue("{host}" !in copy.sourceLine("tanzil.net", true) && "tanzil.net" in copy.sourceLine("tanzil.net", false))
            assertTrue("{surah}" !in copy.soundsLikeLabel("X", "2–4") && "{range}" !in copy.soundsLikeLabel("X", "2–4"))
        }
    }
}
