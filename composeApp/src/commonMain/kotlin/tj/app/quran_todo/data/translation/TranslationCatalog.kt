package tj.app.quran_todo.data.translation

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.code
import tj.app.quran_todo.sources.DataSources
import tj.app.quran_todo.sources.SourceProfile

/** Where the text of an edition comes from. The source stays behind this enum: the rest of the app asks the repository. */
enum class TranslationOrigin {
    /** `api.alquran.cloud`: `GET /v1/surah/{n}/{id}`, and the whole Quran with `GET /v1/quran/{id}`. */
    ALQURAN_CLOUD,

    /** `api.quran.com` v4: `GET /quran/translations/{id}` (`?chapter_number=n` for one surah). */
    QURAN_COM,

    /**
     * `quranenc.com`: `GET /api/v1/translation/sura/{key}/{sura}`; there is no request for the whole Quran, so a whole edition is 114
     * requests. Its terms: the text is shown unchanged, the source (QuranEnc.com) and the version are named, the latest version is used.
     */
    QURAN_ENC,

    /**
     * `tanzil.net/trans`: plain text files (`sura|aya|text`), no API for one ayah or one surah. An edition that only Tanzil has
     * (`ru.kalam`, not on alquran.cloud) ships inside the app ([TranslationCatalog.bundledKeys]); the network is never asked for it.
     */
    TANZIL,
}

/** A translation of the meanings of the Quran, or a tafsir (an explanation of the ayah). */
enum class EditionKind { TRANSLATION, TAFSIR }

/** The script of an edition: the interface of Uzbek and Turkish is Latin, so a Cyrillic edition of them is marked in the sheet. */
enum class TranslationScript { LATIN, CYRILLIC }

/** A text in the five languages of the interface. */
class LocalizedText(val en: String, val ru: String, val tg: String, val uz: String, val tr: String) {
    fun of(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> en
        AppLanguage.RU -> ru
        AppLanguage.TG -> tg
        AppLanguage.UZ -> uz
        AppLanguage.TR -> tr
    }

    val all: List<String> get() = listOf(en, ru, tg, uz, tr)
}

/**
 * One translation of the Quran that can be shown under the ayah.
 *
 * @property key the value of the column `languageCode` of the table `ayah_translation`: the code of the language for the edition
 *   that has always been used for it (`ru`, `en`, `uz`...: the cache of the people who have the app already stays valid; see
 *   [isLegacyDefault]), the identifier of the source for the others (`ru.abuadel`, `qc:139`, `qe:russian_rwwad`).
 * @property language the language of the text: one of the five of the interface, or another ([TextLanguage]).
 * @property remoteId the identifier at the [origin]: an edition of alquran.cloud (`ru.abuadel`) or a resource of quran.com (`139`).
 * @property wireKb how much is downloaded for the whole edition (kilobytes on the wire, measured 2026-10-31 with gzip).
 * @property version the version of the edition at its source (QuranEnc numbers them: `1.0.2`); null where the source has none. It is
 *   named in the sheet and in "Sources", and kept with a downloaded edition: an edition stored in an older version says "update available".
 */
class TranslationEdition(
    val key: String,
    val language: TextLanguage,
    val origin: TranslationOrigin,
    val remoteId: String,
    val name: LocalizedText,
    val author: LocalizedText,
    val script: TranslationScript,
    val wireKb: Int,
    val version: String? = null,
    /** A translation of the meanings, or a short tafsir (an explanation: shown with its own mark, never passed off as a translation). */
    val kind: EditionKind = EditionKind.TRANSLATION,
    /**
     * False for an edition that waits for its check and its native reader (AGENTS.md, docs/redesign/TRANSLATION_QUALITY.md): it is
     * known, so a stored key still resolves, but it is never offered.
     */
    val approved: Boolean = true,
    /** A declared difference in the numbering of one surah of the source (the text is not edited, only the place it is shown under). */
    val ayahRemap: AyahRemap? = null,
) {
    /**
     * The text is in a script other than the one of the interface language: the sheet says "Cyrillic" next to it. Only for an
     * interface language written in Latin (Uzbek, Turkish, English); Kazakh or Kyrgyz are Cyrillic by nature and get no mark.
     */
    val scriptDiffersFromInterface: Boolean
        get() = script == TranslationScript.CYRILLIC && appLanguage != null && language != TextLanguage.RU && language != TextLanguage.TG
    /** Roughly how many bytes the download of the whole edition is. */
    val wireBytes: Long get() = wireKb * 1024L

    /**
     * The edition the language had before the editions were bundled (Kuliev, Elmalili, Ayati, Saheeh of Tanzil, Sodiq of quran.com).
     * Its key is the code of the language: the cache rows and the saved choices under that key keep meaning this edition.
     */
    val isLegacyDefault: Boolean get() = key == language.code

    /** The edition a new install shows for its language: the one that ships inside the app ([TranslationCatalog.defaultFor]). */
    val isDefault: Boolean get() = language.appLanguage?.let { key == TranslationCatalog.defaultFor(it).key } ?: false

    /** The language of the interface this edition belongs to, null for a text language the interface does not have. */
    val appLanguage: AppLanguage? get() = language.appLanguage
}

