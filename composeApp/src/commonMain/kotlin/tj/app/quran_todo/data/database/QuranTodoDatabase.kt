package tj.app.quran_todo.data.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import tj.app.quran_todo.data.database.dao.AyahNoteDao
import tj.app.quran_todo.data.database.dao.AyahReviewDao
import tj.app.quran_todo.data.database.dao.AyahTodoDao
import tj.app.quran_todo.data.database.dao.AyahTranslationDao
import tj.app.quran_todo.data.database.dao.ChapterNameCacheDao
import tj.app.quran_todo.data.database.dao.ChapterNameDao
import tj.app.quran_todo.data.database.dao.FocusSessionDao
import tj.app.quran_todo.data.database.dao.HifzDao
import tj.app.quran_todo.data.database.dao.ProgressRestoreDao
import tj.app.quran_todo.data.database.dao.QuranDao
import tj.app.quran_todo.data.database.dao.SurahTodoDao
import tj.app.quran_todo.data.database.entity.hifz.HifzMetaEntity
import tj.app.quran_todo.data.database.entity.hifz.HifzPassageEntity
import tj.app.quran_todo.data.database.entity.hifz.HifzPlanEntity
import tj.app.quran_todo.data.database.entity.hifz.PassageHardEntity
import tj.app.quran_todo.data.database.entity.hifz.ReviewLogEntity
import tj.app.quran_todo.data.database.entity.quran.AyahEntity
import tj.app.quran_todo.data.database.entity.quran.ChapterNameCacheEntity
import tj.app.quran_todo.data.database.entity.quran.ChapterNameEntity
import tj.app.quran_todo.data.database.entity.quran.EditionEntity
import tj.app.quran_todo.data.database.entity.quran.SurahEntity
import tj.app.quran_todo.data.database.entity.todo.AyahNoteEntity
import tj.app.quran_todo.data.database.entity.todo.AyahReviewEntity
import tj.app.quran_todo.data.database.entity.todo.AyahTodoEntity
import tj.app.quran_todo.data.database.entity.todo.FocusSessionEntity
import tj.app.quran_todo.data.database.entity.todo.SurahTodoEntity
import tj.app.quran_todo.data.database.entity.translation.AyahTranslationEntity
import tj.app.quran_todo.data.database.entity.translation.AyahTranslationNoteEntity

@Database(
    entities = [
        SurahTodoEntity::class,
        AyahTodoEntity::class,
        AyahNoteEntity::class,
        AyahReviewEntity::class,
        FocusSessionEntity::class,
        ChapterNameEntity::class,
        ChapterNameCacheEntity::class,
        AyahTranslationEntity::class,
        AyahTranslationNoteEntity::class,
        EditionEntity::class,
        SurahEntity::class,
        AyahEntity::class,
        HifzPlanEntity::class,
        HifzPassageEntity::class,
        PassageHardEntity::class,
        ReviewLogEntity::class,
        HifzMetaEntity::class,
    ],
    version = 12,
    exportSchema = true
)
@TypeConverters(SajdaConverter::class)
@ConstructedBy(QuranTodoDatabaseConstructor::class)
abstract class QuranTodoDatabase : RoomDatabase() {
    abstract fun getSurahTodoDao(): SurahTodoDao
    abstract fun getAyahTodoDao(): AyahTodoDao
    abstract fun getAyahNoteDao(): AyahNoteDao
    abstract fun getAyahReviewDao(): AyahReviewDao
    abstract fun getFocusSessionDao(): FocusSessionDao
    abstract fun getChapterNameDao(): ChapterNameDao
    abstract fun getChapterNameCacheDao(): ChapterNameCacheDao
    abstract fun getAyahTranslationDao(): AyahTranslationDao
    abstract fun getQuranDao(): QuranDao
    abstract fun getProgressRestoreDao(): ProgressRestoreDao
    abstract fun getHifzDao(): HifzDao
}

@Suppress("KotlinNoActualForExpect")
expect object QuranTodoDatabaseConstructor : RoomDatabaseConstructor<QuranTodoDatabase> {
    override fun initialize(): QuranTodoDatabase
}

/**
 * The one way both platforms build the database: bundled SQLite driver, all explicit migrations
 * ([AllMigrations]) and no destructive fallback.
 */
fun getRoomDatabase(
    builder: RoomDatabase.Builder<QuranTodoDatabase>
): QuranTodoDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addMigrations(*AllMigrations)
        .build()
