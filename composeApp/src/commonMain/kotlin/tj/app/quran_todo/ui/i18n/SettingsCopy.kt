package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.common.i18n.NativeSettingsCopy
import tj.app.quran_todo.common.i18n.nativeSettingsCopy

/**
 * Strings of the redesigned settings screen (and the theme / palette labels shared with the onboarding).
 * Everything that [NativeSettingsCopy] already says well (ayah and font descriptions, restore dialog,
 * download progress) is reused through [native] instead of being written a second time.
 */
data class SettingsCopy(
    val native: NativeSettingsCopy,
    /** "Transfer and backup": the section, the import confirmation, the toasts. */
    val transfer: TransferCopy,
    /** The Settings tab as a form, and "Text and font" (UX26-E). */
    val form: SettingsFormCopy,
    val sectionAppearance: String,
    val sectionData: String,
    val theme: String,
    val themeLight: String,
    val themeDark: String,
    val themeSystem: String,
    val palette: String,
    val paletteForest: String,
    val paletteSand: String,
    val paletteOcean: String,
    val arabicFont: String,
    val translation: String,
    val highlightAyah: String,
    val keepScreenOn: String,
    val autoplay: String,
    val speed: String,
    val repeatAyah: String,
    val reciter: String,
    val reciterName: String,
    /** The row that opens "My plan" (its title is the title of the plan screen). */
    val myPlanDescription: String,
    val language: String,
    val languageSheetTitle: String,
    val haptics: String,
    val reduceMotion: String,
    /** The row that brings the inline tips back, and the toast after it. */
    val version: String,
    val privacyPolicy: String,
    val rateApp: String,
    val storeUnavailable: String,
    val linkUnavailable: String,
)

@Composable
fun rememberSettingsCopy(language: AppLanguage = LocalAppLanguage.current): SettingsCopy =
    remember(language) { settingsCopy(language) }

