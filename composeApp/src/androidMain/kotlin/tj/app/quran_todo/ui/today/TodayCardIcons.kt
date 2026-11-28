package tj.app.quran_todo.ui.today

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.ui.graphics.vector.ImageVector

/** The leading icon of a card of the Today screen (the cards themselves and the picture of the screen on "Your screen is ready"). */
internal fun todayCardIcon(card: TodayCardId): ImageVector = when (card) {
    TodayCardId.CONTINUE -> Icons.AutoMirrored.Rounded.MenuBook
    TodayCardId.KHATM -> Icons.Rounded.CalendarMonth
    TodayCardId.MEANING_FEED -> Icons.Rounded.AutoStories
    TodayCardId.DAY_AYAH -> Icons.Rounded.Lightbulb
    TodayCardId.LESSON -> Icons.Rounded.School
    TodayCardId.PLAN -> Icons.Rounded.Flag
    TodayCardId.REVIEW -> Icons.Rounded.Repeat
    TodayCardId.PROGRESS -> Icons.Rounded.Timeline
    TodayCardId.NOTES -> Icons.Rounded.EditNote
    TodayCardId.MY_SURAHS -> Icons.AutoMirrored.Rounded.MenuBook
    TodayCardId.LISTEN -> Icons.Rounded.Headphones
}
