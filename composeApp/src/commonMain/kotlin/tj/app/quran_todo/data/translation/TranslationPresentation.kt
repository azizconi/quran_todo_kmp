package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.i18n.AppLanguage

/** The one short hint in plain words on the card of an edition: how it reads, not who made it. */
enum class EditionStyle { EXPLAINED, LITERAL, PLAIN, CLASSIC, OLD_STYLE }

/**
 * How an edition looks in the new picker (docs/redesign/TRANSLATION_PICKER_PLAN.md section 4): the hint, the cover of its "book", and
 * the lines of "About the translation". Data only: a new edition added to the catalog gets the generic entry until it has its own.
 *
 * @property cover the colour of the cover, 0xAARRGGBB; the cover is the one place where literal colours are allowed (the app palette
 * has no colour per edition).
 * @property byline the short line under the title on the card ("Mufti Taqi Usmani, Karachi").
 * @property madeBy "Who made it".
 * @property reviewedBy "Who checked it" (or who published it, when that is all that is known).
 * @property reads "How it reads", one line.
 */
class EditionPresentation(
    val style: EditionStyle,
    val cover: Long,
    val byline: LocalizedText,
    val madeBy: LocalizedText,
    val reviewedBy: LocalizedText,
    val reads: LocalizedText,
)

object TranslationPresentation {
    private fun l(en: String, ru: String, tg: String, uz: String, tr: String) = LocalizedText(en, ru, tg, uz, tr)

    private const val GREEN = 0xFF0E6B52L

    /** The covers of the editions without an entry of their own: picked by the key, so an edition keeps its colour. */
    private val spare = longArrayOf(0xFF26496EL, 0xFF8A3B2EL, 0xFF5B3A6BL, 0xFF7A5C1EL, 0xFF1F5F66L)

    private val styleNames: Map<EditionStyle, LocalizedText> = mapOf(
        EditionStyle.EXPLAINED to l("With explanations", "С пояснениями", "Бо шарҳ", "Izohli", "Açıklamalı"),
        EditionStyle.LITERAL to l("Close to the text", "Ближе к тексту", "Наздик ба матн", "Matnga yaqin", "Metne yakın"),
        EditionStyle.PLAIN to l("Plain language", "Простой язык", "Забони оддӣ", "Oddiy til", "Sade dil"),
        EditionStyle.CLASSIC to l("Classic", "Классика", "Классикӣ", "Klassik", "Klasik"),
        EditionStyle.OLD_STYLE to l("Old style", "Старый слог", "Услуби кӯҳна", "Eski uslub", "Eski üslup"),
    )

    private val styleReads: Map<EditionStyle, LocalizedText> = mapOf(
        EditionStyle.EXPLAINED to l(
            "The meaning of the ayah with explanations", "Смысл аята и пояснения", "Маънои оят ва шарҳҳо", "Oyat ma’nosi va izohlar", "Ayetin anlamı ve açıklamalar",
        ),
        EditionStyle.LITERAL to l(
            "Follows the Arabic words closely", "Идёт за словами арабского текста", "Аз паи калимаҳои матни арабӣ меравад",
            "Arabcha so‘zlarga yaqin boradi", "Arapça sözcükleri yakından izler",
        ),
        EditionStyle.PLAIN to l("Short and easy sentences", "Короткие простые фразы", "Ҷумлаҳои кӯтоҳ ва оддӣ", "Qisqa va oddiy gaplar", "Kısa ve sade cümleler"),
        EditionStyle.CLASSIC to l("A well-known translation of its language", "Известный перевод своего языка", "Тарҷумаи маъруфи забони худ", "Tilining mashhur tarjimasi", "Dilinin tanınmış çevirisi"),
        EditionStyle.OLD_STYLE to l("Older, more solemn wording", "Старинный, торжественный слог", "Услуби кӯҳна ва расмӣ", "Eski, tantanavor uslub", "Eski, ağır bir üslup"),
    )

