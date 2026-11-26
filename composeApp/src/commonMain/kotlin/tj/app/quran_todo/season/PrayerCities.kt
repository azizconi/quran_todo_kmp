package tj.app.quran_todo.season

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.prayer.AsrMadhab
import tj.app.quran_todo.common.prayer.PrayerCalculationMethod

/**
 * A city for the prayer times of the khatm by prayers. The phone asks for no location: the person picks a city once from this list, and
 * the times are computed on the phone ([tj.app.quran_todo.common.prayer.PrayerTimesService]). The method and the madhab of Asr follow the region.
 */
data class PrayerCity(
    val id: String,
    private val en: String,
    private val ru: String,
    val latitude: Double,
    val longitude: Double,
    val timeZone: String,
    val method: PrayerCalculationMethod,
    val madhab: AsrMadhab,
) {
    /** Russian and Tajik speakers read the Cyrillic name, the others the Latin one. */
    fun name(language: AppLanguage): String = if (language == AppLanguage.RU || language == AppLanguage.TG) ru else en
}

object PrayerCities {
    private val mwl = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE
    private val hanafi = AsrMadhab.HANAFI
    private val shafi = AsrMadhab.SHAFI

    val all: List<PrayerCity> = listOf(
        PrayerCity("dushanbe", "Dushanbe", "Душанбе", 38.5598, 68.7870, "Asia/Dushanbe", mwl, hanafi),
        PrayerCity("khujand", "Khujand", "Худжанд", 40.2826, 69.6220, "Asia/Dushanbe", mwl, hanafi),
        PrayerCity("bokhtar", "Bokhtar", "Бохтар", 37.8363, 68.7803, "Asia/Dushanbe", mwl, hanafi),
        PrayerCity("kulob", "Kulob", "Куляб", 37.9114, 69.7845, "Asia/Dushanbe", mwl, hanafi),
        PrayerCity("tashkent", "Tashkent", "Ташкент", 41.2995, 69.2401, "Asia/Tashkent", mwl, hanafi),
        PrayerCity("samarkand", "Samarkand", "Самарканд", 39.6542, 66.9597, "Asia/Tashkent", mwl, hanafi),
        PrayerCity("bukhara", "Bukhara", "Бухара", 39.7747, 64.4286, "Asia/Tashkent", mwl, hanafi),
        PrayerCity("andijan", "Andijan", "Андижан", 40.7821, 72.3442, "Asia/Tashkent", mwl, hanafi),
        PrayerCity("nukus", "Nukus", "Нукус", 42.4600, 59.6166, "Asia/Tashkent", mwl, hanafi),
        PrayerCity("almaty", "Almaty", "Алматы", 43.2220, 76.8512, "Asia/Almaty", mwl, hanafi),
        PrayerCity("astana", "Astana", "Астана", 51.1605, 71.4704, "Asia/Almaty", mwl, hanafi),
        PrayerCity("bishkek", "Bishkek", "Бишкек", 42.8746, 74.5698, "Asia/Bishkek", mwl, hanafi),
        PrayerCity("ashgabat", "Ashgabat", "Ашхабад", 37.9601, 58.3261, "Asia/Ashgabat", mwl, hanafi),
        PrayerCity("baku", "Baku", "Баку", 40.4093, 49.8671, "Asia/Baku", mwl, hanafi),
        PrayerCity("moscow", "Moscow", "Москва", 55.7558, 37.6173, "Europe/Moscow", mwl, hanafi),
        PrayerCity("kazan", "Kazan", "Казань", 55.7887, 49.1221, "Europe/Moscow", mwl, hanafi),
        PrayerCity("ufa", "Ufa", "Уфа", 54.7388, 55.9721, "Asia/Yekaterinburg", mwl, hanafi),
        PrayerCity("istanbul", "Istanbul", "Стамбул", 41.0082, 28.9784, "Europe/Istanbul", PrayerCalculationMethod.TURKEY, shafi),
        PrayerCity("ankara", "Ankara", "Анкара", 39.9334, 32.8597, "Europe/Istanbul", PrayerCalculationMethod.TURKEY, shafi),
        PrayerCity("izmir", "Izmir", "Измир", 38.4237, 27.1428, "Europe/Istanbul", PrayerCalculationMethod.TURKEY, shafi),
        PrayerCity("makkah", "Makkah", "Мекка", 21.3891, 39.8579, "Asia/Riyadh", PrayerCalculationMethod.UMM_AL_QURA, shafi),
        PrayerCity("madinah", "Madinah", "Медина", 24.4672, 39.6111, "Asia/Riyadh", PrayerCalculationMethod.UMM_AL_QURA, shafi),
        PrayerCity("riyadh", "Riyadh", "Эр-Рияд", 24.7136, 46.6753, "Asia/Riyadh", PrayerCalculationMethod.UMM_AL_QURA, shafi),
        PrayerCity("dubai", "Dubai", "Дубай", 25.2048, 55.2708, "Asia/Dubai", PrayerCalculationMethod.DUBAI, shafi),
        PrayerCity("cairo", "Cairo", "Каир", 30.0444, 31.2357, "Africa/Cairo", PrayerCalculationMethod.EGYPTIAN, shafi),
        PrayerCity("karachi", "Karachi", "Карачи", 24.8607, 67.0011, "Asia/Karachi", PrayerCalculationMethod.KARACHI, hanafi),
        PrayerCity("kuala_lumpur", "Kuala Lumpur", "Куала-Лумпур", 3.1390, 101.6869, "Asia/Kuala_Lumpur", PrayerCalculationMethod.SINGAPORE, shafi),
        PrayerCity("jakarta", "Jakarta", "Джакарта", -6.2088, 106.8456, "Asia/Jakarta", PrayerCalculationMethod.SINGAPORE, shafi),
        PrayerCity("london", "London", "Лондон", 51.5072, -0.1276, "Europe/London", mwl, shafi),
        PrayerCity("berlin", "Berlin", "Берлин", 52.5200, 13.4050, "Europe/Berlin", mwl, shafi),
        PrayerCity("paris", "Paris", "Париж", 48.8566, 2.3522, "Europe/Paris", mwl, shafi),
        PrayerCity("new_york", "New York", "Нью-Йорк", 40.7128, -74.0060, "America/New_York", PrayerCalculationMethod.NORTH_AMERICA, shafi),
    )

    fun byId(id: String?): PrayerCity? = all.firstOrNull { it.id == id }
}
