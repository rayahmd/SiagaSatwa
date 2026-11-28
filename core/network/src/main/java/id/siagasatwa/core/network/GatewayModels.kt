package id.siagasatwa.core.network

import kotlinx.serialization.Serializable

/** Satu panggilan LLM vision per laporan (AI-1 + AI-8). Skema yang sama divalidasi di backend. */
@Serializable
data class IdentifyRequest(
    val imageBase64: String,
    val mimeType: String = "image/jpeg",
    val lat: Double,
    val lng: Double,
    val regionId: String,
    val animalGroup: String? = null,
    val count: Int? = null,
    val userUrgency: String,
    /** Jarak & arah dihitung aplikasi dari sensor; LLM hanya menyalinnya ke draf. */
    val distanceM: Double? = null,
    val bearingDeg: Double? = null,
    val cardinal: String? = null,
)

@Serializable
data class CandidateDto(
    val species: String,
    val scientificName: String,
    val confidence: Float,
    val isProtected: Boolean,
)

@Serializable
data class IdentifyResponse(
    val candidates: List<CandidateDto>,
    val draft: String,
)
