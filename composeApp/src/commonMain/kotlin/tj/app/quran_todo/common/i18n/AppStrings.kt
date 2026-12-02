package tj.app.quran_todo.common.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val displayName: String) {
    EN("English"),
    RU("Русский"),
    UZ("O'zbek"),
    TG("Тоҷикӣ"),
    TR("Türkçe"),
}

val AppLanguage.code: String
    get() = when (this) {
        AppLanguage.EN -> "en"
        AppLanguage.RU -> "ru"
        AppLanguage.UZ -> "uz"
        AppLanguage.TG -> "tg"
        AppLanguage.TR -> "tr"
    }

fun languageFromCode(code: String?): AppLanguage {
    val normalized = code?.lowercase() ?: return AppLanguage.EN
    return when {
        normalized.startsWith("ru") -> AppLanguage.RU
        normalized.startsWith("tg") -> AppLanguage.TG
        normalized.startsWith("uz") -> AppLanguage.UZ
        normalized.startsWith("tr") -> AppLanguage.TR
        else -> AppLanguage.EN
    }
}

/** Labels for the reading font and ayah card style pickers ([ReadingFontStyle.label], [AyahCardStyle.label]). */
data class AppStrings(
    val cardStyleClassicLabel: String,
    val cardStyleCompactLabel: String,
    val cardStyleFocusLabel: String,
    val fontMadinahMushafLabel: String = "Медина (Mushaf)",
    val fontAmiriQuranLabel: String = "Amiri Quran",
    val fontScheherazadeLabel: String = "Scheherazade New",
    val fontNotoNaskhLabel: String = "Noto Naskh Arabic",
    val fontLateefLabel: String = "Lateef",
    val fontNotoNastaliqUrduLabel: String = "Noto Nastaliq Urdu",
    val fontArefRuqaaInkLabel: String = "Aref Ruqaa Ink",
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.EN -> AppStrings(
        cardStyleClassicLabel = "Classic",
        cardStyleCompactLabel = "Compact",
        cardStyleFocusLabel = "Focus",
    )
    AppLanguage.RU -> AppStrings(
        cardStyleClassicLabel = "Классический",
        cardStyleCompactLabel = "Компактный",
        cardStyleFocusLabel = "Фокус",
    )
    AppLanguage.UZ -> AppStrings(
        cardStyleClassicLabel = "Klassik",
        cardStyleCompactLabel = "Kompakt",
        cardStyleFocusLabel = "Fokus",
    )
    AppLanguage.TG -> AppStrings(
        cardStyleClassicLabel = "Классикӣ",
        cardStyleCompactLabel = "Фишурда",
        cardStyleFocusLabel = "Фокус",
    )
    AppLanguage.TR -> AppStrings(
        cardStyleClassicLabel = "Klasik",
        cardStyleCompactLabel = "Kompakt",
        cardStyleFocusLabel = "Odak",
    )
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.EN }
val LocalAppLanguageSetter = staticCompositionLocalOf<(AppLanguage) -> Unit> { {} }
