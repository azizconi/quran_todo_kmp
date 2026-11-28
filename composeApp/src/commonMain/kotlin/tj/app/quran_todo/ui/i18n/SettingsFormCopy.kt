package tj.app.quran_todo.ui.i18n

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.ui.settings.TextPresetId

/**
 * The words of the Settings tab as a form and of "Text and font" (UX26-E). The Tajik, Uzbek and Turkish
 * wording has to be checked by a native speaker (docs/redesign/GLOSSARY.md); the preset names follow the glossary.
 */
class SettingsFormCopy(
    val language: AppLanguage,
    // The form
    val textAndFont: String,
    /** The title of the choice of the translation (the name of the edition is its value). */
    val translationEdition: String,
    val sectionReadingSound: String,
    val sectionReminders: String,
    val sectionLook: String,
    val sectionHelp: String,
    val sectionPrivacySources: String,
    val calendar: String,
    val lessonHowRow: String,
    // "Text and font"
    val previewUiSample: String,
    val presetsTitle: String,
    private val presetNames: List<String>,
    val appTextTitle: String,
    val stepSystem: String,
    private val stepLargerTemplate: String,
    val systemFootnoteIos: String,
    val systemFootnoteAndroid: String,
    val arabicTitle: String,
    val translationTitle: String,
    val fontTitle: String,
    val reset: String,
    val smaller: String,
    val larger: String,
    private val textWord: String,
) {
    fun presetName(id: TextPresetId): String = presetNames[id.ordinal]

    /** The label of a step of the text of the app: "As in the system", "Larger 3". */
    fun stepLabel(step: Int): String = if (step <= 0) stepSystem else stepLargerTemplate.replace("{n}", step.toString())

    /** One line for the row: "Arabic 32 · Translation 18 · Text: as in the system". */
    fun summary(arabic: Int, translation: Int, step: Int): String {
        val stepText = stepLabel(step).replaceFirstChar { it.lowercase() }
        return "$arabicTitle $arabic · $translationTitle $translation · $textWord: $stepText"
    }
}

