package tj.app.quran_todo.di

import org.koin.core.module.Module
import org.koin.dsl.module
import tj.app.quran_todo.common.utils.Constants
import tj.app.quran_todo.data.database.QuranTodoDatabase
import tj.app.quran_todo.data.remote.DataDebug
import tj.app.quran_todo.data.repository.AyahTodoRepositoryImpl
import tj.app.quran_todo.data.repository.QuranReferenceRepositoryImpl
import tj.app.quran_todo.data.repository.QuranRemoteRepositoryImpl
import tj.app.quran_todo.data.repository.QuranTodoRepositoryImpl
import tj.app.quran_todo.domain.repository.AyahTodoRepository
import tj.app.quran_todo.domain.repository.QuranReferenceRepository
import tj.app.quran_todo.domain.repository.QuranRemoteRepository
import tj.app.quran_todo.domain.repository.QuranTodoRepository
import tj.app.quran_todo.hifz.EpochDayTicker
import tj.app.quran_todo.hifz.HifzRepository
import tj.app.quran_todo.hifz.HifzRepositoryImpl
import tj.app.quran_todo.domain.use_case.AyahTodoDeleteByAyahUseCase
import tj.app.quran_todo.domain.use_case.AyahTodoDeleteBySurahUseCase
import tj.app.quran_todo.domain.use_case.AyahTodoGetAllUseCase
import tj.app.quran_todo.domain.use_case.AyahTodoGetBySurahUseCase
import tj.app.quran_todo.domain.use_case.AyahTodoGetBySurahOnceUseCase
import tj.app.quran_todo.domain.use_case.AyahTodoUpsertUseCase
import tj.app.quran_todo.data.translation.BundledTranslations
import tj.app.quran_todo.data.translation.TranslationChoice
import tj.app.quran_todo.data.translation.TranslationVersions
import tj.app.quran_todo.domain.use_case.GetAyahTranslationsUseCase
import tj.app.quran_todo.domain.use_case.GetChapterNamesUseCase
import tj.app.quran_todo.domain.use_case.GetCompleteQuranUseCase
import tj.app.quran_todo.domain.use_case.TodoDeleteSurahUseCase
import tj.app.quran_todo.domain.use_case.TodoDeleteSurahByNumberUseCase
import tj.app.quran_todo.domain.use_case.TodoGetSurahListUseCase
import tj.app.quran_todo.domain.use_case.TodoUpsertSurahUseCase

val commonModule = module {
    single { get<QuranTodoDatabase>().getSurahTodoDao() }
    single { get<QuranTodoDatabase>().getAyahTodoDao() }
    single { get<QuranTodoDatabase>().getAyahNoteDao() }
    single { get<QuranTodoDatabase>().getAyahReviewDao() }
    single { get<QuranTodoDatabase>().getFocusSessionDao() }
    single { get<QuranTodoDatabase>().getChapterNameDao() }
    single { get<QuranTodoDatabase>().getChapterNameCacheDao() }
    single { get<QuranTodoDatabase>().getAyahTranslationDao() }
    single { get<QuranTodoDatabase>().getQuranDao() }
    single { get<QuranTodoDatabase>().getProgressRestoreDao() }
    single { get<QuranTodoDatabase>().getHifzDao() }

    // The translations that ship inside the app (files/translations): one manifest and one cache of decoded editions per process.
    single<BundledTranslations> { BundledTranslations.shared }

    // Repositories
    single<QuranTodoRepository> { QuranTodoRepositoryImpl(get()) }
    // The Quran text is bundled with the app: no HTTP client needed.
    single<QuranRemoteRepository> { QuranRemoteRepositoryImpl(dao = get(), debug = getOrNull<DataDebug>() ?: DataDebug.Off) }
    single<AyahTodoRepository> { AyahTodoRepositoryImpl(get()) }
    single<QuranReferenceRepository> {
        QuranReferenceRepositoryImpl(
            client = get(),
            chapterNameDao = get(),
            chapterNameCacheDao = get(),
            ayahTranslationDao = get(),
            selection = TranslationChoice.selection,
            versions = TranslationVersions.shared,
            bundled = get(),
            debug = getOrNull<DataDebug>() ?: DataDebug.Off,
            mirrorBaseUrl = Constants.TRANSLATION_MIRROR_BASE_URL,
        )
    }

    // The passage-based memorization model (plan, lesson, review log). The only writer of its tables; the UI goes through it.
    single { EpochDayTicker() }
    single<HifzRepository> { HifzRepositoryImpl(db = get(), quran = get()) }

    // Use Cases
    single<TodoDeleteSurahUseCase> { TodoDeleteSurahUseCase(get()) }
    single<TodoDeleteSurahByNumberUseCase> { TodoDeleteSurahByNumberUseCase(get()) }
    single<TodoUpsertSurahUseCase> { TodoUpsertSurahUseCase(get()) }
    single<TodoGetSurahListUseCase> { TodoGetSurahListUseCase(get()) }
    single<GetCompleteQuranUseCase> { GetCompleteQuranUseCase(get()) }
    single<AyahTodoGetBySurahUseCase> { AyahTodoGetBySurahUseCase(get()) }
    single<AyahTodoGetBySurahOnceUseCase> { AyahTodoGetBySurahOnceUseCase(get()) }
    single<AyahTodoGetAllUseCase> { AyahTodoGetAllUseCase(get()) }
    single<AyahTodoUpsertUseCase> { AyahTodoUpsertUseCase(get()) }
    single<AyahTodoDeleteBySurahUseCase> { AyahTodoDeleteBySurahUseCase(get()) }
    single<AyahTodoDeleteByAyahUseCase> { AyahTodoDeleteByAyahUseCase(get()) }
    single<GetChapterNamesUseCase> { GetChapterNamesUseCase(get()) }
    single<GetAyahTranslationsUseCase> { GetAyahTranslationsUseCase(get()) }
}


expect val viewModelModule: Module
