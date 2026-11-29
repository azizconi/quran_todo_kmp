package tj.app.quran_todo.ui.about

import tj.app.quran_todo.common.audio.Reciters
import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.sources.DataSources
import tj.app.quran_todo.sources.SourceProfile

/**
 * The "Sources" list for a platform (task G): [SourceGroups] as is for the Open profile (Android), and for the licensed one (iOS) the
 * same list with the entries of the sources that were replaced: tajweed (cpfair/quran-tajweed, CC BY 4.0), the translations (QuranEnc
 * only), the audio and the word timings and meanings (Quran Foundation). Everything else is untouched.
 */
fun sourceGroupsFor(profile: SourceProfile = DataSources.profile): List<SourceGroup> {
    if (!profile.licensed) return SourceGroups
    return SourceGroups.map { group ->
        when (group.id) {
            SourceGroupId.QuranText -> group.copy(
                items = group.items.map {
                    when {
                        isTajweed(it) -> CpfairTajweedItem
                        // The text ships inside the app: say so, not where an older version fetched it from.
                        it.url == "https://tanzil.net" -> it.copy(provider = "Tanzil.net · tanzil.net · bundled with the app, unchanged")
                        else -> it
                    }
                },
            )
            SourceGroupId.Translations -> group.copy(
                items = group.items.filter(::isAllowedTranslationItem).map { if (it.title.startsWith("Word meanings")) QuranFoundationWordsItem else it },
            )
            SourceGroupId.Audio -> SourceGroup(SourceGroupId.Audio, quranFoundationAudio(profile))
            else -> group
        }
    }
}

private fun isTajweed(item: SourceItem) = "quran-tajweed" in item.title

/** Keeps the editions of QuranEnc and the other items that do not come from Tanzil's translations (alquran.cloud) or the translations of quran.com. */
private fun isAllowedTranslationItem(item: SourceItem): Boolean {
    val provider = item.provider.orEmpty()
    return !provider.contains("alquran.cloud") && !provider.contains("translation ")
}

internal val CpfairTajweedItem = SourceItem(
    title = "Tajweed rules (quran-tajweed), mapped onto the Tanzil text",
    author = "cpfair",
    provider = "github.com/cpfair/quran-tajweed",
    url = "https://github.com/cpfair/quran-tajweed",
    license = "CC BY 4.0",
    plain = SourcePlain.TajweedMarkup,
)

internal val QuranFoundationWordsItem = SourceItem(
    title = "Word meanings (in English)",
    author = "Quran Foundation",
    provider = "Quran Foundation · apis.quran.foundation",
    url = "https://quran.foundation",
)

private fun quranFoundationAudio(profile: SourceProfile): List<SourceItem> =
    Reciters.catalog.filter { profile.audioOrigin(it) == tj.app.quran_todo.sources.AudioOrigin.QuranFoundation }.map { reciter ->
        SourceItem(
            title = reciter.name(AppLanguage.EN),
            provider = "Quran Foundation · verses.quran.com",
            url = "https://quran.foundation",
            note = SourceNote.ReciterRights,
        )
    } + SourceItem(
        title = "Word timings of the recitations",
        author = "Quran Foundation",
        provider = "Quran Foundation · apis.quran.foundation",
        url = "https://quran.foundation",
    )
