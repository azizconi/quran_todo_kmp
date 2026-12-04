package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.prayer.PrayerName
import tj.app.quran_todo.season.RamadanSummary
import tj.app.quran_todo.season.SeasonActionKind
import tj.app.quran_todo.season.SeasonCard
import tj.app.quran_todo.season.SeasonCardKind
import tj.app.quran_todo.season.SeasonNoticeTopic
import tj.app.quran_todo.season.SeasonNotifyKind

/**
 * Strings of the seasons (package J): the card of Home, the Ramadan section (hub, last ten nights, summary, khatm by prayers), the
 * settings of the seasonal notifications and the notifications themselves, in ru, en, tg, uz and tr. Each string keeps its five
 * translations on one line, in that order: `t(ru, en, tg, uz, tr)`. Texts with numbers use `{n}`-style placeholders.
 */
@Immutable
class SeasonUiCopy(val language: AppLanguage) {
    private fun t(ru: String, en: String, tg: String, uz: String, tr: String): String = when (language) {
        AppLanguage.RU -> ru
        AppLanguage.EN -> en
        AppLanguage.TG -> tg
        AppLanguage.UZ -> uz
        AppLanguage.TR -> tr
    }

    private fun String.fill(vararg values: Pair<String, Any>): String =
        values.fold(this) { text, (key, value) -> text.replace("{$key}", value.toString()) }

    private val plan: PlanCopy get() = planCopy(language)

    // -- the card of the season ---------------------------------------------------------------------------------------------

    val dismiss: String get() = t("Скрыть до завтра", "Hide until tomorrow", "То фардо пинҳон кардан", "Ertagacha yashirish", "Yarına kadar gizle")
    val openAction: String get() = t("Открыть", "Open", "Кушодан", "Ochish", "Aç")
    val lessonAction: String get() = t("К уроку", "To the lesson", "Ба дарс", "Darsga", "Derse git")
    val readAction: String get() = t("Читать", "Read", "Хондан", "O'qish", "Oku")
    val createAction: String get() = t("Создать план", "Create plan", "Сохтани нақша", "Reja tuzish", "Plan oluştur")
    val goalAction: String get() = t("Поставить цель", "Set the goal", "Мақсад гузоштан", "Maqsad qo'yish", "Hedef koy")

    private val eidWish: String get() = "تقبل الله منا ومنكم"

    fun cardTitle(card: SeasonCard): String = when (card.kind) {
        SeasonCardKind.SHAABAN -> t("Скоро Рамадан", "Ramadan is near", "Рамазон наздик аст", "Ramazon yaqin", "Ramazan yaklaştı")
        SeasonCardKind.RAMADAN_SOON -> t("Рамадан через {days}", "Ramadan in {days}", "Рамазон баъд аз {days}", "Ramazonga {days}", "Ramazana {days} kaldı")
            .fill("days" to plan.daysLabel(card.number))
        SeasonCardKind.RAMADAN -> t("Рамадан · день {n}", "Ramadan · day {n}", "Рамазон · рӯзи {n}", "Ramazon · {n}-kun", "Ramazan · {n}. gün")
            .fill("n" to card.number)
        SeasonCardKind.LAST_TEN -> t("Последние десять ночей", "The last ten nights", "Даҳ шаби охир", "Oxirgi o'n kecha", "Son on gece")
        SeasonCardKind.EID_FITR -> t("Ид мубарак", "Eid Mubarak", "Иди муборак", "Hayit muborak", "Bayramınız mübarek olsun")
        SeasonCardKind.SHAWWAL -> t("Шавваль", "Shawwal", "Шаввол", "Shavvol", "Şevval")
        SeasonCardKind.DHUL_HIJJAH -> t("Десять дней Зуль-хиджжи", "Ten days of Dhul Hijjah", "Даҳ рӯзи Зулҳиҷҷа", "Zulhijjaning o'n kuni", "Zilhicce'nin on günü")
        SeasonCardKind.ARAFAH -> t("День Арафа", "Day of Arafah", "Рӯзи Арафа", "Arafa kuni", "Arefe günü")
        SeasonCardKind.EID_ADHA -> t("Ид аль-Адха мубарак", "Eid al-Adha Mubarak", "Иди Қурбон муборак", "Qurbon hayiti muborak", "Kurban Bayramı mübarek olsun")
        SeasonCardKind.NEW_YEAR -> t("Новый год хиджры", "Hijri New Year", "Соли нави ҳиҷрӣ", "Hijriy yangi yil", "Hicri yılbaşı")
        SeasonCardKind.ASHURA -> t("Ашура", "Ashura", "Ошуро", "Oshuro", "Aşure")
        SeasonCardKind.FRIDAY_KAHF -> t("Пятница", "Friday", "Ҷумъа", "Juma", "Cuma")
        SeasonCardKind.NIGHT_MULK -> t("Перед сном", "Before sleep", "Пеш аз хоб", "Uxlashdan oldin", "Uyumadan önce")
    }

