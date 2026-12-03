package tj.app.quran_todo.banners

import kotlinx.datetime.LocalDate
import tj.app.quran_todo.season.Season
import tj.app.quran_todo.ui.navigation.DeepLink
import tj.app.quran_todo.ui.navigation.DeepLinkKind
import tj.app.quran_todo.ui.navigation.DeepLinkTarget

/** Everything about today and this person that decides a banner. The platform fills it; [BannerRules] stays pure. */
data class BannerContext(
    val epochDay: Int,
    val platform: BannerPlatform,
    /** `2.0.3`. */
    val appVersion: String,
    /** Interface language (`ru`, `en`, `tg` …). */
    val language: String,
    val hasPlus: Boolean,
    /** Null when the install day is not known (an older install): such a person is not new. */
    val daysSinceInstall: Int?,
    val featuresSeen: Set<String>,
    /** [BannerSeasons.keys] of today. */
    val seasons: Set<String>,
    /** Today's screen already shows a season card. */
    val hasSeasonCard: Boolean,
)

/** What this device remembers about banners ([BannerState]). */
data class BannerMemory(
    val dismissed: Set<String> = emptySet(),
    /** Banner id → the days it was on screen. */
    val shownDays: Map<String, Int> = emptyMap(),
    /** The banner on screen last, and its day. */
    val lastShownId: String? = null,
    val lastShownDay: Int? = null,
)

/** The banner to show: its text in the person's language and where the button leads. */
data class BannerChoice(
    val banner: Banner,
    val text: BannerText,
    val link: String,
    /** The parsed `quranhifz://` link; null for an `https://` page. */
    val target: DeepLinkTarget?,
    /** The downloaded photo on this device (a file path); null for a banner without a photo. */
    val imagePath: String? = null,
    /** What a screen reader says for the photo. */
    val label: String = text.alt.ifBlank { text.title },
) {
    val hasPhoto: Boolean get() = imagePath != null
}

/** Season keys of `banners.json`. */
object BannerSeasons {
    const val RAMADAN_SOON = "ramadan_soon"
    const val RAMADAN = "ramadan"
    const val LAST_TEN = "last_ten"
    const val EID_FITR = "eid_fitr"
    const val SHAWWAL = "shawwal"
    const val DHUL_HIJJAH = "dhul_hijjah"
    const val ARAFAH = "arafah"
    const val EID_ADHA = "eid_adha"
    const val NEW_YEAR = "new_year"
    const val ASHURA = "ashura"
    const val FRIDAY = "friday"

    /** The keys of `IslamicCalendar.seasonsOn(day)`. The evening flag is not a season of banners. */
    fun keys(seasons: List<Season>): Set<String> = seasons.mapNotNullTo(mutableSetOf()) {
        when (it) {
            is Season.Shaaban -> RAMADAN_SOON
            is Season.Ramadan -> RAMADAN
            is Season.LastTenNights -> LAST_TEN
            Season.EidFitr -> EID_FITR
            is Season.Shawwal -> SHAWWAL
            is Season.DhulHijjahTen -> DHUL_HIJJAH
            Season.Arafah -> ARAFAH
            Season.EidAdha -> EID_ADHA
            is Season.HijriNewYear -> NEW_YEAR
            Season.Ashura -> ASHURA
            Season.Friday -> FRIDAY
            Season.Night -> null
        }
    }
}

/**
 * Which banner, if any, the home screen shows today (PROMO_BANNERS_PLAN). One banner at a time; a banner the person closed or
 * tapped never comes back; each banner lives at most [MAX_SHOWN_DAYS] days on screen; a new banner waits [GAP_DAYS] after the last one;
 * a day with a season card has no banner unless it is urgent ([URGENT_PRIORITY]). Pure: no clock, no storage.
 */
object BannerRules {
    const val SUPPORTED_VERSION = 1
    const val DEFAULT_MIN_DAYS_SINCE_INSTALL = 3
    const val MAX_SHOWN_DAYS = 5
    const val GAP_DAYS = 2
    const val URGENT_PRIORITY = 100

    /** The key of `minApp` / `maxApp` / `appVersions` that holds for every platform without its own key. */
    const val ALL_PLATFORMS = "all"

