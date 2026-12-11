package tj.app.quran_todo.ui.navigation

import tj.app.quran_todo.common.analytics.AnalyticsEvents
import tj.app.quran_todo.common.analytics.AnalyticsParams
import tj.app.quran_todo.common.analytics.AnalyticsValues
import tj.app.quran_todo.common.analytics.AppTelemetry
import tj.app.quran_todo.common.mushaf.MushafPages
import tj.app.quran_todo.data.bundled.QuranFacts
import tj.app.quran_todo.ui.today.TabId

/**
 * What a `quranhifz://` link can open (UX26). One list for both platforms: iOS `Router.open(url:)` and Android `MainActivity` ask
 * [DeepLink.parse] and map the answer to their own screens.
 */
enum class DeepLinkKind {
    QURAN, LESSON, PROGRESS, SETTINGS, SETTINGS_TEXT, FEATURES, DOWNLOADS, ABOUT, SOURCES, NOTES, PLAN, KHATM,
    RAMADAN, RAMADAN_NIGHTS, RAMADAN_PRAYERS, RAMADAN_SUMMARY, SEASON, TARAWIH, DRILL, QUIZ, ANALYTICS,
    READER, FOLLOW, FEED, WALLPAPER, LISTEN, MUSHAF, TAFSIR,

    /** Phase 2: the home tab (`today`), the "Memorize" screen (`memorize`) and "My goals and screen" (`settings/goals`). */
    TODAY, MEMORIZE, GOALS,

    /** Stage 3: «Закладки» (`bookmarks`). */
    BOOKMARKS,

    /** Phase 4: "My surahs", the lists "Learning" / "Learned" (`memorize/surahs`). */
    MY_SURAHS,

    /**
     * Banners (PROMO_BANNERS_PLAN): the Hifz+ paywall (`paywall`, iOS only; Android has no subscription and opens the home tab).
     * `paywall?offer=ramadan` is read as the same link: the paywall itself shows the Ramadan offer while its window is open.
     */
    PAYWALL,
}

/**
 * A parsed link: the [kind] and the place it points at. [surah] and [ayah] are valid (the surah 1..114, the ayah inside it) whenever
 * they are set; [page] is 1..604.
 */
data class DeepLinkTarget(
    val kind: DeepLinkKind,
    val surah: Int? = null,
    val ayah: Int? = null,
    val page: Int? = null,
    /** The link carries `src=share`: it came from a shared ayah or card. Not part of the place; see [DeepLink.noteOpened]. */
    val fromShare: Boolean = false,
    /**
     * A `reader` link that carries `view=translation`: the person comes for the translation of this ayah (the ayah notification, the
     * day-ayah widget), so the reader shows it on this visit whatever the saved view is ([Dest.Reader.withTranslation]).
     */
    val withTranslation: Boolean = false,
) {
    /**
     * Phase 2 (three tabs): where the link lands. Settings links and "My goals" land on [TabId.SETTINGS], "quran" and the places of the
     * Quran (reader, mushaf, feed, tafsir, listen, wallpaper, follow) on [TabId.QURAN]; every other link opens over the *home tab*, the
     * first tab of the bar ([TabId.TODAY] by default, the Quran when Today is hidden): the shell resolves [TabId.TODAY] through
     * `TabConfig.resolve`.
     */
    val home: TabId
        get() = when (kind) {
            DeepLinkKind.QURAN, DeepLinkKind.READER, DeepLinkKind.FOLLOW, DeepLinkKind.FEED, DeepLinkKind.WALLPAPER,
            DeepLinkKind.LISTEN, DeepLinkKind.MUSHAF, DeepLinkKind.TAFSIR, DeepLinkKind.BOOKMARKS,
            -> TabId.QURAN

            DeepLinkKind.SETTINGS, DeepLinkKind.SETTINGS_TEXT, DeepLinkKind.FEATURES, DeepLinkKind.DOWNLOADS, DeepLinkKind.ABOUT,
            DeepLinkKind.SOURCES, DeepLinkKind.NOTES, DeepLinkKind.GOALS,
            -> TabId.SETTINGS

            DeepLinkKind.TODAY, DeepLinkKind.LESSON, DeepLinkKind.MEMORIZE, DeepLinkKind.PLAN, DeepLinkKind.KHATM, DeepLinkKind.RAMADAN,
            DeepLinkKind.RAMADAN_NIGHTS, DeepLinkKind.RAMADAN_PRAYERS, DeepLinkKind.RAMADAN_SUMMARY, DeepLinkKind.SEASON,
            DeepLinkKind.TARAWIH, DeepLinkKind.QUIZ, DeepLinkKind.PROGRESS, DeepLinkKind.DRILL, DeepLinkKind.ANALYTICS,
            DeepLinkKind.MY_SURAHS, DeepLinkKind.PAYWALL,
            -> TabId.TODAY
        }
}

