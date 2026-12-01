package tj.app.quran_todo.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.common.i18n.LocalAppLanguage
import tj.app.quran_todo.ui.share.ShareTemplate

/** The words of the screen "Wallpaper" (Android parity P7.2; the texts of iOS `WallpaperCopy` where iOS has them) in the five app languages. */
@Immutable
class WallpaperCopy(
    val title: String,
    val back: String,
    val ayahRow: String,
    val toAyah: String,
    val save: String,
    val setWallpaper: String,
    val share: String,
    val chooserTitle: String,
    val saved: String,
    val saveFailed: String,
    /** Android 9 and older cannot save without a storage permission the app does not ask for. */
    val saveUnsupported: String,
    val loadFailed: String,
    val loading: String,
    val chooseTitle: String,
    val home: String,
    val lock: String,
    val both: String,
    val wallpaperSet: String,
    val setFailed: String,
    val shareFailed: String,
    val less: String,
    val more: String,
    /** DARK, PAPER, EMERALD, ARABIC_ONLY, BLUR, MINIMAL. */
    private val styleNames: List<String>,
) {
    fun styleName(template: ShareTemplate): String = styleNames[template.ordinal]
}

@Composable
fun rememberWallpaperCopy(language: AppLanguage = LocalAppLanguage.current): WallpaperCopy = remember(language) { wallpaperCopy(language) }

fun wallpaperCopy(language: AppLanguage): WallpaperCopy = when (language) {
    AppLanguage.RU -> WallpaperCopy(
        title = "Обои", back = "Назад", ayahRow = "Аят", toAyah = "По аят",
        save = "Сохранить в галерею", setWallpaper = "Поставить на обои", share = "Поделиться", chooserTitle = "Поделиться обоями",
        saved = "Сохранено в галерее", saveFailed = "Не удалось сохранить картинку", saveUnsupported = "Сохранение работает на Android 10 и новее",
        loadFailed = "Не удалось загрузить текст аята", loading = "Загрузка", chooseTitle = "Поставить на",
        home = "Главный экран", lock = "Экран блокировки", both = "Оба экрана", wallpaperSet = "Обои поставлены",
        setFailed = "Не удалось поставить обои", shareFailed = "Не удалось подготовить картинку", less = "Меньше", more = "Больше",
        styleNames = listOf("Тьма", "Бумага", "Изумруд", "Только арабский", "Фото-размытие", "Минимал светлый"),
    )

    AppLanguage.EN -> WallpaperCopy(
        title = "Wallpaper", back = "Back", ayahRow = "Ayah", toAyah = "To ayah",
        save = "Save to gallery", setWallpaper = "Set as wallpaper", share = "Share", chooserTitle = "Share the wallpaper",
        saved = "Saved to the gallery", saveFailed = "Could not save the picture", saveUnsupported = "Saving works on Android 10 and newer",
        loadFailed = "Could not load the ayah text", loading = "Loading", chooseTitle = "Set on",
        home = "Home screen", lock = "Lock screen", both = "Both screens", wallpaperSet = "Wallpaper set",
        setFailed = "Could not set the wallpaper", shareFailed = "Could not prepare the picture", less = "Fewer", more = "More",
        styleNames = listOf("Dark", "Paper", "Emerald", "Arabic only", "Blurred", "Light minimal"),
    )

    AppLanguage.TG -> WallpaperCopy(
        title = "Тасвири замина", back = "Бозгашт", ayahRow = "Оят", toAyah = "То оят",
        save = "Ба галерея захира кардан", setWallpaper = "Ҳамчун тасвири замина", share = "Мубодила кардан", chooserTitle = "Мубодилаи тасвири замина",
        saved = "Ба галерея захира шуд", saveFailed = "Тасвир захира нашуд", saveUnsupported = "Захира дар Android 10 ва болотар кор мекунад",
        loadFailed = "Матни оят бор нашуд", loading = "Бор шуда истодааст", chooseTitle = "Гузоштан ба",
        home = "Экрани асосӣ", lock = "Экрани қулф", both = "Ҳар ду экран", wallpaperSet = "Тасвири замина гузошта шуд",
        setFailed = "Тасвири замина гузошта нашуд", shareFailed = "Тасвир омода нашуд", less = "Камтар", more = "Бештар",
        styleNames = listOf("Торик", "Коғаз", "Зумуррад", "Танҳо арабӣ", "Замина бо тирагӣ", "Сабуки минималӣ"),
    )

    AppLanguage.UZ -> WallpaperCopy(
        title = "Fon rasmi", back = "Orqaga", ayahRow = "Oyat", toAyah = "Oyatgacha",
        save = "Galereyaga saqlash", setWallpaper = "Fon rasmi qilish", share = "Ulashish", chooserTitle = "Fon rasmini ulashish",
        saved = "Galereyaga saqlandi", saveFailed = "Rasmni saqlab bo‘lmadi", saveUnsupported = "Saqlash Android 10 va undan yangisida ishlaydi",
        loadFailed = "Oyat matnini yuklab bo‘lmadi", loading = "Yuklanmoqda", chooseTitle = "Qo‘yish",
        home = "Bosh ekran", lock = "Qulf ekrani", both = "Ikkala ekran", wallpaperSet = "Fon rasmi qo‘yildi",
        setFailed = "Fon rasmini qo‘yib bo‘lmadi", shareFailed = "Rasmni tayyorlab bo‘lmadi", less = "Kamroq", more = "Ko‘proq",
        styleNames = listOf("Zulmat", "Qog‘oz", "Zumrad", "Faqat arabcha", "Xira fon", "Yorug‘ minimal"),
    )

    AppLanguage.TR -> WallpaperCopy(
        title = "Duvar kağıdı", back = "Geri", ayahRow = "Ayet", toAyah = "Ayete kadar",
        save = "Galeriye kaydet", setWallpaper = "Duvar kağıdı yap", share = "Paylaş", chooserTitle = "Duvar kağıdını paylaş",
        saved = "Galeriye kaydedildi", saveFailed = "Görsel kaydedilemedi", saveUnsupported = "Kaydetme Android 10 ve üstünde çalışır",
        loadFailed = "Ayet metni yüklenemedi", loading = "Yükleniyor", chooseTitle = "Şuraya ayarla",
        home = "Ana ekran", lock = "Kilit ekranı", both = "İki ekran", wallpaperSet = "Duvar kağıdı ayarlandı",
        setFailed = "Duvar kağıdı ayarlanamadı", shareFailed = "Görsel hazırlanamadı", less = "Daha az", more = "Daha çok",
        styleNames = listOf("Karanlık", "Kağıt", "Zümrüt", "Sadece Arapça", "Bulanık", "Açık minimal"),
    )
}