/**
 * The editions of the translation, by language of the text, the popular ones first. Where an edition exists at both sources,
 * alquran.cloud is used. The order of the sources: alquran.cloud, QuranEnc, quran.com; an edition that both QuranEnc and
 * quran.com have is taken from QuranEnc. Uzbek: the Latin translation of Muhammad Sodiq is the default; the other Uzbek editions
 * (quran.com 101, 127; QuranEnc `uzbek_rwwad`, `uzbek_mansour`) are Cyrillic: the two of QuranEnc are offered with the mark
 * "Cyrillic", the two of quran.com are not (they are the same texts as `uzbek_mansour` and a copy of Sodiq).
 *
 * Two kinds of "default": the legacy default of a language is the edition the app used before translations were bundled (its key is
 * the code of the language, see [TranslationEdition.isLegacyDefault]); [defaultFor] is the edition a new install shows, one that
 * ships inside the app (`qc:84` Taqi Usmani, `ru.muntahab` Al-Muntakhab, QuranEnc `turkish_shahin`, `tajik_arifi`, `uzbek_sadiq`).
 * From 2026-12-01 to 2026-12-06 these five were also the ONLY editions the five interface languages offered; since 2026-12-06 the
 * second editions that passed the checks are offered after the default (see [TranslationCatalog.retiredKeys]).
 */
object TranslationCatalog {
    private fun l(en: String, ru: String = en, tg: String = ru, uz: String = en, tr: String = en) = LocalizedText(en, ru, tg, uz, tr)

    private fun qe(
        id: String,
        language: AppLanguage,
        name: LocalizedText,
        author: LocalizedText,
        kb: Int,
        version: String?,
        script: TranslationScript = scriptOf(language),
    ) = TranslationEdition("qe:$id", TextLanguage.of(language), TranslationOrigin.QURAN_ENC, id, name, author, script, kb, version)

    private fun scriptOf(language: AppLanguage) =
        if (language == AppLanguage.RU || language == AppLanguage.TG) TranslationScript.CYRILLIC else TranslationScript.LATIN

    private fun aq(
        id: String,
        language: AppLanguage,
        name: LocalizedText,
        author: LocalizedText,
        kb: Int,
        default: Boolean = false,
    ) = TranslationEdition(if (default) language.code else id, TextLanguage.of(language), TranslationOrigin.ALQURAN_CLOUD, id, name, author, scriptOf(language), kb)

    private fun qc(
        id: Int,
        language: AppLanguage,
        name: LocalizedText,
        author: LocalizedText,
        kb: Int,
        default: Boolean = false,
    ) = TranslationEdition(if (default) language.code else "qc:$id", TextLanguage.of(language), TranslationOrigin.QURAN_COM, id.toString(), name, author, scriptOf(language), kb)

