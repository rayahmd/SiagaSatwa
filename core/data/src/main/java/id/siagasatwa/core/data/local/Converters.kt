package id.siagasatwa.core.data.local

import androidx.room.TypeConverter
import id.siagasatwa.core.model.SpeciesCandidate
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun speciesToJson(value: List<SpeciesCandidate>): String = json.encodeToString(value)

    @TypeConverter
    fun speciesFromJson(value: String): List<SpeciesCandidate> = runCatching {
        json.decodeFromString<List<SpeciesCandidate>>(value)
    }.getOrDefault(emptyList())

    @TypeConverter
    fun stringsToJson(value: List<String>): String = json.encodeToString(value)

    @TypeConverter
    fun stringsFromJson(value: String): List<String> = runCatching {
        json.decodeFromString<List<String>>(value)
    }.getOrDefault(emptyList())
}
