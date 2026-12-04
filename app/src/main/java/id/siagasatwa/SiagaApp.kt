package id.siagasatwa

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.google.firebase.FirebaseApp
import dagger.hilt.android.HiltAndroidApp
import id.siagasatwa.core.data.notify.LocalNotifier
import javax.inject.Inject

@HiltAndroidApp
class SiagaApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL_STATUS, getString(R.string.channel_status), NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(CHANNEL_ALERT, getString(R.string.channel_alert), NotificationManager.IMPORTANCE_HIGH))
        // Sama dengan LocalNotifier.CHANNEL_*; dibuat di sini agar ada sejak aplikasi dibuka.

        // App Check wajib untuk Firebase AI Logic (Gemini) dan melindungi kuota gratis dari penyalahgunaan.
        FirebaseApp.getApps(this).firstOrNull()?.let { AppCheckSetup.install(it) }
    }

    companion object {
        const val CHANNEL_STATUS = LocalNotifier.CHANNEL_STATUS
        const val CHANNEL_ALERT = LocalNotifier.CHANNEL_ALERT
    }
}