    private val russian = listOf(
        qe(
            "russian_rwwad", AppLanguage.RU, l("Rowwad Center", "Центр «Рувад»", "Маркази «Рувад»", "«Rowwad» markazi", "Rowwad Çeviri Merkezi"),
            l("Rowwad Translation Center", "Центр перевода «Рувад»", "Маркази тарҷумаи «Рувад»", "«Rowwad» tarjima markazi", "Rowwad Çeviri Merkezi"),
            1088, null,
        ),
        aq(
            "ru.kuliev", AppLanguage.RU, l("Kuliev", "Кулиев", "Қулиев", "Quliyev", "Kuliyev"),
            l("Elmir Kuliev", "Эльмир Кулиев", "Элмир Қулиев", "Elmir Quliyev", "Elmir Kuliyev"), 440, default = true,
        ),
        TranslationEdition(
            "ru.kalam", TextLanguage.of(AppLanguage.RU), TranslationOrigin.TANZIL, "ru.kalam",
            l("Kalam Sharif", "Калям Шариф", "Калам Шариф", "Kalam Sharif", "Kalâm Şerif"),
            l(
                "Spiritual Administration of Muslims of Tatarstan", "ДУМ Республики Татарстан", "Идораи рӯҳонии мусулмононии Тотористон",
                "Tatariston musulmonlari diniy idorasi", "Tataristan Müslümanları Dinî İdaresi",
            ),
            TranslationScript.CYRILLIC, 449, ayahRemap = AyahRemap.KALAM_FATIHA,
        ),
        aq(
            "ru.abuadel", AppLanguage.RU, l("Abu Adel", "Абу Адель", "Абу Адел", "Abu Adel", "Ebu Adel"),
            l("Abu Adel", "Абу Адель", "Абу Адел", "Abu Adel", "Ebu Adel"), 826,
        ),
        aq(
            "ru.muntahab", AppLanguage.RU, l("Al-Muntakhab", "Аль-Мунтахаб", "Ал-Мунтахаб", "Al-Muntaxab", "el-Müntehab"),
            l("Ministry of Awqaf of Egypt", "Министерство вакфов Египта", "Вазорати авқофи Миср", "Misr avqof vazirligi", "Mısır Evkaf Bakanlığı"), 899,
        ),
        aq(
            "ru.osmanov", AppLanguage.RU, l("Osmanov", "Османов", "Османов", "Osmanov", "Osmanov"),
            l("Magomed-Nuri Osmanov", "Магомед-Нури Османов", "Магомед-Нурӣ Османов", "Magomed-Nuri Osmanov", "Magomed-Nuri Osmanov"), 482,
        ),
        aq(
            "ru.porokhova", AppLanguage.RU, l("Porokhova", "Порохова", "Порохова", "Porohova", "Porohova"),
            l("V. Porokhova", "В. Порохова", "В. Порохова", "V. Porohova", "V. Porohova"), 523,
        ),
        aq(
            "ru.krachkovsky", AppLanguage.RU, l("Krachkovsky", "Крачковский", "Крачковский", "Krachkovskiy", "Kraçkovski"),
            l("Ignaty Krachkovsky", "Игнатий Крачковский", "Игнатий Крачковский", "Ignatiy Krachkovskiy", "Ignati Kraçkovski"), 407,
        ),
        aq(
            "ru.sablukov", AppLanguage.RU, l("Sablukov", "Саблуков", "Саблуков", "Sablukov", "Sablukov"),
            l("Gordy Sablukov", "Гордий Саблуков", "Гордий Саблуков", "Gordiy Sablukov", "Gordi Sablukov"), 447,
        ),
    )

