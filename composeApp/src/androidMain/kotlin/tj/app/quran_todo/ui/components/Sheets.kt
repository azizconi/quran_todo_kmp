package tj.app.quran_todo.ui.components

import tj.app.quran_todo.common.analytics.tracked
import tj.app.quran_todo.common.analytics.trackedDismiss
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AppTelemetry
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.i18n.rememberA11yCopy
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextAlign
import tj.app.quran_todo.ui.motion.pressable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import tj.app.quran_todo.ui.adaptive.AdaptiveWidths
import tj.app.quran_todo.ui.motion.QhMotion
import tj.app.quran_todo.ui.motion.orSnap
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * A modal bottom sheet in our style: `xl` top corners, a 32x4 `hairline` handle, `surface`, the scrim
 * token behind it, and content that animates when its size changes. Dismissed by swipe, scrim tap or
 * back; the sheet slides out before [onDismiss] is called when you hide it through [sheetState].
 *
 * [halfExpanded] opens it at the medium detent (half height, drag up for full) instead of full content height. A [title] draws
 * the header of the app's sheets (title in the middle, a round close button at the end; [onClose] defaults to [onDismiss]).
 *
 * [scrollable] makes the content scroll when it is taller than the window (a phone on its side, a tabletop fold). Use it only for
 * content with no lazy list and no weighted child directly in the column.
 *
 * Lay the [content] out like a screen section: it already has the 20dp screen inset and bottom room.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QhSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    halfExpanded: Boolean = false,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = !halfExpanded),
    analyticsName: String? = null,
    title: String? = null,
    onClose: (() -> Unit)? = null,
    scrollable: Boolean = false,
    /** False while the sheet shows an inner page: system back then goes to the sheet's own BackHandler instead of closing it. */
    backPressDismisses: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    // One `sheet_opened` per opening (not `screen_view`: a sheet does not change the screen). The saved flag keeps a rotation of
    // the same open sheet from writing it again; a sheet that is closed and opened again is a new composition and writes it.
    if (analyticsName != null) {
        var logged by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            if (!logged) {
                logged = true
                AppTelemetry.logEvent(AnalyticsEvents.SHEET_OPENED, mapOf(AnalyticsParams.SHEET to analyticsName))
            }
        }
    }
    val colors = QhTheme.colors
    val language = LocalAppLanguage.current
    val a11y = rememberA11yCopy(language)
    // Material3 names the scrim "Close sheet" from the phone's locale, not the app language: its dialog window brings its
    // own context, so it cannot be overridden from here (A11Y_FINDINGS.md, item 15).
    // The sheet's window is edge-to-edge: at full height its handle and title would sit under the status bar, next to the clock. The
    // inset is measured here (the activity window) and handed in; the sheet consumes it again as it moves down, so a short sheet is not padded.
    val statusTop = WindowInsets.statusBars.getTop(LocalDensity.current)
    ModalBottomSheet(
        onDismissRequest = trackedDismiss(analyticsName ?: "sheet", onDismiss),
        modifier = modifier,
        contentWindowInsets = { BottomSheetDefaults.windowInsets.union(WindowInsets(top = statusTop)) },
        sheetState = sheetState,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = backPressDismisses),
        sheetMaxWidth = AdaptiveWidths.sheet,
        shape = QhTheme.shapes.xlTop,
        containerColor = colors.surface,
        contentColor = colors.ink,
        tonalElevation = 0.dp,
        scrimColor = colors.scrim,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 32.dp, height = 4.dp)
                    .clip(QhTheme.shapes.full)
                    .background(colors.hairline)
                    .semantics { contentDescription = a11y.sheetHandle },
            )
        },
    ) {
        Column(
            Modifier
                .animateContentSize(QhMotion.gentle<IntSize>().orSnap())
                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = QhSpacing.screen)
                .padding(bottom = QhSpacing.x6),
            content = {
                if (title != null) {
                    SheetHeader(title = title, closeLabel = a11y.sheetClose, onClose = onClose ?: onDismiss)
                }
                content()
            },
        )
    }
}

/** The title in the middle and the round close button at the end, like the «Вид и текст» sheet. */
@Composable
private fun SheetHeader(title: String, closeLabel: String, onClose: () -> Unit) {
    val colors = QhTheme.colors
    Box(Modifier.fillMaxWidth().heightIn(min = QhSpacing.minTouch), contentAlignment = Alignment.Center) {
        Text(
            text = title,
            style = QhTheme.type.title1,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = QhSpacing.minTouch).semantics { heading() },
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .size(QhSpacing.minTouch)
                .clip(CircleShape)
                .background(colors.surfaceMuted)
                .pressable(onClick = tracked("sheet_header_close", onClose), shape = CircleShape, role = Role.Button, onClickLabel = closeLabel)
                .semantics { contentDescription = closeLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.ink, modifier = Modifier.size(20.dp))
        }
    }
}
