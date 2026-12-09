package tj.app.quran_todo.banners

import kotlinx.datetime.LocalDate
import tj.app.quran_todo.season.Season
import tj.app.quran_todo.ui.features.FeatureId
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
)

/** What this device remembers about banners ([BannerState]). */
data class BannerMemory(
    /** A random number of this install, made once: the A/B bucket of every banner test ([BannerRules.bucket]). Never leaves the device. */
    val seed: Int = 0,
    /** Banner id → the A/B variant this install was in when the banner was first on screen: it stays, even if the weights change. */
    val variants: Map<String, String> = emptyMap(),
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
    /** The A/B variant ([Banner.variants]), or null when the banner has no test. */
    val variant: String? = null,
    /** The control arm of a test: the slot is taken (nothing else shows that day), but nothing is drawn. */
    val holdout: Boolean = false,
    /** The feature intro to show on a tap before [link] opens ([Banner.intro], a known key), or null. */
    val intro: FeatureId? = null,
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
 * The banners of the carousel today (PROMO_BANNERS_PLAN, owner 2026-12-03): every banner for this person today, the highest
 * [Banner.priority] first. A banner stays as long as the file keeps it and its dates hold: a tap does not hide it and there is no
 * cross (owner 2026-12-03); to take a banner away, remove it from the file or end its dates. Pure: no clock, no storage.
 */
object BannerRules {
    const val SUPPORTED_VERSION = 1
    const val DEFAULT_MIN_DAYS_SINCE_INSTALL = 3

    /** At most this many banners in the carousel. */
    const val MAX_BANNERS = 6

    /** The key of `minApp` / `maxApp` / `appVersions` that holds for every platform without its own key. */
    const val ALL_PLATFORMS = "all"

    /**
     * Photos come only from our own site (next to `banners.json`). The site moved to quranhifz.net on 2026-12-09; the file keeps
     * the old github.io addresses (they redirect) as long as versions that allow only that host are installed.
     */
    val ALLOWED_IMAGE_HOSTS = setOf("quranhifz.net", "azizconi.github.io")

    const val DEFAULT_IMAGE_RATIO = 2f

    /** A photo inside the app (`bundle:hifz_plus_ru`), never downloaded: its path comes from [BannerAppInfo.bundledImages]. */
    const val BUNDLE_PREFIX = "bundle:"

    /** A photo bigger than this is not downloaded (and its banner never shows). */
    const val MAX_IMAGE_BYTES = 1_500_000

    /** The only web hosts a banner may open; anything else is dropped. */
    val ALLOWED_WEB_HOSTS = setOf("quranenc.com", "quranhifz.net", "azizconi.github.io")

    /** [images]: photo url → its downloaded file ([BannerRepository.images]); a banner whose photo is not there yet is skipped. */
    /**
     * The banners for today, in carousel order (priority, then the order of the file), at most [MAX_BANNERS]; A/B control arms
     * ([BannerChoice.holdout]) are in the list too, the caller draws only the others.
     */
    fun pick(
        file: BannerFile?,
        context: BannerContext,
        memory: BannerMemory,
        images: Map<String, String> = emptyMap(),
        builtIn: List<Banner> = BuiltInBanners.keptBy(file),
    ): List<BannerChoice> {
        if (file?.killSwitch == true) return emptyList()
        // No file yet (first start, offline) or a file of a newer format: the built-in banners alone ([BuiltInBanners]).
        val own = if (file == null || file.version != SUPPORTED_VERSION) emptyList() else file.banners
        return (own + builtIn)
            .filter { it.id.isNotBlank() }
            .distinctBy { it.id }
            .mapNotNull { choiceOf(it, context, images, memory) }
            .sortedByDescending { it.banner.priority }
            .take(MAX_BANNERS)
    }

    /** [banner] as it would show in [context], or null when it is not for this person today. */
    internal fun choiceOf(
        base: Banner,
        context: BannerContext,
        images: Map<String, String> = emptyMap(),
        memory: BannerMemory = BannerMemory(),
    ): BannerChoice? {
        if (context.platform.key !in base.platforms && ALL_PLATFORMS !in base.platforms) return null
        if (!inDates(base, context.epochDay)) return null
        if (base.season != null && base.season !in context.seasons) return null
        if (!inVersions(base, context)) return null
        if (!forAudience(base.audience, context)) return null
        if (base.feature != null && base.feature in context.featuresSeen) return null
        val tested = !base.variants.isNullOrEmpty()
        val variant = if (tested) variantFor(base, memory) ?: return null else null
        if (variant?.holdout == true) return BannerChoice(base, BannerText(), "", null, variant = variant.id, holdout = true)
        val banner = if (variant == null) base else withVariant(base, variant)
        val imageUrl = imageUrlFor(banner, context.language)
        val imagePath = if (imageUrl == null) null else {
            if (!isAllowedImage(imageUrl) && !imageUrl.startsWith(BUNDLE_PREFIX)) return null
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
        val intro = banner.intro?.let(FeatureId::fromKey)
        return BannerChoice(banner, text, link, target, imagePath, variant = variant?.id, intro = intro)
    }

    /**
     * The A/B variant of [banner] for this install: the one it was already in (while that arm is in the file), else one by weight
     * from [BannerMemory.seed]. Null when no arm takes people (every weight 0): then the banner does not show.
     */
    internal fun variantFor(banner: Banner, memory: BannerMemory): BannerVariant? {
        val arms = banner.variants.orEmpty().filter { it.id.isNotBlank() }
        memory.variants[banner.id]?.let { kept -> arms.firstOrNull { it.id == kept }?.let { return it } }
        val open = arms.filter { it.weight > 0 }
        val total = open.sumOf { it.weight }
        if (total <= 0) return null
        var roll = bucket(memory.seed, banner.id, total)
        for (arm in open) {
            if (roll < arm.weight) return arm
            roll -= arm.weight
        }
        return open.last()
    }

    /** 0 until [size], the same for the same install and banner; the banner id salts it, so two tests split people apart. */
    internal fun bucket(seed: Int, bannerId: String, size: Int): Int {
        var hash = 0x811C9DC5.toInt()
        for (byte in "$seed:$bannerId".encodeToByteArray()) {
            hash = hash xor (byte.toInt() and 0xFF)
            hash *= 0x01000193
        }
        // A last mix so neighbouring seeds spread over every bucket.
        hash = hash xor (hash ushr 16)
        hash *= 0x45D9F3B
        hash = hash xor (hash ushr 16)
        return ((hash.toLong() and 0xFFFFFFFFL) % size).toInt()
    }

    /** The banner as its [variant] shows it: each field the variant sets wins. */
    private fun withVariant(banner: Banner, variant: BannerVariant): Banner {
        val ownPhoto = variant.image != null || variant.imageByLanguage != null
        return banner.copy(
            image = if (ownPhoto) variant.image else banner.image,
            imageByLanguage = if (ownPhoto) variant.imageByLanguage else banner.imageByLanguage,
            imageRatio = variant.imageRatio ?: banner.imageRatio,
            link = variant.link ?: banner.link,
            text = variant.text ?: banner.text,
        )
    }

    /** The photo of [banner] for [language] (its own, then `en`, then the one for all), or null. */
    fun imageUrlFor(banner: Banner, language: String): String? =
        (banner.imageByLanguage?.get(language.lowercase()) ?: banner.imageByLanguage?.get("en") ?: banner.image)?.trim()?.takeIf { it.isNotEmpty() }

    /**
     * The photos [file] may show: for [language] only what that language shows (its own photo, else `en`, else the one for all; every
     * A/B arm), or with null every photo in every language. The app downloads only its language's photos.
     */
    fun imageUrls(file: BannerFile, language: String? = null): Set<String> = file.banners.flatMap { banner ->
        if (language == null) {
            listOfNotNull(banner.image) + banner.imageByLanguage?.values.orEmpty() +
                banner.variants.orEmpty().flatMap { listOfNotNull(it.image) + it.imageByLanguage?.values.orEmpty() }
        } else {
            val arms = banner.variants.orEmpty().filter { !it.holdout }.map { withVariant(banner, it) }
            (listOf(banner) + arms).mapNotNull { imageUrlFor(it, language) }
        }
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