    private val publisherNames: Map<TranslationOrigin, LocalizedText> = mapOf(
        TranslationOrigin.QURAN_ENC to l(
            "QuranEnc.com (Rowwad Translation Center)", "QuranEnc.com (Центр перевода «Рувад»)", "QuranEnc.com (Маркази тарҷумаи «Рувад»)",
            "QuranEnc.com («Rowwad» tarjima markazi)", "QuranEnc.com (Rowwad Çeviri Merkezi)",
        ),
        TranslationOrigin.ALQURAN_CLOUD to l("Tanzil.net project", "Проект Tanzil.net", "Лоиҳаи Tanzil.net", "Tanzil.net loyihasi", "Tanzil.net projesi"),
        TranslationOrigin.QURAN_COM to l("Quran.com", "Quran.com", "Quran.com", "Quran.com", "Quran.com"),
    )

    /** The entries written by hand: the five editions that ship in the app. Facts from docs/redesign/TRANSLATION_DEFAULTS_2026-11-30.md. */
    private val own: Map<String, EditionPresentation> = mapOf(
        "ru.muntahab" to EditionPresentation(
            EditionStyle.EXPLAINED, GREEN,
            byline = l("Al-Azhar, Egypt", "Аль-Азхар, Египет", "Ал-Азҳар, Миср", "Al-Azhar, Misr", "Ezher, Mısır"),
            madeBy = l("A commission of Al-Azhar scholars", "Комиссия учёных Аль-Азхара", "Комиссияи уламои Ал-Азҳар", "Al-Azhar ulamolari komissiyasi", "Ezher alimlerinden oluşan bir komisyon"),
            reviewedBy = l(
                "Supreme Council for Islamic Affairs, Egypt", "Высший совет по делам ислама, Египет", "Шӯрои олии корҳои ислом, Миср",
                "Islom ishlari oliy kengashi, Misr", "İslam İşleri Yüksek Kurulu, Mısır",
            ),
            reads = l(
                "The meaning of the ayah and explanations in brackets", "Смысл аята и пояснения в скобках", "Маънои оят ва шарҳҳо дар қавс",
                "Oyat ma’nosi va qavs ichida izohlar", "Ayetin anlamı ve parantez içinde açıklamalar",
            ),
        ),
        "qc:84" to EditionPresentation(
            EditionStyle.EXPLAINED, GREEN,
            byline = l("Mufti Taqi Usmani, Karachi", "Муфтий Таки Усмани, Карачи", "Муфтӣ Тақӣ Усмонӣ, Карочӣ", "Mufti Taqi Usmoniy, Karachi", "Müftü Takî Usmânî, Karaçi"),
            madeBy = l("Mufti Muhammad Taqi Usmani", "Муфтий Мухаммад Таки Усмани", "Муфтӣ Муҳаммад Тақӣ Усмонӣ", "Mufti Muhammad Taqi Usmoniy", "Müftü Muhammed Takî Usmânî"),
            reviewedBy = l(
                "Published by Maktaba Ma'ariful Quran, Karachi", "Издано Maktaba Ma'ariful Quran, Карачи", "Нашри Maktaba Ma'ariful Quran, Карочӣ",
                "Maktaba Ma'ariful Quran, Karachi nashri", "Maktaba Ma'ariful Quran, Karaçi yayını",
            ),
            reads = l("Clear modern English with notes", "Ясный современный английский с пояснениями", "Англисии равшани муосир бо шарҳҳо", "Aniq zamonaviy inglizcha, izohlar bilan", "Açık, çağdaş İngilizce ve notlar"),
        ),
        "qe:turkish_shahin" to EditionPresentation(
            EditionStyle.EXPLAINED, GREEN,
            byline = l("Ali Özek and others, Turkey", "Али Озек и др., Турция", "Алӣ Озек ва дигарон, Туркия", "Ali Özek va boshqalar, Turkiya", "Ali Özek ve arkadaşları, Türkiye"),
            madeBy = l("Prof. Ali Özek and a group of theologians", "Проф. Али Озек и группа богословов", "Проф. Алӣ Озек ва гурӯҳи уламо", "Prof. Ali Özek va ilohiyotchilar guruhi", "Prof. Ali Özek ve ilahiyatçı bir grup"),
            reviewedBy = l("Türkiye Diyanet Foundation", "Фонд Диянета Турции", "Бунёди Диёнати Туркия", "Turkiya Diyanet fondi", "Türkiye Diyanet Vakfı"),
            reads = l("The meal of the ayah with explanations", "Смысл аята с пояснениями", "Маънои оят бо шарҳҳо", "Oyat ma’nosi izohlar bilan", "Ayetin meali ve açıklamaları"),
        ),
        "qe:tajik_arifi" to EditionPresentation(
            EditionStyle.LITERAL, GREEN,
            byline = l("Rowwad Center, QuranEnc", "Центр «Рувад», QuranEnc", "Маркази «Рувад», QuranEnc", "«Rowwad» markazi, QuranEnc", "Rowwad Merkezi, QuranEnc"),
            madeBy = l("Rowwad Translation Center", "Центр перевода «Рувад»", "Маркази тарҷумаи «Рувад»", "«Rowwad» tarjima markazi", "Rowwad Çeviri Merkezi"),
            reviewedBy = l("QuranEnc.com", "QuranEnc.com", "QuranEnc.com", "QuranEnc.com", "QuranEnc.com"),
            reads = l("Close to the words, added words in brackets", "Близко к словам, добавленные слова в скобках", "Наздик ба калимаҳо, калимаҳои илова дар қавс", "So‘zlarga yaqin, qo‘shilgan so‘zlar qavsda", "Sözcüklere yakın, eklenen sözcükler parantezde"),
        ),
        "qe:uzbek_sadiq" to EditionPresentation(
            EditionStyle.EXPLAINED, GREEN,
            byline = l("Muhammad Sodiq, Tashkent", "Мухаммад Содик, Ташкент", "Муҳаммад Содиқ, Тошканд", "Muhammad Sodiq, Toshkent", "Muhammed Sadık, Taşkent"),
            madeBy = l("Muhammad Sodiq Muhammad Yusuf", "Мухаммад Содик Мухаммад Юсуф", "Муҳаммад Содиқ Муҳаммад Юсуф", "Muhammad Sodiq Muhammad Yusuf", "Muhammed Sadık Muhammed Yusuf"),
            reviewedBy = l("QuranEnc.com", "QuranEnc.com", "QuranEnc.com", "QuranEnc.com", "QuranEnc.com"),
            reads = l("The meaning of the ayah, in Cyrillic Uzbek", "Смысл аята, узбекский кириллицей", "Маънои оят, ӯзбекӣ бо хатти кириллӣ", "Oyat ma’nosi, kirill yozuvida", "Ayetin anlamı, Kiril harfleriyle Özbekçe"),
        ),
    )

