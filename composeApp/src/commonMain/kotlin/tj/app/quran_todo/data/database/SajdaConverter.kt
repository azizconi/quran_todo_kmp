package tj.app.quran_todo.data.database

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json
import tj.app.quran_todo.data.database.entity.quran.Sajda

/**
 * Room's converter of [Sajda]. The methods are concrete (not inherited from a generic base class): Room's KSP does not resolve
 * `@TypeConverter` methods with a type parameter for the iosX64 / generic simulator targets and fails with "unbound generics".
 */
class SajdaConverter {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun from(value: Sajda): String = json.encodeToString(Sajda.serializer(), value)

    @TypeConverter
    fun to(value: String): Sajda = json.decodeFromString(Sajda.serializer(), value)
}