    fun cardBody(card: SeasonCard): String = when (card.kind) {
        SeasonCardKind.SHAABAN -> t("Повторите выученное до начала месяца.", "Review what you memorized before the month begins.", "Ҳифзшударо то оғози моҳ такрор кунед.", "Oy boshlanguncha yodlaganingizni takrorlang.", "Ay başlamadan ezberlediklerinizi tekrarlayın.")
        SeasonCardKind.RAMADAN_SOON -> t("Хатм на месяц и джуз каждого дня.", "A khatm for the month and the juz of each day.", "Хатм барои моҳ ва ҷузъи ҳар рӯз.", "Oy uchun xatm va har kunning juzi.", "Ay için hatim ve her günün cüzü.")
        SeasonCardKind.RAMADAN -> t("Джуз дня: {n} · хатм и ночи месяца", "Juz of the day: {n} · khatm and nights", "Ҷузъи рӯз: {n} · хатм ва шабҳо", "Kun juzi: {n} · xatm va kechalar", "Günün cüzü: {n} · hatim ve geceler")
            .fill("n" to card.number.coerceIn(1, 30))
        SeasonCardKind.LAST_TEN -> t("Ночь {n}: что прочитать", "Night {n}: what to read", "Шаби {n}: чӣ хонед", "{n}-kecha: nima o'qish", "{n}. gece: ne okunur").fill("n" to card.number)
        SeasonCardKind.EID_FITR, SeasonCardKind.EID_ADHA -> eidWish
        SeasonCardKind.SHAWWAL -> t("Сохраните привычку Рамадана: один урок в день.", "Keep the habit of Ramadan: one lesson a day.", "Одати Рамазонро нигоҳ доред: рӯзе як дарс.", "Ramazon odatini saqlang: kuniga bitta dars.", "Ramazan alışkanlığını koruyun: günde bir ders.")
        SeasonCardKind.DHUL_HIJJAH -> t("Хатм за десять дней: страницы на каждый день.", "A khatm in ten days: pages for each day.", "Хатм дар даҳ рӯз: саҳифаҳо барои ҳар рӯз.", "O'n kunda xatm: har kunga sahifalar.", "On günde hatim: her gün için sayfalar.")
        SeasonCardKind.ARAFAH -> t("Пусть он пройдёт в дуа и чтении Корана.", "May it pass in prayer and reading the Quran.", "Бигзор он бо дуо ва қироати Қуръон гузарад.", "Duo va Qur'on o'qish bilan o'tsin.", "Dua ve Kur'an okumakla geçsin.")
        SeasonCardKind.NEW_YEAR -> t("Цель на год: хатм за 354 дня.", "A goal for the year: a khatm in 354 days.", "Мақсад барои сол: хатм дар 354 рӯз.", "Yil maqsadi: 354 kunda xatm.", "Yıl hedefi: 354 günde hatim.")
        SeasonCardKind.ASHURA -> t("10 мухаррама. Прочитайте урок дня.", "10 Muharram. Do the lesson of the day.", "10-уми Муҳаррам. Дарси рӯзро хонед.", "10-muharram. Kun darsini bajaring.", "10 Muharrem. Günün dersini yapın.")
        SeasonCardKind.FRIDAY_KAHF -> t("Сура Аль-Кахф", "Surah Al-Kahf", "Сураи Ал-Каҳф", "Kahf surasi", "Kehf suresi")
        SeasonCardKind.NIGHT_MULK -> t("Сура Аль-Мульк", "Surah Al-Mulk", "Сураи Ал-Мулк", "Mulk surasi", "Mülk suresi")
    }

    /** The label of the button; null for a greeting that has none. */
    fun cardAction(card: SeasonCard): String? = when (card.action) {
        SeasonActionKind.OPEN_RAMADAN, SeasonActionKind.OPEN_NIGHTS -> openAction
        SeasonActionKind.OPEN_LESSON -> lessonAction
        SeasonActionKind.OPEN_SUMMARY -> summaryRow
        SeasonActionKind.OPEN_READER -> readAction
        SeasonActionKind.CREATE_KHATM ->
            if (card.kind == SeasonCardKind.NEW_YEAR) goalAction else createAction
        SeasonActionKind.NONE -> null
    }

    // -- the hub ------------------------------------------------------------------------------------------------------------

