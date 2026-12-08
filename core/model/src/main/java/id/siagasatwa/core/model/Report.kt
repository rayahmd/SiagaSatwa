package id.siagasatwa.core.model

import kotlinx.serialization.Serializable

@Serializable
data class SpeciesCandidate(
    val species: String,
    val scientificName: String,
    val confidence: Float,
    val isProtected: Boolean,
    val isManual: Boolean = false,
)

/** Hasil Bidik Satwa (S1–S3). */
data class AimResult(
    val azimuthTrueDeg: Double,
    val headingAccuracy: HeadingAccuracy,
    val pitchDeg: Double?,
    val rollDeg: Double?,
    val distanceM: Double,
    val distanceMethod: DistanceMethod,
    val animalLat: Double,
    val animalLng: Double,
    val uncertaintyM: Double,
)

data class GeoPoint(val lat: Double, val lng: Double, val accuracyM: Float? = null, val isDemo: Boolean = false)

data class Report(
    val id: String,
    val displayCode: String,
    val reporterId: String?,
    val isMine: Boolean,
    val eventType: EventType,
    val animalGroup: AnimalGroup?,
    val speciesAi: List<SpeciesCandidate>,
    val speciesVerified: String?,
    val count: Int?,
    val occurredAtMillis: Long,
    val reporterLat: Double,
    val reporterLng: Double,
    val gpsAccuracyM: Float?,
    val azimuthTrueDeg: Double?,
    val headingAccuracy: HeadingAccuracy?,
    val pitchDeg: Double?,
    val rollDeg: Double?,
    val estimatedDistanceM: Double?,
    val distanceMethod: DistanceMethod,
    val animalLat: Double?,
    val animalLng: Double?,
    val uncertaintyM: Double?,
    val mediaPaths: List<String>,
    val description: String,
    val descriptionSource: DescriptionSource,
    val userUrgency: RiskLevel,
    val riskLevel: RiskLevel,
    val riskReason: String,
    val status: ReportStatus,
    val confirmationsCount: Int,
    val syncState: SyncState,
    val locationLabel: String,
    /** Data pelapor: kosong bila pelapor memilih anonim. Hanya ditampilkan ke petugas. */
    val reporterName: String? = null,
    val reporterPhone: String? = null,
    val rejectReason: String? = null,
    val assignment: Assignment? = null,
    val updatedAtMillis: Long = occurredAtMillis,
    /** Progres penanganan oleh Tim Lapangan. */
    val enRouteAtMillis: Long? = null,
    val arrivedAtMillis: Long? = null,
    val resolvedAtMillis: Long? = null,
    val resolutionOutcome: String? = null,
    val resolutionNote: String? = null,
    val resolutionPhotoPath: String? = null,
) {
    /** Kandidat pilihan pelapor disimpan di urutan pertama. */
    val topSpecies: SpeciesCandidate? get() = speciesAi.firstOrNull()
    /** Posisi terbaik: titik satwa hasil Bidik Satwa, atau posisi pelapor. */
    val bestLat: Double get() = animalLat ?: reporterLat
    val bestLng: Double get() = animalLng ?: reporterLng
    val speciesName: String? get() = speciesVerified ?: topSpecies?.species
    val isOpen: Boolean get() = status != ReportStatus.CLOSED && status != ReportStatus.REJECTED
    val title: String
        get() {
            val name = speciesVerified ?: topSpecies?.species ?: animalGroup?.label ?: "Satwa"
            return if (count != null && count > 1) "$name ($count ekor)" else name
        }
}

/** Isian laporan yang sedang dibuat, dibagi antara layar Lapor, Kamera, Bidik, dan Hasil AI. */
data class ReportDraft(
    val eventType: EventType? = null,
    val animalGroup: AnimalGroup? = null,
    val userUrgency: RiskLevel = RiskLevel.WASPADA,
    val count: Int = 1,
    val photoPath: String? = null,
    val photoOrientation: Triple<Double, Double, Double>? = null,
    val aiCandidates: List<SpeciesCandidate> = emptyList(),
    val selectedCandidate: Int = 0,
    val manualSpecies: SpeciesCandidate? = null,
    val aiRunning: Boolean = false,
    val aiIsSuggestion: Boolean = true,
    val description: String = "",
    val descriptionSource: DescriptionSource = DescriptionSource.MANUAL,
    val aim: AimResult? = null,
) {
    /** Spesies terpilih: input manual pelapor, atau kandidat AI yang dipilih. */
    val selectedSpecies: SpeciesCandidate? get() = manualSpecies ?: aiCandidates.getOrNull(selectedCandidate)
}
