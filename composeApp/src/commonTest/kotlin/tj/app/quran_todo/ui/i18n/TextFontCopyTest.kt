package tj.app.quran_todo.ui.i18n

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.theme.ReadingFontStyle
import tj.app.quran_todo.ui.settings.TextPresetId
import tj.app.quran_todo.ui.settings.TextPresets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** «Текст и шрифт» (2026-12-02): every language names every ladder step and every font, and the named steps match the presets. */
class TextFontCopyTest {
    @Test
    fun everyStepAndFontHasWords() {
        for (language in AppLanguage.entries) {
            val f = settingsFormCopy(language)
            val steps = TextPresets.ladder.indices.map { f.ladderName(it) }
            assertEquals(TextPresets.ladder.size, steps.toSet().size, "$language: ladder names must differ")
            assertTrue(steps.all { it.isNotBlank() }, "$language: blank ladder name")
            for ((index, id) in TextPresets.ladderAnchors) {
                assertEquals(f.presetName(id), f.ladderName(index), "$language: step $index must be called like preset $id")
            }
            for (style in ReadingFontStyle.entries) {
                assertTrue(f.fontName(style).isNotBlank() && f.fontHint(style).isNotBlank(), "$language: $style")
                assertTrue(f.fontName(style).length <= 12, "$language: font name too long for a tile: ${f.fontName(style)}")
            }
            assertEquals(f.presetName(TextPresetId.NORMAL), f.ladderName(2))
        }
    }
}
