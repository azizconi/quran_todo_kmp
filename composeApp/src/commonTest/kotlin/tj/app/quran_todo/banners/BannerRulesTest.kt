package tj.app.quran_todo.banners

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import tj.app.quran_todo.season.Season
import tj.app.quran_todo.ui.features.FeatureId
import tj.app.quran_todo.ui.navigation.DeepLink
import tj.app.quran_todo.ui.navigation.DeepLinkKind
import tj.app.quran_todo.ui.navigation.DeepLinkTarget
import tj.app.quran_todo.ui.platform.MemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BannerRulesTest {
    private val today = LocalDate.parse("2026-12-20").toEpochDays()

    private fun context(
        platform: BannerPlatform = BannerPlatform.IOS,
        appVersion: String = "2.0.3",
        language: String = "ru",
        hasPlus: Boolean = false,
        daysSinceInstall: Int? = 30,
        featuresSeen: Set<String> = emptySet(),
        seasons: Set<String> = emptySet(),
        day: Int = today,
    ) = BannerContext(day, platform, appVersion, language, hasPlus, daysSinceInstall, featuresSeen, seasons)

    private val ru = mapOf("ru" to BannerText("Читайте по памяти", "Страница скрыта", "Попробовать"))
    private val en = mapOf("en" to BannerText("Recite from memory", "The page hides", "Try it"))

    private fun banner(id: String = "a", priority: Int = 0, link: String = "quranhifz://memorize", text: Map<String, BannerText> = ru + en, block: Banner.() -> Banner = { this }) =
        Banner(id = id, priority = priority, link = link, text = text).block()

    private fun file(vararg banners: Banner, killSwitch: Boolean = false) = BannerFile(version = 1, killSwitch = killSwitch, banners = banners.toList())

    private fun pick(file: BannerFile?, context: BannerContext = context(), memory: BannerMemory = BannerMemory(), images: Map<String, String> = emptyMap()) =
        BannerRules.pick(file, context, memory, images).firstOrNull()

    @Test
    fun picksTheBannerWithTextAndTarget() {
        val choice = assertNotNull(pick(file(banner())))
        assertEquals("Читайте по памяти", choice.text.title)
        assertEquals(DeepLinkKind.MEMORIZE, choice.target?.kind)
    }

    @Test
    fun noFileWrongVersionOrKillSwitchShowsNothing() {
        assertNull(pick(null))
        assertNull(pick(BannerFile(version = 2, banners = listOf(banner()))))
        assertNull(pick(file(banner(), killSwitch = true)))
    }

    @Test
    fun languageFallsBackToEnglishThenNothing() {
        assertEquals("Recite from memory", pick(file(banner()), context(language = "tg"))?.text?.title)
        assertNull(pick(file(banner(text = ru)), context(language = "tg")))
        // a text without a button is not shown
        assertNull(pick(file(banner(text = mapOf("ru" to BannerText("Заголовок", "", ""))))))
    }

    @Test
    fun datesAreInclusiveAndBrokenDatesDropTheBanner() {
        assertNotNull(pick(file(banner { copy(start = "2026-12-20", end = "2026-12-20") })))
        assertNull(pick(file(banner { copy(start = "2026-12-21") })))
        assertNull(pick(file(banner { copy(end = "2026-12-19") })))
        assertNull(pick(file(banner { copy(start = "20.12.2026") })))
    }

    @Test
    fun seasonPlatformAndVersion() {
        assertNull(pick(file(banner { copy(season = BannerSeasons.RAMADAN) })))
        assertNotNull(pick(file(banner { copy(season = BannerSeasons.RAMADAN) }), context(seasons = setOf(BannerSeasons.RAMADAN))))
        assertNull(pick(file(banner { copy(platforms = listOf("android")) })))
        assertNotNull(pick(file(banner { copy(platforms = listOf("all")) }), context(platform = BannerPlatform.ANDROID)))
        assertNull(pick(file(banner { copy(minApp = mapOf("ios" to "2.0.4")) })))
        assertNotNull(pick(file(banner { copy(minApp = mapOf("ios" to "2.0.3"), maxApp = mapOf("ios" to "2.1")) })))
        assertNull(pick(file(banner { copy(maxApp = mapOf("ios" to "2.0.2")) })))
        // a bound for the other platform does not apply
        assertNotNull(pick(file(banner { copy(minApp = mapOf("android" to "9.0")) })))
        assertEquals(listOf(2, 0, 3), BannerRules.parseVersion("2.0.3-debug"))
        assertNull(BannerRules.parseVersion("abc"))
    }

    @Test
    fun versionListsMasksAndAllPlatforms() {
        fun shows(appVersion: String, platform: BannerPlatform = BannerPlatform.IOS, block: Banner.() -> Banner) =
            pick(file(banner(block = block)), context(appVersion = appVersion, platform = platform)) != null
        // exact versions and masks
        assertTrue(shows("2.0.3") { copy(appVersions = mapOf("ios" to listOf("2.0.1", "2.0.3"))) })
        assertFalse(shows("2.0.2") { copy(appVersions = mapOf("ios" to listOf("2.0.1", "2.0.3"))) })
        assertTrue(shows("2.0.7") { copy(appVersions = mapOf("ios" to listOf("2.0.*"))) })
        assertFalse(shows("2.1.0") { copy(appVersions = mapOf("ios" to listOf("2.0.*"))) })
        assertTrue(shows("2.0") { copy(appVersions = mapOf("ios" to listOf("2.0.0"))) })
        // "all" holds for every platform; a platform's own key wins
        assertFalse(shows("2.0.1", BannerPlatform.ANDROID) { copy(minApp = mapOf("all" to "2.0.2")) })
        assertTrue(shows("2.0.1", BannerPlatform.ANDROID) { copy(minApp = mapOf("all" to "2.0.2", "android" to "2.0.0")) })
        // a range and a list together
        assertFalse(shows("2.0.9") { copy(minApp = mapOf("all" to "2.0.0"), maxApp = mapOf("all" to "2.0.5"), appVersions = mapOf("all" to listOf("2.0.*"))) })
        // an unreadable app version: only banners without a bound
        assertTrue(shows("dev") { this })
        assertFalse(shows("dev") { copy(minApp = mapOf("all" to "1.0")) })
    }

    @Test
    fun audience() {
        fun with(audience: BannerAudience) = file(banner { copy(audience = audience) })
        assertNull(pick(with(BannerAudience(plus = "without")), context(hasPlus = true)))
        assertNull(pick(with(BannerAudience(plus = "with"))))
        assertNull(pick(with(BannerAudience(plus = "everyone"))))
        assertNull(pick(with(BannerAudience()), context(daysSinceInstall = 2)))
        assertNotNull(pick(with(BannerAudience()), context(daysSinceInstall = null)))
        assertNull(pick(with(BannerAudience(notUsed = listOf(FeatureKeys.MEMORY_MODE))), context(featuresSeen = setOf(FeatureKeys.MEMORY_MODE))))
        assertNull(pick(with(BannerAudience(languages = listOf("en")))))
        assertNotNull(pick(with(BannerAudience(languages = listOf("RU")))))
    }

    @Test
    fun linksMustBeOursOrAllowedHosts() {
        assertNull(pick(file(banner(link = "quranhifz://nowhere"))))
        assertNull(pick(file(banner(link = "quranhifz://reader/115"))))
        assertNull(pick(file(banner(link = "http://quranenc.com/"))))
        assertNull(pick(file(banner(link = "https://evil.example/quranenc.com"))))
        assertNull(pick(file(banner(link = "https://quranenc.com@evil.example/"))))
        val web = assertNotNull(pick(file(banner(link = "https://quranenc.com/en/browse/russian_kuliev"))))
        assertNull(web.target)
    }

    @Test
    fun paywallOnlyOnIosWithoutPlus() {
        val paywall = file(banner(link = "quranhifz://paywall?offer=ramadan"))
        assertEquals(DeepLinkKind.PAYWALL, pick(paywall)?.target?.kind)
        assertNull(pick(paywall, context(platform = BannerPlatform.ANDROID)))
        assertNull(pick(paywall, context(hasPlus = true)))
    }

    @Test
    fun theCarouselHasEveryBannerByPriority() {
        val f = file(banner("low", priority = 1), banner("high", priority = 50), banner("mid", priority = 1), banner("high", priority = 9))
        // priority first, then the order of the file; a repeated id counts once
        assertEquals(listOf("high", "low", "mid"), BannerRules.pick(f, context(), BannerMemory()).map { it.banner.id })
        val many = file(*Array(10) { banner("b$it") })
        assertEquals(BannerRules.MAX_BANNERS, BannerRules.pick(many, context(), BannerMemory()).size)
    }

    @Test
    fun aBannerStaysWhileItsDatesHold() {
        val f = file(banner("a"), banner("b"))
        // no limit of days: the banner is there a year later while its dates hold
        assertEquals(listOf("a", "b"), BannerRules.pick(f, context(day = today + 365), BannerMemory()).map { it.banner.id })
    }

    @Test
    fun seasonKeys() {
        assertEquals(
            setOf(BannerSeasons.RAMADAN, BannerSeasons.LAST_TEN, BannerSeasons.FRIDAY),
            BannerSeasons.keys(listOf(Season.Ramadan(22), Season.LastTenNights(22), Season.Friday, Season.Night)),
        )
        assertEquals(setOf(BannerSeasons.RAMADAN_SOON), BannerSeasons.keys(listOf(Season.Shaaban(7))))
    }

    @Test
    fun paywallLinkRoundTripsAndLandsOnTheHomeTab() {
        assertEquals(DeepLinkKind.PAYWALL, DeepLink.parse("quranhifz://paywall")?.kind)
        assertEquals(DeepLinkTarget(DeepLinkKind.PAYWALL), DeepLink.parse(DeepLink.build(DeepLinkTarget(DeepLinkKind.PAYWALL))))
    }

    @Test
    fun stateCountsEachDayOncePerBanner() {
        val store = MemoryKeyValueStore()
        val state = BannerState(store)
        assertTrue(state.markShown("a", today))
        assertFalse(state.markShown("a", today))
        // every banner of the carousel counts on its own
        assertTrue(state.markShown("b", today))
        assertTrue(BannerState(store).markShown("a", today + 1))
        assertFalse(BannerState(store).markShown("a", today + 1))
    }

    @Test
    fun featuresSeenPersists() {
        val store = MemoryKeyValueStore()
        FeaturesSeen(store).apply { mark(FeatureKeys.TARAWIH); mark(FeatureKeys.TARAWIH); mark(FeatureKeys.KHATM) }
        assertEquals(setOf(FeatureKeys.TARAWIH, FeatureKeys.KHATM), FeaturesSeen(store).all())
    }

    @Test
    fun featureMarksComeFromScreensAndEvents() {
        val seen = FeaturesSeen(MemoryKeyValueStore())
        FeatureMarks.attach(seen)
        FeatureMarks.screen("tarawih")
        FeatureMarks.screen("ramadan_nights")
        FeatureMarks.event("memory_saved")
        FeatureMarks.screen("settings")
        assertEquals(setOf(FeatureKeys.TARAWIH, FeatureKeys.RAMADAN, FeatureKeys.MEMORY_MODE), seen.all())
    }

    @Test
    fun firstDayIsWrittenOnce() {
        val store = MemoryKeyValueStore()
        assertEquals(today, BannerState(store).firstDay(today))
        assertEquals(today, BannerState(store).firstDay(today + 5))
    }

    @Test
    fun photoBannersShowOnlyOnceThePhotoIsHere() {
        val url = "https://azizconi.github.io/quran_todo_kmp/banners/ramadan.jpg"
        val photo = file(banner(text = emptyMap()) { copy(image = url) })
        // not downloaded yet: hidden
        assertNull(pick(photo))
        val choice = assertNotNull(pick(photo, images = mapOf(url to "/files/a.jpg")))
        assertEquals("/files/a.jpg", choice.imagePath)
        assertTrue(choice.hasPhoto)
        // a photo from another host never shows
        assertNull(pick(file(banner { copy(image = "https://evil.example/a.jpg") }), images = mapOf("https://evil.example/a.jpg" to "/x")))
        // the photo of the language wins, then en, then the one for all
        val byLanguage = banner { copy(image = url, imageByLanguage = mapOf("ru" to "$url?ru", "en" to "$url?en")) }
        assertEquals("$url?ru", BannerRules.imageUrlFor(byLanguage, "ru"))
        assertEquals("$url?en", BannerRules.imageUrlFor(byLanguage, "tg"))
        assertEquals(setOf(url, "$url?ru", "$url?en"), BannerRules.imageUrls(file(byLanguage)))
        // a device downloads only its own language (then en, then the one for all)
        assertEquals(setOf("$url?ru"), BannerRules.imageUrls(file(byLanguage), "ru"))
        assertEquals(setOf("$url?en"), BannerRules.imageUrls(file(byLanguage), "tg"))
        // alt is what a screen reader says
        val alt = assertNotNull(pick(file(banner(text = mapOf("ru" to BannerText(alt = "Рамадан"))) { copy(image = url) }), images = mapOf(url to "/f")))
        assertEquals("Рамадан", alt.label)
    }

    @Test
    fun repositoryDownloadsPhotosAndDropsOldOnes() = runTest {
        val url = "https://azizconi.github.io/quran_todo_kmp/banners/a.jpg"
        val json = """{"version":1,"banners":[{"id":"a","image":"$url","link":"quranhifz://memorize"}]}"""
        val images = MemoryBannerImageStore().apply { save("old.jpg", byteArrayOf(1)) }
        var requests = 0
        val client = HttpClient(MockEngine { request ->
            if (request.url.toString() == url) {
                requests++
                respond(byteArrayOf(1, 2, 3), HttpStatusCode.OK, io.ktor.http.headersOf("Content-Type", "image/jpeg"))
            } else {
                respond(json, HttpStatusCode.OK)
            }
        })
        val repo = BannerRepository(client, MemoryKeyValueStore(), nowMillis = { 1_000_000_000L }, images = images)
        assertTrue(repo.refresh())
        assertTrue(repo.imagesReady.value.isEmpty())
        repo.ensureImages("ru")
        assertEquals(setOf(url), repo.imagesReady.value.keys)
        assertEquals(setOf(BannerImageNames.of(url)), images.files.keys)
        repo.ensureImages("ru")
        assertEquals(1, requests)
    }

    @Test
    fun repositoryKeepsTheLastGoodFile() = runTest {
        val good = """{"version":1,"banners":[{"id":"a","link":"quranhifz://memorize","text":{"en":{"title":"T","button":"B"}},"futureField":1}]}"""
        var body = good
        var status = HttpStatusCode.OK
        val store = MemoryKeyValueStore()
        val repo = BannerRepository(HttpClient(MockEngine { respond(body, status) }), store, nowMillis = { 1_000_000_000L })
        assertTrue(repo.isDue())
        assertTrue(repo.refresh())
        assertEquals("a", repo.file()?.banners?.single()?.id)
        assertFalse(repo.isDue())
        // a broken file, another version or an error keeps the good one
        body = "{not json"
        assertFalse(repo.refresh())
        body = """{"version":2,"banners":[]}"""
        assertFalse(repo.refresh())
        status = HttpStatusCode.NotFound
        assertFalse(repo.refresh())
        val reopened = BannerRepository(HttpClient(MockEngine { respond("", HttpStatusCode.NotFound) }), store, nowMillis = { 1_000_000_000L })
        assertEquals("a", reopened.file()?.banners?.single()?.id)
    }

    private fun abBanner(vararg arms: BannerVariant) = banner { copy(variants = arms.toList()) }

    @Test
    fun variantsSplitInstallsByWeightAndStayPerInstall() {
        val test = file(abBanner(BannerVariant("a", weight = 1), BannerVariant("b", weight = 3)))
        val counts = (1..4000).groupingBy { seed -> pick(test, memory = BannerMemory(seed = seed * 7919))!!.variant }.eachCount()
        val b = counts["b"] ?: 0
        assertTrue(b in 2800..3200, "b got $b of 4000")
        repeat(5) { assertEquals(pick(test, memory = BannerMemory(seed = 42))!!.variant, pick(test, memory = BannerMemory(seed = 42))!!.variant) }
        // Two tests split people apart: the banner id salts the bucket.
        val other = (0 until 200).count { BannerRules.bucket(it, "x", 2) != BannerRules.bucket(it, "y", 2) }
        assertTrue(other in 60..140, "salted buckets differ $other of 200")
    }

    @Test
    fun aVariantOverridesOnlyItsOwnFields() {
        val other = mapOf("ru" to BannerText("Другой", "", "Открыть"))
        val test = file(abBanner(BannerVariant("b", text = other, link = "quranhifz://tarawih")))
        val choice = assertNotNull(pick(test))
        assertEquals("b", choice.variant)
        assertEquals("Другой", choice.text.title)
        assertEquals("quranhifz://tarawih", choice.link)
        assertEquals("a", choice.banner.id)
        assertNull(assertNotNull(pick(file(banner()))).variant)
    }

    @Test
    fun keptVariantWinsAndZeroWeightTakesNoNewPeople() {
        val test = file(abBanner(BannerVariant("a", weight = 0), BannerVariant("b", weight = 1)))
        repeat(50) { assertEquals("b", pick(test, memory = BannerMemory(seed = it))!!.variant) }
        assertEquals("a", pick(test, memory = BannerMemory(variants = mapOf("a" to "a")))!!.variant)
        // A removed arm: its people move to the others. No open arm at all: no banner.
        assertEquals("b", pick(test, memory = BannerMemory(variants = mapOf("a" to "gone")))!!.variant)
        assertNull(pick(file(abBanner(BannerVariant("a", weight = 0)))))
    }

    @Test
    fun holdoutTakesTheSlotWithoutLinkOrPhoto() {
        val test = file(abBanner(BannerVariant("control", holdout = true)), banner("z", priority = -1))
        val choice = assertNotNull(pick(test))
        assertTrue(choice.holdout)
        assertEquals("control", choice.variant)
        assertEquals("a", choice.banner.id)
    }

    @Test
    fun variantPhotosAreDownloadedAndShownPerArm() {
        val url = "https://azizconi.github.io/quran_todo_kmp/banners/b.png"
        val test = file(abBanner(BannerVariant("a"), BannerVariant("b", image = url)))
        assertEquals(setOf(url), BannerRules.imageUrls(test))
        val inB = BannerMemory(variants = mapOf("a" to "b"))
        assertNull(pick(test, memory = inB))
        assertEquals("/p/b.png", pick(test, memory = inB, images = mapOf(url to "/p/b.png"))!!.imagePath)
    }

    @Test
    fun stateKeepsTheSeedAndTheFirstVariant() {
        val store = MemoryKeyValueStore()
        val seed = BannerState(store).memory().seed
        assertEquals(seed, BannerState(store).memory().seed)
        val state = BannerState(store)
        state.markShown("a", today, "b")
        state.markShown("a", today + 1, "b")
        assertEquals(mapOf("a" to "b"), BannerState(store).memory().variants)
    }

    @Test
    fun aFeatureBannerHidesForPeopleWhoUseIt() {
        val f = file(banner { copy(feature = FeatureKeys.MEMORY_MODE) })
        assertNotNull(pick(f))
        assertNull(pick(f, context(featuresSeen = setOf(FeatureKeys.MEMORY_MODE))))
        // new marks: a finished lesson, a shared report
        val seen = FeaturesSeen(MemoryKeyValueStore())
        FeatureMarks.attach(seen)
        FeatureMarks.event("lesson_completed")
        FeatureMarks.event("report_shared")
        assertEquals(setOf(FeatureKeys.LESSON, FeatureKeys.REPORT), seen.all())
    }

    @Test
    fun theIntroIsAKnownFeature() {
        assertEquals(FeatureId.MEMORY_MODE, pick(file(banner { copy(intro = "memory_mode") }))?.intro)
        assertNull(pick(file(banner { copy(intro = "nothing") }))?.intro)
        assertNull(pick(file(banner()))?.intro)
    }

    // -- The built-in Hifz+ banner (owner 2026-12-03: always on sale) ------------------------------------------------------------

    private val bundled = BuiltInBanners.HIFZ_PLUS_LANGUAGES.associate { "bundle:hifz_plus_$it" to "/app/hifz_plus_$it.jpg" }

    private fun ids(file: BannerFile?, context: BannerContext = context()) = BannerRules.pick(file, context, BannerMemory(), bundled).map { it.banner.id }

    @Test
    fun hifzPlusIsThereWithoutAnyFileForIosWithoutPlus() {
        val choice = BannerRules.pick(null, context(), BannerMemory(), bundled).single()
        assertEquals(BuiltInBanners.HIFZ_PLUS_ID, choice.banner.id)
        assertEquals(DeepLinkKind.PAYWALL, choice.target?.kind)
        assertEquals("/app/hifz_plus_ru.jpg", choice.imagePath)
        assertTrue(choice.label.startsWith("Hifz+"))
        // A newer file format the app cannot read still leaves it.
        assertEquals(listOf("hifz_plus"), ids(BannerFile(version = 2, banners = listOf(banner()))))
    }

    @Test
    fun hifzPlusNeverForPlusOrAndroidOrWithoutItsPhoto() {
        assertEquals(emptyList(), ids(null, context(hasPlus = true)))
        assertEquals(emptyList(), ids(null, context(platform = BannerPlatform.ANDROID)))
        assertEquals(emptyList(), BannerRules.pick(null, context(), BannerMemory()).map { it.banner.id })
    }

    @Test
    fun hifzPlusGoesFirstButAfterASeason() {
        assertEquals(listOf("hifz_plus", "a"), ids(file(banner(priority = 90))))
        assertEquals(listOf("ramadan", "hifz_plus"), ids(file(banner(id = "ramadan", priority = 100))))
    }

    @Test
    fun theFileTakesItsPlaceOrHidesIt() {
        val offer = banner(id = "plus_offer", link = "quranhifz://paywall")
        assertEquals(listOf("plus_offer"), ids(file(offer)))
        val tested = banner(id = "t") { copy(variants = listOf(BannerVariant(id = "b", link = "quranhifz://paywall"))) }
        assertFalse("hifz_plus" in ids(file(tested)))
        val same = banner(id = "hifz_plus", priority = 1)
        assertEquals(listOf("hifz_plus"), ids(file(same)))
        assertEquals(1, BannerRules.pick(file(same), context(), BannerMemory(), bundled).single().banner.priority)
        assertEquals(emptyList(), ids(file(banner(), killSwitch = true)))
    }

    @Test
    fun bundledPhotosAreNeverDownloaded() {
        val f = file(BuiltInBanners.HIFZ_PLUS.copy(id = "copy"))
        assertEquals(emptySet(), BannerRules.imageUrls(f, "ru"))
    }

    @Test
    fun photosComeFromTheNewAndTheOldSiteAddress() {
        assertTrue(BannerRules.isAllowedImage("https://quranhifz.net/banners/a.jpg"))
        assertTrue(BannerRules.isAllowedImage("https://azizconi.github.io/quran_todo_kmp/banners/a.jpg"))
        assertFalse(BannerRules.isAllowedImage("http://quranhifz.net/banners/a.jpg"))
        assertFalse(BannerRules.isAllowedImage("https://quranhifz.net.evil.com/a.jpg"))
    }
}
