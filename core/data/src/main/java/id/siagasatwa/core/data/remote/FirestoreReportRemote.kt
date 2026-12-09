package id.siagasatwa.core.data.remote

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import id.siagasatwa.core.model.AnimalGroup
import id.siagasatwa.core.model.DescriptionSource
import id.siagasatwa.core.model.DistanceMethod
import id.siagasatwa.core.model.EventType
import id.siagasatwa.core.model.HeadingAccuracy
import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.RiskLevel
import id.siagasatwa.core.model.SpeciesCandidate
import id.siagasatwa.core.model.SyncState
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.ResponseTeam
import id.siagasatwa.core.model.Assignment
import id.siagasatwa.core.model.SosEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Date
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Backend Firebase (PRD Bagian 10). Aktif otomatis bila app/google-services.json dipasang.
 * Laporan hanya bisa dibaca pelapornya sendiri dan peran Petugas (lihat backend/firestore.rules).
 */
class FirestoreReportRemote(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage?,
    private val auth: FirebaseAuth,
    private val cacheDir: File,
) : ReportRemoteDataSource {
    override val isDemo = false

    private suspend fun uid(): String =
        auth.currentUser?.uid ?: auth.signInAnonymously().await().user?.uid ?: error("Login anonim gagal")

    override suspend fun upload(report: Report): ReportStatus {
        val uid = uid()
        // Foto opsional: di paket Spark Storage tidak tersedia (402/403), laporan tetap terkirim tanpa foto.
        val mediaUrls = report.mediaPaths.mapIndexedNotNull { i, path ->
            val file = File(path)
            if (storage == null || !file.exists()) return@mapIndexedNotNull null
            try {
                val ref = storage.reference.child("reports/${report.id}/$i.jpg")
                // putFile bisa dilanjutkan bila koneksi putus (resumable upload).
                ref.putFile(Uri.fromFile(file)).await()
                ref.path
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("SiagaSatwa", "Upload foto dilewati: ${e.message}")
                null
            }
        }
        // Paket gratis (Spark) tanpa Cloud Storage: simpan thumbnail foto terkompresi (≤ ~180 KB)
        // langsung di dokumen Firestore agar foto bukti tetap sinkron dari pelapor ke petugas.
        val photoBase64 = report.mediaPaths.firstOrNull()?.let(::encodeThumbnailBase64)
        val doc = buildMap<String, Any?> {
            put("displayCode", report.displayCode)
            put("reporterUid", uid)
            put("eventType", report.eventType.name)
            put("animalGroup", report.animalGroup?.name)
            put(
                "speciesAi",
                report.speciesAi.map {
                    mapOf("species" to it.species, "scientificName" to it.scientificName, "confidence" to it.confidence, "isProtected" to it.isProtected, "isManual" to it.isManual)
                },
            )
            put("count", report.count)
            put("occurredAt", report.occurredAtMillis)
            put("reporterLat", report.reporterLat)
            put("reporterLng", report.reporterLng)
            put("gpsAccuracyM", report.gpsAccuracyM)
            report.azimuthTrueDeg?.let { put("azimuthTrueDeg", it) }
            report.headingAccuracy?.let { put("headingAccuracy", it.name) }
            report.pitchDeg?.let { put("pitchDeg", it) }
            report.rollDeg?.let { put("rollDeg", it) }
            report.estimatedDistanceM?.let { put("estimatedDistanceM", it) }
            put("distanceMethod", report.distanceMethod.name)
            report.animalLat?.let { put("animalLat", it) }
            report.animalLng?.let { put("animalLng", it) }
            report.uncertaintyM?.let { put("uncertaintyM", it) }
            if (mediaUrls.isNotEmpty()) put("media", mediaUrls)
            if (!photoBase64.isNullOrBlank()) put("photoBase64", photoBase64)
            put("description", report.description)
            put("descriptionSource", report.descriptionSource.name)
            put("userUrgency", report.userUrgency.name)
            put("riskLevel", report.riskLevel.name)
            put("riskReason", report.riskReason)
            put("status", ReportStatus.RECEIVED.name)
            put("locationLabel", report.locationLabel)
            report.reporterName?.let { put("reporterName", it) }
            report.reporterPhone?.let { put("reporterPhone", it) }
            put("receivedAt", FieldValue.serverTimestamp())
            put("statusUpdatedAt", FieldValue.serverTimestamp())
        }
        firestore.collection("reports").document(report.id).set(doc, SetOptions.merge()).await()
        return ReportStatus.RECEIVED
    }

    override suspend fun updateStatus(id: String, status: ReportStatus) {
        uid()
        firestore.collection("reports").document(id)
            .update(mapOf("status" to status.name, "statusUpdatedAt" to FieldValue.serverTimestamp()))
            .await()
    }

    override suspend fun updateReport(id: String, fields: Map<String, Any?>) {
        uid()
        firestore.collection("reports").document(id)
            .update(fields + ("statusUpdatedAt" to FieldValue.serverTimestamp()))
            .await()
    }

    override suspend fun updateFieldProgress(id: String, fields: Map<String, Any?>, resolutionPhotoPath: String?) {
        uid()
        val payload = fields.toMutableMap()
        if (!resolutionPhotoPath.isNullOrBlank()) {
            encodeThumbnailBase64(resolutionPhotoPath)?.let { payload["resolutionPhotoBase64"] = it }
        }
        payload["statusUpdatedAt"] = FieldValue.serverTimestamp()
        firestore.collection("reports").document(id).update(payload).await()
    }

    override suspend fun sendSos(id: String, lat: Double, lng: Double, accuracyM: Float?, createdAt: Long, name: String?, phone: String?) {
        val uid = uid()
        firestore.collection("sos_events").document(id).set(
            mapOf(
                "uid" to uid, "lat" to lat, "lng" to lng, "accuracyM" to accuracyM, "createdAt" to createdAt,
                "name" to name, "phone" to phone, "resolved" to false,
            ),
        ).await()
    }

    override suspend fun resolveSos(id: String) {
        uid()
        firestore.collection("sos_events").document(id).update(mapOf("resolved" to true)).await()
    }

    override suspend fun deleteReport(id: String) {
        uid()
        firestore.collection("reports").document(id).delete().await()
    }

    override suspend fun deleteSos(id: String) {
        uid()
        firestore.collection("sos_events").document(id).delete().await()
    }

    override suspend fun sendAlert(reportId: String, title: String, body: String) {
        val uid = uid()
        firestore.collection("alerts").add(
            mapOf("reportId" to reportId, "title" to title, "body" to body, "createdBy" to uid, "createdAt" to FieldValue.serverTimestamp()),
        ).await()
    }

    override suspend fun fetchAlerts(sinceMillis: Long): List<AlertMessage> {
        uid()
        return firestore.collection("alerts")
            .whereGreaterThan("createdAt", Timestamp(Date(sinceMillis)))
            .orderBy("createdAt")
            .limit(10)
            .get().await()
            .documents.mapNotNull { d ->
                val at = d.getTimestamp("createdAt")?.toDate()?.time ?: return@mapNotNull null
                AlertMessage(d.id, d.getString("title") ?: "SiagaSatwa · Peringatan", d.getString("body").orEmpty(), at)
            }
    }

    override suspend fun fetchSos(): List<SosEvent> {
        uid()
        val since = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        return firestore.collection("sos_events")
            .whereGreaterThanOrEqualTo("createdAt", since)
            .get().await()
            .documents.mapNotNull { d ->
                runCatching {
                    SosEvent(
                        id = d.id,
                        createdAtMillis = d.getLong("createdAt") ?: 0L,
                        lat = d.getDouble("lat") ?: return@runCatching null,
                        lng = d.getDouble("lng") ?: return@runCatching null,
                        accuracyM = d.getDouble("accuracyM")?.toFloat(),
                        delivered = true,
                        userName = d.getString("name"),
                        userPhone = d.getString("phone"),
                        resolved = d.getBoolean("resolved") ?: false,
                    )
                }.getOrNull()
            }
    }

    /** Hanya berhasil untuk akun dengan custom claim role = "petugas" (lihat firestore.rules). */
    override suspend fun fetchInbox(): List<Report> {
        val myUid = uid()
        return firestore.collection("reports")
            .orderBy("occurredAt", Query.Direction.DESCENDING)
            .limit(100)
            .get().await()
            .documents.mapNotNull { runCatching { it.toReport(myUid) }.getOrNull() }
    }

    override suspend fun fetchMine(): List<Report> {
        val myUid = uid()
        return firestore.collection("reports")
            .whereEqualTo("reporterUid", myUid)
            .get().await()
            .documents.mapNotNull { runCatching { it.toReport(myUid) }.getOrNull() }
    }

    override suspend fun fetchTeamTasks(teamEmail: String): List<Report> {
        val myUid = uid()
        val normalized = teamEmail.trim().lowercase()
        if (normalized.isBlank()) return emptyList()
        return firestore.collection("reports")
            .whereEqualTo("assignedTeamEmail", normalized)
            .get().await()
            .documents.mapNotNull { runCatching { it.toReport(myUid) }.getOrNull() }
    }

    private inline fun <reified T : Enum<T>> DocumentSnapshot.enum(field: String): T? =
        getString(field)?.let { name -> enumValues<T>().firstOrNull { it.name == name } }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toReport(myUid: String): Report {
        val species = (get("speciesAi") as? List<Map<String, Any?>>).orEmpty().map {
            SpeciesCandidate(
                species = it["species"] as? String ?: "",
                scientificName = it["scientificName"] as? String ?: "",
                confidence = (it["confidence"] as? Number)?.toFloat() ?: 0f,
                isProtected = it["isProtected"] as? Boolean ?: false,
                isManual = it["isManual"] as? Boolean ?: false,
            )
        }
        val cachedPhoto = decodeThumbnailToCache(id, getString("photoBase64"))
        val mediaPaths = listOfNotNull(cachedPhoto).ifEmpty {
            (get("media") as? List<*>).orEmpty().filterIsInstance<String>().filter { it.startsWith("http") }
        }
        return Report(
            id = id,
            displayCode = getString("displayCode") ?: id.take(8),
            reporterId = getString("reporterUid"),
            isMine = getString("reporterUid") == myUid,
            eventType = enum<EventType>("eventType") ?: EventType.SIGHTING,
            animalGroup = enum<AnimalGroup>("animalGroup"),
            speciesAi = species,
            speciesVerified = getString("speciesVerified"),
            count = getLong("count")?.toInt(),
            occurredAtMillis = getLong("occurredAt") ?: 0L,
            reporterLat = getDouble("reporterLat") ?: 0.0,
            reporterLng = getDouble("reporterLng") ?: 0.0,
            gpsAccuracyM = getDouble("gpsAccuracyM")?.toFloat(),
            azimuthTrueDeg = getDouble("azimuthTrueDeg"),
            headingAccuracy = enum<HeadingAccuracy>("headingAccuracy"),
            pitchDeg = getDouble("pitchDeg"),
            rollDeg = getDouble("rollDeg"),
            estimatedDistanceM = getDouble("estimatedDistanceM"),
            distanceMethod = enum<DistanceMethod>("distanceMethod") ?: DistanceMethod.NONE,
            animalLat = getDouble("animalLat"),
            animalLng = getDouble("animalLng"),
            uncertaintyM = getDouble("uncertaintyM"),
            mediaPaths = mediaPaths,
            description = getString("description") ?: "",
            descriptionSource = enum<DescriptionSource>("descriptionSource") ?: DescriptionSource.MANUAL,
            userUrgency = enum<RiskLevel>("userUrgency") ?: RiskLevel.OBSERVASI,
            riskLevel = enum<RiskLevel>("riskLevel") ?: RiskLevel.OBSERVASI,
            riskReason = getString("riskReason") ?: "",
            status = enum<ReportStatus>("status") ?: ReportStatus.RECEIVED,
            confirmationsCount = getLong("confirmationsCount")?.toInt() ?: 0,
            syncState = SyncState.SYNCED,
            locationLabel = getString("locationLabel") ?: "",
            reporterName = getString("reporterName"),
            reporterPhone = getString("reporterPhone"),
            rejectReason = getString("rejectReason"),
            assignment = getString("assignedTeam")?.takeIf { it.isNotBlank() }?.let { teamId ->
                val assignedEmail = getString("assignedTeamEmail")?.takeIf { it.isNotBlank() }
                val builtIn = ResponseTeam.fromId(teamId)?.copy(accountEmail = assignedEmail)
                val team = builtIn ?: ResponseTeam(
                    id = teamId,
                    label = getString("assignedTeamLabel")?.takeIf { it.isNotBlank() } ?: teamId,
                    code = getString("assignedTeamCode")?.takeIf { it.isNotBlank() } ?: teamId.take(2).uppercase(),
                    detail = getString("assignedTeamDetail").orEmpty().ifBlank { "Tim respons lokal" },
                    etaMinutes = getLong("assignedTeamEta")?.toInt() ?: 15,
                    isCustom = true,
                    accountEmail = assignedEmail,
                )
                Assignment(
                    team = team,
                    instructions = (get("assignInstructions") as? List<*>).orEmpty().filterIsInstance<String>(),
                    note = getString("assignNote").orEmpty(),
                    alertResidents = getBoolean("alertResidents") ?: false,
                    assignedAtMillis = getLong("assignedAt") ?: 0L,
                    assignedBy = getString("assignedBy"),
                )
            },
            updatedAtMillis = getTimestamp("statusUpdatedAt")?.toDate()?.time ?: (getLong("occurredAt") ?: 0L),
            enRouteAtMillis = getLong("enRouteAt"),
            arrivedAtMillis = getLong("arrivedAt"),
            resolvedAtMillis = getLong("resolvedAt"),
            resolutionOutcome = getString("resolutionOutcome"),
            resolutionNote = getString("resolutionNote"),
            resolutionPhotoPath = decodeThumbnailToCache("${id}_resolution", getString("resolutionPhotoBase64")),
        )
    }

    /** Kompres foto bukti ke thumbnail ≤ 640 px (~50–150 KB Base64) agar muat aman di Firestore Spark. */
    private fun encodeThumbnailBase64(path: String): String? = runCatching {
        val file = File(path)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val maxDim = 640
        var sample = 1
        while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
            sample *= 2
        }
        val decoded = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return null
        val longest = max(decoded.width, decoded.height)
        val scaled = if (longest > maxDim) {
            val ratio = maxDim.toFloat() / longest
            Bitmap.createScaledBitmap(decoded, (decoded.width * ratio).roundToInt(), (decoded.height * ratio).roundToInt(), true)
        } else decoded
        if (scaled !== decoded) decoded.recycle()
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 68, out)
        if (out.size() > 180_000) {
            out.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, 50, out)
        }
        scaled.recycle()
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }.onFailure {
        Log.w("SiagaSatwa", "Gagal kompres thumbnail Firestore: ${it.message}")
    }.getOrNull()

    private fun decodeThumbnailToCache(reportId: String, base64: String?): String? {
        if (base64.isNullOrBlank()) return null
        return runCatching {
            val dir = File(cacheDir, "report_photos").apply { mkdirs() }
            val file = File(dir, "$reportId.jpg")
            if (!file.exists() || file.length() == 0L) {
                file.writeBytes(Base64.decode(base64, Base64.DEFAULT))
            }
            file.absolutePath
        }.onFailure {
            Log.w("SiagaSatwa", "Gagal decode thumbnail Firestore: ${it.message}")
        }.getOrNull()
    }
}
