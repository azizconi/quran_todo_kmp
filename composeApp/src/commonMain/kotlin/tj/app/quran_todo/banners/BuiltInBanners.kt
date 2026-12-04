package tj.app.quran_todo.banners

/**
 * Banners that live in the app, not in `banners.json` (owner 2026-12-03: one permanent Hifz+ banner, so the subscription is always on
 * sale). They need no network and no dates: they show from the first start. The file still rules them: a banner of the file with the
 * same id, or any banner of the file that opens the paywall, takes the place of [HIFZ_PLUS] (an offer, an A/B test); `killSwitch` hides
 * them too. Their photos are in the app ([BannerRules.BUNDLE_PREFIX]); the platform gives their paths ([BannerAppInfo.bundledImages]).
 */
object BuiltInBanners {
    const val HIFZ_PLUS_ID = "hifz_plus"

    /** Languages of the photos in the app: `iosApp/iosApp/Banners/hifz_plus_<lang>.jpg`. */
    val HIFZ_PLUS_LANGUAGES = listOf("ru", "en", "tg", "uz", "tr")

    /**
     * Hifz+ for people without it, on iOS (the only platform with the paywall; [BannerRules] drops it elsewhere). First in the carousel
     * except a season banner of priority 100 and more (Ramadan): those are for a few days, this one is always there.
     */
    val HIFZ_PLUS = Banner(
        id = HIFZ_PLUS_ID,
        priority = 99,
        platforms = listOf(BannerPlatform.IOS.key),
        audience = BannerAudience(plus = BannerAudience.PLUS_WITHOUT, minDaysSinceInstall = 0),
        imageByLanguage = HIFZ_PLUS_LANGUAGES.associateWith { "${BannerRules.BUNDLE_PREFIX}hifz_plus_$it" },
        link = "quranhifz://paywall",
        text = mapOf(
            "ru" to BannerText(alt = "Hifz+. Получите больше от хифза: приложение слушает и отмечает ошибки."),
            "en" to BannerText(alt = "Hifz+. Get more from your hifz: the app listens and marks mistakes."),
            "tg" to BannerText(alt = "Hifz+. Аз ҳифз бештар гиред: барнома гӯш медиҳад ва хатоҳоро қайд мекунад."),
            "uz" to BannerText(alt = "Hifz+. Hifzdan ko‘proq oling: ilova tinglaydi va xatolarni belgilaydi."),
            "tr" to BannerText(alt = "Hifz+. Hıfzınızdan daha fazlasını alın: uygulama dinler, hataları işaretler."),
        ),
    )

    val all: List<Banner> = listOf(HIFZ_PLUS)

    /** The built-in banners [file] leaves in place: not the ones it replaces (same id, or its own paywall banner for [HIFZ_PLUS]). */
    fun keptBy(file: BannerFile?): List<Banner> {
        val own = file?.banners.orEmpty()
        val ids = own.map { it.id }.toSet()
        val sellsPlus = own.any { banner ->
            (listOf(banner.link) + banner.variants.orEmpty().mapNotNull { it.link }).any { it.trim().startsWith("quranhifz://paywall") }
        }
        return all.filter { it.id !in ids && !(it.id == HIFZ_PLUS_ID && sellsPlus) }
    }
}
