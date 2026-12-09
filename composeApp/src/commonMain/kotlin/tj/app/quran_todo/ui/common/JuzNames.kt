package tj.app.quran_todo.ui.common

import tj.app.quran_todo.common.i18n.AppLanguage

/**
 * The traditional name of each juz (its opening words, [JuzIndex.arabicName]) written out for people who do not read Arabic:
 * «Джуз 1 · Алиф Лям Мим», "Juz 2 · Sayaqul". A transliteration of the Arabic words, not a translation of their meaning.
 * Latin for en / uz / tr, Cyrillic for ru / tg (tg, uz, tr: to be read by a native speaker, like the other new strings).
 */
object JuzNames {
    private val latin: List<String> = listOf(
        "Alif Lam Mim", "Sayaqul", "Tilka ar-Rusul", "Lan Tanalu", "Wal-Muhsanat",
        "La Yuhibbullah", "Wa Idha Sami'u", "Wa Law Annana", "Qala al-Mala'", "Wa'lamu",
        "Ya'tadhirun", "Wa Ma min Dabbah", "Wa Ma Ubarri'u", "Rubama", "Subhana alladhi",
        "Qala alam", "Iqtaraba lin-nas", "Qad Aflaha", "Wa Qala alladhina", "Amman Khalaqa",
        "Utlu Ma Uhiya", "Wa Man Yaqnut", "Wa Ma Liya", "Fa Man Azlamu", "Ilayhi Yuraddu",
        "Ha Mim", "Qala fa Ma Khatbukum", "Qad Sami'a Allah", "Tabaraka alladhi", "'Amma",
    )

    private val cyrillic: List<String> = listOf(
        "Алиф Лям Мим", "Сайакуль", "Тилька ар-Русуль", "Лян Таналю", "Валь-Мухсанат",
        "Ля Юхиббуллах", "Ва иза Сами‘у", "Ва ляу Аннана", "Каля аль-Маля", "Ва‘лямю",
        "Йа‘тазирун", "Ва ма мин Дабба", "Ва ма Убарри‘у", "Рубама", "Субхана ллязи",
        "Каля алям", "Иктараба лин-нас", "Кад Афляха", "Ва каля ллязина", "Амман Халяка",
        "Утлю ма Ухия", "Ва ман Йакнут", "Ва ма лия", "Фа ман Азляму", "Илейхи Юрадду",
        "Ха Мим", "Каля фа ма Хатбукум", "Кад Сами‘а Ллах", "Табарака ллязи", "‘Амма",
    )

    /** The name of juz [juz] (1..30) in the script of [language]. */
    fun of(juz: Int, language: AppLanguage): String {
        require(juz in 1..JuzIndex.COUNT) { "juz $juz" }
        return when (language) {
            AppLanguage.RU, AppLanguage.TG -> cyrillic[juz - 1]
            AppLanguage.EN, AppLanguage.UZ, AppLanguage.TR -> latin[juz - 1]
        }
    }
}
