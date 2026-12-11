package tj.app.quran_todo.ui.i18n

import tj.app.quran_todo.common.i18n.AppLanguage

/** Indexes of the points of [TrustCopy.privacyPoints] that name the platform (backup, statistics, no ads / Meta, deleting). */
private const val PointBackup = 1
private const val PointStatistics = 3
private const val PointNoAds = 5
private const val PointDeleting = 6

/**
 * The privacy copy for iOS: the shared [trustCopy] with the three points that speak of Android said for iPhone. The iOS app has no
 * Firebase and no crash reports; statistics are always on since 2026-12-01 (ANALYTICS_FULL_PLAN.md), and the "statistics" point says so, and the "deleting" point
 * does not promise a data eraser in the iPhone settings (there is none). Android keeps [trustCopy] unchanged.
 */
fun trustCopyIos(language: AppLanguage): TrustCopy {
    val base = trustCopy(language)
    val (backup, statistics, deleting) = when (language) {
        AppLanguage.RU -> Triple(
            "Прогресс, заметки и настройки хранятся на устройстве. Если включена копия iCloud, она может храниться в вашем аккаунте Apple.",
            PrivacyPoint(
                "Анонимная статистика",
                "Приложение отправляет в Firebase анонимную статистику использования (какие экраны и кнопки нажимают, какие суры читают и сколько времени) и отчёты о сбоях, чтобы мы улучшали приложение. Без заметок, текста поиска и имени. Кроме этого уходят только загрузки аудио Корана, переводов и таджвида из открытых источников.",
            ),
            "Удалите приложение — и всё, что хранится на устройстве, исчезнет.",
        )
        AppLanguage.TG -> Triple(
            "Пешрафт, ёддоштҳо ва танзимот дар дастгоҳ нигоҳ дошта мешаванд. Агар нусхабардории iCloud фаъол бошад, нусха метавонад дар ҳисоби Apple-и шумо нигоҳ дошта шавад.",
            PrivacyPoint(
                "Омори беном",
                "Барнома ба Firebase омори беномии истифода (кадом экранҳо ва тугмаҳо, кадом сураҳо ва чӣ қадар хонда мешаванд) ва ҳисоботи садамаҳоро мефиристад, то мо барномаро беҳтар кунем. Бе ёддошт, матни ҷустуҷӯ ва ном. Ғайр аз ин танҳо боргирии аудиои Қуръон, тарҷумаҳо ва таҷвид аз сарчашмаҳои кушод аз дастгоҳ берун меравад.",
            ),
            "Барномаро нест кунед — ва ҳар чӣ дар дастгоҳ нигоҳ дошта мешавад, нест мешавад.",
        )
        AppLanguage.UZ -> Triple(
            "Jarayon, qaydlar va sozlamalar qurilmada saqlanadi. iCloud zaxira nusxasi yoqilgan bo‘lsa, nusxa Apple hisobingizda saqlanishi mumkin.",
            PrivacyPoint(
                "Anonim statistika",
                "Ilova Firebase’ga anonim foydalanish statistikasini (qaysi ekran va tugmalar ishlatiladi, qaysi suralar va qancha vaqt o‘qiladi) va xatolik hisobotlarini yuboradi, shunda biz ilovani yaxshilaymiz. Qaydlar, qidiruv matni va ismsiz. Bundan tashqari faqat Qur’on audiosi, tarjimalar va tajvidni ochiq manbalardan yuklash qurilmadan chiqadi.",
            ),
            "Ilovani o‘chiring — qurilmada saqlangan hamma narsa yo‘qoladi.",
        )
        AppLanguage.TR -> Triple(
            "İlerleme, notlar ve ayarlar cihazda saklanır. iCloud yedekleme açıksa, bir kopya Apple hesabınızda tutulabilir.",
            PrivacyPoint(
                "Anonim istatistikler",
                "Uygulama, geliştirebilmemiz için Firebase’e anonim kullanım istatistikleri (hangi ekranların ve düğmelerin kullanıldığı, hangi surelerin ne kadar okunduğu) ve çökme raporları gönderir. Not, arama metni ve ad olmadan. Bunun dışında cihazdan yalnızca Kur’an sesi, çeviriler ve tecvidin herkese açık kaynaklardan indirilmesi çıkar.",
            ),
            "Uygulamayı silin — cihazda saklanan her şey kaybolur.",
        )
        else -> Triple(
            "Progress, notes and settings live on this device. If iCloud backup is on, Apple can keep a copy in your iCloud account.",
            PrivacyPoint(
                "Anonymous statistics",
                "The app sends anonymous usage statistics to Firebase (which screens and buttons are used, which surahs are read and for how long) and crash reports, so we can improve it. No notes, no search text and no name. Apart from that, only downloads of Quran audio, translations and tajweed from public sources leave the device.",
            ),
            "Delete the app, and everything stored on the device is gone.",
        )
    }
    val noAds = when (language) {
        AppLanguage.RU -> "В приложении нет рекламы, а ваши данные не продаются. Чтобы понять, какая наша реклама (Instagram, Facebook, Google) привела к установке, SDK Meta и Firebase получают события установки и запуска, данные об устройстве, IP-адрес и, только если вы разрешили отслеживание, рекламный идентификатор (IDFA). Отключить: Настройки › Конфиденциальность и безопасность › Отслеживание."
        AppLanguage.TG -> "Дар барнома реклама нест ва маълумоти шумо фурӯхта намешавад. Барои фаҳмидани он ки кадом рекламаи мо (Instagram, Facebook, Google) ба насб оварда расонд, SDK-и Meta ва Firebase рӯйдодҳои насб ва кушодан, маълумоти дастгоҳ, IP-суроға ва танҳо бо иҷозати шумо шиносаи таблиғотӣ (IDFA)-ро мегиранд. Хомӯш кардан: Танзимот › Махфият ва амният › Пайгирӣ."
        AppLanguage.UZ -> "Ilovada reklama yo‘q, ma’lumotlaringiz sotilmaydi. Qaysi reklamamiz (Instagram, Facebook, Google) o‘rnatishga olib kelganini bilish uchun Meta SDK va Firebase o‘rnatish va ochish hodisalarini, qurilma ma’lumotlarini, IP-manzilingizni va faqat kuzatishga ruxsat bergan bo‘lsangiz reklama identifikatorini (IDFA) oladi. O‘chirish: Sozlamalar › Maxfiylik va xavfsizlik › Kuzatuv."
        AppLanguage.TR -> "Uygulamada reklam yoktur; verileriniz satılmaz. Hangi reklamımızın (Instagram, Facebook, Google) kuruluma yol açtığını ölçmek için Meta SDK’sı ve Firebase kurulum ve açılış olaylarını, cihaz bilgilerini, IP adresinizi ve yalnızca izlemeye izin verirseniz reklam kimliğini (IDFA) alır. Kapatmak için: Ayarlar › Gizlilik ve Güvenlik › İzleme."
        else -> "There are no ads in the app, and your data is never sold. To measure which of our ads (Instagram, Facebook, Google) led to an install, the Meta SDK and Firebase receive install and open events, device info, your IP address and, only if you allow tracking, the advertising ID (IDFA). Turn it off in Settings > Privacy & Security > Tracking."
    }
    val points = base.privacyPoints.toMutableList()
    points[PointBackup] = points[PointBackup].copy(text = backup)
    points[PointStatistics] = statistics
    points[PointNoAds] = points[PointNoAds].copy(text = noAds)
    points[PointDeleting] = points[PointDeleting].copy(text = deleting)
    return base.copy(privacyPoints = points)
}
