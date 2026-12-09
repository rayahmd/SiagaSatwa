package id.siagasatwa.core.data.repository

import id.siagasatwa.core.data.domain.DisplayCode
import id.siagasatwa.core.data.domain.Regions
import id.siagasatwa.core.data.domain.TriageRules
import id.siagasatwa.core.data.local.ReportDao
import id.siagasatwa.core.data.local.ReportEntity
import id.siagasatwa.core.data.local.SosDao
import id.siagasatwa.core.data.local.SosEventEntity
import id.siagasatwa.core.data.local.UserDao
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.data.local.toEntity
import id.siagasatwa.core.data.local.toModel
import id.siagasatwa.core.data.notify.LocalNotifier
import id.siagasatwa.core.data.remote.AlertMessage
import id.siagasatwa.core.data.remote.ReportRemoteDataSource
import id.siagasatwa.core.data.sync.SyncScheduler
import id.siagasatwa.core.location.AddressResolver
import id.siagasatwa.core.location.GeoMath
import id.siagasatwa.core.model.Assignment
import id.siagasatwa.core.model.DistanceMethod
import id.siagasatwa.core.model.EventType
import id.siagasatwa.core.model.GeoPoint
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportDraft
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.model.SosEvent
import id.siagasatwa.core.model.SyncState
import id.siagasatwa.core.model.UserRole
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface ReportRepository {
    /** Laporan milik akun yang sedang masuk. */
    fun observeMine(): Flow<List<Report>>
    fun observeInbox(): Flow<List<Report>>
    /** Tugas yang ditugaskan ke Tim Lapangan tertentu. */
    fun observeTeamTasks(teamId: String): Flow<List<Report>>
    fun observe(id: String): Flow<Report?>
    fun observeActiveSos(): Flow<List<SosEvent>>
    suspend fun submit(draft: ReportDraft, location: GeoPoint): Report
    suspend fun setStatus(id: String, status: ReportStatus)
    /** @return true bila semua antrean sudah terkirim. */
    suspend fun syncPending(): Boolean
    /** Mode lokal: isi laporan contoh warga lain + SOS (sekali per ponsel). */
    suspend fun seedDemoIfNeeded()
    /** Mode lokal: isi riwayat contoh untuk akun baru (sekali per akun). */
    suspend fun seedHistoryFor(userId: String, name: String)
    /** Petugas: tarik laporan & SOS terbaru dari server ke Room. */
    suspend fun refreshInbox()
    /** Tim Lapangan: tarik tugas yang ditugaskan ke email tim dari server ke Room. */
    suspend fun refreshTeamTasks(teamEmail: String)
    /** Warga: tarik status terbaru laporannya sendiri dari server (mode Firebase). */
    suspend fun refreshMine()
    /** Ambil peringatan satwa di sekitar dalam rentang waktu tertentu (untuk daftar notifikasi warga). */
    suspend fun recentAlerts(windowMs: Long = 24 * 60 * 60 * 1000L): List<AlertMessage>

    /**
     * Pengganti push server di paket gratis: ambil status laporan sendiri dan peringatan sekitar,
     * lalu munculkan notifikasi lokal untuk yang baru. Dipanggil berkala oleh UpdatesWorker.
     */
    suspend fun checkUpdates()

    // Keputusan petugas (F12–F14)
    suspend fun verify(id: String, speciesFinal: String?, level: RiskLevel, officer: String?)
    suspend fun reject(id: String, reason: String, officer: String?)
    suspend fun setRiskLevel(id: String, level: RiskLevel, officer: String?)
    suspend fun assign(id: String, assignment: Assignment)
    suspend fun close(id: String)
    suspend fun reopen(id: String)
    suspend fun resolveSos(id: String)
    /** Urungkan keputusan petugas: kembalikan laporan ke salinan sebelum keputusan. */
    suspend fun restore(previous: Report)

    // Progres penanganan Tim Lapangan
    suspend fun markEnRoute(id: String)
    suspend fun markOnSite(id: String)
    suspend fun completeTask(id: String, outcome: String, note: String, photoPath: String? = null)
    /** Perbarui assignedTeamEmail di laporan terbuka bila Petugas mengganti email akun tim. */
    suspend fun syncAssignedTeamEmail(teamId: String, accountEmail: String?)
}

