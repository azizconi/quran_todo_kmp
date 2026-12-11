package tj.app.quran_todo.ui.widget

import android.content.Context
import android.content.Intent
import tj.app.quran_todo.data.translation.TranslationCommentary
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import tj.app.quran_todo.MainActivity
import tj.app.quran_todo.common.reminder.ReminderChannel
import tj.app.quran_todo.ui.i18n.widgetCopy
import tj.app.quran_todo.ui.reminder.ReminderLink
import tj.app.quran_todo.ui.reminder.ReminderTarget

/**
 * The home screen widget "Continue reading" (parity P7.3, iOS `ContinueWidget`): the name of the surah where the person stopped, the place
 * ("ayah 12 / 40", "2:255") and a thin progress bar over the surah. A tap opens the reader at that place (the link of the reminders, see
 * [ReminderLink]); with nothing read yet it invites to start with Al-Fatihah and opens 1:1. Two sizes: the small square and the wide one,
 * which adds the reference. The listen button of iOS is not here (Android has no hand-off to the player from a widget).
 */
class ContinueReadingWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(Small, Wide))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val model = ReadingWidgetLoader.loadContinue(context)
        val colors = AppGlanceColors.current()
        provideContent {
            GlanceTheme(colors = colors) {
                if (model == null) ReadingPlaceholder(context) else Content(context, model, wide = LocalSize.current.width >= WideMinWidth)
            }
        }
    }

    @Composable
    private fun Content(context: Context, model: ContinueWidgetModel, wide: Boolean) {
        val c = GlanceTheme.colors
        val open = actionStartActivity(
            ReminderLink.intentFor(context, ReminderTarget.Reader(model.surah, model.ayah), source = ReminderLink.SOURCE_WIDGET),
        )
        Box(
            modifier = GlanceModifier.fillMaxSize().appWidgetBackground().background(c.primaryContainer).cornerRadius(22.dp).clickable(open),
        ) {
            Column(
                modifier = GlanceModifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = model.label,
                    maxLines = 1,
                    style = TextStyle(color = c.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = model.title,
                    maxLines = 2,
                    style = TextStyle(color = c.onPrimaryContainer, fontSize = if (wide) 24.sp else 19.sp, fontWeight = FontWeight.Bold),
                )
                model.place?.let { place ->
                    Spacer(GlanceModifier.height(2.dp))
                    val line = if (wide) model.reference?.let { "$place · $it" } ?: place else place
                    Text(
                        text = line,
                        maxLines = 1,
                        style = TextStyle(color = c.onSurfaceVariant, fontSize = if (wide) 14.sp else 12.sp, fontWeight = FontWeight.Medium),
                    )
                    Spacer(GlanceModifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = model.progress,
                        modifier = GlanceModifier.fillMaxWidth().height(4.dp),
                        color = c.primary,
                        backgroundColor = c.surfaceVariant,
                    )
                }
            }
        }
    }

    private companion object {
        val Small = DpSize(110.dp, 110.dp)
        val Wide = DpSize(250.dp, 110.dp)
        val WideMinWidth = 200.dp
    }
}

/**
 * The home screen widget "Ayah of the day" (parity P7.3, iOS `AyahOfDayWidget`): the ayah of the day with its Arabic text, the translation of
 * the person's edition (only in the wide size, like iOS) and the reference. The ayah is the one of the card of Today ([tj.app.quran_todo.ui.today.DayAyah]).
 * The texts are as stored; a line limit only ends them early on the screen. A tap opens that ayah in the reader. The Arabic is drawn in the
 * system font: Glance cannot carry the face of the reader.
 */
class AyahOfDayWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(Small, Wide))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val model = ReadingWidgetLoader.loadAyah(context)
        val colors = AppGlanceColors.current()
        provideContent {
            GlanceTheme(colors = colors) {
                if (model == null) ReadingPlaceholder(context) else Content(context, model, wide = LocalSize.current.width >= WideMinWidth)
            }
        }
    }

    @Composable
    private fun Content(context: Context, model: AyahWidgetModel, wide: Boolean) {
        val c = GlanceTheme.colors
        val open = actionStartActivity(
            // Only the wide size draws the translation; the tap then opens the reader with it (the small size shows Arabic only).
            ReminderLink.intentFor(
                context,
                ReminderTarget.Reader(model.surah, model.ayah, withTranslation = wide && model.translation != null),
                source = ReminderLink.SOURCE_WIDGET,
            ),
        )
        Box(
            modifier = GlanceModifier.fillMaxSize().appWidgetBackground().background(c.surface).cornerRadius(22.dp).clickable(open),
        ) {
            Column(modifier = GlanceModifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = model.label,
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight(),
                        style = TextStyle(color = c.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    )
                    if (wide) {
                        Text(
                            text = model.reference,
                            maxLines = 1,
                            style = TextStyle(color = c.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        )
                    }
                }
                Spacer(GlanceModifier.height(6.dp))
                Box(modifier = GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
                    Column(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = model.arabic,
                            maxLines = if (wide) 3 else 4,
                            modifier = GlanceModifier.fillMaxWidth(),
                            style = TextStyle(color = c.onSurface, fontSize = if (wide) 22.sp else 19.sp, textAlign = TextAlign.Center),
                        )
                        if (wide && model.translation != null) {
                            Spacer(GlanceModifier.height(6.dp))
                            Text(
                                text = TranslationCommentary.main(model.translation),
                                maxLines = 3,
                                modifier = GlanceModifier.fillMaxWidth(),
                                style = TextStyle(color = c.onSurfaceVariant, fontSize = 13.sp),
                            )
                        }
                    }
                }
                if (!wide) {
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = model.reference,
                        maxLines = 1,
                        modifier = GlanceModifier.fillMaxWidth(),
                        style = TextStyle(color = c.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center),
                    )
                }
            }
        }
    }

    private companion object {
        val Small = DpSize(110.dp, 110.dp)
        val Wide = DpSize(250.dp, 110.dp)
        val WideMinWidth = 200.dp
    }
}

/** Shown when the reading widget could not read its data: only the name, and a tap opens the app. */
@Composable
private fun ReadingPlaceholder(context: Context) {
    val c = GlanceTheme.colors
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(c.surface)
            .cornerRadius(22.dp)
            .clickable(actionStartActivity(ReminderLink.widgetOpenAppIntent(context))),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = widgetCopy(ReminderChannel.currentLanguage()).continueTitle,
            modifier = GlanceModifier.padding(horizontal = 16.dp),
            style = TextStyle(color = c.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold),
        )
    }
}

/** The receiver of [ContinueReadingWidget]. It also plans the midnight redraw (shared with the lesson widget). */
class ContinueReadingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ContinueReadingWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        LessonWidgetUpdater.scheduleMidnight(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!ReadingWidgetUpdater.anyInstalled(context) && !LessonWidgetUpdater.lessonWidgetInstalled(context)) {
            LessonWidgetUpdater.cancelMidnight(context)
        }
    }
}

/** The receiver of [AyahOfDayWidget]. It also plans the midnight redraw: the ayah changes with the day. */
class AyahOfDayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AyahOfDayWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        LessonWidgetUpdater.scheduleMidnight(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!ReadingWidgetUpdater.anyInstalled(context) && !LessonWidgetUpdater.lessonWidgetInstalled(context)) {
            LessonWidgetUpdater.cancelMidnight(context)
        }
    }
}
