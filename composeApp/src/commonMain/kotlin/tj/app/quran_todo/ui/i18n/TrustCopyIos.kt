package tj.app.quran_todo.ui.i18n

import tj.app.quran_todo.common.i18n.AppLanguage

/** Indexes of the points of [TrustCopy.privacyPoints] that name the platform (backup, statistics, deleting). */
private const val PointBackup = 1
private const val PointStatistics = 3
private const val PointDeleting = 6

/**
 * The privacy copy for iOS: the shared [trustCopy] with the three points that speak of Android said for iPhone. The iOS app has no
 * Firebase and no crash reports; statistics go out only with the consent of [ConsentCopy] (off by default), and the "statistics" point says so, and the "deleting" point
 * does not promise a data eraser in the iPhone settings (there is none). Android keeps [trustCopy] unchanged.
 */
fun trustCopyIos(language: AppLanguage): TrustCopy {
    val base = trustCopy(language)
    val (backup, statistics, deleting) = when (language) {
        AppLanguage.RU -> Triple(
            "Прогресс, заметки и настройки хранятся на устройстве. Если включена копия iCloud, она может храниться в вашем аккаунте Apple.",
            PrivacyPoint(
                "Только если вы разрешите",
                "Анонимная статистика использования отправляется только если вы её включите, по умолчанию она выключена: без заметок, текста и имени. Отчётов о сбоях нет. Других данных устройство не отправляет, кроме загрузок аудио Корана, переводов и таджвида из открытых источников.",
            ),
            "Удалите приложение — и всё, что хранится на устройстве, исчезнет.",
        )
        AppLanguage.TG -> Triple(
            "Пешрафт, ёддоштҳо ва танзимот дар дастгоҳ нигоҳ дошта мешаванд. Агар нусхабардории iCloud фаъол бошад, нусха метавонад дар ҳисоби Apple-и шумо нигоҳ дошта шавад.",
            PrivacyPoint(
                "Танҳо бо розигии шумо",
                "Омори беномии истифода танҳо бо хоҳиши шумо фиристода мешавад ва аз рӯи нобаёнӣ хомӯш аст: бе ёддошт, матн ва ном. Ҳисоботи садамаҳо нест. Дигар маълумот аз дастгоҳ берун намеравад, ғайр аз боргирии аудиои Қуръон, тарҷумаҳо ва таҷвид аз сарчашмаҳои кушод.",
            ),
            "Барномаро нест кунед — ва ҳар чӣ дар дастгоҳ нигоҳ дошта мешавад, нест мешавад.",
        )
        AppLanguage.UZ -> Triple(
            "Jarayon, qaydlar va sozlamalar qurilmada saqlanadi. iCloud zaxira nusxasi yoqilgan bo‘lsa, nusxa Apple hisobingizda saqlanishi mumkin.",
            PrivacyPoint(
                "Faqat siz ruxsat bersangiz",
                "Anonim foydalanish statistikasi faqat siz yoqsangiz yuboriladi, odatda u o‘chiq: eslatmalar, matn va ismsiz. Xatolik hisobotlari yo‘q. Qur’on audiosi, tarjimalar va tajvidni ochiq manbalardan yuklashdan tashqari, qurilmadan boshqa ma’lumot chiqmaydi.",
            ),
            "Ilovani o‘chiring — qurilmada saqlangan hamma narsa yo‘qoladi.",
        )
        AppLanguage.TR -> Triple(
            "İlerleme, notlar ve ayarlar cihazda saklanır. iCloud yedekleme açıksa, bir kopya Apple hesabınızda tutulabilir.",
            PrivacyPoint(
                "Yalnızca siz izin verirseniz",
                "Anonim kullanım istatistiği yalnızca siz açarsanız gönderilir, varsayılan olarak kapalıdır: not, metin ve ad olmadan. Çökme raporu yoktur. Kur’an sesi, çeviriler ve tecvidin herkese açık kaynaklardan indirilmesi dışında cihazdan başka veri çıkmaz.",
            ),
            "Uygulamayı silin — cihazda saklanan her şey kaybolur.",
        )
        else -> Triple(
            "Progress, notes and settings live on this device. If iCloud backup is on, Apple can keep a copy in your iCloud account.",
            PrivacyPoint(
                "Only if you allow it",
                "Anonymous usage statistics are sent only if you turn them on, and they are off by default: no notes, no text, no name. There are no crash reports. No other data leaves the device except downloads of Quran audio, translations and tajweed from the public sources.",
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
