package tj.app.quran_todo.ayahnotif

import tj.app.quran_todo.common.analytics.tracked
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.reminder.ReminderSync
import tj.app.quran_todo.ui.components.QhButton
import tj.app.quran_todo.ui.components.QhButtonSize
import tj.app.quran_todo.ui.components.QhButtonVariant
import tj.app.quran_todo.ui.components.QhCard
import tj.app.quran_todo.ui.reminder.rememberReminderPermissionRequest
import tj.app.quran_todo.ui.theme.QhSpacing
import tj.app.quran_todo.ui.theme.QhTheme

/**
 * The one offer (plan §4, §9.2). Show it only when [AyahNotifOffer.shouldOffer] says so; [onDone] hides it. "Turn on" asks the permission
 * (Android 13+) and turns the notifications on with the defaults (3 times a week, morning); "Not now" never asks again.
 */
@Composable
fun AyahNotifOfferCard(onDone: () -> Unit, modifier: Modifier = Modifier, language: AppLanguage = LocalAppLanguage.current) {
    val app = LocalContext.current.applicationContext
    val prefs = remember { AyahNotifAndroid.prefs(app) }
    val copy = remember(language) { ayahNotifCopy(language) }
    LaunchedEffect(Unit) { AyahNotifAnalytics.offer(AyahNotifAnalytics.ANSWER_SHOWN) }
    val request = rememberReminderPermissionRequest { granted ->
        prefs.markOfferAnswered()
        if (granted) {
            prefs.setEnabled(true)
            AyahNotifAnalytics.settingsChanged(prefs.settings.value)
            AyahNotifAndroid.appScope.launch { ReminderSync.sync(app) }
        }
        AyahNotifAnalytics.offer(if (granted) AyahNotifAnalytics.ANSWER_YES else AyahNotifAnalytics.ANSWER_NO)
        onDone()
    }
    QhCard(modifier = modifier) {
        Text(text = copy.offerTitle, style = QhTheme.type.title2, color = QhTheme.colors.ink)
        Text(text = copy.offerBody, style = QhTheme.type.callout, color = QhTheme.colors.inkSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(QhSpacing.x2)) {
            QhButton(text = copy.offerYes, onClick = tracked("ayah_notif_offer_yes", request), size = QhButtonSize.S)
            QhButton(
                text = copy.offerNo,
                onClick = tracked("ayah_notif_offer_no") {
                    prefs.markOfferAnswered()
                    AyahNotifAnalytics.offer(AyahNotifAnalytics.ANSWER_NO)
                    onDone()
                },
                variant = QhButtonVariant.Ghost,
                size = QhButtonSize.S,
            )
        }
    }
}
