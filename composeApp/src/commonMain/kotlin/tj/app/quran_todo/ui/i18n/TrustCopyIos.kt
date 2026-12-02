package tj.app.quran_todo.ui.i18n

import tj.app.quran_todo.common.i18n.AppLanguage

/** Indexes of the points of [TrustCopy.privacyPoints] that name the platform (backup, statistics, deleting). */
private const val PointBackup = 1
private const val PointStatistics = 3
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
                "Приложение отправляет в Firebase анонимную статистику использования (какие экраны и кнопки нажимают, какие суры читают и сколько времени) и отчёты о сбоях, чтобы мы улучшали приложение. Без заметок, текста поиска, имени и рекламного идентификатора. Кроме этого уходят только загрузки аудио Корана, переводов и таджвида из открытых источников.",
            ),
            "Удалите приложение — и всё, что хранится на устройстве, исчезнет.",
        )
        AppLanguage.TG -> Triple(
            "Пешрафт, ёддоштҳо ва танзимот дар дастгоҳ нигоҳ дошта мешаванд. Агар нусхабардории iCloud фаъол бошад, нусха метавонад дар ҳисоби Apple-и шумо нигоҳ дошта шавад.",
            PrivacyPoint(
                "Омори беном",
                "Барнома ба Firebase омори беномии истифода (кадом экранҳо ва тугмаҳо, кадом сураҳо ва чӣ қадар хонда мешаванд) ва ҳисоботи садамаҳоро мефиристад, то мо барномаро беҳтар кунем. Бе ёддошт, матни ҷустуҷӯ, ном ва шиносаи таблиғотӣ. Ғайр аз ин танҳо боргирии аудиои Қуръон, тарҷумаҳо ва таҷвид аз сарчашмаҳои кушод аз дастгоҳ берун меравад.",
            ),
            "Барномаро нест кунед — ва ҳар чӣ дар дастгоҳ нигоҳ дошта мешавад, нест мешавад.",
        )
        AppLanguage.UZ -> Triple(
            "Jarayon, qaydlar va sozlamalar qurilmada saqlanadi. iCloud zaxira nusxasi yoqilgan bo‘lsa, nusxa Apple hisobingizda saqlanishi mumkin.",
            PrivacyPoint(
                "Anonim statistika",
                "Ilova Firebase’ga anonim foydalanish statistikasini (qaysi ekran va tugmalar ishlatiladi, qaysi suralar va qancha vaqt o‘qiladi) va xatolik hisobotlarini yuboradi, shunda biz ilovani yaxshilaymiz. Qaydlar, qidiruv matni, ism va reklama identifikatorisiz. Bundan tashqari faqat Qur’on audiosi, tarjimalar va tajvidni ochiq manbalardan yuklash qurilmadan chiqadi.",
            ),
            "Ilovani o‘chiring — qurilmada saqlangan hamma narsa yo‘qoladi.",
        )
        AppLanguage.TR -> Triple(
            "İlerleme, notlar ve ayarlar cihazda saklanır. iCloud yedekleme açıksa, bir kopya Apple hesabınızda tutulabilir.",
            PrivacyPoint(
                "Anonim istatistikler",
                "Uygulama, geliştirebilmemiz için Firebase’e anonim kullanım istatistikleri (hangi ekranların ve düğmelerin kullanıldığı, hangi surelerin ne kadar okunduğu) ve çökme raporları gönderir. Not, arama metni, ad ve reklam kimliği olmadan. Bunun dışında cihazdan yalnızca Kur’an sesi, çeviriler ve tecvidin herkese açık kaynaklardan indirilmesi çıkar.",
            ),
            "Uygulamayı silin — cihazda saklanan her şey kaybolur.",
        )
        else -> Triple(
            "Progress, notes and settings live on this device. If iCloud backup is on, Apple can keep a copy in your iCloud account.",
            PrivacyPoint(
                "Anonymous statistics",
                "The app sends anonymous usage statistics to Firebase (which screens and buttons are used, which surahs are read and for how long) and crash reports, so we can improve it. No notes, no search text, no name and no advertising ID. Apart from that, only downloads of Quran audio, translations and tajweed from public sources leave the device.",
            ),
            "Delete the app, and everything stored on the device is gone.",
        )
    }
    val points = base.privacyPoints.toMutableList()
    points[PointBackup] = points[PointBackup].copy(text = backup)
    points[PointStatistics] = statistics
    points[PointDeleting] = points[PointDeleting].copy(text = deleting)
    return base.copy(privacyPoints = points)
}
