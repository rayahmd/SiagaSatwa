package id.siagasatwa.core.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import id.siagasatwa.core.model.AnimalGroup
import id.siagasatwa.core.model.Assignment
import id.siagasatwa.core.model.DescriptionSource
import id.siagasatwa.core.model.DistanceMethod
import id.siagasatwa.core.model.EventType
import id.siagasatwa.core.model.HeadingAccuracy
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.ResponseTeam
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.model.SpeciesCandidate
import id.siagasatwa.core.model.SyncState

/** Model data laporan (PRD Bagian 11). Data sensor disimpan terpisah agar bisa dianalisis. */
@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: String,
    val displayCode: String,
    val reporterId: String?,
    val isMine: Boolean,
    val eventType: EventType,
    val animalGroup: AnimalGroup?,
    val speciesAi: List<SpeciesCandidate>,
    val speciesVerified: String?,
    val count: Int?,
    val occurredAt: Long,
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
    val updatedAt: Long = System.currentTimeMillis(),
    // Versi 2: identitas pelapor, keputusan & penugasan petugas.
    val reporterName: String? = null,
    val reporterPhone: String? = null,
    val rejectReason: String? = null,
    val assignedTeam: ResponseTeam? = null,
    /** Instruksi dipisah baris baru. */
    val assignInstructions: String? = null,
    val assignNote: String? = null,
    @ColumnInfo(defaultValue = "0") val alertResidents: Boolean = false,
    val assignedAt: Long? = null,
    val assignedBy: String? = null,
    // Versi 3: progres penanganan oleh Tim Lapangan.
    val enRouteAt: Long? = null,
    val arrivedAt: Long? = null,
    val resolvedAt: Long? = null,
    val resolutionOutcome: String? = null,
    val resolutionNote: String? = null,
    val resolutionPhotoPath: String? = null,
)

fun ReportEntity.toModel() = Report(
    id, displayCode, reporterId, isMine, eventType, animalGroup, speciesAi, speciesVerified, count, occurredAt,
    reporterLat, reporterLng, gpsAccuracyM, azimuthTrueDeg, headingAccuracy, pitchDeg, rollDeg, estimatedDistanceM,
    distanceMethod, animalLat, animalLng, uncertaintyM, mediaPaths, description, descriptionSource, userUrgency,
    riskLevel, riskReason, status, confirmationsCount, syncState, locationLabel,
    reporterName = reporterName,
    reporterPhone = reporterPhone,
    rejectReason = rejectReason,
    assignment = assignedTeam?.let { team ->
        Assignment(
            team = team,
            instructions = assignInstructions?.split('\n')?.filter { it.isNotBlank() }.orEmpty(),
            note = assignNote.orEmpty(),
            alertResidents = alertResidents,
            assignedAtMillis = assignedAt ?: updatedAt,
            assignedBy = assignedBy,
        )
    },
    updatedAtMillis = updatedAt,
    enRouteAtMillis = enRouteAt,
    arrivedAtMillis = arrivedAt,
    resolvedAtMillis = resolvedAt,
    resolutionOutcome = resolutionOutcome,
    resolutionNote = resolutionNote,
    resolutionPhotoPath = resolutionPhotoPath,
)

fun Report.toEntity() = ReportEntity(
    id, displayCode, reporterId, isMine, eventType, animalGroup, speciesAi, speciesVerified, count, occurredAtMillis,
    reporterLat, reporterLng, gpsAccuracyM, azimuthTrueDeg, headingAccuracy, pitchDeg, rollDeg, estimatedDistanceM,
    distanceMethod, animalLat, animalLng, uncertaintyM, mediaPaths, description, descriptionSource, userUrgency,
    riskLevel, riskReason, status, confirmationsCount, syncState, locationLabel,
    updatedAt = updatedAtMillis,
    reporterName = reporterName,
    reporterPhone = reporterPhone,
    rejectReason = rejectReason,
    assignedTeam = assignment?.team,
    assignInstructions = assignment?.instructions?.joinToString("\n"),
    assignNote = assignment?.note,
    alertResidents = assignment?.alertResidents ?: false,
    assignedAt = assignment?.assignedAtMillis,
    assignedBy = assignment?.assignedBy,
    enRouteAt = enRouteAtMillis,
    arrivedAt = arrivedAtMillis,
    resolvedAt = resolvedAtMillis,
    resolutionOutcome = resolutionOutcome,
    resolutionNote = resolutionNote,
    resolutionPhotoPath = resolutionPhotoPath,
)
