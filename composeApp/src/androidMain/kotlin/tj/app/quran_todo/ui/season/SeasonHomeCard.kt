package tj.app.quran_todo.ui.season

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import tj.app.quran_todo.season.SeasonActionKind
import tj.app.quran_todo.season.SeasonCard
import tj.app.quran_todo.season.SeasonCardKind
import tj.app.quran_todo.season.SeasonCardViewModel
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.components.QhCardStyle
import tj.app.quran_todo.ui.i18n.rememberSeasonUiCopy
import tj.app.quran_todo.ui.khatm.KhatmViewModel
import tj.app.quran_todo.ui.navigation.Dest
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The card of the season under the lesson (package J): one card at a time, chosen by the date (Ramadan, the ten days of Dhul Hijjah,
 * Friday, the evening...), with one button and a close button that hides it until tomorrow. A card of a khatm goal (the ten days, the
 * Hijri year) makes the plan through [KhatmViewModel.create]; the toast of the plan comes from `KhatmHomeCards`, which shares the view model.
 */
@Composable
internal fun SeasonHomeCard(
    onOpenRamadan: () -> Unit,
    onOpenNights: () -> Unit,
    onOpenLesson: () -> Unit,
    onOpenReader: (Dest.Reader) -> Unit,
    modifier: Modifier = Modifier,
    /** "Ramadan in review" (the Eid card); the hub shows the same row, so it is the fallback. */
    onOpenSummary: () -> Unit = onOpenRamadan,
) {
    val viewModel = koinViewModel<SeasonCardViewModel>()
    val khatm = koinViewModel<KhatmViewModel>()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val copy = rememberSeasonUiCopy()
    val card = ui.card ?: return
    LaunchedEffect(card.id) { viewModel.track("season_card_shown") }

    val act: (() -> Unit)? = if (card.action == SeasonActionKind.NONE) null else {
        {
            viewModel.track("season_card_action")
            when (card.action) {
                SeasonActionKind.OPEN_RAMADAN -> onOpenRamadan()
                SeasonActionKind.OPEN_NIGHTS -> onOpenNights()
                SeasonActionKind.OPEN_SUMMARY -> onOpenSummary()
                SeasonActionKind.OPEN_LESSON -> onOpenLesson()
                SeasonActionKind.OPEN_READER -> onOpenReader(Dest.Reader(surah = card.surah, ayah = card.ayah, origin = "season"))
                SeasonActionKind.CREATE_KHATM -> khatm.create(days = card.days, targetEpochDay = null, fromPage = 1)
                SeasonActionKind.NONE -> Unit
            }
        }
    }
    val colors = QhTheme.colors
    val title = copy.cardTitle(card)
    val body = copy.cardBody(card)
    QhCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = false) { contentDescription = "$title. $body" },
        style = if (card.isFestive()) QhCardStyle.Hero else QhCardStyle.Standard,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(title, style = QhTheme.type.title2, color = colors.ink)
                Spacer(Modifier.height(QhSpacing.x1))
                Text(body, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
            IconButton(onClick = tracked("season_home_card_dismiss", viewModel::dismiss), modifier = Modifier.size(QhSpacing.minTouch)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = copy.dismiss,
                    tint = colors.inkTertiary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        val label = copy.cardAction(card)
        if (act != null && label != null) {
            Spacer(Modifier.height(QhSpacing.x3))
            QhButton(text = label, onClick = tracked("season_home_card_act", act), modifier = Modifier.fillMaxWidth(), size = QhButtonSize.M)
        }
    }
}

/** The greetings of the two Eids, the day of Arafah and the Ramadan cards stand out. */
private fun SeasonCard.isFestive(): Boolean = when (kind) {
    SeasonCardKind.EID_FITR, SeasonCardKind.EID_ADHA, SeasonCardKind.ARAFAH, SeasonCardKind.RAMADAN, SeasonCardKind.LAST_TEN,
    SeasonCardKind.RAMADAN_SOON -> true
    else -> false
}
