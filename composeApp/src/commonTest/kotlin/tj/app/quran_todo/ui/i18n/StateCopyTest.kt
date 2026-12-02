package tj.app.quran_todo.ui.i18n

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.states.StateCatalog
import tj.app.quran_todo.ui.states.StateKind
import tj.app.quran_todo.ui.states.StateScreen
import tj.app.quran_todo.ui.undo.UndoKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The new texts of phase 5 (states, "Undo", share cards, welcome, consent): five languages, no blanks, no banned words. */
class StateCopyTest {
    // The owner forbids "free, no ads" claims in any form, in all five languages.
    private val banned = listOf(
        Regex("бесплатн", RegexOption.IGNORE_CASE),
        Regex("без рекламы", RegexOption.IGNORE_CASE),
        Regex("\\bfree\\b", RegexOption.IGNORE_CASE),
        Regex("no ads", RegexOption.IGNORE_CASE),
        Regex("ройгон", RegexOption.IGNORE_CASE),
        Regex("бе реклама", RegexOption.IGNORE_CASE),
        Regex("bepul", RegexOption.IGNORE_CASE),
        Regex("reklamsiz", RegexOption.IGNORE_CASE),
        Regex("ücretsiz", RegexOption.IGNORE_CASE),
        Regex("reklamsız", RegexOption.IGNORE_CASE),
        Regex("звезд|звёзд|\\bstars?\\b|yulduz|юлдуз|ситора|yıldız", RegexOption.IGNORE_CASE),
    )

    private fun allTexts(language: AppLanguage): List<String> {
        val copy = stateCopy(language)
        val out = mutableListOf(copy.offline, copy.loadingSlow, copy.undo, copy.searchEmpty("x"), copy.tafsirEmpty("x"), copy.downloadDone("x"), copy.tomorrow("x"))
        for (spec in StateCatalog.all) {
            val text = copy.text(spec.screen, spec.kind) ?: continue
            out += listOfNotNull(text.title, text.message, text.action, text.secondaryAction)
        }
        UndoKind.entries.forEach { out += copy.undoRemoved(it) }
        val share = shareCardCopy(language)
        out += listOf(share.title, share.share, share.chooserTitle, share.failed, share.cardDescription("1:1"), share.source("x"))
        return out
    }

    @Test
    fun everyStateOfTheCatalogHasAWordInEveryLanguage() {
        for (language in AppLanguage.entries) {
            val copy = stateCopy(language)
            for (spec in StateCatalog.all) {
                val text = assertNotNull(copy.text(spec.screen, spec.kind), "$language: no text for ${spec.screen}/${spec.kind}")
                assertTrue(text.title.isNotBlank(), "$language ${spec.screen}/${spec.kind}")
                if (spec.action != null) assertTrue(!text.action.isNullOrBlank(), "$language ${spec.screen}/${spec.kind}: a button needs a label")
                else assertNull(text.action, "$language ${spec.screen}/${spec.kind}: a label without a button")
                if (spec.secondaryAction != null) assertTrue(!text.secondaryAction.isNullOrBlank(), "$language ${spec.screen}/${spec.kind}")
                else assertNull(text.secondaryAction)
                if (text.message != null) assertTrue(text.message.isNotBlank())
            }
        }
    }

    @Test
    fun noBlankStringsAnywhere() {
        for (language in AppLanguage.entries) {
            for (text in allTexts(language)) assertTrue(text.isNotBlank(), "$language has a blank string")
        }
    }

    @Test
    fun noBannedWordsInAnyLanguage() {
        for (language in AppLanguage.entries) {
            val texts = allTexts(language) + consentCopy(language).let { listOf(it.toggle, it.body) } +
                updateWelcomeCopy(language).allTexts()
            for (text in texts) for (word in banned) {
                assertTrue(!word.containsMatchIn(text), "$language: '$text' has the banned '${word.pattern}'")
            }
        }
    }

