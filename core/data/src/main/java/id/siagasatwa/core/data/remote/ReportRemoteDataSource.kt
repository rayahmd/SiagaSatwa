package id.siagasatwa.core.data.remote

import id.siagasatwa.core.model.Report
import id.siagasatwa.core.model.ReportStatus
import kotlinx.coroutines.delay

interface ReportRemoteDataSource {
    val isDemo: Boolean
    /** Mengunggah laporan + media. Mengembalikan status di server (biasanya RECEIVED). */
    suspend fun upload(report: Report): ReportStatus
    suspend fun updateStatus(id: String, status: ReportStatus)
    suspend fun sendSos(id: String, lat: Double, lng: Double, accuracyM: Float?, createdAt: Long)
    /** Inbox petugas: laporan terbaru dari server. Null = tidak ada server (mode demo). */
    suspend fun fetchInbox(): List<Report>?
}

/** Mode demo: tidak ada server, semua "berhasil" setelah jeda singkat. */
class DemoReportRemote : ReportRemoteDataSource {
    override val isDemo = true
    override suspend fun upload(report: Report): ReportStatus {
        delay(800)
        return ReportStatus.RECEIVED
    }
    override suspend fun updateStatus(id: String, status: ReportStatus) = delay(200)
    override suspend fun sendSos(id: String, lat: Double, lng: Double, accuracyM: Float?, createdAt: Long) = delay(600)
    override suspend fun fetchInbox(): List<Report>? = null
}