    private val turkish = listOf(
        qe(
            "turkish_shahin", AppLanguage.TR, l("Ali Özek and others", "Али Озек и другие", "Алӣ Озек ва дигарон", "Ali Özek va boshqalar", "Ali Özek ve arkadaşları"),
            l("Dr. Ali Özek and others", "Д-р Али Озек и другие", "Доктор Алӣ Озек ва дигарон", "Dr. Ali Özek va boshqalar", "Dr. Ali Özek ve arkadaşları"), 977, "1.0.0",
        ),
        qe(
            "turkish_rwwad", AppLanguage.TR, l("Rowwad Center", "Центр «Рувад»", "Маркази «Рувад»", "«Rowwad» markazi", "Rowwad Çeviri Merkezi"),
            l("Rowwad Translation Center", "Центр перевода «Рувад»", "Маркази тарҷумаи «Рувад»", "«Rowwad» tarjima markazi", "Rowwad Çeviri Merkezi"),
            951, "1.0.4",
        ),
        aq(
            "tr.diyanet", AppLanguage.TR, l("Diyanet", "Диянет", "Диёнат", "Diyanet", "Diyanet İşleri"),
            l(
                "Presidency of Religious Affairs (Diyanet)", "Управление по делам религий Турции", "Раёсати умури динии Туркия",
                "Turkiya Diniy ishlar boshqarmasi", "Diyanet İşleri Başkanlığı",
            ),
            361,
        ),
        aq(
            "tr.yazir", AppLanguage.TR, l("Elmalılı", "Эльмалылы", "Элмалылӣ", "Elmalili", "Elmalılı"),
            l("Elmalılı Hamdi Yazır", "Эльмалылы Хамди Языр", "Элмалылӣ Ҳамдӣ Язир", "Elmalili Hamdi Yazir", "Elmalılı Hamdi Yazır"), 402,
            default = true,
        ),
        aq(
            "tr.vakfi", AppLanguage.TR, l("Diyanet Foundation", "Фонд Диянет", "Бунёди Диёнат", "Diyanet Vakfi", "Diyanet Vakfı"),
            l("Diyanet Foundation", "Фонд Диянет", "Бунёди Диёнат", "Diyanet Vakfi", "Diyanet Vakfı"), 403,
        ),
        aq(
            "tr.ates", AppLanguage.TR, l("Süleyman Ateş", "Сулейман Атеш", "Сулаймон Атеш", "Sulaymon Ateş", "Süleyman Ateş"),
            l("Süleyman Ateş", "Сулейман Атеш", "Сулаймон Атеш", "Sulaymon Ateş", "Süleyman Ateş"), 396,
        ),
        aq(
            "tr.bulac", AppLanguage.TR, l("Ali Bulaç", "Али Булач", "Алӣ Булач", "Ali Bulaç", "Ali Bulaç"),
            l("Ali Bulaç", "Али Булач", "Алӣ Булач", "Ali Bulaç", "Ali Bulaç"), 406,
        ),
        aq(
            "tr.golpinarli", AppLanguage.TR, l("Gölpınarlı", "Гёльпынарлы", "Гёлпинарлӣ", "Gölpınarlı", "Gölpınarlı"),
            l("Abdülbaki Gölpınarlı", "Абдулбаки Гёльпынарлы", "Абдулбоқӣ Гёлпинарлӣ", "Abdülbaki Gölpınarlı", "Abdülbâki Gölpınarlı"), 379,
        ),
        aq(
            "tr.ozturk", AppLanguage.TR, l("Yaşar Nuri Öztürk", "Яшар Нури Озтюрк", "Яшар Нурӣ Озтурк", "Yaşar Nuri Öztürk", "Yaşar Nuri Öztürk"),
            l("Yaşar Nuri Öztürk", "Яшар Нури Озтюрк", "Яшар Нурӣ Озтурк", "Yaşar Nuri Öztürk", "Yaşar Nuri Öztürk"), 405,
        ),
        aq(
            "tr.yildirim", AppLanguage.TR, l("Suat Yıldırım", "Суат Йылдырым", "Суат Йилдирим", "Suat Yıldırım", "Suat Yıldırım"),
            l("Suat Yıldırım", "Суат Йылдырым", "Суат Йилдирим", "Suat Yıldırım", "Suat Yıldırım"), 494,
        ),
        aq(
            "tr.yuksel", AppLanguage.TR, l("Edip Yüksel", "Эдип Юксель", "Адип Юксел", "Edip Yüksel", "Edip Yüksel"),
            l("Edip Yüksel", "Эдип Юксель", "Адип Юксел", "Edip Yüksel", "Edip Yüksel"), 354,
        ),
        qc(
            210, AppLanguage.TR, l("Dar Al-Salam", "Дар ас-Салам", "Дор ус-Салом", "Dar as-Salam", "Dârüsselâm"),
            l("Dar Al-Salam Center", "Центр «Дар ас-Салам»", "Маркази «Дор ус-Салом»", "«Dar as-Salam» markazi", "Dârüsselâm Merkezi"), 297,
        ),
        qc(
            124, AppLanguage.TR, l("Muslim Shahin", "Муслим Шахин", "Муслим Шоҳин", "Muslim Shahin", "Müslim Şahin"),
            l("Muslim Shahin", "Муслим Шахин", "Муслим Шоҳин", "Muslim Shahin", "Müslim Şahin"), 316,
        ),
        qe(
            "turkish_shaban", AppLanguage.TR, l("Shaban Britch", "Шабан Бритч", "Шабон Бритч", "Shaban Britch", "Şaban Britch"),
            l("Shaaban British", "Шабан Бритч", "Шабон Бритч", "Shaban Britch", "Şaban Britch"), 926, "1.1.0",
        ),
    )

