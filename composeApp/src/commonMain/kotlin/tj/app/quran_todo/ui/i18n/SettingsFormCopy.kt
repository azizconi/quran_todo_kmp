package tj.app.quran_todo.ui.i18n

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.theme.ReadingFontStyle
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
    val systemFootnoteAndroid: String,
    val arabicTitle: String,
    val translationTitle: String,
    val fontTitle: String,
    val reset: String,
    val smaller: String,
    val larger: String,
    private val textWord: String,
    // "Text and font", design of 2026-12-02 (docs/redesign/TEXT_FONT_REDESIGN.md)
    /** The tab with the size scale ("Size"); the other tab is [fontTitle]. */
    val sizeTab: String,
    /** Opens the three separate steppers (Arabic, translation, menus). */
    val separately: String,
    /** The name above the scale when the sizes were tuned one by one and match no step. */
    val customSize: String,
    /** The stepper of the text of the app (menus, buttons). */
    val menusTitle: String,
    val resetDone: String,
    val undo: String,
    private val ladderNames: List<String>,
    private val fontNames: List<String>,
    private val fontHints: List<String>,
) {
    fun presetName(id: TextPresetId): String = presetNames[id.ordinal]

    /** The name of a step of `TextPresets.ladder` (9 steps, Normal is step 2). */
    fun ladderName(index: Int): String = ladderNames[index.coerceIn(0, ladderNames.lastIndex)]

    /** The short name of a reading font for its tile (fits 4 tiles in a row). */
    fun fontName(style: ReadingFontStyle): String = fontNames[style.ordinal]

    /** One short line about the selected font, shown under the tiles. */
    fun fontHint(style: ReadingFontStyle): String = fontHints[style.ordinal]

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
            sectionReadingSound = "Чтение и звук",
            sectionPrivacySources = "Конфиденциальность и источники", calendar = "Календарь",
            lessonHowRow = "Как устроен урок",
            previewUiSample = "Так выглядит текст приложения", presetsTitle = "Быстрый выбор",
            presetNames = listOf("Обычный", "Крупный", "Очень крупный"),
            appTextTitle = "Текст приложения", stepSystem = "Как в системе", stepLargerTemplate = "Крупнее {n}",
            systemFootnoteAndroid = "Размер текста можно изменить и в настройках телефона: Экран → Размер шрифта.",
            arabicTitle = "Арабский", translationTitle = "Перевод", fontTitle = "Шрифт", reset = "Сбросить",
            smaller = "Меньше", larger = "Больше", textWord = "Текст",
            sizeTab = "Размер", separately = "По отдельности", customSize = "Свой размер", menusTitle = "Меню и кнопки",
            resetDone = "Сброшено", undo = "Вернуть",
            ladderNames = listOf(
                "Мелкий", "Чуть мельче", "Обычный", "Чуть крупнее", "Крупный", "Ещё крупнее", "Очень крупный", "Огромный",
                "Самый крупный",
            ),
            fontNames = listOf("Мадина", "Амири", "Шехерезада", "Насх", "Латиф", "Насталик", "Рукаа"),
            fontHints = listOf(
                "Как в мусхафе Медины", "Классический, книжный", "Крупные огласовки", "Простой и чёткий",
                "Лёгкий и спокойный", "Наклонное письмо", "Как от руки",
            ),
        )

        AppLanguage.EN -> SettingsFormCopy(
            language, textAndFont = "Text and font", translationEdition = "Translation of the meanings",
            sectionReadingSound = "Reading and sound",
            sectionPrivacySources = "Privacy and sources", calendar = "Calendar",
            lessonHowRow = "How the lesson works",
            previewUiSample = "This is how the text of the app looks", presetsTitle = "Quick choice",
            presetNames = listOf("Normal", "Large", "Extra large"),
            appTextTitle = "App text", stepSystem = "As in the system", stepLargerTemplate = "Larger {n}",
            systemFootnoteAndroid = "You can also change the text size in the phone's settings: Display → Font size.",
            arabicTitle = "Arabic", translationTitle = "Translation", fontTitle = "Font", reset = "Reset",
            smaller = "Smaller", larger = "Larger", textWord = "Text",
            sizeTab = "Size", separately = "Separately", customSize = "Custom size", menusTitle = "Menus and buttons",
            resetDone = "Reset done", undo = "Undo",
            ladderNames = listOf(
                "Small", "A bit smaller", "Normal", "A bit larger", "Large", "Larger", "Extra large", "Huge", "Largest",
            ),
            fontNames = listOf("Madinah", "Amiri", "Scheherazade", "Naskh", "Lateef", "Nastaliq", "Ruqaa"),
            fontHints = listOf(
                "Like the Madinah mushaf", "Classic book style", "Large vowel marks", "Simple and clear",
                "Light and calm", "Slanted script", "Like handwriting",
            ),
        )

        AppLanguage.TG -> SettingsFormCopy(
            language, textAndFont = "Матн ва хат", translationEdition = "Тарҷумаи маъноҳо",
            sectionReadingSound = "Хондан ва садо",
            sectionPrivacySources = "Махфият ва манбаъҳо", calendar = "Тақвим",
            lessonHowRow = "Дарс чӣ тавр сохта шудааст",
            previewUiSample = "Матни барнома чунин менамояд", presetsTitle = "Интихоби зуд",
            presetNames = listOf("Муқаррарӣ", "Калон", "Хеле калон"),
            appTextTitle = "Матни барнома", stepSystem = "Мисли система", stepLargerTemplate = "Калонтар {n}",
            systemFootnoteAndroid = "Андозаи матнро дар танзимоти телефон низ тағйир додан мумкин аст: Экран → Андозаи ҳарф.",
            arabicTitle = "Арабӣ", translationTitle = "Тарҷума", fontTitle = "Хат", reset = "Аз нав",
            smaller = "Хурдтар", larger = "Калонтар", textWord = "Матн",
            sizeTab = "Андоза", separately = "Алоҳида", customSize = "Андозаи худ", menusTitle = "Меню ва тугмаҳо",
            resetDone = "Аз нав шуд", undo = "Баргардондан",
            ladderNames = listOf(
                "Хурд", "Каме хурдтар", "Муқаррарӣ", "Каме калонтар", "Калон", "Боз калонтар", "Хеле калон", "Бисёр калон",
                "Аз ҳама калон",
            ),
            fontNames = listOf("Мадина", "Амирӣ", "Шаҳризод", "Насх", "Латиф", "Настаълиқ", "Руқъа"),
            fontHints = listOf(
                "Мисли Мусҳафи Мадина", "Классикӣ, китобӣ", "Ҳаракатҳои калон", "Содда ва равшан",
                "Сабук ва ором", "Хатти моил", "Мисли дастнавис",
            ),
        )

        AppLanguage.UZ -> SettingsFormCopy(
            language, textAndFont = "Matn va shrift", translationEdition = "Ma’nolar tarjimasi",
            sectionReadingSound = "O‘qish va ovoz",
            sectionPrivacySources = "Maxfiylik va manbalar", calendar = "Taqvim",
            lessonHowRow = "Dars qanday tuzilgan",
            previewUiSample = "Ilova matni shunday ko‘rinadi", presetsTitle = "Tez tanlash",
            presetNames = listOf("Oddiy", "Katta", "Juda katta"),
            appTextTitle = "Ilova matni", stepSystem = "Tizimdagidek", stepLargerTemplate = "Kattaroq {n}",
            systemFootnoteAndroid = "Matn o‘lchamini telefon sozlamalarida ham o‘zgartirish mumkin: Ekran → Shrift o‘lchami.",
            arabicTitle = "Arabcha", translationTitle = "Tarjima", fontTitle = "Shrift", reset = "Asl holiga",
            smaller = "Kichikroq", larger = "Kattaroq", textWord = "Matn",
            sizeTab = "O‘lcham", separately = "Alohida", customSize = "O‘z o‘lchamim", menusTitle = "Menyu va tugmalar",
            resetDone = "Asl holiga qaytdi", undo = "Qaytarish",
            ladderNames = listOf(
                "Kichik", "Biroz kichikroq", "Oddiy", "Biroz kattaroq", "Katta", "Yana kattaroq", "Juda katta", "Ulkan",
                "Eng katta",
            ),
            fontNames = listOf("Madina", "Amiriy", "Shahrizoda", "Nasx", "Latif", "Nasta’liq", "Ruq’a"),
            fontHints = listOf(
                "Madina mushafidagidek", "Klassik, kitobiy", "Katta harakatlar", "Oddiy va aniq",
                "Yengil va sokin", "Qiya yozuv", "Qo‘lyozmadek",
            ),
        )

        AppLanguage.TR -> SettingsFormCopy(
            language, textAndFont = "Metin ve yazı tipi", translationEdition = "Meal",
            sectionReadingSound = "Okuma ve ses",
            sectionPrivacySources = "Gizlilik ve kaynaklar", calendar = "Takvim",
            lessonHowRow = "Ders nasıl işler",
            previewUiSample = "Uygulama metni böyle görünür", presetsTitle = "Hızlı seçim",
            presetNames = listOf("Normal", "Büyük", "Çok büyük"),
            appTextTitle = "Uygulama metni", stepSystem = "Sistemdeki gibi", stepLargerTemplate = "Daha büyük {n}",
            systemFootnoteAndroid = "Metin boyutunu telefon ayarlarından da değiştirebilirsiniz: Ekran → Yazı tipi boyutu.",
            arabicTitle = "Arapça", translationTitle = "Meal", fontTitle = "Yazı tipi", reset = "Sıfırla",
            smaller = "Küçült", larger = "Büyüt", textWord = "Metin",
            sizeTab = "Boyut", separately = "Ayrı ayrı", customSize = "Özel boyut", menusTitle = "Menü ve düğmeler",
            resetDone = "Sıfırlandı", undo = "Geri al",
            ladderNames = listOf(
                "Küçük", "Biraz küçük", "Normal", "Biraz büyük", "Büyük", "Daha büyük", "Çok büyük", "Kocaman", "En büyük",
            ),
            fontNames = listOf("Medine", "Amiri", "Şehrazat", "Nesih", "Latif", "Talik", "Rika"),
            fontHints = listOf(
                "Medine Mushafı gibi", "Klasik, kitap tarzı", "Büyük harekeler", "Sade ve net",
                "Hafif ve sakin", "Eğik yazı", "El yazısı gibi",
            ),
        )
    }
}
