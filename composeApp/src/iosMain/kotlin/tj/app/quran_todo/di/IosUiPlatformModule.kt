package tj.app.quran_todo.di

import org.koin.dsl.bind
import org.koin.dsl.module
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.countryCode
import tj.app.quran_todo.season.RegionProvider
import tj.app.quran_todo.season.SeasonStoreQualifier
import tj.app.quran_todo.season.SeasonNotifyController
import tj.app.quran_todo.season.SeasonPrefs
import tj.app.quran_todo.season.seasonModule
import tj.app.quran_todo.banners.BannerAppInfo
import tj.app.quran_todo.banners.BannerPlatform
import tj.app.quran_todo.banners.BannerStoreQualifier
import tj.app.quran_todo.banners.bannerModule
import tj.app.quran_todo.season.seasonScreensModule
import tj.app.quran_todo.khatm.HijriConverter
import tj.app.quran_todo.bridge.IosTranslationVoice
import tj.app.quran_todo.common.audio.TranslationVoice
import tj.app.quran_todo.ui.bookmarks.BookmarkStore
import tj.app.quran_todo.ui.downloads.DownloadsPrefs
import tj.app.quran_todo.ui.downloads.DownloadsService
import tj.app.quran_todo.ui.downloads.StorageSpace
import tj.app.quran_todo.ui.mushaf.data.MushafPageProvider
import tj.app.quran_todo.ui.platform.IosHijriConverter
import tj.app.quran_todo.ui.platform.LocaleApplier
import tj.app.quran_todo.ui.platform.NoLocaleApplier
import tj.app.quran_todo.ui.store.NoReviewPrompt
import tj.app.quran_todo.ui.store.ReviewPrompt
import tj.app.quran_todo.ui.widget.NoWidgetRefresher
import tj.app.quran_todo.ui.widget.WidgetRefresher
import tj.app.quran_todo.ui.platform.IosTransferFiles
import tj.app.quran_todo.ui.platform.iosPrefs
import tj.app.quran_todo.ui.reminder.ReminderPlanner
import tj.app.quran_todo.ui.settings.TransferFiles
import tj.app.quran_todo.ui.state.UiPrefs
import tj.app.quran_todo.ui.tafsir.TafsirChapters
import tj.app.quran_todo.ui.today.TodayPrefs

/**
 * The iOS bindings of the platform interfaces that `sharedUiModule` needs. The ones marked TODO(IOS-S2) in `IosPlatformStubs.kt` are
 * minimal or no-op until the services of the iOS app are written; replace a binding here (or in `KoinInitializer`) to switch it.
 */
val iosUiPlatformModule = module {
    single { UiPrefs(iosPrefs(UiPrefs.PREFS_NAME)) }
    // Phase 2: the settings of the Today tab, in the same file as UiPrefs.
    single { TodayPrefs(iosPrefs(UiPrefs.PREFS_NAME)) }
    // Stage 3: the bookmarks live on the device, in the same file as UiPrefs; the voice of «после аята читать перевод» is Swift's (see IosUi.setTranslationVoice).
    single { BookmarkStore(iosPrefs(UiPrefs.PREFS_NAME)) }
    single<TranslationVoice> { IosTranslationVoice }
    includes(iosPlaybackModule)
    single<TransferFiles> { IosTransferFiles }
    single<HijriConverter> { IosHijriConverter }
    includes(seasonModule)
    includes(seasonScreensModule)
    // The settings of the season screens and the switches of the seasonal notifications (package J).
    single { SeasonPrefs(iosPrefs(SeasonPrefs.PREFS_NAME)) }
    single { SeasonNotifyController(prefs = get(), planner = get()) }
    single { RegionProvider { NSLocale.currentLocale.countryCode?.takeIf { it.isNotBlank() } } }
    single(SeasonStoreQualifier) { iosPrefs(UiPrefs.PREFS_NAME) }
    // The banners of Today (PROMO_BANNERS_PLAN): their file and memory in the same file as UiPrefs.
    includes(bannerModule)
    single(BannerStoreQualifier) { iosPrefs(UiPrefs.PREFS_NAME) }
    single<tj.app.quran_todo.banners.BannerImageStore> { tj.app.quran_todo.banners.IosBannerImageStore }
    single {
        val version = platform.Foundation.NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String
        // The built-in Hifz+ banner's photos (iosApp/iosApp/Banners), found by name in the app bundle.
        val bundled = tj.app.quran_todo.banners.BuiltInBanners.HIFZ_PLUS_LANGUAGES.mapNotNull { language ->
            val name = "hifz_plus_$language"
            platform.Foundation.NSBundle.mainBundle.pathForResource(name, "jpg")?.let { "${tj.app.quran_todo.banners.BannerRules.BUNDLE_PREFIX}$name" to it }
        }.toMap()
        BannerAppInfo(BannerPlatform.IOS, version.orEmpty(), bundled)
    }
}
