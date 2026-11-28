package tj.app.quran_todo.ui.today

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.i18n.TodayCopy
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** The one-time tip under the cards (shown from the third distinct day of use until it is closed). */
@Composable
internal fun TodayTip(copy: TodayCopy, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QhTheme.colors
    QhCard(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = copy.tipText,
                style = QhTheme.type.callout,
                color = colors.inkSecondary,
                modifier = Modifier.weight(1f).padding(top = QhSpacing.x3),
            )
            IconButton(onClick = onClose, modifier = Modifier.size(QhSpacing.minTouch)) {
                Icon(Icons.Rounded.Close, contentDescription = copy.tipClose, tint = colors.inkTertiary, modifier = Modifier.size(20.dp))
            }
        }
    }
}
