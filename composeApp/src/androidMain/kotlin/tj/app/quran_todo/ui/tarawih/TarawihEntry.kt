package tj.app.quran_todo.ui.tarawih

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.koin.compose.koinInject
import tj.app.quran_todo.season.IslamicCalendar
import tj.app.quran_todo.season.Season
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.i18n.rememberSeasonUiCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * True while Taraweeh with me is offered: Shaaban, Ramadan and the three days of Eid (the same window as iOS `SeasonWindows.tarawihIsOpen`).
 * [epochDay] is today as the plan sees it (the debug build may move it).
 */
@Composable
fun rememberTarawihIsOpen(epochDay: Int): Boolean {
    val calendar = koinInject<IslamicCalendar>()
    return remember(calendar, epochDay) {
        epochDay > 0 && calendar.seasonsOn(epochDay).any { it is Season.Ramadan || it is Season.Shaaban || it is Season.EidFitr }
    }
}

/** The way into the Taraweeh screen from the khatm: a moon, the title and a line, as on iOS. */
@Composable
fun TarawihRow(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val copy = rememberSeasonUiCopy()
    val colors = QhTheme.colors
    QhCard(modifier.fillMaxWidth(), onClick = tracked("tarawih_row_open", onOpen)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(QhSpacing.x3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = colors.gold, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                Text(copy.tarawihTitle, style = QhTheme.type.title2, color = colors.ink)
                Text(copy.tarawihRowSubtitle, style = QhTheme.type.callout, color = colors.inkSecondary)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.inkTertiary, modifier = Modifier.size(24.dp))
        }
    }
}
