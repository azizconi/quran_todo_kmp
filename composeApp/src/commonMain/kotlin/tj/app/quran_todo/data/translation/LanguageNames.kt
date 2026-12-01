package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.i18n.AppLanguage

/**
 * The names of the text languages in the five languages of the interface, for the picker: the heading of a group is the name of the
 * language in itself ([TextLanguage.nativeName]), and below it the name a person of the interface knows ("اردو" / "Урду"). The
 * search of the picker matches both, and the English one too.
 *
 * The Tajik, Uzbek and Turkish names should be read by a native speaker (docs/redesign/review/).
 */
object LanguageNames {
    // code to (en, ru, tg, uz, tr)
    private val names: Map<String, List<String>> = mapOf(
        "en" to listOf("English", "Английский", "Англисӣ", "Inglizcha", "İngilizce"),
        "ru" to listOf("Russian", "Русский", "Русӣ", "Ruscha", "Rusça"),
        "uz" to listOf("Uzbek", "Узбекский", "Ӯзбекӣ", "O‘zbekcha", "Özbekçe"),
        "tg" to listOf("Tajik", "Таджикский", "Тоҷикӣ", "Tojikcha", "Tacikçe"),
        "tr" to listOf("Turkish", "Турецкий", "Туркӣ", "Turkcha", "Türkçe"),
        "ar" to listOf("Arabic", "Арабский", "Арабӣ", "Arabcha", "Arapça"),
        "bn" to listOf("Bengali", "Бенгальский", "Бенгалӣ", "Bengalcha", "Bengalce"),
        "hi" to listOf("Hindi", "Хинди", "Ҳиндӣ", "Hindcha", "Hintçe"),
        "fa" to listOf("Persian", "Персидский", "Форсӣ", "Forscha", "Farsça"),
        "prs" to listOf("Dari", "Дари", "Дарӣ", "Dariy", "Darice"),
        "ms" to listOf("Malay", "Малайский", "Малайӣ", "Malaycha", "Malayca"),
        "sw" to listOf("Swahili", "Суахили", "Суаҳилӣ", "Suaxili", "Svahili"),
        "fr" to listOf("French", "Французский", "Фаронсавӣ", "Fransuzcha", "Fransızca"),
        "bs" to listOf("Bosnian", "Боснийский", "Босниягӣ", "Bosniyacha", "Boşnakça"),
        "sq" to listOf("Albanian", "Албанский", "Албанӣ", "Albancha", "Arnavutça"),
        "am" to listOf("Amharic", "Амхарский", "Амҳарӣ", "Amxarcha", "Amharca"),
        "yo" to listOf("Yoruba", "Йоруба", "Йоруба", "Yoruba", "Yorubaca"),
        "ml" to listOf("Malayalam", "Малаялам", "Малаялам", "Malayalam", "Malayalamca"),
        "ta" to listOf("Tamil", "Тамильский", "Тамилӣ", "Tamilcha", "Tamilce"),
        // Wave B (stage 8 of MORE_LANGUAGES_PLAN).
        "de" to listOf("German", "Немецкий", "Олмонӣ", "Nemischa", "Almanca"),
        "pt" to listOf("Portuguese", "Португальский", "Португалӣ", "Portugalcha", "Portekizce"),
        "nl" to listOf("Dutch", "Нидерландский", "Нидерландӣ", "Niderlandcha", "Felemenkçe"),
        "ro" to listOf("Romanian", "Румынский", "Руминӣ", "Rumincha", "Rumence"),
        "uk" to listOf("Ukrainian", "Украинский", "Украинӣ", "Ukraincha", "Ukraynaca"),
        "zh" to listOf("Chinese", "Китайский", "Чинӣ", "Xitoycha", "Çince"),
        "ja" to listOf("Japanese", "Японский", "Ҷопонӣ", "Yaponcha", "Japonca"),
        "vi" to listOf("Vietnamese", "Вьетнамский", "Ветнамӣ", "Vyetnamcha", "Vietnamca"),
        "km" to listOf("Khmer", "Кхмерский", "Кхмерӣ", "Kxmercha", "Kmerce"),
        "te" to listOf("Telugu", "Телугу", "Телугу", "Telugu", "Telugu dili"),
        "kn" to listOf("Kannada", "Каннада", "Каннада", "Kannada", "Kannada dili"),
        "as" to listOf("Assamese", "Ассамский", "Ассомӣ", "Assamcha", "Assamca"),
        "ak" to listOf("Akan (Asante)", "Акан (ашанти)", "Акан (ашантӣ)", "Akan (ashanti)", "Akan (Asante)"),
        "rw" to listOf("Kinyarwanda", "Киньяруанда", "Киняруанда", "Kinyaruanda", "Kinyarwanda dili"),
        "ny" to listOf("Chichewa", "Чичева", "Чичева", "Chichewa", "Çiçevaca"),
        "yao" to listOf("Yao", "Яо", "Яо", "Yao", "Yaoca"),
    )

    private fun index(language: AppLanguage): Int = when (language) {
        AppLanguage.EN -> 0
        AppLanguage.RU -> 1
        AppLanguage.TG -> 2
        AppLanguage.UZ -> 3
        AppLanguage.TR -> 4
    }

    /** The name of [code] in [language]; the native name when the table has none (a language added without its names). */
    fun of(code: String, language: AppLanguage): String =
        names[code]?.get(index(language)) ?: TextLanguage.byCode(code)?.nativeName ?: code

    /** Every name of [code] the search should know: in itself, in the five languages of the interface, and the code. */
    fun all(code: String): List<String> = listOfNotNull(TextLanguage.byCode(code)?.nativeName, code) + names[code].orEmpty()

    /** True when the table names [code] (a test keeps every text language named). */
    fun has(code: String): Boolean = code in names
}
