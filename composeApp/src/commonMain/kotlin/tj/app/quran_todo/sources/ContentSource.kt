package tj.app.quran_todo.sources

/**
 * The one place the word timings and the word meanings are read from (task G). The caller names a path of API v4
 * ([timingsPath], [wordsPath]); this class sends it where the profile says: the public `api.quran.com` (Open profile, and a Debug build
 * of the licensed one without credentials), the Quran Foundation Content API (licensed, credentials), or nowhere (licensed release
 * build without credentials: the answer is null and the feature stays off).
 *
 * @param profile the profile in force at the moment of the call.
 * @param publicFetch a plain GET of an absolute URL, text or null.
 * @param foundation the client for [credentials], made once per credentials by the platform.
 */
class ContentSource(
    private val profile: () -> SourceProfile = { DataSources.profile },
    private val publicFetch: suspend (url: String) -> String?,
    private val foundation: (QuranFoundationCredentials) -> QuranFoundationClient,
    private val publicBase: String = PUBLIC_BASE,
) {
    private var cachedFor: QuranFoundationCredentials? = null
    private var cached: QuranFoundationClient? = null

    /** The text of [path] from the source of the profile, or null (no source, or the source failed). */
    suspend fun text(path: String): String? {
        val current = profile()
        return when (current.contentOrigin) {
            ContentOrigin.QuranComPublic -> publicFetch(publicBase + path)
            ContentOrigin.QuranFoundationApi -> client(current.quranFoundation ?: return null).getText(path)
            ContentOrigin.Unavailable -> null
        }
    }

    private fun client(credentials: QuranFoundationCredentials): QuranFoundationClient {
        val existing = cached
        if (existing != null && cachedFor === credentials) return existing
        return foundation(credentials).also {
            cached = it
            cachedFor = credentials
        }
    }

    companion object {
        const val PUBLIC_BASE = "https://api.quran.com/api/v4/"

        /** Word timings of the whole surah for a recitation: one request. */
        fun timingsPath(recitationId: Int, surah: Int): String = "recitations/$recitationId/by_chapter/$surah?fields=segments&per_page=300"

        /** One page (50 ayahs) of the words of a surah with the meaning and the transliteration of each. */
        fun wordsPath(surah: Int, page: Int): String = "verses/by_chapter/$surah?words=true&fields=verse_key&per_page=50&page=$page"
    }
}
