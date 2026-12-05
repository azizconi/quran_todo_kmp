package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.i18n.AppLanguage

/** One card of "Compare translations": an edition and its text of the ayah, exactly as stored. */
class CompareRow(
    val key: String,
    /** The language of the text, named in the language of the interface ("Русский", "Turkish"). */
    val languageName: String,
    val title: String,
    val author: String,
    /** One plain line: "with short explanations" / "close to the words". */
    val description: String,
    val text: String,
    /** The edition the person reads now. */
    val current: Boolean,
)

/** The one-line descriptions of the editions, in the five languages of the interface. */
object CompareDescriptions {
    private val withNotes = LocalizedText(
        en = "With short explanations", ru = "С краткими пояснениями", tg = "Бо шарҳҳои кӯтоҳ",
        uz = "Qisqa izohlar bilan", tr = "Kısa açıklamalarla",
    )
    private val close = LocalizedText(
        en = "Close to the words", ru = "Близко к словам", tg = "Ба калимаҳо наздик",
        uz = "So‘zlarga yaqin", tr = "Kelimelere yakın",
    )

    /** Editions that explain in the text (Al-Muntakhab puts its commentary in double brackets). */
    private val byKey: Map<String, LocalizedText> = mapOf("ru.muntahab" to withNotes)

    fun of(edition: TranslationEdition, language: AppLanguage): String = (byKey[edition.key] ?: close).of(language)
}

/** What "Compare translations" lists for one ayah: the editions that are readable offline, the one being read first. */
object CompareTranslationsModel {
    /**
     * The editions in the order of the sheet: the current one, the other editions of its language, then the rest (the language of the
     * interface before the others). Retired editions and tafsirs never appear.
     */
    fun order(current: TranslationEdition, editions: List<TranslationEdition>, ui: AppLanguage): List<TranslationEdition> {
        val own = TextLanguage.of(ui)
        val usable = editions
            .filter { !TranslationCatalog.isRetired(it) && it.kind == EditionKind.TRANSLATION && it.key != current.key }
            .distinctBy { it.key }
        val sameLanguage = usable.filter { it.language == current.language }
        val rest = usable.filter { it.language != current.language }
        return listOf(current) + sameLanguage + rest.filter { it.language == own } + rest.filter { it.language != own }
    }

    /** The rows: an edition whose text of the ayah is not on the phone ([textOf] gives null or blank) is left out. */
    suspend fun rows(
        ui: AppLanguage,
        current: TranslationEdition,
        editions: List<TranslationEdition> = TranslationCatalog.offered(),
        textOf: suspend (TranslationEdition) -> String?,
    ): List<CompareRow> = order(current, editions, ui).mapNotNull { edition ->
        if (TranslationCatalog.isRetired(edition)) return@mapNotNull null
        val text = textOf(edition)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        CompareRow(
            key = edition.key,
            languageName = LanguageNames.of(edition.language.code, ui),
            title = edition.name.of(ui),
            author = edition.author.of(ui),
            description = CompareDescriptions.of(edition, ui),
            text = text,
            current = edition.key == current.key,
        )
    }
}