    val hubTitle: String get() = t("Рамадан", "Ramadan", "Рамазон", "Ramazon", "Ramazan")
    fun hubDay(day: Int): String = t("День {n} из 30", "Day {n} of 30", "Рӯзи {n} аз 30", "30 kundan {n}-kun", "30 günün {n}. günü").fill("n" to day)
    fun hubBefore(days: Int): String = t("Рамадан через {days}", "Ramadan in {days}", "Рамазон баъд аз {days}", "Ramazonga {days}", "Ramazana {days} kaldı")
        .fill("days" to plan.daysLabel(days))
    val hubAfter: String get() = t("Рамадан закончился", "Ramadan has ended", "Рамазон ба охир расид", "Ramazon tugadi", "Ramazan sona erdi")
    val hubOutside: String get() = t("До Рамадана далеко", "Ramadan is still far", "То Рамазон ҳанӯз дур аст", "Ramazon hali uzoq", "Ramazan henüz uzak")
    fun hubDaysLeft(days: Int): String = t("Осталось {days}", "{days} left", "Боқӣ мондааст {days}", "{days} qoldi", "{days} kaldı").fill("days" to plan.daysLabel(days))
    val nightsRow: String get() = t("Последние десять ночей", "The last ten nights", "Даҳ шаби охир", "Oxirgi o'n kecha", "Son on gece")
    val nightsRowBody: String get() = t("Чтение и дуа из Корана на каждую ночь", "A reading and prayers from the Quran for each night", "Қироат ва дуоҳо аз Қуръон барои ҳар шаб", "Har kecha uchun Qur'ondan qiroat va duolar", "Her gece için Kur'an'dan okuma ve dualar")
    val prayersRow: String get() = t("Хатм по намазам", "Khatm by prayers", "Хатм аз рӯи намозҳо", "Namozlar bo'yicha xatm", "Namazlara göre hatim")
    val prayersRowBody: String get() = t("Страницы после каждого намаза", "Pages after each prayer", "Саҳифаҳо баъд аз ҳар намоз", "Har namozdan keyin sahifalar", "Her namazdan sonra sayfalar")
    val summaryRow: String get() = t("Итоги Рамадана", "Ramadan in review", "Ҳосили Рамазон", "Ramazon yakunlari", "Ramazan özeti")
    val summaryRowBody: String get() = t("Что вы прочитали и выучили за месяц", "What you read and learned this month", "Дар ин моҳ чӣ хондед ва ёд гирифтед", "Oy davomida nima o'qidingiz va yodladingiz", "Bu ay neler okudunuz ve ezberlediniz")
    val plusBadge: String get() = "Hifz+"
    val needPlus: String get() = t("Доступно в Hifz+", "Included in Hifz+", "Дар Hifz+ мавҷуд аст", "Hifz+ da mavjud", "Hifz+ ile açılır")
    val monthPlan: String get() = t("Хатм до конца Рамадана", "Khatm until the end of Ramadan", "Хатм то охири Рамазон", "Ramazon oxirigacha xatm", "Ramazan sonuna kadar hatim")


    // -- off-season states (UX26-I): what the screen says when it is not the month, and what can be prepared now -------------------

    /** The line under "Ramadan in N days" in the hub: what to do now. */
    val hubPrepare: String get() = t(
        "Что можно подготовить: хатм на месяц и время намазов.",
        "What you can prepare now: a khatm for the month and the prayer times.",
        "Чӣ омода кардан мумкин: хатм барои моҳ ва вақти намозҳо.",
        "Hozir nimani tayyorlash mumkin: oy uchun xatm va namoz vaqtlari.",
        "Şimdi hazırlanabilecekler: ay için hatim ve namaz vakitleri.",
    )
    val hubFar: String get() = t(
        "Рамадан ещё далеко. Хатм можно начать уже сейчас, он пригодится и в обычные дни.",
        "Ramadan is still far away. You can start a khatm now, it works on ordinary days too.",
        "Рамазон ҳанӯз дур аст. Хатмро ҳоло ҳам оғоз кардан мумкин, он дар рӯзҳои оддӣ ҳам лозим мешавад.",
        "Ramazon hali uzoq. Xatmni hoziroq boshlash mumkin, u oddiy kunlarda ham kerak bo‘ladi.",
        "Ramazan henüz uzak. Hatmi şimdiden başlatabilirsiniz, sıradan günlerde de işe yarar.",
    )
    val hubEnded: String get() = t(
        "Итоги прошедшего Рамадана ждут вас ниже.",
        "The review of the Ramadan that has just ended is below.",
        "Ҳосили Рамазони гузашта поёнтар интизор аст.",
        "O‘tgan Ramazon yakunlari pastda.",
        "Geçen Ramazan’ın özeti aşağıda.",
    )
    /** The headline of a Ramadan screen out of the month: "Ramadan in 12 days", "Ramadan has ended" or "Ramadan is still far". */
    fun offSeasonHeadline(phase: tj.app.quran_todo.season.RamadanPhase, daysUntil: Int): String = when (phase) {
        tj.app.quran_todo.season.RamadanPhase.BEFORE -> hubBefore(daysUntil)
        tj.app.quran_todo.season.RamadanPhase.AFTER -> hubAfter
        else -> hubOutside
    }

