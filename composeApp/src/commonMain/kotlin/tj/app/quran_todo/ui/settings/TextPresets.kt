package tj.app.quran_todo.ui.settings

import tj.app.quran_todo.common.settings.ReadingSizes
import tj.app.quran_todo.ui.state.UI_TEXT_STEP_MAX

/** The three quick choices of "Text and font" (and of the first-run step): one tap sets the app text step and both reading sizes. */
enum class TextPresetId { NORMAL, LARGE, EXTRA_LARGE }

/**
 * One preset: [uiStep] is `UiPrefs.uiTextStep`, [arabic] the Arabic size in text mode ([ReadingSizes]), [translation] the size of the
 * translation. The same values on Android, iOS and the onboarding (UX26-I).
 */
data class TextPreset(val id: TextPresetId, val uiStep: Int, val arabic: Int, val translation: Int)

object TextPresets {
    val NORMAL = TextPreset(TextPresetId.NORMAL, uiStep = 0, arabic = ReadingSizes.DEFAULT, translation = ReadingSizes.TRANSLATION_DEFAULT)
    val LARGE = TextPreset(TextPresetId.LARGE, uiStep = 2, arabic = 40, translation = 22)
    val EXTRA_LARGE = TextPreset(TextPresetId.EXTRA_LARGE, uiStep = 4, arabic = 52, translation = 28)

    /** In the order the buttons are shown. */
    val all: List<TextPreset> = listOf(NORMAL, LARGE, EXTRA_LARGE)

    fun of(id: TextPresetId): TextPreset = all.first { it.id == id }

    /** The preset whose three values are exactly these, or null (the person tuned the sliders by hand): nothing is highlighted then. */
    fun match(uiStep: Int, arabic: Int, translation: Int): TextPreset? =
        all.firstOrNull { it.uiStep == uiStep && it.arabic == arabic && it.translation == translation }

    /** True when every value of every preset fits its range (checked by the test). */
    internal fun valid(): Boolean = all.all {
        it.uiStep in 0..UI_TEXT_STEP_MAX &&
            it.arabic in ReadingSizes.MIN..ReadingSizes.MAX &&
            it.translation in ReadingSizes.TRANSLATION_MIN..ReadingSizes.TRANSLATION_MAX
    }
}
