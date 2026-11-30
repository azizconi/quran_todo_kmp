package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.i18n.AppLanguage

/** One language of the picker: its editions on offer (the main one first) and its name in the language of the interface. */
data class PickerLanguage(
    val language: TextLanguage,
    /** The name in the interface language ("Урду"); equal to [TextLanguage.nativeName] for the language of the interface itself. */
    val localName: String,
    val editions: List<TranslationEdition>,
) {
    /** The heading shows the second name only when it differs ("اردو" over "Урду", but not "Русский" twice). */
    val showsLocalName: Boolean get() = localName != language.nativeName
}

/**
 * What the picker shows (stage 4 of docs/redesign/MORE_LANGUAGES_PLAN.md).
 *
 * @property forYou the language of the interface first, then the language of the chosen edition and the languages of the device
 * and of its region (Pakistan: Urdu); open from the start.
 * @property others every other language with editions on offer, in the order of the catalog; folded under "Other languages".
 * @property results while a search is typed: the languages whose name, or one of whose editions, matches (only those editions
 * when only an edition matched); [forYou] and [others] are then empty.
 */
data class PickerSections(
    val forYou: List<PickerLanguage>,
    val others: List<PickerLanguage>,
    val results: List<PickerLanguage>?,
)

object TranslationPickerModel {
    /** More languages than this and the picker shows its search field. */
    const val SEARCH_FROM = 7

    private const val MAX_SUGGESTED = 3

    /**
     * Where most people speak a language the app has translations in, but the phone is often set to English or another language:
     * the country of the phone names it. Only languages of the catalog; a country with several gives them by size.
     */
    private val regionLanguages: Map<String, List<String>> = buildMap {
        listOf("SA", "EG", "AE", "QA", "KW", "BH", "OM", "YE", "JO", "SY", "LB", "PS", "IQ", "LY", "TN", "DZ", "MA", "SD", "MR")
            .forEach { put(it, listOf("ar")) }
        put("IQ", listOf("ar"))
        put("PK", listOf("ur"))
        put("IN", listOf("hi", "ur", "bn", "ml", "ta"))
        put("BD", listOf("bn"))
        put("ID", listOf("id"))
        put("MY", listOf("ms"))
        put("BN", listOf("ms"))
        put("IR", listOf("fa"))
        put("AF", listOf("prs", "ps"))
        put("KZ", listOf("kk"))
        put("KG", listOf("ky"))
        put("AZ", listOf("az"))
        put("NG", listOf("ha", "yo"))
        put("NE", listOf("ha", "fr"))
        put("KE", listOf("sw", "so"))
        put("TZ", listOf("sw"))
        put("SO", listOf("so"))
        put("DJ", listOf("so", "fr"))
        put("ET", listOf("am"))
        put("BA", listOf("bs"))
        put("AL", listOf("sq"))
        put("XK", listOf("sq"))
        put("MK", listOf("sq"))
        listOf("FR", "BE", "SN", "ML", "CI", "BF", "GN", "TD", "CM", "KM").forEach { put(it, listOf("fr")) }
        put("GN", listOf("ff", "fr"))
        put("TR", listOf("tr"))
        put("UZ", listOf("uz"))
        put("TJ", listOf("tg"))
        put("RU", listOf("ru"))
        // Wave B (stage 8): the countries where a language of the other QuranEnc editions is spoken.
        listOf("DE", "AT", "CH").forEach { put(it, listOf("de")) }
        listOf("BR", "PT", "AO").forEach { put(it, listOf("pt")) }
        put("IT", listOf("it"))
        put("NL", listOf("nl"))
        put("SE", listOf("sv"))
        put("CN", listOf("zh"))
        put("TW", listOf("zh"))
        put("JP", listOf("ja"))
        put("KR", listOf("ko"))
        put("TH", listOf("th"))
        put("VN", listOf("vi"))
        put("KH", listOf("km"))
        put("PH", listOf("tl", "ceb"))
        put("LK", listOf("ta"))
        put("UA", listOf("uk"))
        put("RS", listOf("sr"))
        listOf("RO", "MD").forEach { put(it, listOf("ro")) }
        put("GR", listOf("el"))
        put("IL", listOf("ar"))
        put("RW", listOf("rw"))
        put("BI", listOf("fr"))
        put("MW", listOf("ny", "yao"))
        put("CD", listOf("fr"))
        put("UG", listOf("sw"))
        put("MG", listOf("mg", "fr"))
        put("BF", listOf("mos", "fr"))
        put("ZW", listOf("sn"))
        put("GH", listOf("ak"))
    }

