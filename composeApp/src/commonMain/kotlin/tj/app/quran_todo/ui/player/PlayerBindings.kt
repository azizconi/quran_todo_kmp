package tj.app.quran_todo.ui.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.koin.core.scope.Scope
import tj.app.quran_todo.common.audio.AyahInterlude
import tj.app.quran_todo.common.audio.TranslationInterlude
import tj.app.quran_todo.common.audio.TranslationVoice
import tj.app.quran_todo.common.i18n.LanguageStorage
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.domain.repository.QuranReferenceRepository
import tj.app.quran_todo.ui.playback.PlaybackController
import tj.app.quran_todo.ui.state.UiPrefs

/**
 * Keeps the playback hook in step with the switch «после аята читать перевод»: the hook is on the controller while the switch is on and
 * is taken off when it goes off, so the audio session takes its old path when nobody asked for the voice.
 */
class TranslationInterludeLink(
    switch: StateFlow<Boolean>,
    interlude: AyahInterlude,
    controller: PlaybackController,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) {
    init {
        scope.launch { switch.collect { on -> controller.setInterlude(if (on) interlude else null) } }
    }
}

/**
 * Called by the platform when it makes the one [PlaybackController] (a Koin `single`): the translation voice is wired to it at once, so
 * the switch works also when the first sound of a session is started by the reader or the feed, not by the sheet of the player.
 */
fun Scope.installTranslationInterlude(controller: PlaybackController) {
    val voice = get<TranslationVoice>()
    val interlude = TranslationInterlude(
        voice = voice,
        language = { LanguageStorage.getSavedLanguage() ?: LanguageStorage.getDeviceLanguage() },
        translationOf = { surah, language ->
            TranslationInterlude.byAyahInSurah(
                surah,
                get<QuranReferenceRepository>().getAyahTranslations(surah, language, QuranFacts.ayahCount(surah)),
            )
        },
    )
    TranslationInterludeLink(get<UiPrefs>().readTranslationAfter, interlude, controller)
}
