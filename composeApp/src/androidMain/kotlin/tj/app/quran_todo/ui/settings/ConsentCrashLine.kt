package tj.app.quran_todo.ui.settings

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.i18n.ConsentCopy

/**
 * The line of the switch of the anonymous statistics in Settings: the one text of the welcome ([ConsentCopy.body]) and, on Android only
 * (Crashlytics is in this build, not on iOS), the sentence about crash reports. The title is [ConsentCopy.toggle].
 */
internal fun consentDescription(consent: ConsentCopy, language: AppLanguage): String = "${consent.body} ${crashReportsLine(language)}"

private fun crashReportsLine(language: AppLanguage): String = when (language) {
    AppLanguage.RU -> "Также отправляются отчёты о сбоях."
    AppLanguage.EN -> "Crash reports are sent too."
    AppLanguage.TG -> "Ҳисоботи хатоҳо низ фиристода мешавад."
    AppLanguage.UZ -> "Xatolik hisobotlari ham yuboriladi."
    AppLanguage.TR -> "Çökme raporları da gönderilir."
}