/**
 * The one parser of `quranhifz://` links (reminders, widgets, `adb`). Pure: no platform types.
 *
 * Forms: `quranhifz://lesson`, `quranhifz://reader/2/255`, `quranhifz://reader?surah=2&ayah=255` (the reminders write this one),
 * `quranhifz://settings/text`, `quranhifz://ramadan/nights`, `quranhifz://feed/2/255`, `quranhifz://follow/67/1`,
 * `quranhifz://mushaf/50`, `quranhifz://tafsir/2/255`. Stage 3: `quranhifz://scroll`, `quranhifz://scroll/2`, `quranhifz://scroll/2/255` (the
 * same target as `feed`, which is still read) and `quranhifz://bookmarks`. A link that points at a place that does not exist (surah 115, ayah 300 of
 * Al-Baqarah, page 605) is rejected whole.
 *
 * Two query marks ride on a link without changing its place: `src=share` ([SHARE_MARK]) and, on a `reader` link, `view=translation`
 * ([TRANSLATION_MARK]: the ayah notification and the "Ayah of the day" widget, whose reader shows the translation on that visit).
 */
object DeepLink {
    const val SCHEME = "quranhifz"

    private const val Prefix = "$SCHEME://"

    /** The query mark of a link that a share put out (`quranhifz://reader/2/255?src=share`). */
    const val SHARE_MARK = "src=share"

    /** The query mark of a `reader` link that asks for the translation on this visit (`quranhifz://reader/94/5?view=translation`). */
    const val TRANSLATION_MARK = "view=translation"

    /** The target of [url], or null when it is not a link of the app or points at a place that does not exist. */
    fun parse(url: String): DeepLinkTarget? {
        val target = parsePlace(url) ?: return null
        val rest = url.trim().substringAfter("://", "").substringBefore('#')
        if ('?' !in rest) return target
        val query = parseQuery(rest.substringAfter('?'))
        val shared = query["src"].equals("share", ignoreCase = true)
        val translation = target.kind == DeepLinkKind.READER && query["view"].equals("translation", ignoreCase = true)
        return if (shared || translation) target.copy(fromShare = shared, withTranslation = translation) else target
    }

    /**
     * [url] as a link that asks for the translation ([TRANSLATION_MARK]). For the ayah notifications that were put out before the mark
     * existed (iOS schedules them days ahead, Android keeps one in the shade): the one who opens them adds it. A link that is not a
     * `reader` link of the app comes back as it is.
     */
    fun withTranslation(url: String): String {
        val target = parse(url) ?: return url
        if (target.kind != DeepLinkKind.READER || target.withTranslation) return url
        val base = url.trim().substringBefore('#')
        return base + (if ('?' in base) "&" else "?") + TRANSLATION_MARK
    }

    /**
     * Call once when the app opens [target] (the router of either platform): a link that a share put out is counted as
     * `share_link_opened` (`kind`: `reader`, `feed`, `mushaf` or `other`). Other links log nothing; without the
     * consent of the person the telemetry drops the event.
     */
    fun noteOpened(target: DeepLinkTarget) {
        if (!target.fromShare) return
        AppTelemetry.logEvent(AnalyticsEvents.SHARE_LINK_OPENED, mapOf(AnalyticsParams.KIND to shareKind(target.kind)))
    }

    private fun shareKind(kind: DeepLinkKind): String = when (kind) {
        DeepLinkKind.READER -> AnalyticsValues.SHARE_KIND_READER
        DeepLinkKind.FEED -> AnalyticsValues.SHARE_KIND_FEED
        DeepLinkKind.MUSHAF -> AnalyticsValues.SHARE_KIND_MUSHAF
        else -> AnalyticsValues.SHARE_KIND_OTHER
    }