    val startKhatm: String get() = t("Начать хатм", "Start a khatm", "Оғози хатм", "Xatm boshlash", "Hatim başlat")
    val nightsOff: String get() = t(
        "Откроется в Рамадан: для каждой из последних десяти ночей своя короткая подборка из Корана.",
        "Opens in Ramadan: each of the last ten nights has its own short reading from the Quran.",
        "Дар Рамазон кушода мешавад: барои ҳар як аз даҳ шаби охир як интихоби кӯтоҳ аз Қуръон.",
        "Ramazonda ochiladi: oxirgi o‘n kechaning har biri uchun Qur’ondan qisqa tanlov.",
        "Ramazan’da açılır: son on gecenin her biri için Kur’an’dan kısa bir seçki.",
    )
    val prayersOff: String get() = t(
        "Откроется в Рамадан: оставшиеся страницы делятся по намазам до конца месяца.",
        "Opens in Ramadan: the pages that are left are shared between the prayers until the end of the month.",
        "Дар Рамазон кушода мешавад: саҳифаҳои мондашуда то охири моҳ байни намозҳо тақсим мешаванд.",
        "Ramazonda ochiladi: qolgan sahifalar oy oxirigacha namozlar bo‘yicha taqsimlanadi.",
        "Ramazan’da açılır: kalan sayfalar ay sonuna kadar namazlara bölünür.",
    )
    val prayersPrepare: String get() = t(
        "Пока можно выбрать город: время намаза считается на телефоне.",
        "For now you can choose a city: prayer times are computed on the phone.",
        "Ҳоло шаҳрро интихоб кардан мумкин: вақти намоз дар телефон ҳисоб мешавад.",
        "Hozircha shaharni tanlash mumkin: namoz vaqti telefonda hisoblanadi.",
        "Şimdilik şehir seçebilirsiniz: namaz vakitleri telefonda hesaplanır.",
    )
    /** The summary before the month and when it is far: nothing to show yet. */
    val summaryWait: String get() = t(
        "Итоги появятся после Рамадана.", "The review will appear after Ramadan.", "Ҳосил баъд аз Рамазон пайдо мешавад.",
        "Yakunlar Ramazondan keyin paydo bo‘ladi.", "Özet Ramazan’dan sonra görünür.",
    )
    /** The summary after the month with no marks in it. */
    val summaryNone: String get() = t(
        "За прошедший Рамадан в приложении нет отметок.", "The app has no marks for the Ramadan that has ended.",
        "Барои Рамазони гузашта дар барнома қайде нест.", "O‘tgan Ramazon uchun ilovada belgilar yo‘q.",
        "Geçen Ramazan için uygulamada işaret yok.",
    )

    // -- the last ten nights ------------------------------------------------------------------------------------------------

    /** The full name, in the title of the screen too (UX26-I, glossary). */
    val nightsTitle: String get() = nightsRow
    fun nightLabel(n: Int): String = t("Ночь {n}", "Night {n}", "Шаби {n}", "{n}-kecha", "{n}. gece").fill("n" to n)
    val tonight: String get() = t("Сейчас", "Now", "Ҳозир", "Hozir", "Şimdi")
    val oddNight: String get() = t("Нечётная ночь", "Odd night", "Шаби тоқ", "Toq kecha", "Tek gece")
    val kindRead: String get() = t("Чтение", "Reading", "Қироат", "O'qish", "Okuma")
    val kindDua: String get() = t("Дуа из Корана", "Prayer from the Quran", "Дуо аз Қуръон", "Qur'ondan duo", "Kur'an'dan dua")
    val markDone: String get() = t("Прочитал", "Done", "Хондам", "O'qidim", "Okudum")
    val markDoneUndo: String get() = t("Прочитано", "Read", "Хонда шуд", "O'qildi", "Okundu")

    // -- the khatm by prayers -----------------------------------------------------------------------------------------------

    val prayersTitle: String get() = prayersRow
    val cityTitle: String get() = t("Город", "City", "Шаҳр", "Shahar", "Şehir")
    val cityHint: String get() = t("Время намаза считается на телефоне, без интернета и геолокации.", "Prayer times are computed on the phone: no internet, no location.", "Вақти намоз дар телефон ҳисоб мешавад: бе интернет ва ҷойгиршавӣ.", "Namoz vaqti telefonda hisoblanadi: internetsiz va joylashuvsiz.", "Namaz vakitleri telefonda hesaplanır: internet ve konum gerekmez.")
    val chooseCity: String get() = t("Выбрать город", "Choose a city", "Шаҳрро интихоб кунед", "Shaharni tanlang", "Şehir seçin")
    val prayersChoose: String get() = t("После каких намазов читать", "Read after", "Баъд аз кадом намозҳо хондан", "Qaysi namozlardan keyin o'qish", "Hangi namazlardan sonra")
    val todayTitle: String get() = t("Сегодня", "Today", "Имрӯз", "Bugun", "Bugün")
    val tomorrowTitle: String get() = t("Завтра", "Tomorrow", "Фардо", "Ertaga", "Yarın")
    fun perPrayer(pages: Int): String = t("По {pages} после намаза", "{pages} after each prayer", "{pages} баъд аз ҳар намоз", "Har namozdan keyin {pages}", "Her namazdan sonra {pages}")
        .fill("pages" to plan.pagesLabel(pages.toFloat()))
    fun pagesLeft(pages: Int, days: Int): String = t("Осталось {pages} за {days}", "{pages} left in {days}", "Боқӣ мондааст {pages} дар {days}", "{days} ichida {pages} qoldi", "{days} içinde {pages} kaldı")
        .fill("pages" to plan.pagesLabel(pages.toFloat()), "days" to plan.daysLabel(days))
    val slotDone: String get() = t("Прочитано", "Mark as read", "Хонда шуд", "O'qildi", "Okundu")
    val needKhatm: String get() = t("Чтобы отмечать прочитанное, создайте хатм до конца Рамадана.", "To mark what you read, create a khatm until the end of Ramadan.", "Барои қайд кардани хондашуда хатмро то охири Рамазон созед.", "O'qiganingizni belgilash uchun Ramazon oxirigacha xatm tuzing.", "Okuduklarınızı işaretlemek için Ramazan sonuna kadar bir hatim oluşturun.")
    val allRead: String get() = t("Все страницы прочитаны", "Every page is read", "Ҳамаи саҳифаҳо хонда шуданд", "Barcha sahifalar o'qildi", "Tüm sayfalar okundu")
    val pickCityFirst: String get() = t("Выберите город, чтобы увидеть время намазов.", "Choose a city to see the prayer times.", "Барои дидани вақти намозҳо шаҳрро интихоб кунед.", "Namoz vaqtlarini ko'rish uchun shaharni tanlang.", "Namaz vakitlerini görmek için şehir seçin.")

