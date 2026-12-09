package id.siagasatwa.core.data.remote

import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import id.siagasatwa.core.model.SosEvent
import kotlinx.coroutines.delay

interface ReportRemoteDataSource {
    val isDemo: Boolean
    /** Mengunggah laporan + media. Mengembalikan status di server (biasanya RECEIVED). */
    suspend fun upload(report: Report): ReportStatus
    suspend fun updateStatus(id: String, status: ReportStatus)
    /** Petugas: menyimpan keputusan (verifikasi, tolak, triase, penugasan). Kunci = nama field Firestore. */
    suspend fun updateReport(id: String, fields: Map<String, Any?>)
    suspend fun sendSos(id: String, lat: Double, lng: Double, accuracyM: Float?, createdAt: Long, name: String?, phone: String?)
    suspend fun resolveSos(id: String)
    /** Peringatan ke HP warga sekitar (F14). Mode Firebase: Cloud Function mengirim ke topik wilayah. */
    suspend fun sendAlert(reportId: String, title: String, body: String)
    /** Inbox petugas: laporan terbaru dari server. Null = tidak ada server (mode lokal). */
    suspend fun fetchInbox(): List<Report>?
    /** Laporan milik akun yang masuk (untuk status terbaru). Null = mode lokal. */
    suspend fun fetchMine(): List<Report>?
    /** Tugas yang ditugaskan ke Tim Lapangan (berdasarkan email akun tim). Null = mode lokal. */
    suspend fun fetchTeamTasks(teamEmail: String): List<Report>?
    /** Simpan progres lapangan Tim Lapangan (termasuk kompresi foto bukti opsional). */
    suspend fun updateFieldProgress(id: String, fields: Map<String, Any?>, resolutionPhotoPath: String? = null)
    /** SOS aktif dari server. Null = mode lokal. */
    suspend fun fetchSos(): List<SosEvent>?
    /** Peringatan petugas yang dibuat setelah [sinceMillis]. Null = mode lokal. */
    suspend fun fetchAlerts(sinceMillis: Long): List<AlertMessage>?
    /** Hapus dokumen laporan (dipakai untuk membersihkan sisa data dummy). */
    suspend fun deleteReport(id: String) = Unit
    /** Hapus dokumen SOS (dipakai untuk membersihkan sisa data dummy). */
    suspend fun deleteSos(id: String) = Unit
}

/** Peringatan "satwa di sekitar" yang dibuat petugas saat menugaskan tim. */
data class AlertMessage(val id: String, val title: String, val body: String, val createdAtMillis: Long)

/** Mode lokal: tidak ada server, semua "berhasil" setelah jeda singkat. Data tetap di Room. */
class DemoReportRemote : ReportRemoteDataSource {
    override val isDemo = true
    override suspend fun upload(report: Report): ReportStatus {
        delay(800)
        return ReportStatus.RECEIVED
    }
    override suspend fun updateStatus(id: String, status: ReportStatus) = Unit
    override suspend fun updateReport(id: String, fields: Map<String, Any?>) = Unit
    override suspend fun sendSos(id: String, lat: Double, lng: Double, accuracyM: Float?, createdAt: Long, name: String?, phone: String?) = delay(600)
    override suspend fun resolveSos(id: String) = Unit
    override suspend fun sendAlert(reportId: String, title: String, body: String) = Unit
    override suspend fun fetchInbox(): List<Report>? = null
    override suspend fun fetchMine(): List<Report>? = null
    override suspend fun fetchTeamTasks(teamEmail: String): List<Report>? = null
    override suspend fun updateFieldProgress(id: String, fields: Map<String, Any?>, resolutionPhotoPath: String?) = Unit
    override suspend fun fetchSos(): List<SosEvent>? = null
    override suspend fun fetchAlerts(sinceMillis: Long): List<AlertMessage>? = null
}