    @Test
    fun theOfflineSentenceIsThePlanTwoLineWordForWord() {
        assertEquals(
            "Тафсир откроется, когда появится сеть. Текст Корана, перевод и скачанные суры работают без интернета.",
            stateCopy(AppLanguage.RU).offline,
        )
        val tafsir = stateCopy(AppLanguage.RU).text(StateScreen.TAFSIR, StateKind.OFFLINE)!!
        assertEquals(stateCopy(AppLanguage.RU).offline, tafsir.title + ". " + tafsir.message)
        // In every language the whole sentence is the title (no dot at its end) and the message of the tafsir state.
        for (language in AppLanguage.entries) {
            val copy = stateCopy(language)
            val state = copy.text(StateScreen.TAFSIR, StateKind.OFFLINE)!!
            assertEquals(copy.offline, state.title + ". " + state.message, "$language")
        }
    }

    @Test
    fun russianTextsFollowTheCatalogue() {
        val ru = stateCopy(AppLanguage.RU)
        assertEquals("Ваш экран готов. Начнём с Аль-Фатихи", ru.text(StateScreen.TODAY, StateKind.FIRST_TIME)!!.title)
        assertEquals("Изменить экран", ru.text(StateScreen.TODAY, StateKind.EMPTY)!!.action)
        assertEquals("С возвращением. Начнём с повторения", ru.text(StateScreen.TODAY, StateKind.RETURNING)!!.title)
        assertEquals("Открыть Аль-Фатиху", ru.text(StateScreen.BOOKMARKS, StateKind.EMPTY)!!.action)
        assertEquals("Ничего не нашли по «ихлас»", ru.searchEmpty("ихлас"))
        assertEquals("К этому аяту в «ас-Саади» нет комментария", ru.tafsirEmpty("ас-Саади"))
        assertEquals("Завтра — Аль-Мульк 6–10", ru.tomorrow("Аль-Мульк 6–10"))
        assertEquals("Загружаем…", ru.loadingSlow)
        assertEquals("Отменить", ru.undo)
        assertEquals("Закладка удалена", ru.undoRemoved(UndoKind.BOOKMARK))
        assertEquals("Заметка удалена", ru.undoRemoved(UndoKind.NOTE))
        assertEquals("Карточка убрана", ru.undoRemoved(UndoKind.CARD))
        assertEquals("Сура убрана из плана", ru.undoRemoved(UndoKind.PLAN_SURAH))
        assertEquals("Загрузка удалена", ru.undoRemoved(UndoKind.DOWNLOAD))
        assertEquals("Ночь удалена", ru.undoRemoved(UndoKind.TARAWIH_NIGHT))
    }

    @Test
    fun everyKindOfRemovalHasItsOwnLine() {
        for (language in AppLanguage.entries) {
            val copy = stateCopy(language)
            val lines = UndoKind.entries.map { copy.undoRemoved(it) }
            assertEquals(lines.size, lines.toSet().size, "$language: two kinds share a line")
            assertTrue(lines.all { it.isNotBlank() })
        }
    }

    @Test
    fun theArgumentsAreUsed() {
        for (language in AppLanguage.entries) {
            val copy = stateCopy(language)
            assertTrue(copy.searchEmpty("QWERTY").contains("QWERTY"))
            assertTrue(copy.tafsirEmpty("QWERTY").contains("QWERTY"))
            assertTrue(copy.downloadDone("QWERTY").contains("QWERTY"))
            assertTrue(copy.tomorrow("QWERTY").contains("QWERTY"))
            assertTrue(!copy.searchEmpty("q").contains("{"))
        }
    }

