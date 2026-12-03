package tj.app.quran_todo.banners

import kotlinx.serialization.Serializable

/**
 * `banners.json` on gh-pages (docs/redesign/PROMO_BANNERS_PLAN.md): the banners of features, offers and news on the home screen.
 * Every field the app does not know is ignored, every field it needs has a safe default, so an older app reads a newer file.
 */
@Serializable
data class BannerFile(
    val version: Int = 0,
    /** True switches every banner off at once. */
    val killSwitch: Boolean = false,
    val banners: List<Banner> = emptyList(),
)

@Serializable
data class Banner(
    /** Unique for good: "closed", the days shown and the analytics go by it. */
    val id: String = "",
    /** Higher goes first; [BannerRules.URGENT_PRIORITY] and up also shows on a day with a season card. */
    val priority: Int = 0,
    /** First and last local day (`2026-12-15`), both included; null is open. */
    val start: String? = null,
    val end: String? = null,
    /** A season key ([BannerSeasons]); when set, the banner shows only inside that season. */
    val season: String? = null,
    /** `ios`, `android`, or `all`. */
    val platforms: List<String> = listOf(BannerPlatform.IOS.key, BannerPlatform.ANDROID.key),
    /**
     * The lowest and highest app version (both included), by platform (`{"ios": "2.0.3"}`) or for all of them (`{"all": "2.0.3"}`);
     * a platform's own key wins over `all`. No key for a platform = no bound.
     */
    val minApp: Map<String, String>? = null,
    val maxApp: Map<String, String>? = null,
    /** Only these versions, by platform or `all`: exact (`2.0.3`) or a mask (`2.0.*`). Combined with the range when both are set. */
    val appVersions: Map<String, List<String>>? = null,
    val audience: BannerAudience = BannerAudience(),
    /** Key of an illustration built into the app, for a banner without a photo; the UI falls back to its default for a key it does not know. */
    val art: String? = null,
    /**
     * The photo of the banner (owner 2026-12-03: a banner is a photo): an `https://` file on [BannerRules.ALLOWED_IMAGE_HOSTS], one for
     * every language. [imageByLanguage] wins for its language (then its `en`). The app downloads it before the banner is shown, so a
     * banner never appears with an empty frame; a photo that cannot be downloaded keeps its banner hidden.
     */
    val image: String? = null,
    val imageByLanguage: Map<String, String>? = null,
    /** Width / height of the photo, so the frame has its size before the picture is drawn (default 2:1). */
    val imageRatio: Float = BannerRules.DEFAULT_IMAGE_RATIO,
    /** `quranhifz://…`, or `https://` on a host of [BannerRules.ALLOWED_WEB_HOSTS]. */
    val link: String = "",
    /** By interface language; `en` is the fallback. */
    val text: Map<String, BannerText> = emptyMap(),
)

@Serializable
data class BannerAudience(
    /** `any`, `without` (no Hifz+), `with`. */
    val plus: String = PLUS_ANY,
    /** No banners in the first days after install. */
    val minDaysSinceInstall: Int = BannerRules.DEFAULT_MIN_DAYS_SINCE_INSTALL,
    /** Feature keys ([FeatureKeys]): someone who opened any of them does not see the banner. */
    val notUsed: List<String> = emptyList(),
    /** Interface languages; null is every language. */
    val languages: List<String>? = null,
) {
    companion object {
        const val PLUS_ANY = "any"
        const val PLUS_WITHOUT = "without"
        const val PLUS_WITH = "with"
    }
}

/**
 * The words of a banner in one language. A banner without a photo needs [title] and [button]. A photo banner may have no words at
 * all (the text is in the picture): then [alt] (or [title]) is what a screen reader says, and the whole photo is the button.
 */
@Serializable
data class BannerText(
    val title: String = "",
    val body: String = "",
    val button: String = "",
    val alt: String = "",
)

enum class BannerPlatform(val key: String) {
    IOS("ios"),
    ANDROID("android"),
}
