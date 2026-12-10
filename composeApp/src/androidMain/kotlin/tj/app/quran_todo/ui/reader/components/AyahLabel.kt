package tj.app.quran_todo.ui.reader.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tj.app.quran_todo.data.database.entity.todo.AyahTodoStatus
import tj.app.quran_todo.ui.theme.QhTheme
import tj.app.quran_todo.ui.theme.tabular

/**
 * The place of an ayah in plain digits ("94:5") above its text, in the views that show the translation. Other Quran apps put the
 * verse key in a small outlined box above the Arabic and leave the end sign in the line as the mushaf prints it; this is the same
 * idea in our palette: a capsule with a thin outline and no fill. The colour carries the [status] of the ayah, and a [weak] ayah
 * gets a small dot after the capsule. It is decorative for TalkBack: the row already announces the ayah.
 */
@Composable
internal fun AyahLabel(
    text: String,
    status: AyahTodoStatus?,
    weak: Boolean,
    modifier: Modifier = Modifier,
    /** M5 mode "Color": the capsule gets the fill of the group and its number the ink. */
    similarInk: Color? = null,
    similarFill: Color? = null,
) {
    val colors = QhTheme.colors
    val textColor = similarInk ?: when (status) {
        AyahTodoStatus.LEARNED -> colors.learned
        AyahTodoStatus.LEARNING -> colors.learning
        null -> colors.inkSecondary
    }
    val outline = similarInk ?: when (status) {
        AyahTodoStatus.LEARNED -> colors.learned
        AyahTodoStatus.LEARNING -> colors.learning
        null -> colors.gold.copy(alpha = 0.45f)
    }
    Row(modifier.clearAndSetSemantics { }, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = QhTheme.type.label.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold).tabular(),
            color = textColor,
            modifier = Modifier
                .then(if (similarFill != null) Modifier.background(similarFill, CircleShape) else Modifier)
                .border(BorderStroke(1.dp, outline), CircleShape)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
        if (weak) {
            Spacer(Modifier.width(6.dp))
            Spacer(Modifier.size(6.dp).background(colors.due, CircleShape))
        }
    }
}
