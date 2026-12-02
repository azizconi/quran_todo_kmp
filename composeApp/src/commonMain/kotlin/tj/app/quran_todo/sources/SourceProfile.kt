package tj.app.quran_todo.sources

import tj.app.quran_todo.common.audio.Reciter
import tj.app.quran_todo.data.translation.TranslationEdition

/**
 * Where the audio, the word timings, the word meanings, the tajweed colours and the downloadable translations come from, per platform
 * (task G of wave 2). One switch for all of them: [DataSources.profile].
 *
 * - **Open** (Android, which is free; the default, also in tests): the sources the app has always used (`cdn.islamic.network`,
 *   `api.quran.com`, `api.alquran.cloud`, quran.com translations).
 * - **Licensed** (iOS, which has a subscription): only sources whose terms allow a paid app. Audio from `verses.quran.com` with the
 *   credit "Quran Foundation"; word timings and word meanings from the Quran Foundation API; tajweed from `cpfair/quran-tajweed`
 *   (CC BY 4.0) bundled in the app; translations from QuranEnc only.
 *
 * What the Licensed profile does without the credentials of the Quran Foundation API (they are issued after the owner's letter is
 * answered): audio still plays, because `verses.quran.com` needs none; the word timings and the word meanings are not shown, except in
 * a Debug build ([debugFallback]), where `api.quran.com` stands in so that the feature can be developed.
 *
 * @property licensed the platform has a paid product.
 * @property debugFallback a Debug build: the Open sources are allowed where a licensed one is not available (no credentials, a reciter
 *   that the Quran Foundation does not host).
 * @property quranFoundation the credentials of the Quran Foundation API, or null.
 */
class SourceProfile(
    val licensed: Boolean,
    val debugFallback: Boolean = false,
    val quranFoundation: QuranFoundationCredentials? = null,
) {
    /** Credentials are there and complete. */
    val hasQuranFoundationCredentials: Boolean get() = quranFoundation?.isComplete == true

    /** Where the audio file of [reciter] comes from. */
    fun audioOrigin(reciter: Reciter): AudioOrigin = when {
        !licensed -> AudioOrigin.Legacy
        reciter.qfAudioPath != null -> AudioOrigin.QuranFoundation
        debugFallback -> AudioOrigin.Legacy
        else -> AudioOrigin.Unavailable
    }

    /** The reciter may be offered in the list and played. */
    fun reciterAvailable(reciter: Reciter): Boolean = audioOrigin(reciter) != AudioOrigin.Unavailable

    /** The text that names the source of the audio next to the player, or null where nothing is required. */
    fun audioCredit(reciter: Reciter): String? =
        if (audioOrigin(reciter) == AudioOrigin.QuranFoundation) QURAN_FOUNDATION_CREDIT else null

    /** Where the word timings and the word meanings (the content API) come from. */
    val contentOrigin: ContentOrigin
        get() = when {
            !licensed -> ContentOrigin.QuranComPublic
            hasQuranFoundationCredentials -> ContentOrigin.QuranFoundationApi
            debugFallback -> ContentOrigin.QuranComPublic
            else -> ContentOrigin.Unavailable
        }

    /** Where the tajweed colours come from. */
    val tajweedOrigin: TajweedOrigin get() = if (licensed) TajweedOrigin.CpfairBundled else TajweedOrigin.AlQuranCloudDownload

    /**
     * The edition may be offered on this platform. Both platforms show exactly the same translations (owner decision 2026-12-01: the
     * owner answers for the licences of the Tanzil and quran.com editions on iOS too; translations are free for everyone), so the
     * origin of the edition no longer matters.
     */
    @Suppress("UNUSED_PARAMETER")
    fun translationAllowed(edition: TranslationEdition): Boolean = true

    companion object {
        const val QURAN_FOUNDATION_CREDIT = "Quran Foundation"

        /** Android and tests. */
        val Open = SourceProfile(licensed = false)

        /**
         * The profile of the iOS app: [debug] is true in a Debug build; the credentials come from Info.plist, where an empty value or one
         * that Xcode did not substitute (`$(QF_CLIENT_ID)` when `Secrets.xcconfig` has no such key) means "none". [environment] `prelive`
         * selects the test environment of the Quran Foundation.
         */
        fun ios(debug: Boolean, clientId: String?, clientSecret: String?, environment: String? = null): SourceProfile =
            SourceProfile(
                licensed = true,
                debugFallback = debug,
                quranFoundation = QuranFoundationCredentials(
                    clientId = plistValue(clientId),
                    clientSecret = plistValue(clientSecret),
                    prelive = plistValue(environment).equals("prelive", ignoreCase = true),
                ).takeIf { it.isComplete },
            )

        internal fun plistValue(raw: String?): String = raw?.trim()?.takeUnless { it.startsWith("$(") }.orEmpty()
    }
}

enum class AudioOrigin { Legacy, QuranFoundation, Unavailable }

enum class ContentOrigin { QuranComPublic, QuranFoundationApi, Unavailable }

enum class TajweedOrigin { AlQuranCloudDownload, CpfairBundled }

/** The credentials of an app of the Quran Foundation (OAuth2 client credentials). [prelive] selects the test environment. */
class QuranFoundationCredentials(val clientId: String, val clientSecret: String, val prelive: Boolean = false) {
    val isComplete: Boolean get() = clientId.isNotEmpty() && clientSecret.isNotEmpty()

    override fun toString(): String = "QuranFoundationCredentials(clientId=$clientId, clientSecret=***)"
}

/** The profile in force. Android never changes it; iOS sets it once at start ([configure]). */
object DataSources {
    @kotlin.concurrent.Volatile
    var profile: SourceProfile = SourceProfile.Open
        private set

    fun configure(profile: SourceProfile) {
        this.profile = profile
    }
}