    fun prayerName(prayer: PrayerName): String = when (prayer) {
        PrayerName.FAJR -> t("Фаджр", "Fajr", "Бомдод", "Bomdod", "Sabah")
        PrayerName.SUNRISE -> t("Восход", "Sunrise", "Тулӯъ", "Quyosh chiqishi", "Güneş")
        PrayerName.DHUHR -> t("Зухр", "Dhuhr", "Пешин", "Peshin", "Öğle")
        PrayerName.ASR -> t("Аср", "Asr", "Аср", "Asr", "İkindi")
        PrayerName.MAGHRIB -> t("Магриб", "Maghrib", "Шом", "Shom", "Akşam")
        PrayerName.ISHA -> t("Иша", "Isha", "Хуфтан", "Xufton", "Yatsı")
    }

    // -- the summary --------------------------------------------------------------------------------------------------------

    val summaryTitle: String get() = summaryRow
    val summaryEmpty: String get() = t("Пока нечего показать. Итоги появятся к концу месяца.", "Nothing to show yet. The review appears near the end of the month.", "Ҳоло чизе нест. Ҳосил дар охири моҳ пайдо мешавад.", "Hozircha ko'rsatadigan narsa yo'q. Yakunlar oy oxirida paydo bo'ladi.", "Henüz gösterilecek bir şey yok. Özet ay sonuna doğru görünür.")
    val rowPages: String get() = t("Страниц прочитано", "Pages read", "Саҳифаҳои хондашуда", "O'qilgan sahifalar", "Okunan sayfa")
    val rowReadDays: String get() = t("Дней чтения", "Days of reading", "Рӯзҳои қироат", "O'qish kunlari", "Okuma günleri")
    val rowLessonDays: String get() = t("Дней с уроком", "Days with a lesson", "Рӯзҳои дарс", "Dars kunlari", "Ders günleri")
    val rowAyahs: String get() = t("Новых аятов", "New ayahs", "Оятҳои нав", "Yangi oyatlar", "Yeni ayetler")
    val khatmDone: String get() = t("Хатм завершён", "Khatm completed", "Хатм анҷом ёфт", "Xatm tugallandi", "Hatim tamamlandı")
    val captionToggle: String get() = t("Подпись «Quran Hifz»", "Add the “Quran Hifz” caption", "Имзои «Quran Hifz»", "«Quran Hifz» imzosi", "“Quran Hifz” imzası")
    val share: String get() = t("Поделиться", "Share", "Мубодила", "Ulashish", "Paylaş")
    val shareTitle: String get() = t("Рамадан", "Ramadan", "Рамазон", "Ramazon", "Ramazan")

    /** The text of the shared summary: only what the person did, with the small caption when asked. */
    fun shareText(summary: RamadanSummary, caption: Boolean): String {
        val parts = ArrayList<String>()
        if (summary.pagesRead > 0) parts += "$rowPages: ${summary.pagesRead}"
        if (summary.khatmComplete) parts += khatmDone
        if (summary.readDays > 0) parts += "$rowReadDays: ${summary.readDays}"
        if (summary.lessonDays > 0) parts += "$rowLessonDays: ${summary.lessonDays}"
        if (summary.newAyahs > 0) parts += "$rowAyahs: ${summary.newAyahs}"
        val body = (listOf(summaryTitle) + parts).joinToString("\n")
        return if (caption) "$body\n\nQuran Hifz" else body
    }

    // -- Taraweeh with me (moved here from the iOS VoiceCopy, UX26-I) -----------------------------------------------------

