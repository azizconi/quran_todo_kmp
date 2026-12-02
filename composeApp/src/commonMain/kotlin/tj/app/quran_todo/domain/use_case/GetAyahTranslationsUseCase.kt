package tj.app.quran_todo.domain.use_case

import tj.app.quran_todo.common.i18n.AppLanguage
import tj.app.quran_todo.domain.repository.QuranReferenceRepository

class GetAyahTranslationsUseCase(private val repository: QuranReferenceRepository) {
    suspend operator fun invoke(
        surahNumber: Int,
        language: AppLanguage,
        expectedCount: Int,
        force: Boolean = false,
    ) = repository.getAyahTranslations(surahNumber, language, expectedCount, force)

    /** The footnotes (task F4b) of the same surah and edition, by global ayah number; call it after [invoke]. */
    suspend fun footnotes(surahNumber: Int, language: AppLanguage, expectedCount: Int): Map<Int, String> =
        repository.getAyahFootnotes(surahNumber, language, expectedCount)
}
