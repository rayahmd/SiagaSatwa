package id.siagasatwa.core.data.repository

import id.siagasatwa.core.data.domain.DisplayCode
import id.siagasatwa.core.data.domain.Regions
import id.siagasatwa.core.data.domain.TriageRules
import id.siagasatwa.core.data.local.ReportDao
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.data.local.toEntity
import id.siagasatwa.core.data.local.toModel
import id.siagasatwa.core.data.remote.ReportRemoteDataSource
import id.siagasatwa.core.data.sync.SyncScheduler
import id.siagasatwa.core.location.GeoMath
import id.siagasatwa.core.model.DistanceMethod
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportDraft
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.SyncState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface ReportRepository {
    fun observeMine(): Flow<List<Report>>
    fun observeInbox(): Flow<List<Report>>
    fun observe(id: String): Flow<Report?>
    suspend fun submit(draft: ReportDraft, location: GeoPoint): Report
    suspend fun setStatus(id: String, status: ReportStatus)
    /** @return true bila semua antrean sudah terkirim. */
    suspend fun syncPending(): Boolean
    suspend fun seedDemoIfNeeded()
    /** Petugas: tarik laporan terbaru dari server ke Room. */
    suspend fun refreshInbox()
}

@Singleton
class DefaultReportRepository @Inject constructor(
    private val dao: ReportDao,
    private val remote: ReportRemoteDataSource,
    private val prefs: UserPreferences,
    private val scheduler: SyncScheduler,
) : ReportRepository {

    private val demoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun observeMine() = dao.observeMine().map { list -> list.map { it.toModel() } }
    override fun observeInbox() = dao.observeInbox().map { list -> list.map { it.toModel() } }
    override fun observe(id: String) = dao.observe(id).map { it?.toModel() }

    /** Laporan selalu ditulis ke Room dulu (offline-first), lalu disinkronkan WorkManager. */
    override suspend fun submit(draft: ReportDraft, location: GeoPoint): Report {
        val eventType = requireNotNull(draft.eventType) { "Jenis kejadian wajib dipilih" }
        val now = System.currentTimeMillis()
        val seq = dao.countSince(DisplayCode.startOfDay(now)) + 1
        val candidates = draft.aiCandidates.let { list ->
            val chosen = list.getOrNull(draft.selectedCandidate)
            if (chosen == null) list else listOf(chosen) + (list - chosen)
        }
        val aim = draft.aim
        val region = Regions.DEMO
        val targetLat = aim?.animalLat ?: location.lat
        val targetLng = aim?.animalLng ?: location.lng
        val triage = TriageRules.evaluate(
            userUrgency = draft.userUrgency,
            eventType = eventType,
            species = candidates.firstOrNull()?.species,
            isProtected = candidates.firstOrNull()?.isProtected == true,
            distanceToSettlementM = GeoMath.haversineM(targetLat, targetLng, region.settlementLat, region.settlementLng),
        )
        val report = Report(
            id = UUID.randomUUID().toString(),
            displayCode = DisplayCode.generate(now, seq),
            reporterId = prefs.deviceId(),
            isMine = true,
            eventType = eventType,
            animalGroup = draft.animalGroup,
            speciesAi = candidates,
            speciesVerified = null,
            count = draft.count,
            occurredAtMillis = now,
            reporterLat = location.lat,
            reporterLng = location.lng,
            gpsAccuracyM = location.accuracyM,
            azimuthTrueDeg = aim?.azimuthTrueDeg,
            headingAccuracy = aim?.headingAccuracy,
            pitchDeg = aim?.pitchDeg ?: draft.photoOrientation?.second,
            rollDeg = aim?.rollDeg ?: draft.photoOrientation?.third,
            estimatedDistanceM = aim?.distanceM,
            distanceMethod = aim?.distanceMethod ?: DistanceMethod.NONE,
            animalLat = aim?.animalLat,
            animalLng = aim?.animalLng,
            uncertaintyM = aim?.uncertaintyM,
            mediaPaths = listOfNotNull(draft.photoPath),
            description = draft.description.trim(),
            descriptionSource = draft.descriptionSource,
            userUrgency = draft.userUrgency,
            riskLevel = triage.level,
            riskReason = triage.reason,
            status = ReportStatus.SUBMITTED,
            confirmationsCount = 0,
            syncState = SyncState.PENDING,
            locationLabel = region.name,
        )
        dao.upsert(report.toEntity())
        scheduler.enqueue()
        return report
    }

    override suspend fun setStatus(id: String, status: ReportStatus) {
        dao.setStatus(id, status)
        runCatching { remote.updateStatus(id, status) }
    }

    override suspend fun syncPending(): Boolean {
        var allOk = true
        for (entity in dao.pendingSync()) {
            dao.setSyncState(entity.id, SyncState.UPLOADING)
            try {
                val serverStatus = remote.upload(entity.toModel())
                dao.setSyncState(entity.id, SyncState.SYNCED)
                dao.setStatus(entity.id, serverStatus)
                if (remote.isDemo) simulateVerification(entity.id)
            } catch (e: Exception) {
                dao.setSyncState(entity.id, SyncState.FAILED)
                allOk = false
            }
        }
        return allOk
    }

    /** Mode demo: meniru relawan desa memverifikasi laporan 20 detik kemudian. */
    private fun simulateVerification(id: String) {
        demoScope.launch {
            delay(20_000)
            if (dao.get(id)?.status == ReportStatus.RECEIVED) dao.setStatus(id, ReportStatus.VERIFIED)
        }
    }

    override suspend fun refreshInbox() {
        val remoteReports = runCatching { remote.fetchInbox() }.getOrNull() ?: return
        // Laporan milik sendiri yang masih antre di ponsel tidak ditimpa.
        val pendingIds = dao.pendingSync().map { it.id }.toSet()
        dao.upsertAll(remoteReports.filter { it.id !in pendingIds }.map { it.toEntity() })
    }

    override suspend fun seedDemoIfNeeded() {
        if (!remote.isDemo) return
        if (prefs.markSeeded()) return
        dao.upsertAll(DemoSeed.reports(System.currentTimeMillis()).map { it.toEntity() })
    }
}
