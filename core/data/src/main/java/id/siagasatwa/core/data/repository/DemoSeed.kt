package id.siagasatwa.core.data.repository

import id.siagasatwa.core.model.AnimalGroup
import id.siagasatwa.core.model.DescriptionSource
import id.siagasatwa.core.model.DistanceMethod
import id.siagasatwa.core.model.EventType
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.model.SpeciesCandidate
import id.siagasatwa.core.model.SyncState

/** Data contoh untuk mode demo: laporan warga lain (untuk inbox petugas) dan riwayat laporan sendiri. */
internal object DemoSeed {
    private const val MIN = 60_000L
    private const val DAY = 24 * 60 * MIN

    fun reports(now: Long): List<Report> = listOf(
        base("demo-harimau", "SS-DEMO-0409", now - 60 * MIN, EventType.SIGHTING, AnimalGroup.CARNIVORE,
            SpeciesCandidate("Harimau sumatera", "Panthera tigris sumatrae", 0.78f, true), 1,
            -5.0241, 105.7712, RiskLevel.WASPADA, RiskLevel.WASPADA, "Spesies sensitif di tepi hutan, tanpa kontak dengan warga.",
            "Jejak kaki segar di jalur setapak tepi hutan.", ReportStatus.RECEIVED, mine = false),
        base("demo-monyet", "SS-DEMO-0414", now - 38 * MIN, EventType.CROP_RAID, AnimalGroup.PRIMATE,
            SpeciesCandidate("Monyet ekor panjang", "Macaca fascicularis", 0.96f, false), 8,
            -5.0301, 105.7760, RiskLevel.WASPADA, RiskLevel.WASPADA, "Sesuai urgensi pilihan pelapor.",
            "Kelompok monyet mendekati gudang panen jagung RT 04.", ReportStatus.RECEIVED, mine = false),
        base("demo-rangkong", "SS-DEMO-0402", now - 120 * MIN, EventType.SIGHTING, AnimalGroup.REPTILE_OTHER,
            SpeciesCandidate("Rangkong badak", "Buceros rhinoceros", 0.88f, true), 2,
            -5.0222, 105.7690, RiskLevel.OBSERVASI, RiskLevel.OBSERVASI, "Sesuai urgensi pilihan pelapor.",
            "Sepasang rangkong bertengger di pohon ara zona penyangga.", ReportStatus.VERIFIED, mine = false),
        base("demo-mine-monyet", "SS-DEMO-0311", now - 25 * DAY, EventType.CROP_RAID, AnimalGroup.PRIMATE,
            SpeciesCandidate("Monyet ekor panjang", "Macaca fascicularis", 0.91f, false), 5,
            -5.0295, 105.7752, RiskLevel.WASPADA, RiskLevel.WASPADA, "Sesuai urgensi pilihan pelapor.",
            "Monyet ekor panjang di gudang panen.", ReportStatus.CLOSED, mine = true),
        base("demo-mine-sungai", "SS-DEMO-0288", now - 31 * DAY, EventType.SIGHTING, AnimalGroup.REPTILE_OTHER,
            null, 1, -5.0310, 105.7730, RiskLevel.OBSERVASI, RiskLevel.OBSERVASI, "Sesuai urgensi pilihan pelapor.",
            "Satwa di tepi sungai, foto kurang jelas.", ReportStatus.REJECTED, mine = true),
    )

    private fun base(
        id: String, code: String, time: Long, event: EventType, group: AnimalGroup, species: SpeciesCandidate?, count: Int,
        lat: Double, lng: Double, urgency: RiskLevel, risk: RiskLevel, reason: String, description: String,
        status: ReportStatus, mine: Boolean,
    ) = Report(
        id = id, displayCode = code, reporterId = if (mine) "self" else "demo-warga", isMine = mine, eventType = event,
        animalGroup = group, speciesAi = listOfNotNull(species), speciesVerified = null, count = count,
        occurredAtMillis = time, reporterLat = lat, reporterLng = lng, gpsAccuracyM = 6f, azimuthTrueDeg = null,
        headingAccuracy = null, pitchDeg = null, rollDeg = null, estimatedDistanceM = null,
        distanceMethod = DistanceMethod.NONE, animalLat = null, animalLng = null, uncertaintyM = null,
        mediaPaths = emptyList(), description = description, descriptionSource = DescriptionSource.MANUAL,
        userUrgency = urgency, riskLevel = risk, riskReason = reason, status = status, confirmationsCount = if (mine) 0 else 2,
        syncState = SyncState.SYNCED, locationLabel = "Kec. Braja Selebah",
    )
}
