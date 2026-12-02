package tj.app.quran_todo.common.settings

data class AyahKey(
    val surahNumber: Int,
    val ayahNumber: Int,
)

fun parseAyahKey(value: String): AyahKey? {
    val parts = value.split(":")
    if (parts.size != 2) return null
    val surah = parts[0].toIntOrNull() ?: return null
    val ayah = parts[1].toIntOrNull() ?: return null
    return AyahKey(surah, ayah)
}

fun weakAyahKeySet(): MutableSet<String> =
    UserSettingsStorage.getWeakAyahKeys()?.toMutableSet() ?: mutableSetOf()