    val tarawihTitle: String get() = t("Таравих со мной", "Taraweeh with me", "Таровеҳ бо ман", "Taroveh men bilan", "Teravih benimle")
    val tarawihBeta: String get() = t("Бета", "Beta", "Бета", "Beta", "Beta")
    val tarawihManualTitle: String get() = t("Что прочитал имам", "What the imam read", "Имом чӣ хонд", "Imom nima o‘qidi", "İmam ne okudu")
    val tarawihFrom: String get() = t("С аята", "From ayah", "Аз оят", "Oyatdan", "Ayetten")
    val tarawihTo: String get() = t("До аята", "To ayah", "То оят", "Oyatgacha", "Ayete kadar")
    val tarawihSave: String get() = t("Сохранить ночь", "Save the night", "Нигоҳ доштани шаб", "Kechani saqlash", "Geceyi kaydet")
    val tarawihSavedToast: String get() = t("Ночь сохранена", "Night saved", "Шаб нигоҳ дошта шуд", "Kecha saqlandi", "Gece kaydedildi")
    val tarawihNights: String get() = t("Ночи", "Nights", "Шабҳо", "Kechalar", "Geceler")
    val tarawihFeedsKhatm: String get() = t("Отмеченное идёт в хатм по мусхафу", "What you mark goes into the khatm over the mushaf", "Қайдшуда ба хатм аз рӯи мусҳаф меравад", "Belgilangan mushaf bo‘yicha xatmga qo‘shiladi", "İşaretlenenler mushaf üzerindeki hatme eklenir")
    val tarawihMarkKhatm: String get() = t("Добавить в хатм", "Add to khatm", "Ба хатм илова кардан", "Xatmga qo‘shish", "Hatme ekle")
    val tarawihNoKhatm: String get() = t("Плана хатма пока нет", "There is no khatm plan yet", "Нақшаи хатм ҳоло нест", "Xatm rejasi hozircha yo‘q", "Henüz hatim planı yok")
    val tarawihDelete: String get() = t("Убрать ночь", "Remove the night", "Хориҷ кардани шаб", "Kechani olib tashlash", "Geceyi kaldır")
    val tarawihListenTitle: String get() = t("Слушать имама", "Listen to the imam", "Гӯш кардани имом", "Imomni tinglash", "İmamı dinle")
    val tarawihListenBody: String get() = t("Положите телефон ближе к имаму или включите трансляцию. Приложение узнаёт место чтения на телефоне, звук не записывается.", "Put the phone closer to the imam or play the broadcast. The app finds the place of the reading on the phone; no sound is recorded.", "Телефонро ба имом наздиктар гузоред ё пахши мустақимро ба кор андозед. Барнома ҷои хонданро дар телефон меёбад, садо сабт намешавад.", "Telefonni imomga yaqinroq qo‘ying yoki jonli efirni yoqing. Ilova o‘qilayotgan joyni telefonda aniqlaydi, tovush yozib olinmaydi.", "Telefonu imama yaklaştırın veya yayını açın. Uygulama okunan yeri telefonda bulur, ses kaydedilmez.")
    val tarawihListenStart: String get() = t("Слушать", "Listen", "Гӯш кардан", "Tinglash", "Dinle")
    val tarawihListenStop: String get() = t("Закончить", "Finish", "Тамом кардан", "Tugatish", "Bitir")
    val tarawihListening: String get() = t("Слушаю имама…", "Listening to the imam…", "Имомро гӯш мекунам…", "Imomni tinglayapman…", "İmamı dinliyorum…")
    val tarawihScreenOn: String get() = t("Экран не гаснет, пока приложение слушает", "The screen stays on while the app listens", "То даме ки барнома гӯш мекунад, экран хомӯш намешавад", "Ilova tinglayotganda ekran o‘chmaydi", "Uygulama dinlerken ekran kapanmaz")
    val tarawihAfterTitle: String get() = t("Итог ночи", "Tonight's result", "Натиҷаи шаб", "Kecha natijasi", "Gecenin sonucu")
    val tarawihAfterBody: String get() = t("Проверьте границы и сохраните.", "Check the limits and save.", "Ҳудудро санҷед ва нигоҳ доред.", "Chegaralarni tekshiring va saqlang.", "Sınırları kontrol edip kaydedin.")
    val tarawihUseThis: String get() = t("Сохранить", "Save", "Нигоҳ доштан", "Saqlash", "Kaydet")
    val tarawihRowSubtitle: String get() = t("Отметьте, сколько прочитал имам", "Mark how much the imam read", "Қайд кунед, ки имом чӣ қадар хонд", "Imom qancha o‘qiganini belgilang", "İmamın ne kadar okuduğunu işaretleyin")
    val tarawihNoNights: String get() = t("Ночей пока нет. После намаза выберите, что прочитал имам, и нажмите «Сохранить ночь».", "No nights yet. After the prayer, choose what the imam read and tap “Save the night”.", "Ҳоло шабе нест. Баъд аз намоз бихонед, ки имом чӣ хонд ва «Нигоҳ доштани шаб»-ро пахш кунед.", "Hozircha kechalar yo‘q. Namozdan keyin imom o‘qiganini tanlang va «Kechani saqlash»ni bosing.", "Henüz gece yok. Namazdan sonra imamın okuduğunu seçin ve «Geceyi kaydet»e dokunun.")
    val tarawihBetaNote: String get() = t("Распознаёт слова, а не таджвид. Лучше в тихом месте, рядом с имамом.", "It recognizes words, not tajweed. Works best in a quiet place, close to the imam.", "Калимаҳоро муайян мекунад, на таҷвидро. Дар ҷойи ором ва назди имом беҳтар кор мекунад.", "So‘zlarni taniydi, tajvidni emas. Tinch joyda, imom yaqinida yaxshiroq ishlaydi.", "Kelimeleri tanır, tecvidi değil. Sessiz bir yerde, imama yakınken daha iyi çalışır.")
    /** While the app looks for the place the imam is reciting (the voice texts of «По памяти» speak to the reader). */
    val tarawihLocating: String get() = t("Ищу, где читает имам…", "Finding where the imam is reciting…", "Ҷои хондани имомро меҷӯям…", "Imom qayerni o‘qiyotganini qidiryapman…", "İmamın okuduğu yeri arıyorum…")
    /** Shown under [tarawihLocating] when nothing is found for a while. */
    val tarawihLocatingHint: String get() = t("Положите телефон ближе к имаму или сделайте трансляцию громче", "Put the phone closer to the imam or turn the broadcast up", "Телефонро ба имом наздиктар гузоред ё садои пахшро баландтар кунед", "Telefonni imomga yaqinroq qo‘ying yoki efir ovozini balandlating", "Telefonu imama yaklaştırın veya yayının sesini açın")
    /** The body of the first-start sheet of «Listen to the imam». */
    val tarawihIntroBody: String get() = t("Приложение слушает имама и само находит, что он читает. Звук обрабатывается на телефоне, не записывается и никуда не отправляется.", "The app listens to the imam and finds what he is reciting by itself. The sound is processed on the phone, never recorded or sent anywhere.", "Барнома имомро гӯш мекунад ва худаш меёбад, ки ӯ чӣ мехонад. Садо дар телефон коркард мешавад, сабт намешавад ва ба ҳеҷ ҷо фиристода намешавад.", "Ilova imomni tinglaydi va u nimani o‘qiyotganini o‘zi topadi. Ovoz telefonda qayta ishlanadi, yozib olinmaydi va hech qayerga yuborilmaydi.", "Uygulama imamı dinler ve neyi okuduğunu kendisi bulur. Ses telefonda işlenir, kaydedilmez ve hiçbir yere gönderilmez.")
    /** After «Finish» when not one ayah was heard. */
    val tarawihNotHeard: String get() = t("Имама не услышали. Отметьте ночь вручную.", "The imam wasn't heard. Mark the night by hand.", "Имом шунида нашуд. Шабро дастӣ қайд кунед.", "Imom eshitilmadi. Kechani qo‘lda belgilang.", "İmam duyulamadı. Geceyi elle işaretleyin.")