fun settingsCopy(language: AppLanguage): SettingsCopy {
    val native = nativeSettingsCopy(language)
    val transfer = transferCopy(language)
    val form = settingsFormCopy(language)
    return when (language) {
        AppLanguage.EN -> SettingsCopy(
            native = native,
            transfer = transfer,
            form = form,
            sectionAppearance = "Appearance",
            sectionData = "Data",
            theme = "Theme", themeLight = "Light", themeDark = "Dark", themeSystem = "System",
            palette = "Palette", paletteForest = "Forest", paletteSand = "Sand", paletteOcean = "Ocean",
            arabicFont = "Arabic font",
            translation = "Show translation",
            highlightAyah = "Highlight the playing ayah",
            keepScreenOn = "Keep the screen on",
            autoplay = "Play audio when a surah opens",
            speed = "Speed", repeatAyah = "Ayah repeat",
            reciter = "Reciter", reciterName = "Mishary Alafasy",
            myPlanDescription = "What you learn, ayahs per day and the review circle.",
            language = "Language", languageSheetTitle = "App language",
            haptics = "Haptic feedback",
            reduceMotion = "Reduce motion",
            version = "Version", privacyPolicy = "Privacy policy", rateApp = "Rate the app",
            storeUnavailable = "Could not open the app store", linkUnavailable = "Could not open the link",
        )

        AppLanguage.RU -> SettingsCopy(
            native = native,
            transfer = transfer,
            form = form,
            sectionAppearance = "Внешний вид",
            sectionData = "Данные",
            theme = "Тема", themeLight = "Светлая", themeDark = "Тёмная", themeSystem = "Система",
            palette = "Палитра", paletteForest = "Лес", paletteSand = "Песок", paletteOcean = "Океан",
            arabicFont = "Арабский шрифт",
            translation = "Показывать перевод",
            highlightAyah = "Подсвечивать играющий аят",
            keepScreenOn = "Не гасить экран",
            autoplay = "Включать звук при открытии суры",
            speed = "Скорость", repeatAyah = "Повтор аята",
            reciter = "Чтец", reciterName = "Мишари Аль-Афаси",
            myPlanDescription = "Что учите, сколько аятов в день и круг повторения.",
            language = "Язык", languageSheetTitle = "Язык приложения",
            haptics = "Тактильный отклик",
            reduceMotion = "Меньше анимаций",
            version = "Версия", privacyPolicy = "Политика конфиденциальности", rateApp = "Оценить приложение",
            storeUnavailable = "Не удалось открыть магазин приложений", linkUnavailable = "Не удалось открыть ссылку",
        )

        AppLanguage.TG -> SettingsCopy(
            native = native,
            transfer = transfer,
            form = form,
            sectionAppearance = "Намуди зоҳирӣ",
            sectionData = "Маълумот",
            theme = "Мавзӯъ", themeLight = "Равшан", themeDark = "Торик", themeSystem = "Система",
            palette = "Палитра", paletteForest = "Ҷангал", paletteSand = "Рег", paletteOcean = "Уқёнус",
            arabicFont = "Шрифти арабӣ",
            translation = "Намоиши тарҷума",
            highlightAyah = "Ояти ҷорӣ равшан шавад",
            keepScreenOn = "Экран хомӯш нашавад",
            autoplay = "Ҳангоми кушодан худкор оғоз шавад",
            speed = "Суръат", repeatAyah = "Такрори оят",
            reciter = "Қорӣ", reciterName = "Мишорӣ Алафосӣ",
            myPlanDescription = "Чӣ меомӯзед, чанд оят дар як рӯз ва даври такрор.",
            language = "Забон", languageSheetTitle = "Забони барнома",
            haptics = "Вокуниши ламсӣ",
            reduceMotion = "Анимацияи камтар",
            version = "Версия", privacyPolicy = "Сиёсати махфият", rateApp = "Баҳо додан ба барнома",
            storeUnavailable = "Мағозаи барнома кушода нашуд", linkUnavailable = "Истинод кушода нашуд",
        )

        AppLanguage.UZ -> SettingsCopy(
            native = native,
            transfer = transfer,
            form = form,
            sectionAppearance = "Ko‘rinish",
            sectionData = "Ma’lumotlar",
            theme = "Mavzu", themeLight = "Yorug‘", themeDark = "Qorong‘i", themeSystem = "Tizim",
            palette = "Palitra", paletteForest = "O‘rmon", paletteSand = "Qum", paletteOcean = "Okean",
            arabicFont = "Arab shrifti",
            translation = "Tarjimani ko‘rsatish",
            highlightAyah = "Ijro etilayotgan oyatni ajratish",
            keepScreenOn = "Ekran o‘chmasin",
            autoplay = "Ochilganda avtomatik boshlash",
            speed = "Tezlik", repeatAyah = "Oyat takrori",
            reciter = "Qori", reciterName = "Mishari Alafasi",
            myPlanDescription = "Nimani yodlayapsiz, kuniga nechta oyat va takrorlash davrasi.",
            language = "Til", languageSheetTitle = "Ilova tili",
            haptics = "Tebranish javobi",
            reduceMotion = "Kamroq animatsiya",
            version = "Versiya", privacyPolicy = "Maxfiylik siyosati", rateApp = "Ilovani baholash",
            storeUnavailable = "Ilovalar do‘konini ochib bo‘lmadi", linkUnavailable = "Havolani ochib bo‘lmadi",
        )

        AppLanguage.TR -> SettingsCopy(
            native = native,
            transfer = transfer,
            form = form,
            sectionAppearance = "Görünüm",
            sectionData = "Veriler",
            theme = "Tema", themeLight = "Açık", themeDark = "Koyu", themeSystem = "Sistem",
            palette = "Palet", paletteForest = "Orman", paletteSand = "Kum", paletteOcean = "Okyanus",
            arabicFont = "Arapça yazı tipi",
            translation = "Meali göster",
            highlightAyah = "Okunan ayeti vurgula",
            keepScreenOn = "Ekran kapanmasın",
            autoplay = "Açılışta otomatik oynat",
            speed = "Hız", repeatAyah = "Ayet tekrarı",
            reciter = "Kâri", reciterName = "Mişari el-Afasi",
            myPlanDescription = "Ne ezberlediğiniz, günde kaç ayet ve tekrar döngüsü.",
            language = "Dil", languageSheetTitle = "Uygulama dili",
            haptics = "Dokunsal geri bildirim",
            reduceMotion = "Daha az animasyon",
            version = "Sürüm", privacyPolicy = "Gizlilik politikası", rateApp = "Uygulamayı değerlendir",
            storeUnavailable = "Uygulama mağazası açılamadı", linkUnavailable = "Bağlantı açılamadı",
        )
    }
}
