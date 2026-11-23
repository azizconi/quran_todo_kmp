package tj.app.quran_todo.data.database.entity.translation

import androidx.room.Entity
import androidx.room.Index

/**
 * The footnotes of one ayah of a QuranEnc edition downloaded into Room (task F4b): [text] is the `footnotes` string of the API as it
 * came (`[2] ...\n[3] ...`), parsed only when shown. Only the ayahs that have notes get a row (about a fifth of the Quran in the big
 * editions), which is why they live in a table of their own and not in a column of `ayah_translation`: that table stays as it was
 * (the cache of every other source), nothing is rewritten for a nullable column, and a row is deleted with its edition.
 */
@Entity(
    tableName = "ayah_translation_note",
    primaryKeys = ["editionKey", "ayahNumber"],
    indices = [Index("surahNumber")]
)
data class AyahTranslationNoteEntity(
    val editionKey: String,
    val surahNumber: Int,
    /** Global number of the ayah in the Quran (1..6236), as in `ayah_translation`. */
    val ayahNumber: Int,
    val text: String
)