    private val tajik = listOf(
        qe(
            "tajik_arifi", AppLanguage.TG,
            l("Rowwad Center", "Центр «Рувад»", "Маркази «Рувад»", "«Rowwad» markazi", "Rowwad Çeviri Merkezi"),
            l("Rowwad Translation Center", "Центр перевода «Рувад»", "Маркази тарҷумаи «Рувад»", "«Rowwad» tarjima markazi", "Rowwad Çeviri Merkezi"),
            1197, "1.0.2",
        ),
        aq(
            "tg.ayati", AppLanguage.TG, l("Ayati", "Аяти", "Оятӣ", "Ayotiy", "Âyetî"),
            l("Abdolmohammad Ayati", "Абдолмухаммад Аяти", "Абдулмуҳаммад Оятӣ", "Abdolmuhammad Ayotiy", "Abdolmuhammed Âyetî"), 419,
            default = true,
        ),
        qc(
            139, AppLanguage.TG,
            l("Khawaja Mirof & Khawaja Mir", "Хаджа Мироф и Хаджа Мир", "Хоҷа Мироф ва Хоҷа Мир", "Xoja Mirof va Xoja Mir", "Hâce Mirof ve Hâce Mir"),
            l("Khawaja Mirof & Khawaja Mir", "Хаджа Мироф и Хаджа Мир", "Хоҷа Мироф ва Хоҷа Мир", "Xoja Mirof va Xoja Mir", "Hâce Mirof ve Hâce Mir"),
            514,
        ),
    )

    private val uzbek = listOf(
        qe(
            "uzbek_sadiq", AppLanguage.UZ, l("Muhammad Sodiq", "Мухаммад Содик", "Муҳаммад Содиқ", "Muhammad Sodiq", "Muhammed Sadık"),
            l(
                "Muhammad Sodiq Muhammad Yusuf", "Мухаммад Содик Мухаммад Юсуф", "Муҳаммад Содиқ Муҳаммад Юсуф",
                "Muhammad Sodiq Muhammad Yusuf", "Muhammed Sadık Muhammed Yusuf",
            ),
            1421, null, script = TranslationScript.CYRILLIC,
        ),
        qc(
            55, AppLanguage.UZ, l("Muhammad Sodiq", "Мухаммад Содик", "Муҳаммад Содиқ", "Muhammad Sodiq", "Muhammed Sadık"),
            l(
                "Muhammad Sodiq Muhammad Yusuf", "Мухаммад Содик Мухаммад Юсуф", "Муҳаммад Содиқ Муҳаммад Юсуф",
                "Muhammad Sodiq Muhammad Yusuf", "Muhammed Sadık Muhammed Yusuf",
            ),
            272, default = true,
        ),
        qe(
            "uzbek_rwwad", AppLanguage.UZ, l("Rowwad Center", "Центр «Рувад»", "Маркази «Рувад»", "«Rowwad» markazi", "Rowwad Çeviri Merkezi"),
            l("Rowwad Translation Center", "Центр перевода «Рувад»", "Маркази тарҷумаи «Рувад»", "«Rowwad» tarjima markazi", "Rowwad Çeviri Merkezi"),
            1046, "1.0.4", script = TranslationScript.CYRILLIC,
        ),
        qe(
            "uzbek_mansour", AppLanguage.UZ, l("Alauddin Mansour", "Алоуддин Мансур", "Алоуддин Мансур", "Alouddin Mansur", "Alaaddin Mansur"),
            l("Alauddin Mansour", "Алоуддин Мансур", "Алоуддин Мансур", "Alouddin Mansur", "Alaaddin Mansur"),
            1424, "1.0.0", script = TranslationScript.CYRILLIC,
        ),
    )