    /**
     * The text language of a language tag of the device (`ur-PK`, `fa-AF`, `in`, `ku-IQ`), or null when the app has none.
     */
    fun languageOfTag(tag: String): TextLanguage? {
        val parts = tag.replace('_', '-').split('-').filter { it.isNotEmpty() }
        val code = parts.firstOrNull()?.lowercase() ?: return null
        val region = parts.drop(1).firstOrNull { it.length == 2 }?.uppercase()
        val mapped = when {
            code == "fa" && region == "AF" -> "prs"
            code == "in" -> "id" // the old code of Indonesian, still sent by some phones
            code == "ku" || code == "ckb" -> "ckb"
            code == "ful" -> "ff"
            else -> code
        }
        return TextLanguage.byCode(mapped)
    }

    /** The languages of the device and of its region that have editions on offer, without [ui] itself, at most three. */
    fun suggested(
        ui: AppLanguage,
        deviceTags: List<String>,
        region: String?,
        available: Set<TextLanguage>,
    ): List<TextLanguage> {
        val own = TextLanguage.of(ui)
        val fromTags = deviceTags.mapNotNull(::languageOfTag)
        val fromRegion = region?.uppercase()?.let(regionLanguages::get).orEmpty().mapNotNull(TextLanguage::byCode)
        return (fromTags + fromRegion).distinct().filter { it != own && it in available }.take(MAX_SUGGESTED)
    }

    fun sections(
        ui: AppLanguage,
        chosen: TranslationEdition?,
        deviceTags: List<String>,
        region: String?,
        query: String = "",
        languages: List<TextLanguage> = TranslationCatalog.textLanguages(),
        editionsIn: (TextLanguage) -> List<TranslationEdition> = TranslationCatalog::editionsIn,
    ): PickerSections {
        val groups = languages.map { PickerLanguage(it, LanguageNames.of(it.code, ui), editionsIn(it)) }.filter { it.editions.isNotEmpty() }
        val needle = normalize(query)
        if (needle.isNotEmpty()) {
            val results = groups.mapNotNull { group ->
                when {
                    LanguageNames.all(group.language.code).any { normalize(it).contains(needle) } -> group
                    else -> group.editions.filter { edition ->
                        AppLanguage.entries.any { normalize(edition.name.of(it)).contains(needle) || normalize(edition.author.of(it)).contains(needle) }
                    }.takeIf { it.isNotEmpty() }?.let { group.copy(editions = it) }
                }
            }
            return PickerSections(emptyList(), emptyList(), results)
        }
        val byLanguage = groups.associateBy { it.language }
        val own = TextLanguage.of(ui)
        val chosenLanguage = chosen?.language?.takeIf { it != own }
        val suggested = suggested(ui, deviceTags, region, byLanguage.keys)
        val first = (listOf(own) + listOfNotNull(chosenLanguage) + suggested).distinct().mapNotNull(byLanguage::get)
        val firstSet = first.map { it.language }.toSet()
        return PickerSections(first, groups.filter { it.language !in firstSet }, null)
    }

    /** [sections] with the catalog of this phone (Swift sees no default arguments). */
    fun forPicker(ui: AppLanguage, chosen: TranslationEdition?, deviceTags: List<String>, region: String?, query: String): PickerSections =
        sections(ui, chosen, deviceTags, region, query)

    /** Lower case without the marks that a person often leaves out when typing ("Turkce" finds "Türkçe", "Ozbek" finds "O‘zbek"). */
    fun normalize(text: String): String {
        val out = StringBuilder(text.length)
        for (char in text.trim().lowercase()) {
            when (char) {
                '‘', '’', 'ʻ', 'ʼ', '\'', '`' -> Unit
                'ç' -> out.append('c')
                'ş' -> out.append('s')
                'ğ' -> out.append('g')
                'ı', 'î', 'ï', 'í' -> out.append('i')
                'ö', 'ô', 'ó' -> out.append('o')
                'ü', 'û', 'ú' -> out.append('u')
                'é', 'è', 'ê', 'ë', 'ə' -> out.append('e')
                'à', 'â', 'á', 'ä' -> out.append('a')
                'ё' -> out.append('е')
                'ӯ' -> out.append('у')
                'ӣ', 'й' -> out.append('и')
                'ҳ' -> out.append('х')
                'қ' -> out.append('к')
                'ғ' -> out.append('г')
                'ҷ' -> out.append('ч')
                '̇' -> Unit // the dot that "İ".lowercase() leaves
                else -> out.append(char)
            }
        }
        return out.toString()
    }
}
