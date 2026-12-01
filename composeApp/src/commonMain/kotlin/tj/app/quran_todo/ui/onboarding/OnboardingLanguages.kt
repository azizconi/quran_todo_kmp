package tj.app.quran_todo.ui.onboarding

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.data.translation.TextLanguage
import tj.app.quran_todo.data.translation.TranslationCatalog
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.data.translation.TranslationChoiceStore
import tj.app.quran_todo.data.translation.TranslationEdition

/**
 * The language list of the first page of the onboarding (owner 2026-12-01): every language the app has a translation in, all tiles
 * equal. The popular ones come first (Tajik among them), the rest below. A language of the interface sets the interface; any other
 * language keeps the interface in English and makes its translation the one shown under the ayahs (downloaded once).
 */
object OnboardingLanguages {
    /** One tile. [text] is set for a language without an interface of its own: choosing it means English plus this translation. */
    data class Option(
        val code: String,
        val app: AppLanguage,
        val text: TextLanguage?,
        val name: String,
        val monogram: String,
    ) {
        val needsDownload: Boolean get() = text != null
    }

    /** The order of the popular block: our five, then the largest languages of Muslims among the rest. */
    private val popularCodes = listOf("ru", "tg", "en", "uz", "tr", "fr", "sw", "ms")

    /** The order of the rest, roughly by the number of Muslims who read the language; unknown ones go last, by name. */
    private val otherCodes = listOf(
        "zh", "prs", "de", "pt", "bs", "uk", "am", "as", "te", "kn", "ta", "yao", "ak", "km", "vi", "ja",
    )

    private val interfaceNames = mapOf(
        AppLanguage.RU to ("Русский" to "Ру"),
        AppLanguage.TG to ("Тоҷикӣ" to "Тҷ"),
        AppLanguage.EN to ("English" to "En"),
        AppLanguage.UZ to ("O‘zbek" to "Uz"),
        AppLanguage.TR to ("Türkçe" to "Tr"),
    )

    /** Every language on offer, popular first; the phone's language, when it is not popular, is moved to the front of the popular block. */
    fun popular(deviceTags: List<String> = emptyList()): List<Option> = split(deviceTags).first

    /** The languages under the popular block. */
    fun others(deviceTags: List<String> = emptyList()): List<Option> = split(deviceTags).second

    fun all(): List<Option> = popular() + others()

    private fun split(deviceTags: List<String>): Pair<List<Option>, List<Option>> {
        val options = options()
        val byCode = options.associateBy { it.code }
        val device = deviceTags.asSequence()
            .map { it.substringBefore('-').substringBefore('_').lowercase() }
            .map { if (it == "fa") "prs" else it }
            .firstOrNull { it in byCode }
        val popular = popularCodes.mapNotNull { byCode[it] }.toMutableList()
        if (device != null && popular.none { it.code == device }) popular.add(0, byCode.getValue(device))
        val rest = options.filter { it !in popular }
        val ordered = otherCodes.mapNotNull { code -> rest.firstOrNull { it.code == code } } +
            rest.filter { it.code !in otherCodes }.sortedBy { it.name }
        return popular to ordered
    }

    private fun options(): List<Option> {
        val interfaceOptions = AppLanguage.entries.mapNotNull { app ->
            val (name, mono) = interfaceNames[app] ?: return@mapNotNull null
            Option(TextLanguage.of(app).code, app, null, name, mono)
        }
        val textOptions = TranslationCatalog.textLanguages()
            .filter { it.appLanguage == null && mainEdition(it) != null }
            .map { Option(it.code, AppLanguage.EN, it, it.nativeName, monogramOf(it.nativeName)) }
        return interfaceOptions + textOptions
    }

    /** Two letters for an alphabet with capitals (Latin, Greek, Cyrillic), one sign for other scripts. */
    internal fun monogramOf(name: String): String {
        val first = name.firstOrNull() ?: return ""
        return if (first.code < 0x0530) name.take(2).replaceFirstChar { it.uppercaseChar() } else first.toString()
    }

    /** The edition a language without an interface brings: its main one. */
    fun mainEdition(language: TextLanguage): TranslationEdition? = TranslationCatalog.editionsIn(language).firstOrNull()

    /**
     * The code of the tile shown as chosen: the language of the interface, or, with an English interface that shows the translation
     * of another language, that language.
     */
    fun chosenCode(app: AppLanguage, store: TranslationChoiceStore = TranslationChoice.store): String {
        val ownCode = TextLanguage.of(app).code
        if (app != AppLanguage.EN) return ownCode
        val shown = store.editionFor(AppLanguage.EN).language
        return if (shown.appLanguage == null) shown.code else ownCode
    }

    /**
     * The tap on a tile. [setInterface] switches the interface at once; for a language without an interface the translation is then
     * loaded ([sample] is the preview ayah). Returns false when that load fails (no network): the interface stays English with the
     * English translation, and the tile is not chosen.
     */
    suspend fun choose(
        option: Option,
        setInterface: (AppLanguage) -> Unit,
        store: TranslationChoiceStore = TranslationChoice.store,
        sample: suspend () -> String? = { tj.app.quran_todo.ui.settings.ReadingPreviewSource.translation(AppLanguage.EN) },
    ): Boolean {
        // A translation taken for the English interface on an earlier tap goes back to English.
        if (store.editionFor(AppLanguage.EN).language.appLanguage == null) store.clear(AppLanguage.EN)
        setInterface(option.app)
        val text = option.text ?: return true
        val edition = mainEdition(text) ?: return false
        return FirstRunTranslationOffer.take(AppLanguage.EN, edition, store, sample)
    }

    /** [choose] for Swift (no default arguments there). */
    suspend fun chooseWithPreview(option: Option, setInterface: (AppLanguage) -> Unit): Boolean = choose(option, setInterface)
}