    private val english = listOf(
        qe(
            "english_saheeh", AppLanguage.EN,
            l("Saheeh International", "Сахих Интернешнл", "Саҳеҳ Интернешнл", "Saheeh International", "Saheeh International"),
            l(
                "Saheeh International, Noor International Center edition", "Сахих Интернешнл, редакция Noor International Center",
                "Саҳеҳ Интернешнл, таҳрири Noor International Center", "Saheeh International, Noor International Center tahriri",
                "Saheeh International, Noor International Center baskısı",
            ),
            979, "1.1.2",
        ),
        aq(
            "en.sahih", AppLanguage.EN, l("Saheeh International", "Сахих Интернешнл", "Саҳеҳ Интернешнл", "Saheeh International", "Saheeh International"),
            l("Saheeh International", "Сахих Интернешнл", "Саҳеҳ Интернешнл", "Saheeh International", "Saheeh International"), 360,
            default = true,
        ),
        qc(
            85, AppLanguage.EN, l("Abdel Haleem", "Абдель Халим", "Абдул Ҳалим", "Abdel Haleem", "Abdel Haleem"),
            l("M. A. S. Abdel Haleem", "М. А. С. Абдель Халим", "М. А. С. Абдул Ҳалим", "M. A. S. Abdel Haleem", "M. A. S. Abdel Haleem"), 266,
        ),
        qc(
            84, AppLanguage.EN, l("Taqi Usmani", "Таки Усмани", "Тақӣ Усмонӣ", "Taqi Usmoniy", "Takî Usmânî"),
            l("Mufti Taqi Usmani", "Муфтий Таки Усмани", "Муфтӣ Тақӣ Усмонӣ", "Mufti Taqi Usmoniy", "Müftü Takî Usmânî"), 292,
        ),
        aq(
            "en.yusufali", AppLanguage.EN, l("Yusuf Ali", "Юсуф Али", "Юсуф Алӣ", "Yusuf Ali", "Yusuf Ali"),
            l("Abdullah Yusuf Ali", "Абдулла Юсуф Али", "Абдуллоҳ Юсуф Алӣ", "Abdullah Yusuf Ali", "Abdullah Yusuf Ali"), 407,
        ),
        aq(
            "en.pickthall", AppLanguage.EN, l("Pickthall", "Пикталл", "Пикталл", "Pickthall", "Pickthall"),
            l("Marmaduke Pickthall", "Мармадьюк Пикталл", "Мармадюк Пикталл", "Marmaduke Pickthall", "Marmaduke Pickthall"), 361,
        ),
        aq(
            "en.hilali", AppLanguage.EN, l("Hilali & Khan", "Хилали и Хан", "Ҳилолӣ ва Хон", "Hilali va Khan", "Hilali ve Khan"),
            l(
                "Muhammad Taqi-ud-Din al-Hilali and Muhammad Muhsin Khan", "Мухаммад Такиюддин аль-Хилали и Мухаммад Мухсин Хан",
                "Муҳаммад Тақиуддин ал-Ҳилолӣ ва Муҳаммад Муҳсин Хон", "Muhammad Taqiyuddin al-Hilali va Muhammad Muhsin Khan",
                "Muhammed Takıyyüddin el-Hilali ve Muhammed Muhsin Han",
            ),
            452,
        ),
        aq(
            "en.itani", AppLanguage.EN, l("Clear Quran (Itani)", "Ясный Коран (Итани)", "Қуръони равшан (Итанӣ)", "Clear Quran (Itani)", "Clear Quran (Itani)"),
            l("Talal Itani", "Талал Итани", "Талал Итанӣ", "Talal Itani", "Talal Itani"), 337,
        ),
        aq(
            "en.asad", AppLanguage.EN, l("Asad", "Асад", "Асад", "Asad", "Esed"),
            l("Muhammad Asad", "Мухаммад Асад", "Муҳаммад Асад", "Muhammad Asad", "Muhammed Esed"), 463,
        ),
    )

