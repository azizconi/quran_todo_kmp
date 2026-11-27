package tj.app.quran_todo.ui.settings

import tj.app.quran_todo.common.analytics.AnalyticsValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.theme.ReadingFontStyle
import tj.app.quran_todo.common.settings.ReadingSizes
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhIconTile
import tj.app.quran_todo.ui.components.QhNavRow
import tj.app.quran_todo.ui.components.QhSheet
import tj.app.quran_todo.ui.components.QhSlider
import tj.app.quran_todo.ui.i18n.SettingsCopy
import tj.app.quran_todo.ui.motion.AnimatedCounter
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/** Range of the ayah font size, section 2.2 of the redesign spec. */
internal const val MinReadingFontSize = ReadingSizes.MIN
internal const val MaxReadingFontSize = ReadingSizes.MAX

/**
 * The typography sheet: a live preview of Al-Fatiha 1:2 on the reader paper, the size slider (22-60,
 * a step haptic per size) and the carousel of fonts. Every control writes straight through, so the
 * whole app already looks the new way behind the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TypographySheet(
    copy: SettingsCopy,
    fontStyle: ReadingFontStyle,
    fontSize: Int,
    onFontSelect: (ReadingFontStyle) -> Unit,
    onFontSizeChange: (Int) -> Unit,
    translationSizeTitle: String,
    translationSize: Int,
    onTranslationSizeChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState,
) {
    val colors = QhTheme.colors
    QhSheet(onDismiss = onDismiss, sheetState = sheetState, analyticsName = AnalyticsValues.SHEET_TYPOGRAPHY) {
        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x4),
        ) {
            Text(text = copy.arabicFont, style = QhTheme.type.title1, color = colors.ink)
            ReaderPreviewCard(
                caption = "Al-Fātiḥah · 1:2",
                ayahs = listOf(FatihaSecondAyah),
                fontStyle = fontStyle,
                fontSize = fontSize,
            )
            Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x1)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = copy.native.textSize,
                        style = QhTheme.type.title2,
                        color = colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    AnimatedCounter(fontSize, style = QhTheme.type.title2, color = colors.primary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "A",
                        style = QhTheme.type.callout,
                        color = colors.inkSecondary,
                    )
                    QhSlider(
                        value = fontSize.toFloat(),
                        onValueChange = { onFontSizeChange(it.toInt().coerceIn(MinReadingFontSize, MaxReadingFontSize)) },
                        valueRange = MinReadingFontSize.toFloat()..MaxReadingFontSize.toFloat(),
                        steps = MaxReadingFontSize - MinReadingFontSize - 1,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = QhSpacing.x2),
                    )
                    Text(
                        text = "A",
                        style = QhTheme.type.title1,
                        color = colors.inkSecondary,
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x1)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = translationSizeTitle,
                        style = QhTheme.type.title2,
                        color = colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    AnimatedCounter(translationSize, style = QhTheme.type.title2, color = colors.primary)
                }
                QhSlider(
                    value = translationSize.toFloat(),
                    onValueChange = {
                        onTranslationSizeChange(it.toInt().coerceIn(UiPrefs.MIN_TRANSLATION_TEXT_SIZE, UiPrefs.MAX_TRANSLATION_TEXT_SIZE))
                    },
                    valueRange = UiPrefs.MIN_TRANSLATION_TEXT_SIZE.toFloat()..UiPrefs.MAX_TRANSLATION_TEXT_SIZE.toFloat(),
                    steps = UiPrefs.MAX_TRANSLATION_TEXT_SIZE - UiPrefs.MIN_TRANSLATION_TEXT_SIZE - 1,
                )
            }
            Text(text = copy.native.font, style = QhTheme.type.title2, color = colors.ink)
            FontCarousel(
                selected = fontStyle,
                onSelect = onFontSelect,
                descriptions = copy.native,
                modifier = Modifier.bleed(QhSpacing.screen),
                contentPadding = PaddingValues(horizontal = QhSpacing.screen),
            )
        }
    }
}

/** The five languages as cards in a sheet; the choice applies at once (the UI crossfades behind). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LanguageSheet(
    copy: SettingsCopy,
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState,
) {
    QhSheet(onDismiss = onDismiss, sheetState = sheetState, analyticsName = AnalyticsValues.SHEET_LANGUAGE) {
        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x2),
        ) {
            Text(text = copy.languageSheetTitle, style = QhTheme.type.title1, color = QhTheme.colors.ink)
            Spacer(Modifier.height(QhSpacing.x2))
            LanguageOrder.forEach { language ->
                LanguageCard(
                    language = language,
                    selected = language == selected,
                    onClick = { onSelect(language) },
                )
            }
        }
    }
}

/**
 * Confirms the destructive "restore from a file": what the file holds (the numbers of the preview) and that the data of the
 * phone is replaced, the danger action on top, a quiet cancel under it. While the replacement runs the dialog cannot be left.
 */
