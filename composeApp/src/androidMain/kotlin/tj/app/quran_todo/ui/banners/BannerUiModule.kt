package tj.app.quran_todo.ui.banners

import org.koin.android.ext.koin.androidContext
import org.koin.compose.viewmodel.dsl.viewModel
import org.koin.dsl.module
import tj.app.quran_todo.banners.BannerAppInfo
import tj.app.quran_todo.banners.BannerPlatform
import tj.app.quran_todo.banners.BannerStoreQualifier
import tj.app.quran_todo.banners.BannerViewModel
import tj.app.quran_todo.banners.bannerModule
import tj.app.quran_todo.ui.khatm.DebugToday
import tj.app.quran_todo.ui.platform.KeyValueStore
import tj.app.quran_todo.ui.platform.SharedPreferencesStore
import tj.app.quran_todo.ui.state.UiPrefs

/** The banners of Today (PROMO_BANNERS_PLAN). The view model takes the debug day, as the season card does. */
val bannerUiModule = module {
    includes(bannerModule)
    single<KeyValueStore>(BannerStoreQualifier) { SharedPreferencesStore(androidContext(), UiPrefs.PREFS_NAME) }
    single<tj.app.quran_todo.banners.BannerImageStore> { AndroidBannerImageStore(androidContext()) }
    single {
        val context = androidContext()
        val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
        BannerAppInfo(BannerPlatform.ANDROID, version.orEmpty())
    }
    viewModel {
        BannerViewModel(
            debugDay = androidContext().let { context ->
                DebugToday.load(context)
                DebugToday.override
            },
            ticker = get(), calendar = get(), seasonPrefs = get(), hifz = get(),
            repository = get(), state = get(), features = get(), app = get(),
        )
    }
}