    private fun language(code: String) = TextLanguage.byCode(code) ?: error("unknown text language $code")

    /**
     * Second editions of the languages of the generated list (waves A and B), after the edition of that list so that the first one of a
     * language stays the first (docs/redesign/TRANSLATION_PICKER_PLAN.md; checks in docs/redesign/TRANSLATION_QUALITY.md).
     */
    private val secondEditions = listOf(
        TranslationEdition(
            "qe:french_rashid", language("fr"), TranslationOrigin.QURAN_ENC, "french_rashid",
            l("Rachid Maach", "Рашид Маач", "Рашид Маач", "Rashid Maach", "Raşid Maâş"),
            l("Rachid Maach", "Рашид Маач", "Рашид Маач", "Rashid Maach", "Raşid Maâş"),
            TranslationScript.LATIN, 393, "1.0.3",
        ),
        TranslationEdition(
            "de.zaidan", language("de"), TranslationOrigin.ALQURAN_CLOUD, "de.zaidan",
            l("Amir Zaidan", "Амир Зайдан", "Амир Зайдон", "Amir Zaydan", "Amir Zeydan"),
            l("Amir Zaidan (At-Tafsir)", "Амир Зайдан (ат-Тафсир)", "Амир Зайдон (ат-Тафсир)", "Amir Zaydan (at-Tafsir)", "Amir Zeydan (et-Tefsir)"),
            TranslationScript.LATIN, 396,
        ),
    )

    /** Every edition, by language of the text in the order of the pickers. */
    val all: List<TranslationEdition> = russian + turkish + tajik + uzbek + english + GeneratedEditions.all + secondEditions

    private val byKey: Map<String, TranslationEdition> = all.associateBy { it.key }

    fun byKey(key: String?): TranslationEdition? = key?.let(byKey::get)

    /** The editions of one language of the text, the popular ones first. */
    fun editionsOf(language: AppLanguage): List<TranslationEdition> = editionsIn(TextLanguage.of(language))

    /** The editions written in [language]: the default of the language first (the one inside the app), then in the order of [all]. */
    fun editionsIn(language: TextLanguage): List<TranslationEdition> =
        offered().filter { it.language == language }.sortedByDescending { it.isDefault }

    /** The text languages that have at least one edition on offer: the five of the interface first, then the others. */
    fun textLanguages(): List<TextLanguage> {
        val present = offered().map { it.language }.toSet()
        return TextLanguage.all.filter { it in present }
    }

    /** The editions that ship inside the app, by language: the default of a new install (before a choice is made). */
    private val bundledDefaults: Map<AppLanguage, String> = mapOf(
        AppLanguage.EN to "qc:84",
        AppLanguage.RU to "ru.muntahab",
        AppLanguage.TR to "qe:turkish_shahin",
        AppLanguage.TG to "qe:tajik_arifi",
        AppLanguage.UZ to "qe:uzbek_sadiq",
    )

    /** The five editions a new install shows (one per language of the interface); each of them also ships inside the app. */
    val defaultKeys: Set<String> = bundledDefaults.values.toSet()

    /**
     * Every edition that ships inside the app (the keys of the manifest `files/translations/index.json`): the five defaults and
     * `ru.kalam`, which only Tanzil has and so cannot be fetched at run time (a plain file on tanzil.net, no API).
     */
    val bundledKeys: Set<String> = defaultKeys + "ru.kalam"

    /** The edition a language of the interface shows until a choice is made (a new install): the one bundled with the app. */
    fun defaultFor(language: AppLanguage): TranslationEdition = byKey.getValue(bundledDefaults.getValue(language))

    /** The edition the language had before translations were bundled; its key is the code of the language (the old cache key). */
    fun legacyDefaultFor(language: AppLanguage): TranslationEdition = all.first { it.appLanguage == language && it.isLegacyDefault }

    /** The picker, below "Other languages": every edition that is not in the language of the interface. */
    fun otherLanguages(language: AppLanguage): List<TranslationEdition> = offered().filter { it.appLanguage != language }