    private fun generic(edition: TranslationEdition): EditionPresentation {
        val style = if (edition.kind == EditionKind.TAFSIR) EditionStyle.EXPLAINED else EditionStyle.LITERAL
        val publisher = publisherNames.getValue(edition.origin)
        return EditionPresentation(
            style = style,
            cover = spare[(edition.key.hashCode() and 0x7FFFFFFF) % spare.size],
            byline = edition.author,
            madeBy = edition.author,
            reviewedBy = publisher,
            reads = styleReads.getValue(style),
        )
    }

    fun of(edition: TranslationEdition): EditionPresentation = own[edition.key] ?: generic(edition)

    fun styleLabel(style: EditionStyle, language: AppLanguage): String = styleNames.getValue(style).of(language)

    /** The letter on the cover: the first letter of the name in the interface language, upper case. */
    fun initial(edition: TranslationEdition, language: AppLanguage): String {
        val name = edition.name.of(language)
        val letter = name.firstOrNull { it.isLetterOrDigit() } ?: return "?"
        return letter.uppercaseChar().toString()
    }

    /** The site of the text, for "Source". */
    fun sourceHost(edition: TranslationEdition): String = when (edition.origin) {
        TranslationOrigin.QURAN_ENC -> "quranenc.com"
        TranslationOrigin.ALQURAN_CLOUD -> "tanzil.net"
        TranslationOrigin.QURAN_COM -> "quran.com"
    }

    /** The e-mail for an error in an edition that has no form of its own (the same address as "Contact" in the settings). */
    const val REPORT_EMAIL = "azizconi1@gmail.com"

    /**
     * Where "Found a mistake? Report" goes: the remarks form of QuranEnc for its editions (the page of the ayah, as the reader's
     * "Error in the translation"), for the others a `mailto:` with the edition and the ayah in the subject.
     */
    fun reportUrl(edition: TranslationEdition, surah: Int, ayah: Int, language: AppLanguage): String? =
        TranslationReport.urlFor(edition, surah, ayah, language)
            ?: ("mailto:$REPORT_EMAIL?subject=Translation%20" + edition.key.replace(":", "%3A") + "%20$surah%3A$ayah")
}
