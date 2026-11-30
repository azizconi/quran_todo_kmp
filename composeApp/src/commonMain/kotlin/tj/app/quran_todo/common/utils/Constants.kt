package tj.app.quran_todo.common.utils

object Constants {
    const val QURAN_API_BASE_URL = "https://api.alquran.cloud/v1/"
    const val QURAN_ENC_API_BASE_URL = "https://quranenc.com/api/v1/"
    const val QURAN_COM_API_BASE_URL = "https://api.quran.com/api/v4/"

    /**
     * Our mirror of the QuranEnc editions (GitHub Release `translations` of this repository, made by
     * `scripts/translations/build_mirror.py publish`). Until it is published, every request there fails and QuranEnc is used.
     */
    const val TRANSLATION_MIRROR_BASE_URL = "https://github.com/azizconi/quran_todo_kmp/releases/download/translations/"

    /**
     * quran.com translation "Muhammad Sodiq Muhammad Yusuf (Latin)" (slug `quran.uz.sodik`): the Latin-script
     * Uzbek translation. The `uz.sodik` edition of api.alquran.cloud is the same translation in Cyrillic.
     */
    const val QURAN_COM_UZBEK_LATIN_TRANSLATION_ID = 55
}