fun settingsFormCopy(language: AppLanguage): SettingsFormCopy {
    return when (language) {
        AppLanguage.RU -> SettingsFormCopy(
            language, textAndFont = "Текст и шрифт", translationEdition = "Перевод смыслов",
            sectionReadingSound = "Чтение и звук", sectionReminders = "Напоминания", sectionLook = "Оформление",
            sectionHelp = "Помощь", sectionPrivacySources = "Конфиденциальность и источники", calendar = "Календарь",
            lessonHowRow = "Как устроен урок",
            previewUiSample = "Так выглядит текст приложения", presetsTitle = "Быстрый выбор",
            presetNames = listOf("Обычный", "Крупный", "Очень крупный"),
            appTextTitle = "Текст приложения", stepSystem = "Как в системе", stepLargerTemplate = "Крупнее {n}",
            systemFootnoteIos = "Также можно изменить размер текста в Настройках iPhone → Экран и яркость → Размер текста.",
            systemFootnoteAndroid = "Размер текста можно изменить и в настройках телефона: Экран → Размер шрифта.",
            arabicTitle = "Арабский", translationTitle = "Перевод", fontTitle = "Шрифт", reset = "Сбросить",
            smaller = "Меньше", larger = "Больше", textWord = "Текст",
        )

        AppLanguage.EN -> SettingsFormCopy(
            language, textAndFont = "Text and font", translationEdition = "Translation of the meanings",
            sectionReadingSound = "Reading and sound", sectionReminders = "Reminders", sectionLook = "Look",
            sectionHelp = "Help", sectionPrivacySources = "Privacy and sources", calendar = "Calendar",
            lessonHowRow = "How the lesson works",
            previewUiSample = "This is how the text of the app looks", presetsTitle = "Quick choice",
            presetNames = listOf("Normal", "Large", "Extra large"),
            appTextTitle = "App text", stepSystem = "As in the system", stepLargerTemplate = "Larger {n}",
            systemFootnoteIos = "You can also change the text size in iPhone Settings → Display & Brightness → Text Size.",
            systemFootnoteAndroid = "You can also change the text size in the phone's settings: Display → Font size.",
            arabicTitle = "Arabic", translationTitle = "Translation", fontTitle = "Font", reset = "Reset",
            smaller = "Smaller", larger = "Larger", textWord = "Text",
        )

        AppLanguage.TG -> SettingsFormCopy(
            language, textAndFont = "Матн ва хат", translationEdition = "Тарҷумаи маъноҳо",
            sectionReadingSound = "Хондан ва садо", sectionReminders = "Ёдраскуниҳо", sectionLook = "Намуди зоҳирӣ",
            sectionHelp = "Кумак", sectionPrivacySources = "Махфият ва манбаъҳо", calendar = "Тақвим",
            lessonHowRow = "Дарс чӣ тавр сохта шудааст",
            previewUiSample = "Матни барнома чунин менамояд", presetsTitle = "Интихоби зуд",
            presetNames = listOf("Муқаррарӣ", "Калон", "Хеле калон"),
            appTextTitle = "Матни барнома", stepSystem = "Мисли система", stepLargerTemplate = "Калонтар {n}",
            systemFootnoteIos = "Андозаи матнро дар Танзимоти iPhone → Экран ва равшанӣ → Андозаи матн низ тағйир додан мумкин аст.",
            systemFootnoteAndroid = "Андозаи матнро дар танзимоти телефон низ тағйир додан мумкин аст: Экран → Андозаи ҳарф.",
            arabicTitle = "Арабӣ", translationTitle = "Тарҷума", fontTitle = "Хат", reset = "Аз нав",
            smaller = "Хурдтар", larger = "Калонтар", textWord = "Матн",
        )

        AppLanguage.UZ -> SettingsFormCopy(
            language, textAndFont = "Matn va shrift", translationEdition = "Ma’nolar tarjimasi",
            sectionReadingSound = "O‘qish va ovoz", sectionReminders = "Eslatmalar", sectionLook = "Ko‘rinish",
            sectionHelp = "Yordam", sectionPrivacySources = "Maxfiylik va manbalar", calendar = "Taqvim",
            lessonHowRow = "Dars qanday tuzilgan",
            previewUiSample = "Ilova matni shunday ko‘rinadi", presetsTitle = "Tez tanlash",
            presetNames = listOf("Oddiy", "Katta", "Juda katta"),
            appTextTitle = "Ilova matni", stepSystem = "Tizimdagidek", stepLargerTemplate = "Kattaroq {n}",
            systemFootnoteIos = "Matn o‘lchamini iPhone Sozlamalari → Ekran va yorqinlik → Matn o‘lchami orqali ham o‘zgartirish mumkin.",
            systemFootnoteAndroid = "Matn o‘lchamini telefon sozlamalarida ham o‘zgartirish mumkin: Ekran → Shrift o‘lchami.",
            arabicTitle = "Arabcha", translationTitle = "Tarjima", fontTitle = "Shrift", reset = "Asl holiga",
            smaller = "Kichikroq", larger = "Kattaroq", textWord = "Matn",
        )

        AppLanguage.TR -> SettingsFormCopy(
            language, textAndFont = "Metin ve yazı tipi", translationEdition = "Meal",
            sectionReadingSound = "Okuma ve ses", sectionReminders = "Hatırlatıcılar", sectionLook = "Görünüm",
            sectionHelp = "Yardım", sectionPrivacySources = "Gizlilik ve kaynaklar", calendar = "Takvim",
            lessonHowRow = "Ders nasıl işler",
            previewUiSample = "Uygulama metni böyle görünür", presetsTitle = "Hızlı seçim",
            presetNames = listOf("Normal", "Büyük", "Çok büyük"),
            appTextTitle = "Uygulama metni", stepSystem = "Sistemdeki gibi", stepLargerTemplate = "Daha büyük {n}",
            systemFootnoteIos = "Metin boyutunu iPhone Ayarları → Ekran ve Parlaklık → Metin Boyutu bölümünden de değiştirebilirsiniz.",
            systemFootnoteAndroid = "Metin boyutunu telefon ayarlarından da değiştirebilirsiniz: Ekran → Yazı tipi boyutu.",
            arabicTitle = "Arapça", translationTitle = "Meal", fontTitle = "Yazı tipi", reset = "Sıfırla",
            smaller = "Küçült", larger = "Büyüt", textWord = "Metin",
        )
    }
}
