package id.siagasatwa.core.data.repository

import id.siagasatwa.core.data.local.SosDao
import id.siagasatwa.core.data.local.SosEventEntity
import id.siagasatwa.core.data.remote.ReportRemoteDataSource
import id.siagasatwa.core.data.sync.SyncScheduler
import id.siagasatwa.core.model.GeoPoint
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** F10: SOS disimpan lokal dulu, lalu dikirim ke petugas dan kontak darurat. */
@Singleton
class SosRepository @Inject constructor(
    private val dao: SosDao,
    private val remote: ReportRemoteDataSource,
    private val scheduler: SyncScheduler,
) {
    /** @return true bila sudah sampai ke server; false = tersimpan, dikirim ulang nanti. */
    suspend fun send(point: GeoPoint): Boolean {
        val event = SosEventEntity(UUID.randomUUID().toString(), System.currentTimeMillis(), point.lat, point.lng, point.accuracyM, false)
        dao.insert(event)
        return try {
            remote.sendSos(event.id, event.lat, event.lng, event.accuracyM, event.createdAt)
            dao.markDelivered(event.id)
            true
        } catch (e: Exception) {
            scheduler.enqueue()
            false
        }
    }

    /** Dipanggil SyncWorker: kirim ulang SOS yang belum sampai. */
    suspend fun retryUndelivered(): Boolean {
        var allOk = true
        for (e in dao.undelivered()) {
            try {
                remote.sendSos(e.id, e.lat, e.lng, e.accuracyM, e.createdAt)
                dao.markDelivered(e.id)
            } catch (ex: Exception) {
                allOk = false
            }
        }
        return allOk
    }
}