    private fun parsePlace(url: String): DeepLinkTarget? {
        val trimmed = url.trim()
        if (!trimmed.startsWith(Prefix, ignoreCase = true)) return null
        val rest = trimmed.substring(Prefix.length).substringBefore('#')
        val path = rest.substringBefore('?')
        val query = if ('?' in rest) parseQuery(rest.substringAfter('?')) else emptyMap()
        val parts = path.split('/').filter { it.isNotEmpty() }
        val head = parts.firstOrNull()?.lowercase() ?: return null
        val args = parts.drop(1)
        val sub = args.firstOrNull()?.lowercase()
        return when (head) {
            "quran" -> DeepLinkTarget(DeepLinkKind.QURAN)
            "lesson" -> DeepLinkTarget(DeepLinkKind.LESSON)
            "progress" -> DeepLinkTarget(DeepLinkKind.PROGRESS)
            "today" -> DeepLinkTarget(DeepLinkKind.TODAY)
            "memorize" -> DeepLinkTarget(if (sub == "surahs") DeepLinkKind.MY_SURAHS else DeepLinkKind.MEMORIZE)
            "settings" -> DeepLinkTarget(
                when (sub) {
                    "text" -> DeepLinkKind.SETTINGS_TEXT
                    "goals" -> DeepLinkKind.GOALS
                    else -> DeepLinkKind.SETTINGS
                },
            )
            "features" -> DeepLinkTarget(DeepLinkKind.FEATURES)
            "downloads" -> DeepLinkTarget(DeepLinkKind.DOWNLOADS)
            "about" -> DeepLinkTarget(DeepLinkKind.ABOUT)
            "sources" -> DeepLinkTarget(DeepLinkKind.SOURCES)
            "notes" -> DeepLinkTarget(DeepLinkKind.NOTES)
            "plan" -> DeepLinkTarget(DeepLinkKind.PLAN)
            "khatm" -> DeepLinkTarget(DeepLinkKind.KHATM)
            "ramadan" -> when (sub) {
                null -> DeepLinkTarget(DeepLinkKind.RAMADAN)
                "nights" -> DeepLinkTarget(DeepLinkKind.RAMADAN_NIGHTS)
                "prayers" -> DeepLinkTarget(DeepLinkKind.RAMADAN_PRAYERS)
                "summary" -> DeepLinkTarget(DeepLinkKind.RAMADAN_SUMMARY)
                // as the first links of iOS: anything else is the hub
                else -> DeepLinkTarget(DeepLinkKind.RAMADAN)
            }
            "season" -> DeepLinkTarget(DeepLinkKind.SEASON)
            "tarawih" -> DeepLinkTarget(DeepLinkKind.TARAWIH)
            "drill" -> DeepLinkTarget(DeepLinkKind.DRILL)
            "quiz" -> DeepLinkTarget(DeepLinkKind.QUIZ)
            "analytics" -> DeepLinkTarget(DeepLinkKind.ANALYTICS)
            "reader" -> {
                // both quranhifz://reader/2/255 and the reminders' quranhifz://reader?surah=2&ayah=255
                val fromQuery = listOf("surah", "ayah").mapNotNull { query[it]?.toIntOrNull() }
                val numbers = if (fromQuery.isEmpty()) args.mapNotNull { it.toIntOrNull() } else fromQuery
                place(DeepLinkKind.READER, numbers, ayahRequired = false)
            }
            "follow" -> place(DeepLinkKind.FOLLOW, args.mapNotNull { it.toIntOrNull() }, ayahRequired = false)
            // a bare `wallpaper` / `listen` is valid: the screen takes the place where the person stopped reading
            "wallpaper" -> if (args.isEmpty()) DeepLinkTarget(DeepLinkKind.WALLPAPER) else place(DeepLinkKind.WALLPAPER, args.mapNotNull { it.toIntOrNull() }, ayahRequired = false)
            "listen" -> if (args.isEmpty()) DeepLinkTarget(DeepLinkKind.LISTEN) else place(DeepLinkKind.LISTEN, args.mapNotNull { it.toIntOrNull() }, ayahRequired = false)
            "tafsir" -> place(DeepLinkKind.TAFSIR, args.mapNotNull { it.toIntOrNull() }, ayahRequired = true)
            "bookmarks" -> DeepLinkTarget(DeepLinkKind.BOOKMARKS)
            "paywall" -> DeepLinkTarget(DeepLinkKind.PAYWALL)
            "scroll", "feed" -> if (args.isEmpty()) DeepLinkTarget(DeepLinkKind.FEED) else place(DeepLinkKind.FEED, args.mapNotNull { it.toIntOrNull() }, ayahRequired = false)
            "mushaf" -> args.firstOrNull()?.toIntOrNull()?.takeIf { it in 1..MushafPages.COUNT }
                ?.let { DeepLinkTarget(DeepLinkKind.MUSHAF, page = it) }
            else -> null
        }
    }