    /** Photos come only from our own site (next to `banners.json`). */
    val ALLOWED_IMAGE_HOSTS = setOf("azizconi.github.io")

    const val DEFAULT_IMAGE_RATIO = 2f

    /** A photo bigger than this is not downloaded (and its banner never shows). */
    const val MAX_IMAGE_BYTES = 1_500_000

    /** The only web hosts a banner may open; anything else is dropped. */
    val ALLOWED_WEB_HOSTS = setOf("quranenc.com", "azizconi.github.io")

    /** [images]: photo url → its downloaded file ([BannerRepository.images]); a banner whose photo is not there yet is skipped. */
    fun pick(file: BannerFile?, context: BannerContext, memory: BannerMemory, images: Map<String, String> = emptyMap()): BannerChoice? {
        if (file == null || file.version != SUPPORTED_VERSION || file.killSwitch) return null
        val eligible = file.banners
            .filter { it.id.isNotBlank() && it.id !in memory.dismissed && it.id !in seenEnough(memory, context.epochDay) }
            .mapNotNull { choiceOf(it, context, images) }
            .filter { it.banner.priority >= URGENT_PRIORITY || !context.hasSeasonCard }
        if (eligible.isEmpty()) return null
        // The banner already on screen stays (no flicker between two of the same priority); otherwise the most important.
        val current = eligible.firstOrNull { it.banner.id == memory.lastShownId }
        val best = current ?: eligible.sortedWith(compareByDescending<BannerChoice> { it.banner.priority }.thenBy { it.banner.id }).first()
        val lastDay = memory.lastShownDay
        val waiting = best.banner.id != memory.lastShownId && lastDay != null && context.epochDay - lastDay in 0 until GAP_DAYS
        if (waiting && best.banner.priority < URGENT_PRIORITY) return null
        return best
    }

    /** The banners that have used up their days (today still counts for the one on screen today). */
    private fun seenEnough(memory: BannerMemory, today: Int): Set<String> =
        memory.shownDays.filter { (id, days) ->
            days >= MAX_SHOWN_DAYS && !(id == memory.lastShownId && memory.lastShownDay == today)
        }.keys

    /** [banner] as it would show in [context], or null when it is not for this person today. */
    internal fun choiceOf(banner: Banner, context: BannerContext, images: Map<String, String> = emptyMap()): BannerChoice? {
        if (context.platform.key !in banner.platforms && ALL_PLATFORMS !in banner.platforms) return null
        if (!inDates(banner, context.epochDay)) return null
        if (banner.season != null && banner.season !in context.seasons) return null
        if (!inVersions(banner, context)) return null
        if (!forAudience(banner.audience, context)) return null
        val imageUrl = imageUrlFor(banner, context.language)
        val imagePath = if (imageUrl == null) null else {
            if (!isAllowedImage(imageUrl)) return null
            images[imageUrl] ?: return null
        }
        val text = textFor(banner, context.language, photo = imagePath != null) ?: return null
        val link = banner.link.trim()
        val target = if (link.startsWith("https://", ignoreCase = true)) {
            if (!isAllowedWeb(link)) return null
            null
        } else {
            DeepLink.parse(link) ?: return null
        }
        if (target?.kind == DeepLinkKind.PAYWALL && (context.platform != BannerPlatform.IOS || context.hasPlus)) return null
        return BannerChoice(banner, text, link, target, imagePath)
    }

    /** The photo of [banner] for [language] (its own, then `en`, then the one for all), or null. */
    fun imageUrlFor(banner: Banner, language: String): String? =
        (banner.imageByLanguage?.get(language.lowercase()) ?: banner.imageByLanguage?.get("en") ?: banner.image)?.trim()?.takeIf { it.isNotEmpty() }

    /** Every photo [file] may show, in any language: what the app downloads and keeps. */
    fun imageUrls(file: BannerFile): Set<String> = file.banners.flatMap { banner ->
        listOfNotNull(banner.image) + banner.imageByLanguage?.values.orEmpty()
    }.map { it.trim() }.filter { it.isNotEmpty() && isAllowedImage(it) }.toSet()

