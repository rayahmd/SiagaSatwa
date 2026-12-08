package id.siagasatwa.core.data.local

import androidx.room.TypeConverter
import id.siagasatwa.core.model.ResponseTeam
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

    @TypeConverter
    fun teamToString(value: ResponseTeam?): String? = when {
        value == null -> null
        !value.isCustom && value.accountEmail.isNullOrBlank() && ResponseTeam.fromId(value.id) != null -> value.id
        else -> json.encodeToString(value)
    }

    @TypeConverter
    fun stringToTeam(value: String?): ResponseTeam? {
        if (value.isNullOrBlank()) return null
        if (value.startsWith("{")) {
            return runCatching { json.decodeFromString<ResponseTeam>(value) }.getOrNull()
        }
        return ResponseTeam.fromId(value)
            ?: ResponseTeam(id = value, label = value, code = value.take(2).uppercase(), detail = "Tim respons", etaMinutes = 15, isCustom = true)
    }
}