@Composable
internal fun ImportDialog(
    copy: SettingsCopy,
    prompt: ImportPrompt,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = QhTheme.colors
    val shape = QhTheme.shapes.xl
    val locked = prompt.replacing
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = !locked, dismissOnClickOutside = !locked),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.hairline, shape)
                .padding(QhSpacing.x6),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(QhSpacing.x3),
        ) {
            QhIconTile(Icons.Rounded.Restore, tint = colors.danger)
            Text(
                text = copy.transfer.importDialogTitle,
                style = QhTheme.type.title1,
                color = colors.ink,
                textAlign = TextAlign.Center,
            )
            Text(
                text = copy.transfer.importMessage(prompt.preview),
                style = QhTheme.type.body,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(QhSpacing.x1))
            QhButton(
                text = copy.transfer.replace,
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth(),
                variant = QhButtonVariant.Danger,
                size = QhButtonSize.M,
                loading = locked,
            )
            QhButton(
                text = copy.transfer.cancel,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                variant = QhButtonVariant.Ghost,
                size = QhButtonSize.M,
                enabled = !locked,
            )
        }
    }
}

/** Lets a child run [horizontal] past the parent's padding on both sides (an edge-to-edge carousel in a padded sheet). */
internal fun Modifier.bleed(horizontal: Dp): Modifier = layout { measurable, constraints ->
    val extra = horizontal.roundToPx() * 2
    val width = constraints.maxWidth + extra
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) {
        placeable.place(-horizontal.roundToPx(), 0)
    }
}

/**
 * The three actions on a backup copy behind the single "Backup" row: save to a file, share, restore. The sheet closes first, then
 * the system picker or the share chooser opens; the backup format and the transfer logic are untouched.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BackupSheet(
    copy: SettingsCopy,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val transfer = copy.transfer
    val colors = QhTheme.colors
    QhSheet(onDismiss = onDismiss, analyticsName = AnalyticsValues.SHEET_BACKUP) {
        Column(verticalArrangement = Arrangement.spacedBy(QhSpacing.x1)) {
            Text(text = transfer.backupTitle, style = QhTheme.type.title1, color = colors.ink)
            Spacer(Modifier.height(QhSpacing.x2))
            QhNavRow(
                title = transfer.saveTitle,
                description = transfer.saveDescription,
                onClick = { onDismiss(); onSave() },
                icon = Icons.Rounded.SaveAlt,
                iconTint = colors.primary,
            )
            QhNavRow(
                title = transfer.shareTitle,
                description = transfer.shareDescription,
                onClick = { onDismiss(); onShare() },
                icon = Icons.Rounded.Share,
                iconTint = colors.gold,
            )
            QhNavRow(
                title = transfer.restoreTitle,
                description = transfer.restoreDescription,
                onClick = { onDismiss(); onRestore() },
                icon = Icons.Rounded.FileOpen,
                iconTint = colors.danger,
            )
        }
    }
}
