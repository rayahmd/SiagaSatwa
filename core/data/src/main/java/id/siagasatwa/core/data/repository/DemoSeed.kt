package id.siagasatwa.core.data.repository

import id.siagasatwa.core.data.local.SosEventEntity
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

/**
 * Data contoh untuk mode lokal (tanpa Firebase): laporan warga lain (untuk inbox petugas),
 * satu SOS aktif, dan riwayat laporan per akun baru.
 */
internal object DemoSeed {
    private const val MIN = 60_000L
    private const val DAY = 24 * 60 * MIN

    /** Laporan warga lain — hanya terlihat oleh petugas. */
    fun othersReports(now: Long): List<Report> = listOf(
        base("demo-harimau", "SS-DEMO-0409", now - 60 * MIN, EventType.SIGHTING, AnimalGroup.CARNIVORE,
            listOf(
                SpeciesCandidate("Harimau sumatera", "Panthera tigris sumatrae", 0.78f, true),
                SpeciesCandidate("Macan dahan", "Neofelis diardi", 0.12f, true),
            ), 1,
            -5.0241, 105.7712, RiskLevel.WASPADA, "Spesies sensitif di tepi hutan, tanpa kontak dengan warga.",
            "Jejak kaki segar di jalur setapak tepi hutan.", ReportStatus.RECEIVED, reporterId = "demo-warga-1",
            name = "Sutrisno", phone = "0813 2200 4411"),
        base("demo-monyet", "SS-DEMO-0414", now - 38 * MIN, EventType.CROP_RAID, AnimalGroup.PRIMATE,
            listOf(SpeciesCandidate("Monyet ekor panjang", "Macaca fascicularis", 0.96f, false)), 8,
            -5.0301, 105.7760, RiskLevel.WASPADA, "Satwa masuk pemukiman RT 04.",
            "Kelompok monyet mendekati gudang panen jagung RT 04.", ReportStatus.RECEIVED, reporterId = "demo-warga-2",
            name = null, phone = null),
        base("demo-rangkong", "SS-DEMO-0402", now - 120 * MIN, EventType.SIGHTING, AnimalGroup.REPTILE_OTHER,
            listOf(SpeciesCandidate("Rangkong badak", "Buceros rhinoceros", 0.88f, true)), 2,
            -5.0222, 105.7690, RiskLevel.OBSERVASI, "Penampakan di habitat alami.",
            "Sepasang rangkong bertengger di pohon ara zona penyangga.", ReportStatus.RECEIVED, reporterId = "demo-warga-3",
            name = "Wayan Sudarma", phone = null),
        base("demo-gajah", "SS-DEMO-0417", now - 12 * MIN, EventType.CROP_RAID, AnimalGroup.LARGE_MAMMAL,
            listOf(
                SpeciesCandidate("Gajah sumatera", "Elephas maximus sumatranus", 0.92f, true),
                SpeciesCandidate("Tapir asia", "Tapirus indicus", 0.05f, true),
                SpeciesCandidate("Babi hutan", "Sus scrofa", 0.02f, false),
            ), 3,
            -5.0288, 105.7745, RiskLevel.DARURAT, "Gajah sumatera kurang dari 200 m dari rumah warga.",
            "Tiga gajah dewasa sedang makan di kebun singkong, sekitar 38 m arah timur laut dari pelapor.",
            ReportStatus.RECEIVED, reporterId = "demo-warga-4", name = null, phone = null,
            aim = Aim(47.0, 38.0, -5.02857, 105.77476, 10.0)),
    )

    /** SOS aktif contoh agar fitur petugas bisa dicoba. */
    fun sos(now: Long) = SosEventEntity(
        id = "demo-sos", createdAt = now - 9 * MIN, lat = -5.0312, lng = 105.7718, accuracyM = 8f, delivered = true,
        userId = "demo-warga-5", userName = "Bu Ratna (Dusun 3)", userPhone = "0812 7788 1020", resolved = false,
    )

    /** Riwayat laporan untuk akun baru (mode lokal), sesuai contoh "Laporan saya". */
    fun historyFor(userId: String, name: String, now: Long): List<Report> = listOf(
        base("hist-ular-$userId", "SS-DEMO-0311", now - 22 * DAY, EventType.SIGHTING, AnimalGroup.REPTILE_OTHER,
            listOf(SpeciesCandidate("Ular sanca kembang", "Malayopython reticulatus", 0.9f, false)), 1,
            -5.0296, 105.7749, RiskLevel.WASPADA, "Sesuai urgensi pilihan pelapor.",
            "Ular sanca di kandang ayam, sudah dilepas ke hutan.", ReportStatus.CLOSED, reporterId = userId, name = name, phone = null),
        base("hist-monyet-$userId", "SS-DEMO-0298", now - 31 * DAY, EventType.CROP_RAID, AnimalGroup.PRIMATE,
            listOf(SpeciesCandidate("Monyet ekor panjang", "Macaca fascicularis", 0.91f, false)), 5,
            -5.0295, 105.7752, RiskLevel.WASPADA, "Sesuai urgensi pilihan pelapor.",
            "Monyet ekor panjang di gudang, diusir tim respon desa.", ReportStatus.CLOSED, reporterId = userId, name = name, phone = null),
        base("hist-sungai-$userId", "SS-DEMO-0288", now - 37 * DAY, EventType.SIGHTING, AnimalGroup.REPTILE_OTHER,
            emptyList(), 1, -5.0310, 105.7730, RiskLevel.OBSERVASI, "Sesuai urgensi pilihan pelapor.",
            "Satwa di tepi sungai, foto kurang jelas.", ReportStatus.REJECTED, reporterId = userId, name = name, phone = null,
            rejectReason = "Foto kurang jelas"),
    )

    private data class Aim(val bearing: Double, val distance: Double, val lat: Double, val lng: Double, val uncertainty: Double)

    private fun base(
        id: String, code: String, time: Long, event: EventType, group: AnimalGroup, species: List<SpeciesCandidate>, count: Int,
        lat: Double, lng: Double, risk: RiskLevel, reason: String, description: String,
        status: ReportStatus, reporterId: String, name: String?, phone: String?, aim: Aim? = null, rejectReason: String? = null,
    ) = Report(
        id = id, displayCode = code, reporterId = reporterId, isMine = false, eventType = event,
        animalGroup = group, speciesAi = species, speciesVerified = null, count = count,
        occurredAtMillis = time, reporterLat = lat, reporterLng = lng, gpsAccuracyM = 5f,
        azimuthTrueDeg = aim?.bearing, headingAccuracy = aim?.let { HeadingAccuracy.HIGH }, pitchDeg = aim?.let { -2.6 }, rollDeg = aim?.let { 0.4 },
        estimatedDistanceM = aim?.distance, distanceMethod = if (aim != null) DistanceMethod.PITCH else DistanceMethod.NONE,
        animalLat = aim?.lat, animalLng = aim?.lng, uncertaintyM = aim?.uncertainty,
        mediaPaths = emptyList(), description = description, descriptionSource = if (aim != null) DescriptionSource.AI_DRAFT_EDITED else DescriptionSource.MANUAL,
        userUrgency = risk, riskLevel = risk, riskReason = reason, status = status, confirmationsCount = 2,
        syncState = SyncState.SYNCED, locationLabel = "Kec. Braja Selebah", reporterName = name, reporterPhone = phone,
        rejectReason = rejectReason,
    )
}
