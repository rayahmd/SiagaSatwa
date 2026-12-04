package id.siagasatwa.core.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import id.siagasatwa.core.data.repository.ReportRepository
import id.siagasatwa.core.data.repository.SosRepository
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** F9: laporan terkirim otomatis saat ada koneksi, walau aplikasi ditutup. */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: ReportRepository,
    private val sos: SosRepository,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val sosOk = sos.retryUndelivered()
        val reportsOk = repository.syncPending()
        return if (sosOk && reportsOk) Result.success() else Result.retry()
    }
}

/**
 * Paket gratis (tanpa Cloud Functions): cek status laporan & peringatan sekitar tiap ±15 menit
 * (interval minimum WorkManager), lalu munculkan notifikasi lokal.
 */
@HiltWorker
class UpdatesWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: ReportRepository,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        repository.checkUpdates()
        return Result.success()
    }
}

@Singleton
class SyncScheduler @Inject constructor(@ApplicationContext private val context: Context) {
    fun enqueue() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("report-sync", ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    /** Jadwalkan cek berkala (sekali saja; jadwal yang sudah ada dipertahankan). */
    fun schedulePeriodicUpdates() {
        val request = PeriodicWorkRequestBuilder<UpdatesWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("updates-check", ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