    /** "Night 3". */
    fun tarawihNight(n: Int): String = t("Ночь {n}", "Night {n}", "Шаби {n}", "{n}-kecha", "{n}. gece").fill("n" to n)

    /** "1:2–5 · 2 pp.". */
    fun tarawihSummary(range: String, pages: Int): String =
        t("{range} · {pages}", "{range} · {pages}", "{range} · {pages}", "{range} · {pages}", "{range} · {pages}")
            .fill("range" to range, "pages" to t("{n} стр.", "{n} pp.", "{n} саҳ.", "{n} bet", "{n} sf.").fill("n" to pages))

    /** "Now: Al-Fatiha, ayah 3". */
    fun tarawihPlace(surah: String, ayah: Int): String = t("Сейчас: {surah}, аят {ayah}", "Now: {surah}, ayah {ayah}", "Ҳозир: {surah}, оят {ayah}", "Hozir: {surah}, {ayah}-oyat", "Şimdi: {surah}, {ayah}. ayet").fill("surah" to surah, "ayah" to ayah)

    /** "Read so far: 2:1–5". */
    fun tarawihReadSoFar(range: String): String = t("Прочитано: {range}", "Read so far: {range}", "Хонда шуд: {range}", "O‘qildi: {range}", "Okunan: {range}").fill("range" to range)

    // -- the settings and the notifications ---------------------------------------------------------------------------------

    val settingsTitle: String get() = t("Сезонные напоминания", "Seasonal reminders", "Ёддоштҳои мавсимӣ", "Mavsumiy eslatmalar", "Mevsimsel hatırlatmalar")

    fun notifyLabel(kind: SeasonNotifyKind): String = when (kind) {
        SeasonNotifyKind.RAMADAN -> t("Рамадан: вечера и нечётные ночи", "Ramadan: evenings and odd nights", "Рамазон: шомгоҳон ва шабҳои тоқ", "Ramazon: kechqurunlar va toq kechalar", "Ramazan: akşamlar ve tek geceler")
        SeasonNotifyKind.SHAABAN -> t("Шаабан: за неделю до Рамадана", "Shaaban: a week before Ramadan", "Шаъбон: як ҳафта пеш аз Рамазон", "Sha'bon: Ramazondan bir hafta oldin", "Şaban: Ramazan'dan bir hafta önce")
        SeasonNotifyKind.DHUL_HIJJAH -> t("Зуль-хиджжа и день Арафа", "Dhul Hijjah and the day of Arafah", "Зулҳиҷҷа ва рӯзи Арафа", "Zulhijja va Arafa kuni", "Zilhicce ve Arefe günü")
        SeasonNotifyKind.MUHARRAM -> t("Новый год хиджры и Ашура", "Hijri New Year and Ashura", "Соли нави ҳиҷрӣ ва Ошуро", "Hijriy yangi yil va Oshuro", "Hicri yılbaşı ve Aşure")
        SeasonNotifyKind.FRIDAY -> t("Пятница: сура Аль-Кахф", "Friday: Surah Al-Kahf", "Ҷумъа: сураи Ал-Каҳф", "Juma: Kahf surasi", "Cuma: Kehf suresi")
    }

    val channelName: String get() = t("Сезоны", "Seasons", "Мавсимҳо", "Mavsumlar", "Mevsimler")
    val channelDescription: String get() = t("Рамадан, Зуль-хиджжа, Мухаррам и пятницы", "Ramadan, Dhul Hijjah, Muharram and Fridays", "Рамазон, Зулҳиҷҷа, Муҳаррам ва ҷумъаҳо", "Ramazon, Zulhijja, Muharram va jumalar", "Ramazan, Zilhicce, Muharrem ve Cumalar")

