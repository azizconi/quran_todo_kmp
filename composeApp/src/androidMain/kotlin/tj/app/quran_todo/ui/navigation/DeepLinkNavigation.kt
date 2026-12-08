package tj.app.quran_todo.ui.navigation

import tj.app.quran_todo.common.analytics.SurahOpenLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tj.app.quran_todo.ui.state.LastReadPosition
import tj.app.quran_todo.ui.state.ReaderLayout
import tj.app.quran_todo.ui.today.TabId

/** A `quranhifz://` link waiting for the navigation. [token] differs for every link, so the same link twice still opens twice. */
internal data class PendingDeepLink(val target: DeepLinkTarget, val token: Long)

/** Hands a link from `MainActivity` to the Compose navigation, which takes it and clears it (like `ReminderOpenRequests`). */
internal object DeepLinkRequests {
    private val _pending = MutableStateFlow<PendingDeepLink?>(null)
    val pending: StateFlow<PendingDeepLink?> = _pending.asStateFlow()

    private var nextToken = 0L

    fun post(target: DeepLinkTarget) {
        _pending.value = PendingDeepLink(target, ++nextToken)
    }

    /** The navigation handled [request] (or dropped it): later requests stay. */
    fun consume(request: PendingDeepLink) {
        if (_pending.value == request) _pending.value = null
    }
}

/**
 * Where a link leads on Android: the tab whose root is shown ([tab]; [TabId.TODAY] means the *home tab*: the shell resolves it through
 * `TabConfig.resolve`, so with Today hidden it is the Quran) and the destinations pushed over the Home destination, in order.
 * Pure, so a unit test can cover every kind. Kinds without an Android screen lead to the root of the closest tab;
 * "Follow my reading" (voice, iOS only for now) opens the reader of the surah.
 */
internal data class DeepLinkRoute(val tab: TabId, val stack: List<Dest>)

internal object DeepLinkRoutes {
    /** The origin of a reader opened by a link: it matches no shared element, so the reader simply slides in. */
    const val ReaderOrigin = "link"

    fun of(target: DeepLinkTarget, layout: ReaderLayout, lastRead: LastReadPosition?): DeepLinkRoute {
        fun reader(): List<Dest> {
            val surah = target.surah ?: return emptyList()
            return listOf(SurahOpenLog.route(Dest.Reader(surah = surah, ayah = target.ayah, origin = ReaderOrigin, withTranslation = target.withTranslation), layout, lastRead))
        }
        val stack: List<Dest> = when (target.kind) {
            // DEBUG screenshots: `qhDemoState=translations` opens "Reading and translation" (its translation sheet opens by itself)
            DeepLinkKind.SETTINGS -> if (tj.app.quran_todo.debug.DemoScreenshot.mode == "translations") listOf(Dest.SettingsPage(SettingsPageId.Reading)) else emptyList()

            DeepLinkKind.QURAN, DeepLinkKind.SEASON, DeepLinkKind.TODAY,
            // the catalog of the features is gone: its old links open the settings
            DeepLinkKind.FEATURES,
            // no subscription on Android: a paywall link (banners filter it out) just opens the home tab
            DeepLinkKind.PAYWALL,
            -> emptyList()

            // a wallpaper link without a surah has nothing to show: the tab root
            DeepLinkKind.WALLPAPER -> target.surah?.let { listOf(Dest.Wallpaper(it, target.ayah ?: 1)) } ?: emptyList()

            DeepLinkKind.TARAWIH -> listOf(Dest.Tarawih)

            DeepLinkKind.BOOKMARKS -> listOf(Dest.Bookmarks)

            DeepLinkKind.MEMORIZE -> listOf(Dest.Memorize)
            DeepLinkKind.PROGRESS -> listOf(Dest.Progress)
            DeepLinkKind.GOALS -> listOf(Dest.MyGoals)
            DeepLinkKind.MY_SURAHS -> listOf(Dest.MySurahs)

            DeepLinkKind.LESSON -> listOf(Dest.Lesson)
            DeepLinkKind.SETTINGS_TEXT -> listOf(Dest.TextSize)
            DeepLinkKind.DOWNLOADS -> listOf(Dest.Downloads)
            DeepLinkKind.ABOUT -> listOf(Dest.Privacy)
            DeepLinkKind.SOURCES -> listOf(Dest.Sources)
            DeepLinkKind.NOTES -> listOf(Dest.Notes)
            DeepLinkKind.PLAN -> listOf(Dest.Plan)
            DeepLinkKind.KHATM -> listOf(Dest.Khatm())
            DeepLinkKind.RAMADAN -> listOf(Dest.Ramadan)
            DeepLinkKind.RAMADAN_NIGHTS -> listOf(Dest.Ramadan, Dest.RamadanNights)
            DeepLinkKind.RAMADAN_PRAYERS -> listOf(Dest.Ramadan, Dest.KhatmByPrayers)
            DeepLinkKind.RAMADAN_SUMMARY -> listOf(Dest.Ramadan, Dest.RamadanSummary)
            DeepLinkKind.DRILL -> listOf(Dest.Progress, Dest.HardDrill)
            DeepLinkKind.QUIZ -> listOf(Dest.Quiz)
            // The old detailed analytics are gone (APP_SPEC 12): an old link opens Progress.
            DeepLinkKind.ANALYTICS -> listOf(Dest.Progress)
            DeepLinkKind.READER, DeepLinkKind.FOLLOW, DeepLinkKind.LISTEN -> reader()
            // `scroll` and the old `feed` links are the same kind: «Листать» on the place, or on the shared place without one
            DeepLinkKind.FEED -> listOf(Dest.Feed(surah = target.surah ?: 0, ayah = target.ayah ?: 0))
            DeepLinkKind.MUSHAF -> listOf(Dest.Mushaf(page = target.page ?: 1))
            DeepLinkKind.TAFSIR -> listOf(Dest.Tafsir(surah = target.surah ?: 1, ayah = target.ayah ?: 1))
        }
        return DeepLinkRoute(tab = target.home, stack = stack)
    }
}