    fun isAllowedImage(url: String): Boolean {
        if (!url.startsWith("https://", ignoreCase = true)) return false
        val host = hostOf(url) ?: return false
        return ALLOWED_IMAGE_HOSTS.any { host == it }
    }

    private fun inDates(banner: Banner, day: Int): Boolean {
        val start = banner.start?.let { epochDayOf(it) ?: return false }
        val end = banner.end?.let { epochDayOf(it) ?: return false }
        return (start == null || day >= start) && (end == null || day <= end)
    }

    private fun epochDayOf(text: String): Int? = runCatching { LocalDate.parse(text.trim()).toEpochDays() }.getOrNull()

    /**
     * The versions of [banner] for this platform: its own key, else `all`. No bound = every version. `minApp` / `maxApp` are a range
     * (both included); `appVersions` is a list of exact versions or masks (`2.0.*`). An app whose version cannot be read shows only
     * banners without any version bound.
     */
    private fun inVersions(banner: Banner, context: BannerContext): Boolean {
        fun <T> forPlatform(map: Map<String, T>?): T? = map?.get(context.platform.key) ?: map?.get(ALL_PLATFORMS)
        val min = forPlatform(banner.minApp)
        val max = forPlatform(banner.maxApp)
        val list = forPlatform(banner.appVersions)
        if (min == null && max == null && list == null) return true
        val app = parseVersion(context.appVersion) ?: return false
        if (min != null) { val v = parseVersion(min) ?: return false; if (compare(app, v) < 0) return false }
        if (max != null) { val v = parseVersion(max) ?: return false; if (compare(app, v) > 0) return false }
        if (list != null && list.none { versionMatches(app, it) }) return false
        return true
    }

    /** `2.0.3` matches `2.0.3` (and `2.0.3.0`); `2.0.*` matches every `2.0.x`; `*` matches everything. */
    internal fun versionMatches(app: List<Int>, pattern: String): Boolean {
        val text = pattern.trim()
        if (text == "*") return true
        if (text.endsWith(".*")) {
            val prefix = parseVersion(text.removeSuffix(".*")) ?: return false
            return app.size >= prefix.size && app.take(prefix.size) == prefix
        }
        val exact = parseVersion(text) ?: return false
        return compare(app, exact) == 0
    }

    /** `2.0.3` → [2, 0, 3]; a suffix after the numbers (`2.0.3-debug`) is ignored. */
    internal fun parseVersion(text: String): List<Int>? {
        val parts = text.trim().substringBefore('-').substringBefore(' ').split('.')
        val numbers = parts.map { it.toIntOrNull() ?: return null }
        return numbers.takeIf { it.isNotEmpty() }
    }

    private fun compare(a: List<Int>, b: List<Int>): Int {
        for (i in 0 until maxOf(a.size, b.size)) {
            val d = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
            if (d != 0) return d
        }
        return 0
    }

    private fun forAudience(audience: BannerAudience, context: BannerContext): Boolean {
        when (audience.plus) {
            BannerAudience.PLUS_ANY -> Unit
            BannerAudience.PLUS_WITHOUT -> if (context.hasPlus) return false
            BannerAudience.PLUS_WITH -> if (!context.hasPlus) return false
            else -> return false
        }
        val days = context.daysSinceInstall
        if (days != null && days < audience.minDaysSinceInstall) return false
        if (audience.notUsed.any { it in context.featuresSeen }) return false
        val languages = audience.languages
        if (languages != null && languages.none { it.equals(context.language, ignoreCase = true) }) return false
        return true
    }

    /** A banner without a photo needs a title and a button; a photo banner may have no words (the text is in the picture). */
    private fun textFor(banner: Banner, language: String, photo: Boolean): BannerText? {
        val text = banner.text[language.lowercase()] ?: banner.text["en"] ?: return if (photo) BannerText() else null
        return if (photo || (text.title.isNotBlank() && text.button.isNotBlank())) text else null
    }

    private fun hostOf(url: String): String? {
        val host = url.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore('#').lowercase()
        return host.takeIf { it.isNotEmpty() && '@' !in it && ':' !in it }
    }

    private fun isAllowedWeb(link: String): Boolean {
        val host = hostOf(link) ?: return false
        return ALLOWED_WEB_HOSTS.any { host == it || host.endsWith(".$it") }
    }
}
