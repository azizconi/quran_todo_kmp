package tj.app.quran_todo.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import tj.app.quran_todo.data.database.entity.quran.AyahEntity
import tj.app.quran_todo.data.database.entity.quran.EditionEntity
import tj.app.quran_todo.data.database.entity.quran.SurahEntity
import tj.app.quran_todo.data.database.entity.quran.SurahWithAyahs

@Dao
interface QuranDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEdition(edition: EditionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Transaction
    @Query("SELECT * FROM surahs WHERE editionId = :editionId")
    suspend fun getSurahsWithAyahs(editionId: String): List<SurahWithAyahs>

    /** The 114 surah rows without their ayahs: names and order for lists that do not need the text (STARTUP_LOADING_PLAN). */
    @Query("SELECT * FROM surahs WHERE editionId = :editionId ORDER BY number")
    suspend fun getSurahs(editionId: String): List<SurahEntity>

    /** One surah with its ayahs: a reader opens without loading the other 113. */
    @Transaction
    @Query("SELECT * FROM surahs WHERE editionId = :editionId AND number = :number LIMIT 1")
    suspend fun getSurahWithAyahs(editionId: String, number: Int): SurahWithAyahs?

    /** The ayahs printed on one mushaf page, in reading order. */
    @Query("SELECT * FROM ayahs WHERE page = :page ORDER BY number")
    suspend fun getAyahsOfPage(page: Int): List<AyahEntity>

    /** The last ayah of [surah] (the reader marks need the one before a surah's first ayah). */
    @Query("SELECT * FROM ayahs WHERE surahNumber = :surah ORDER BY numberInSurah DESC LIMIT 1")
    suspend fun getLastAyahOfSurah(surah: Int): AyahEntity?

    /** One ayah by its place (the home screen widgets read a single ayah and not the whole Quran). */
    @Query("SELECT * FROM ayahs WHERE surahNumber = :surah AND numberInSurah = :ayah LIMIT 1")
    suspend fun getAyah(surah: Int, ayah: Int): AyahEntity?

    @Query("SELECT identifier FROM editions")
    suspend fun getEditionIds(): List<String>

    @Query("DELETE FROM ayahs")
    suspend fun clearAyahs()

    @Query("DELETE FROM surahs")
    suspend fun clearSurahs()

    @Query("DELETE FROM editions")
    suspend fun clearEditions()

    @Query("SELECT COUNT(*) FROM ayahs")
    suspend fun countAyahs(): Int

    @Query("SELECT COUNT(*) FROM surahs")
    suspend fun countSurahs(): Int

    /** Text of the very first ayah (1:1); null when there is none. Used to spot the old byte order mark. */
    @Query("SELECT text FROM ayahs WHERE number = 1")
    suspend fun getFirstAyahText(): String?

    /**
     * Replaces the whole Quran text in ONE transaction: either the new text is in the database completely, or
     * nothing changed. The tables are emptied first (`ayahs` before `surahs`, and a surah delete would cascade
     * to its ayahs anyway), because inserting a surah with REPLACE would cascade-delete its ayahs.
     * The user tables (`surah_todo`, `ayah_todo`, `ayah_note`, `ayah_review`) have no foreign keys to these
     * tables and are not touched.
     */
    @Transaction
    suspend fun replaceQuran(
        edition: EditionEntity,
        surahs: List<SurahEntity>,
        ayahs: List<AyahEntity>,
    ) {
        clearAyahs()
        clearSurahs()
        clearEditions()
        insertEdition(edition)
        insertSurahs(surahs)
        insertAyahs(ayahs)
    }
}