    /**
     * Editions with confirmed errors in the text (docs/redesign/TRANSLATION_QUALITY.md): never offered and never shown, even when a
     * saved choice or a backup names them ([TranslationChoiceStore.editionFor] falls back to the default). They stay in [all] so
     * that the old key still resolves for the migration and the welcome ("your translation was replaced").
     *
     * `tg` = Ayati (Tanzil): 2:127 says Isroil instead of Ismoil, 10:40 has an OCR artifact.
     * `tr.diyanet` = Diyanet (Tanzil): 19:58 error confirmed in the review of 2026-11-29. `tr.ozturk` = Yasar Nuri Ozturk and
     * `ru.porokhova` = Porokhova: not of an authoritative body (AGENTS.md rule), withdrawn with the others. People on them are moved to
     * the bundled QuranEnc edition of the language ([StoredTranslationUpgrade] says so once).
     * `ru.krachkovsky` = Krachkovsky (academic orientalist) and `ru.sablukov` = Sablukov (missionary translation): neither is
     * published or reviewed by a recognized Islamic body nor accepted by Sunni scholars (AGENTS.md rule), withdrawn on 2026-11-29.
     * `qe:turkish_rwwad` and `qe:uzbek_rwwad` = Rowwad: Salafi literal reading of the attributes, owner decision 2026-11-30
     * (docs/redesign/TRANSLATION_DEFAULTS_2026-11-30.md). Turkish users are moved to `turkish_shahin`, Uzbek ones to `uzbek_sadiq`.
     *
     * 2026-12-01 (owner): one edition per interface language, none with a Salafi reading of the attributes of Allah. Every other
     * edition of ru/en/tr/tg/uz is retired; the legacy keys `ru`, `en`, `tr`, `uz` (Kuliev, Saheeh of Tanzil, Elmalili, Sodiq of
     * quran.com) are among them. The kept ones: `ru.muntahab`, `qc:84`, `qe:turkish_shahin`, `qe:tajik_arifi`, `qe:uzbek_sadiq`.
     *
     * 2026-12-06 (owner plan, docs/redesign/TRANSLATION_PICKER_PLAN.md): second editions come back after the four gates of AGENTS.md
     * (docs/redesign/TRANSLATION_QUALITY.md, TRANSLATION_AI_REVIEW_2026-12-06.md): `qc:85` Abdel Haleem, `en.yusufali` Yusuf Ali,
     * `tr` (the key of Elmalili, Tanzil `tr.yazir`) and `qe:uzbek_mansour` are taken off this list. The defaults do not change.
     */
    val retiredKeys: Set<String> = setOf(
        "tg", "tr.diyanet", "tr.ozturk", "ru.porokhova", "ru.krachkovsky", "ru.sablukov",
        "qe:turkish_rwwad", "qe:uzbek_rwwad",
        // Russian
        "qe:russian_rwwad", "ru", "ru.abuadel", "ru.osmanov",
        // English
        "qe:english_saheeh", "en", "en.hilali", "en.pickthall", "en.itani", "en.asad",
        // Turkish
        "tr.vakfi", "tr.ates", "tr.bulac", "tr.golpinarli", "tr.yildirim", "tr.yuksel", "qc:210", "qc:124", "qe:turkish_shaban",
        // Tajik
        "qc:139",
        // Uzbek
        "uz",
        // Owner decision 2026-12-06: Rashid Maach (20:5 "s'est élevé", 2:255 footstool note) and Zaidan (no outside review) not shown.
        "qe:french_rashid", "de.zaidan",
    )

    fun isRetired(edition: TranslationEdition): Boolean = edition.key in retiredKeys

    /** The editions the picker offers: the same on both platforms (owner decision 2026-12-01), never a [retired][retiredKeys] one. [all] stays whole so a saved choice still resolves. */
    fun offered(profile: SourceProfile = DataSources.profile): List<TranslationEdition> =
        all.filter { (it.approved || reviewMode) && profile.translationAllowed(it) && !isRetired(it) }

    /**
     * Debug builds only, and only when asked for at launch (Android: the extra `qhTranslationReview`, iOS: `-qhTranslationReview
     * YES`): the editions still waiting for approval are offered too, marked, so that a native reader can read them on a phone
     * (AGENTS.md: the human check). A release build never sets it.
     */
    var reviewMode: Boolean = false
}
