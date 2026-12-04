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
    /** Higher goes first in the carousel; equal ones keep the order of the file. */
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
    /**
     * The feature the banner promotes ([FeatureKeys]): someone who has already used it does not see the banner (owner 2026-12-03).
     * The same as listing it in [BannerAudience.notUsed]; null for news and offers.
     */
    val feature: String? = null,
    /**
     * The intro shown on a tap before the feature opens ([tj.app.quran_todo.ui.features.FeatureId] key, e.g. `memory_mode`): its
     * title, line and three steps, then «Начать» opens [link]. Shown once per feature: someone who has seen it goes straight in.
     * An unknown key is ignored.
     */
    val intro: String? = null,
    /** By interface language; `en` is the fallback. */
    val text: Map<String, BannerText> = emptyMap(),
    /**
     * An A/B test of this banner ([BannerVariant]): each install gets one variant for good (a random number of the device, never sent
     * anywhere, salted with the banner id), by [BannerVariant.weight]. Null or empty = no test. The analytics events carry the variant.
     */
    val variants: List<BannerVariant>? = null,
)

/**
 * One arm of a banner's A/B test. Every field left null takes the banner's own; so a test of two photos only sets [image]. A
 * [holdout] arm shows nothing (the control group: does the banner change what people do?), and its "would have shown" is logged.
 * To stop an arm, remove it (people in it move to the others); to end the test, remove [Banner.variants] or give the banner a new id.
 */
@Serializable
data class BannerVariant(
    /** Short and unique inside the banner (`a`, `b`, `glass`): the `banner_variant` of the analytics. */
    val id: String = "",
    /** Share of the installs; 0 takes no new people. */
    val weight: Int = 1,
    val holdout: Boolean = false,
    val image: String? = null,
    val imageByLanguage: Map<String, String>? = null,
    val imageRatio: Float? = null,
    val link: String? = null,
    val text: Map<String, BannerText>? = null,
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