    fun noticeTitle(topic: SeasonNoticeTopic, number: Int): String = when (topic) {
        SeasonNoticeTopic.RAMADAN_EVE -> t("Рамадан начинается завтра", "Ramadan begins tomorrow", "Рамазон фардо оғоз мешавад", "Ramazon ertaga boshlanadi", "Ramazan yarın başlıyor")
        SeasonNoticeTopic.RAMADAN_DAY -> t("Рамадан · день {n}", "Ramadan · day {n}", "Рамазон · рӯзи {n}", "Ramazon · {n}-kun", "Ramazan · {n}. gün").fill("n" to number)
        SeasonNoticeTopic.ODD_NIGHT -> nightLabel(number)
        SeasonNoticeTopic.EID_FITR -> t("Ид мубарак", "Eid Mubarak", "Иди муборак", "Hayit muborak", "Bayramınız mübarek olsun")
        SeasonNoticeTopic.SHAABAN_WEEK -> t("Неделя до Рамадана", "A week to Ramadan", "Як ҳафта то Рамазон", "Ramazonga bir hafta", "Ramazan'a bir hafta")
        SeasonNoticeTopic.DHUL_HIJJAH -> t("Десять дней Зуль-хиджжи", "Ten days of Dhul Hijjah", "Даҳ рӯзи Зулҳиҷҷа", "Zulhijjaning o'n kuni", "Zilhicce'nin on günü")
        SeasonNoticeTopic.ARAFAH -> t("День Арафа", "Day of Arafah", "Рӯзи Арафа", "Arafa kuni", "Arefe günü")
        SeasonNoticeTopic.NEW_YEAR -> t("Новый год хиджры", "Hijri New Year", "Соли нави ҳиҷрӣ", "Hijriy yangi yil", "Hicri yılbaşı")
        SeasonNoticeTopic.ASHURA -> t("Ашура", "Ashura", "Ошуро", "Oshuro", "Aşure")
        SeasonNoticeTopic.FRIDAY_KAHF -> t("Пятница", "Friday", "Ҷумъа", "Juma", "Cuma")
    }

    fun noticeBody(topic: SeasonNoticeTopic, number: Int): String = when (topic) {
        SeasonNoticeTopic.RAMADAN_EVE -> t("Хатм на месяц ждёт в приложении.", "A khatm for the month is waiting in the app.", "Хатм барои моҳ дар барнома интизор аст.", "Oy uchun xatm ilovada kutmoqda.", "Ay için hatim uygulamada sizi bekliyor.")
        SeasonNoticeTopic.RAMADAN_DAY -> t("Джуз дня: {n}. Откройте план.", "Juz of the day: {n}. Open the plan.", "Ҷузъи рӯз: {n}. Нақшаро кушоед.", "Kun juzi: {n}. Rejani oching.", "Günün cüzü: {n}. Planı açın.").fill("n" to number.coerceIn(1, 30))
        SeasonNoticeTopic.ODD_NIGHT -> t("Нечётная ночь: что прочитать сегодня.", "An odd night: what to read tonight.", "Шаби тоқ: имшаб чӣ хонед.", "Toq kecha: bugun nima o'qish.", "Tek gece: bu gece ne okunur.")
        SeasonNoticeTopic.EID_FITR -> eidWish
        SeasonNoticeTopic.SHAABAN_WEEK -> t("Повторите выученное до начала месяца.", "Review what you memorized before the month begins.", "Ҳифзшударо то оғози моҳ такрор кунед.", "Oy boshlanguncha yodlaganingizni takrorlang.", "Ay başlamadan ezberlediklerinizi tekrarlayın.")
        SeasonNoticeTopic.DHUL_HIJJAH -> t("Хатм за десять дней: план в приложении.", "A khatm in ten days: the plan is in the app.", "Хатм дар даҳ рӯз: нақша дар барнома.", "O'n kunda xatm: reja ilovada.", "On günde hatim: plan uygulamada.")
        SeasonNoticeTopic.ARAFAH -> t("Пусть он пройдёт в дуа и чтении Корана.", "May it pass in prayer and reading the Quran.", "Бигзор он бо дуо ва қироати Қуръон гузарад.", "Duo va Qur'on o'qish bilan o'tsin.", "Dua ve Kur'an okumakla geçsin.")
        SeasonNoticeTopic.NEW_YEAR -> t("Поставьте цель на год: хатм за 354 дня.", "Set a goal for the year: a khatm in 354 days.", "Барои сол мақсад гузоред: хатм дар 354 рӯз.", "Yil uchun maqsad qo'ying: 354 kunda xatm.", "Yıl için hedef koyun: 354 günde hatim.")
        SeasonNoticeTopic.ASHURA -> t("10 мухаррама. Прочитайте урок дня.", "10 Muharram. Do the lesson of the day.", "10-уми Муҳаррам. Дарси рӯзро хонед.", "10-muharram. Kun darsini bajaring.", "10 Muharrem. Günün dersini yapın.")
        SeasonNoticeTopic.FRIDAY_KAHF -> t("Сура Аль-Кахф", "Surah Al-Kahf", "Сураи Ал-Каҳф", "Kahf surasi", "Kehf suresi")
    }
}

@Composable
fun rememberSeasonUiCopy(language: AppLanguage = LocalAppLanguage.current): SeasonUiCopy = remember(language) { SeasonUiCopy(language) }

fun seasonUiCopy(language: AppLanguage): SeasonUiCopy = SeasonUiCopy(language)
