package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage

/**
 * The words of the Android Settings tab as a hub: one card with the features, six rows, and the pages they open. The names follow
 * docs/redesign/GLOSSARY.md ("Возможности" for the catalog). The Tajik, Uzbek and Turkish wording has to be checked by a native speaker.
 */
class SettingsHubCopy(
    val language: AppLanguage,
    val rowGoals: String,
    val rowReading: String,
    val rowLook: String,
    val rowReminders: String,
    val rowData: String,
    val rowAbout: String,
    /** The value of «Напоминания» while the lesson reminder is off. */
    val off: String,
    /** The title of the big card. */
    val featuresTitle: String,
    /** Two or three of the strongest features, by the names of the catalog. */
    val featuresSubtitle: String,
    /** The title of the page of the features and of its row in the about page. */
    val featuresPageTitle: String,
    /** The line under the title of the page of the features. */
    val featuresIntro: String,
    /** The row «Возможности» in «О приложении». */
    val featuresRowDescription: String,
    private val translationValueTemplate: String,
) {
    /** The value of «Чтение и перевод»: just the short edition name ("Рувад"); the row title already says it is the translation and a prefix gets cut on phones. */
    fun translationValue(name: String): String = translationValueTemplate.replace("{name}", shortEditionName(name))
}

/** «Центр «Рувад»» -> «Рувад»: the value of a settings row is one short word; the full name stays on the translation page. */
fun shortEditionName(name: String): String {
    var short = name.trim()
    for (prefix in listOf("Центр ", "Маркази ")) short = short.removePrefix(prefix)
    for (suffix in listOf(" Çeviri Merkezi", " markazi", " Center")) short = short.removeSuffix(suffix)
    return short.removeSurrounding("«", "»").trim().ifEmpty { name }
}

fun settingsHubCopy(language: AppLanguage): SettingsHubCopy = when (language) {
    AppLanguage.RU -> SettingsHubCopy(
        language, rowGoals = "Мои цели и экран", rowReading = "Чтение и перевод", rowLook = "Текст и оформление",
        rowReminders = "Напоминания", rowData = "Данные и копия", rowAbout = "О приложении", off = "Выкл.",
        featuresTitle = "Все возможности",
        featuresSubtitle = "«Урок дня», «Листать», уведомления с аятом",
        featuresPageTitle = "Возможности",
        featuresIntro = "Что есть в приложении. Нажмите на возможность, чтобы увидеть, как она работает.",
        featuresRowDescription = "Что есть в приложении и как этим пользоваться",
        translationValueTemplate = "{name}",
    )

    AppLanguage.EN -> SettingsHubCopy(
        language, rowGoals = "My goals and screen", rowReading = "Reading and translation", rowLook = "Text and look",
        rowReminders = "Reminders", rowData = "Data and backup", rowAbout = "About", off = "Off",
        featuresTitle = "All features",
        featuresSubtitle = "“Lesson of the day”, “Scroll”, ayah notifications",
        featuresPageTitle = "Features",
        featuresIntro = "What the app can do. Tap a feature to see how it works.",
        featuresRowDescription = "What the app can do and how to use it",
        translationValueTemplate = "{name}",
    )

    AppLanguage.TG -> SettingsHubCopy(
        language, rowGoals = "Мақсадҳо ва экрани ман", rowReading = "Хондан ва тарҷума", rowLook = "Матн ва намуди зоҳирӣ",
        rowReminders = "Ёдраскуниҳо", rowData = "Маълумот ва нусха", rowAbout = "Дар бораи барнома", off = "Хомӯш",
        featuresTitle = "Ҳамаи имкониятҳо",
        featuresSubtitle = "«Дарси рӯз», «Варақ задан», огоҳиномаҳо бо оят",
        featuresPageTitle = "Имкониятҳо",
        featuresIntro = "Барнома чӣ кор карда метавонад. Ба имконият зер кунед, то тарзи кори онро бинед.",
        featuresRowDescription = "Дар барнома чӣ ҳаст ва чӣ тавр истифода бурдан",
        translationValueTemplate = "{name}",
    )

    AppLanguage.UZ -> SettingsHubCopy(
        language, rowGoals = "Maqsadlar va ekran", rowReading = "O‘qish va tarjima", rowLook = "Matn va ko‘rinish",
        rowReminders = "Eslatmalar", rowData = "Ma’lumot va nusxa", rowAbout = "Ilova haqida", off = "O‘chiq",
        featuresTitle = "Barcha imkoniyatlar",
        featuresSubtitle = "“Kun darsi”, “Varaqlash”, oyatli bildirishnomalar",
        featuresPageTitle = "Imkoniyatlar",
        featuresIntro = "Ilova nimalarga qodir. Qanday ishlashini ko‘rish uchun imkoniyatni bosing.",
        featuresRowDescription = "Ilovada nimalar bor va ulardan qanday foydalanish",
        translationValueTemplate = "{name}",
    )

    AppLanguage.TR -> SettingsHubCopy(
        language, rowGoals = "Hedeflerim ve ekran", rowReading = "Okuma ve meal", rowLook = "Metin ve görünüm",
        rowReminders = "Hatırlatıcılar", rowData = "Veri ve yedek", rowAbout = "Hakkında", off = "Kapalı",
        featuresTitle = "Tüm özellikler",
        featuresSubtitle = "“Günün dersi”, “Kaydır”, ayetli bildirimler",
        featuresPageTitle = "Özellikler",
        featuresIntro = "Uygulamanın neler yaptığı. Nasıl çalıştığını görmek için bir özelliğe dokunun.",
        featuresRowDescription = "Uygulamada neler var ve nasıl kullanılır",
        translationValueTemplate = "{name}",
    )
}

@Composable
fun rememberSettingsHubCopy(): SettingsHubCopy {
    val language = LocalAppLanguage.current
    return remember(language) { settingsHubCopy(language) }
}