@Singleton
class DefaultReportRepository @Inject constructor(
    private val dao: ReportDao,
    private val sosDao: SosDao,
    private val users: UserDao,
    private val remote: ReportRemoteDataSource,
    private val prefs: UserPreferences,
    private val scheduler: SyncScheduler,
    private val notifier: LocalNotifier,
    private val addressResolver: AddressResolver,
) : ReportRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeMine(): Flow<List<Report>> = prefs.currentUserId.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else dao.observeMine(uid).map { list -> list.map { it.toModel() } }
    }

    override fun observeInbox() = dao.observeInbox().map { list -> list.map { it.toModel() } }
    override fun observeTeamTasks(teamId: String): Flow<List<Report>> =
        dao.observeInbox().map { list -> list.map { it.toModel() }.filter { it.assignment?.team?.id == teamId } }
    override fun observe(id: String) = dao.observe(id).map { it?.toModel() }

    override fun observeActiveSos(): Flow<List<SosEvent>> =
        sosDao.observeActive(System.currentTimeMillis() - SOS_WINDOW_MS).map { list -> list.map { it.toModel() } }

    /** Laporan selalu ditulis ke Room dulu (offline-first), lalu disinkronkan WorkManager. */
    override suspend fun submit(draft: ReportDraft, location: GeoPoint): Report {
        val eventType = requireNotNull(draft.eventType) { "Jenis kejadian wajib dipilih" }
        val now = System.currentTimeMillis()
        val seq = dao.countSince(DisplayCode.startOfDay(now)) + 1
        val candidates = draft.manualSpecies?.let { listOf(it) }
            ?: draft.aiCandidates.let { list ->
                val chosen = list.getOrNull(draft.selectedCandidate)
                if (chosen == null) list else listOf(chosen) + (list - chosen)
            }
        val aim = draft.aim
        val region = Regions.DEMO
        val targetLat = aim?.animalLat ?: location.lat
        val targetLng = aim?.animalLng ?: location.lng
        val distanceToSettlementM = when {
            aim != null -> aim.distanceM
            eventType == EventType.CROP_RAID || eventType == EventType.PROPERTY_DAMAGE -> 0.0
            else -> null
        }
        val triage = TriageRules.evaluate(
            userUrgency = draft.userUrgency,
            eventType = eventType,
            species = candidates.firstOrNull()?.species,
            isProtected = candidates.firstOrNull()?.isProtected == true,
            distanceToSettlementM = distanceToSettlementM,
        )
        val user = prefs.currentUserId.first()?.let { users.get(it) }
        val anonymous = prefs.settings.first().anonymous
        val resolvedAddress = if (!location.isDemo) addressResolver.resolve(targetLat, targetLng) else null
        val locLabel = resolvedAddress
            ?: user?.domicile?.takeIf { it.isNotBlank() }
            ?: if (location.isDemo) region.name
            else "${"%.4f".format(java.util.Locale.US, targetLat)}, ${"%.4f".format(java.util.Locale.US, targetLng)}"
        val report = Report(
            id = UUID.randomUUID().toString(),
            displayCode = DisplayCode.generate(now, seq),
            reporterId = user?.id ?: prefs.deviceId(),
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
            locationLabel = locLabel,
            reporterName = if (anonymous) null else user?.name,
            reporterPhone = if (anonymous) null else user?.phone?.ifBlank { null },
        )
        dao.upsert(report.toEntity())
        scheduler.enqueue()
        return report
    }

    override suspend fun setStatus(id: String, status: ReportStatus) {
        val entity = dao.get(id) ?: return
        save(entity.copy(status = status), mapOf("status" to status.name))
    }

    override suspend fun verify(id: String, speciesFinal: String?, level: RiskLevel, officer: String?) {
        val e = dao.get(id) ?: return
        val reason = if (level != e.riskLevel) "Level diubah petugas${officer?.let { " ($it)" } ?: ""}." else e.riskReason
        save(
            e.copy(status = ReportStatus.VERIFIED, speciesVerified = speciesFinal, riskLevel = level, riskReason = reason, rejectReason = null),
            mapOf("status" to ReportStatus.VERIFIED.name, "speciesVerified" to speciesFinal, "riskLevel" to level.name, "riskReason" to reason, "verifiedBy" to officer),
        )
    }

    override suspend fun reject(id: String, reason: String, officer: String?) {
        val e = dao.get(id) ?: return
        save(
            e.copy(status = ReportStatus.REJECTED, rejectReason = reason),
            mapOf("status" to ReportStatus.REJECTED.name, "rejectReason" to reason, "rejectedBy" to officer),
        )
    }

    override suspend fun setRiskLevel(id: String, level: RiskLevel, officer: String?) {
        val e = dao.get(id) ?: return
        if (e.riskLevel == level) return
        val reason = "Level diubah petugas${officer?.let { " ($it)" } ?: ""}."
        save(e.copy(riskLevel = level, riskReason = reason), mapOf("riskLevel" to level.name, "riskReason" to reason), notify = false)
    }

    override suspend fun assign(id: String, assignment: Assignment) {
        val e = dao.get(id) ?: return
        save(
            e.copy(
                status = ReportStatus.HANDLED,
                assignedTeam = assignment.team,
                assignInstructions = assignment.instructions.joinToString("\n"),
                assignNote = assignment.note,
                alertResidents = assignment.alertResidents,
                assignedAt = assignment.assignedAtMillis,
                assignedBy = assignment.assignedBy,
                rejectReason = null,
            ),
            mapOf(
                "status" to ReportStatus.HANDLED.name,
                "assignedTeam" to assignment.team.id,
                "assignedTeamLabel" to assignment.team.label,
                "assignedTeamCode" to assignment.team.code,
                "assignedTeamDetail" to assignment.team.detail,
                "assignedTeamEta" to assignment.team.etaMinutes,
                "assignedTeamEmail" to assignment.team.accountEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() },
                "assignInstructions" to assignment.instructions,
                "assignNote" to assignment.note,
                "alertResidents" to assignment.alertResidents,
                "assignedAt" to assignment.assignedAtMillis,
                "assignedBy" to assignment.assignedBy,
            ),
        )
        if (assignment.alertResidents) {
            val report = dao.get(id)?.toModel() ?: return
            val (title, body) = alertText(report)
            notifier.alert(title, body)
            runCatching { remote.sendAlert(id, title, body) }
        }
    }

    override suspend fun close(id: String) = setStatus(id, ReportStatus.CLOSED)

    override suspend fun reopen(id: String) {
        val e = dao.get(id) ?: return
        save(
            e.copy(
                status = ReportStatus.RECEIVED,
                rejectReason = null,
                enRouteAt = null,
                arrivedAt = null,
                resolvedAt = null,
                resolutionOutcome = null,
                resolutionNote = null,
                resolutionPhotoPath = null,
            ),
            mapOf(
                "status" to ReportStatus.RECEIVED.name,
                "rejectReason" to null,
                "enRouteAt" to null,
                "arrivedAt" to null,
                "resolvedAt" to null,
                "resolutionOutcome" to null,
                "resolutionNote" to null,
                "resolutionPhotoBase64" to null,
            ),
        )
    }

    override suspend fun markEnRoute(id: String) {
        val e = dao.get(id) ?: return
        val now = System.currentTimeMillis()
        val updated = e.copy(status = ReportStatus.EN_ROUTE, enRouteAt = e.enRouteAt ?: now, updatedAt = now)
        dao.upsert(updated)
        runCatching {
            remote.updateFieldProgress(
                id = id,
                fields = mapOf("status" to ReportStatus.EN_ROUTE.name, "enRouteAt" to updated.enRouteAt),
            )
        }
        if (remote.isDemo) notifier.status("Laporan ${updated.displayCode}", updated.status.label)
    }

    override suspend fun markOnSite(id: String) {
        val e = dao.get(id) ?: return
        val now = System.currentTimeMillis()
        val updated = e.copy(
            status = ReportStatus.ON_SITE,
            enRouteAt = e.enRouteAt ?: now,
            arrivedAt = e.arrivedAt ?: now,
            updatedAt = now,
        )
        dao.upsert(updated)
        runCatching {
            remote.updateFieldProgress(
                id = id,
                fields = mapOf(
                    "status" to ReportStatus.ON_SITE.name,
                    "enRouteAt" to updated.enRouteAt,
                    "arrivedAt" to updated.arrivedAt,
                ),
            )
        }
        if (remote.isDemo) notifier.status("Laporan ${updated.displayCode}", updated.status.label)
    }

    override suspend fun completeTask(id: String, outcome: String, note: String, photoPath: String?) {
        val e = dao.get(id) ?: return
        val now = System.currentTimeMillis()
        val cleanOutcome = outcome.trim().ifBlank { "Situasi aman terkendali" }
        val cleanNote = note.trim()
        val updated = e.copy(
            status = ReportStatus.CLOSED,
            enRouteAt = e.enRouteAt ?: now,
            arrivedAt = e.arrivedAt ?: now,
            resolvedAt = now,
            resolutionOutcome = cleanOutcome,
            resolutionNote = cleanNote.ifBlank { null },
            resolutionPhotoPath = photoPath ?: e.resolutionPhotoPath,
            updatedAt = now,
        )
        dao.upsert(updated)
        runCatching {
            remote.updateFieldProgress(
                id = id,
                fields = mapOf(
                    "status" to ReportStatus.CLOSED.name,
                    "enRouteAt" to updated.enRouteAt,
                    "arrivedAt" to updated.arrivedAt,
                    "resolvedAt" to updated.resolvedAt,
                    "resolutionOutcome" to updated.resolutionOutcome,
                    "resolutionNote" to updated.resolutionNote,
                ),
                resolutionPhotoPath = photoPath,
            )
        }
        if (remote.isDemo) notifier.status("Laporan ${updated.displayCode}", updated.status.label)
    }

    override suspend fun syncAssignedTeamEmail(teamId: String, accountEmail: String?) {
        val normalized = accountEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        val openReports = dao.observeInbox().first().filter { it.assignedTeam?.id == teamId && it.toModel().isOpen }
        openReports.forEach { entity ->
            val team = entity.assignedTeam?.copy(accountEmail = normalized) ?: return@forEach
            val updated = entity.copy(assignedTeam = team, updatedAt = System.currentTimeMillis())
            dao.upsert(updated)
            runCatching { remote.updateReport(entity.id, mapOf("assignedTeamEmail" to normalized)) }
        }
    }

    override suspend fun restore(previous: Report) {
        val entity = previous.toEntity()
        save(
            entity,
            mapOf(
                "status" to previous.status.name,
                "riskLevel" to previous.riskLevel.name,
                "riskReason" to previous.riskReason,
                "speciesVerified" to previous.speciesVerified,
                "rejectReason" to previous.rejectReason,
                "assignedTeam" to previous.assignment?.team?.id,
                "assignedTeamLabel" to previous.assignment?.team?.label,
                "assignedTeamCode" to previous.assignment?.team?.code,
                "assignedTeamDetail" to previous.assignment?.team?.detail,
                "assignedTeamEta" to previous.assignment?.team?.etaMinutes,
            ),
            notify = false,
        )
    }

    override suspend fun resolveSos(id: String) {
        sosDao.resolve(id)
        runCatching { remote.resolveSos(id) }
    }

    /** Simpan ke Room dulu (layar langsung berubah), lalu kirim ke server bila ada. */
    private suspend fun save(updated: ReportEntity, fields: Map<String, Any?>, notify: Boolean = true) {
        val before = dao.get(updated.id)
        dao.upsert(updated.copy(updatedAt = System.currentTimeMillis()))
        runCatching { remote.updateReport(updated.id, fields) }
        // Mode lokal: notifikasi status untuk pelapor (di mode Firebase dikirim Cloud Function lewat FCM).
        if (notify && remote.isDemo && before != null && before.status != updated.status) {
            notifier.status("Laporan ${updated.displayCode}", updated.status.label)
        }
    }

    override suspend fun syncPending(): Boolean {
        var allOk = true
        for (entity in dao.pendingSync()) {
            dao.setSyncState(entity.id, SyncState.UPLOADING)
            try {
                val serverStatus = remote.upload(entity.toModel())
                dao.setSyncState(entity.id, SyncState.SYNCED)
                // Jangan menimpa keputusan petugas yang mungkin sudah dibuat selama antre.
                if (dao.get(entity.id)?.status == ReportStatus.SUBMITTED) dao.setStatus(entity.id, serverStatus)
            } catch (e: Exception) {
                dao.setSyncState(entity.id, SyncState.FAILED)
                allOk = false
            }
        }
        return allOk
    }

    private fun Report.isDummy(): Boolean =
        id.startsWith("demo-") ||
            id.startsWith("hist-") ||
            displayCode.startsWith("SS-DEMO-") ||
            reporterId?.startsWith("demo-") == true

    override suspend fun refreshInbox() {
        dao.deleteDemoReports()
        sosDao.deleteDemoSos()
        runCatching { remote.fetchInbox() }.getOrNull()?.let { remoteReports ->
            val (dummy, real) = remoteReports.partition { it.isDummy() }
            dummy.forEach { runCatching { remote.deleteReport(it.id) } }
            // Laporan milik sendiri yang masih antre di ponsel tidak ditimpa.
            val pendingIds = dao.pendingSync().map { it.id }.toSet()
            dao.upsertAll(
                real.filter { it.id !in pendingIds }.map { r ->
                    val local = dao.get(r.id)
                    val mergedMedia = local?.mediaPaths?.takeIf { it.isNotEmpty() && java.io.File(it.first()).exists() }
                        ?: r.mediaPaths
                    val mergedResPhoto = local?.resolutionPhotoPath?.takeIf { java.io.File(it).exists() }
                        ?: r.resolutionPhotoPath
                    r.copy(mediaPaths = mergedMedia, resolutionPhotoPath = mergedResPhoto).toEntity()
                },
            )
            if (!remote.isDemo) {
                val remoteIds = real.map { it.id }.toSet()
                val stale = dao.syncedIds().filter { it !in remoteIds }
                if (stale.isNotEmpty()) dao.deleteByIds(stale)
            }
        }
        runCatching { remote.fetchSos() }.getOrNull()?.let { events ->
            val (dummySos, realSos) = events.partition { it.id.startsWith("demo-") }
            dummySos.forEach { runCatching { remote.deleteSos(it.id) } }
            sosDao.upsertAll(
                realSos.map {
                    SosEventEntity(it.id, it.createdAtMillis, it.lat, it.lng, it.accuracyM, true, null, it.userName, it.userPhone, it.resolved)
                },
            )
            if (!remote.isDemo) {
                val remoteSosIds = realSos.map { it.id }.toSet()
                val staleSos = sosDao.deliveredIds().filter { it !in remoteSosIds }
                if (staleSos.isNotEmpty()) sosDao.deleteByIds(staleSos)
            }
        }
    }

    override suspend fun refreshTeamTasks(teamEmail: String) {
        dao.deleteDemoReports()
        val fetched = runCatching { remote.fetchTeamTasks(teamEmail) }.getOrNull() ?: return
        val (dummy, tasks) = fetched.partition { it.isDummy() }
        dummy.forEach { runCatching { remote.deleteReport(it.id) } }
        val pendingIds = dao.pendingSync().map { it.id }.toSet()
        dao.upsertAll(
            tasks.filter { it.id !in pendingIds }.map { r ->
                val local = dao.get(r.id)
                val mergedMedia = local?.mediaPaths?.takeIf { it.isNotEmpty() && java.io.File(it.first()).exists() }
                    ?: r.mediaPaths
                val mergedResPhoto = local?.resolutionPhotoPath?.takeIf { java.io.File(it).exists() }
                    ?: r.resolutionPhotoPath
                r.copy(mediaPaths = mergedMedia, resolutionPhotoPath = mergedResPhoto).toEntity()
            },
        )
        if (!remote.isDemo) {
            val remoteIds = tasks.map { it.id }.toSet()
            val normalized = teamEmail.trim().lowercase()
            val stale = dao.observeInbox().first()
                .filter {
                    it.syncState == SyncState.SYNCED &&
                        it.assignedTeam?.accountEmail?.trim()?.lowercase() == normalized &&
                        it.id !in remoteIds
                }
                .map { it.id }
            if (stale.isNotEmpty()) dao.deleteByIds(stale)
        }
    }

    override suspend fun refreshMine() {
        dao.deleteDemoReports()
        if (!remote.isDemo) scheduler.schedulePeriodicUpdates()
        val fetched = runCatching { remote.fetchMine() }.getOrNull() ?: return
        val (dummy, mine) = fetched.partition { it.isDummy() }
        dummy.forEach { runCatching { remote.deleteReport(it.id) } }
        saveMine(mine, notify = false)
        if (!remote.isDemo) {
            val uid = prefs.currentUserId.first()
            if (!uid.isNullOrBlank()) {
                val remoteIds = mine.map { it.id }.toSet()
                val stale = dao.syncedIdsForUser(uid).filter { it !in remoteIds }
                if (stale.isNotEmpty()) dao.deleteByIds(stale)
            }
        }
    }

    override suspend fun recentAlerts(windowMs: Long): List<AlertMessage> {
        if (remote.isDemo) return emptyList()
        val since = System.currentTimeMillis() - windowMs
        return runCatching { remote.fetchAlerts(since) }.getOrNull().orEmpty().sortedByDescending { it.createdAtMillis }
    }

    override suspend fun checkUpdates() {
        if (remote.isDemo) return
        val user = prefs.currentUserId.first()?.let { users.get(it) } ?: return
        runCatching { remote.fetchMine() }.getOrNull()?.let { saveMine(it, notify = true) }
        if (user.role == UserRole.PETUGAS || user.role == UserRole.TIM) return
        val now = System.currentTimeMillis()
        // Hanya peringatan 6 jam terakhir yang relevan; peringatan lama tidak dimunculkan lagi.
        val since = maxOf(prefs.lastAlertAt.first() ?: now, now - ALERT_WINDOW_MS)
        val alerts = runCatching { remote.fetchAlerts(since) }.getOrNull() ?: return
        alerts.forEach { notifier.alert(it.title, it.body) }
        prefs.setLastAlertAt(alerts.maxOfOrNull { it.createdAtMillis } ?: maxOf(since, now - ALERT_WINDOW_MS))
    }

    private suspend fun saveMine(mine: List<Report>, notify: Boolean) {
        if (notify) {
            mine.forEach { r ->
                val before = dao.get(r.id)?.status ?: return@forEach
                if (before != r.status && r.status != ReportStatus.SUBMITTED) {
                    notifier.status("Laporan ${r.displayCode}", r.status.label)
                }
            }
        }
        val pendingIds = dao.pendingSync().map { it.id }.toSet()
        // Media tetap dari ponsel (server hanya menyimpan path Storage).
        dao.upsertAll(
            mine.filter { it.id !in pendingIds }.map { r ->
                val local = dao.get(r.id)
                val mergedMedia = local?.mediaPaths?.takeIf { it.isNotEmpty() && java.io.File(it.first()).exists() }
                    ?: r.mediaPaths
                r.copy(mediaPaths = mergedMedia, isMine = true).toEntity()
            },
        )
    }

    override suspend fun seedDemoIfNeeded() {
        // Tidak ada data simulasi otomatis; bersihkan sisa data demo lama bila pernah tersimpan.
        dao.deleteDemoReports()
        sosDao.deleteDemoSos()
    }

    override suspend fun seedHistoryFor(userId: String, name: String) {
        dao.deleteDemoReports()
    }

    companion object {
        const val SOS_WINDOW_MS = 24 * 60 * 60 * 1000L

        /** Pesan peringatan ke warga sekitar: tanpa koordinat presisi, hanya area dan saran aman. */
        fun alertText(r: Report): Pair<String, String> {
            val what = r.speciesName?.let { "${it.replaceFirstChar { c -> c.uppercase() }}${if ((r.count ?: 1) > 1) " (${r.count} ekor)" else ""}" }
                ?: "Satwa liar"
            return "SiagaSatwa · Peringatan" to
                "$what terverifikasi di sekitar ${r.locationLabel.removePrefix("Kec. ")}. Jauhi lokasi, jangan mendekat atau menyalakan petasan. Lihat panduan aman."
        }
    }
}

private const val ALERT_WINDOW_MS = 6 * 60 * 60 * 1000L
