package id.siagasatwa.core.data.remote

import android.net.Uri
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
import java.io.File
import java.util.Date

/**
 * Backend Firebase (PRD Bagian 10). Aktif otomatis bila app/google-services.json dipasang.
 * Laporan hanya bisa dibaca pelapornya sendiri dan peran Petugas (lihat backend/firestore.rules).
 */
class FirestoreReportRemote(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage?,
    private val auth: FirebaseAuth,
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
        val doc = mapOf(
            "displayCode" to report.displayCode,
            "reporterUid" to uid,
            "eventType" to report.eventType.name,
            "animalGroup" to report.animalGroup?.name,
            "speciesAi" to report.speciesAi.map {
                mapOf("species" to it.species, "scientificName" to it.scientificName, "confidence" to it.confidence, "isProtected" to it.isProtected, "isManual" to it.isManual)
            },
            "count" to report.count,
            "occurredAt" to report.occurredAtMillis,
            "reporterLat" to report.reporterLat,
            "reporterLng" to report.reporterLng,
            "gpsAccuracyM" to report.gpsAccuracyM,
            "azimuthTrueDeg" to report.azimuthTrueDeg,
            "headingAccuracy" to report.headingAccuracy?.name,
            "pitchDeg" to report.pitchDeg,
            "rollDeg" to report.rollDeg,
            "estimatedDistanceM" to report.estimatedDistanceM,
            "distanceMethod" to report.distanceMethod.name,
            "animalLat" to report.animalLat,
            "animalLng" to report.animalLng,
            "uncertaintyM" to report.uncertaintyM,
            "media" to mediaUrls,
            "description" to report.description,
            "descriptionSource" to report.descriptionSource.name,
            "userUrgency" to report.userUrgency.name,
            "riskLevel" to report.riskLevel.name,
            "riskReason" to report.riskReason,
            "status" to ReportStatus.RECEIVED.name,
            "confirmationsCount" to 0,
            "locationLabel" to report.locationLabel,
            "reporterName" to report.reporterName,
            "reporterPhone" to report.reporterPhone,
            "receivedAt" to FieldValue.serverTimestamp(),
        )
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
            mediaPaths = emptyList(),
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
            assignment = enum<ResponseTeam>("assignedTeam")?.let { team ->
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
        )
    }
}
