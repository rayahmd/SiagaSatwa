package id.siagasatwa.core.data.repository

import id.siagasatwa.core.data.local.SosDao
import id.siagasatwa.core.data.local.SosEventEntity
import id.siagasatwa.core.data.local.UserDao
import id.siagasatwa.core.data.local.UserPreferences
import id.siagasatwa.core.data.remote.ReportRemoteDataSource
import id.siagasatwa.core.data.sync.SyncScheduler
import id.siagasatwa.core.model.GeoPoint
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** F10: SOS disimpan lokal dulu, lalu dikirim ke petugas dan kontak darurat. */
@Singleton
class SosRepository @Inject constructor(
    private val dao: SosDao,
    private val users: UserDao,
    private val prefs: UserPreferences,
    private val remote: ReportRemoteDataSource,
    private val scheduler: SyncScheduler,
) {
    /** @return true bila sudah sampai ke server; false = tersimpan, dikirim ulang nanti. */
    suspend fun send(point: GeoPoint): Boolean {
        // SOS selalu menyertakan nama & telepon (bila ada) agar petugas bisa menghubungi, walau mode anonim.
        val user = prefs.currentUserId.first()?.let { users.get(it) }
        val event = SosEventEntity(
            id = UUID.randomUUID().toString(), createdAt = System.currentTimeMillis(), lat = point.lat, lng = point.lng,
            accuracyM = point.accuracyM, delivered = false, userId = user?.id, userName = user?.name,
            userPhone = user?.phone?.ifBlank { null },
        )
        dao.insert(event)
        return try {
            remote.sendSos(event.id, event.lat, event.lng, event.accuracyM, event.createdAt, event.userName, event.userPhone)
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
                remote.sendSos(e.id, e.lat, e.lng, e.accuracyM, e.createdAt, e.userName, e.userPhone)
                dao.markDelivered(e.id)
            } catch (ex: Exception) {
                allOk = false
            }
        }
        return allOk
    }
}
