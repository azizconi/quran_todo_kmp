package tj.app.quran_todo.ui.hifz

import tj.app.quran_todo.ui.state.HifzHintMode

/** The row state of the ayah [inSurah] of [session]; the drill of the difficult ayahs draws its one hidden ayah with it too. */
internal fun rowStateOf(session: HifzSession, inSurah: Int, hintMode: HifzHintMode, host: RecallHost): HifzRowState {
    val phase = session.phaseOf(inSurah)
    val item = session.itemOf(inSurah)
    return HifzRowState(
        phase = phase,
        revealed = phase == HifzPhase.Current && session.revealed,
        mark = if (phase == HifzPhase.Done) item?.mark else null,
        justMarked = phase == HifzPhase.Done && session.items.getOrNull(session.index - 1)?.inSurah == inSurah,
        hintMode = hintMode,
        peeked = if (phase == HifzPhase.Current) item?.peeked.orEmpty() else emptySet(),
        animateIn = false,
        copy = host.copy,
        host = host,
        position = session.positionOf(inSurah) ?: -1,
    )
}