    /** The link of [target], the form [parse] reads back (`parse(build(t)) == t` for a valid target). */
    fun build(target: DeepLinkTarget): String {
        val path = when (target.kind) {
            DeepLinkKind.QURAN -> "quran"
            DeepLinkKind.LESSON -> "lesson"
            DeepLinkKind.PROGRESS -> "progress"
            DeepLinkKind.SETTINGS -> "settings"
            DeepLinkKind.SETTINGS_TEXT -> "settings/text"
            DeepLinkKind.GOALS -> "settings/goals"
            DeepLinkKind.TODAY -> "today"
            DeepLinkKind.MEMORIZE -> "memorize"
            DeepLinkKind.MY_SURAHS -> "memorize/surahs"
            DeepLinkKind.FEATURES -> "features"
            DeepLinkKind.DOWNLOADS -> "downloads"
            DeepLinkKind.ABOUT -> "about"
            DeepLinkKind.SOURCES -> "sources"
            DeepLinkKind.NOTES -> "notes"
            DeepLinkKind.PLAN -> "plan"
            DeepLinkKind.KHATM -> "khatm"
            DeepLinkKind.RAMADAN -> "ramadan"
            DeepLinkKind.RAMADAN_NIGHTS -> "ramadan/nights"
            DeepLinkKind.RAMADAN_PRAYERS -> "ramadan/prayers"
            DeepLinkKind.RAMADAN_SUMMARY -> "ramadan/summary"
            DeepLinkKind.SEASON -> "season"
            DeepLinkKind.TARAWIH -> "tarawih"
            DeepLinkKind.DRILL -> "drill"
            DeepLinkKind.QUIZ -> "quiz"
            DeepLinkKind.ANALYTICS -> "analytics"
            DeepLinkKind.READER -> withPlace("reader", target)
            DeepLinkKind.FOLLOW -> withPlace("follow", target)
            DeepLinkKind.FEED -> withPlace("scroll", target)
            DeepLinkKind.BOOKMARKS -> "bookmarks"
            DeepLinkKind.PAYWALL -> "paywall"
            DeepLinkKind.WALLPAPER -> withPlace("wallpaper", target)
            DeepLinkKind.LISTEN -> withPlace("listen", target)
            DeepLinkKind.TAFSIR -> withPlace("tafsir", target)
            DeepLinkKind.MUSHAF -> target.page?.let { "mushaf/$it" } ?: "mushaf"
        }
        val translation = target.withTranslation && target.kind == DeepLinkKind.READER
        return Prefix + path + if (translation) "?$TRANSLATION_MARK" else ""
    }

    /** [build] with the mark of a share: the link a shared ayah or card carries, so that opening it is counted ([noteOpened]). */
    fun buildForShare(target: DeepLinkTarget): String = build(target).let { it + (if ('?' in it) "&" else "?") + SHARE_MARK }

    private fun withPlace(name: String, target: DeepLinkTarget): String {
        val surah = target.surah ?: return name
        val ayah = target.ayah ?: return "$name/$surah"
        return "$name/$surah/$ayah"
    }

    /** [numbers] is the surah and then the ayah; a surah outside 1..114 or an ayah outside the surah makes the whole link invalid. */
    private fun place(kind: DeepLinkKind, numbers: List<Int>, ayahRequired: Boolean): DeepLinkTarget? {
        val surah = numbers.firstOrNull()?.takeIf { it in 1..114 } ?: return null
        val ayah = numbers.getOrNull(1)
        if (ayah == null) return if (ayahRequired) null else DeepLinkTarget(kind, surah = surah)
        if (ayah !in 1..QuranFacts.ayahCount(surah)) return null
        return DeepLinkTarget(kind, surah = surah, ayah = ayah)
    }

    private fun parseQuery(raw: String): Map<String, String> =
        raw.split('&').mapNotNull { pair ->
            val key = pair.substringBefore('=').lowercase()
            if (key.isEmpty() || '=' !in pair) null else key to pair.substringAfter('=')
        }.toMap()
}
