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
        TranslationOrigin.TANZIL to l("Tanzil.net project", "Проект Tanzil.net", "Лоиҳаи Tanzil.net", "Tanzil.net loyihasi", "Tanzil.net projesi"),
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
        // Second editions (docs/redesign/TRANSLATION_QUALITY.md, section "2026-12-06"): the facts are those of the record there.
        "qc:85" to EditionPresentation(
            EditionStyle.PLAIN, 0xFF26496EL,
            byline = l("M. A. S. Abdel Haleem, Oxford", "М. А. С. Абдель Халим, Оксфорд", "М. А. С. Абдул Ҳалим, Оксфорд", "M. A. S. Abdel Haleem, Oksford", "M. A. S. Abdel Haleem, Oxford"),
            madeBy = l(
                "Prof. M. A. S. Abdel Haleem, an Al-Azhar graduate, professor at SOAS (University of London)",
                "Проф. М. А. С. Абдель Халим, выпускник Аль-Азхара, профессор SOAS (Лондонский университет)",
                "Проф. М. А. С. Абдул Ҳалим, фориғуттаҳсили Ал-Азҳар, профессори SOAS (Донишгоҳи Лондон)",
                "Prof. M. A. S. Abdel Haleem, Al-Azhar bitiruvchisi, SOAS (London universiteti) professori",
                "Prof. M. A. S. Abdel Haleem, Ezher mezunu, SOAS (Londra Üniversitesi) profesörü",
            ),
            reviewedBy = l(
                "Oxford University Press (Oxford World's Classics, 2004)", "Oxford University Press (серия Oxford World's Classics, 2004)",
                "Oxford University Press (силсилаи Oxford World's Classics, 2004)", "Oxford University Press (Oxford World's Classics turkumi, 2004)",
                "Oxford University Press (Oxford World's Classics dizisi, 2004)",
            ),
            reads = l(
                "Plain modern English, short sentences", "Простой современный английский, короткие фразы", "Англисии оддии муосир, ҷумлаҳои кӯтоҳ",
                "Oddiy zamonaviy inglizcha, qisqa gaplar", "Sade, çağdaş İngilizce, kısa cümleler",
            ),
        ),
        "en.yusufali" to EditionPresentation(
            EditionStyle.OLD_STYLE, 0xFF7A5C1EL,
            byline = l("Abdullah Yusuf Ali, 1934", "Абдулла Юсуф Али, 1934", "Абдуллоҳ Юсуф Алӣ, 1934", "Abdullah Yusuf Ali, 1934", "Abdullah Yusuf Ali, 1934"),
            madeBy = l(
                "Abdullah Yusuf Ali (1872-1953), first published in 1934", "Абдулла Юсуф Али (1872-1953), первое издание 1934 года",
                "Абдуллоҳ Юсуф Алӣ (1872-1953), нашри аввал соли 1934", "Abdullah Yusuf Ali (1872-1953), birinchi nashri 1934-yilda",
                "Abdullah Yusuf Ali (1872-1953), ilk baskısı 1934",
            ),
            reviewedBy = l(
                "A standard English translation in Sunni countries; revised editions were printed by the King Fahd Complex",
                "Давний стандартный английский перевод в суннитских странах; исправленные издания печатал Комплекс имени короля Фахда",
                "Тарҷумаи стандартии англисӣ дар кишварҳои суннӣ; нашрҳои таҷдидшударо Маҷмааи шоҳ Фаҳд чоп кардааст",
                "Sunniy mamlakatlarda keng qo‘llanilgan inglizcha tarjima; qayta ko‘rilgan nashrlarini Qirol Fahd majmuasi chop etgan",
                "Sünni ülkelerde yaygın bir İngilizce çeviri; gözden geçirilmiş baskılarını Kral Fahd Kompleksi bastı",
            ),
            reads = l(
                "Old, solemn English (thee, thou), explanations in brackets", "Старинный торжественный английский (thee, thou), пояснения в скобках",
                "Англисии кӯҳна ва расмӣ (thee, thou), шарҳҳо дар қавс", "Eski, tantanavor inglizcha (thee, thou), qavs ichida izohlar",
                "Eski, ağır İngilizce (thee, thou), parantez içinde açıklamalar",
            ),
        ),
        "tr" to EditionPresentation(
            EditionStyle.CLASSIC, 0xFF8A3B2EL,
            byline = l("Elmalılı Hamdi Yazır, 1935", "Эльмалылы Хамди Языр, 1935", "Элмалылӣ Ҳамдӣ Язир, 1935", "Elmalili Hamdi Yazir, 1935", "Elmalılı Hamdi Yazır, 1935"),
            madeBy = l(
                "Elmalılı Muhammed Hamdi Yazır (1878-1942), an Ottoman Hanafi scholar", "Эльмалылы Мухаммед Хамди Языр (1878-1942), османский ханафитский богослов",
                "Элмалылӣ Муҳаммад Ҳамдӣ Язир (1878-1942), уламои ҳанафии усмонӣ", "Elmalili Muhammed Hamdi Yazir (1878-1942), Usmoniylar davrining hanafiy olimi",
                "Elmalılı Muhammed Hamdi Yazır (1878-1942), Osmanlı Hanefî âlimi",
            ),
            reviewedBy = l(
                "Written on the commission of the Turkish state for «Hak Dini Kur'an Dili» (1935-38)", "Создан по заказу турецкого государства для «Hak Dini Kur'an Dili» (1935-38)",
                "Бо фармоиши давлати Туркия барои «Hak Dini Kur'an Dili» навишта шудааст (1935-38)", "Turkiya davlati buyurtmasi bilan «Hak Dini Kur'an Dili» uchun yozilgan (1935-38)",
                "Türk devletinin siparişiyle «Hak Dini Kur'an Dili» için yazıldı (1935-38)",
            ),
            reads = l(
                "Classic Turkish of the early 20th century; in some places one text stands under neighbouring ayahs",
                "Классический турецкий начала XX века; местами один текст стоит под соседними аятами",
                "Туркии классикии аввали асри XX; дар баъзе ҷойҳо як матн зери оятҳои ҳамсоя меояд",
                "XX asr boshidagi klassik turkcha; ba’zi joylarda qo‘shni oyatlar ostida bitta matn turadi",
                "20. yüzyıl başının klasik Türkçesi; bazı yerlerde komşu ayetlerin altında aynı metin durur",
            ),
        ),
        "qe:uzbek_mansour" to EditionPresentation(
            EditionStyle.LITERAL, 0xFF1F5F66L,
            byline = l("Alauddin Mansour, Uzbekistan", "Алоуддин Мансур, Узбекистан", "Алоуддин Мансур, Ӯзбекистон", "Alouddin Mansur, O‘zbekiston", "Alaaddin Mansur, Özbekistan"),
            madeBy = l(
                "Sheikh Alouddin Mansur (died 2020)", "Шейх Алоуддин Мансур (ум. 2020)", "Шайх Алоуддин Мансур (ваф. 2020)", "Shayx Alouddin Mansur (vafoti 2020)", "Şeyh Alaaddin Mansur (ö. 2020)",
            ),
            reviewedBy = l(
                "Named the best in a competition of the Muslim Spiritual Administration of Central Asia and Kazakhstan; published on QuranEnc.com",
                "Признан лучшим на конкурсе Духовного управления мусульман Средней Азии и Казахстана; опубликован на QuranEnc.com",
                "Дар озмуни Идораи рӯҳонии мусулмонони Осиёи Марказӣ ва Қазоқистон беҳтарин шинохта шуд; дар QuranEnc.com нашр шудааст",
                "Markaziy Osiyo va Qozog‘iston musulmonlari diniy idorasi tanlovida eng yaxshisi deb topilgan; QuranEnc.com’da e’lon qilingan",
                "Orta Asya ve Kazakistan Müslümanları Dinî İdaresi yarışmasında en iyi seçildi; QuranEnc.com'da yayımlandı",
            ),
            reads = l(
                "Close to the Arabic words, Cyrillic Uzbek, explanations in brackets", "Близко к арабским словам, узбекский кириллицей, пояснения в скобках",
                "Наздик ба калимаҳои арабӣ, ӯзбекӣ бо хатти кириллӣ, шарҳҳо дар қавс", "Arabcha so‘zlarga yaqin, kirill yozuvida, qavs ichida izohlar",
                "Arapça sözcüklere yakın, Kiril harfleriyle Özbekçe, parantez içinde açıklamalar",
            ),
        ),
        "ru.kalam" to EditionPresentation(
            EditionStyle.EXPLAINED, 0xFF5B3A6BL,
            byline = l("Muftiate of Tatarstan, 2019", "ДУМ Республики Татарстан, 2019", "Идораи рӯҳонии Тотористон, 2019", "Tatariston diniy idorasi, 2019", "Tataristan Dinî İdaresi, 2019"),
            madeBy = l(
                "About 40 translators for seven years, led by Ahmad Abu Yahya al-Hanafi (Kazan Islamic University)",
                "Около 40 переводчиков за семь лет под руководством Ахмада Абу Яхьи аль-Ханафи (Казанский исламский университет)",
                "Тақрибан 40 тарҷумон дар муддати ҳафт сол таҳти роҳбарии Аҳмад Абӯ Яҳё ал-Ҳанафӣ (Донишгоҳи исломии Қазон)",
                "Taxminan 40 tarjimon yetti yil davomida Ahmad Abu Yahyo al-Hanafiy (Qozon islom universiteti) rahbarligida",
                "Yaklaşık 40 çevirmen, yedi yılda, Ahmed Ebu Yahya el-Hanefî (Kazan İslam Üniversitesi) başkanlığında",
            ),
            reviewedBy = l(
                "Approved for print by the Muftiate of Tatarstan; read by the scholars of Dagestan", "Одобрен к печати ДУМ Татарстана; рецензировали алимы Дагестана",
                "Аз ҷониби Идораи рӯҳонии Тотористон ба чоп иҷозат дода шудааст; уламои Доғистон хондаанд", "Tatariston diniy idorasi nashrga ruxsat bergan; Dog‘iston olimlari ko‘rib chiqqan",
                "Tataristan Dinî İdaresi baskıya onayladı; Dağıstan âlimleri inceledi",
            ),
            reads = l(
                "Simple modern Russian, explanations in square brackets", "Простой современный русский, пояснения в квадратных скобках",
                "Русии оддии муосир, шарҳҳо дар қавси чоркунҷа", "Oddiy zamonaviy ruscha, kvadrat qavsda izohlar", "Sade, çağdaş Rusça, köşeli parantez içinde açıklamalar",
            ),
        ),
        "de.zaidan" to EditionPresentation(
            EditionStyle.LITERAL, 0xFF8A3B2EL,
            byline = l("Amir Zaidan, 2000", "Амир Зайдан, 2000", "Амир Зайдон, 2000", "Amir Zaydan, 2000", "Amir Zeydan, 2000"),
            madeBy = l(
                "Amir Zaidan, former chairman of the Islamic Religious Community of Hesse", "Амир Зайдан, бывший председатель Исламской религиозной общины Гессена",
                "Амир Зайдон, раиси собиқи Ҷамоати динии исломии Гессен", "Amir Zaydan, Gessen islom diniy jamoasining sobiq raisi", "Amir Zeydan, Hessen İslam Dinî Cemaati'nin eski başkanı",
            ),
            reviewedBy = l(
                "Published as «At-Tafsir» (2000); the text of the Tanzil.net project; no outside review is recorded",
                "Издан как «At-Tafsir» (2000); текст проекта Tanzil.net; внешняя рецензия не известна",
                "Ҳамчун «At-Tafsir» нашр шудааст (2000); матни лоиҳаи Tanzil.net; тақризи беруна маълум нест",
                "«At-Tafsir» nomi bilan nashr etilgan (2000); Tanzil.net loyihasi matni; tashqi taqriz ma’lum emas",
                "«At-Tafsir» adıyla yayımlandı (2000); Tanzil.net projesinin metni; dış bir değerlendirme bilinmiyor",
            ),
            reads = l(
                "Close to the Arabic: Arabic terms kept (Iman, Din), ALLAH in capitals", "Близко к арабскому: арабские термины сохранены (Iman, Din), ALLAH заглавными",
                "Наздик ба арабӣ: истилоҳҳои арабӣ нигоҳ дошта шудаанд (Iman, Din), ALLAH бо ҳарфи калон",
                "Arabchaga yaqin: arabcha atamalar saqlangan (Iman, Din), ALLAH bosh harflarda", "Arapçaya yakın: Arapça terimler korunur (Iman, Din), ALLAH büyük harflerle",
            ),
        ),
        "qe:french_rashid" to EditionPresentation(
            EditionStyle.EXPLAINED, 0xFF5B3A6BL,
            byline = l("Rachid Maach, Al Bayyinah", "Рашид Маач, Al Bayyinah", "Рашид Маач, Al Bayyinah", "Rashid Maach, Al Bayyinah", "Raşid Maâş, Al Bayyinah"),
            madeBy = l(
                "Rachid Maach, who consulted scholars of Medina", "Рашид Маач, советовавшийся с учёными Медины", "Рашид Маач, ки бо уламои Мадина машварат кардааст",
                "Rashid Maach, Madina olimlari bilan maslahatlashgan", "Raşid Maâş, Medine âlimlerine danıştı",
            ),
            reviewedBy = l(
                "Second edition of Al Bayyinah; QuranEnc.com", "Второе издание Al Bayyinah; QuranEnc.com", "Нашри дувуми Al Bayyinah; QuranEnc.com",
                "Al Bayyinah nashriyotining ikkinchi nashri; QuranEnc.com", "Al Bayyinah'ın ikinci baskısı; QuranEnc.com",
            ),
            reads = l(
                "Clear modern French with many notes", "Ясный современный французский, много сносок", "Фаронсавии равшани муосир бо ҳошияҳои зиёд",
                "Aniq zamonaviy fransuzcha, ko‘p izohlar bilan", "Açık, çağdaş Fransızca, çok sayıda dipnotla",
            ),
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
        TranslationOrigin.TANZIL -> "tanzil.net"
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
