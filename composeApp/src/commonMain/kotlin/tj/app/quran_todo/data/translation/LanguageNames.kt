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
        "id" to listOf("Indonesian", "Индонезийский", "Индонезӣ", "Indonezcha", "Endonezce"),
        "ur" to listOf("Urdu", "Урду", "Урду", "Urdu", "Urduca"),
        "bn" to listOf("Bengali", "Бенгальский", "Бенгалӣ", "Bengalcha", "Bengalce"),
        "hi" to listOf("Hindi", "Хинди", "Ҳиндӣ", "Hindcha", "Hintçe"),
        "fa" to listOf("Persian", "Персидский", "Форсӣ", "Forscha", "Farsça"),
        "prs" to listOf("Dari", "Дари", "Дарӣ", "Dariy", "Darice"),
        "ps" to listOf("Pashto", "Пушту", "Пашту", "Pushtu", "Peştuca"),
        "ms" to listOf("Malay", "Малайский", "Малайӣ", "Malaycha", "Malayca"),
        "kk" to listOf("Kazakh", "Казахский", "Қазоқӣ", "Qozoqcha", "Kazakça"),
        "ky" to listOf("Kyrgyz", "Киргизский", "Қирғизӣ", "Qirg‘izcha", "Kırgızca"),
        "az" to listOf("Azerbaijani", "Азербайджанский", "Озарбойҷонӣ", "Ozarbayjoncha", "Azerbaycan Türkçesi"),
        "ug" to listOf("Uyghur", "Уйгурский", "Уйғурӣ", "Uyg‘urcha", "Uygurca"),
        "ckb" to listOf("Kurdish (Sorani)", "Курдский (сорани)", "Курдӣ (сорони)", "Kurdcha (sorani)", "Kürtçe (Sorani)"),
        "ha" to listOf("Hausa", "Хауса", "Ҳауса", "Xausa", "Hausaca"),
        "sw" to listOf("Swahili", "Суахили", "Суаҳилӣ", "Suaxili", "Svahili"),
        "so" to listOf("Somali", "Сомали", "Сомалӣ", "Somalicha", "Somalice"),
        "fr" to listOf("French", "Французский", "Фаронсавӣ", "Fransuzcha", "Fransızca"),
        "bs" to listOf("Bosnian", "Боснийский", "Босниягӣ", "Bosniyacha", "Boşnakça"),
        "sq" to listOf("Albanian", "Албанский", "Албанӣ", "Albancha", "Arnavutça"),
        "am" to listOf("Amharic", "Амхарский", "Амҳарӣ", "Amxarcha", "Amharca"),
        "om" to listOf("Oromo", "Оромо", "Оромо", "Oromo", "Oromoca"),
        "yo" to listOf("Yoruba", "Йоруба", "Йоруба", "Yoruba", "Yorubaca"),
        "ff" to listOf("Fula", "Фула", "Фула", "Fula", "Fula dili"),
        "ml" to listOf("Malayalam", "Малаялам", "Малаялам", "Malayalam", "Malayalamca"),
        "ta" to listOf("Tamil", "Тамильский", "Тамилӣ", "Tamilcha", "Tamilce"),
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
