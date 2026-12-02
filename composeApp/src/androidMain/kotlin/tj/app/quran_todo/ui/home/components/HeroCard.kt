package tj.app.quran_todo.ui.home.components

import tj.app.quran_todo.ui.home.ContinueUi
import tj.app.quran_todo.ui.i18n.HomeCopy

// Stage 3: the hero card of the Quran tab is gone (the two big buttons «Читать» / «Листать» replaced it); only the line of the
// «Continue» card of the Today tab is left here.

/**
 * The line under the title of the «Continue» card: "Ayah 255 of 286" once a reading position exists; for a person who
 * never read anything, the meaning of Al-Fatihah's name and its length.
 */
internal fun heroPositionText(item: ContinueUi, copy: HomeCopy): String =
    if (item.isFresh) {
        listOf(item.translatedName, copy.ayahCount(item.ayahCount)).filter { it.isNotBlank() }.joinToString(" · ")
    } else {
        copy.ayahOf(item.ayah, item.ayahCount)
    }
