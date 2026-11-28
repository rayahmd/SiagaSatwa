package id.siagasatwa.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import id.siagasatwa.core.model.AnimalGroup
import id.siagasatwa.core.model.DescriptionSource
import id.siagasatwa.core.model.DistanceMethod
import id.siagasatwa.core.model.EventType
import id.siagasatwa.core.model.HeadingAccuracy
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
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
)

fun ReportEntity.toModel() = Report(
    id, displayCode, reporterId, isMine, eventType, animalGroup, speciesAi, speciesVerified, count, occurredAt,
    reporterLat, reporterLng, gpsAccuracyM, azimuthTrueDeg, headingAccuracy, pitchDeg, rollDeg, estimatedDistanceM,
    distanceMethod, animalLat, animalLng, uncertaintyM, mediaPaths, description, descriptionSource, userUrgency,
    riskLevel, riskReason, status, confirmationsCount, syncState, locationLabel,
)

fun Report.toEntity() = ReportEntity(
    id, displayCode, reporterId, isMine, eventType, animalGroup, speciesAi, speciesVerified, count, occurredAtMillis,
    reporterLat, reporterLng, gpsAccuracyM, azimuthTrueDeg, headingAccuracy, pitchDeg, rollDeg, estimatedDistanceM,
    distanceMethod, animalLat, animalLng, uncertaintyM, mediaPaths, description, descriptionSource, userUrgency,
    riskLevel, riskReason, status, confirmationsCount, syncState, locationLabel,
)
