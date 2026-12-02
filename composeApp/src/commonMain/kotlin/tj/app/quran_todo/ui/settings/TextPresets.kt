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

    /**
     * The fine scale of the first-run size page (owner 2026-12-01: three choices are not enough): nine steps from a little smaller than
     * Normal to the largest size the reader allows. Normal, Large and Extra large are steps 2, 4 and 6, so a person who stops on one of
     * them gets exactly that preset (and its name).
     */
    val ladder: List<TextPreset> = listOf(
        TextPreset(TextPresetId.NORMAL, uiStep = 0, arabic = 24, translation = 14),
        TextPreset(TextPresetId.NORMAL, uiStep = 0, arabic = 28, translation = 16),
        NORMAL,
        TextPreset(TextPresetId.LARGE, uiStep = 1, arabic = 36, translation = 20),
        LARGE,
        TextPreset(TextPresetId.EXTRA_LARGE, uiStep = 3, arabic = 46, translation = 25),
        EXTRA_LARGE,
        TextPreset(TextPresetId.EXTRA_LARGE, uiStep = 5, arabic = 60, translation = 32),
        TextPreset(TextPresetId.EXTRA_LARGE, uiStep = 5, arabic = ReadingSizes.MAX, translation = 36),
    )

    /** The steps of [ladder] that carry a name, with that name: Normal, Large, Extra large. */
    val ladderAnchors: Map<Int, TextPresetId> = mapOf(2 to TextPresetId.NORMAL, 4 to TextPresetId.LARGE, 6 to TextPresetId.EXTRA_LARGE)

    /** The step of [ladder] with exactly these values, or else the nearest one by the Arabic size (sizes tuned in the settings). */
    fun ladderIndex(uiStep: Int, arabic: Int, translation: Int): Int =
        ladder.indexOfFirst { it.uiStep == uiStep && it.arabic == arabic && it.translation == translation }
            .takeIf { it >= 0 }
            ?: ladder.indices.minBy { kotlin.math.abs(ladder[it].arabic - arabic) }

    /** True when every step of [ladder] fits its range and grows (checked by the test). */
    internal fun ladderValid(): Boolean =
        ladder.all {
            it.uiStep in 0..UI_TEXT_STEP_MAX &&
                it.arabic in ReadingSizes.MIN..ReadingSizes.MAX &&
                it.translation in ReadingSizes.TRANSLATION_MIN..ReadingSizes.TRANSLATION_MAX
        } && ladder.zipWithNext().all { (a, b) -> b.arabic > a.arabic && b.translation > a.translation && b.uiStep >= a.uiStep }
}