    @Test
    fun titlesAreOneShortLine() {
        for (language in AppLanguage.entries) {
            val copy = stateCopy(language)
            for (spec in StateCatalog.all) {
                val text = copy.text(spec.screen, spec.kind)!!
                assertTrue(text.title.length <= 80, "$language ${spec.screen}/${spec.kind}: title is ${text.title.length} characters")
                assertTrue((text.message?.length ?: 0) <= 90, "$language ${spec.screen}/${spec.kind}: message is too long")
            }
        }
    }

    @Test
    fun theConsentLineIsTheOneOfThePlan() {
        assertEquals(false, ConsentCopy.DEFAULT_ON)
        assertEquals(
            "Анонимно: без заметок, текста и имени. Выключить — в Настройках.",
            consentCopy(AppLanguage.RU).body,
        )
        for (language in AppLanguage.entries) {
            val copy = consentCopy(language)
            assertTrue(copy.toggle.isNotBlank() && copy.body.isNotBlank())
            // Two short lines at most: what it never holds, and where to turn it off.
            assertTrue(copy.body.length <= 72, "$language: the consent line is ${copy.body.length} characters")
            assertTrue(copy.body.count { it == '.' } <= 2, "$language: at most two sentences")
        }
    }

    @Test
    fun theWelcomeHasADemoWithShortWordsInEveryLanguage() {
        for (language in AppLanguage.entries) {
            val copy = updateWelcomeCopy(language)
            for (demo in tj.app.quran_todo.ui.update.UpdateDemo.entries) {
                val words = copy.demo(demo)
                assertTrue(words.caption.split(' ').size <= 8, "$language ${demo.name}: one short sentence, at most eight words")
                assertTrue(words.title.isNotBlank() && words.spoken.isNotBlank())
            }
            assertTrue(copy.stepOf(2, 4).contains("2") && copy.stepOf(2, 4).contains("4"))
        }
    }

    @Test
    fun offlineTafsirHasTryAgainFirstAndDownloadForLaterSecondWithoutATrailingDot() {
        val spec = assertNotNull(StateCatalog.spec(StateScreen.TAFSIR, StateKind.OFFLINE))
        assertEquals(tj.app.quran_todo.ui.states.StateAction.RETRY, spec.action)
        assertEquals(tj.app.quran_todo.ui.states.StateAction.DOWNLOAD_FOR_OFFLINE, spec.secondaryAction)
        for (language in AppLanguage.entries) {
            val text = assertNotNull(stateCopy(language).text(StateScreen.TAFSIR, StateKind.OFFLINE))
            assertTrue(!text.title.endsWith("."), "$language: no dot at the end of the title")
            assertTrue(!text.secondaryAction.isNullOrBlank(), language.name)
        }
        val ru = assertNotNull(stateCopy(AppLanguage.RU).text(StateScreen.TAFSIR, StateKind.OFFLINE))
        assertEquals("Попробовать снова", ru.action)
        assertEquals("Скачать тафсир на потом", ru.secondaryAction)
    }

    @Test
    fun emptyNotesSaysWhatTheMockupSays() {
        val ru = assertNotNull(stateCopy(AppLanguage.RU).text(StateScreen.NOTES, StateKind.EMPTY))
        assertEquals("Здесь будут ваши мысли об аятах", ru.title)
        assertEquals("Нажмите на аят во время чтения и выберите «Заметка»", ru.message)
    }

    @Test
    fun theVoiceCheckLinesAreNeutralAndPlain() {
        val ru = readerVoiceCopy(AppLanguage.RU)
        assertEquals("Прочитано верно", ru.markCorrect)
        assertEquals("Сегодня одна проверка — без подписки", ru.freePerDay)
        for (language in AppLanguage.entries) {
            val copy = readerVoiceCopy(language)
            listOf(copy.plusTitle, copy.plusBenefit1Title, copy.plusBenefit2Title, copy.plusBenefit3Title, copy.plusCheckNow, copy.plusLearnMore, copy.limitTitle, copy.limitBody, copy.limitNotNow)
                .forEach { assertTrue(it.isNotBlank(), language.name) }
        }
    }
}
