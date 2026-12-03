package tj.app.quran_todo.banners

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import tj.app.quran_todo.season.Season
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
        hasSeasonCard: Boolean = false,
        day: Int = today,
    ) = BannerContext(day, platform, appVersion, language, hasPlus, daysSinceInstall, featuresSeen, seasons, hasSeasonCard)

    private val ru = mapOf("ru" to BannerText("Читайте по памяти", "Страница скрыта", "Попробовать"))
    private val en = mapOf("en" to BannerText("Recite from memory", "The page hides", "Try it"))

    private fun banner(id: String = "a", priority: Int = 0, link: String = "quranhifz://memorize", text: Map<String, BannerText> = ru + en, block: Banner.() -> Banner = { this }) =
        Banner(id = id, priority = priority, link = link, text = text).block()

    private fun file(vararg banners: Banner, killSwitch: Boolean = false) = BannerFile(version = 1, killSwitch = killSwitch, banners = banners.toList())

    private fun pick(file: BannerFile?, context: BannerContext = context(), memory: BannerMemory = BannerMemory(), images: Map<String, String> = emptyMap()) =
        BannerRules.pick(file, context, memory, images)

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
    fun oneBannerByPriorityAndTheCurrentOneStays() {
        val f = file(banner("low", priority = 1), banner("high", priority = 50))
        assertEquals("high", pick(f)?.banner?.id)
        assertEquals("low", pick(f, memory = BannerMemory(lastShownId = "low", lastShownDay = today - 1))?.banner?.id)
    }

    @Test
    fun dismissedAndUsedUpBannersDoNotComeBack() {
        val f = file(banner("a"))
        assertNull(pick(f, memory = BannerMemory(dismissed = setOf("a"))))
        assertNull(pick(f, memory = BannerMemory(shownDays = mapOf("a" to BannerRules.MAX_SHOWN_DAYS), lastShownId = "a", lastShownDay = today - 1)))
        // its fifth day is still today
        assertNotNull(pick(f, memory = BannerMemory(shownDays = mapOf("a" to BannerRules.MAX_SHOWN_DAYS), lastShownId = "a", lastShownDay = today)))
    }

    @Test
    fun aNewBannerWaitsAfterTheLastOneUnlessUrgent() {
        val memory = BannerMemory(dismissed = setOf("old"), lastShownId = "old", lastShownDay = today - 1)
        assertNull(pick(file(banner("new")), memory = memory))
        assertNotNull(pick(file(banner("new")), memory = memory.copy(lastShownDay = today - BannerRules.GAP_DAYS)))
        assertNotNull(pick(file(banner("news", priority = BannerRules.URGENT_PRIORITY)), memory = memory))
    }

    @Test
    fun aSeasonCardDayHasOnlyUrgentBanners() {
        assertNull(pick(file(banner()), context(hasSeasonCard = true)))
        assertNotNull(pick(file(banner(priority = BannerRules.URGENT_PRIORITY)), context(hasSeasonCard = true)))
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
    fun stateCountsEachDayOnceAndRemembersDismissals() {
        val store = MemoryKeyValueStore()
        val state = BannerState(store)
        state.markShown("a", today)
        state.markShown("a", today)
        state.markShown("a", today + 1)
        state.dismiss("b")
        val memory = BannerState(store).memory()
        assertEquals(2, memory.shownDays["a"])
        assertEquals("a", memory.lastShownId)
        assertEquals(today + 1, memory.lastShownDay)
        assertEquals(setOf("b"), memory.dismissed)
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
        repo.ensureImages()
        assertEquals(setOf(url), repo.imagesReady.value.keys)
        assertEquals(setOf(BannerImageNames.of(url)), images.files.keys)
        repo.ensureImages()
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
}
